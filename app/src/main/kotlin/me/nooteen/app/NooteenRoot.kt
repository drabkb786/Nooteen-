package me.nooteen.app

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import me.nooteen.design.*
import me.nooteen.domain.*

enum class Page(val title: Int, val glyph: Glyph) {
    HOME(R.string.home, Glyph.HOME), SHIELDS(R.string.shields, Glyph.SHIELD),
    RECOVERY(R.string.recovery, Glyph.HEART), PROGRESS(R.string.progress, Glyph.CHART),
    SETTINGS(R.string.settings, Glyph.SETTINGS), PRIVACY(R.string.privacy, Glyph.LOCK),
    HELP(R.string.help, Glyph.INFO), COMMITMENT(R.string.commitment, Glyph.LOCK),
    PARTNER(R.string.partner, Glyph.HEART), SUPPORT(R.string.support, Glyph.HEART)
}
private val mainPages = listOf(Page.HOME, Page.SHIELDS, Page.RECOVERY, Page.PROGRESS, Page.SETTINGS)
private fun parent(page: Page): Page = when(page) {
    Page.PRIVACY, Page.HELP, Page.COMMITMENT, Page.PARTNER -> Page.SETTINGS
    Page.SUPPORT -> Page.RECOVERY
    else -> Page.HOME
}

