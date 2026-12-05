package me.nooteen.app

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import me.nooteen.app.visual.*
import me.nooteen.design.Panel

@Composable
fun VisualControls(state:VisualSnapshot,available:Boolean,self:Boolean,start:()->Unit,stop:()->Unit){
    var confirm by remember{mutableStateOf(false)}
    val running=state.phase in setOf(VisualPhase.STARTING,VisualPhase.WAITING_FRAME,VisualPhase.ANALYZING)
    Panel{
        Text(copy(R.string.visual_title),style=MaterialTheme.typography.titleLarge)
        Text(copy(when{
            !self -> R.string.visual_self_only
            !available -> R.string.visual_missing
            else -> when(state.phase){
                VisualPhase.OFF -> R.string.protection_off
                VisualPhase.STARTING -> R.string.visual_starting
                VisualPhase.WAITING_FRAME -> R.string.visual_wait
                VisualPhase.ANALYZING -> R.string.visual_analyzing
                VisualPhase.UNAVAILABLE -> R.string.unavailable
                VisualPhase.ERROR -> R.string.shield_error
            }
        }))
        Text(copy(R.string.visual_scope))
        if(running){
            Text(copy(R.string.visual_samples)+" "+state.samples)
            Text(copy(R.string.visual_advisories)+" "+state.advisories)
        }
        Button(onClick={if(running)stop()else confirm=true},enabled=running || (available && self),
            modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)){
            Text(copy(if(running)R.string.visual_stop else R.string.visual_start))
        }
    }
    if(confirm)AlertDialog(onDismissRequest={confirm=false},
        title={Text(copy(R.string.visual_consent_title))},
        text = { me.nooteen.design.DialogText(copy(R.string.visual_consent_body)) },
        confirmButton={TextButton(onClick={confirm=false;start()}){Text(copy(R.string.confirm))}},
        dismissButton={TextButton(onClick={confirm=false}){Text(copy(R.string.cancel))}})
}
