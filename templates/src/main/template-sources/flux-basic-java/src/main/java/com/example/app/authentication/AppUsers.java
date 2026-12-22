package com.example.app.authentication;

import com.example.app.user.api.RegisterUser;
import com.example.app.user.api.model.UserDetails;
import com.example.app.user.api.model.UserProfile;
import io.fluxzero.idp.client.JwtClaims;
import io.fluxzero.sdk.Fluxzero;
import io.fluxzero.sdk.common.Message;

final class AppUsers {
    private AppUsers() {
    }

    static Sender ensureAppUser(JwtClaims claims) {
        return ensureAppUser(claims.issuer(), claims.subject(), claims.json().path("name").asText(null),
                claims.json().path("email").asText(null));
    }

    /**
     * Returns the application user of a signed-in person. A person who signs in for the first time registers a
     * profile without a role. Keep that only when anyone who can sign in may have an account.
     */
    static Sender ensureAppUser(String issuer, String subject, String name, String email) {
        UserId userId = new UserId(Fluxzero.idForName(issuer + "\n" + subject));
        UserProfile profile = Fluxzero.loadModel(userId).get();
        if (profile == null) {
            // The request has no sender yet, so the person registers as the user they are about to become.
            Fluxzero.sendCommandAndWait(new Message(
                    new RegisterUser(userId, new UserDetails(displayName(subject, name, email), email)))
                                                .addUser(new Sender(userId, null)));
            profile = Fluxzero.loadModel(userId).get();
        }
        return new Sender(userId, profile == null ? null : profile.role());
    }

    private static String displayName(String subject, String name, String email) {
        if (name != null && !name.isBlank()) return name;
        return email == null || email.isBlank() ? subject : email;
    }
}
