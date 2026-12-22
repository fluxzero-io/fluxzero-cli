package com.example.app.user.api

import com.example.app.authentication.RequiresRole
import com.example.app.authentication.Role
import com.example.app.authentication.UserId
import com.example.app.user.api.model.UserProfile
import io.fluxzero.sdk.persisting.eventsourcing.Apply
import jakarta.validation.constraints.NotNull

@RequiresRole(Role.ADMIN)
data class SetRole(
    @field:NotNull val userId: UserId,
    val role: Role?
) {
    @Apply
    fun apply(profile: UserProfile) = profile.copy(role = role)
}
