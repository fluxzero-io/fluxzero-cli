package host.flux.dev

import java.nio.file.Path

internal const val DEV_SERVER_GROUP_ID = "io.fluxzero.tools"
internal const val DEV_SERVER_ARTIFACT_ID = "fluxzero-dev-server"
internal const val SUPPORTED_DEV_SERVER_MAJOR = 1
internal const val FLUXZERO_PACKAGES_REPOSITORY = "https://packages.fluxzero.io/maven"

class DevServerVersionResolver(
    private val metadataLoader: () -> String = { PackageVersions.download("io/fluxzero/tools/fluxzero-dev-server") },
    private val cacheDirectory: Path = defaultDevServerCacheDirectory(),
    private val messageSink: (String) -> Unit = { System.err.println(it) }
) {
    constructor(metadataLoader: () -> String, messageSink: (String) -> Unit) :
        this(metadataLoader, defaultDevServerCacheDirectory(), messageSink)

    fun latestCompatible(): String =
        PackageVersions(cacheDirectory, messageSink, metadataLoader).resolve(SUPPORTED_DEV_SERVER_MAJOR, "dev server")
            ?: throw IllegalStateException(
                "Could not determine the latest compatible Fluxzero dev server " +
                    "$SUPPORTED_DEV_SERVER_MAJOR.x release. Set --dev-server-version or " +
                    "FLUXZERO_DEV_SERVER_VERSION when working offline."
            )
}
