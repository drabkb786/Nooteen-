package me.nooteen.app

import androidx.compose.material3.Text
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import me.nooteen.domain.UiLanguage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LanguageTest {
    @get:Rule val compose = createComposeRule()

    @Test fun switchingLanguageChangesTextAndDirection() {
        val language = mutableStateOf(UiLanguage.ENGLISH)
        compose.setContent {
            LocalizedUi(language.value) {
                Column {
                    Text(copy(R.string.settings))
                    Text(LocalLayoutDirection.current.name)
                }
            }
        }
        compose.onNodeWithText("Settings").assertExists()
        compose.onNodeWithText("Ltr").assertExists()
        compose.runOnIdle { language.value = UiLanguage.ARABIC }
        compose.onNodeWithText("الإعدادات").assertExists()
        compose.onNodeWithText("Rtl").assertExists()
        compose.runOnIdle { language.value = UiLanguage.HINDI }
        compose.onNodeWithText("सेटिंग्स").assertExists()
        compose.onNodeWithText("Ltr").assertExists()
        compose.runOnIdle { language.value = UiLanguage.SPANISH }
        compose.onNodeWithText("Ajustes").assertExists()
        compose.runOnIdle { language.value = UiLanguage.TURKISH }
        compose.onNodeWithText("Ayarlar").assertExists()
        compose.runOnIdle { language.value = UiLanguage.CHINESE_SIMPLIFIED }
        compose.onNodeWithText("设置").assertExists()
        compose.runOnIdle { language.value = UiLanguage.GERMAN }
        compose.onNodeWithText("Einstellungen").assertExists()
        compose.runOnIdle { language.value = UiLanguage.BENGALI }
        compose.onNodeWithText("সেটিংস").assertExists()
        compose.runOnIdle { language.value = UiLanguage.URDU }
        compose.onNodeWithText("Rtl").assertExists()
        compose.runOnIdle { language.value = UiLanguage.ROMAN_URDU }
        compose.onNodeWithText("Ltr").assertExists()
    }
}
