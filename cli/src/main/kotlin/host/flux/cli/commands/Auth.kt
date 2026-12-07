package host.flux.cli.commands

import com.fasterxml.jackson.databind.ObjectMapper
import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.core.ProgramResult
import com.github.ajalt.clikt.core.subcommands
import com.github.ajalt.clikt.parameters.options.flag
import com.github.ajalt.clikt.parameters.options.option
import io.fluxzero.tools.account.AccountStatus
import io.fluxzero.tools.account.AccountException
import io.fluxzero.tools.account.LocalAccountService

class Auth : CliktCommand(name = "auth") {
    init { subcommands(AuthLogin(), AuthStatus(), AuthLogout()) }
    override fun help(context: Context) = "Sign in to optional Fluxzero account features"
    override fun run() = Unit
}

private class AuthLogin : CliktCommand(name = "login") {
    private val another by option("--use-another-account", help = "Request a fresh sign-in instead of reusing the browser session.").flag()
    private val json by option("--json", help = "Print account status as JSON. Credentials are never printed.").flag()
    override fun help(context: Context) = "Sign in using your browser; local development does not require an account"
    override fun run() {
        accountAction(json) { account ->
            account.startLogin(another)
            if (!json) echo("Opening your browser to sign in to Fluxzero…")
            val status = account.awaitLogin()
            if (status.issue() == "rate_limited" && status.retryAt() != null && status.message() != null) {
                accountError(mapOf("code" to "rate_limited", "retryAt" to status.retryAt(), "message" to status.message()), json)
            }
            printStatus(status, json)
            if (status.state() != "signed_in" || status.message() != null || status.retryAtByAction().containsKey("login")) throw ProgramResult(1)
        }
    }
}

private class AuthStatus : CliktCommand(name = "status") {
    private val check by option("--check", help = "Explicitly verify the remembered session with Fluxzero.").flag()
    private val json by option("--json", help = "Print non-secret account status as JSON.").flag()
    private val refresh by option("--refresh", help = "Explicitly renew an expired sign-in using secure storage.").flag()
    override fun help(context: Context) = "Read local account status without contacting Cloud or opening credential dialogs"
    override fun run() {
        accountAction(json) { account ->
            printStatus(if (check) account.checkSession(true) else if (refresh) account.refresh() else account.status(), json)
        }
    }
}

private class AuthLogout : CliktCommand(name = "logout") {
    private val json by option("--json", help = "Print non-secret account status as JSON.").flag()
    override fun help(context: Context) = "Sign out of CLI and Devboards on this computer"
    override fun run() { accountAction(json) { printStatus(it.logout(), json) } }
}

private fun CliktCommand.accountAction(json: Boolean, action: (LocalAccountService) -> Unit) {
    try { LocalAccountService.system().use(action) }
    catch (error: AccountException) { accountError(error.details(), json) }
    catch (error: IllegalArgumentException) { accountError(mapOf("code" to "configuration_unavailable", "message" to "Your account connection is not configured correctly. Check your account settings."), json) }
}

private fun CliktCommand.accountError(error: Map<String, Any>, json: Boolean): Nothing {
    if (json) echo(ObjectMapper().writeValueAsString(mapOf("error" to error)))
    else echo((error["retryAt"] as? Long)?.let(::retryMessage) ?: error["message"], err = true)
    throw ProgramResult(1)
}

private fun retryMessage(deadline: Long): String {
    val seconds = Math.ceilDiv((deadline - System.currentTimeMillis()).coerceAtLeast(0L), 1000L)
    return when (seconds) {
        0L -> "You can try your account request again now."
        1L -> "Too many account requests. Try again in 1 second."
        else -> "Too many account requests. Try again in $seconds seconds."
    }
}

private fun CliktCommand.printStatus(status: AccountStatus, json: Boolean) {
    if (json) { echo(ObjectMapper().writeValueAsString(status)); return }
    echo(status.message() ?: when (status.state()) {
        "signed_in" -> "Signed in as ${status.displayName() ?: "Fluxzero account"}."
        "signing_in" -> "Finish signing in in your browser."
        "sign_in_required" -> "Sign in again when you need Cloud access. Local development is available."
        "unavailable" -> "Account information is unavailable. You can keep working locally."
        else -> "Signed out. Local development is available."
    })
    status.retryAt()?.let { echo(retryMessage(it)) }
}
