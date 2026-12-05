package me.nooteen.app

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.Density
import me.nooteen.app.commitment.CommitmentSnapshot
import me.nooteen.app.network.NetworkSnapshot
import me.nooteen.app.visual.VisualSnapshot
import me.nooteen.app.audio.AudioSnapshot
import me.nooteen.design.*
import me.nooteen.domain.*
import me.nooteen.network.UserRules
import me.nooteen.recovery.RecoveryData
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "w360dp-h800dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ResponsiveDesignTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private fun screen(dark: Boolean = true, fontScale: Float = 1f, language: UiLanguage = UiLanguage.ENGLISH,
        setup: Boolean = true, started: () -> Unit = {}) {
        compose.setContent {
            var prefs by remember { mutableStateOf(UiPreferences(language = language, mode = if (setup) SetupMode.SELF else null,
                onboardingComplete = setup)) }
            val networkDraft = remember { NetworkRuleDraft(UserRules()) }
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                NooteenTheme(dark) {
                    LocalizedUi(prefs.language) {
                        NooteenRoot(SettingsState(prefs, false), FoundationStatus.shields(),
                            { prefs = prefs.copy(appearance = it) }, { prefs = prefs.copy(language = it) },
                            { prefs = prefs.copy(mode = it, onboardingComplete = true) }, {}, {},
                            networkControls = {
                                NetworkControls(NetworkSnapshot(), UserRules(), false, started, {}, { _, _, _, _ -> }, {},
                                    CommitmentSnapshot(), false, null, PartnerUi(), true, { _, _, _ -> }, { _, _, _, _ -> }, {}, networkDraft)
                            },
                            visualControls = { VisualControls(VisualSnapshot(), false, true, {}, {}) },
                            audioControls = { AudioControls(AudioSnapshot(), false, true, {}, {}) },
                            recoveryControls = { RecoveryControls(RecoveryUi(RecoveryData()), true, {}, { _, _ -> }, {}, {}) },
                            progressControls = { RecoveryProgress(RecoveryUi(RecoveryData()), true, {}, {}) })
                    }
                }
            }
        }
    }

    private fun capture(name: String) {
        compose.waitForIdle()
        val file = File("build/reports/ui-preview/$name.png")
        requireNotNull(file.parentFile).mkdirs()
        compose.runOnIdle {
            val view = compose.activity.window.decorView
            val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            view.draw(Canvas(bitmap))
            file.outputStream().use { assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }
            bitmap.recycle()
        }
    }

    @Test
    @Config(qualifiers = "w320dp-h640dp-mdpi")
    fun networkActionIsVisibleAndStillRequiresConsent() {
        var started = false
        screen(started = { started = true })
        capture("home-dark")
        compose.onNodeWithTag("nav-SHIELDS").performClick()
        compose.onNodeWithText("Start DNS shield").assertIsDisplayed().performClick()
        assertFalse(started)
        compose.onNodeWithText("Confirm").performClick()
        assertTrue(started)
        capture("shields-dark")
        compose.onNodeWithText("Block domains").performScrollTo().performTextInput("example.org")
        compose.onNodeWithText("Visual shield").performScrollTo().performClick()
        compose.onNodeWithText("Start visual session").performScrollTo().assertIsNotEnabled()
        compose.onNodeWithText("Start DNS shield").assertDoesNotExist()
        compose.onNodeWithTag("nav-HOME").performClick()
        compose.onNodeWithTag("nav-SHIELDS").performClick()
        compose.onNodeWithText("Start visual session").assertExists()
        compose.onNodeWithText("Network shield").performScrollTo().performClick()
        compose.onNodeWithText("example.org").assertExists()
    }

    @Test fun settingsScrollAndParentSelectionSurviveNavigation() {
        screen(dark = false)
        compose.onNodeWithTag("nav-SETTINGS").performClick()
        capture("settings-light")
        compose.onNodeWithText("Help").performScrollTo().performClick()
        compose.onNodeWithTag("nav-SETTINGS").assertIsSelected()
        compose.onNodeWithContentDescription("Back").performClick()
        compose.onNodeWithText("Help").assertIsDisplayed()
        compose.onNodeWithTag("nav-HOME").performClick()
        compose.onNodeWithTag("nav-SETTINGS").performClick()
        compose.onNodeWithText("Help").assertIsDisplayed()
    }

    @Test fun onboardingActionsRemainReachableAtLargeFont() {
        screen(fontScale = 2f, setup = false)
        compose.onNodeWithText("Continue").assertIsDisplayed().performClick()
        compose.onNodeWithText("Continue").assertIsDisplayed().performClick()
        compose.onNodeWithText("Open dashboard").assertIsDisplayed().performClick()
        compose.onNodeWithTag("nav-SETTINGS").assertIsDisplayed().performClick()
        compose.onNodeWithText("Language").performScrollTo().performClick()
        compose.onNodeWithText("Roman Urdu").performScrollTo().performClick()
        compose.onNodeWithText("Roman Urdu").assertExists()
    }

    @Test fun largeTextChoicesWrapWithoutClipping() {
        screen(fontScale = 2f)
        compose.onNodeWithTag("nav-RECOVERY").performClick()
        compose.onNodeWithText("Prefer not to say / unsure").performScrollTo().performClick()
        compose.onNodeWithText("Prefer not to say / unsure").assertIsSelected()
        compose.onNodeWithText("Possible triggers").performScrollTo()
        compose.onNodeWithText("Stress").performScrollTo().performClick()
        compose.onNodeWithText("Stress").assertIsSelected()
        capture("recovery-large-text")
        val results = mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
        compose.onNodeWithText("Prefer not to say / unsure", useUnmergedTree = true)
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(results) }
        assertTrue(results.isNotEmpty())
        assertFalse(results.first().hasVisualOverflow)
    }

    @Test fun urduUsesRtlAndKeepsNavigationAccessible() {
        screen(language = UiLanguage.URDU)
        capture("home-urdu")
        compose.onNodeWithTag("nav-SETTINGS").assertIsDisplayed().performClick()
        compose.onNodeWithTag("nav-SETTINGS").assertIsSelected()
        capture("settings-urdu")
    }

    @Test
    @Config(qualifiers = "w640dp-h360dp-land-mdpi")
    fun landscapeKeepsSettingsActionsReachable() {
        screen()
        compose.onNodeWithTag("nav-SETTINGS").performClick()
        compose.onNodeWithText("Privacy").performScrollTo().performClick()
        compose.onNodeWithTag("nav-SETTINGS").assertIsSelected()
        compose.onNodeWithContentDescription("Back").assertIsDisplayed().performClick()
        compose.onNodeWithText("Privacy").assertIsDisplayed()
        capture("settings-landscape")
    }

    @Test
    @Config(qualifiers = "w840dp-h1000dp-mdpi")
    fun tabletUsesRailAndKeepsContentBounded() {
        screen()
        compose.onNodeWithTag("nav-PROGRESS").performClick()
        val page = compose.onNodeWithTag("page-PROGRESS").fetchSemanticsNode().boundsInRoot
        val home = compose.onNodeWithTag("nav-HOME").fetchSemanticsNode().boundsInRoot
        assertTrue(page.width <= 680f)
        assertTrue(home.right <= page.left)
        capture("progress-tablet")
    }
}
