package me.nooteen.app

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import me.nooteen.design.*
import me.nooteen.response.*
import java.util.Locale

private fun lengthLabel(length:PauseLength):Int=when(length){
    PauseLength.SHORT->R.string.pause_30
    PauseLength.ONE_MINUTE->R.string.pause_60
    PauseLength.FIVE_MINUTES->R.string.pause_300
    PauseLength.FIFTEEN_MINUTES->R.string.pause_900
}

@Composable
fun ResponseControls(advisories:Set<Advisory>,self:Boolean,start:(PauseLength)->Unit){
    var selected by rememberSaveable{mutableStateOf(PauseLength.ONE_MINUTE)}
    var dismissed by remember(advisories){mutableStateOf(false)}
    var confirm by rememberSaveable{mutableStateOf(false)}
    Panel{
        Text(copy(R.string.black_title),style=MaterialTheme.typography.titleLarge)
        Text(copy(R.string.black_scope))
        if(!self)Text(copy(R.string.black_self_only))
        if(advisories.isNotEmpty() && !dismissed && self){
            Text(copy(R.string.black_review),style=MaterialTheme.typography.titleMedium)
            if(Advisory.LOCAL_DNS_BLOCK in advisories)Text(copy(R.string.black_dns))
            if(Advisory.VISUAL_REVIEW in advisories)Text(copy(R.string.black_visual))
            if(Advisory.AUDIO_REVIEW in advisories)Text(copy(R.string.black_audio))
            Text(copy(R.string.black_uncertain),color=MaterialTheme.colorScheme.onSurfaceVariant)
            TextButton(onClick={dismissed=true}){Text(copy(R.string.black_dismiss))}
        }
        Text(copy(R.string.black_duration),style=MaterialTheme.typography.titleMedium)
        PauseLength.entries.forEach{length->
            Row(verticalAlignment=Alignment.CenterVertically){
                RadioButton(selected=selected==length,onClick={selected=length},enabled=self)
                Text(copy(lengthLabel(length)))
            }
        }
        Button(onClick={confirm=true},enabled=self,modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)){
            Text(copy(R.string.black_start))
        }
    }
    if(confirm && self)AlertDialog(onDismissRequest={confirm=false},title={Text(copy(R.string.black_start))},
        text={Text(copy(R.string.black_confirm))},
        confirmButton={TextButton(onClick={confirm=false;start(selected)}){Text(copy(R.string.confirm))}},
        dismissButton={TextButton(onClick={confirm=false}){Text(copy(R.string.cancel))}})
}

@Composable
fun BlackShieldScreen(session:PauseSession,exit:()->Unit){
    val seconds by produceState(initialValue=session.remainingSeconds(SystemClock.elapsedRealtime()),session){
        while(true){
            value=session.remainingSeconds(SystemClock.elapsedRealtime())
            if(value==0)break
            delay(250)
        }
    }
    val time=String.format(Locale.ROOT,"%02d:%02d",seconds/60,seconds%60)
    BackHandler(onBack=exit)
    Surface(Modifier.fillMaxSize(),color=Color(0xFF080A0A)){
        Box(Modifier.fillMaxSize().safeDrawingPadding(),contentAlignment=Alignment.Center){
            Column(Modifier.widthIn(max=520.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(28.dp),
                horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(20.dp)){
                BrandMark()
                Text(copy(R.string.black_title),color=Color(0xFF37E8A0),style=MaterialTheme.typography.headlineMedium,
                    modifier=Modifier.semantics{heading()})
                Text(copy(if(seconds==0)R.string.black_done else R.string.black_message),
                    color=Color(0xFFEAF0F5),textAlign=TextAlign.Center)
                Text(time,style=MaterialTheme.typography.headlineLarge,color=Color.White)
                LinearProgressIndicator(progress={1f-seconds.toFloat()/session.length.seconds},
                    modifier=Modifier.fillMaxWidth(),color=Color(0xFF37E8A0))
                Text(copy(R.string.black_ground),textAlign=TextAlign.Center,color=Color(0xFFBBC8D5))
                Button(onClick=exit,modifier=Modifier.fillMaxWidth().heightIn(min=52.dp)){
                    Text(copy(if(seconds==0)R.string.black_return else R.string.black_exit))
                }
                Text(copy(R.string.black_emergency),textAlign=TextAlign.Center,color=Color(0xFFBBC8D5))
            }
        }
    }
}
