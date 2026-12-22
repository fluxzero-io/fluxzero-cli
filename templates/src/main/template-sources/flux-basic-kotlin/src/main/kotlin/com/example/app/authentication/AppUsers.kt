package com.example.app.authentication

import com.example.app.user.api.RegisterUser
import com.example.app.user.api.model.UserDetails
import io.fluxzero.idp.client.JwtClaims
import io.fluxzero.sdk.Fluxzero
import io.fluxzero.sdk.common.Message

internal object AppUsers {

    fun ensureAppUser(claims: JwtClaims): Sender = ensureAppUser(
        claims.issuer(), claims.subject(), claims.json().path("name").asText(null),
        claims.json().path("email").asText(null)
    )

    /**
     * Returns the application user of a signed-in person. A person who signs in for the first time registers a
     * profile without a role. Keep that only when anyone who can sign in may have an account.
     */
    fun ensureAppUser(issuer: String, subject: String, name: String?, email: String?): Sender {
        val userId = UserId(Fluxzero.idForName(issuer + "\n" + subject))
        var profile = Fluxzero.loadModel(userId).get()
        if (profile == null) {
            // The request has no sender yet, so the person registers as the user they are about to become.
            Fluxzero.sendCommandAndWait<Any?>(
                Message(RegisterUser(userId, UserDetails(displayName(subject, name, email), email)))
                    .addUser(Sender(userId, null))
            )
            profile = Fluxzero.loadModel(userId).get()
        }
        return Sender(userId, profile?.role)
    }

    private fun displayName(subject: String, name: String?, email: String?): String =
        name?.takeIf { it.isNotBlank() }
            ?: email?.takeIf { it.isNotBlank() }
            ?: subject
}
