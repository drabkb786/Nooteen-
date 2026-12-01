package me.nooteen.network

data class DnsDatagram(val ipv6: Boolean, val source: ByteArray, val destination: ByteArray,
    val sourcePort: Int, val payload: ByteArray)

object UdpPackets {
    val dnsV4 = byteArrayOf(10, 111, 0, 2)
    val dnsV6 = byteArrayOf(0xfd.toByte(),0x7e,0x6e,0x6f,0x6f,0x74,0x65,0x65,0,0,0,0,0,0,0,2)
    private fun u16(b: ByteArray, i: Int) = DnsWire.u16(b,i)
    private fun put(b: ByteArray, i: Int, n: Int) = DnsWire.put16(b,i,n)
    fun parse(b: ByteArray, size: Int): DnsDatagram? {
        if (size < 28 || size > b.size) return null
        val version = (b[0].toInt() and 255) ushr 4
        val v6 = version == 6
        val h: Int
        val total: Int
        val src: ByteArray
        val dst: ByteArray
        if (version == 4) {
            h = (b[0].toInt() and 15)*4
            if (h != 20 || b[9] != 17.toByte() || (u16(b,6) and 0x3fff) != 0) return null
            total = u16(b,2)
            src=b.copyOfRange(12,16); dst=b.copyOfRange(16,20)
            if (!dst.contentEquals(dnsV4)) return null
        } else if (v6) {
            h=40
            if(size<48 || b[6]!=17.toByte()) return null
            total=40+u16(b,4)
            src=b.copyOfRange(8,24); dst=b.copyOfRange(24,40)
            if(!dst.contentEquals(dnsV6)) return null
        } else return null
        if(total!=size || h+8>total || u16(b,h+2)!=53) return null
        val udp=u16(b,h+4)
        if(udp<8 || h+udp!=total || udp-8>4096 || u16(b,h)==0) return null
        return DnsDatagram(v6,src,dst,u16(b,h),b.copyOfRange(h+8,total))
    }
    private fun sum(bytes: ByteArray, start: Int=0, end: Int=bytes.size): Long {
        var result=0L; var i=start
        while(i+1<end){result+=u16(bytes,i);i+=2}
        if(i<end) result+=(bytes[i].toInt() and 255) shl 8
        return result
    }
    private fun finish(input: Long): Int {
        var n=input
        while(n ushr 16 != 0L) n=(n and 0xffff)+(n ushr 16)
        return n.toInt().inv() and 0xffff
    }
    fun reply(d: DnsDatagram, dns: ByteArray): ByteArray {
        require(dns.size <= 1232)
        val h=if(d.ipv6) 40 else 20
        val len=dns.size+8
        val b=ByteArray(h+len)
        if(d.ipv6){
            b[0]=0x60;put(b,4,len);b[6]=17;b[7]=64
            d.destination.copyInto(b,8);d.source.copyInto(b,24)
        }else{
            b[0]=0x45;put(b,2,b.size);b[8]=64;b[9]=17
            d.destination.copyInto(b,12);d.source.copyInto(b,16)
            put(b,10,finish(sum(b,0,20)))
        }
        put(b,h,53);put(b,h+2,d.sourcePort);put(b,h+4,len)
        dns.copyInto(b,h+8)
        val checksum=finish(sum(d.destination)+sum(d.source)+17L+len+sum(b,h,b.size))
        put(b,h+6,if(checksum==0) 0xffff else checksum)
        return b
    }
}
