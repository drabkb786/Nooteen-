package me.nooteen.app

import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import me.nooteen.design.NooteenTheme
import me.nooteen.domain.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DesignNavigationTest {
    @get:Rule val compose = createComposeRule()
    @Test fun onboardingAndNavigationShowHonestState() {
        compose.setContent {
            var prefs by remember { mutableStateOf(UiPreferences()) }
            NooteenTheme(false) {
                LocalizedUi(prefs.language) {
                    NooteenRoot(SettingsState(prefs, false), FoundationStatus.shields(),
                        { prefs = prefs.copy(appearance = it) }, { prefs = prefs.copy(language = it) },
                        { prefs = prefs.copy(mode = it, onboardingComplete = true) },
                        { prefs = prefs.copy(mode = null, onboardingComplete = false) }, {})
                }
            }
        }
        compose.onNodeWithText("Continue").performScrollTo().performClick()
        compose.onNodeWithText("Continue").performScrollTo().performClick()
        compose.onNodeWithText("Open dashboard").performScrollTo().performClick()
        compose.onNodeWithText("Not active").assertExists()
        compose.onNodeWithText("View shields").performScrollTo().performClick()
        compose.onAllNodesWithText("Not implemented").assertCountEquals(3)
        compose.onNodeWithText("Network shield").assertExists()
    }
}
