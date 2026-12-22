package com.example.app.user.api;

import com.example.app.authentication.Role;
import com.example.app.authentication.Sender;
import com.example.app.user.api.model.UserProfile;
import io.fluxzero.sdk.Fluxzero;
import io.fluxzero.sdk.tracking.handling.HandleQuery;
import io.fluxzero.sdk.tracking.handling.Request;

import java.util.List;

/** An administrator finds all users; anyone else finds only their own profile. */
public record GetUsers() implements Request<List<UserProfile>> {
    @HandleQuery
    List<UserProfile> handle(Sender sender) {
        var search = Fluxzero.search(UserProfile.class);
        if (!sender.hasRole(Role.ADMIN)) {
            search = search.match(sender.userId(), "userId");
        }
        return search.fetch(100, UserProfile.class);
    }
}
