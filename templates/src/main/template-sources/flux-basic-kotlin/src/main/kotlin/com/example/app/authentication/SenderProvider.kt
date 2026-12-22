package com.example.app.authentication

import io.fluxzero.common.MessageType
import io.fluxzero.idp.client.JwtClaims
import io.fluxzero.idp.client.TokenValidationException
import io.fluxzero.idp.client.TokenValidationRequest
import io.fluxzero.idp.client.TokenValidators
import io.fluxzero.sdk.Fluxzero
import io.fluxzero.sdk.common.HasMessage
import io.fluxzero.sdk.common.serialization.DeserializingMessage
import io.fluxzero.sdk.tracking.handling.authentication.AbstractUserProvider
import io.fluxzero.sdk.tracking.handling.authentication.ResolvesUsersById
import io.fluxzero.sdk.tracking.handling.authentication.User
import io.fluxzero.sdk.web.WebRequest

/**
 * Makes a [Sender] from a user ID, and names the system user.
 *
 * Because of [ResolvesUsersById] a message stores only the ID of its sender. [getUserById] loads the user each
 * time a message is handled, so a changed role counts from the next message on.
 *
 * Browser requests are authenticated by the BFF library and mapped by [AppOidcUserMapper]. Without that library,
 * a web request with a bearer access token is validated here.
 */
open class SenderProvider : AbstractUserProvider(Sender::class.java), ResolvesUsersById {

    override fun getUserById(id: Any): User {
        val userId = UserId(id.toString())
        // An ID without a profile gives a user without a role: signed in, but refused wherever a role is required.
        return Sender(userId, Fluxzero.loadModel(userId).get()?.role)
    }

    override fun getSystemUser(): User = Sender.system

    override fun fromMessage(message: HasMessage): User? {
        val user = super.fromMessage(message)
        if (user == null && message is DeserializingMessage && message.messageType == MessageType.WEBREQUEST) {
            return bearerToken(message)?.let { senderFromBearerToken(it) }
        }
        return user
    }

    private fun bearerToken(message: DeserializingMessage): String? {
        return WebRequest.getHeader(message.metadata, "Authorization")
            .filter { it.length >= 7 && it.substring(0, 7).equals("Bearer ", ignoreCase = true) }
            .map { it.substring(7).trim() }
            .filter { it.isNotBlank() }
            .orElse(null)
    }

    private fun senderFromBearerToken(token: String): Sender? {
        return try {
            val claims: JwtClaims = TokenValidators.validate(
                TokenValidationRequest.accessToken(token, AppAuthProperties.oidcTenantConfig())
            )
            AppUsers.ensureAppUser(claims)
        } catch (_: TokenValidationException) {
            null
        }
    }
}
