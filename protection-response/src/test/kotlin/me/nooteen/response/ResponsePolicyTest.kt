package me.nooteen.response

import org.junit.Assert.*
import org.junit.Test

class ResponsePolicyTest {
    @Test fun independentEvidenceRemainsSeparate() {
        assertTrue(ResponsePolicy.advisories(0,0,false).isEmpty())
        assertEquals(setOf(Advisory.LOCAL_DNS_BLOCK),ResponsePolicy.advisories(10,0,false))
        assertEquals(setOf(Advisory.VISUAL_REVIEW,Advisory.AUDIO_REVIEW),ResponsePolicy.advisories(0,1,true))
        assertEquals(3,ResponsePolicy.advisories(Long.MAX_VALUE,1,true).size)
        assertTrue(ResponsePolicy.advisories(-1,-2,false).isEmpty())
    }
    @Test fun timerUsesElapsedTimeAndExpires() {
        val p=PauseSession.start(1000,PauseLength.SHORT)
        assertEquals(30,p.remainingSeconds(1000))
        assertEquals(30,p.remainingSeconds(1001))
        assertEquals(1,p.remainingSeconds(30999))
        assertEquals(0,p.remainingSeconds(31000))
        assertEquals(0,p.remainingSeconds(Long.MAX_VALUE))
        assertEquals(0,p.remainingSeconds(999))
    }
    @Test fun allOptionsBoundedAndInvalidTimeRejected() {
        for(length in PauseLength.entries){
            val p=PauseSession.start(0,length)
            assertEquals(length.seconds,p.remainingSeconds(0))
            assertEquals(0,p.remainingSeconds(length.seconds*1000L))
        }
        assertTrue(runCatching{PauseSession.start(-1,PauseLength.SHORT)}.isFailure)
    }
}
