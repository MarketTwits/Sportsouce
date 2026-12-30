package com.markettwits.sportsouce.auth.flow

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.*
import com.markettwits.sportsouce.auth.flow.internal.common.AuthScaffold
import androidx.compose.ui.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.Density
import com.markettwits.core_ui.items.theme.*
import com.markettwits.sportsouce.auth.flow.internal.forgot_password.presentation.components.ForgotPasswordContent
import com.markettwits.sportsouce.auth.flow.internal.forgot_password.presentation.store.ForgotPasswordStore
import com.markettwits.sportsouce.auth.flow.internal.sign_in.domain.LoginMethod
import com.markettwits.sportsouce.auth.flow.internal.sign_in.presentation.component.SignInScreen
import com.markettwits.sportsouce.auth.flow.internal.sign_in.presentation.components.SignInContent
import com.markettwits.sportsouce.auth.flow.internal.sign_in.presentation.store.SignInStore
import com.markettwits.sportsouce.auth.flow.internal.sign_up.domain.model.SignUpStage
import com.markettwits.sportsouce.auth.flow.internal.sign_up.presentation.components.SignUpScreenContent
import com.markettwits.sportsouce.auth.flow.internal.sign_up.presentation.store.SignUpStore
import kotlinx.coroutines.flow.MutableStateFlow
import java.io.File
import kotlin.test.*

@OptIn(ExperimentalComposeUiApi::class)
class SignInMethodsDesignTest {
    @Test fun registrationKeepsTheFocusedEditorVisibleInShortViewports() {
        val pages = listOf(
            SignUpStage.FIRST to "Почта",
            SignUpStage.SECOND to "Фамилия",
            SignUpStage.THIRD to "Подтвердите пароль",
        )
        for ((stage, label) in pages) for (scale in listOf(1f, 1.4f, 2f)) {
            ImageComposeScene(width = 667, height = 169, density = Density(1f, scale)) {
                SauceTheme(darkTheme = false) {
                    SignUpScreenContent(
                        state = SignUpStore.State(currentStage = stage),
                        onValueChanged = {}, onClickBack = {}, onNextClick = {}, onConsumedEvent = {},
                        onClickSignUp = {}, onClickSignIn = {}, onRetryProfile = {},
                    )
                }
            }.use { scene ->
                var now = System.nanoTime()
                fun settle() { repeat(14) { now += 80_000_000L; scene.render(now).close() } }
                fun walk(n: SemanticsNode): List<SemanticsNode> = listOf(n) + n.children.flatMap(::walk)
                fun editor() = scene.semanticsOwners.flatMap { walk(it.unmergedRootSemanticsNode) }.single {
                    label in it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() &&
                        it.config.contains(SemanticsActions.RequestFocus)
                }
                settle()
                assertTrue(editor().config[SemanticsActions.RequestFocus].action!!.invoke())
                repeat(2) { settle() }
                val field = editor()
                assertTrue(field.boundsInRoot.height >= 56f, "Missing $label at $scale")
                assertEquals(field.size.height.toFloat(), field.boundsInRoot.height, 1f, "Clipped $label at $scale")
            }
        }
    }

