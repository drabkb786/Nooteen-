package me.nooteen.app

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import me.nooteen.app.network.*
import me.nooteen.design.Panel
import me.nooteen.network.UserRules

@Composable
fun NetworkControls(state: NetworkSnapshot, rules: UserRules?, error: Boolean,
    start: () -> Unit, stop: () -> Unit, save: (String,String,Boolean)->Unit, reload: () -> Unit) {
    var consent by remember { mutableStateOf(false) }
    val running=state.phase in setOf(NetworkPhase.STARTING,NetworkPhase.ACTIVE,NetworkPhase.DEGRADED)
    Panel {
        Text(copy(R.string.vpn_title), style=MaterialTheme.typography.titleLarge)
        Text(copy(when(state.phase){
            NetworkPhase.OFF -> R.string.protection_off
            NetworkPhase.STARTING -> R.string.vpn_starting
            NetworkPhase.ACTIVE -> R.string.vpn_active
            NetworkPhase.DEGRADED -> R.string.vpn_degraded
            NetworkPhase.ERROR -> R.string.shield_error
        }))
        Text(copy(R.string.vpn_scope))
        Text(copy(R.string.vpn_local_count)+" "+state.blocked)
        Text(copy(R.string.vpn_forward_count)+" "+state.forwarded)
        Button(onClick={if(running)stop()else consent=true},enabled=running || (rules!=null && !error),modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)){
            Text(copy(if(running)R.string.vpn_stop else R.string.vpn_start))
        }
        if(error){Text(copy(R.string.rule_error),color=MaterialTheme.colorScheme.error)
            OutlinedButton(onClick=reload){Text(copy(R.string.retry))}}
    }
    if(rules!=null){
        var blocked by remember(rules){mutableStateOf(rules.blocked.sorted().joinToString("\n"))}
        var allowed by remember(rules){mutableStateOf(rules.allowed.sorted().joinToString("\n"))}
        var safe by remember(rules){mutableStateOf(rules.safeSearch)}
        val changed=blocked!=rules.blocked.sorted().joinToString("\n") || allowed!=rules.allowed.sorted().joinToString("\n") || safe!=rules.safeSearch
        Panel{
            Text(copy(R.string.rule_title),style=MaterialTheme.typography.titleLarge)
            Text(copy(R.string.rule_intro))
            OutlinedTextField(blocked,{if(it.length<=16384)blocked=it},enabled=!running,
                label={Text(copy(R.string.rule_block))},minLines=2,maxLines=5,modifier=Modifier.fillMaxWidth())
            OutlinedTextField(allowed,{if(it.length<=16384)allowed=it},enabled=!running,
                label={Text(copy(R.string.rule_allow))},minLines=2,maxLines=5,modifier=Modifier.fillMaxWidth())
            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
                Text(copy(R.string.rule_safe),Modifier.weight(1f))
                Switch(checked=safe,onCheckedChange={safe=it},enabled=!running)
            }
            Text(copy(R.string.rule_allow_note),color=MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedButton(onClick={save(blocked,allowed,safe)},enabled=!running && changed,modifier=Modifier.fillMaxWidth()){
                Text(copy(R.string.rule_save))
            }
        }
    }
    if(consent)AlertDialog(onDismissRequest={consent=false},title={Text(copy(R.string.vpn_consent_title))},
        text={Text(copy(R.string.vpn_consent_body))},
        confirmButton={TextButton(onClick={consent=false;start()}){Text(copy(R.string.confirm))}},
        dismissButton={TextButton(onClick={consent=false}){Text(copy(R.string.cancel))}})
}
