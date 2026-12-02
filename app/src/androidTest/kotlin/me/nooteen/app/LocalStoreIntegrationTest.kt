package me.nooteen.app

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import me.nooteen.app.commitment.CommitmentStore
import me.nooteen.app.commitment.EditResult
import me.nooteen.app.recovery.RecoveryStore
import me.nooteen.app.network.NetworkRuleStore
import me.nooteen.commitment.GoalLength
import me.nooteen.recovery.*
import me.nooteen.storage.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.security.KeyStore
import java.time.LocalDate
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class LocalStoreIntegrationTest {
    @Test fun encryptedRecordsAndRecoveryAreIsolated() = runBlocking {
        val ctx=InstrumentationRegistry.getInstrumentation().targetContext
        val alias="nooteen.integration."+UUID.randomUUID()
        val db=Room.inMemoryDatabaseBuilder(ctx,LocalDatabase::class.java).build()
        val records=PrivateRecordStore(db.records(),RecordCipher(alias))
        val secret="integration-test-password".toCharArray()
        try {
            val commitment=CommitmentStore(records,ctx)
            val rules=NetworkRuleStore(records)
            val recovery=RecoveryStore(records)
            commitment.start(GoalLength.WEEK,secret)
            assertEquals(EditResult.WRONG_SECRET,commitment.authorizeEdit("wrong-secret".toCharArray()){error("must not write")})
            assertEquals(EditResult.SAVED,commitment.authorizeEdit(secret){rules.save("example.org","",true)})
            assertEquals(setOf("example.org"),rules.read().blocked)
            val entry=CheckIn(LocalDate.now(),DayOutcome.ON_GOAL,2,setOf(Trigger.STRESS),setOf(Habit.WALK),"test-only reflection")
            recovery.save(entry)
            assertEquals(entry,RecoveryStore(records).snapshot().days.single())
            recovery.clear()
            assertTrue(recovery.snapshot().days.isEmpty())
            assertTrue(commitment.snapshot().hasCredential)
            assertEquals(setOf("example.org"),rules.read().blocked)
            commitment.end()
            assertFalse(commitment.snapshot().hasCredential)
            assertEquals(setOf("example.org"),rules.read().blocked)
            records.put("recovery-v1","invalid json".toByteArray())
            assertTrue(runCatching{recovery.snapshot()}.isFailure)
            recovery.clear()
            assertTrue(recovery.snapshot().days.isEmpty())
        } finally {
            secret.fill('\u0000')
            db.close()
            KeyStore.getInstance("AndroidKeyStore").apply{load(null);deleteEntry(alias)}
        }
        Unit
    }
}
