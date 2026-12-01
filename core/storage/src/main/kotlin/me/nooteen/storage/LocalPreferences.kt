package me.nooteen.storage

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import me.nooteen.domain.Appearance
import me.nooteen.domain.PreferencesRepository

private val Context.settings by preferencesDataStore(name = "display_preferences")
class LocalPreferences(context: Context) : PreferencesRepository {
    private val store = context.applicationContext.settings
    private val key = stringPreferencesKey("appearance")
    override val appearance: Flow<Appearance> = store.data.map { prefs ->
        Appearance.entries.firstOrNull { it.name == prefs[key] } ?: Appearance.SYSTEM
    }
    override suspend fun setAppearance(value: Appearance) {
        store.edit { it[key] = value.name }
    }
}
