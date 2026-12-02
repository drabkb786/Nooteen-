package me.nooteen.app

import android.os.Bundle
import android.os.SystemClock
import me.nooteen.response.*
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Job
import me.nooteen.app.audio.*
import android.os.Build
import android.Manifest
import android.content.pm.PackageManager
import android.app.NotificationManager
import android.media.projection.MediaProjectionManager
import androidx.core.content.ContextCompat
import me.nooteen.app.visual.*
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
    private val _pause = MutableStateFlow<PauseSession?>(null)
    val pause = _pause.asStateFlow()
    fun startPause(length:PauseLength){
        if(state.value.preferences?.mode==SetupMode.SELF && _pause.value==null)
            _pause.value=PauseSession.start(SystemClock.elapsedRealtime(),length)
    }
    fun endPause(){_pause.value=null}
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
    private val visualConsent=registerForActivityResult(ActivityResultContracts.StartActivityForResult()){ result ->
        if(result.resultCode==Activity.RESULT_OK && result.data!=null && canStartVisual()){
            try{startForegroundService(Intent(this,VisualSessionService::class.java).setAction(VisualSessionService.START)
                .putExtra(VisualSessionService.EXTRA_CODE,result.resultCode).putExtra(VisualSessionService.EXTRA_DATA,result.data))}
            catch(_:Exception){VisualRuntime.phase(VisualPhase.ERROR)}
        }
    }
    private val visualNotificationPermission=registerForActivityResult(ActivityResultContracts.RequestPermission()){granted ->
        if(granted)requestProjection() else VisualRuntime.phase(VisualPhase.UNAVAILABLE)
    }
    private fun canStartVisual()=Build.VERSION.SDK_INT>=34 &&
        vm.state.value.preferences?.mode==SetupMode.SELF &&
        LocalVisualModel.packaged(this)
    private fun requestVisual(){
        if(!canStartVisual())return
        if(Build.VERSION.SDK_INT>=33 && ContextCompat.checkSelfPermission(this,Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED){
            visualNotificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }else requestProjection()
    }
    private fun requestProjection(){
        if(!canStartVisual())return
        if(!getSystemService(NotificationManager::class.java).areNotificationsEnabled()){
            VisualRuntime.phase(VisualPhase.UNAVAILABLE);return
        }
        try{visualConsent.launch(getSystemService(MediaProjectionManager::class.java).createScreenCaptureIntent())}
        catch(_:Exception){VisualRuntime.phase(VisualPhase.ERROR)}
    }
    private fun stopVisual(){stopService(Intent(this,VisualSessionService::class.java))}
    private val audioState=MutableStateFlow(AudioSnapshot())
    private var audioJob:Job?=null
    private val audioPicker=registerForActivityResult(ActivityResultContracts.StartActivityForResult()){ result ->
        val uri=result.data?.data
        if(result.resultCode==Activity.RESULT_OK && uri!=null && vm.state.value.preferences?.mode==SetupMode.SELF){
            cancelAudio()
            audioState.value=AudioSnapshot(AudioPhase.CHECKING)
            audioJob=lifecycleScope.launch {
                try{audioState.value=AudioFileCheck.run(this@MainActivity,uri)}
                catch(e:CancellationException){throw e}
                catch(_:Exception){audioState.value=AudioSnapshot(AudioPhase.ERROR)}
                catch(_:LinkageError){audioState.value=AudioSnapshot(AudioPhase.ERROR)}
            }
        }
    }
    private fun chooseAudio(){
        if(vm.state.value.preferences?.mode!=SetupMode.SELF)return
        try{audioPicker.launch(Intent(Intent.ACTION_GET_CONTENT).setType("audio/*")
            .addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_LOCAL_ONLY,true))}
        catch(_:Exception){audioState.value=AudioSnapshot(AudioPhase.ERROR)}
    }
    private fun cancelAudio(){audioJob?.cancel();audioJob=null;audioState.value=AudioSnapshot()}
    override fun onStop(){cancelAudio();super.onStop()}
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
            val visual by VisualRuntime.state.collectAsStateWithLifecycle()
            val audio by audioState.collectAsStateWithLifecycle()
            val pause by vm.pause.collectAsStateWithLifecycle()
            val advisories=ResponsePolicy.advisories(network.blocked,visual.advisories,audio.phase==AudioPhase.COMPLETE && audio.advisory)
            val pauseVisible=pause!=null && state.preferences?.mode==SetupMode.SELF
            val hasAudioModel=remember{LocalAudioModel.packaged(this)}
            val hasVisualModel=remember{Build.VERSION.SDK_INT>=34 && LocalVisualModel.packaged(this)}
            val shields = vm.shields.map { if(it.shield==Shield.AUDIO)it.copy(state=ShieldState.UNAVAILABLE) else if(it.shield==Shield.VISUAL)it.copy(state=when {
                !hasVisualModel || state.preferences?.mode!=SetupMode.SELF -> ShieldState.UNAVAILABLE
                visual.phase==VisualPhase.ANALYZING -> ShieldState.ACTIVE
                visual.phase==VisualPhase.ERROR -> ShieldState.ERROR
                visual.phase in setOf(VisualPhase.STARTING,VisualPhase.WAITING_FRAME,VisualPhase.UNAVAILABLE) -> ShieldState.UNAVAILABLE
                else -> ShieldState.INACTIVE
            }) else if(it.shield!=Shield.NETWORK)it else it.copy(state=when(network.phase){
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
                    isAppearanceLightStatusBars = !dark && !pauseVisible
                    isAppearanceLightNavigationBars = !dark && !pauseVisible
                }
            }
            NooteenTheme(dark || pauseVisible) {
                LocalizedUi(prefs?.language ?: UiLanguage.ENGLISH) {
                    val session=pause
                    if(pauseVisible && session!=null) BlackShieldScreen(session,vm::endPause)
                    else NooteenRoot(state, shields, vm::changeAppearance, vm::changeLanguage,
                        vm::completeSetup, { stopShield(); stopVisual(); cancelAudio(); vm.endPause(); vm.resetSetup() }, vm::retry,
                        networkControls = { NetworkControls(network,rules,ruleError,::requestShield,::stopShield,vm::saveRules,vm::loadRules) },
                        visualControls={VisualControls(visual,hasVisualModel,prefs?.mode==SetupMode.SELF,::requestVisual,::stopVisual)},
                        audioControls={AudioControls(audio,hasAudioModel,prefs?.mode==SetupMode.SELF,::chooseAudio,::cancelAudio)},
                        responseControls={ResponseControls(advisories,prefs?.mode==SetupMode.SELF){length ->
                            stopVisual(); cancelAudio(); vm.startPause(length)
                        }})
                }
            }
        }
    }
}
