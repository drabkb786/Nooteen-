package me.nooteen.partner

import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.security.*
import java.security.interfaces.ECPublicKey
import java.security.spec.*
import java.util.Base64

object Protocol {
    const val TTL_MS=600000L
    const val MAX_TOKEN=512
    private val enc=Base64.getUrlEncoder().withoutPadding()
    private val dec=Base64.getUrlDecoder()
    private fun b64(b:ByteArray)=enc.encodeToString(b)
    private fun bytes(s:String,limit:Int):ByteArray {
        require(s.length in 1..MAX_TOKEN && s.matches(Regex("[A-Za-z0-9_-]+")))
        return dec.decode(s).also{require(it.size<=limit && b64(it)==s)}
    }
    private fun hash(b:ByteArray)=MessageDigest.getInstance("SHA-256").digest(b)
    private val params:ECParameterSpec by lazy{
        AlgorithmParameters.getInstance("EC").apply{init(ECGenParameterSpec("secp256r1"))}
            .getParameterSpec(ECParameterSpec::class.java)
    }
    fun publicKey(token:String):ECPublicKey {
        require(token.length<=MAX_TOKEN && token.startsWith("N8K1."))
        val raw=bytes(token.substring(5),128)
        val key=KeyFactory.getInstance("EC").generatePublic(X509EncodedKeySpec(raw)) as ECPublicKey
        require(key.params.curve==params.curve && key.params.generator==params.generator &&
            key.params.order==params.order && key.params.cofactor==params.cofactor)
        require(key.encoded.contentEquals(raw))
        return key
    }
    fun keyToken(key:PublicKey):String="N8K1."+b64(key.encoded)
    fun fingerprint(key:PublicKey):String=b64(hash(key.encoded))
    fun fingerprint(token:String):String=fingerprint(publicKey(token))
    // The random nonce salts the rule digest. The request contains no actual domains.
    private fun digest(nonce:ByteArray,blocked:String,allowed:String,safe:Boolean):String {
        require(blocked.length<=16384 && allowed.length<=16384)
        val buffer=ByteArrayOutputStream()
        DataOutputStream(buffer).use{out->
            out.writeUTF("Nooteen/8/rule-edit");out.write(nonce)
            for(s in listOf(blocked,allowed)){val b=s.toByteArray(Charsets.UTF_8);out.writeInt(b.size);out.write(b)}
            out.writeBoolean(safe)
        }
        return b64(hash(buffer.toByteArray()))
    }
    data class Request(val token:String,val nonce:ByteArray,val recipient:String,val ruleDigest:String)
    fun parse(token:String):Request {
        require(token.length<=MAX_TOKEN)
        val p=token.split('.')
        require(p.size==4 && p[0]=="N8R1")
        val nonce=bytes(p[1],32);require(nonce.size==32)
        require(bytes(p[2],32).size==32 && bytes(p[3],32).size==32)
        return Request(token,nonce,p[2],p[3])
    }
    fun request(key:PublicKey,blocked:String,allowed:String,safe:Boolean):Request {
        val nonce=ByteArray(32).also{SecureRandom().nextBytes(it)}
        return parse("N8R1."+b64(nonce)+"."+fingerprint(key)+"."+digest(nonce,blocked,allowed,safe))
    }
    fun matches(r:Request,blocked:String,allowed:String,safe:Boolean)=
        r.ruleDigest==digest(r.nonce,blocked,allowed,safe)
    fun sign(token:String,keyPair:KeyPair):String {
        val r=parse(token);require(r.recipient==fingerprint(keyPair.public))
        val signature=Signature.getInstance("SHA256withECDSA").apply{
            initSign(keyPair.private);update(r.token.toByteArray(Charsets.US_ASCII))
        }.sign()
        return "N8A1."+b64(signature)
    }
    fun verify(r:Request,approval:String,key:PublicKey):Boolean=try{
        require(approval.length<=MAX_TOKEN && approval.startsWith("N8A1.") && r.recipient==fingerprint(key))
        val sig=bytes(approval.substring(5),80)
        Signature.getInstance("SHA256withECDSA").apply{
            initVerify(key);update(r.token.toByteArray(Charsets.US_ASCII))
        }.verify(sig)
    }catch(_:Exception){false}
}

/** One request in RAM, monotonic expiry; consume before execution, even if the subsequent write fails. */
class PendingApproval {
    private var request:Protocol.Request?=null
    private var created=0L
    fun issue(key:PublicKey,blocked:String,allowed:String,safe:Boolean,now:Long):String{
        require(now>=0)
        val r=Protocol.request(key,blocked,allowed,safe)
        request=r;created=now;return r.token
    }
    fun clear(){request=null;created=0}
    fun consume(key:PublicKey,approval:String,blocked:String,allowed:String,safe:Boolean,now:Long):Boolean{
        val r=request?:return false
        if(now<created || now-created>=Protocol.TTL_MS){clear();return false}
        if(!Protocol.matches(r,blocked,allowed,safe) || !Protocol.verify(r,approval,key))return false
        clear();return true
    }
}
