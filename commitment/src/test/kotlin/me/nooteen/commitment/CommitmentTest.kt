package me.nooteen.commitment
import org.junit.Assert.*
import org.junit.Test

class CommitmentTest {
    @Test fun sameBootUsesMonotonicTime(){
        val goal=Goal(10000,500,2,GoalLength.WEEK)
        assertEquals(goal.durationMs-1000,goal.remaining(Long.MAX_VALUE,1500,2))
        assertEquals(goal.durationMs-1000,goal.remaining(11000,10,3))
        assertEquals(goal.durationMs,goal.remaining(0,10,3))
        assertEquals(0L,goal.remaining(Long.MAX_VALUE,10,3))
    }
    @Test fun credentialSaltAndVerification(){
        val secret="example-pass-123".toCharArray()
        val a=Credential.create(secret);val b=Credential.create(secret)
        try{
            assertFalse(a.salt.contentEquals(b.salt))
            assertTrue(a.matches(secret))
            assertFalse(a.matches("different-password".toCharArray()))
            assertFalse(a.matches(charArrayOf('1')))
            val restored=Credential.restore(a.salt,a.digest)
            try{assertTrue(restored.matches(secret))}finally{restored.clear()}
        }finally{a.clear();b.clear();secret.fill('\u0000')}
    }
    @Test fun throttlesAndResets(){
        val g=AttemptGate()
        repeat(4){g.failure(1000)}
        assertEquals(0L,g.remaining(1000))
        g.failure(1000);assertEquals(30000L,g.remaining(1000))
        g.failure(1001);assertEquals(29999L,g.remaining(1001))
        g.failure(31000);assertEquals(60000L,g.remaining(31000))
        g.reset();assertEquals(0L,g.remaining(0))
    }
}
