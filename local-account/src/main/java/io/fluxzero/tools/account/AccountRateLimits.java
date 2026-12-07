package io.fluxzero.tools.account;

import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatterBuilder;
import java.time.temporal.ChronoField;
import java.util.Locale;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.Map;

/** Retry deadlines shared by account processes on this device. The ledger contains no identity or credentials. */
final class AccountRateLimits {
    enum Route { DISCOVERY, TOKEN, KEYS, USER_INFO, REVOCATION }
    private final Path directory;
    private final Path ledger;
    private final Clock clock;
    private static final Object WRITERS = new Object();

    AccountRateLimits(AccountConfiguration config, Clock clock) {
        this.clock = clock;
        directory = config.directory().resolve("limits-" + AccountCrypto.hash(config.issuer().toASCIIString()));
        ledger = directory.resolve("routes.json");
    }

    private ObjectNode read() {
        try {
            if (Files.notExists(ledger, LinkOption.NOFOLLOW_LINKS)) return AccountHttp.JSON.createObjectNode();
            if (!Files.isRegularFile(ledger, LinkOption.NOFOLLOW_LINKS) || Files.size(ledger) > 4096)
                throw AccountRepository.unavailable();
            if (AccountHttp.JSON.readTree(Files.readAllBytes(ledger)) instanceof ObjectNode data) return data;
        } catch (IOException e) { throw AccountRepository.unavailable(); }
        throw AccountRepository.unavailable();
    }

    long requireAvailable(Route route) {
        long now = clock.millis();
        long until = deadline(read(), route);
        if (until > now) throw AccountException.rateLimited(until);
        return now;
    }

    /** Project only the routes an action will need, before launching a browser or sending discovery. */
    Map<String, Long> waits(boolean needsRefresh) {
        ObjectNode data = read();
        if (data.isEmpty()) return Map.of();
        long discovery = deadline(data, Route.DISCOVERY);
        long exchange = Math.max(discovery, Math.max(deadline(data, Route.TOKEN), deadline(data, Route.KEYS)));
        long check = Math.max(needsRefresh ? exchange : discovery, deadline(data, Route.USER_INFO));
        Map<String, Long> waits = new LinkedHashMap<>();
        long now = clock.millis();
        if (exchange > now) {
            waits.put("login", exchange);
            waits.put("login-another", exchange);
            if (needsRefresh) waits.put("refresh", exchange);
        }
        if (check > now) {
            waits.put("check", check);
            waits.put("check-interactive", check);
            waits.put("logout-everywhere", check);
        }
        long revoke = deadline(data, Route.REVOCATION);
        if (revoke > now) waits.put("logout", revoke);
        return waits;
    }

    private static long deadline(ObjectNode data, Route route) {
        return data.path(route.name()).path("retryAt").asLong();
    }

    AccountException limited(Route route, String header) {
        long until = update(data -> {
            long now = clock.millis();
            int previous = data.path(route.name()).path("fallback").asInt();
            int fallback = Math.clamp(2L * previous, 2, 62);
            Long requested = retryAfter(header, now);
            long deadline = Math.max(deadline(data, route), requested == null ? now + 1000L * fallback : requested);
            data.putObject(route.name()).put("retryAt", deadline).put("fallback", fallback);
            return deadline;
        });
        return AccountException.rateLimited(until);
    }

    void succeeded(Route route, long startedAt) {
        if (!read().has(route.name())) return;
        update(data -> {
            // A successful reply already in flight cannot cancel a newer waiting period.
            if (deadline(data, route) <= startedAt) data.remove(route.name());
            return 0L;
        });
    }

    private long update(java.util.function.ToLongFunction<ObjectNode> change) {
        synchronized (WRITERS) {
            AccountRepository.prepareDirectory(directory.getParent(), directory);
            Path lock = directory.resolve("routes.lock");
            try (var channel = FileChannel.open(lock, StandardOpenOption.CREATE, StandardOpenOption.WRITE, LinkOption.NOFOLLOW_LINKS);
                 var ignored = channel.lock()) {
                AccountRepository.permissions(lock, "rw-------");
                var data = read();
                long value = change.applyAsLong(data);
                AccountRepository.writePrivateFile(ledger, AccountHttp.JSON.writeValueAsBytes(data));
                return value;
            } catch (IOException e) { throw AccountRepository.unavailable(); }
        }
    }

    static Long retryAfter(String header, long now) {
        if (header == null) return null;
        String value = header.trim();
        try {
            if (value.matches("[0-9]+"))
                return Math.addExact(now, Math.multiplyExact(Long.parseLong(value), 1000L));
            Instant date;
            if (value.indexOf('-') >= 0) {
                int firstYear = Instant.ofEpochMilli(now).atZone(ZoneOffset.UTC).getYear() - 49;
                var rfc850 = new DateTimeFormatterBuilder().appendPattern("EEEE, dd-MMM-")
                        .appendValueReduced(ChronoField.YEAR, 2, 2, firstYear).appendPattern(" HH:mm:ss 'GMT'")
                        .toFormatter(Locale.US);
                date = LocalDateTime.parse(value, rfc850).toInstant(ZoneOffset.UTC);
            } else if (value.contains(",")) {
                date = ZonedDateTime.parse(value, DateTimeFormatter.RFC_1123_DATE_TIME).toInstant();
            } else {
                var asctime = DateTimeFormatter.ofPattern("EEE MMM d HH:mm:ss uuuu", Locale.US);
                date = LocalDateTime.parse(value.replace("  ", " "), asctime).toInstant(ZoneOffset.UTC);
            }
            return Math.max(now, date.toEpochMilli());
        } catch (NumberFormatException | ArithmeticException | DateTimeParseException e) { return null; }
    }
}
