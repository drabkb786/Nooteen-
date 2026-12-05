package me.nooteen.app

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextOverflow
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
private fun selectedDestination(page: Page): Page = if (page in mainPages) page else parent(page)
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
            val pageStates = rememberSaveableStateHolder()
            val go: (Page) -> Unit = { page = it }
            BackHandler(page != Page.HOME) { page = parent(page) }
            BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding().imePadding()) {
                val density = LocalDensity.current
                val wide = maxWidth >= 720.dp
                val compact = maxWidth < 380.dp || density.fontScale > 1.3f
                val keyboardOpen = WindowInsets.ime.getBottom(density) > 0
                Row(Modifier.fillMaxSize()) {
                    if (wide) NavigationRail(modifier = Modifier.width(104.dp).verticalScroll(rememberScrollState()),
                        containerColor = MaterialTheme.colorScheme.background, windowInsets = WindowInsets(0, 0, 0, 0)) {
                        BrandMark(Modifier.padding(vertical = 18.dp))
                        mainPages.forEach { target ->
                            NavigationRailItem(selected = selectedDestination(page) == target, onClick = { go(target) },
                                modifier = Modifier.testTag("nav-${target.name}"),
                                icon = { NooteenGlyph(target.glyph) },
                                label = { Text(copy(target.title), textAlign = TextAlign.Center) })
                        }
                    }
                    Scaffold(modifier = Modifier.weight(1f), containerColor = MaterialTheme.colorScheme.background,
                        contentWindowInsets = WindowInsets(0, 0, 0, 0),
                        topBar = {
                            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (page !in mainPages) {
                                    val backLabel = copy(R.string.back)
                                    IconButton(onClick = { go(parent(page)) }, modifier = Modifier.semantics { contentDescription = backLabel }) {
                                        NooteenGlyph(Glyph.ARROW, Modifier.rotate(180f))
                                    }
                                } else BrandMark(Modifier.size(38.dp))
                                Text(copy(R.string.brand), Modifier.weight(1f), style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.primary)
                                if (page != Page.SETTINGS) {
                                    val settingsLabel = copy(R.string.settings)
                                    IconButton(onClick = { go(Page.SETTINGS) }, modifier = Modifier.testTag("open-settings")
                                        .semantics { contentDescription = settingsLabel }) { NooteenGlyph(Glyph.SETTINGS) }
                                }
                            }
                        },
                        bottomBar = {
                            if (!wide && !keyboardOpen) NavigationBar(windowInsets = WindowInsets(0, 0, 0, 0),
                                containerColor = MaterialTheme.colorScheme.surface, tonalElevation = 0.dp) {
                                mainPages.forEach { target ->
                                    val selected = selectedDestination(page) == target
                                    val label = copy(target.title)
                                    NavigationBarItem(selected = selected, onClick = { go(target) },
                                        modifier = Modifier.testTag("nav-${target.name}").semantics { contentDescription = label },
                                        icon = { NooteenGlyph(target.glyph) }, alwaysShowLabel = !compact,
                                        label = { Text(label, maxLines = 2, overflow = TextOverflow.Ellipsis,
                                            textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall) })
                                }
                            }
                        }
                    ) { insets ->
                        Box(Modifier.fillMaxSize().padding(insets).consumeWindowInsets(insets), contentAlignment = Alignment.TopCenter) {
                            AnimatedContent(targetState = page, modifier = Modifier.fillMaxSize(), label = "page") { selected ->
                                pageStates.SaveableStateProvider(selected.name) {
                                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                                        Column(Modifier.widthIn(max = 680.dp).fillMaxWidth().testTag("page-${selected.name}")
                                            .verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 16.dp),
                                            verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                            if (state.error) ErrorPanel(retry)
                                            when (selected) {
                                                Page.HOME -> { Home(prefs, shields, go); responseControls?.invoke() }
                                                Page.SHIELDS -> Shields(shields, networkControls, visualControls, audioControls)
                                                Page.RECOVERY -> {
                                                    if (recoveryControls != null) {
                                                        Heading(R.string.recovery, R.string.recovery_intro)
                                                        SectionLink(copy(R.string.support), Glyph.HEART) { go(Page.SUPPORT) }
                                                        recoveryControls()
                                                    } else Recovery(go)
                                                    responseControls?.invoke()
                                                }
                                                Page.PROGRESS -> {
                                                    Heading(R.string.progress)
                                                    if (progressControls != null) progressControls() else Progress()
                                                }
                                                Page.SETTINGS -> Settings(prefs, changeAppearance, changeLanguage, resetSetup, go)
                                                Page.PRIVACY -> InfoPage(R.string.privacy, R.string.privacy_body)
                                                Page.HELP -> InfoPage(R.string.help, R.string.help_body)
                                                Page.COMMITMENT -> {
                                                    Heading(R.string.commitment)
                                                    if (commitmentControls != null) commitmentControls() else Panel { Text(copy(R.string.commitment_body)) }
                                                }
                                                Page.PARTNER -> {
                                                    Heading(R.string.partner)
                                                    if (partnerControls != null) partnerControls() else Panel { Text(copy(R.string.partner_body)) }
                                                }
                                                Page.SUPPORT -> { Support(); supportControls?.invoke() }
                                            }
                                            Spacer(Modifier.height(8.dp))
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
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(copy(id), style = MaterialTheme.typography.headlineMedium, modifier = Modifier.semantics { heading() })
        if (sub != null) Text(copy(sub), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
    }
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
        Column(Modifier.widthIn(max = 600.dp).fillMaxSize()) {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    BrandMark()
                    Text(copy(R.string.brand), Modifier.weight(1f), style = MaterialTheme.typography.headlineLarge)
                }
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(copy(listOf(R.string.step_one, R.string.step_two, R.string.step_three)[step]),
                        style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    LinearProgressIndicator(progress = { (step + 1) / 3f }, modifier = Modifier.fillMaxWidth().height(6.dp))
                }
                when (step) {
                    0 -> { Heading(R.string.welcome, R.string.welcome_body); LanguageOptions(prefs.language, changeLanguage) }
                    1 -> {
                        Heading(R.string.choose_mode, R.string.mode_explainer)
                        Panel {
                            Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                ChoiceOption(copy(R.string.self_mode), mode == SetupMode.SELF,
                                    supporting = copy(R.string.self_body)) { mode = SetupMode.SELF }
                                ChoiceOption(copy(R.string.family_mode), mode == SetupMode.FAMILY,
                                    supporting = copy(R.string.family_body)) { mode = SetupMode.FAMILY }
                            }
                        }
                    }
                    else -> {
                        Heading(R.string.review, R.string.review_body)
                        Panel { NooteenGlyph(Glyph.LOCK, color = MaterialTheme.colorScheme.primary); Text(copy(R.string.local_privacy)) }
                        Panel { Text(copy(R.string.build_warning), color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    }
                }
                if (error) Text(copy(R.string.settings_error), color = MaterialTheme.colorScheme.error)
            }
            Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { if (step < 2) step++ else finish(mode) }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                    Text(copy(if (step < 2) R.string.next else R.string.finish), textAlign = TextAlign.Center)
                }
                if (step > 0) TextButton(onClick = { step-- }, modifier = Modifier.fillMaxWidth()) { Text(copy(R.string.back)) }
            }
        }
    }
}

