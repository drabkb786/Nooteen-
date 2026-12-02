package me.nooteen.app.commitment

import android.content.Context
import android.os.SystemClock
import android.provider.Settings
import android.util.Base64
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import me.nooteen.commitment.*
import me.nooteen.storage.PrivateRecordStore
import org.json.JSONObject

data class CommitmentSnapshot(val goal:Goal?=null,val hasCredential:Boolean=false)
enum class EditResult { SAVED, WRONG_SECRET, WAIT, INVALID_APPROVAL, FAILED }
@Singleton
class CommitmentStore @Inject constructor(private val records:PrivateRecordStore,@ApplicationContext private val context:Context) {
    private val mutex=Mutex()
    private val gate=AttemptGate()
    private val key="commitment-v1"
    private data class Record(val goal:Goal?=null,val credential:Credential?=null){
        fun snapshot()=CommitmentSnapshot(goal,credential!=null)
        fun clear(){credential?.clear()}
    }
    fun boot():Int=try{Settings.Global.getInt(context.contentResolver,Settings.Global.BOOT_COUNT,-1)}
        catch(_:Exception){-1}
    private suspend fun read():Record{
        val bytes=records.get(key)?:return Record()
        try{
            val j=JSONObject(String(bytes,Charsets.UTF_8))
            require(j.getInt("version")==1)
            val goal=if(j.isNull("goal"))null else j.getJSONObject("goal").let{
                Goal(it.getLong("wall"),it.getLong("elapsed"),it.getInt("boot"),GoalLength.valueOf(it.getString("length")))
            }
            val credential=if(j.isNull("credential"))null else j.getJSONObject("credential").let{
                require(it.getInt("iterations")==Credential.ITERATIONS)
                val salt=Base64.decode(it.getString("salt"),Base64.NO_WRAP)
                val digest=Base64.decode(it.getString("digest"),Base64.NO_WRAP)
                try{Credential.restore(salt,digest)}finally{salt.fill(0);digest.fill(0)}
            }
            return Record(goal,credential)
        }finally{bytes.fill(0)}
    }
    private suspend fun write(r:Record){
        val j=JSONObject().put("version",1)
        j.put("goal",r.goal?.let{JSONObject().put("wall",it.startedWall).put("elapsed",it.startedElapsed)
            .put("boot",it.boot).put("length",it.length.name)}?:JSONObject.NULL)
        j.put("credential",r.credential?.let{JSONObject().put("iterations",Credential.ITERATIONS)
            .put("salt",Base64.encodeToString(it.salt,Base64.NO_WRAP))
            .put("digest",Base64.encodeToString(it.digest,Base64.NO_WRAP))}?:JSONObject.NULL)
        val bytes=j.toString().toByteArray(Charsets.UTF_8)
        try{records.put(key,bytes)}finally{bytes.fill(0)}
    }
    suspend fun snapshot():CommitmentSnapshot=withContext(Dispatchers.IO){mutex.withLock{
        val r=read();try{r.snapshot()}finally{r.clear()}
    }}
    suspend fun start(length:GoalLength,secret:CharArray?):CommitmentSnapshot=withContext(Dispatchers.IO){mutex.withLock{
        val old=read()
        try{
            require(old.goal==null && old.credential==null){"End existing commitment first"}
            val credential=secret?.let{Credential.create(it)}
            val r=Record(Goal(System.currentTimeMillis(),SystemClock.elapsedRealtime(),boot(),length),credential)
            try{write(r);gate.reset();r.snapshot()}finally{r.clear()}
        }finally{old.clear()}
    }}
    // Always available owner-directed recovery, independent of password or clock.
    suspend fun end():CommitmentSnapshot=withContext(Dispatchers.IO){mutex.withLock{
        records.delete(key);gate.reset();CommitmentSnapshot()
    }}
    // All in-app rule edits call this gate, including edits submitted from stale UI.
    suspend fun authorizeEdit(secret:CharArray?,approval:(suspend ()->Boolean)?=null,action:suspend ()->Unit):EditResult=withContext(Dispatchers.IO){mutex.withLock{
        val r=read()
        try{
            val credential=r.credential
            if(approval!=null){
                if(credential==null || !approval())return@withLock EditResult.INVALID_APPROVAL
            }else if(credential!=null){
                if(gate.remaining(SystemClock.elapsedRealtime())>0)return@withLock EditResult.WAIT
                if(secret==null || !credential.matches(secret)){
                    gate.failure(SystemClock.elapsedRealtime());return@withLock EditResult.WRONG_SECRET
                }
                gate.reset()
            }
            action();EditResult.SAVED
        }finally{r.clear()}
    }}
}
