package me.nooteen.visual

import org.junit.Assert.*
import org.junit.Test

class VisualDecisionTest {
    @Test fun decisionsRejectMalformedModelOutputs() {
        assertEquals(VisualVerdict.INVALID, VisualDecision.classify(floatArrayOf(Float.NaN,0f,0f,1f,0f)))
        assertEquals(VisualVerdict.INVALID, VisualDecision.classify(floatArrayOf(1f,1f,0f,0f,0f)))
        assertEquals(VisualVerdict.INVALID, VisualDecision.classify(floatArrayOf(1f)))
        assertEquals(VisualVerdict.HIGH_SIGNAL, VisualDecision.classify(floatArrayOf(.01f,.02f,.02f,.94f,.01f)))
        assertEquals(VisualVerdict.UNCERTAIN, VisualDecision.classify(floatArrayOf(.01f,.01f,.18f,.01f,.79f)))
        assertEquals(VisualVerdict.LOW_SIGNAL, VisualDecision.classify(floatArrayOf(.02f,.01f,.94f,.01f,.02f)))
    }
    @Test fun threeSpacedSignalsAndCooldown() {
        val g=TemporalGate()
        assertFalse(g.observe(VisualVerdict.HIGH_SIGNAL,1000))
        assertFalse(g.observe(VisualVerdict.HIGH_SIGNAL,1100))
        assertFalse(g.observe(VisualVerdict.HIGH_SIGNAL,2000))
        assertTrue(g.observe(VisualVerdict.HIGH_SIGNAL,3000))
        assertFalse(g.observe(VisualVerdict.HIGH_SIGNAL,4000))
        assertFalse(g.observe(VisualVerdict.HIGH_SIGNAL,5000))
        assertFalse(g.observe(VisualVerdict.HIGH_SIGNAL,6000))
        assertFalse(g.observe(VisualVerdict.HIGH_SIGNAL,40000))
        assertFalse(g.observe(VisualVerdict.HIGH_SIGNAL,41000))
        assertTrue(g.observe(VisualVerdict.HIGH_SIGNAL,42000))
    }
    @Test fun uncertainOrGapResetsEvidence() {
        val g=TemporalGate()
        assertFalse(g.observe(VisualVerdict.HIGH_SIGNAL,1000))
        assertFalse(g.observe(VisualVerdict.UNCERTAIN,2000))
        assertFalse(g.observe(VisualVerdict.HIGH_SIGNAL,3000))
        assertFalse(g.observe(VisualVerdict.HIGH_SIGNAL,9000))
        assertFalse(g.observe(VisualVerdict.HIGH_SIGNAL,10000))
        assertTrue(g.observe(VisualVerdict.HIGH_SIGNAL,11000))
    }
}
