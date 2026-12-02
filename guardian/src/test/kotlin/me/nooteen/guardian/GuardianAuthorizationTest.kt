package me.nooteen.guardian

import org.junit.Assert.*
import org.junit.Test

class GuardianAuthorizationTest {
    @Test fun exactRequestAndSingleUse() {
        val gate = GuardianAuthorization()
        assertFalse(gate.consume("a", 0))
        gate.issue("a", 100)
        assertFalse(gate.consume("b", 101))
        assertFalse(gate.consume("a", 102))
        gate.issue("a", 103)
        assertTrue(gate.consume("a", 104))
        assertFalse(gate.consume("a", 105))
    }

    @Test fun expiryCancellationAndReplacement() {
        val gate = GuardianAuthorization()
        gate.issue("a", 100)
        assertFalse(gate.consume("a", 120100))
        gate.issue("a", 100)
        assertFalse(gate.consume("a", 99))
        gate.issue("a", 200)
        gate.issue("b", 201)
        assertTrue(gate.consume("b", 202))
        gate.issue("a", 203)
        gate.clear()
        assertFalse(gate.consume("a", 204))
    }
}
