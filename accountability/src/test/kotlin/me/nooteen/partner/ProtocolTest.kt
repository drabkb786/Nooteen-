package me.nooteen.partner

import java.security.KeyPairGenerator
import java.security.spec.ECGenParameterSpec
import org.junit.Assert.*
import org.junit.Test

class ProtocolTest {
    private fun keys()=KeyPairGenerator.getInstance("EC").apply{initialize(ECGenParameterSpec("secp256r1"))}.generateKeyPair()
    @Test fun roundTripAndSingleUse(){
        val k=keys();val p=PendingApproval()
        val pub=Protocol.publicKey(Protocol.keyToken(k.public))
        val r=p.issue(pub,"example.org","",true,100)
        val a=Protocol.sign(r,k)
        assertFalse(p.consume(pub,a,"other.org","",true,101))
        assertFalse(p.consume(pub,a,"example.org","",false,101))
        assertTrue(p.consume(pub,a,"example.org","",true,101))
        assertFalse(p.consume(pub,a,"example.org","",true,102))
    }
    @Test fun wrongKeyAndExpiry(){
        val k=keys();val wrong=keys();val p=PendingApproval()
        val r=p.issue(k.public,"","",true,100)
        assertTrue(runCatching{Protocol.sign(r,wrong)}.isFailure)
        val a=Protocol.sign(r,k)
        assertFalse(p.consume(wrong.public,a,"","",true,101))
        assertFalse(p.consume(k.public,a,"","",true,100+Protocol.TTL_MS))
    }
    @Test fun replacementAndCancellation(){
        val k=keys();val p=PendingApproval()
        val r=p.issue(k.public,"","",true,100)
        val a=Protocol.sign(r,k)
        val next=p.issue(k.public,"","",true,101)
        assertNotEquals(r,next)
        assertFalse(p.consume(k.public,a,"","",true,102))
        p.clear()
        assertFalse(p.consume(k.public,Protocol.sign(next,k),"","",true,102))
    }
    @Test fun malformedTokens(){
        for(s in listOf("","N8R1.x.y.z","N8K1."+ "a".repeat(600),"N8K1.A=")){
            assertTrue(runCatching{Protocol.parse(s)}.isFailure)
            assertTrue(runCatching{Protocol.publicKey(s)}.isFailure)
        }
    }
}
