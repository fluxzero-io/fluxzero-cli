package com.example.app.authentication;

import com.example.app.user.api.model.UserProfile;
import io.fluxzero.sdk.Fluxzero;
import io.fluxzero.sdk.tracking.handling.authentication.AbstractUserProvider;
import io.fluxzero.sdk.tracking.handling.authentication.ResolvesUsersById;
import io.fluxzero.sdk.tracking.handling.authentication.User;

/**
 * Makes a {@link Sender} from a user ID, and names the system user.
 * <p>
 * Because of {@link ResolvesUsersById} a message stores only the ID of its sender. {@link #getUserById} loads the
 * user each time a message is handled, so a changed role counts from the next message on.
 * <p>
 * Browser requests are authenticated by the BFF library and mapped by {@link AppOidcUserMapper}.
 */
public class SenderProvider extends AbstractUserProvider implements ResolvesUsersById {

    public SenderProvider() {
        super(Sender.class);
    }

    @Override
    public User getUserById(Object id) {
        UserId userId = new UserId(id.toString());
        UserProfile profile = Fluxzero.loadModel(userId).get();
        // An ID without a profile gives a user without a role: signed in, but refused wherever a role is required.
        return new Sender(userId, profile == null ? null : profile.role());
    }

    @Override
    public User getSystemUser() {
        return Sender.system;
    }
}