@Composable
private fun LanguageOptions(language: UiLanguage, change: (UiLanguage) -> Unit) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    SectionLink(copy(R.string.language), Glyph.SETTINGS, language.label) { expanded = true }
    if (expanded) AlertDialog(onDismissRequest = { expanded = false }, title = { Text(copy(R.string.language)) },
        text = {
            Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()).selectableGroup(),
                verticalArrangement = Arrangement.spacedBy(4.dp)) {
                UiLanguage.entries.forEach { value ->
                    ChoiceOption(value.label, language == value) { change(value); expanded = false }
                }
            }
        }, confirmButton = {}, dismissButton = { TextButton(onClick = { expanded = false }) { Text(copy(R.string.cancel)) } })
}

@Composable
private fun Home(prefs: UiPreferences, shields: List<ShieldStatus>, go: (Page) -> Unit) {
    Heading(R.string.home_title, if (prefs.mode == SetupMode.FAMILY) R.string.family_selected else R.string.self_selected)
    val active = shields.any { it.state == ShieldState.ACTIVE }
    val networkActive = shields.any { it.shield == Shield.NETWORK && it.state == ShieldState.ACTIVE }
    val scheme = MaterialTheme.colorScheme
    Surface(shape = MaterialTheme.shapes.extraLarge, border = BorderStroke(1.dp, scheme.primary.copy(alpha = 0.25f))) {
        Column(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(scheme.primaryContainer, scheme.surface)))
            .padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                NooteenGlyph(Glyph.SHIELD, Modifier.size(36.dp), scheme.primary)
                Text(copy(R.string.status_title), Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
            }
            StatusPill(copy(if (networkActive) R.string.network_only else if (active) R.string.active else R.string.protection_off), active)
            Button(onClick = { go(Page.SHIELDS) }, modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp)) {
                Text(copy(R.string.view_shields), Modifier.weight(1f), textAlign = TextAlign.Center)
                NooteenGlyph(Glyph.ARROW, Modifier.size(20.dp))
            }
        }
    }
    Panel {
        Text(copy(R.string.shields), style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
        shields.forEachIndexed { index, status ->
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(copy(shieldTitle(status.shield)), style = MaterialTheme.typography.bodyLarge)
                StatusPill(copy(shieldLabel(status.state)), status.state == ShieldState.ACTIVE)
            }
            if (index < shields.lastIndex) HorizontalDivider(color = scheme.outlineVariant.copy(alpha = 0.5f))
        }
    }
    SectionLink(copy(R.string.support), Glyph.HEART, copy(R.string.support_intro)) { go(Page.SUPPORT) }
    SectionLink(copy(R.string.commitment), Glyph.LOCK) { go(Page.COMMITMENT) }
    SectionLink(copy(R.string.privacy), Glyph.INFO) { go(Page.PRIVACY) }
}

