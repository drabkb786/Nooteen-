package me.nooteen.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import me.nooteen.domain.*

@HiltViewModel
class FoundationViewModel @Inject constructor(private val repo: PreferencesRepository) : ViewModel() {
    private val _error = MutableStateFlow(false)
    val error = _error.asStateFlow()
    val appearance = repo.appearance.catch {
        _error.value = true
        emit(Appearance.SYSTEM)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Appearance.SYSTEM)
    val shields = FoundationStatus.shields()
    fun changeAppearance(value: Appearance) {
        viewModelScope.launch {
            try { repo.setAppearance(value); _error.value = false }
            catch (e: CancellationException) { throw e }
            catch (_: Exception) { _error.value = true }
        }
    }
}

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val vm: FoundationViewModel by viewModels()
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val appearance by vm.appearance.collectAsStateWithLifecycle()
            val error by vm.error.collectAsStateWithLifecycle()
            val dark = when (appearance) {
                Appearance.SYSTEM -> isSystemInDarkTheme()
                Appearance.DARK -> true
                Appearance.LIGHT -> false
            }
            MaterialTheme(colorScheme = if (dark) darkColorScheme(
                primary = Color(0xFF37E8A0), background = Color(0xFF0B1019)
            ) else lightColorScheme(primary = Color(0xFF087849))) {
                Scaffold { padding ->
                    Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())
                        .padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Text(stringResource(R.string.brand), style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.primary)
                        Text(stringResource(R.string.foundation_title), style = MaterialTheme.typography.titleLarge)
                        Text(stringResource(R.string.foundation_body))
                        vm.shields.forEach { shield ->
                            val label = when (shield.shield) {
                                Shield.NETWORK -> R.string.network_shield
                                Shield.VISUAL -> R.string.visual_shield
                                Shield.AUDIO -> R.string.audio_shield
                            }
                            OutlinedCard(Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(16.dp)) {
                                    Text(stringResource(label), style = MaterialTheme.typography.titleMedium)
                                    Text(stringResource(R.string.not_implemented))
                                }
                            }
                        }
                        Text(stringResource(R.string.local_privacy))
                        Text(stringResource(R.string.appearance), style = MaterialTheme.typography.titleMedium)
                        Appearance.entries.forEach { mode ->
                            val label = when(mode) {
                                Appearance.SYSTEM -> R.string.system
                                Appearance.LIGHT -> R.string.light
                                Appearance.DARK -> R.string.dark
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                RadioButton(selected = appearance == mode, onClick = { vm.changeAppearance(mode) })
                                Text(stringResource(label))
                            }
                        }
                        if (error) Text(stringResource(R.string.settings_error), color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}
