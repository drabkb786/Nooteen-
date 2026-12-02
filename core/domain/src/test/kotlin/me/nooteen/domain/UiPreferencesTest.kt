package me.nooteen.domain

import org.junit.Assert.*
import org.junit.Test

class UiPreferencesTest {
    @Test fun languageMetadataIsUniqueAndStable() {
        assertEquals(UiLanguage.entries.size, UiLanguage.entries.map { it.tag }.distinct().size)
        assertEquals(setOf(UiLanguage.URDU, UiLanguage.ARABIC), UiLanguage.entries.filter { it.rtl }.toSet())
        assertEquals("ur-Latn", UiLanguage.ROMAN_URDU.tag)
        assertEquals("hi", UiLanguage.HINDI.tag)
    }

    @Test fun onboardingNeedsBothModeAndCompletion() {
        assertFalse(UiPreferences().setupComplete)
        assertFalse(UiPreferences(onboardingComplete = true).setupComplete)
        assertFalse(UiPreferences(mode = SetupMode.SELF).setupComplete)
        assertTrue(UiPreferences(mode = SetupMode.SELF, onboardingComplete = true).setupComplete)
        assertTrue(UiPreferences(mode = SetupMode.FAMILY, onboardingComplete = true).setupComplete)
    }
}
