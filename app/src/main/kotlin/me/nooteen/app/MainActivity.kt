package me.nooteen.app

import android.os.Bundle
import android.app.KeyguardManager
import android.view.WindowManager
import me.nooteen.app.recovery.RecoveryStore
import me.nooteen.recovery.CheckIn
import java.time.LocalDate
import me.nooteen.app.partner.PartnerStore
import me.nooteen.network.DomainNames
import me.nooteen.app.commitment.*
import me.nooteen.commitment.*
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
class FoundationViewModel @Inject constructor(private val repo: PreferencesRepository, private val rulesStore: NetworkRuleStore, private val commitmentStore: CommitmentStore, private val partnerStore:PartnerStore, private val recoveryStore:RecoveryStore) : ViewModel() {
    private val reload = MutableStateFlow(0)
    private val writeError = MutableStateFlow(false)
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    private val loaded = reload.flatMapLatest {
        repo.preferences.map { SettingsState(it, false) }
            .onStart { emit(SettingsState()) }
            .catch { emit(SettingsState(loading = false, error = true)) }
    }
    val state = combine(loaded, writeError) { value, failed -> value.copy(error = value.error || failed) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, SettingsState())
    val network = NetworkRuntime.state
    private val _rules = MutableStateFlow<UserRules?>(null)
    val rules = _rules.asStateFlow()
    private val _ruleError = MutableStateFlow(false)
    val ruleError = _ruleError.asStateFlow()
    private val _commitment=MutableStateFlow<CommitmentSnapshot?>(null)
    val commitment=_commitment.asStateFlow()
    private val _commitmentBusy=MutableStateFlow(false)
    val commitmentBusy=_commitmentBusy.asStateFlow()
    private val _commitmentError=MutableStateFlow(false)
    val commitmentError=_commitmentError.asStateFlow()
    private val _editResult=MutableStateFlow<EditResult?>(null)
    val editResult=_editResult.asStateFlow()
    private val _partner=MutableStateFlow(PartnerUi())
    val partner=_partner.asStateFlow()
    private val _recovery=MutableStateFlow(RecoveryUi())
    val recovery=_recovery.asStateFlow()
    init { loadRules(); loadCommitment() }
    private var recoveryJob:Job?=null
    private var recoveryGeneration=0L
    private fun recoveryWork(action:suspend ()->me.nooteen.recovery.RecoveryData){
        if(_recovery.value.busy || state.value.preferences?.mode!=SetupMode.SELF)return
        _recovery.update{it.copy(busy=true,failed=false)}
        val generation=++recoveryGeneration
        recoveryJob=viewModelScope.launch{
            try{val data=action();if(generation==recoveryGeneration && state.value.preferences?.mode==SetupMode.SELF)_recovery.value=RecoveryUi(data)}
            catch(e:CancellationException){throw e}
            catch(_:Exception){if(generation==recoveryGeneration)_recovery.update{it.copy(busy=false,failed=true)}}
            finally{if(generation==recoveryGeneration)_recovery.update{it.copy(busy=false)}}
        }
    }
    fun loadRecovery()=recoveryWork{recoveryStore.snapshot()}
    fun saveCheckIn(entry:CheckIn)=recoveryWork{recoveryStore.save(entry)}
    fun recoveryPrefs(motivation:String,faith:Boolean)=recoveryWork{recoveryStore.preferences(motivation,faith)}
    fun deleteCheckIn(day:LocalDate)=recoveryWork{recoveryStore.delete(day)}
    fun clearRecovery()=recoveryWork{recoveryStore.clear()}
    fun hideRecovery(){recoveryGeneration++;recoveryJob?.cancel();recoveryJob=null;_recovery.value=RecoveryUi()}
    private fun partnerWork(action:suspend ()->Unit)=commitmentWork{
        _partner.update{it.copy(failed=false)}
        try{action()}catch(e:CancellationException){throw e}
        catch(_:Exception){_partner.update{it.copy(failed=true)}}
    }
    fun loadPartner()=partnerWork{_partner.update{it.copy(fingerprint=null,request=null)}
        partnerStore.cancel()
        val fp=partnerStore.fingerprint();_partner.update{it.copy(fingerprint=fp)}}
    fun ownIdentity()=partnerWork{val token=partnerStore.identity();_partner.update{it.copy(identity=token,response=null)}}
    fun pairPartner(token:String)=partnerWork{
        check(state.value.preferences?.mode==SetupMode.SELF)
        val fp=partnerStore.pair(token);_partner.update{it.copy(fingerprint=fp,request=null)}
    }
    fun unpairPartner()=partnerWork{partnerStore.unpair();_partner.update{it.copy(fingerprint=null,request=null)}}
    fun rejectPartnerApproval(){_partner.update{it.copy(response=null,failed=true)}}
    fun approvePartner(token:String)=partnerWork{
        _partner.update{it.copy(response=null)}
        val response=partnerStore.approve(token);_partner.update{it.copy(response=response)}
    }
    fun requestApproval(blocked:String,allowed:String,safe:Boolean)=partnerWork{
        check(state.value.preferences?.mode==SetupMode.SELF && _commitment.value?.hasCredential==true)
        check(network.value.phase in setOf(NetworkPhase.OFF,NetworkPhase.ERROR))
        DomainNames.parse(blocked);DomainNames.parse(allowed)
        _partner.update{it.copy(request=null)}
        val request=partnerStore.issue(blocked,allowed,safe);_partner.update{it.copy(request=request)}
    }
    fun cancelApproval()=partnerWork{partnerStore.cancel();_partner.update{it.copy(request=null)}}
    fun saveApproved(blocked:String,allowed:String,safe:Boolean,approval:String){
        if(state.value.preferences?.mode!=SetupMode.SELF)return
        saveInternal(blocked,allowed,safe,null,approval)
    }
    fun boot()=commitmentStore.boot()
    private fun commitmentWork(secret:CharArray?=null,action:suspend ()->Unit){
        if(_commitmentBusy.value){secret?.fill('\u0000');return}
        _commitmentBusy.value=true
        viewModelScope.launch {
            try{action();_commitmentError.value=false}
            catch(e:CancellationException){throw e}
            catch(_:Exception){_commitmentError.value=true}
            finally{secret?.fill('\u0000');_commitmentBusy.value=false}
        }
    }
    fun loadCommitment()=commitmentWork{_commitment.value=commitmentStore.snapshot();try{val fp=partnerStore.fingerprint();_partner.update{it.copy(fingerprint=fp)}}catch(e:CancellationException){throw e}catch(_:Exception){_partner.update{it.copy(failed=true)}}}
    fun startCommitment(length:GoalLength,secret:CharArray?){
        if(state.value.preferences?.mode!=SetupMode.SELF){secret?.fill('\u0000');return}
        commitmentWork(secret){_commitment.value=commitmentStore.start(length,secret)}
    }
    fun endCommitment()=commitmentWork{_commitment.value=commitmentStore.end();_editResult.value=null;partnerStore.cancel();_partner.update{it.copy(request=null)}}
    fun loadRules() {
        if(_commitmentBusy.value)return
        viewModelScope.launch {
            try { _rules.value = rulesStore.read(); _ruleError.value = false }
            catch(e: CancellationException){throw e}
            catch(_:Exception){_rules.value=null;_ruleError.value=true}
        }
    }
    fun saveRules(blocked:String,allowed:String,safe:Boolean,secret:CharArray?)=saveInternal(blocked,allowed,safe,secret,null)
    private fun saveInternal(blocked:String,allowed:String,safe:Boolean,secret:CharArray?,approval:String?){
        if(network.value.phase !in setOf(NetworkPhase.OFF,NetworkPhase.ERROR) || _commitmentBusy.value){
            secret?.fill('\u0000');return
        }
        _editResult.value=null
        commitmentWork(secret){
            try{
                _editResult.value=commitmentStore.authorizeEdit(secret,approval?.let{ code -> suspend { partnerStore.consume(code,blocked,allowed,safe) } }){
                    check(network.value.phase in setOf(NetworkPhase.OFF,NetworkPhase.ERROR))
                    _rules.value=rulesStore.save(blocked,allowed,safe)
                    _ruleError.value=false
                }
                if(_editResult.value==EditResult.SAVED){partnerStore.cancel();_partner.update{it.copy(request=null)}}
            }catch(e:CancellationException){throw e}
            catch(_:Exception){_editResult.value=EditResult.FAILED;_ruleError.value=true;throw IllegalStateException("Rule edit failed")}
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
    fun resetSetup() { hideRecovery(); write { repo.resetSetup() } }
}

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val vm: FoundationViewModel by viewModels()
    private var pendingPartnerSign:Pair<String,Long>?=null
    private val partnerCredential=registerForActivityResult(ActivityResultContracts.StartActivityForResult()){ result ->
        val pending=pendingPartnerSign;pendingPartnerSign=null
        if(result.resultCode==Activity.RESULT_OK && pending!=null && SystemClock.elapsedRealtime()-pending.second in 0L..120000L)vm.approvePartner(pending.first)
        else vm.rejectPartnerApproval()
    }
    @Suppress("DEPRECATION")
    private fun confirmPartnerSign(token:String){
        if(vm.commitmentBusy.value || pendingPartnerSign!=null)return
        val guard=getSystemService(KeyguardManager::class.java)
        val prompt=guard.createConfirmDeviceCredentialIntent(getString(R.string.partner_sign),getString(R.string.partner_device_auth))
        if(!guard.isDeviceSecure || prompt==null){vm.rejectPartnerApproval();return}
        pendingPartnerSign=token to SystemClock.elapsedRealtime()
        try{partnerCredential.launch(prompt)}catch(_:Exception){pendingPartnerSign=null;vm.rejectPartnerApproval()}
    }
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
        if(vm.commitmentBusy.value || vm.rules.value==null || vm.ruleError.value || vm.state.value.preferences?.onboardingComplete!=true || vm.network.value.phase !in setOf(NetworkPhase.OFF,NetworkPhase.ERROR))return
        NetworkRuntime.start()
        try{startForegroundService(Intent(this,DnsShieldService::class.java).setAction(DnsShieldService.START))}
        catch(_:Exception){NetworkRuntime.phase(NetworkPhase.ERROR)}
    }
    private fun requestShield(){
        if(vm.commitmentBusy.value || vm.rules.value==null || vm.ruleError.value)return
        try{val intent=VpnService.prepare(this);if(intent==null)startShield()else consent.launch(intent)}
        catch(_:Exception){NetworkRuntime.phase(NetworkPhase.ERROR)}
    }
    private fun stopShield(){stopService(Intent(this,DnsShieldService::class.java))}
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        enableEdgeToEdge()
        setContent {
            val state by vm.state.collectAsStateWithLifecycle()
            val network by vm.network.collectAsStateWithLifecycle()
            val rules by vm.rules.collectAsStateWithLifecycle()
            val networkDraft = remember(rules) { NetworkRuleDraft(rules ?: UserRules()) }
            val commitment by vm.commitment.collectAsStateWithLifecycle()
            val partner by vm.partner.collectAsStateWithLifecycle()
            val recovery by vm.recovery.collectAsStateWithLifecycle()
            LaunchedEffect(state.preferences?.mode){if(state.preferences?.mode==SetupMode.SELF)vm.loadRecovery()else vm.hideRecovery()}
            val commitmentBusy by vm.commitmentBusy.collectAsStateWithLifecycle()
            val commitmentError by vm.commitmentError.collectAsStateWithLifecycle()
            val editResult by vm.editResult.collectAsStateWithLifecycle()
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
                        networkControls = { NetworkControls(network,rules,ruleError,::requestShield,::stopShield,vm::saveRules,vm::loadRules,commitment,commitmentBusy,editResult,partner,prefs?.mode==SetupMode.SELF,vm::requestApproval,vm::saveApproved,vm::cancelApproval,networkDraft) },
                        visualControls={VisualControls(visual,hasVisualModel,prefs?.mode==SetupMode.SELF,::requestVisual,::stopVisual)},
                        audioControls={AudioControls(audio,hasAudioModel,prefs?.mode==SetupMode.SELF,::chooseAudio,::cancelAudio)},
                        responseControls={ResponseControls(advisories,prefs?.mode==SetupMode.SELF){length ->
                            stopVisual(); cancelAudio(); vm.startPause(length)
                        }}, commitmentControls={CommitmentControls(commitment,prefs?.mode==SetupMode.SELF,
                            commitmentBusy,commitmentError,vm::boot,vm::startCommitment,vm::endCommitment,vm::loadCommitment)},
                        partnerControls={PartnerControls(partner,commitmentBusy,prefs?.mode==SetupMode.SELF,vm::ownIdentity,vm::pairPartner,vm::unpairPartner,::confirmPartnerSign,vm::loadPartner)},
                        recoveryControls={RecoveryControls(recovery,prefs?.mode==SetupMode.SELF,vm::saveCheckIn,vm::recoveryPrefs,vm::clearRecovery,vm::loadRecovery)},
                        progressControls={RecoveryProgress(recovery,prefs?.mode==SetupMode.SELF,vm::deleteCheckIn,vm::loadRecovery)},
                        supportControls={if(prefs?.mode==SetupMode.SELF)ExercisePanel(motivation=recovery.data?.motivation.orEmpty())})
                }
            }
        }
    }
}
