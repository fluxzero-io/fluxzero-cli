package com.example.app.authentication

import com.example.app.user.api.model.UserProfile
import io.fluxzero.sdk.modeling.Id
import io.fluxzero.sdk.tracking.handling.authentication.SenderId

/**
 * The typed ID of a user. Because of `@SenderId`, a `UserId` parameter of an `@Apply`, `@AssertLegal` or handler
 * method receives the ID of the user who sent the message.
 */
@SenderId
class UserId(id: String) : Id<UserProfile>(id)
