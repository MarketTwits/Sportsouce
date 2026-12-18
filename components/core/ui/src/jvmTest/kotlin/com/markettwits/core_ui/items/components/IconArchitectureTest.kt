package com.markettwits.core_ui.items.components

import java.io.File
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class IconArchitectureTest {
    private val iconPackage = Regex("""androidx\s*\.\s*compose\s*\.\s*material\s*\.\s*icons\b""")
    private val iconArtifact = Regex("""material[._-]?icons[._-]?(?:core|extended)""", RegexOption.IGNORE_CASE)

    @Test
    fun applicationAndTestsUseLocalVectors() {
        val root = File(checkNotNull(System.getProperty("sportsauce.repositoryRoot")))
        val sources = listOf("components", "instances").flatMap { parent ->
            root.resolve(parent).walkTopDown().onEnter { it.name != "build" }
                .filter { it.extension == "kt" && "/src/" in it.invariantSeparatorsPath }.toList()
        }
        assertTrue(sources.isNotEmpty())
        val violations = sources.filter { file -> iconPackage.containsMatchIn(file.readText().replace("`", "")) }
        assertTrue(violations.isEmpty(), "Use SauceIcons in ${violations.map { it.relativeTo(root) }}")
    }

    @Test
    fun buildScriptsAndVersionCatalogsDoNotRestoreMaterialIcons() {
        val root = File(checkNotNull(System.getProperty("sportsauce.repositoryRoot")))
        val scripts = root.walkTopDown()
            .onEnter { it.name !in setOf(".git", ".gradle", ".idea", ".kotlin", "build", "node_modules", "tmp") }
            .filter { it.name.endsWith(".gradle.kts") || it.name.endsWith(".gradle") || it.name.endsWith(".toml") }
            .toList()
        assertTrue(root.resolve("gradle/libs.versions.toml") in scripts)
        for (file in scripts) {
            assertFalse(iconArtifact.containsMatchIn(file.readText()), "Legacy icon dependency in ${file.relativeTo(root)}")
        }
    }

    @Test
    fun detectsAliasesWildcardsQualifiedCallsAndGradleAccessors() {
        val pkg = "androidx.compose.material." + "icons"
        for (source in listOf("import $pkg.filled.*", "import $pkg.Icons as UI", "$pkg.Icons.Filled.Close")) {
            assertTrue(iconPackage.containsMatchIn(source))
        }
        assertFalse(iconPackage.containsMatchIn("import androidx.compose.material3.Icon"))
        for (dependency in listOf("material-icons-extended", "compose.materialIconsExtended", "libs.compose.material.icons.core")) {
            assertTrue(iconArtifact.containsMatchIn(dependency))
        }
    }
}
