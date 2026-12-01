package me.nooteen.domain

import org.junit.Assert.*
import org.junit.Test

class UiPreferencesTest {
    @Test fun onboardingNeedsBothModeAndCompletion() {
        assertFalse(UiPreferences().setupComplete)
        assertFalse(UiPreferences(onboardingComplete = true).setupComplete)
        assertFalse(UiPreferences(mode = SetupMode.SELF).setupComplete)
        assertTrue(UiPreferences(mode = SetupMode.SELF, onboardingComplete = true).setupComplete)
        assertTrue(UiPreferences(mode = SetupMode.FAMILY, onboardingComplete = true).setupComplete)
    }
}
