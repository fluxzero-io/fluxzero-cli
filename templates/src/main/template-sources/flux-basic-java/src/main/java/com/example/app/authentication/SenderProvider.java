package com.example.app.authentication;

import com.example.app.user.api.model.UserProfile;
import io.fluxzero.common.MessageType;
import io.fluxzero.idp.client.JwtClaims;
import io.fluxzero.idp.client.TokenValidationException;
import io.fluxzero.idp.client.TokenValidationRequest;
import io.fluxzero.idp.client.TokenValidators;
import io.fluxzero.sdk.Fluxzero;
import io.fluxzero.sdk.common.HasMessage;
import io.fluxzero.sdk.common.serialization.DeserializingMessage;
import io.fluxzero.sdk.tracking.handling.authentication.AbstractUserProvider;
import io.fluxzero.sdk.tracking.handling.authentication.ResolvesUsersById;
import io.fluxzero.sdk.tracking.handling.authentication.User;
import io.fluxzero.sdk.web.WebRequest;

import java.util.Optional;

/**
 * Makes a {@link Sender} from a user ID, and names the system user.
 * <p>
 * Because of {@link ResolvesUsersById} a message stores only the ID of its sender. {@link #getUserById} loads the
 * user each time a message is handled, so a changed role counts from the next message on.
 * <p>
 * Browser requests are authenticated by the BFF library and mapped by {@link AppOidcUserMapper}. Without that
 * library, a web request with a bearer access token is validated here.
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

    @Override
    public User fromMessage(HasMessage message) {
        User user = super.fromMessage(message);
        if (user == null && message instanceof DeserializingMessage dm && dm.getMessageType() == MessageType.WEBREQUEST) {
            return bearerToken(dm).flatMap(SenderProvider::senderFromBearerToken).orElse(null);
        }
        return user;
    }

    private static Optional<String> bearerToken(DeserializingMessage message) {
        return WebRequest.getHeader(message.getMetadata(), "Authorization")
                .filter(header -> header.regionMatches(true, 0, "Bearer ", 0, 7))
                .map(header -> header.substring(7).trim())
                .filter(token -> !token.isBlank());
    }

    private static Optional<Sender> senderFromBearerToken(String token) {
        try {
            JwtClaims claims = TokenValidators.validate(TokenValidationRequest.accessToken(
                    token, AppAuthProperties.oidcTenantConfig()));
            return Optional.of(AppUsers.ensureAppUser(claims));
        } catch (TokenValidationException e) {
            return Optional.empty();
        }
    }
}