    @Test fun loginRegistrationAndRecoveryAreAccessibleAcrossThemes() {
        for ((theme, colors) in mapOf("light" to LightSauceColors, "dark" to DarkSauceColors, "black" to DeepBlackSauceColors)) {
            for ((width, scale) in listOf(390 to 1f, 414 to 1.4f, 320 to 1.5f)) {
                var page by mutableIntStateOf(0)
                var registrations = 0
                var recoveryEmail by mutableStateOf("runner@")
                var returnsToLogin = 0
                var stage by mutableStateOf(SignUpStage.FIRST)
                val component = object : SignInScreen {
                    override val state = MutableStateFlow(SignInStore.State())
                    override fun obtainEvent(intent: SignInStore.Intent) {
                        if (intent == SignInStore.Intent.SignUp) registrations++
                        if (intent is SignInStore.Intent.SetLoginMethod) {
                            state.value = state.value.copy(loginMethod = intent.method)
                        }
                    }
                    override fun back() = Unit
                    override fun forgotPassword() = Unit
                }
                val height = if (scale == 1f) 750 else 1060
                ImageComposeScene(width = width, height = height, density = Density(1f, scale)) {
                    SauceTheme(colors = colors, darkTheme = theme != "light") {
                        SauceEffectsProvider(if (scale > 1f) SauceEffects.Minimal else SauceEffects.Full) {
                            when (page) {
                                0 -> SignInContent(component.state.collectAsState().value, component)
                                1 -> SignUpScreenContent(
                                    state = SignUpStore.State(currentStage = stage),
                                    onValueChanged = {}, onClickBack = {}, onNextClick = {}, onConsumedEvent = {},
                                    onClickSignUp = {}, onClickSignIn = { returnsToLogin++ }, onRetryProfile = {},
                                )
                                else -> AuthScaffold("Восстановление", remember { SnackbarHostState() }, {}) {
                                    ForgotPasswordContent(ForgotPasswordStore.State(
                                        email = recoveryEmail, sent = page == 3, lastSentTo = "runner@example.org",
                                        secondsLeft = if (page == 3) 49 else 0,
                                    )) {}
                                }
                            }
                        }
                    }
                }.use { scene ->
                    var now = System.nanoTime()
                    fun settle() { repeat(14) { now += 80_000_000L; scene.render(now).close() } }
                    fun walk(n: SemanticsNode): List<SemanticsNode> = listOf(n) + n.children.flatMap(::walk)
                    fun nodes() = scene.semanticsOwners.flatMap { walk(it.unmergedRootSemanticsNode) }
                    fun text(value: String) = nodes().single { node ->
                        node.config.getOrNull(SemanticsProperties.Text).orEmpty().any { it.text == value }
                    }
                    fun clickable(node: SemanticsNode): SemanticsNode =
                        if (node.config.contains(SemanticsActions.OnClick)) node else clickable(node.parent!!)
                    fun click(node: SemanticsNode) {
                        assertTrue(clickable(node).config[SemanticsActions.OnClick].action!!.invoke())
                        settle()
                    }
                    fun tabs() = nodes().filter { it.config.getOrNull(SemanticsProperties.Role) == Role.Tab }
                    settle()
                    fun loginHeight() = nodes().first { it.config.contains(SemanticsProperties.EditableText) }.size.height
                    val emptyHeight = loginHeight()
                    component.state.value = component.state.value.copy(emailOrPhone = "runner@example.org")
                    settle()
                    assertEquals(emptyHeight, loginHeight(), "The placeholder must not grow the login field at $width dp, scale $scale")
                    text("Добро пожаловать\nв Спорт Союз!")
                    text("или")
                    assertEquals(2, tabs().size)
                    click(text("ВКонтакте"))
                    text("Вход через ВКонтакте сейчас недоступен")
                    assertTrue(nodes().none { it.config.contains(SemanticsProperties.EditableText) })
                    click(tabs().first())
                    assertEquals(LoginMethod.PASSWORD, component.state.value.loginMethod)
                    assertEquals(2, nodes().count { it.config.contains(SemanticsProperties.EditableText) })
                    val login = nodes().first { it.config.contains(SemanticsProperties.EditableText) }
                    assertTrue(login.config[SemanticsActions.RequestFocus].action!!.invoke())
                    settle()
                    assertEquals(true, nodes().first { it.id == login.id }.config.getOrNull(SemanticsProperties.Focused))
                    val signup = text("Зарегистрироваться")
                    assertTrue(signup.boundsInRoot.top > text("Войти").boundsInRoot.bottom)
                    assertTrue(signup.boundsInRoot.bottom > height - 60)
                    if (scale == 1f) {
                        val createProfile = clickable(text("Создать профиль")).boundsInRoot
                        assertTrue(createProfile.height >= SauceSizes.touchTarget.value)
                        assertTrue(createProfile.bottom < clickable(signup).boundsInRoot.top)
                    }
                    click(text("Создать профиль"))
                    assertEquals(1, registrations)
                    click(text("Зарегистрироваться"))
                    assertEquals(2, registrations)
                    page = 1
                    for (step in SignUpStage.entries) {
                        stage = step
                        settle()
                        when (step) {
                            SignUpStage.FIRST -> {
                                text("+7 (900) 123-45-67")
                                text("name@example.ru")
                            }
                            SignUpStage.SECOND -> {
                                text("Иван")
                                text("Иванов")
                                text("ДД.ММ.ГГГГ")
                            }
                            SignUpStage.THIRD -> Unit
                        }
                        val primary = text(if (step == SignUpStage.THIRD) "Зарегистрироваться" else "Далее")
                        if (step == SignUpStage.SECOND) {
                            assertTrue(text("Дата рождения").boundsInRoot.bottom <= primary.boundsInRoot.top)
                        }
                        val loginLink = text("Войти")
                        assertTrue(loginLink.boundsInRoot.top > primary.boundsInRoot.bottom)
                        assertTrue(loginLink.boundsInRoot.bottom > height - 60)
                        click(loginLink)
                        assertEquals(step.index, returnsToLogin)
                    }
                    page = 2
                    settle()
                    text("Введите почту в формате name@example.ru")
                    assertTrue(clickable(text("Отправить ссылку")).config.contains(SemanticsProperties.Disabled))
                    recoveryEmail = "runner@example.org"
                    settle()
                    assertFalse(clickable(text("Отправить ссылку")).config.contains(SemanticsProperties.Disabled))
                    page = 3
                    settle()
                    text("Проверьте почту")
                    text("Вернуться ко входу")
                    text("Изменить почту")
                    scene.render(now + 100_000_000L).use { image ->
                        image.encodeToData()!!.use { data ->
                            File("build/design-system/recovery-$theme-$scale.png")
                                .apply { parentFile.mkdirs(); writeBytes(data.bytes) }
                        }
                    }
                }
            }
        }
    }
}
