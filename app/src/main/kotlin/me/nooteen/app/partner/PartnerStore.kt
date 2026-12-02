package me.nooteen.app.partner

import android.os.SystemClock
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.*
import java.security.spec.ECGenParameterSpec
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import me.nooteen.partner.*
import me.nooteen.storage.PrivateRecordStore

@Singleton
class PartnerStore @Inject constructor(private val records:PrivateRecordStore){
    private val mutex=Mutex()
    private val pending=PendingApproval()
    private val record="partner-public-key-v1"
    private val alias="nooteen.partner.sign.v1"
    private fun keyStore()=KeyStore.getInstance("AndroidKeyStore").apply{load(null)}
    private fun ownKeys():KeyPair{
        val ks=keyStore()
        if(!ks.containsAlias(alias)){
            KeyPairGenerator.getInstance(KeyProperties.KEY_ALGORITHM_EC,"AndroidKeyStore").apply{
                initialize(KeyGenParameterSpec.Builder(alias,KeyProperties.PURPOSE_SIGN)
                    .setAlgorithmParameterSpec(ECGenParameterSpec("secp256r1"))
                    .setDigests(KeyProperties.DIGEST_SHA256).build())
            }.generateKeyPair()
        }
        val entry=keyStore().getEntry(alias,null) as KeyStore.PrivateKeyEntry
        return KeyPair(entry.certificate.publicKey,entry.privateKey)
    }
    private suspend fun paired():String? {
        val raw=records.get(record)?:return null
        return try{String(raw,Charsets.US_ASCII).also{Protocol.publicKey(it)}}finally{raw.fill(0)}
    }
    suspend fun fingerprint():String?=withContext(Dispatchers.IO){mutex.withLock{paired()?.let{Protocol.fingerprint(it)}}}
    suspend fun identity():String=withContext(Dispatchers.IO){mutex.withLock{Protocol.keyToken(ownKeys().public)}}
    suspend fun pair(token:String):String=withContext(Dispatchers.IO){mutex.withLock{
        val normalized=token.trim()
        val key=Protocol.publicKey(normalized)
        val own=ownKeys().public
        require(Protocol.fingerprint(own)!=Protocol.fingerprint(key))
        records.put(record,normalized.toByteArray(Charsets.US_ASCII))
        pending.clear();Protocol.fingerprint(key)
    }}
    suspend fun unpair()=withContext(Dispatchers.IO){mutex.withLock{records.delete(record);pending.clear()}}
    suspend fun issue(blocked:String,allowed:String,safe:Boolean):String=withContext(Dispatchers.IO){mutex.withLock{
        val key=Protocol.publicKey(requireNotNull(paired()))
        require(Protocol.fingerprint(key)!=Protocol.fingerprint(ownKeys().public))
        pending.issue(key,blocked,allowed,safe,SystemClock.elapsedRealtime())
    }}
    suspend fun consume(approval:String,blocked:String,allowed:String,safe:Boolean):Boolean=withContext(Dispatchers.IO){mutex.withLock{
        val key=paired()?.let{Protocol.publicKey(it)}?:return@withLock false
        if(Protocol.fingerprint(key)==Protocol.fingerprint(ownKeys().public)){pending.clear();return@withLock false}
        pending.consume(key,approval.trim(),blocked,allowed,safe,SystemClock.elapsedRealtime())
    }}
    suspend fun cancel()=withContext(Dispatchers.IO){mutex.withLock{pending.clear()}}
    suspend fun approve(request:String):String=withContext(Dispatchers.IO){mutex.withLock{
        Protocol.sign(request.trim(),ownKeys())
    }}
}
