package com.example.app.user.api

import com.example.app.authentication.Role
import com.example.app.authentication.Sender
import com.example.app.user.api.model.UserProfile
import io.fluxzero.sdk.Fluxzero
import io.fluxzero.sdk.tracking.handling.HandleQuery
import io.fluxzero.sdk.tracking.handling.Request

/** An administrator finds all users; anyone else finds only their own profile. */
data class GetUsers(val dummy: Unit = Unit) : Request<List<UserProfile>> {
    @HandleQuery
    fun handle(sender: Sender): List<UserProfile> {
        var search = Fluxzero.search(UserProfile::class.java)
        if (!sender.hasRole(Role.ADMIN)) {
            search = search.match(sender.userId, "userId")
        }
        return search.fetch(100, UserProfile::class.java)
    }
}
