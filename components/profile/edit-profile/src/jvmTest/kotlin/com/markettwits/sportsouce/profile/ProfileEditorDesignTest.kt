package com.markettwits.sportsouce.profile

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.core_ui.items.theme.sauceColors
import com.markettwits.core_ui.items.components.dialog.SauceDialog
import com.markettwits.core_ui.items.components.navigation.LocalNavigationViewport
import com.markettwits.core_ui.items.components.navigation.LocalScrollContentBottomPadding
import com.markettwits.core_ui.items.components.navigation.NavigationViewport
import com.markettwits.sportsouce.edit_profile.about.presentation.components.EditProfileAboutContent
import com.markettwits.sportsouce.edit_profile.social_network.domain.UserSocialNetwork
import com.markettwits.sportsouce.edit_profile.social_network.presentation.components.ProfileSocialNetworkContent
import com.markettwits.sportsouce.edit_profile.about.presentation.store.EditProfileAboutStore
import com.markettwits.sportsouce.edit_profile.info.domain.models.UserData
import com.markettwits.sportsouce.edit_profile.info.presentation.components.EditProfileInfoFieldsContent
import com.markettwits.sportsouce.edit_profile.info.presentation.store.EditProfileInfoStore
import com.markettwits.sportsouce.edit_profile.menu.presentation.EditProfileScreen
import com.markettwits.sportsouce.edit_profile.menu.presentation.component.EditProfileMenuComponentComponent
import com.markettwits.sportsouce.edit_profile.menu.presentation.component.EditProfileMenuComponentComponent.OutPut
import com.markettwits.sportsouce.edit_profile.menu.presentation.components.*
import com.markettwits.sportsouce.edit_profile.sign_out.presentation.components.EditProfileSignOutContent
import com.markettwits.sportsouce.edit_profile.image.presentation.components.EditProfileImageScreenContent
import com.markettwits.sportsouce.edit_profile.image.presentation.store.EditProfileImageStore
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.LocalHazeBlurStyle
import java.io.File
import kotlin.test.*

@OptIn(ExperimentalComposeUiApi::class)
class ProfileEditorDesignTest {
    @Test fun emptyPersonalDataShowsExamplesAndCapitalizesUserInput() {
        for (dark in listOf(false, true)) {
            var user by mutableStateOf(UserData(1, "", "", "", "", "", "", "", ""))
            ImageComposeScene(390, 1250) {
                Palette(dark) {
                    EditProfileInfoFieldsContent(state = EditProfileInfoStore.State(userData = user),
                        onUserChange = { user = it }, onConsume = {}, onClickRetry = {}, onClickGoBack = {}, onClickSave = {})
                }
            }.use { scene ->
                scene.settle()
                fun texts() = scene.nodes().flatMap { it.config.getOrNull(SemanticsProperties.Text).orEmpty() }.map { it.text }
                assertTrue(texts().containsAll(listOf("Иван", "Иванов", "Иванович", "ДД.ММ.ГГГГ",
                    "+7 (900) 123-45-67", "Выберите город", "Выберите команду")), texts().toString())
                assertTrue(user.name.isEmpty())
                scene.save("profile-hints-$dark")
                val first = scene.nodes().first { it.config.contains(SemanticsActions.SetText) }
                assertTrue(first.config[SemanticsActions.RequestFocus].action!!.invoke())
                assertTrue(first.config[SemanticsActions.SetText].action!!.invoke(androidx.compose.ui.text.AnnotatedString("алёна")))
                scene.settle()
                assertEquals("Алёна", user.name)
                assertFalse("Иван" in texts())
            }
        }
    }

    @Test fun socialLogosKeepTheirLabelsAndKeyboardFieldsAtLargeFontSizes() {
        for (dark in listOf(false, true)) {
            ImageComposeScene(360, 1200, density = Density(1f, 1.5f)) {
                CompositionLocalProvider(LocalHazeBlurStyle provides HazeBlurStyle { blurEnabled(false) }) {
                    Palette(dark) { ProfileSocialNetworkContent(user = UserSocialNetwork("", "", "", "")) {} }
                }
            }.use { scene ->
                scene.settle()
                val labels = scene.nodes().flatMap { it.config.getOrNull(SemanticsProperties.Text).orEmpty() }.map { it.text }
                assertTrue(labels.containsAll(listOf("Telegram", "WhatsApp", "ВКонтакте", "Instagram")))
                val fields = scene.nodes().filter { it.config.contains(SemanticsActions.SetText) }
                assertEquals(4, fields.size)
                fields.forEach { assertTrue(it.config.contains(SemanticsActions.RequestFocus)) }
            }
        }
    }

