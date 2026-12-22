package com.example.app.authentication

import io.fluxzero.sdk.Fluxzero
import io.fluxzero.sdk.tracking.handling.authentication.AbstractUserProvider
import io.fluxzero.sdk.tracking.handling.authentication.ResolvesUsersById
import io.fluxzero.sdk.tracking.handling.authentication.User

/**
 * Makes a [Sender] from a user ID, and names the system user.
 *
 * Because of [ResolvesUsersById] a message stores only the ID of its sender. [getUserById] loads the user each
 * time a message is handled, so a changed role counts from the next message on.
 *
 * Browser requests are authenticated by the BFF library and mapped by [AppOidcUserMapper].
 */
open class SenderProvider : AbstractUserProvider(Sender::class.java), ResolvesUsersById {

    override fun getUserById(id: Any): User {
        val userId = UserId(id.toString())
        // An ID without a profile gives a user without a role: signed in, but refused wherever a role is required.
        return Sender(userId, Fluxzero.loadModel(userId).get()?.role)
    }

    override fun getSystemUser(): User = Sender.system
}
