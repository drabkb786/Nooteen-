package me.nooteen.commitment

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

enum class GoalLength(val days:Int) { WEEK(7), MONTH(30), QUARTER(90), HALF_YEAR(180), YEAR(365) }
data class Goal(val startedWall:Long,val startedElapsed:Long,val boot:Int,val length:GoalLength) {
    init { require(startedWall>=0 && startedElapsed>=0 && boot>=-1) }
    val durationMs:Long get()=length.days*86400000L
    // Goal tracking only, not an access-control deadline. Reboot fallback is explicitly approximate.
    fun remaining(nowWall:Long,nowElapsed:Long,nowBoot:Int):Long {
        val elapsed=if(boot>=0 && nowBoot==boot && nowElapsed>=startedElapsed)
            nowElapsed-startedElapsed
        else if(nowWall>=startedWall) nowWall-startedWall else 0L
        return (durationMs-elapsed.coerceIn(0L,durationMs))
    }
}
class Credential private constructor(val salt:ByteArray,val digest:ByteArray) {
    companion object {
        const val ITERATIONS=600000
        fun valid(secret:CharArray)=secret.size in 8..64 && secret.any{!it.isWhitespace()}
        private fun derive(secret:CharArray,salt:ByteArray):ByteArray {
            val spec=PBEKeySpec(secret,salt,ITERATIONS,256)
            return try{SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded}
            finally{spec.clearPassword()}
        }
        fun create(secret:CharArray):Credential {
            require(valid(secret))
            val salt=ByteArray(32).also{SecureRandom().nextBytes(it)}
            return Credential(salt,derive(secret,salt))
        }
        fun restore(salt:ByteArray,digest:ByteArray):Credential {
            require(salt.size==32 && digest.size==32)
            return Credential(salt.copyOf(),digest.copyOf())
        }
    }
    fun matches(secret:CharArray):Boolean {
        if(!valid(secret))return false
        val candidate=derive(secret,salt)
        return try{MessageDigest.isEqual(candidate,digest)}finally{candidate.fill(0)}
    }
    fun clear(){salt.fill(0);digest.fill(0)}
}
/** Process-local throttling. Reopening the process resets it; not a tamper-proof lock. */
class AttemptGate {
    private var failures=0
    private var until=0L
    fun remaining(now:Long):Long=(until-now.coerceAtLeast(0)).coerceAtLeast(0)
    fun failure(now:Long){
        if(remaining(now)>0)return
        failures=(failures+1).coerceAtMost(10)
        if(failures>=5)until=now.coerceIn(0,Long.MAX_VALUE-300000)+
            (30000L*(1L shl (failures-5))).coerceAtMost(300000)
    }
    fun reset(){failures=0;until=0}
}
