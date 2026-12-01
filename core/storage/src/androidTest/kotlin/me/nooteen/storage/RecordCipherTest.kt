package me.nooteen.storage

import androidx.test.ext.junit.runners.AndroidJUnit4
import java.security.KeyStore
import java.util.UUID
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RecordCipherTest {
    @Test fun authenticatedEncryptionAndRandomIv() {
        val alias = "nooteen.test." + UUID.randomUUID()
        try {
            val cipher = RecordCipher(alias)
            val plain = "synthetic test record".toByteArray()
            val first = cipher.encrypt("record-a", plain)
            val second = cipher.encrypt("record-a", plain)
            assertArrayEquals(plain, cipher.decrypt("record-a", first))
            assertFalse(first.contentEquals(second))
            val tampered = first.copyOf().apply { this[lastIndex] = (last().toInt() xor 1).toByte() }
            assertTrue(runCatching { cipher.decrypt("record-a", tampered) }.isFailure)
            assertTrue(runCatching { cipher.decrypt("record-b", first) }.isFailure)
        } finally {
            KeyStore.getInstance("AndroidKeyStore").apply { load(null); deleteEntry(alias) }
        }
    }
}
