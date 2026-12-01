package me.nooteen.storage

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import androidx.room.*
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

@Entity(tableName = "encrypted_records")
data class EncryptedRecord(@PrimaryKey val id: String, val envelope: ByteArray)

@Dao
interface EncryptedRecordDao {
    @Query("SELECT * FROM encrypted_records WHERE id = :id LIMIT 1")
    suspend fun get(id: String): EncryptedRecord?
    @Upsert suspend fun put(record: EncryptedRecord)
    @Query("DELETE FROM encrypted_records WHERE id = :id") suspend fun delete(id: String)
}
@Database(entities = [EncryptedRecord::class], version = 1, exportSchema = true)
abstract class LocalDatabase : RoomDatabase() {
    abstract fun records(): EncryptedRecordDao
    companion object {
        fun open(context: Context): LocalDatabase = Room.databaseBuilder(
            context.applicationContext, LocalDatabase::class.java, "nooteen-private.db"
        ).build()
    }
}

/** Versioned AES-GCM envelope. IDs must be opaque, non-sensitive, caller-owned identifiers. */
class RecordCipher(private val alias: String = "nooteen.record.aes.v1") {
    private fun existingKey(): SecretKey? =
        (KeyStore.getInstance("AndroidKeyStore").apply { load(null) }.getKey(alias, null) as? SecretKey)

    private fun keyForEncryption(): SecretKey = synchronized(keyLock) {
        existingKey() ?: KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").run {
            init(KeyGenParameterSpec.Builder(alias,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setKeySize(256)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build())
            generateKey()
        }
    }
    fun encrypt(id: String, plaintext: ByteArray): ByteArray {
        require(id.isNotBlank() && id.length <= 128)
        require(plaintext.size <= MAX_BYTES)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, keyForEncryption())
        val iv = cipher.iv
        check(iv.size == IV_BYTES)
        cipher.updateAAD(aad(id))
        return byteArrayOf(1) + iv + cipher.doFinal(plaintext)
    }
    fun decrypt(id: String, envelope: ByteArray): ByteArray {
        require(id.isNotBlank() && id.length <= 128)
        require(envelope.size in (1 + IV_BYTES + 16)..(1 + IV_BYTES + MAX_BYTES + 16))
        require(envelope[0] == 1.toByte())
        val key = existingKey() ?: error("Local encryption key unavailable")
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, envelope.copyOfRange(1, 1 + IV_BYTES)))
        cipher.updateAAD(aad(id))
        return cipher.doFinal(envelope, 1 + IV_BYTES, envelope.size - 1 - IV_BYTES)
    }
    private fun aad(id: String) = ("nooteen:record:v1:" + id).toByteArray(Charsets.UTF_8)
    private companion object {
        const val IV_BYTES = 12
        const val MAX_BYTES = 1024 * 1024
        val keyLock = Any()
    }
}
class PrivateRecordStore(private val dao: EncryptedRecordDao, private val cipher: RecordCipher) {
    suspend fun put(id: String, plaintext: ByteArray) =
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            dao.put(EncryptedRecord(id, cipher.encrypt(id, plaintext)))
        }
    suspend fun get(id: String): ByteArray? =
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            dao.get(id)?.let { cipher.decrypt(id, it.envelope) }
        }
    suspend fun delete(id: String) = dao.delete(id)
}
