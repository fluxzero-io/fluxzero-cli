package com.example.app.user;

import com.example.app.user.api.GetUsers;
import com.example.app.user.api.UserErrors;
import io.fluxzero.sdk.modeling.ModelErrors;
import io.fluxzero.sdk.test.TestFixture;
import io.fluxzero.sdk.tracking.handling.NotFoundException;
import io.fluxzero.sdk.tracking.handling.authentication.UnauthorizedException;
import org.junit.jupiter.api.Test;

/**
 * A command without {@code ByUser} is sent as the system user, who is an administrator. A user ID without a
 * profile is a signed-in user without a role.
 */
class UserTest {

    final TestFixture fixture = TestFixture.create();

    @Test
    void createUser() {
        fixture.whenCommand("/user/create-user.json")
                .expectEvents("/user/create-user.json");
    }

    @Test
    void userCannotBeCreatedTwice() {
        fixture.givenCommands("/user/create-user.json")
                .whenCommand("/user/create-user.json")
                .expectExceptionalResult(ModelErrors.ALREADY_EXISTS_EXCEPTION);
    }

    @Test
    void onlyAdminsCreateUsers() {
        fixture.whenCommandByUser("viewer", "/user/create-admin.json")
                .expectExceptionalResult(UnauthorizedException.class);
    }

    @Test
    void registerOwnProfile() {
        fixture.whenCommandByUser("viewer", "/user/register-user.json")
                .expectEvents("/user/register-user.json");
    }

    @Test
    void profileOfSomeoneElseCannotBeRegistered() {
        fixture.whenCommandByUser("other", "/user/register-user.json")
                .expectExceptionalResult(UserErrors.notYourProfile);
    }

    @Test
    void registeringAgainChangesNothing() {
        fixture.givenCommands("/user/create-admin.json")
                .whenCommandByUser("admin", "/user/register-admin.json")
                .expectNoEvents();
    }

    @Test
    void setRole() {
        fixture.givenCommands("/user/create-user.json")
                .whenCommand("/user/make-admin.json")
                .expectEvents("/user/make-admin.json");
    }

    @Test
    void onlyAdminsSetRoles() {
        fixture.givenCommands("/user/create-user.json")
                .whenCommandByUser("viewer", "/user/make-admin.json")
                .expectExceptionalResult(UnauthorizedException.class);
    }

    @Test
    void roleOfUnknownUserCannotBeSet() {
        fixture.whenCommand("/user/set-role-of-unknown-user.json")
                .expectExceptionalResult(NotFoundException.class);
    }

    @Test
    void newRoleCountsFromTheNextMessage() {
        fixture.givenCommands("/user/create-user.json", "/user/make-admin.json")
                .whenCommandByUser("viewer", "/user/create-admin.json")
                .expectEvents("/user/create-admin.json");
    }

    @Test
    void adminsFindAllUsers() {
        fixture.givenCommands("/user/create-user.json", "/user/create-admin.json")
                .whenQueryByUser("admin", new GetUsers())
                .expectResult(users -> users.size() == 2);
    }

    @Test
    void othersFindOnlyTheirOwnProfile() {
        fixture.givenCommands("/user/create-user.json", "/user/create-admin.json")
                .whenQueryByUser("viewer", new GetUsers())
                .expectResult("/user/viewer-profiles.json");
    }
}
