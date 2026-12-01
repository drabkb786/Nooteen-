package me.nooteen.storage

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import me.nooteen.domain.*

private val Context.settings by preferencesDataStore(name = "display_preferences")
class LocalPreferences(context: Context) : PreferencesRepository {
    private val store = context.applicationContext.settings
    private val appearanceKey = stringPreferencesKey("appearance")
    private val languageKey = stringPreferencesKey("ui_language")
    private val modeKey = stringPreferencesKey("setup_mode")
    private val completeKey = booleanPreferencesKey("onboarding_complete")
    override val preferences: Flow<UiPreferences> = store.data.map { prefs ->
        UiPreferences(
            appearance = Appearance.entries.firstOrNull { it.name == prefs[appearanceKey] } ?: Appearance.SYSTEM,
            language = UiLanguage.entries.firstOrNull { it.name == prefs[languageKey] } ?: UiLanguage.ENGLISH,
            mode = SetupMode.entries.firstOrNull { it.name == prefs[modeKey] },
            onboardingComplete = prefs[completeKey] == true
        )
    }
    override suspend fun setAppearance(value: Appearance) {
        store.edit { it[appearanceKey] = value.name }
    }
    override suspend fun setLanguage(value: UiLanguage) {
        store.edit { it[languageKey] = value.name }
    }
    override suspend fun completeSetup(mode: SetupMode) {
        store.edit {
            it[modeKey] = mode.name
            it[completeKey] = true
        }
    }
    override suspend fun resetSetup() {
        store.edit { it.remove(modeKey); it.remove(completeKey) }
    }
}
