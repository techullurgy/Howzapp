package com.techullurgy.ktcbuild

import org.yaml.snakeyaml.Yaml
import java.io.File

/** One entry of a `dependencies:` list: a `$libs.x`, `$compose.x`, `../module`, or `group:artifact:version` reference. */
data class Dep(val ref: String, val exported: Boolean)

/**
 * The parts of a Kotlin Toolchain `module.yaml` (plus the `apply:`-ed templates from `ktc-templates/`) that the Gradle
 * build needs. The YAML stays the source of truth; this is only a reader.
 */
class ModuleConfig(
    val product: String,
    /** key: `dependencies`, `dependencies@android`, `test-dependencies`, `test-dependencies@jvm`, ... */
    val dependencies: Map<String, List<Dep>>,
    val androidNamespace: String?,
    val applicationId: String?,
    val serialization: Boolean,
    val compose: Boolean,
    val composeResourcesPackage: String?,
    val composeResourcesExposed: Boolean,
    val compilerPluginIds: Set<String>,
    val kspProcessors: List<String>,
    val kspOptions: Map<String, String>,
    val mainClass: String?,
    val testJvmArgs: List<String>,
) {
    fun deps(scope: String): List<Dep> = dependencies[scope].orEmpty()

    companion object {
        /** [repoRoot] is the folder holding `project.yaml` and `ktc-templates/`. */
        fun read(moduleDir: File, repoRoot: File): ModuleConfig {
            val module = load(File(moduleDir, "module.yaml"))
            val sources = mutableListOf<Map<String, Any?>>()
            @Suppress("UNCHECKED_CAST")
            for (template in (module["apply"] as? List<String>).orEmpty()) {
                val file = File(repoRoot, template.removePrefix("//"))
                if (file.isFile) sources += load(file)
            }
            sources += module

            val deps = linkedMapOf<String, MutableList<Dep>>()
            for (source in sources) {
                for ((key, value) in source) {
                    if (key == "dependencies" || key.startsWith("dependencies@") ||
                        key == "test-dependencies" || key.startsWith("test-dependencies@")
                    ) {
                        deps.getOrPut(key) { mutableListOf() } += parseDeps(value)
                    }
                }
            }

            fun settings(source: Map<String, Any?>, key: String = "settings") = asMap(source[key])
            val allSettings = sources.flatMap { s -> s.keys.filter { it == "settings" || it.startsWith("settings@") }.map { settings(s, it) } }

            val kotlinSettings = allSettings.map { asMap(it["kotlin"]) }
            val ksp = kotlinSettings.map { asMap(it["ksp"]) }
            val compose = allSettings.map { it["compose"] }.filterNotNull()
            val composeEnabled = compose.any { it == "enabled" || it == true || (it is Map<*, *> && it["enabled"] == true) }
            val resources = compose.filterIsInstance<Map<*, *>>().map { asMap(it["resources"]) }
            val android = allSettings.map { asMap(it["android"]) }
            val jvm = allSettings.map { asMap(it["jvm"]) }

            @Suppress("UNCHECKED_CAST")
            return ModuleConfig(
                product = (module["product"] as? String) ?: asMap(module["product"])["type"] as String,
                dependencies = deps,
                androidNamespace = android.firstNotNullOfOrNull { it["namespace"] as? String },
                applicationId = android.firstNotNullOfOrNull { it["applicationId"] as? String },
                serialization = kotlinSettings.any { it["serialization"] != null },
                compose = composeEnabled,
                composeResourcesPackage = resources.firstNotNullOfOrNull { it["packageName"] as? String },
                composeResourcesExposed = resources.any { it["exposedAccessors"] == true },
                compilerPluginIds = kotlinSettings
                    .flatMap { (it["compilerPlugins"] as? List<Map<String, Any?>>).orEmpty() }
                    .mapNotNull { it["id"] as? String }
                    .toSet(),
                kspProcessors = ksp.flatMap { (it["processors"] as? List<String>).orEmpty() },
                kspOptions = ksp.flatMap { asMap(it["processorOptions"]).entries }.associate { it.key to it.value.toString() },
                mainClass = jvm.firstNotNullOfOrNull { it["mainClass"] as? String },
                testJvmArgs = jvm.flatMap { (asMap(it["test"])["freeJvmArgs"] as? List<String>).orEmpty() },
            )
        }

        @Suppress("UNCHECKED_CAST")
        private fun load(file: File): Map<String, Any?> =
            file.reader().use { Yaml().load<Any?>(it) } as? Map<String, Any?> ?: emptyMap()

        @Suppress("UNCHECKED_CAST")
        private fun asMap(value: Any?): Map<String, Any?> = value as? Map<String, Any?> ?: emptyMap()

        private fun parseDeps(value: Any?): List<Dep> = (value as? List<*>).orEmpty().mapNotNull { item ->
            when (item) {
                is String -> Dep(item, exported = false)
                is Map<*, *> -> item.entries.single().let { Dep(it.key.toString(), exported = it.value == "exported") }
                else -> null
            }
        }
    }
}
