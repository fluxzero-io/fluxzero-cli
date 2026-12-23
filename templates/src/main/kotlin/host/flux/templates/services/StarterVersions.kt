package host.flux.templates.services

import host.flux.dev.PackageVersions
import java.nio.file.Path
import java.util.Properties
import kotlin.io.path.isRegularFile
import kotlin.io.path.readText
import kotlin.io.path.writeText

/** Resolve once per project, before any user-supplied values are substituted. */
class StarterVersions(
    private val cache: Path = Path.of(System.getProperty("user.home"), ".fluxzero", "cache", "starters"),
    private val bundledOnly: Boolean = java.lang.Boolean.getBoolean("fluxzero.templates.bundled"),
    private val metadata: (String) -> String = { PackageVersions.download(it) }
) {
    internal fun applyTo(root: Path) {
        val sdk = resolve("sdk", "io/fluxzero/fluxzero-bom")
        val idp = resolve("idp", "io/fluxzero/idp/client-bff")
        for (file in listOf(root.resolve("pom.xml"), root.resolve("build.gradle.kts"))) {
            if (!file.isRegularFile(java.nio.file.LinkOption.NOFOLLOW_LINKS)) continue
            val build = file.readText()
                .replace("@fluxzeroSdkVersion@", sdk)
                .replace("@fluxzeroIdpVersion@", idp)
            file.writeText(build)
        }
    }

    private fun resolve(name: String, artifact: String): String {
        val fallback = requireNotNull(bundled.getProperty(name))
        if (bundledOnly) return fallback
        val resolver = PackageVersions(cache.resolve(name)) { metadata(artifact) }
        return requireNotNull(resolver.resolve(fallback.substringBefore('.').toInt(), artifact, fallback))
    }

    private companion object {
        val bundled = Properties().apply {
            checkNotNull(StarterVersions::class.java.getResourceAsStream("/templates/versions.properties")).use(::load)
        }
    }
}
