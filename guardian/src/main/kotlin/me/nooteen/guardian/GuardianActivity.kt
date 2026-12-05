package me.nooteen.guardian

import android.app.Activity
import android.app.KeyguardManager
import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import android.os.SystemClock
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.Lifecycle
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.nooteen.design.*
import me.nooteen.domain.UiLanguage
import me.nooteen.partner.Protocol

class GuardianActivity : ComponentActivity() {
    private lateinit var vault: GuardianVault
    private var configured by mutableStateOf(false)
    private var secure by mutableStateOf(false)
    private var busy by mutableStateOf(false)
    private var identity by mutableStateOf<String?>(null)
    private var response by mutableStateOf<String?>(null)
    private var notice by mutableStateOf<Int?>(null)
    private var language by mutableStateOf(UiLanguage.ENGLISH)
    private var inputEpoch by mutableIntStateOf(0)
    private var pending: String? = null
    private var pendingAt = 0L

    private val credentialPrompt = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val token = pending
        val age = SystemClock.elapsedRealtime() - pendingAt
        pending = null
        pendingAt = 0L
        busy = false
        if (result.resultCode == Activity.RESULT_OK && token != null && age in 0..120000) {
            work {
                response = withContext(Dispatchers.IO) { vault.sign(token) }
                notice = R.string.g_approved
            }
        } else {
            if (::vault.isInitialized) vault.cancel()
            notice = R.string.g_cancelled
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        vault = GuardianVault(this)
        configured = vault.configured()
        secure = vault.secureDevice()
        val saved = getSharedPreferences("guardian-display", MODE_PRIVATE).getString("language", null)
        language = UiLanguage.entries.firstOrNull { it.name == saved } ?: UiLanguage.ENGLISH
        setContent {
            val resources = remember(language) {
                createConfigurationContext(Configuration(this@GuardianActivity.resources.configuration).apply {
                    setLocale(Locale.forLanguageTag(language.tag))
                }).resources
            }
            CompositionLocalProvider(LocalLayoutDirection provides if (language.rtl) LayoutDirection.Rtl else LayoutDirection.Ltr) {
                NooteenTheme(isSystemInDarkTheme()) {
                    key(inputEpoch) { Screen { resources.getString(it) } }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (::vault.isInitialized) secure = vault.secureDevice()
    }

    override fun onStop() {
        identity = null
        response = null
        inputEpoch++
        super.onStop()
    }

    override fun onDestroy() {
        pending = null
        if (::vault.isInitialized) vault.cancel()
        super.onDestroy()
    }

    private fun work(action: suspend () -> Unit) {
        if (busy) return
        busy = true
        notice = null
        lifecycleScope.launch {
            try { action() }
            catch (e: CancellationException) { throw e }
            catch (_: Exception) { notice = R.string.g_error }
            finally { if (pending == null) busy = false }
        }
    }

    private fun configure(secret: CharArray) = work {
        try {
            withContext(Dispatchers.IO) { vault.configure(secret) }
            configured = true
            notice = R.string.g_configured
        } finally { secret.fill('\u0000') }
    }

    @Suppress("DEPRECATION")
    private fun approve(token: String, secret: CharArray) = work {
        response = null
        try {
            val check = withContext(Dispatchers.IO) {
                vault.verify(token, secret)
            }
            when (check) {
                GuardianVault.PasswordResult.WRONG -> notice = R.string.commitment_wrong
                GuardianVault.PasswordResult.WAIT -> notice = R.string.commitment_wait
                GuardianVault.PasswordResult.OK -> {
                    val guard = getSystemService(KeyguardManager::class.java)
                    val prompt = guard.createConfirmDeviceCredentialIntent(getString(R.string.partner_sign), getString(R.string.g_device_auth))
                    if (prompt == null || !lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                        vault.cancel()
                        notice = R.string.g_cancelled
                    } else {
                        pending = token
                        pendingAt = SystemClock.elapsedRealtime()
                        try { credentialPrompt.launch(prompt) }
                        catch (e: Exception) { pending = null; pendingAt = 0L; vault.cancel(); throw e }
                    }
                }
            }
        } finally { secret.fill('\u0000') }
    }

    private fun reset() = work {
        withContext(Dispatchers.IO) { vault.reset() }
        configured = false
        identity = null
        response = null
        inputEpoch++
        notice = R.string.g_reset_done
    }

    @Composable
    private fun Screen(label: (Int) -> String) {
        var menu by remember { mutableStateOf(false) }
        var secret by remember { mutableStateOf("") }
        var repeat by remember { mutableStateOf("") }
        var request by remember { mutableStateOf("") }
        var review by remember { mutableStateOf(false) }
        var resetConfirm by remember { mutableStateOf(false) }
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Box(Modifier.fillMaxSize().safeDrawingPadding().imePadding(), contentAlignment = Alignment.TopCenter) {
                Column(Modifier.widthIn(max = 640.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        BrandMark()
                        Text(label(R.string.app_name), Modifier.weight(1f), style = MaterialTheme.typography.headlineMedium)
                    }
                    Panel {
                        Text(label(R.string.g_intro))
                        Text(label(R.string.g_limits), style = MaterialTheme.typography.bodyMedium)
                        Box {
                            OutlinedButton(onClick = { menu = true }) { Text(label(R.string.language) + " · " + language.label) }
                            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                                UiLanguage.entries.forEach { item ->
                                    DropdownMenuItem(text = { Text(item.label) }, onClick = {
                                        language = item
                                        getSharedPreferences("guardian-display", MODE_PRIVATE).edit().putString("language", item.name).apply()
                                        menu = false
                                    })
                                }
                            }
                        }
                    }
                    if (!secure) Panel { Text(label(R.string.g_screen_lock), color = MaterialTheme.colorScheme.error) }
                    Panel {
                        StatusPill(label(if (configured) R.string.g_configured else R.string.g_setup), configured && secure)
                        if (!configured) {
                            Text(label(R.string.commitment_password_hint))
                            Password(secret, { secret = it }, label(R.string.commitment_secret))
                            Password(repeat, { repeat = it }, label(R.string.commitment_confirm_secret))
                            Button(modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp), enabled = secure && !busy && secret == repeat && secret.length in 8..64 && secret.any { !it.isWhitespace() },
                                onClick = { val chars = secret.toCharArray(); secret = ""; repeat = ""; configure(chars) }) {
                                Text(label(R.string.confirm))
                            }
                        } else {
                            Text(label(R.string.g_pair))
                            OutlinedButton(modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp), enabled = secure && !busy, onClick = {
                                work { identity = withContext(Dispatchers.IO) { vault.identity() } }
                            }) { Text(label(R.string.partner_identity)) }
                            identity?.let {
                                Text(label(R.string.partner_fingerprint))
                                TokenText(Protocol.fingerprint(it))
                                Share(it, label(R.string.partner_share))
                            }
                            HorizontalDivider()
                            Text(label(R.string.g_device_auth))
                            OutlinedTextField(request, { if (it.length <= Protocol.MAX_TOKEN) { request = it; response = null } },
                                label = { Text(label(R.string.partner_request)) }, minLines = 2, maxLines = 4, modifier = Modifier.fillMaxWidth(), enabled = !busy)
                            Password(secret, { secret = it }, label(R.string.commitment_secret))
                            val valid = remember(request) { runCatching { Protocol.parse(request.trim()) }.isSuccess }
                            Button(modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp), enabled = !busy && secure && valid && secret.isNotBlank(), onClick = { review = true }) {
                                Text(label(R.string.partner_sign))
                            }
                            response?.let { Share(it, label(R.string.partner_share)) }
                        }
                    }
                    notice?.let { Text(label(it), color = MaterialTheme.colorScheme.onSurface) }
                    if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                    Panel {
                        Text(label(R.string.g_reset_body))
                        OutlinedButton(enabled = !busy, onClick = { resetConfirm = true }) { Text(label(R.string.g_reset)) }
                    }
                }
            }
        }
        if (review) AlertDialog(onDismissRequest = { review = false },
            title = { Text(label(R.string.partner_sign)) }, text = { DialogText(label(R.string.partner_review)) },
            confirmButton = { TextButton(onClick = {
                review = false
                val chars = secret.toCharArray()
                val token = request.trim()
                secret = ""; request = ""
                approve(token, chars)
            }) { Text(label(R.string.confirm)) } },
            dismissButton = { TextButton(onClick = { review = false }) { Text(label(R.string.cancel)) } })
        if (resetConfirm) AlertDialog(onDismissRequest = { resetConfirm = false },
            title = { Text(label(R.string.g_reset)) }, text = { DialogText(label(R.string.g_reset_body)) },
            confirmButton = { TextButton(onClick = { resetConfirm = false; reset() }) { Text(label(R.string.confirm)) } },
            dismissButton = { TextButton(onClick = { resetConfirm = false }) { Text(label(R.string.cancel)) } })
    }

    @Composable
    private fun Password(value: String, set: (String) -> Unit, label: String) {
        OutlinedTextField(value, { if (it.length <= 64) set(it) }, label = { Text(label) }, singleLine = true,
            enabled = !busy, visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password), modifier = Modifier.fillMaxWidth())
    }

    @Composable
    private fun Share(token: String, label: String) {
        val matrix = remember(token) { QRCodeWriter().encode(token, BarcodeFormat.QR_CODE, 240, 240) }
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Canvas(Modifier.widthIn(max = 240.dp).fillMaxWidth().aspectRatio(1f)) {
                drawRect(Color.White)
                val step = minOf(size.width / matrix.width, size.height / matrix.height)
                for (y in 0 until matrix.height) for (x in 0 until matrix.width) if (matrix.get(x, y))
                    drawRect(Color.Black, Offset(x * step, y * step), Size(step, step))
            }
        }
        TokenText(token)
        OutlinedButton(onClick = {
            startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, token), null))
        }) { Text(label) }
    }
}
