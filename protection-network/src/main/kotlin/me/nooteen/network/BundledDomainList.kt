package me.nooteen.network

import java.io.InputStream
import java.io.ByteArrayOutputStream
import java.security.MessageDigest

/** Pinned public source, normalized and hashed at build time. No runtime download. */
object BundledDomainList {
    const val EXPECTED_COUNT = 61157
    const val EXPECTED_SHA256 = "c81e0b9db550941af949246ec15262d946d238b9828f75d35fbd76a52afb2c10"
    private const val MAX_BYTES = 2 * 1024 * 1024
    fun read(input:InputStream, expectedCount:Int=EXPECTED_COUNT, expectedHash:String=EXPECTED_SHA256):Set<String>{
        require(expectedCount in 1..100000)
        val out=ByteArrayOutputStream()
        val buffer=ByteArray(8192)
        while(true){
            val n=input.read(buffer)
            if(n<0)break
            require(n>0 && out.size()+n<=MAX_BYTES)
            out.write(buffer,0,n)
        }
        val bytes=out.toByteArray()
        val hash=MessageDigest.getInstance("SHA-256").digest(bytes).joinToString(""){"%02x".format(it.toInt() and 255)}
        require(hash==expectedHash){"Bundled list digest mismatch"}
        require(bytes.isNotEmpty() && bytes.last()==10.toByte())
        val result=HashSet<String>(expectedCount*4/3+1)
        var previous=""
        String(bytes,Charsets.US_ASCII).lineSequence().forEach{line->
            if(line.isNotEmpty()){
                require(result.size<expectedCount && previous<line && DomainNames.normalize(line)==line)
                result.add(line)
                previous=line
            }
        }
        require(result.size==expectedCount){"Bundled list count mismatch"}
        return result
    }
}
