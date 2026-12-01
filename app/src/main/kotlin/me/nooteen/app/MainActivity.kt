package me.nooteen.app

import android.os.Bundle
import android.app.Activity
import android.content.Intent
import android.net.VpnService
import androidx.activity.result.contract.ActivityResultContracts
import me.nooteen.app.network.*
import me.nooteen.network.UserRules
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
class FoundationViewModel @Inject constructor(private val repo: PreferencesRepository, private val rulesStore: NetworkRuleStore) : ViewModel() {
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
    val network = NetworkRuntime.state
    private val _rules = MutableStateFlow<UserRules?>(null)
    val rules = _rules.asStateFlow()
    private val _ruleError = MutableStateFlow(false)
    val ruleError = _ruleError.asStateFlow()
    init { loadRules() }
    fun loadRules() {
        viewModelScope.launch {
            try { _rules.value = rulesStore.read(); _ruleError.value = false }
            catch(e: CancellationException){throw e}
            catch(_:Exception){_ruleError.value=true}
        }
    }
    fun saveRules(blocked: String, allowed: String, safe: Boolean) {
        viewModelScope.launch {
            if(network.value.phase !in setOf(NetworkPhase.OFF,NetworkPhase.ERROR)) return@launch
            try{_rules.value=rulesStore.save(blocked,allowed,safe);_ruleError.value=false}
            catch(e:CancellationException){throw e}
            catch(_:Exception){_ruleError.value=true}
        }
    }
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
    private val consent = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if(result.resultCode==Activity.RESULT_OK) startShield()
    }
    private fun startShield(){
        try{startForegroundService(Intent(this,DnsShieldService::class.java).setAction(DnsShieldService.START))}
        catch(_:Exception){NetworkRuntime.phase(NetworkPhase.ERROR)}
    }
    private fun requestShield(){
        try{val intent=VpnService.prepare(this);if(intent==null)startShield()else consent.launch(intent)}
        catch(_:Exception){NetworkRuntime.phase(NetworkPhase.ERROR)}
    }
    private fun stopShield(){stopService(Intent(this,DnsShieldService::class.java))}
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val state by vm.state.collectAsStateWithLifecycle()
            val network by vm.network.collectAsStateWithLifecycle()
            val rules by vm.rules.collectAsStateWithLifecycle()
            val ruleError by vm.ruleError.collectAsStateWithLifecycle()
            val shields = vm.shields.map { if(it.shield!=Shield.NETWORK)it else it.copy(state=when(network.phase){
                NetworkPhase.ACTIVE -> ShieldState.ACTIVE
                NetworkPhase.OFF -> ShieldState.INACTIVE
                NetworkPhase.STARTING, NetworkPhase.DEGRADED -> ShieldState.UNAVAILABLE
                NetworkPhase.ERROR -> ShieldState.ERROR
            }) }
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
                    NooteenRoot(state, shields, vm::changeAppearance, vm::changeLanguage,
                        vm::completeSetup, { stopShield(); vm.resetSetup() }, vm::retry,
                        networkControls = { NetworkControls(network,rules,ruleError,::requestShield,::stopShield,vm::saveRules,vm::loadRules) })
                }
            }
        }
    }
}