    @Test fun editorRowsMatchSettingsTypographyAndSemanticDangerColor() {
        for (dark in listOf(false, true)) {
            ImageComposeScene(width = 390, height = 840) {
                Palette(dark) { EditProfileMenu(menu = profileMenu() + securityMenu(), onClickItem = {}) }
            }.use { scene ->
                scene.settle()
                listOf("Профиль", "Безопасность").forEach { headingText ->
                    val headingNode = scene.nodes().single {
                        it.config.getOrNull(SemanticsProperties.Text).orEmpty().any { t -> t.text == headingText }
                    }
                    assertTrue(
                        headingNode.config.contains(SemanticsProperties.Heading),
                        "Section heading '$headingText' must carry Heading semantics",
                    )
                }
                (profileMenu() + securityMenu()).filterIsInstance<MenuItem.Base>().forEach { item ->
                    val node = scene.nodes().single { it.config.getOrNull(SemanticsProperties.Text).orEmpty().any { t -> t.text == item.title } }
                    val layouts = mutableListOf<TextLayoutResult>()
                    assertTrue(node.config[SemanticsActions.GetTextLayoutResult].action!!.invoke(layouts))
                    assertEquals(1, layouts.single().lineCount, item.title)
                    val style = layouts.single().layoutInput.style
                    assertEquals(FontWeight.Medium, style.fontWeight)
                    assertEquals(if (item.isDangerZone) sauceColors(dark).danger.content else sauceColors(dark).textPrimary, style.color)
                }
                scene.save("profile-editor-menu-${if (dark) "dark" else "light"}")
            }
        }
    }

    @Test fun profileDialogsKeepActionsVisibleInShortWindowsAndIsolateRootInsets() {
        for (kind in listOf("about", "photo", "logout")) for (dark in listOf(false, true))
            for ((width, height, scale) in listOf(Triple(390, 840, 1f), Triple(640, 320, 2f), Triple(320, 480, 2f))) {
                var dismissed = 0
                var applied = 0
                ImageComposeScene(width = width, height = height, density = Density(1f, scale)) {
                    Palette(dark) {
                        CompositionLocalProvider(LocalNavigationViewport provides NavigationViewport(), LocalScrollContentBottomPadding provides 96.dp) {
                            SauceDialog(onDismissRequest = { dismissed++ }) {
                                assertNull(LocalNavigationViewport.current)
                                assertEquals(0.dp, LocalScrollContentBottomPadding.current)
                                when (kind) {
                                    "about" -> EditProfileAboutContent(EditProfileAboutStore.State(), { dismissed++ }, { applied++ }, {})
                                    "photo" -> EditProfileImageScreenContent(EditProfileImageStore.State(), { dismissed++ }, { applied++ })
                                    else -> EditProfileSignOutContent(dismiss = { dismissed++ }, apply = { applied++ })
                                }
                            }
                        }
                    }
                }.use { scene ->
                    scene.settle()
                    val cancel = scene.button("Отмена")
                    assertTrue(cancel.boundsInRoot.top >= 0 && cancel.boundsInRoot.bottom <= height)
                    assertTrue(cancel.boundsInRoot.height >= 48f)
                    if (kind != "photo") {
                        val primary = scene.button(if (kind == "about") "Сохранить" else "Выйти")
                        assertTrue(primary.boundsInRoot.top >= 0 && primary.boundsInRoot.bottom <= height)
                    }
                    val scroll = scene.nodes().first { it.config.contains(SemanticsActions.ScrollBy) }
                    assertTrue(scroll.config[SemanticsActions.ScrollBy].action!!.invoke(0f, 10000f))
                    scene.settle()
                    assertTrue(scene.button("Отмена").config[SemanticsActions.OnClick].action!!.invoke())
                    assertEquals(1, dismissed)
                    assertEquals(0, applied, "Dismiss must never save, pick a photo or sign out")
                    scene.assertTextFits()
                    scene.save("profile-dialog-$kind-${if (dark) "dark" else "light"}-$width-${(scale * 100).toInt()}")
                }
            }
    }

