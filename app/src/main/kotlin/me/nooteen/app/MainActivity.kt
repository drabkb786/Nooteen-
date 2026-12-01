package me.nooteen.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.*
import androidx.core.view.WindowCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import me.nooteen.design.NooteenTheme
import me.nooteen.domain.*

data class SettingsState(val preferences: UiPreferences? = null, val loading: Boolean = true, val error: Boolean = false)

@HiltViewModel
class FoundationViewModel @Inject constructor(private val repo: PreferencesRepository) : ViewModel() {
    private val reload = MutableStateFlow(0)
    private val writeError = MutableStateFlow(false)
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    private val loaded = reload.flatMapLatest {
        repo.preferences.map { SettingsState(it, false) }
            .onStart { emit(SettingsState()) }
            .catch { emit(SettingsState(loading = false, error = true)) }
    }
    val state = combine(loaded, writeError) { value, failed -> value.copy(error = value.error || failed) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SettingsState())
    val shields = FoundationStatus.shields()
    fun retry() { writeError.value = false; reload.update { it + 1 } }
    private fun write(action: suspend () -> Unit) {
        viewModelScope.launch {
            try { action(); writeError.value = false }
            catch (e: CancellationException) { throw e }
            catch (_: Exception) { writeError.value = true }
        }
    }
    fun changeAppearance(value: Appearance) = write { repo.setAppearance(value) }
    fun changeLanguage(value: UiLanguage) = write { repo.setLanguage(value) }
    fun completeSetup(mode: SetupMode) = write { repo.completeSetup(mode) }
    fun resetSetup() = write { repo.resetSetup() }
}

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val vm: FoundationViewModel by viewModels()
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val state by vm.state.collectAsStateWithLifecycle()
            val prefs = state.preferences
            val dark = when (prefs?.appearance ?: Appearance.SYSTEM) {
                Appearance.SYSTEM -> isSystemInDarkTheme()
                Appearance.DARK -> true
                Appearance.LIGHT -> false
            }
            SideEffect {
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !dark
                    isAppearanceLightNavigationBars = !dark
                }
            }
            NooteenTheme(dark) {
                LocalizedUi(prefs?.language ?: UiLanguage.ENGLISH) {
                    NooteenRoot(state, vm.shields, vm::changeAppearance, vm::changeLanguage,
                        vm::completeSetup, vm::resetSetup, vm::retry)
                }
            }
        }
    }
}
