package com.example.app.user.api;

import com.example.app.authentication.UserId;
import com.example.app.user.api.model.UserDetails;
import com.example.app.user.api.model.UserProfile;
import io.fluxzero.sdk.modeling.AssertLegal;
import io.fluxzero.sdk.persisting.eventsourcing.Apply;
import jakarta.annotation.Nullable;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

/**
 * A person registers their own profile at the first sign-in. It needs no role and gives none: an administrator
 * assigns a role with {@link SetRole}.
 */
public record RegisterUser(@NotNull UserId userId, @NotNull @Valid UserDetails details) {
    /** The command carries the user ID because it is the ID of the profile; this rule ties it to the sender. */
    @AssertLegal
    void assertOwnProfile(UserId senderId) {
        if (!userId.equals(senderId)) {
            throw UserErrors.notYourProfile;
        }
    }

    /** A profile that already exists stays as it is, so two first requests at the same moment both succeed. */
    @Apply
    UserProfile apply(@Nullable UserProfile profile) {
        return profile == null ? new UserProfile(userId, details, null) : profile;
    }
}
