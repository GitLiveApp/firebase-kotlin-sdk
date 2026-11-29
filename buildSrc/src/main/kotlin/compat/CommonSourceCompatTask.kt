package compat

import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction

/**
 * Fails if a member that `api/android-sdk-compat.txt` counts as available, or declares deprecated, is not in the module's
 * klib ABI dump (`api/<module>.klib.api`), and so not visible to common code. See [CommonSourceCompat].
 */
abstract class CommonSourceCompatTask : DefaultTask() {

    @get:Input
    abstract val moduleName: Property<String>

    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val reportFile: RegularFileProperty

    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val klibDump: RegularFileProperty

    @TaskAction
    fun run() {
        val dump = klibDump.get().asFile
        val api = KlibApiParser.parse(dump.readText())
        if (api.classes.isEmpty()) {
            // binary-compatibility-validator writes an empty dump when none of the module's non-JVM targets builds on this host.
            logger.lifecycle("${dump.relativeTo(project.rootDir)} has no declarations (the module's non-JVM targets do not build on this host); skipping the common-code visibility check")
            return
        }
        val missing = CommonSourceCompat.check(reportFile.get().asFile.readText(), api)
        if (missing.isNotEmpty()) {
            throw GradleException(
                "${missing.size} Android SDK member(s) that ${reportFile.get().asFile.relativeTo(project.rootDir)} counts as available, or declares deprecated, " +
                    "are not visible to common code (not in ${dump.relativeTo(project.rootDir)}; targets ${api.targets}):\n" +
                    missing.joinToString("\n") { "  $it" } +
                    "\nDeclare them in commonMain (or a source set every non-JVM target shares), or exclude them in api/android-sdk/exclusions.txt; " +
                    "if the klib dump is stale, run ./gradlew :${moduleName.get()}:klibApiDump",
            )
        }
        logger.lifecycle("Every member ${reportFile.get().asFile.name} counts as available or deprecated is visible to common code (klib targets ${api.targets})")
    }
}