private fun shieldTitle(shield: Shield) = when (shield) {
    Shield.NETWORK -> R.string.network_shield
    Shield.VISUAL -> R.string.visual_shield
    Shield.AUDIO -> R.string.audio_shield
}

private fun shieldLabel(state: ShieldState) = when (state) {
    ShieldState.NOT_IMPLEMENTED -> R.string.not_implemented
    ShieldState.INACTIVE -> R.string.protection_off
    ShieldState.ACTIVE -> R.string.active
    ShieldState.UNAVAILABLE -> R.string.unavailable
    ShieldState.ERROR -> R.string.shield_error
}

@Composable
private fun ShieldCard(status: ShieldStatus) {
    Panel {
        Text(copy(shieldTitle(status.shield)), style = MaterialTheme.typography.titleMedium)
        StatusPill(copy(shieldLabel(status.state)), status.state == ShieldState.ACTIVE)
        Text(copy(when (status.shield) {
            Shield.NETWORK -> R.string.network_body
            Shield.VISUAL -> R.string.visual_body
            Shield.AUDIO -> R.string.audio_body
        }), color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun Shields(shields: List<ShieldStatus>, network: (@Composable () -> Unit)?,
    visual: (@Composable () -> Unit)?, audio: (@Composable () -> Unit)?) {
    var selected by rememberSaveable { mutableStateOf(Shield.NETWORK) }
    val states = rememberSaveableStateHolder()
    Heading(R.string.shields, R.string.shields_intro)
    ChoiceChips(Shield.entries.toList(), selected, { copy(shieldTitle(it)) }) { selected = it }
    states.SaveableStateProvider(selected.name) {
        val controls = when (selected) { Shield.NETWORK -> network; Shield.VISUAL -> visual; Shield.AUDIO -> audio }
        if (controls != null) controls() else shields.firstOrNull { it.shield == selected }?.let { ShieldCard(it) }
    }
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
        ChoiceChips(Appearance.entries.toList(), prefs.appearance, {
            copy(when (it) { Appearance.SYSTEM -> R.string.system; Appearance.LIGHT -> R.string.light; Appearance.DARK -> R.string.dark })
        }, onSelect = appearance)
    }
    LanguageOptions(prefs.language, language)
    Panel {
        Text(copy(R.string.setup_mode), style = MaterialTheme.typography.titleMedium)
        Text(copy(if(prefs.mode == SetupMode.FAMILY) R.string.family_mode else R.string.self_mode))
        OutlinedButton(onClick = { confirm = true }, modifier = Modifier.fillMaxWidth()) { Text(copy(R.string.restart_setup)) }
    }
    listOf(Page.COMMITMENT, Page.PARTNER, Page.PRIVACY, Page.HELP).forEach { target ->
        SectionLink(copy(target.title), target.glyph) { go(target) }
    }
    Text(copy(R.string.design_version), color = MaterialTheme.colorScheme.onSurfaceVariant)
    if(confirm) AlertDialog(onDismissRequest = { confirm = false }, title = { Text(copy(R.string.restart_setup)) },
        text = { me.nooteen.design.DialogText(copy(R.string.reset_body)) },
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
