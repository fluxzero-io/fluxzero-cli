package io.fluxzero.tools.account;

import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.net.URI;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AccountHttpTest {
    @Test void rateLimitHeadersAreUsableBeforeTheResponseBodyCompletes(@org.junit.jupiter.api.io.TempDir java.nio.file.Path directory) throws Exception {
        var headersSent = new CountDownLatch(1);
        var releaseBody = new CountDownLatch(1);
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/token", exchange -> {
            exchange.getRequestBody().transferTo(java.io.OutputStream.nullOutputStream());
            exchange.getResponseHeaders().set("Retry-After", "3");
            exchange.sendResponseHeaders(429, 0);
            exchange.getResponseBody().flush();
            headersSent.countDown();
            try { releaseBody.await(); }
            catch (InterruptedException interrupted) { Thread.currentThread().interrupt(); }
            finally { exchange.close(); }
        });
        server.start();
        URI uri = URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/token");
        var config = new AccountConfiguration("test", uri, "test", "", uri, directory, false, java.time.Duration.ofMinutes(1));
        try (var http = new AccountHttp(new AccountRateLimits(config, java.time.Clock.systemUTC()))) {
            var failure = java.util.concurrent.CompletableFuture.supplyAsync(() -> assertThrows(AccountException.class,
                    () -> http.post(AccountRateLimits.Route.TOKEN, uri, java.util.Map.of("grant_type", "test"), null)));
            assertTrue(headersSent.await(5, TimeUnit.SECONDS));
            var limit = failure.get(3, TimeUnit.SECONDS);
            assertEquals("rate_limited", limit.code());
            assertNotNull(limit.retryAt());
        } finally { releaseBody.countDown(); server.stop(0); }
    }

    @Test void interruptionCancelsAnInFlightRequestAndPreservesTheInterrupt(@org.junit.jupiter.api.io.TempDir java.nio.file.Path directory) throws Exception {
        var authority = URI.create("http://127.0.0.1");
        var config = new AccountConfiguration("test", authority, "test", "", authority, directory, false, java.time.Duration.ofMinutes(1));
        var received = new CountDownLatch(1);
        var release = new CountDownLatch(1);
        var finished = new CountDownLatch(1);
        var failure = new AtomicReference<AccountException>();
        var interrupted = new AtomicBoolean();
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/blocked", exchange -> {
            received.countDown();
            try { release.await(); }
            catch (InterruptedException ignored) { Thread.currentThread().interrupt(); }
            finally { exchange.close(); }
        });
        server.start();
        try (var http = new AccountHttp(new AccountRateLimits(config, java.time.Clock.systemUTC()))) {
            var endpoint = URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/blocked");
            var worker = new Thread(() -> {
                try { http.get(AccountRateLimits.Route.DISCOVERY, endpoint); }
                catch (AccountException error) { failure.set(error); interrupted.set(Thread.currentThread().isInterrupted()); }
                finally { finished.countDown(); }
            }, "account-http-interruption-test");
            worker.setDaemon(true);
            worker.start();
            try {
                assertTrue(received.await(5, TimeUnit.SECONDS));
                worker.interrupt();
                assertTrue(finished.await(2, TimeUnit.SECONDS), "Cancellation must not wait for the network timeout");
                assertNotNull(failure.get());
                assertEquals("cancelled", failure.get().code());
                assertTrue(interrupted.get());
            } finally { release.countDown(); worker.interrupt(); worker.join(2000); }
        } finally { release.countDown(); server.stop(0); }
    }
}
