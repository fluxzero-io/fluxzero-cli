package io.fluxzero.tools.account;

/** Non-secret cached status. This is not proof of current cloud authorization or reachability. */
public record AccountStatus(String state, String displayName, String email, String accountUrl,
                            String environment, long expiresAt, boolean renewable, String operationId,
                            String message, String dashboardUrl, String sessionsUrl, String pendingAction, String issue,
                            Long retryAt, java.util.Map<String, Long> retryAtByAction) {
    AccountStatus withRateLimit(AccountException failure) {
        return new AccountStatus(state, displayName, email, accountUrl, environment, expiresAt, renewable, operationId,
                failure.getMessage(), dashboardUrl, sessionsUrl, pendingAction, failure.code(), failure.retryAt(), retryAtByAction);
    }

    public AccountStatus(String state, String displayName, String email, String accountUrl, String environment,
                         long expiresAt, boolean renewable, String operationId, String message,
                         String dashboardUrl, String sessionsUrl, String pendingAction, String issue) {
        this(state, displayName, email, accountUrl, environment, expiresAt, renewable, operationId, message,
                dashboardUrl, sessionsUrl, pendingAction, issue, null, java.util.Map.of());
    }
    public AccountStatus(String state, String displayName, String email, String accountUrl, String environment,
                         long expiresAt, boolean renewable, String operationId, String message,
                         String dashboardUrl, String sessionsUrl, String pendingAction) {
        this(state,displayName,email,accountUrl,environment,expiresAt,renewable,operationId,message,dashboardUrl,sessionsUrl,pendingAction,null);
    }
    public AccountStatus(String state, String displayName, String email, String accountUrl, String environment,
                         long expiresAt, boolean renewable, String operationId, String message) {
        this(state, displayName, email, accountUrl, environment, expiresAt, renewable, operationId, message, null, null, null);
    }
}
