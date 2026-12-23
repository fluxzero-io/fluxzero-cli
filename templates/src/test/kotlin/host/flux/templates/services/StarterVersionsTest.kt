package host.flux.templates.services

import host.flux.templates.models.BuildSystem
import host.flux.templates.models.ScaffoldProject
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import kotlin.io.path.readText
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertTrue

class StarterVersionsTest {
    @TempDir
    lateinit var workspace: Path

    private val sdk = System.getProperty("templateSdkVersion")
    private val idp = System.getProperty("templateIdpVersion")

    @Test
    fun `new projects pin the latest stable versions while existing projects keep theirs`() {
        val first = generate("first", BuildSystem.MAVEN) { artifact ->
            when (artifact) {
                "io/fluxzero/fluxzero-bom" -> metadata("3.0.0", "2.1000.10", "2.1000.9", "2.1001.0-RC1")
                "io/fluxzero/idp/client-bff" -> metadata("0.1000.1", "1.0.0", "0.1000.2-SNAPSHOT")
                else -> throw AssertionError(artifact)
            }
        }
        val next = generate("next", BuildSystem.GRADLE) { artifact ->
            if (artifact.endsWith("fluxzero-bom")) metadata("2.1000.11") else error("offline")
        }
        assertContains(first.resolve("pom.xml").readText(), "<fluxzero.version>2.1000.10</fluxzero.version>")
        assertContains(first.resolve("pom.xml").readText(), "<fluxzero-idp.version>0.1000.1</fluxzero-idp.version>")
        assertContains(next.resolve("build.gradle.kts").readText(), "val fluxzeroVersion = \"2.1000.11\"")
        assertContains(next.resolve("build.gradle.kts").readText(), "val fluxzeroIdpVersion = \"0.1000.1\"")
    }

    @Test
    fun `an empty cache and unsupported or outdated releases use the bundled pair`() {
        val project = generate("offline", BuildSystem.MAVEN) { artifact ->
            if (artifact.endsWith("fluxzero-bom")) metadata("2.0.0", "3.0.0") else error("offline")
        }
        val pom = project.resolve("pom.xml").readText()
        assertContains(pom, "<fluxzero.version>$sdk</fluxzero.version>")
        assertContains(pom, "<fluxzero-idp.version>$idp</fluxzero-idp.version>")
    }

    private fun generate(name: String, build: BuildSystem, load: (String) -> String): Path {
        val versions = StarterVersions(workspace.resolve("cache"), bundledOnly = false, metadata = load)
        val service = ScaffoldService(ClasspathTemplateService(versions = versions))
        val result = service.scaffoldProject(ScaffoldProject(
            template = "flux-basic-java", name = name, outputDir = workspace.toString(), buildSystem = build
        ))
        assertTrue(result.success, result.message)
        return Path.of(result.outputPath!!)
    }

    private fun metadata(vararg versions: String): String =
        "<metadata><versioning><versions>" + versions.joinToString("") { "<version>$it</version>" } +
            "</versions></versioning></metadata>"
}
