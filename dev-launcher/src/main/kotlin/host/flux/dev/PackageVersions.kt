package host.flux.dev

import java.io.IOException
import java.io.StringReader
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.time.Duration
import javax.xml.XMLConstants
import javax.xml.parsers.DocumentBuilderFactory
import org.xml.sax.InputSource

/** Stable releases from Fluxzero Packages. Each artifact owns its offline cache. */
class PackageVersions(
    private val cacheDirectory: Path,
    private val messageSink: (String) -> Unit = { System.err.println(it) },
    private val metadataLoader: () -> String
) {
    fun resolve(major: Int, label: String, fallback: String? = null): String? {
        val minimum = fallback?.let { requireNotNull(StableVersion.parse(it)) }
        require(minimum == null || minimum.major == major)
        val cache = cacheDirectory.resolve("latest-major-$major.txt")
        val latest = try {
            val release = latestCompatible(metadataLoader(), major)
            check(minimum == null || release >= minimum)
            release.value
        } catch (_: Exception) {
            val cached = runCatching { StableVersion.parse(Files.readString(cache).trim()) }.getOrNull()
                ?.takeIf { it.major == major && (minimum == null || it >= minimum) }
            val version = cached?.value ?: fallback ?: return null
            val source = if (cached == null) "bundled" else "cached"
            messageSink("Could not check Fluxzero Packages for $label updates; using $source version $version.")
            return version
        }
        // A read-only home directory must not prevent use of a live release.
        try {
            Files.createDirectories(cache.parent)
            writeAtomically(cache, latest)
        } catch (_: IOException) {
            messageSink("Could not cache the $label version for offline use.")
        }
        return latest
    }

    private fun writeAtomically(target: Path, value: String) {
        val temporary = Files.createTempFile(target.parent, target.fileName.toString(), ".tmp")
        try {
            Files.writeString(temporary, value)
            Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
        } catch (_: java.nio.file.AtomicMoveNotSupportedException) {
            Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING)
        } finally {
            Files.deleteIfExists(temporary)
        }
    }

    companion object {
        private fun latestCompatible(metadata: String, supportedMajor: Int): StableVersion {
            val factory = DocumentBuilderFactory.newInstance().apply {
                setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
                setFeature("http://xml.org/sax/features/external-general-entities", false)
                setFeature("http://xml.org/sax/features/external-parameter-entities", false)
                setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "")
                setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "")
                isXIncludeAware = false
                isExpandEntityReferences = false
            }
            val document = factory.newDocumentBuilder().parse(InputSource(StringReader(metadata)))
            val versions = document.getElementsByTagName("versions").item(0)?.childNodes
                ?: error("Missing Maven release list")
            return (0 until versions.length)
                .map(versions::item)
                .filter { it.nodeName == "version" }
                .map { it.textContent.trim() }
                .mapNotNull(StableVersion::parse)
                .filter { it.major == supportedMajor }
                .maxOrNull()
                ?: error("Maven metadata does not contain a stable $supportedMajor.x release")
        }

        private val client by lazy {
            HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(2))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build()
        }

        fun download(artifact: String): String {
            val url = "$FLUXZERO_PACKAGES_REPOSITORY/$artifact/maven-metadata.xml"
            val request = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(3))
                .header("Accept", "application/xml")
                .GET()
                .build()
            val response = client.send(request, HttpResponse.BodyHandlers.ofString())
            check(response.statusCode() in 200..299) {
                "Fluxzero Packages metadata request failed with HTTP ${response.statusCode()}"
            }
            return response.body()
        }
    }
}

internal data class StableVersion(val value: String, val major: Int, val minor: Int, val patch: Int) :
    Comparable<StableVersion> {
    override fun compareTo(other: StableVersion): Int =
        compareValuesBy(this, other, StableVersion::major, StableVersion::minor, StableVersion::patch)

    companion object {
        private val pattern = Regex("(0|[1-9]\\d*)\\.(0|[1-9]\\d*)\\.(0|[1-9]\\d*)")

        fun parse(value: String): StableVersion? {
            val match = pattern.matchEntire(value) ?: return null
            return StableVersion(value, match.groupValues[1].toIntOrNull() ?: return null,
                                 match.groupValues[2].toIntOrNull() ?: return null,
                                 match.groupValues[3].toIntOrNull() ?: return null)
        }
    }
}
