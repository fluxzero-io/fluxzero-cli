package com.example.app.user.api

import io.fluxzero.sdk.tracking.handling.IllegalCommandException

object UserErrors {
    val notYourProfile = IllegalCommandException("You can only register your own profile")
}
