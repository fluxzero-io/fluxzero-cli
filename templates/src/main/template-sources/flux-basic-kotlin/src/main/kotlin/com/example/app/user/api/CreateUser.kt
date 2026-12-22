package com.example.app.user.api

import com.example.app.authentication.RequiresRole
import com.example.app.authentication.Role
import com.example.app.authentication.UserId
import com.example.app.user.api.model.UserDetails
import com.example.app.user.api.model.UserProfile
import io.fluxzero.sdk.persisting.eventsourcing.Apply
import jakarta.validation.Valid
import jakarta.validation.constraints.NotNull

/** An administrator creates a user, with or without a role. */
@RequiresRole(Role.ADMIN)
data class CreateUser(
    @field:NotNull val userId: UserId,
    @field:NotNull @field:Valid val details: UserDetails,
    val role: Role?
) {
    @Apply
    fun apply() = UserProfile(userId, details, role)
}
