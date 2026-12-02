package me.nooteen.app.audio

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import me.nooteen.audio.*
import kotlin.coroutines.coroutineContext

enum class AudioPhase { IDLE, CHECKING, FORMAT_CHECKED, COMPLETE, ERROR }
data class AudioSnapshot(val phase:AudioPhase=AudioPhase.IDLE,val windows:Int=0,
    val advisory:Boolean=false,val truncated:Boolean=false,val validSignals:Int=0)

internal object AudioFileCheck {
    suspend fun run(context:Context,uri:Uri):AudioSnapshot=withContext(Dispatchers.IO){
        require(uri.scheme=="content")
        val ctx=coroutineContext
        val model=if(LocalAudioModel.packaged(context))LocalAudioModel.open(context)else null
        try{
            var valid=0;var alert=false;val gate=AudioGate()
            val stream=context.contentResolver.openInputStream(uri)?:error("Unavailable file")
            val result=stream.use{WaveReader.scan(it,{ctx.ensureActive()}){ samples ->
                if(model!=null){
                    val signal=model.infer(samples)
                    if(signal!=AudioSignal.INVALID && signal!=AudioSignal.QUIET)valid++
                    if(gate.observe(signal))alert=true
                }
            }}
            AudioSnapshot(if(model==null)AudioPhase.FORMAT_CHECKED else AudioPhase.COMPLETE,
                result.windows,alert,result.truncated,valid)
        }finally{model?.close()}
    }
}
