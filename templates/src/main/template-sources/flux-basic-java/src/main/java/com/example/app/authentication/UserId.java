package com.example.app.authentication;

import com.example.app.user.api.model.UserProfile;
import io.fluxzero.sdk.modeling.Id;
import io.fluxzero.sdk.tracking.handling.authentication.SenderId;

/**
 * The typed ID of a user. Because of {@code @SenderId}, a {@code UserId} parameter of an {@code @Apply},
 * {@code @AssertLegal} or handler method receives the ID of the user who sent the message.
 */
@SenderId
public class UserId extends Id<UserProfile> {
    public UserId(String id) {
        super(id);
    }
}
