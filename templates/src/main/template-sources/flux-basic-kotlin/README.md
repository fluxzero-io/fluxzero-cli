# Fluxzero Base Kotlin Project

This is a foundation project for Fluxzero applications. It serves as a base for developers and agents to build new applications.

This generated starter is intentionally generic. Replace or remove the example user mapping, authentication, endpoints,
tests, and frontend according to the requirements of the application you are building.

## What's Included

A foundational application with the following features already configured:
- **User Mapping**: Minimal example users for authenticated sessions and RBAC
- **Authentication**: Fluxzero IDP BFF login flow, session cookie, and role-based access control (RBAC)
- **Fluxzero Integration**: Pre-configured automated development environment

## Quick Start

Install the Fluxzero CLI and start the complete development environment:

```bash
fz dev
```

This starts:
- the embedded Fluxzero runtime and proxy
- the managed local identity provider
- the Spring Boot application, with rolling replacement after source changes
- affected tests in the background

Fluxzero Cloud and the dev server supply the issuer, application identity and key material.
The BFF library owns login, encrypted shared sessions, refresh, CSRF and logout.
`AppOidcUserMapper` implements `FluxzeroOidcUserMapper` and maps the verified `FluxzeroOidcUser` to the
application's `Sender` using typed name and email accessors. It is discovered through
`META-INF/services/io.fluxzero.idp.bff.OidcUserMapper`. The template ignores the request parameter;
applications may use it for policies such as explicitly authorized impersonation. A person who signs in for
the first time registers a profile without a role, with the `RegisterUser` command; keep that only when anyone
who can sign in may have an account.

`SenderProvider` implements `ResolvesUsersById`: a message stores only the ID of its sender, and the provider
loads the role from the `UserProfile` each time a message is handled. A changed role therefore counts from the
next message on. Without the BFF library, `SenderProvider` also accepts explicit bearer tokens.
The `io.fluxzero.idp:test-support` dependency supplies the issuer for focused authentication tests.

Set `fluxzero.auth.oidc.disabled=true` to opt out. A custom callback path via
`fluxzero.auth.oidc.redirect-uri` requires an application handler calling `OidcIntegration.callback`.

Coding agents should use the installed Fluxzero plugin's `fluxzero-dev` MCP server. It starts or reuses this
environment and exposes cursored build, reload, problem, log, and test feedback. While it is active, do not run a
second wrapper build, test process, application, watcher, or continuous log command.

## API Endpoints

- **GET** `/api/auth` - Discover the application-specific browser helper
- **GET** `/auth/<applicationId>/login` - Start browser login and receive its callback
- **GET** `/auth/<applicationId>/session` - Current BFF session and CSRF token
- **POST** `/auth/<applicationId>/logout` - End the session, with origin and CSRF validation
- **GET** `/api/me` - Current application profile
- **GET** `/api/users` - List users: all of them for an administrator, otherwise the own profile
- **POST** `/api/users` - Create new user (administrators only)

## The Example

The `user` package shows the standard shape of a Fluxzero application:

- `UserProfile` is a `@Model`: an immutable value with an `@EntityId` of its typed ID, `UserId`.
- `CreateUser`, `RegisterUser` and `SetRole` are commands with an `@Apply` method. Fluxzero handles them without a
  handler class, stores the result and publishes the command as event. `@RequiresRole` says who may send a
  command, and an `@AssertLegal` method refuses one that is not allowed, with an error from `UserErrors`.
- `GetUsers` is a query that handles itself and limits its result by the sender.
- `UsersEndpoint` generates the ID, sends the command and returns the ID.
- The tests give earlier commands as JSON files and expect events, results or errors.

Source: `src/main/kotlin/com/example/app/`.

## Testing

The development environment automatically selects affected tests after changes. Run the `All tests` IDE
configuration or the project wrapper only for explicit full-suite, CI, or fallback verification.

## Deployment

The generated `.github/workflows/deploy-to-fluxzero-cloud.yml` matches the selected Maven or Gradle build. First,
create an organisation in [Fluxzero Dashboard](https://dashboard.fluxzero.io/) if you do not already have one. After
this repository is connected to that organisation on the Integrations page, run the workflow with a cluster and
application name. GitHub OIDC provides short-lived credentials, so no API-key secret or organisation id is required.

The workflow tests the project first, publishes a layered image with the Fluxzero build plugin, and deploys the same
immutable `sha-<commit>` tag. The plugin resolves the organisation namespace and pushes
`registry.fluxzero.io/<organisationId>/<artifactId>:<tag>`; the deploy action needs only the artifact id and tag.
