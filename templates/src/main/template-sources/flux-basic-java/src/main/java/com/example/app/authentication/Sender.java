package com.example.app.authentication;

import io.fluxzero.sdk.tracking.handling.authentication.User;
import lombok.NonNull;

/** The user as handlers see it: the ID and what authorization needs. */
public record Sender(@NonNull UserId userId, Role role) implements User {

    public static final Sender system = new Sender(new UserId("system"), Role.ADMIN);

    @Override
    public String id() {
        return userId.toString();
    }

    public boolean hasRole(Role role) {
        return role.matches(this.role);
    }

    @Override
    public boolean hasRole(String role) {
        return hasRole(Role.valueOf(role));
    }
}
