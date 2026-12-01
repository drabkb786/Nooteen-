package me.nooteen.domain

import org.junit.Assert.*
import org.junit.Test

class FoundationTest {
    @Test fun foundationDoesNotClaimProtection() {
        assertEquals(3, FoundationStatus.shields().size)
        assertFalse(FoundationStatus.isProtected(FoundationStatus.shields()))
    }
    @Test fun missingOrDuplicateShieldFailsClosed() {
        val active = Shield.entries.map { ShieldStatus(it, ShieldState.ACTIVE) }
        assertTrue(FoundationStatus.isProtected(active))
        assertFalse(FoundationStatus.isProtected(emptyList()))
        assertFalse(FoundationStatus.isProtected(active.dropLast(1)))
        assertFalse(FoundationStatus.isProtected(active + active.first()))
        assertFalse(FoundationStatus.isProtected(active.map {
            if (it.shield == Shield.AUDIO) it.copy(state = ShieldState.ERROR) else it
        }))
    }
}
