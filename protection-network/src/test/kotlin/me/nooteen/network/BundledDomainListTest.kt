package me.nooteen.network

import java.io.ByteArrayInputStream
import java.security.MessageDigest
import org.junit.Assert.*
import org.junit.Test

class BundledDomainListTest {
    private fun read(s:String,count:Int):Set<String>{
        val bytes=s.toByteArray(Charsets.US_ASCII)
        val digest=MessageDigest.getInstance("SHA-256").digest(bytes).joinToString(""){"%02x".format(it.toInt() and 255)}
        return BundledDomainList.read(ByteArrayInputStream(bytes),count,digest)
    }
    @Test fun listAndAllowOverride(){
        val domains=read("example.org\nexample.net.test\n".lines().filter{it.isNotBlank()}.sorted().joinToString("\n")+"\n",2)
        val rules=DomainRules(UserRules(allowed=setOf("safe.example.org")),domains)
        assertEquals(RuleDecision.BLOCK,rules.decide("www.example.org"))
        assertEquals(RuleDecision.FORWARD,rules.decide("safe.example.org"))
        assertEquals(RuleDecision.FORWARD,rules.decide("notexample.org"))
    }
    @Test fun rejectsBadDigestCountAndOrder(){
        assertTrue(runCatching{BundledDomainList.read(ByteArrayInputStream("example.org\n".toByteArray()),1,"bad")}.isFailure)
        assertTrue(runCatching{read("example.org\n",2)}.isFailure)
        assertTrue(runCatching{read("z.example.org\na.example.org\n",2)}.isFailure)
        assertTrue(runCatching{read("example.org\nexample.org\n",2)}.isFailure)
        assertTrue(runCatching{read("bad domain\n",1)}.isFailure)
    }
}