    @Test
    fun fullWidthSaveStaysOutsideTheFormAndLoadingCannotSubmitAgain() {
        for (width in listOf(320, 390)) for (scale in listOf(1f, 2f)) for (dark in listOf(false, true)) {
            val user = UserData(1, "Александра", "Иванова", "Женский", "01.01.2000", "", "79991234567", "Новосибирск", "")
            val state = mutableStateOf(EditProfileInfoStore.State(userData = user))
            var saved = 0
            var changed: UserData? = null
            ImageComposeScene(width = width, height = 800, density = Density(1f, scale)) {
                Palette(dark) { EditProfileInfoFieldsContent(state = state.value, onUserChange = { changed = it },
                    onConsume = {}, onClickRetry = {}, onClickGoBack = {}, onClickSave = { saved++ }) }
            }.use { scene ->
                scene.settle()
                val save = scene.button("Сохранить")
                assertEquals((width - 32).toFloat(), save.boundsInRoot.width, 1f)
                assertTrue(save.size.height >= 48)
                assertTrue(save.boundsInRoot.bottom <= 800)
                val originalBounds = save.boundsInRoot
                val name = scene.nodes().single { it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() == listOf("Имя") && it.config.contains(SemanticsActions.SetText) }
                assertTrue(name.config[SemanticsActions.SetText].action!!.invoke(androidx.compose.ui.text.AnnotatedString("Анна")))
                scene.settle()
                assertEquals(user.copy(name = "Анна"), changed)
                val patronymic = scene.nodes().single {
                    it.config.getOrNull(SemanticsProperties.ContentDescription) == listOf("Отчество (необязательно)") &&
                        it.config.contains(SemanticsActions.SetText)
                }
                assertTrue(patronymic.config[SemanticsActions.SetText].action!!.invoke(androidx.compose.ui.text.AnnotatedString("ивановна")))
                scene.settle()
                assertEquals(user.copy(patronymic = "Ивановна"), changed)
                val scroll = scene.nodes().first { it.config.contains(SemanticsProperties.VerticalScrollAxisRange) }
                assertTrue(scroll.config[SemanticsActions.ScrollBy].action!!.invoke(0f, 10000f))
                scene.settle()
                val team = scene.nodes().first { it.config.getOrNull(SemanticsProperties.Text).orEmpty().any { it.text == "Команда" } }
                assertTrue(team.boundsInRoot.bottom <= scene.button("Сохранить").boundsInRoot.top,
                    "Last selector must remain above the save footer after scrolling")
                assertTrue(scene.button("Сохранить").config[SemanticsActions.OnClick].action!!.invoke())
                assertEquals(1, saved)
                state.value = state.value.copy(isLoading = true)
                scene.settle()
                assertTrue(scene.button("Сохранить").config.contains(SemanticsProperties.Disabled))
                assertEquals(originalBounds, scene.button("Сохранить").boundsInRoot)
                scene.assertTextFits()
                scene.save("profile-editor-${if (dark) "dark" else "light"}-$width-${(scale * 100).toInt()}")
            }
        }
    }

    @OptIn(InternalComposeUiApi::class)
    @Test
    fun editorLabelsKeepTheirRoutesAndFitAtLargeTextSize() {
        val expected = listOf(
            "Фото профиля" to OutPut.GoProfileImage,
            "Обо мне" to OutPut.GoProfileAbout,
            "Личные данные" to OutPut.GoChangeProfileInfo,
            "Мои размеры" to OutPut.GoSizes,
            "Ссылки на соцсети" to OutPut.GoSocialNetwork,
            "Смена пароля" to OutPut.GoChangePassword,
            "Выйти из аккаунта" to OutPut.GoSignOut,
        )
        val routes = mutableListOf<OutPut>()
        val component = object : EditProfileMenuComponentComponent {
            override fun obtainOutPut(output: OutPut) { routes += output }
        }
        ImageComposeScene(width = 320, height = 1600, density = Density(1f, 2f)) {
            Palette(true) {
                CompositionLocalProvider(LocalHazeBlurStyle provides HazeBlurStyle { blurEnabled(false) }) {
                    EditProfileScreen(component)
                }
            }
        }.use { scene ->
            scene.settle()
            val screenTitle = scene.nodes().single { node ->
                node.config.getOrNull(SemanticsProperties.Text).orEmpty().any { it.text == "Настройки профиля" }
            }
            val titleLayouts = mutableListOf<TextLayoutResult>()
            assertTrue(screenTitle.config[SemanticsActions.GetTextLayoutResult].action!!.invoke(titleLayouts))
            val titleLayout = titleLayouts.single()
            assertTrue(titleLayout.getLineEnd(0, visibleEnd = true) >= "Настройки".length)
            for ((title, route) in expected) {
                val button = scene.button(title)
                assertTrue(button.size.height >= 48)
                if (route != OutPut.GoSignOut) {
                    val text = scene.nodes().single { node ->
                        node.config.getOrNull(SemanticsProperties.Text).orEmpty().any { it.text == title }
                    }
                    val layouts = mutableListOf<TextLayoutResult>()
                    assertTrue(text.config[SemanticsActions.GetTextLayoutResult].action!!.invoke(layouts))
                    val layout = layouts.single()
                    assertTrue(layout.lineCount <= 2, title)
                    assertFalse(layout.hasVisualOverflow, title)
                    if (layout.lineCount == 2) {
                        assertTrue(title[layout.getLineStart(1) - 1].isWhitespace(), "Перенос внутри слова: $title")
                    }
                }
                if (route == OutPut.GoProfileImage) {
                    assertTrue(button.config[SemanticsActions.RequestFocus].action!!.invoke())
                    scene.settle()
                    scene.sendKeyEvent(KeyEvent(Key.Enter, KeyEventType.KeyDown))
                    scene.sendKeyEvent(KeyEvent(Key.Enter, KeyEventType.KeyUp))
                } else {
                    assertTrue(button.config[SemanticsActions.OnClick].action!!.invoke())
                }
            }
            assertEquals(expected.map { it.second }, routes)
            scene.assertTextFits()
            scene.save("profile-editor-menu-dark-320-200")
        }
    }

