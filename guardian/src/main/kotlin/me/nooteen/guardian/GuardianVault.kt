package me.nooteen.guardian

import android.app.KeyguardManager
import android.content.Context
import android.os.Build
import android.os.SystemClock
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.spec.ECGenParameterSpec
import java.util.Base64
import me.nooteen.commitment.AttemptGate
import me.nooteen.commitment.Credential
import me.nooteen.partner.Protocol
import me.nooteen.storage.RecordCipher

class GuardianVault(context: Context, private val suffix: String = "") {
    private val app = context.applicationContext
    private val prefs = app.getSharedPreferences("guardian-v1" + suffix, Context.MODE_PRIVATE)
    private val signingAlias = "nooteen.guardian.sign.v1" + suffix
    private val encryptionAlias = "nooteen.guardian.aes.v1" + suffix
    private val cipher = RecordCipher(encryptionAlias)
    private val gate = AttemptGate()
    private val authorization = GuardianAuthorization()

    private fun keys() = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }

    fun configured(): Boolean = prefs.contains("credential")
    fun secureDevice(): Boolean = app.getSystemService(KeyguardManager::class.java).isDeviceSecure

    @Suppress("DEPRECATION")
    @Synchronized
    fun identity(): String {
        check(secureDevice() && configured())
        if (!keys().containsAlias(signingAlias)) {
            val builder = KeyGenParameterSpec.Builder(signingAlias, KeyProperties.PURPOSE_SIGN)
                .setAlgorithmParameterSpec(ECGenParameterSpec("secp256r1"))
                .setDigests(KeyProperties.DIGEST_SHA256)
                .setUserAuthenticationRequired(true)
            if (Build.VERSION.SDK_INT >= 30) {
                builder.setUserAuthenticationParameters(30, KeyProperties.AUTH_DEVICE_CREDENTIAL)
            } else {
                builder.setUserAuthenticationValidityDurationSeconds(30)
            }
            KeyPairGenerator.getInstance(KeyProperties.KEY_ALGORITHM_EC, "AndroidKeyStore").apply {
                initialize(builder.build())
            }.generateKeyPair()
        }
        return Protocol.keyToken(requireNotNull(keys().getCertificate(signingAlias)).publicKey)
    }

    @Synchronized
    fun configure(secret: CharArray) {
        check(!configured() && secureDevice())
        val credential = Credential.create(secret)
        val raw = credential.salt + credential.digest
        try {
            val encrypted = cipher.encrypt("guardian-password", raw)
            check(prefs.edit().putString("credential", Base64.getEncoder().encodeToString(encrypted)).commit())
        } finally {
            raw.fill(0)
            credential.clear()
        }
    }

    enum class PasswordResult { OK, WRONG, WAIT }

    @Synchronized
    fun verify(request: String, secret: CharArray): PasswordResult {
        authorization.clear()
        check(configured() && secureDevice())
        require(Protocol.parse(request).recipient == Protocol.fingerprint(identity()))
        val now = SystemClock.elapsedRealtime()
        if (gate.remaining(now) > 0) return PasswordResult.WAIT
        val encrypted = Base64.getDecoder().decode(requireNotNull(prefs.getString("credential", null)))
        val raw = cipher.decrypt("guardian-password", encrypted)
        try {
            require(raw.size == 64)
            val salt = raw.copyOfRange(0, 32)
            val digest = raw.copyOfRange(32, 64)
            val credential = Credential.restore(salt, digest)
            salt.fill(0)
            digest.fill(0)
            try {
                return if (credential.matches(secret)) {
                    gate.reset()
                    authorization.issue(request, SystemClock.elapsedRealtime())
                    PasswordResult.OK
                } else {
                    gate.failure(SystemClock.elapsedRealtime())
                    PasswordResult.WRONG
                }
            } finally { credential.clear() }
        } finally { raw.fill(0) }
    }

    @Synchronized
    fun sign(request: String): String {
        check(secureDevice() && configured())
        check(authorization.consume(request, SystemClock.elapsedRealtime()))
        val ks = keys()
        val publicKey = requireNotNull(ks.getCertificate(signingAlias)).publicKey
        val privateKey = requireNotNull(ks.getKey(signingAlias, null)) as java.security.PrivateKey
        return Protocol.sign(request, KeyPair(publicKey, privateKey))
    }

    @Synchronized
    fun cancel() { authorization.clear() }

    @Synchronized
    fun reset() {
        authorization.clear()
        val ks = keys()
        if (ks.containsAlias(signingAlias)) ks.deleteEntry(signingAlias)
        if (ks.containsAlias(encryptionAlias)) ks.deleteEntry(encryptionAlias)
        check(prefs.edit().clear().commit())
        gate.reset()
    }
}
