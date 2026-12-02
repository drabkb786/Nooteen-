package me.nooteen.app

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import me.nooteen.network.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PackagedListTest {
    @Test fun listIntegrityAndRulePrecedence() {
        val ctx=InstrumentationRegistry.getInstrumentation().targetContext
        val domains=ctx.assets.open("network/adult-domains.txt").use { BundledDomainList.read(it) }
        assertEquals(BundledDomainList.EXPECTED_COUNT, domains.size)
        val example=domains.first()
        assertEquals(RuleDecision.BLOCK,DomainRules(UserRules(),domains).decide(example))
        assertEquals(RuleDecision.FORWARD,DomainRules(UserRules(allowed=setOf(example),safeSearch=false),domains).decide(example))
        assertEquals(RuleDecision.FORWARD,DomainRules(UserRules(),domains).decide("example.org"))
    }
}
