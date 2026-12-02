package me.nooteen.response

enum class Advisory { NONE, LOCAL_DNS_BLOCK, VISUAL_REVIEW, AUDIO_REVIEW }
enum class PauseLength(val seconds: Int) { SHORT(30), ONE_MINUTE(60), FIVE_MINUTES(300), FIFTEEN_MINUTES(900) }

/** Independent signals are not proof of explicit material and never start a pause automatically. */
object ResponsePolicy {
    fun advisories(localBlocks:Long, visualAdvisories:Long, selectedAudioAdvisory:Boolean):Set<Advisory> = buildSet {
        if(localBlocks>0)add(Advisory.LOCAL_DNS_BLOCK)
        if(visualAdvisories>0)add(Advisory.VISUAL_REVIEW)
        if(selectedAudioAdvisory)add(Advisory.AUDIO_REVIEW)
    }
}
data class PauseSession private constructor(val startedMs:Long,val length:PauseLength) {
    fun remainingMs(nowMs:Long):Long {
        if(nowMs<startedMs)return 0
        return (length.seconds*1000L-(nowMs-startedMs)).coerceAtLeast(0)
    }
    fun remainingSeconds(nowMs:Long):Int = ((remainingMs(nowMs)+999)/1000).toInt()
    companion object {
        fun start(nowMs:Long,length:PauseLength):PauseSession {
            require(nowMs>=0)
            return PauseSession(nowMs,length)
        }
    }
}
