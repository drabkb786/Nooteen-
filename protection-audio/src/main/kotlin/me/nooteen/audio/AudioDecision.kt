package me.nooteen.audio

import kotlin.math.sqrt

enum class AudioSignal { INVALID, QUIET, LOW, UNCERTAIN, HIGH }
object AudioDecision {
    fun quiet(samples:FloatArray):Boolean {
        require(samples.size==WaveReader.WINDOW && samples.all{it.isFinite() && it in -1f..1f})
        return sqrt(samples.sumOf{(it*it).toDouble()}/samples.size)<0.003
    }
    /** Custom reviewed binary classifier: [other, adult-associated acoustic signal]. Not a diagnosis. */
    fun classify(scores:FloatArray):AudioSignal {
        if(scores.size!=2 || scores.any{!it.isFinite() || it !in 0f..1f} ||
            scores.sum() !in 0.98f..1.02f)return AudioSignal.INVALID
        return when {
            scores[1]>=0.95f -> AudioSignal.HIGH
            scores[1]>=0.55f -> AudioSignal.UNCERTAIN
            else -> AudioSignal.LOW
        }
    }
}
class AudioGate {
    private var consecutive=0
    fun observe(signal:AudioSignal):Boolean {
        consecutive=if(signal==AudioSignal.HIGH)consecutive+1 else 0
        if(consecutive<3)return false
        consecutive=0;return true
    }
}
/** Future use: only join signals from the same explicitly selected media and timeline.
 * Not wired to the independent screen session; never combine unrelated sources.
 */
enum class CombinedAdvisory { NONE, REVIEW, SUPPORT }
object EvidenceFusion {
    fun decide(sameSelectedMedia:Boolean, audioHigh:Boolean, visualHigh:Boolean,
        audioOffsetMs:Long, visualOffsetMs:Long):CombinedAdvisory {
        if(!sameSelectedMedia || audioOffsetMs !in 0..30000 || visualOffsetMs !in 0..30000 ||
            kotlin.math.abs(audioOffsetMs-visualOffsetMs)>2000)return CombinedAdvisory.NONE
        return if(audioHigh && visualHigh)CombinedAdvisory.SUPPORT
            else if(audioHigh || visualHigh)CombinedAdvisory.REVIEW else CombinedAdvisory.NONE
    }
}
