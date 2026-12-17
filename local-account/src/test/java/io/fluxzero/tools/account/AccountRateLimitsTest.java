package io.fluxzero.tools.account;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.net.URI;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static io.fluxzero.tools.account.AccountRateLimits.Route.*;
import static org.junit.jupiter.api.Assertions.*;

class AccountRateLimitsTest {
    @TempDir Path directory;
    private static final long NOW = Instant.parse("2026-12-07T10:00:00Z").toEpochMilli();

    private AccountRateLimits limits(String issuer, String client, long now) {
        URI uri = URI.create(issuer);
        var config = new AccountConfiguration("test", uri, client, "", uri, directory, false, Duration.ofMinutes(2));
        return new AccountRateLimits(config, Clock.fixed(Instant.ofEpochMilli(now), ZoneOffset.UTC));
    }

    @Test void parsesSecondsAndHttpDatesAndDoesNotLimitServerDelaysToTheFallbackCap() {
        for (String value : new String[]{"90", "Mon, 07 Dec 2026 10:01:30 GMT", "Monday, 07-Dec-26 10:01:30 GMT",
                "Mon Dec  7 10:01:30 2026"})
            assertEquals(NOW + 90000, AccountRateLimits.retryAfter(value, NOW), value);
        assertEquals(NOW, AccountRateLimits.retryAfter("0", NOW));
        assertEquals(NOW, AccountRateLimits.retryAfter("Mon, 07 Dec 2026 09:00:00 GMT", NOW));
        for (String value : new String[]{null, "", "-1", "3s", "1.5", "tomorrow", "9999999999999999999999999"})
            assertNull(AccountRateLimits.retryAfter(value, NOW), value);
    }

    @Test void retriesShareAnIssuerAndRouteAcrossClientsAndSurviveRestart() {
        String issuer = "https://login.example.test/a";
        var first = limits(issuer, "cli", NOW);
        assertEquals(NOW + 3000, first.limited(TOKEN, "3").retryAt());
        var other = limits(issuer, "devboard", NOW + 2999);
        assertEquals(NOW + 3000, assertThrows(AccountException.class, () -> other.requireAvailable(TOKEN)).retryAt());
        other.requireAvailable(USER_INFO);
        limits("https://login.example.test/b", "cli", NOW).requireAvailable(TOKEN);
        first.succeeded(TOKEN, NOW - 1);
        assertThrows(AccountException.class, () -> first.requireAvailable(TOKEN));
        limits(issuer, "agent", NOW + 3000).requireAvailable(TOKEN);
    }

    @Test void consecutiveFallbacksReach62SecondsAndOnlySuccessOnThatRouteResetsThem() {
        long now = NOW;
        String issuer = "https://login.example.test";
        for (int seconds : new int[]{2, 4, 8, 16, 32, 62, 62}) {
            var service = limits(issuer, "cli", now);
            service.succeeded(DISCOVERY, now);
            long deadline = service.limited(USER_INFO, "invalid").retryAt();
            assertEquals(now + seconds * 1000L, deadline);
            now = deadline;
        }
        var service = limits(issuer, "cli", now);
        service.succeeded(USER_INFO, now);
        assertEquals(now + 2000, service.limited(USER_INFO, null).retryAt());
    }
}
