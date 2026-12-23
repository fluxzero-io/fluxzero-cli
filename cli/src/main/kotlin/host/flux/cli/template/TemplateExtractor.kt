package host.flux.cli.template

import host.flux.templates.services.ClasspathTemplateService
import java.nio.file.Path

class TemplateExtractor(resourceRoot: String = "/templates") {
    private val templates = ClasspathTemplateService(resourceRoot)

    fun extract(templateName: String, targetDir: Path) = templates.extractTemplate(templateName, targetDir)

    fun listTemplates(): List<String> = templates.listTemplates().map { it.name }
}
