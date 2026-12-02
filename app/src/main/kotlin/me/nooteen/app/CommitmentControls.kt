package me.nooteen.app

import android.os.SystemClock
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import me.nooteen.app.commitment.*
import me.nooteen.commitment.*
import me.nooteen.design.Panel

@Composable
fun CommitmentControls(snapshot:CommitmentSnapshot?,self:Boolean,busy:Boolean,error:Boolean,
    boot:()->Int,start:(GoalLength,CharArray?)->Unit,end:()->Unit,retry:()->Unit){
    var length by remember{mutableStateOf(GoalLength.MONTH)}
    var usePassword by remember{mutableStateOf(false)}
    var secret by remember{mutableStateOf("")}
    var confirmation by remember{mutableStateOf("")}
    var confirmEnd by remember{mutableStateOf(false)}
    val goal=snapshot?.goal
    val remaining by produceState(initialValue=goal?.durationMs ?: 0L,goal){
        if(goal!=null)while(true){
            value=goal.remaining(System.currentTimeMillis(),SystemClock.elapsedRealtime(),boot())
            delay(30000)
        }
    }
    Panel{
        Text(copy(R.string.commitment),style=MaterialTheme.typography.titleLarge)
        Text(copy(R.string.commitment_scope))
        if(error){
            Text(copy(R.string.commitment_error),color=MaterialTheme.colorScheme.error)
            OutlinedButton(onClick=retry,enabled=!busy){Text(copy(R.string.retry))}
        }
        if(snapshot==null)Text(copy(R.string.loading))
        else if(goal!=null){
            Text(copy(R.string.commitment_goal)+" "+goal.length.days+" "+copy(R.string.commitment_days))
            Text(copy(R.string.commitment_remaining)+" "+((remaining+86399999)/86400000)+" "+copy(R.string.commitment_days))
            LinearProgressIndicator(progress={1f-remaining.toFloat()/goal.durationMs},modifier=Modifier.fillMaxWidth())
            Text(copy(if(snapshot.hasCredential)R.string.commitment_password_on else R.string.commitment_password_off))
            Text(copy(R.string.commitment_clock))
        }else if(self){
            Text(copy(R.string.commitment_select))
            GoalLength.entries.forEach{option->
                Row(verticalAlignment=androidx.compose.ui.Alignment.CenterVertically){
                    RadioButton(selected=length==option,onClick={length=option},enabled=!busy)
                    Text(option.days.toString()+" "+copy(R.string.commitment_days))
                }
            }
            Row(verticalAlignment=androidx.compose.ui.Alignment.CenterVertically){
                Checkbox(checked=usePassword,onCheckedChange={usePassword=it;secret="";confirmation=""},enabled=!busy)
                Text(copy(R.string.commitment_password_option))
            }
            if(usePassword){
                Text(copy(R.string.commitment_password_hint))
                SecretField(secret,{secret=it},copy(R.string.commitment_secret),!busy)
                SecretField(confirmation,{confirmation=it},copy(R.string.commitment_confirm_secret),!busy)
            }
            Button(onClick={
                val value=if(usePassword)secret.toCharArray()else null
                secret="";confirmation="";start(length,value)
            },enabled=!busy && (!usePassword || (secret.length in 8..64 && secret.any{!it.isWhitespace()} && secret==confirmation)),
                modifier=Modifier.fillMaxWidth()){Text(copy(R.string.commitment_start))}
        }else Text(copy(R.string.black_self_only))
        if(goal!=null || snapshot?.hasCredential==true || error){
            OutlinedButton(onClick={confirmEnd=true},enabled=!busy,modifier=Modifier.fillMaxWidth()){
                Text(copy(R.string.commitment_end))
            }
        }
        if(busy)LinearProgressIndicator(Modifier.fillMaxWidth())
        Text(copy(R.string.commitment_system),color=MaterialTheme.colorScheme.onSurfaceVariant)
    }
    if(confirmEnd)AlertDialog(onDismissRequest={confirmEnd=false},title={Text(copy(R.string.commitment_end))},
        text={Text(copy(R.string.commitment_recovery))},
        confirmButton={TextButton(onClick={confirmEnd=false;end()}){Text(copy(R.string.confirm))}},
        dismissButton={TextButton(onClick={confirmEnd=false}){Text(copy(R.string.cancel))}})
}
@Composable
internal fun SecretField(value:String,change:(String)->Unit,label:String,enabled:Boolean=true){
    OutlinedTextField(value,{if(it.length<=64)change(it)},label={Text(label)},singleLine=true,enabled=enabled,
        visualTransformation=PasswordVisualTransformation(),keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Password),
        modifier=Modifier.fillMaxWidth())
}