    @Test
    fun aboutValidationStillDisablesSaveAndLoadingDoesNotChangeButtonSize() {
        val state = mutableStateOf(EditProfileAboutStore.State(fieldStat = EditProfileAboutStore.State.FiledState("Статус")))
        var saved = 0
        var dismissed = 0
        ImageComposeScene(width = 320, height = 1000, density = Density(1f, 2f)) {
            Palette(false) { EditProfileAboutContent(state.value, { dismissed++ }, { saved++ }, {}) }
        }.use { scene ->
            scene.settle()
            val bounds = scene.button("Сохранить").boundsInRoot
            assertTrue(scene.button("Сохранить").config[SemanticsActions.OnClick].action!!.invoke())
            assertEquals(1, saved)
            state.value = state.value.copy(isLoading = true)
            scene.settle()
            assertTrue(scene.button("Сохранить").config.contains(SemanticsProperties.Disabled))
            assertEquals(bounds, scene.button("Сохранить").boundsInRoot)
            state.value = state.value.copy(isLoading = false, fieldStat = EditProfileAboutStore.State.FiledState("x".repeat(121), true))
            scene.settle()
            assertTrue(scene.button("Сохранить").config.contains(SemanticsProperties.Disabled))
            assertTrue(scene.button("Отмена").config[SemanticsActions.OnClick].action!!.invoke())
            assertEquals(1, dismissed)
            scene.assertTextFits()
        }
    }

    @Composable private fun Palette(dark: Boolean, content: @Composable () -> Unit) {
        val c = sauceColors(dark)
        SauceTheme(darkTheme = dark, materialColors = c.material.copy(primary = c.surface, secondary = c.action,
            tertiary = c.textPrimary, primaryContainer = c.surfaceRaised, outline = c.textMuted), content = content)
    }
    private var time = System.nanoTime()
    private fun ImageComposeScene.settle() { repeat(12) { time += 100_000_000L; render(time).close() } }
    private fun ImageComposeScene.nodes(): List<SemanticsNode> {
        fun walk(n: SemanticsNode): List<SemanticsNode> = listOf(n) + n.children.flatMap(::walk)
        return semanticsOwners.flatMap { walk(it.unmergedRootSemanticsNode) }
    }
    private fun ImageComposeScene.button(s: String): SemanticsNode {
        var n = nodes().first { it.config.getOrNull(SemanticsProperties.Text).orEmpty().any { it.text == s } }
        while (!n.config.contains(SemanticsActions.OnClick)) n = checkNotNull(n.parent)
        return n
    }
    private fun ImageComposeScene.assertTextFits() { nodes().forEach { n ->
        val layouts = mutableListOf<TextLayoutResult>()
        val getTextLayout = n.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action ?: return@forEach
        if (!getTextLayout(layouts)) return@forEach
        layouts.filter { it.layoutInput.overflow != TextOverflow.Ellipsis }.forEach {
            assertFalse(it.didOverflowHeight, "Clipped vertically: ${it.layoutInput.text}")
                for (line in 0 until it.lineCount) assertTrue(it.getLineRight(line) <= it.size.width + 0.5f,
                    "Clipped horizontally: ${it.layoutInput.text}")
        }
    } }
    private fun ImageComposeScene.save(name: String) { time += 100_000_000L; render(time).use { img -> img.encodeToData()!!.use {
        File("build/design-system/$name.png").apply { parentFile.mkdirs(); writeBytes(it.bytes) }
    } } }
}
