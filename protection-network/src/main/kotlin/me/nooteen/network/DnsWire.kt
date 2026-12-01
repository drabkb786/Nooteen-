package me.nooteen.network

import java.util.Locale

data class Question(val name: String, val type: Int, val klass: Int, val end: Int)
object DnsWire {
    fun u16(b: ByteArray, i: Int): Int = ((b[i].toInt() and 255) shl 8) or (b[i+1].toInt() and 255)
    fun put16(b: ByteArray, i: Int, v: Int) { b[i] = (v ushr 8).toByte(); b[i+1] = v.toByte() }
    private fun question(b: ByteArray): Question? {
        if (b.size < 17 || u16(b,4) != 1) return null
        var p = 12
        val labels = mutableListOf<String>()
        while (p < b.size) {
            val n = b[p++].toInt() and 255
            if (n == 0) {
                if (p+4 > b.size || p-12 > 255) return null
                return Question(labels.joinToString(".").lowercase(Locale.ROOT), u16(b,p), u16(b,p+2), p+4)
            }
            if (n > 63 || p+n > b.size || p+n-12 > 254) return null
            // Only printable DNS labels; underscores are legitimate service labels.
            if ((p until p+n).any { (b[it].toInt() and 255) !in 33..126 || b[it] == '.'.code.toByte() }) return null
            labels.add(String(b,p,n,Charsets.US_ASCII)); p += n
        }
        return null
    }
    fun query(b: ByteArray): Question? {
        if (b.size !in 17..4096 || (u16(b,2) and 0xF800) != 0 ||
            u16(b,6) != 0 || u16(b,8) != 0) return null
        return question(b)
    }
    fun responseMatches(query: ByteArray, reply: ByteArray): Boolean {
        val q = DnsWire.query(query) ?: return false
        val r = question(reply) ?: return false
        return u16(query,0) == u16(reply,0) && (u16(reply,2) and 0x8000) != 0 &&
            (u16(reply,2) and 0x7800) == 0 && q.name == r.name && q.type == r.type && q.klass == r.klass
    }
    private fun local(query: ByteArray, q: Question, rcode: Int, answers: Int = 0, truncated: Boolean = false): ByteArray {
        val b = query.copyOf(q.end)
        put16(b,2,0x8080 or (u16(query,2) and 0x0110) or (if(truncated) 0x0200 else 0) or rcode)
        put16(b,4,1); put16(b,6,answers); put16(b,8,0); put16(b,10,0)
        return b
    }
    fun blocked(query: ByteArray, q: Question) = local(query,q,3)
    fun failure(query: ByteArray, q: Question) = local(query,q,2)
    fun truncated(query: ByteArray, q: Question) = local(query,q,0,truncated=true)
    fun safeSearch(query: ByteArray, q: Question): ByteArray {
        // Google's documented SafeSearch IPv4 VIP. Other types return no data for selected hosts.
        if (q.type != 1 || q.klass != 1) return local(query,q,0)
        val head = local(query,q,0,answers=1)
        return head + byteArrayOf(0xC0.toByte(), 12, 0,1, 0,1, 0,0,0,60, 0,4,
            216.toByte(),239.toByte(),38,120)
    }
    fun makeQuery(name: String, id: Int = 1): ByteArray {
        val domain = requireNotNull(DomainNames.normalize(name))
        val out = java.io.ByteArrayOutputStream()
        val head = ByteArray(12)
        put16(head,0,id); put16(head,2,0x0100); put16(head,4,1)
        out.write(head)
        domain.split('.').forEach { label -> val bytes=label.toByteArray(Charsets.US_ASCII); out.write(bytes.size); out.write(bytes) }
        out.write(byteArrayOf(0,0,1,0,1))
        return out.toByteArray()
    }
}
