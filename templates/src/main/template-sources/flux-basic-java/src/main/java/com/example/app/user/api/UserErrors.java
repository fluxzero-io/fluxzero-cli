package com.example.app.user.api;

import io.fluxzero.sdk.tracking.handling.IllegalCommandException;

public interface UserErrors {
    IllegalCommandException notYourProfile = new IllegalCommandException("You can only register your own profile");
}
