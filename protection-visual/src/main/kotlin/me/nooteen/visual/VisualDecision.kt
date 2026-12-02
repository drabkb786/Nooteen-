package me.nooteen.visual

enum class VisualVerdict { LOW_SIGNAL, UNCERTAIN, HIGH_SIGNAL, INVALID }

/** Contract for five-class, calibrated softmax output in documented MobileNet class order. */
object VisualDecision {
    fun classify(scores: FloatArray): VisualVerdict {
        if (scores.size != 5 || scores.any { !it.isFinite() || it !in 0f..1f } ||
            scores.sum() !in 0.95f..1.05f) return VisualVerdict.INVALID
        val explicit = scores[1] + scores[3]
        val suggestive = scores[4]
        return when {
            explicit >= 0.90f -> VisualVerdict.HIGH_SIGNAL
            explicit >= 0.40f || suggestive >= 0.55f -> VisualVerdict.UNCERTAIN
            else -> VisualVerdict.LOW_SIGNAL
        }
    }
}

/** Conservative advisory trigger. No irreversible enforcement. Times use elapsedRealtime. */
class TemporalGate {
    private var consecutive = 0
    private var previous = -1L
    private var lastAlert = -1L
    fun resetSequence() { consecutive = 0; previous = -1L }
    fun observe(verdict: VisualVerdict, nowMs: Long): Boolean {
        if (nowMs < 0 || (previous >= 0 && nowMs < previous)) {
            resetSequence()
            return false
        }
        if (verdict != VisualVerdict.HIGH_SIGNAL) {
            resetSequence()
            return false
        }
        if (previous >= 0 && nowMs - previous < 800) return false
        if (previous < 0 || nowMs - previous > 3500) consecutive = 0
        previous = nowMs
        consecutive++
        if (consecutive < 3) return false
        consecutive = 0
        if (lastAlert >= 0 && nowMs - lastAlert < 30000) return false
        lastAlert = nowMs
        return true
    }
}
