package com.markettwits.core_ui.items.components

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DesignSystemTokenArchitectureTest {
    @Test
    fun productionSourcesMatchTheExactRemainingLegacyReferences() {
        val root = File(checkNotNull(System.getProperty("sportsauce.repositoryRoot")))
        val settings = File(root, "settings.gradle.kts").readText()
        assertTrue(
            !Regex("""(?m)^\s*":components:starts:starts-schedule"\s*[,)]""").containsMatchIn(settings),
            "Migrate the schedule's remaining legacy references when restoring it to the build.",
        )
        val files = listOf("components", "instances").flatMap { directory ->
            File(root, directory).walkTopDown()
                .onEnter { it.name != "build" }
                .filter { it.extension == "kt" && productionSource.containsMatchIn(it.invariantSeparatorsPath) }
                .toList()
        }
        assertTrue(files.isNotEmpty(), "No production Kotlin sources found")
        val actual = files.mapNotNull { file ->
            val usages = counts(file.readText())
            if (usages.isEmpty()) null else file.relativeTo(root).invariantSeparatorsPath to usages
        }.toMap()
        val differences = (actual.keys + allowed.keys).sorted().flatMap { path ->
            val present = actual[path].orEmpty()
            val expected = allowed[path].orEmpty()
            (present.keys + expected.keys).sorted().mapNotNull { token ->
                val found = present[token] ?: 0
                val permitted = expected[token] ?: 0
                when {
                    found > permitted -> "$path: $token has $found occurrences ($permitted allowed)"
                    found < permitted -> "$path: reduce the allowlist for $token from $permitted to $found"
                    else -> null
                }
            }
        }
        assertTrue(
            differences.isEmpty(),
            "Use the shared design-system tokens and components:\n${differences.joinToString("\n")}",
        )
    }

    @Test
    fun countsLegacyTokensInImportsCallsReferencesAndTemplates() {
        val source = """
            import example.theme.SportSouceColor as OldColor
            import example.theme.*
            val color = SportSouceColor.Blue
            val sized = Modifier.noRippleClickable {}
            val emphasis = FontNunito.bold()
            val label = "${'$'}{legacyValue(FontNunito.regular())}"
            val loader = ::LoadingFullScreen
            example.LoadingFullScreen()
        """.trimIndent()
        assertEquals(
            mapOf("SportSouceColor" to 2, "noRippleClickable" to 1, "FontNunito" to 2, "LoadingFullScreen" to 2),
            counts(source),
        )
    }

    @Test
    fun allowsDocumentedCurrentTokensAndIgnoresPlainTextInAllDisplayModes() {
        for (dark in listOf(false, true)) {
            assertEquals(
                emptyMap(),
                counts("""
                    // Migration: SportSouceColor, FontNunito, noRippleClickable, LoadingFullScreen
                    /* Use the `FontNunito` migration guide. */
                    SauceTheme(darkTheme = $dark) {
                        CompositionLocalProvider(LocalHazeBlurStyle provides HazeBlurStyle { blurEnabled(false) }) {
                            Text(
                                "FontNunito",
                                color = SauceTheme.colors.textPrimary,
                                style = MaterialTheme.typography.titleLarge,
                                modifier = Modifier.sauceFocusOutline(interactions, SauceShapes.field, SauceTheme.colors.action)
                                    .padding(SauceSpacing.large)
                                    .heightIn(min = SauceSizes.touchTarget),
                            )
                        }
                    }
                """.trimIndent()),
            )
        }
    }

    private fun counts(source: String): Map<String, Int> =
        codeOrLiteral.findAll(source).flatMap { match ->
            when {
                match.value.startsWith('"') -> template.findAll(match.value)
                    .flatMap { legacyToken.findAll(it.value).map(MatchResult::value) }
                match.groupValues[1].isNotEmpty() -> sequenceOf(match.groupValues[1])
                else -> emptySequence()
            }
        }.groupingBy { it }.eachCount()

    private companion object {
        const val tokens = "SportSouceColor|FontNunito|noRippleClickable|LoadingFullScreen"
        val productionSource = Regex("/src/(?:[^/]*Main|main)/")
        val legacyToken = Regex("\\b(?:$tokens)\\b")
        val codeOrLiteral = Regex(
            "//[^\n]*|/\\*[\\s\\S]*?\\*/|\"\"\"[\\s\\S]*?\"\"\"|\"(?:\\\\.|[^\"\\\\])*\"|'(?:\\\\.|[^'\\\\])*'|\\b($tokens)\\b",
        )
        val template = Regex("(?<!\\\\)\\$(?:\\{[^}]*}|(?:$tokens)\\b)")

        // Only the archived schedule sources and their two remaining compatibility declarations.
        const val theme = "components/core/ui/src/commonMain/kotlin/com/markettwits/core_ui/items/theme"
        const val schedule = "components/starts/starts-schedule/src/commonMain/kotlin/com/markettwits/schedule/" +
            "schedule/presentation/components"
        val allowed = mapOf(
            "$theme/Color.kt" to mapOf("SportSouceColor" to 1),
            "$theme/Font.kt" to mapOf("FontNunito" to 1),
            "$schedule/detail/components/StartDetailScheduleContent.kt" to mapOf("FontNunito" to 2),
            "$schedule/list/StartsScheduleContent.kt" to mapOf("LoadingFullScreen" to 2),
            "$schedule/list/calendar_pager/StartsPagerCalendar.kt" to mapOf("FontNunito" to 2),
            "$schedule/list/common/calendar/CalendarDay.kt" to mapOf("FontNunito" to 2),
            "$schedule/list/common/calendar/CalendarHeaders.kt" to mapOf("FontNunito" to 2),
            "$schedule/list/common/calendar/CalendarSimpleTitle.kt" to mapOf("FontNunito" to 3),
            "$schedule/list/common/kind_of_sport_list_info/KindOfSportsInfoMapper.kt" to mapOf("SportSouceColor" to 7),
            "$schedule/list/common/kind_of_sport_list_info/KindOfSportsListInfo.kt" to mapOf("FontNunito" to 2),
            "$schedule/list/common/starts_list_info/StartsListInfo.kt" to mapOf("FontNunito" to 3),
            "$schedule/list/year_calendar/YearCalendar.kt" to mapOf("FontNunito" to 2),
        )
    }
}
