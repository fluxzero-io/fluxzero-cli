package com.example.app.user.api.model;

import com.example.app.authentication.Role;
import com.example.app.authentication.UserId;
import io.fluxzero.sdk.modeling.EntityId;
import io.fluxzero.sdk.modeling.Model;
import lombok.With;

@Model(searchable = true)
@With
public record UserProfile(@EntityId UserId userId, UserDetails details, Role role) {
}