@Composable
fun NooteenRoot(
    state: SettingsState, shields: List<ShieldStatus>,
    changeAppearance: (Appearance) -> Unit, changeLanguage: (UiLanguage) -> Unit,
    completeSetup: (SetupMode) -> Unit, resetSetup: () -> Unit, retry: () -> Unit,
    networkControls: (@Composable () -> Unit)? = null,
    visualControls: (@Composable () -> Unit)? = null,
    audioControls: (@Composable () -> Unit)? = null,
    responseControls: (@Composable () -> Unit)? = null,
    commitmentControls: (@Composable () -> Unit)? = null,
    partnerControls: (@Composable () -> Unit)? = null,
    recoveryControls: (@Composable () -> Unit)? = null,
    progressControls: (@Composable () -> Unit)? = null,
    supportControls: (@Composable () -> Unit)? = null
) {
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        val prefs = state.preferences
        if (prefs == null) {
            Column(Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                BrandMark()
                Text(copy(R.string.brand), style = MaterialTheme.typography.headlineLarge)
                if (state.loading) {
                    Spacer(Modifier.height(18.dp)); CircularProgressIndicator()
                    Text(copy(R.string.loading), Modifier.padding(top = 12.dp))
                } else {
                    Text(copy(R.string.settings_error))
                    Button(onClick = retry) { Text(copy(R.string.retry)) }
                }
            }
        } else if (!prefs.setupComplete) {
            Onboarding(prefs, state.error, changeLanguage, completeSetup)
        } else {
            var page by rememberSaveable { mutableStateOf(Page.HOME) }
            val go: (Page) -> Unit = { page = it }
            BackHandler(page != Page.HOME) { page = parent(page) }
            BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding()) {
                val wide = maxWidth >= 720.dp
                Row(Modifier.fillMaxSize()) {
                    if (wide) NavigationRail {
                        BrandMark(Modifier.padding(vertical = 18.dp))
                        mainPages.forEach { target ->
                            NavigationRailItem(selected = page == target, onClick = { go(target) },
                                icon = { NooteenGlyph(target.glyph) }, label = { Text(copy(target.title)) })
                        }
                    }
                    Scaffold(modifier = Modifier.weight(1f), containerColor = MaterialTheme.colorScheme.background,
                        contentWindowInsets = WindowInsets(0,0,0,0),
                        topBar = {
                            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                if (page !in mainPages) {
                                    TextButton(onClick = { go(parent(page)) }) { Text(copy(R.string.back)) }
                                } else {
                                    BrandMark(Modifier.size(38.dp))
                                    Text(copy(R.string.brand), style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.primary)
                                }
                                Spacer(Modifier.weight(1f))
                                if(page != Page.SETTINGS) TextButton(onClick = { go(Page.SETTINGS) }) { Text(copy(R.string.settings)) }
                            }
                        },
                        bottomBar = {
                            if (!wide) NavigationBar(windowInsets = WindowInsets(0,0,0,0)) {
                                mainPages.forEach { target ->
                                    NavigationBarItem(selected = page == target, onClick = { go(target) },
                                        icon = { NooteenGlyph(target.glyph) }, label = { Text(copy(target.title), maxLines = 2) })
                                }
                            }
                        }
                    ) { insets ->
                        Box(Modifier.fillMaxSize().padding(insets), contentAlignment = Alignment.TopCenter) {
                            // Finite state transition; Compose honors platform animator duration scale.
                            AnimatedContent(targetState = page, label = "page") { selected ->
                                key(selected) {
                                    Column(Modifier.widthIn(max = 720.dp).fillMaxWidth()
                                        .verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp),
                                        verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                        if (state.error) ErrorPanel(retry)
                                        when(selected) {
                                            Page.HOME -> { Home(prefs, shields, go); responseControls?.invoke() }
                                            Page.SHIELDS -> { Shields(shields); visualControls?.invoke(); audioControls?.invoke(); networkControls?.invoke(); responseControls?.invoke() }
                                            Page.RECOVERY -> { if(recoveryControls!=null){Heading(R.string.recovery); Button(onClick={go(Page.SUPPORT)}){Text(copy(R.string.open_support))};recoveryControls()}else Recovery(go); responseControls?.invoke() }
                                            Page.PROGRESS -> if(progressControls!=null)progressControls() else Progress()
                                            Page.SETTINGS -> Settings(prefs, changeAppearance, changeLanguage, resetSetup, go)
                                            Page.PRIVACY -> InfoPage(R.string.privacy, R.string.privacy_body)
                                            Page.HELP -> InfoPage(R.string.help, R.string.help_body)
                                            Page.COMMITMENT -> if(commitmentControls!=null)commitmentControls() else InfoPage(R.string.commitment, R.string.commitment_body)
                                            Page.PARTNER -> if(partnerControls!=null)partnerControls() else InfoPage(R.string.partner, R.string.partner_body)
                                            Page.SUPPORT -> { Support(); supportControls?.invoke() }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Heading(id: Int, sub: Int? = null) {
    Text(copy(id), style = MaterialTheme.typography.headlineMedium, modifier = Modifier.semantics { heading() })
    if (sub != null) Text(copy(sub), color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun ErrorPanel(retry: () -> Unit) {
    Panel { Text(copy(R.string.settings_error), color = MaterialTheme.colorScheme.error)
        OutlinedButton(onClick = retry) { Text(copy(R.string.retry)) } }
}

@Composable
private fun Onboarding(prefs: UiPreferences, error: Boolean, changeLanguage: (UiLanguage) -> Unit,
    finish: (SetupMode) -> Unit) {
    var step by rememberSaveable { mutableIntStateOf(0) }
    var mode by rememberSaveable { mutableStateOf(SetupMode.SELF) }
    BackHandler(step > 0) { step-- }
    Box(Modifier.fillMaxSize().safeDrawingPadding(), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = 600.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                BrandMark(); Text(copy(R.string.brand), style = MaterialTheme.typography.headlineLarge)
            }
            LinearProgressIndicator(progress = { (step + 1) / 3f }, modifier = Modifier.fillMaxWidth())
            Text(copy(listOf(R.string.step_one, R.string.step_two, R.string.step_three)[step]),
                style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            when(step) {
                0 -> { Heading(R.string.welcome, R.string.welcome_body); LanguageOptions(prefs.language, changeLanguage) }
                1 -> { Heading(R.string.choose_mode, R.string.mode_explainer)
                    Panel {
                        Column(Modifier.selectableGroup()) {
                            ChoiceRow(copy(R.string.self_mode), mode == SetupMode.SELF) { mode = SetupMode.SELF }
                            Text(copy(R.string.self_body), Modifier.padding(horizontal = 12.dp))
                            HorizontalDivider(Modifier.padding(vertical = 12.dp))
                            ChoiceRow(copy(R.string.family_mode), mode == SetupMode.FAMILY) { mode = SetupMode.FAMILY }
                            Text(copy(R.string.family_body), Modifier.padding(horizontal = 12.dp))
                        }
                    }
                }
                else -> { Heading(R.string.review, R.string.review_body)
                    Panel { Text(copy(R.string.local_privacy)); Text(copy(R.string.build_warning), color = MaterialTheme.colorScheme.error) }
                }
            }
            if(error) Text(copy(R.string.settings_error), color = MaterialTheme.colorScheme.error)
            Button(onClick = { if(step < 2) step++ else finish(mode) }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                Text(copy(if(step < 2) R.string.next else R.string.finish))
            }
            if(step > 0) OutlinedButton(onClick = { step-- }, modifier = Modifier.fillMaxWidth()) { Text(copy(R.string.back)) }
        }
    }
}

@Composable
private fun ChoiceRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).selectable(selected, role = Role.RadioButton, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        RadioButton(selected = selected, onClick = null, modifier = Modifier.padding(start = 8.dp))
        Text(label, Modifier.weight(1f).padding(top = 12.dp, bottom = 12.dp, end = 8.dp))
    }
}
@Composable
private fun LanguageOptions(language: UiLanguage, change: (UiLanguage) -> Unit) {
    Panel {
        Text(copy(R.string.language), style = MaterialTheme.typography.titleMedium)
        Column(Modifier.selectableGroup()) {
            UiLanguage.entries.forEach { value ->
                ChoiceRow(when(value) { UiLanguage.ENGLISH -> "English"; UiLanguage.ROMAN_URDU -> "Roman Urdu"; UiLanguage.URDU -> "اردو" },
                    language == value) { change(value) }
            }
        }
    }
}

@Composable
private fun Home(prefs: UiPreferences, shields: List<ShieldStatus>, go: (Page) -> Unit) {
    Heading(R.string.home_title, if(prefs.mode == SetupMode.FAMILY) R.string.family_selected else R.string.self_selected)
    Panel {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            NooteenGlyph(Glyph.SHIELD, Modifier.size(36.dp), MaterialTheme.colorScheme.primary)
            Text(copy(R.string.status_title), style = MaterialTheme.typography.titleLarge)
        }
        StatusPill(copy(if(shields.any { it.shield == Shield.NETWORK && it.state == ShieldState.ACTIVE }) R.string.network_only else R.string.protection_off))
        Text(copy(R.string.build_warning), color = MaterialTheme.colorScheme.onSurfaceVariant)
        OutlinedButton(onClick = { go(Page.SHIELDS) }, modifier = Modifier.fillMaxWidth()) { Text(copy(R.string.view_shields)) }
    }
    Text(copy(R.string.shields), style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
    shields.forEach { ShieldCard(it) }
    Panel {
        Text(copy(R.string.support), style = MaterialTheme.typography.titleLarge)
        Text(copy(R.string.support_intro))
        Button(onClick = { go(Page.SUPPORT) }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Text(copy(R.string.open_support))
        }
    }
    Panel { Text(copy(R.string.privacy), style = MaterialTheme.typography.titleMedium); Text(copy(R.string.local_privacy))
        TextButton(onClick = { go(Page.PRIVACY) }) { Text(copy(R.string.read_privacy)) } }
}
@Composable
private fun ShieldCard(status: ShieldStatus) {
    val title = when(status.shield) {
        Shield.NETWORK -> R.string.network_shield; Shield.VISUAL -> R.string.visual_shield; Shield.AUDIO -> R.string.audio_shield
    }
    val details = when(status.shield) {
        Shield.NETWORK -> R.string.network_body; Shield.VISUAL -> R.string.visual_body; Shield.AUDIO -> R.string.audio_body
    }
    val label = when(status.state) {
        ShieldState.NOT_IMPLEMENTED -> R.string.not_implemented
        ShieldState.INACTIVE -> R.string.protection_off
        ShieldState.ACTIVE -> R.string.active
        ShieldState.UNAVAILABLE -> R.string.unavailable
        ShieldState.ERROR -> R.string.shield_error
    }
    Panel {
        Text(copy(title), style = MaterialTheme.typography.titleMedium)
        StatusPill(copy(label), status.state == ShieldState.ACTIVE)
        Text(copy(details), color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
@Composable
private fun Shields(shields: List<ShieldStatus>) {
    Heading(R.string.shields, R.string.shields_intro)
    shields.forEach { ShieldCard(it) }
}
@Composable
private fun Recovery(go: (Page) -> Unit) {
    Heading(R.string.recovery, R.string.recovery_intro)
    Panel {
        Text(copy(R.string.support), style = MaterialTheme.typography.titleLarge)
        Text(copy(R.string.support_intro))
        Button(onClick = { go(Page.SUPPORT) }, modifier = Modifier.fillMaxWidth()) { Text(copy(R.string.open_support)) }
    }
    Panel { StatusPill(copy(R.string.not_implemented)); Text(copy(R.string.recovery_future)) }
}
@Composable
private fun Progress() {
    Heading(R.string.progress, R.string.progress_body)
    Panel { NooteenGlyph(Glyph.CHART, Modifier.size(44.dp)); Text(copy(R.string.no_data), style = MaterialTheme.typography.titleLarge)
        Text(copy(R.string.progress_future)); StatusPill(copy(R.string.not_implemented)) }
}
@Composable
private fun Settings(prefs: UiPreferences, appearance: (Appearance) -> Unit, language: (UiLanguage) -> Unit,
    reset: () -> Unit, go: (Page) -> Unit) {
    var confirm by rememberSaveable { mutableStateOf(false) }
    Heading(R.string.settings)
    Panel {
        Text(copy(R.string.appearance), style = MaterialTheme.typography.titleMedium)
        Column(Modifier.selectableGroup()) {
            Appearance.entries.forEach { value ->
                ChoiceRow(copy(when(value) { Appearance.SYSTEM -> R.string.system; Appearance.LIGHT -> R.string.light; Appearance.DARK -> R.string.dark }),
                    prefs.appearance == value) { appearance(value) }
            }
        }
    }
    LanguageOptions(prefs.language, language)
    Panel {
        Text(copy(R.string.setup_mode), style = MaterialTheme.typography.titleMedium)
        Text(copy(if(prefs.mode == SetupMode.FAMILY) R.string.family_mode else R.string.self_mode))
        OutlinedButton(onClick = { confirm = true }, modifier = Modifier.fillMaxWidth()) { Text(copy(R.string.restart_setup)) }
    }
    listOf(Page.COMMITMENT, Page.PARTNER, Page.PRIVACY, Page.HELP).forEach { target ->
        OutlinedButton(onClick = { go(target) }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
            NooteenGlyph(target.glyph); Spacer(Modifier.width(12.dp)); Text(copy(target.title), Modifier.weight(1f))
        }
    }
    Text(copy(R.string.design_version), color = MaterialTheme.colorScheme.onSurfaceVariant)
    if(confirm) AlertDialog(onDismissRequest = { confirm = false }, title = { Text(copy(R.string.restart_setup)) },
        text = { Text(copy(R.string.reset_body)) },
        confirmButton = { TextButton(onClick = { confirm = false; reset() }) { Text(copy(R.string.confirm)) } },
        dismissButton = { TextButton(onClick = { confirm = false }) { Text(copy(R.string.cancel)) } })
}
@Composable
private fun InfoPage(title: Int, body: Int) {
    Heading(title)
    Panel { Text(copy(body)) }
}
@Composable
private fun Support() {
    Heading(R.string.support, R.string.support_intro)
    Panel {
        Text(copy(R.string.support_step_1), style = MaterialTheme.typography.titleMedium)
        Text(copy(R.string.support_step_2))
        Text(copy(R.string.support_step_3))
        Text(copy(R.string.support_step_4))
    }
    Text(copy(R.string.support_note), color = MaterialTheme.colorScheme.onSurfaceVariant)
}
