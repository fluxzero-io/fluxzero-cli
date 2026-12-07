package io.fluxzero.tools.account;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.Flow;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/** Bounded, non-redirecting protocol transport. Response bodies never become exception messages. */
final class AccountHttp implements AutoCloseable {
    static final ObjectMapper JSON = new ObjectMapper();
    private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3))
            .followRedirects(HttpClient.Redirect.NEVER).build();

    private final AccountRateLimits limits;

    AccountHttp(AccountRateLimits limits) { this.limits = limits; }

    record Reply(int status, JsonNode body, String nonce) {}

    Reply get(AccountRateLimits.Route route, URI uri) { return send(route, HttpRequest.newBuilder(uri).GET().build()); }

    Reply get(URI uri, String accessToken, String proof) {
        return send(AccountRateLimits.Route.USER_INFO, HttpRequest.newBuilder(uri).header("Authorization", "DPoP " + accessToken)
                .header("DPoP", proof).GET().build());
    }

    Reply post(AccountRateLimits.Route route, URI uri, Map<String, String> fields, String proof) {
        var builder = HttpRequest.newBuilder(uri).header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(form(fields)));
        if (proof != null) builder.header("DPoP", proof);
        return send(route, builder.build());
    }

    private record Body(byte[] bytes, java.io.InputStream rejectedStream) {}

    private Reply send(AccountRateLimits.Route route, HttpRequest request) {
        long startedAt = limits.requireAvailable(route);
        var future = client.sendAsync(request, info -> info.statusCode() == 429
                ? HttpResponse.BodySubscribers.mapping(HttpResponse.BodySubscribers.ofInputStream(), stream -> new Body(null, stream))
                : HttpResponse.BodySubscribers.mapping(new LimitedBody(), bytes -> new Body(bytes, null)));
        try {
            var response = future.get(10, TimeUnit.SECONDS);
            if (response.statusCode() == 429) {
                // Capture the header before closing the body. Closing inside the subscriber can cancel the response.
                try (var ignored = response.body().rejectedStream()) {
                    throw limits.limited(route, response.headers().firstValue("Retry-After").orElse(null));
                }
            }
            if (response.statusCode() / 100 == 2) limits.succeeded(route, startedAt);
            byte[] bytes = response.body().bytes();
            JsonNode body;
            try { body = bytes.length == 0 ? JSON.createObjectNode() : JSON.readTree(bytes); }
            catch (Exception e) { throw new AccountException("service_unavailable", "The account service could not complete this request. Try again shortly."); }
            return new Reply(response.statusCode(), body, response.headers().firstValue("DPoP-Nonce").orElse(null));
        } catch (AccountException e) { throw e; }
        catch (InterruptedException e) {
            future.cancel(true);
            Thread.currentThread().interrupt();
            throw new AccountException("cancelled", "The account operation was cancelled. You can keep working locally.");
        }
        catch (Exception e) {
            future.cancel(true);
            throw new AccountException("offline", "Fluxzero account services cannot be reached. You can keep working locally and try again later.");
        }
    }

    static String form(Map<String, String> values) {
        return values.entrySet().stream().map(e -> encode(e.getKey()) + "=" + encode(e.getValue())).collect(Collectors.joining("&"));
    }
    static String encode(String value) { return URLEncoder.encode(value, StandardCharsets.UTF_8); }

    @Override public void close() { client.shutdownNow(); }

    private static final class LimitedBody implements HttpResponse.BodySubscriber<byte[]> {
        private final HttpResponse.BodySubscriber<byte[]> delegate = HttpResponse.BodySubscribers.ofByteArray();
        private Flow.Subscription subscription;
        private int received;
        public CompletionStage<byte[]> getBody() { return delegate.getBody(); }
        public void onSubscribe(Flow.Subscription value) { subscription = value; delegate.onSubscribe(value); }
        public void onNext(List<ByteBuffer> chunks) {
            for (var chunk : chunks) received = Math.addExact(received, chunk.remaining());
            if (received > 131072) {
                subscription.cancel();
                delegate.onError(new IllegalArgumentException("Account response exceeds its size limit"));
            } else delegate.onNext(chunks);
        }
        public void onError(Throwable error) { delegate.onError(error); }
        public void onComplete() { delegate.onComplete(); }
    }
}
