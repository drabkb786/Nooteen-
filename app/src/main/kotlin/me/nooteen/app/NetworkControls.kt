package me.nooteen.app

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import me.nooteen.app.network.*
import me.nooteen.design.*
import me.nooteen.network.UserRules
import me.nooteen.app.commitment.*

class NetworkRuleDraft(rules: UserRules) {
    var blocked by mutableStateOf(rules.blocked.sorted().joinToString("\n"))
    var allowed by mutableStateOf(rules.allowed.sorted().joinToString("\n"))
    var safeSearch by mutableStateOf(rules.safeSearch)
}

@Composable
fun NetworkControls(state: NetworkSnapshot, rules: UserRules?, error: Boolean,
    start: () -> Unit, stop: () -> Unit, save: (String,String,Boolean,CharArray?)->Unit, reload: () -> Unit,
    commitment:CommitmentSnapshot?, busy:Boolean, editResult:EditResult?, partner:PartnerUi, self:Boolean,
    requestApproval:(String,String,Boolean)->Unit, saveApproved:(String,String,Boolean,String)->Unit, cancelApproval:()->Unit,
    draft: NetworkRuleDraft = remember(rules) { NetworkRuleDraft(rules ?: UserRules()) }) {
    var consent by remember { mutableStateOf(false) }
    var confirmStop by remember{mutableStateOf(false)}
    val running=state.phase in setOf(NetworkPhase.STARTING,NetworkPhase.ACTIVE,NetworkPhase.DEGRADED)
    Panel {
        Text(copy(R.string.vpn_title), style=MaterialTheme.typography.titleLarge)
        StatusPill(copy(when(state.phase){
            NetworkPhase.OFF -> R.string.protection_off
            NetworkPhase.STARTING -> R.string.vpn_starting
            NetworkPhase.ACTIVE -> R.string.vpn_active
            NetworkPhase.DEGRADED -> R.string.vpn_degraded
            NetworkPhase.ERROR -> R.string.shield_error
        }), state.phase == NetworkPhase.ACTIVE)
        Button(onClick={if(running){if(commitment?.goal!=null)confirmStop=true else stop()}else consent=true},enabled=running || (rules!=null && !error && !busy),modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)){
            Text(copy(if(running)R.string.vpn_stop else R.string.vpn_start))
        }
        MetricGrid(listOf(copy(R.string.vpn_local_count) to state.blocked.toString(),
            copy(R.string.vpn_forward_count) to state.forwarded.toString()))
        if (running) Text(copy(R.string.vpn_bundled_count) + " " + state.bundledDomains, style = MaterialTheme.typography.bodyMedium)
        Text(copy(R.string.vpn_scope), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if(error){Text(copy(R.string.rule_error),color=MaterialTheme.colorScheme.error)
            OutlinedButton(onClick=reload){Text(copy(R.string.retry))}}
    }
    if(rules!=null){
        var blocked by draft::blocked
        var allowed by draft::allowed
        var safe by draft::safeSearch
        val changed=blocked!=rules.blocked.sorted().joinToString("\n") || allowed!=rules.allowed.sorted().joinToString("\n") || safe!=rules.safeSearch
        var passwordDialog by remember{mutableStateOf(false)}
        var password by remember{mutableStateOf("")}
        var approval by remember{mutableStateOf("")}
        Panel{
            Text(copy(R.string.rule_title),style=MaterialTheme.typography.titleLarge)
            Text(copy(R.string.rule_intro))
            OutlinedTextField(blocked,{if(it.length<=16384)blocked=it},enabled=!running && !busy,
                label={Text(copy(R.string.rule_block))},minLines=2,maxLines=5,modifier=Modifier.fillMaxWidth())
            OutlinedTextField(allowed,{if(it.length<=16384)allowed=it},enabled=!running && !busy,
                label={Text(copy(R.string.rule_allow))},minLines=2,maxLines=5,modifier=Modifier.fillMaxWidth())
            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
                Text(copy(R.string.rule_safe),Modifier.weight(1f))
                Switch(checked=safe,onCheckedChange={safe=it},enabled=!running && !busy)
            }
            Text(copy(R.string.rule_allow_note),color=MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedButton(onClick={if(commitment?.hasCredential==true)passwordDialog=true else save(blocked,allowed,safe,null)},enabled=!running && changed && !busy && commitment!=null,modifier=Modifier.fillMaxWidth()){
                Text(copy(R.string.rule_save))
            }
            if(self && commitment?.hasCredential==true && partner.fingerprint!=null && !running){
                HorizontalDivider()
                Text(copy(R.string.partner_approval_title))
                Text(copy(R.string.partner_approval_hint))
                OutlinedButton(onClick={requestApproval(blocked,allowed,safe)},enabled=changed && !busy){Text(copy(R.string.partner_request_create))}
                if(partner.failed)Text(copy(R.string.partner_failed),color=MaterialTheme.colorScheme.error)
                partner.request?.let{token->
                    ShareToken(token)
                    TextButton(onClick=cancelApproval,enabled=!busy){Text(copy(R.string.cancel))}
                    OutlinedTextField(approval,{if(it.length<=512)approval=it},label={Text(copy(R.string.partner_response))},minLines=2,maxLines=4,modifier=Modifier.fillMaxWidth())
                    Button(onClick={val value=approval;approval="";saveApproved(blocked,allowed,safe,value)},enabled=changed && !busy && approval.isNotBlank()){Text(copy(R.string.partner_apply))}
                }
            }
            if(editResult==EditResult.INVALID_APPROVAL)Text(copy(R.string.partner_invalid),color=MaterialTheme.colorScheme.error)
            if(editResult==EditResult.WRONG_SECRET)Text(copy(R.string.commitment_wrong),color=MaterialTheme.colorScheme.error)
            if(editResult==EditResult.WAIT)Text(copy(R.string.commitment_wait),color=MaterialTheme.colorScheme.error)
            if(editResult==EditResult.FAILED)Text(copy(R.string.rule_error),color=MaterialTheme.colorScheme.error)
            if(commitment==null)Text(copy(R.string.commitment_error))
        }
        if(passwordDialog)AlertDialog(onDismissRequest={password="";passwordDialog=false},title={Text(copy(R.string.commitment_secret))},
            text={SecretField(password,{password=it},copy(R.string.commitment_secret))},
            confirmButton={TextButton(onClick={val value=password.toCharArray();password="";passwordDialog=false;save(blocked,allowed,safe,value)},enabled=password.length in 8..64){Text(copy(R.string.confirm))}},
            dismissButton={TextButton(onClick={password="";passwordDialog=false}){Text(copy(R.string.cancel))}})
    }
    if(confirmStop)AlertDialog(onDismissRequest={confirmStop=false},title={Text(copy(R.string.commitment_stop_title))},
        text = { me.nooteen.design.DialogText(copy(R.string.commitment_stop_body)) },
        confirmButton={TextButton(onClick={confirmStop=false;stop()}){Text(copy(R.string.vpn_stop))}},
        dismissButton={TextButton(onClick={confirmStop=false}){Text(copy(R.string.cancel))}})
    if(consent)AlertDialog(onDismissRequest={consent=false},title={Text(copy(R.string.vpn_consent_title))},
        text = { me.nooteen.design.DialogText(copy(R.string.vpn_consent_body)) },
        confirmButton={TextButton(onClick={consent=false;start()}){Text(copy(R.string.confirm))}},
        dismissButton={TextButton(onClick={consent=false}){Text(copy(R.string.cancel))}})
}
