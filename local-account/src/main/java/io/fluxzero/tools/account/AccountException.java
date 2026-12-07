package io.fluxzero.tools.account;

import java.util.Map;

/** A customer-safe failure; protocol bodies and credentials must never be included. */
public final class AccountException extends RuntimeException {
    private final String code;
    private final Long retryAt;

    public AccountException(String code, String message) { this(code, message, null); }

    private AccountException(String code, String message, Long retryAt) {
        super(message);
        this.code = code;
        this.retryAt = retryAt;
    }

    static AccountException rateLimited(long retryAt) {
        return new AccountException("rate_limited", "Too many account requests. Please try again later.", retryAt);
    }

    public String code() { return code; }
    /** Earliest manual retry, in milliseconds since the Unix epoch. */
    public Long retryAt() { return retryAt; }

    public Map<String, Object> details() {
        return retryAt == null ? Map.of("code", code, "message", getMessage())
                : Map.of("code", code, "message", getMessage(), "retryAt", retryAt);
    }
}
