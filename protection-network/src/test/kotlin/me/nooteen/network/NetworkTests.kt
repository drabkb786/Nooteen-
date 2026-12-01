package me.nooteen.network

import org.junit.Assert.*
import org.junit.Test

class NetworkTests {
    @Test fun domainBoundariesAndOverrides() {
        val rules=DomainRules(UserRules(setOf("example.com"),setOf("safe.example.com")))
        assertEquals(RuleDecision.BLOCK,rules.decide("WWW.Example.COM."))
        assertEquals(RuleDecision.FORWARD,rules.decide("notexample.com"))
        assertEquals(RuleDecision.FORWARD,rules.decide("safe.example.com"))
        assertEquals(RuleDecision.SAFE_SEARCH,rules.decide("www.google.com"))
        assertNull(DomainNames.normalize("https://example.com/path"))
        assertEquals("xn--bcher-kva.de",DomainNames.normalize("bücher.de"))
        assertTrue(runCatching { DomainNames.parse("bad domain") }.isFailure)
    }
    @Test fun dnsBlocksAndSafeSearch() {
        val q=DnsWire.makeQuery("www.google.com",12345)
        val question=requireNotNull(DnsWire.query(q))
        val denied=DnsWire.blocked(q,question)
        assertEquals(3,DnsWire.u16(denied,2) and 15)
        assertTrue(DnsWire.responseMatches(q,denied))
        val safe=DnsWire.safeSearch(q,question)
        assertEquals(1,DnsWire.u16(safe,6))
        assertArrayEquals(byteArrayOf(216.toByte(),239.toByte(),38,120),safe.takeLast(4).toByteArray())
        assertFalse(DnsWire.responseMatches(DnsWire.makeQuery("example.org",12345),safe))
        assertNull(DnsWire.query(q.copyOf(14)))
        val compressed=q.copyOf().apply{this[12]=0xC0.toByte()}
        assertNull(DnsWire.query(compressed))
    }
    @Test fun ipv4AndIpv6ReplyHeaders() {
        val q=DnsWire.makeQuery("example.org")
        for(v6 in listOf(false,true)){
            val source=if(v6) ByteArray(16).apply{this[0]=0xfd.toByte();this[15]=1} else byteArrayOf(10,111,0,1)
            val dest=if(v6) UdpPackets.dnsV6 else UdpPackets.dnsV4
            val d=DnsDatagram(v6,source,dest,40000,q)
            val reply=UdpPackets.reply(d,DnsWire.blocked(q,requireNotNull(DnsWire.query(q))))
            val h=if(v6)40 else 20
            assertEquals(53,DnsWire.u16(reply,h))
            assertEquals(40000,DnsWire.u16(reply,h+2))
            assertNotEquals(0,DnsWire.u16(reply,h+6))
            assertArrayEquals(dest,reply.copyOfRange(if(v6)8 else 12,if(v6)24 else 16))
        }
    }
    @Test fun rejectsMalformedPackets() {
        assertNull(UdpPackets.parse(ByteArray(20),20))
        assertNull(UdpPackets.parse(ByteArray(48),48))
        val q=DnsWire.makeQuery("example.org")
        val p=ByteArray(28+q.size)
        p[0]=0x45;p[9]=17
        DnsWire.put16(p,2,p.size);DnsWire.put16(p,20,51000);DnsWire.put16(p,22,53)
        DnsWire.put16(p,24,q.size+8)
        byteArrayOf(10,111,0,1).copyInto(p,12);UdpPackets.dnsV4.copyInto(p,16);q.copyInto(p,28)
        assertArrayEquals(q,requireNotNull(UdpPackets.parse(p,p.size)).payload)
        p[6]=0x20
        assertNull(UdpPackets.parse(p,p.size))
    }
}
