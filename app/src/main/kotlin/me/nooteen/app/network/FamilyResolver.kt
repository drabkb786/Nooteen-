package me.nooteen.app.network

import android.net.VpnService
import android.os.SystemClock
import me.nooteen.network.DnsWire
import java.io.DataInputStream
import java.io.DataOutputStream
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.atomic.AtomicReference
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory

/** DNS over TLS; no plaintext fallback, hostname and CA verification are mandatory. */
internal class FamilyResolver(private val vpn: VpnService) : AutoCloseable {
    private val current=AtomicReference<Socket?>(null)
    @Volatile private var closed=false
    private val host="family.cloudflare-dns.com"
    private val endpoints=listOf("1.1.1.3","1.0.0.3","2606:4700:4700::1113","2606:4700:4700::1003")
    // Single worker owns the TLS stream. Reuse a live connection; retry on link changes.
    @Volatile private var tls: SSLSocket?=null
    private var retryAfter=0L
    private fun exchange(socket: SSLSocket, query: ByteArray): ByteArray {
        val output=DataOutputStream(socket.outputStream)
        output.writeShort(query.size);output.write(query);output.flush()
        val input=DataInputStream(socket.inputStream)
        val length=input.readUnsignedShort()
        require(length in 12..65535)
        val result=ByteArray(length)
        input.readFully(result)
        require(DnsWire.responseMatches(query,result)){"Invalid resolver response"}
        return result
    }
    fun resolve(query: ByteArray): ByteArray? {
        if(closed || SystemClock.elapsedRealtime()<retryAfter)return null
        tls?.let { existing ->
            try{return exchange(existing,query)}catch(_:Exception){disconnect()}
        }
        // Bound connection time per candidate. No query names or payloads are logged.
        for(ip in endpoints){
            if(closed)return null
            try {
                val raw=Socket()
                current.set(raw)
                if(closed){raw.close();return null}
                check(vpn.protect(raw))
                raw.soTimeout=2500
                raw.connect(InetSocketAddress(InetAddress.getByName(ip),853),1500)
                val ssl=(SSLSocketFactory.getDefault() as SSLSocketFactory).createSocket(raw,host,853,true) as SSLSocket
                current.set(ssl)
                if(closed){ssl.close();return null}
                ssl.soTimeout=2500
                ssl.sslParameters=ssl.sslParameters.apply{endpointIdentificationAlgorithm="HTTPS"}
                ssl.startHandshake()
                tls=ssl
                return exchange(ssl,query)
            }catch(_:Exception){disconnect()}
        }
        retryAfter=SystemClock.elapsedRealtime()+5000L
        return null
    }
    private fun disconnect(){
        tls=null
        try{current.getAndSet(null)?.close()}catch(_:Exception){}
    }
    override fun close(){closed=true;disconnect()}
}
