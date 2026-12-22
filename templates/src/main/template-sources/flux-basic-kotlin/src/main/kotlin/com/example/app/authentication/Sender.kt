package com.example.app.authentication

import io.fluxzero.sdk.tracking.handling.authentication.User

/** The user as handlers see it: the ID and what authorization needs. */
data class Sender(val userId: UserId, val role: Role?) : User {

    companion object {
        @JvmStatic
        val system = Sender(UserId("system"), Role.ADMIN)
    }

    override fun id(): String = userId.toString()

    fun hasRole(role: Role): Boolean = role.matches(this.role)

    override fun hasRole(role: String): Boolean = hasRole(Role.valueOf(role))
}
