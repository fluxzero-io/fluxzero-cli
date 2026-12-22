package com.example.app.user.api;

import com.example.app.authentication.RequiresRole;
import com.example.app.authentication.Role;
import com.example.app.authentication.UserId;
import com.example.app.user.api.model.UserDetails;
import com.example.app.user.api.model.UserProfile;
import io.fluxzero.sdk.persisting.eventsourcing.Apply;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

/** An administrator creates a user, with or without a role. */
@RequiresRole(Role.ADMIN)
public record CreateUser(@NotNull UserId userId, @NotNull @Valid UserDetails details, Role role) {
    @Apply
    UserProfile apply() {
        return new UserProfile(userId, details, role);
    }
}
