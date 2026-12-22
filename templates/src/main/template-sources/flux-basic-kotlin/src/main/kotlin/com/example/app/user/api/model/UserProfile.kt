package com.example.app.user.api.model

import com.example.app.authentication.Role
import com.example.app.authentication.UserId
import io.fluxzero.sdk.modeling.EntityId
import io.fluxzero.sdk.modeling.Model

@Model(searchable = true)
data class UserProfile(
    @EntityId val userId: UserId,
    val details: UserDetails,
    val role: Role?
)
