package com.example.app.user

import com.example.app.authentication.Sender
import com.example.app.authentication.UserId
import com.example.app.user.api.CreateUser
import com.example.app.user.api.model.UserProfile
import io.fluxzero.sdk.test.TestFixture
import io.fluxzero.sdk.tracking.handling.authentication.UnauthenticatedException
import io.fluxzero.sdk.tracking.handling.authentication.UnauthorizedException
import io.fluxzero.sdk.tracking.handling.authentication.User
import org.junit.jupiter.api.Test

class UsersEndpointTest {

    private val fixture = TestFixture.create(UsersEndpoint())

    @Test
    fun createUser() {
        fixture.whenPostByUser(Sender.system, "/api/users", "/user/create-user-request.json")
            .expectResult(UserId::class.java)
            .expectEvents(CreateUser::class.java)
    }

    @Test
    fun onlyAdminsCreateUsers() {
        fixture.whenPostByUser("viewer", "/api/users", "/user/create-user-request.json")
            .expectExceptionalResult(UnauthorizedException::class.java)
    }

    @Test
    fun requestWithoutUserIsRefused() {
        fixture.whenGetByUser(null as User?, "/api/users")
            .expectExceptionalResult(UnauthenticatedException::class.java)
    }

    @Test
    fun getUsers() {
        fixture.givenPostByUser(Sender.system, "/api/users", "/user/create-user-request.json")
            .whenGetByUser(Sender.system, "/api/users")
            .expectResult<List<UserProfile>> { r: List<UserProfile> -> r.size == 1 }
    }

    @Test
    fun openApiDocumentsUsersEndpoint() {
        fixture.whenGet("/api/openapi.json")
            .expectWebResult { response ->
                val payload: String = response.getPayloadAs(String::class.java)
                response.status == 200 &&
                    response.contentType == "application/json" &&
                    payload.contains("User Management API") &&
                    payload.contains("\"/api/users\"") &&
                    payload.contains("\"createUser\"") &&
                    payload.contains("\"getUsers\"")
            }
    }
}
