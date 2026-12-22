package com.example.app.user

import com.example.app.user.api.GetUsers
import com.example.app.user.api.UserErrors
import com.example.app.user.api.model.UserProfile
import io.fluxzero.sdk.modeling.ModelErrors
import io.fluxzero.sdk.test.TestFixture
import io.fluxzero.sdk.tracking.handling.NotFoundException
import io.fluxzero.sdk.tracking.handling.authentication.UnauthorizedException
import org.junit.jupiter.api.Test

/**
 * A command without `ByUser` is sent as the system user, who is an administrator. A user ID without a profile is a
 * signed-in user without a role.
 */
class UserTest {

    private val fixture = TestFixture.create()

    @Test
    fun createUser() {
        fixture.whenCommand("/user/create-user.json")
            .expectEvents("/user/create-user.json")
    }

    @Test
    fun userCannotBeCreatedTwice() {
        fixture.givenCommands("/user/create-user.json")
            .whenCommand("/user/create-user.json")
            .expectExceptionalResult(ModelErrors.ALREADY_EXISTS_EXCEPTION)
    }

    @Test
    fun onlyAdminsCreateUsers() {
        fixture.whenCommandByUser("viewer", "/user/create-admin.json")
            .expectExceptionalResult(UnauthorizedException::class.java)
    }

    @Test
    fun registerOwnProfile() {
        fixture.whenCommandByUser("viewer", "/user/register-user.json")
            .expectEvents("/user/register-user.json")
    }

    @Test
    fun profileOfSomeoneElseCannotBeRegistered() {
        fixture.whenCommandByUser("other", "/user/register-user.json")
            .expectExceptionalResult(UserErrors.notYourProfile)
    }

    @Test
    fun registeringAgainChangesNothing() {
        fixture.givenCommands("/user/create-admin.json")
            .whenCommandByUser("admin", "/user/register-admin.json")
            .expectNoEvents()
    }

    @Test
    fun setRole() {
        fixture.givenCommands("/user/create-user.json")
            .whenCommand("/user/make-admin.json")
            .expectEvents("/user/make-admin.json")
    }

    @Test
    fun onlyAdminsSetRoles() {
        fixture.givenCommands("/user/create-user.json")
            .whenCommandByUser("viewer", "/user/make-admin.json")
            .expectExceptionalResult(UnauthorizedException::class.java)
    }

    @Test
    fun roleOfUnknownUserCannotBeSet() {
        fixture.whenCommand("/user/set-role-of-unknown-user.json")
            .expectExceptionalResult(NotFoundException::class.java)
    }

    @Test
    fun newRoleCountsFromTheNextMessage() {
        fixture.givenCommands("/user/create-user.json", "/user/make-admin.json")
            .whenCommandByUser("viewer", "/user/create-admin.json")
            .expectEvents("/user/create-admin.json")
    }

    @Test
    fun adminsFindAllUsers() {
        fixture.givenCommands("/user/create-user.json", "/user/create-admin.json")
            .whenQueryByUser("admin", GetUsers())
            .expectResult { users: List<UserProfile> -> users.size == 2 }
    }

    @Test
    fun othersFindOnlyTheirOwnProfile() {
        fixture.givenCommands("/user/create-user.json", "/user/create-admin.json")
            .whenQueryByUser("viewer", GetUsers())
            .expectResult("/user/viewer-profiles.json")
    }
}
