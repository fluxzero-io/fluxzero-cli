package com.example.app.user;

import com.example.app.authentication.Sender;
import com.example.app.authentication.UserId;
import com.example.app.user.api.CreateUser;
import com.example.app.user.api.model.UserProfile;
import io.fluxzero.sdk.test.TestFixture;
import io.fluxzero.sdk.tracking.handling.authentication.UnauthenticatedException;
import io.fluxzero.sdk.tracking.handling.authentication.UnauthorizedException;
import io.fluxzero.sdk.tracking.handling.authentication.User;
import org.junit.jupiter.api.Test;

import java.util.List;

class UsersEndpointTest {

    final TestFixture fixture = TestFixture.create(new UsersEndpoint());

    @Test
    void createUser() {
        fixture.whenPostByUser(Sender.system, "/api/users", "/user/create-user-request.json")
                .expectResult(UserId.class)
                .expectEvents(CreateUser.class);
    }

    @Test
    void onlyAdminsCreateUsers() {
        fixture.whenPostByUser("viewer", "/api/users", "/user/create-user-request.json")
                .expectExceptionalResult(UnauthorizedException.class);
    }

    @Test
    void requestWithoutUserIsRefused() {
        fixture.whenGetByUser((User) null, "/api/users")
                .expectExceptionalResult(UnauthenticatedException.class);
    }

    @Test
    void getUsers() {
        fixture.givenPostByUser(Sender.system, "/api/users", "/user/create-user-request.json")
                .whenGetByUser(Sender.system, "/api/users")
                .<List<UserProfile>>expectResult(r -> r.size() == 1);
    }

    @Test
    void openApiDocumentsUsersEndpoint() {
        fixture.whenGet("/api/openapi.json")
                .expectWebResult(response -> {
                    String payload = response.getPayloadAs(String.class);
                    return response.getStatus() == 200
                           && "application/json".equals(response.getContentType())
                           && payload.contains("User Management API")
                           && payload.contains("\"/api/users\"")
                           && payload.contains("\"createUser\"")
                           && payload.contains("\"getUsers\"");
                });
    }
}
