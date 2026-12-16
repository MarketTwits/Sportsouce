package com.markettwits.core_ui.items.components

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

class IconArchitectureTest {
    @Test
    fun onlyExistingReferencesToTheLegacyIconLibraryAreAllowed() {
        val root = File(checkNotNull(System.getProperty("sportsauce.repositoryRoot")))
        val expected = checkNotNull(javaClass.getResource("/legacy-icons.txt")).readText().lines().filter(String::isNotBlank)
        val actual = listOf("components", "instances").flatMap { parent ->
            root.resolve(parent).walkTopDown().onEnter { it.name != "build" }
                .filter { it.extension == "kt" && "/src/" in it.invariantSeparatorsPath }
                .mapNotNull { file ->
                    val text = file.readText()
                    val imports = Regex("""(?m)^import androidx\.compose\.material\.icons\.(\S+)""")
                        .findAll(text).map { "import:" + it.groupValues[1] }
                    val calls = Regex("""\bIcons\.((?:AutoMirrored\.)?(?:Default|Filled|Outlined|Rounded|Sharp|TwoTone)\.\w+)""")
                        .findAll(text).map { it.groupValues[1] }
                    val usages = (imports + calls).sorted().toList()
                    val path = file.relativeTo(root).invariantSeparatorsPath
                    check(!Regex("""androidx\s*\.\s*compose\s*\.\s*material\s*\.\s*icons\b""")
                        .containsMatchIn(text.lineSequence().filterNot { it.startsWith("import androidx.compose.material." + "icons.") && " as " !in it }.joinToString("\n"))) { path }
                    if (usages.isEmpty()) null else "$path ${usages.joinToString(" ")}"
                }.toList()
        }.sorted()
        assertEquals(expected, actual, "Use SauceIcons and remove migrated entries from legacy-icons.txt")
    }
}
