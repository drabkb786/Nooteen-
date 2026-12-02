package me.nooteen.app.visual

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class VisualPhase { OFF, STARTING, WAITING_FRAME, ANALYZING, UNAVAILABLE, ERROR }
data class VisualSnapshot(val phase: VisualPhase = VisualPhase.OFF, val samples: Long = 0, val advisories: Long = 0)
object VisualRuntime {
    private val mutable = MutableStateFlow(VisualSnapshot())
    val state = mutable.asStateFlow()
    internal fun start() { mutable.value=VisualSnapshot(VisualPhase.STARTING) }
    internal fun phase(value: VisualPhase) { mutable.update { it.copy(phase=value) } }
    internal fun sample(advisory: Boolean) {
        mutable.update { it.copy(phase=VisualPhase.ANALYZING,samples=it.samples+1,
            advisories=it.advisories + if(advisory) 1 else 0) }
    }
}
