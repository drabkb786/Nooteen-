package me.nooteen.app

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import me.nooteen.app.audio.*
import me.nooteen.design.Panel

@Composable
fun AudioControls(state:AudioSnapshot,hasModel:Boolean,self:Boolean,choose:()->Unit,cancel:()->Unit){
    var confirm by remember{mutableStateOf(false)}
    Panel{
        Text(copy(R.string.audio_title),style=MaterialTheme.typography.titleLarge)
        Text(copy(if(hasModel)R.string.audio_model_ready else R.string.audio_model_missing))
        Text(copy(R.string.audio_scope))
        if(!self)Text(copy(R.string.audio_self_only))
        Text(copy(when(state.phase){
            AudioPhase.IDLE -> R.string.audio_idle
            AudioPhase.CHECKING -> R.string.audio_checking
            AudioPhase.FORMAT_CHECKED -> R.string.audio_format_checked
            AudioPhase.COMPLETE -> if(state.validSignals==0)R.string.audio_no_signal else if(state.advisory)R.string.audio_advisory else R.string.audio_no_advisory
            AudioPhase.ERROR -> R.string.audio_error
        }))
        if(state.windows>0)Text(copy(R.string.audio_seconds)+" "+state.windows)
        if(state.truncated)Text(copy(R.string.audio_partial))
        if(state.phase==AudioPhase.CHECKING)LinearProgressIndicator(Modifier.fillMaxWidth())
        Button(onClick={if(state.phase==AudioPhase.CHECKING)cancel()else confirm=true},
            enabled=self || state.phase==AudioPhase.CHECKING,modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)){
            Text(copy(if(state.phase==AudioPhase.CHECKING)R.string.audio_cancel else R.string.audio_choose))
        }
    }
    if(confirm)AlertDialog(onDismissRequest={confirm=false},title={Text(copy(R.string.audio_choose))},
        text = { me.nooteen.design.DialogText(copy(R.string.audio_consent)) },
        confirmButton={TextButton(onClick={confirm=false;choose()}){Text(copy(R.string.confirm))}},
        dismissButton={TextButton(onClick={confirm=false}){Text(copy(R.string.cancel))}})
}
