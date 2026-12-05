package me.nooteen.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import java.time.LocalDate
import kotlin.math.roundToInt
import me.nooteen.design.*
import me.nooteen.recovery.*

data class RecoveryUi(val data:RecoveryData?=null,val busy:Boolean=false,val failed:Boolean=false)
private fun outcomeLabel(v:DayOutcome)=when(v){DayOutcome.ON_GOAL->R.string.r_on_goal;DayOutcome.SETBACK->R.string.r_setback;DayOutcome.UNSURE->R.string.r_unsure}
private fun triggerLabel(v:Trigger)=when(v){Trigger.STRESS->R.string.r_stress;Trigger.BOREDOM->R.string.r_bored;Trigger.LONELINESS->R.string.r_lonely;Trigger.TIREDNESS->R.string.r_tired;Trigger.ROUTINE->R.string.r_routine;Trigger.OTHER->R.string.r_other}
private fun habitLabel(v:Habit)=when(v){Habit.WALK->R.string.r_walk;Habit.READ->R.string.r_read;Habit.CONNECT->R.string.r_connect;Habit.REST->R.string.r_rest}
private fun exerciseTitle(v:Exercise)=when(v){Exercise.GROUNDING->R.string.r_ground;Exercise.URGE->R.string.r_urge;Exercise.VALUES->R.string.r_values;Exercise.RESET->R.string.r_reset;Exercise.SLEEP->R.string.r_sleep}
private fun exerciseBody(v:Exercise)=when(v){Exercise.GROUNDING->R.string.r_ground_body;Exercise.URGE->R.string.r_urge_body;Exercise.VALUES->R.string.r_values_body;Exercise.RESET->R.string.r_reset_body;Exercise.SLEEP->R.string.r_sleep_body}
@Composable private fun Today():LocalDate{
    val date by produceState(LocalDate.now()){while(true){value=LocalDate.now();delay(15000)}}
    return date
}
@Composable private fun RecoveryStatus(ui:RecoveryUi,retry:()->Unit){
    if(ui.busy)LinearProgressIndicator(Modifier.fillMaxWidth())
    if(ui.failed)Panel{Text(copy(R.string.r_error),color=MaterialTheme.colorScheme.error);OutlinedButton(onClick=retry,enabled=!ui.busy){Text(copy(R.string.retry))}}
}
@OptIn(ExperimentalLayoutApi::class)
@Composable fun RecoveryControls(ui:RecoveryUi,self:Boolean,save:(CheckIn)->Unit,
    prefs:(String,Boolean)->Unit,clear:()->Unit,retry:()->Unit){
    if(!self){Panel{Text(copy(R.string.black_self_only))};return}
    RecoveryStatus(ui,retry)
    if(ui.data==null){
        var confirm by remember{mutableStateOf(false)}
        if(ui.failed)OutlinedButton(onClick={confirm=true},enabled=!ui.busy){Text(copy(R.string.r_clear))}
        if(confirm)AlertDialog(onDismissRequest={confirm=false},title={Text(copy(R.string.r_clear))},text = { me.nooteen.design.DialogText(copy(R.string.r_clear_confirm)) },confirmButton={TextButton(onClick={confirm=false;clear()}){Text(copy(R.string.confirm))}},dismissButton={TextButton(onClick={confirm=false}){Text(copy(R.string.cancel))}})
        return
    }
    val d=ui.data
    val today=Today()
    val entry=d.days.find{it.day==today}
    var outcome by remember(today,entry){mutableStateOf(entry?.outcome)}
    var urge by remember(today,entry){mutableStateOf(entry?.urge)}
    var triggers by remember(today,entry){mutableStateOf<Set<Trigger>>(entry?.triggers?:emptySet())}
    var habits by remember(today,entry){mutableStateOf<Set<Habit>>(entry?.habits?:emptySet())}
    var note by remember(today,entry){mutableStateOf(entry?.note.orEmpty())}
    var motivation by remember(d.motivation){mutableStateOf(d.motivation)}
    var faith by remember(d.faith){mutableStateOf(d.faith)}
    var confirmClear by remember{mutableStateOf(false)}
    Panel{
        Text(copy(R.string.r_today),style=MaterialTheme.typography.titleLarge)
        Text(today.toString())
        Text(copy(R.string.r_self_report))
        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            DayOutcome.entries.forEach { v -> ChoiceOption(copy(outcomeLabel(v)), outcome == v, !ui.busy) { outcome = v } }
        }
        Text(copy(R.string.r_urge_level)+" "+(urge?.toString()?:copy(R.string.r_not_set)))
        Slider(value=(urge?:0).toFloat(),onValueChange={urge=it.roundToInt()},valueRange=0f..5f,steps=4,enabled=!ui.busy)
        TextButton(onClick={urge=null},enabled=!ui.busy){Text(copy(R.string.r_skip_urge))}
        Text(copy(R.string.r_triggers),style=MaterialTheme.typography.titleMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Trigger.entries.forEach { v ->
                FilterChip(selected = v in triggers, onClick = { triggers = if (v in triggers) triggers - v else triggers + v },
                    enabled = !ui.busy, modifier = Modifier.heightIn(min = 48.dp), label = { Text(copy(triggerLabel(v))) })
            }
        }
        Text(copy(R.string.r_habits),style=MaterialTheme.typography.titleMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Habit.entries.forEach { v ->
                FilterChip(selected = v in habits, onClick = { habits = if (v in habits) habits - v else habits + v },
                    enabled = !ui.busy, modifier = Modifier.heightIn(min = 48.dp), label = { Text(copy(habitLabel(v))) })
            }
        }
        OutlinedTextField(note,{if(it.length<=240)note=it},label={Text(copy(R.string.r_note))},enabled=!ui.busy,modifier=Modifier.fillMaxWidth(),minLines=2,maxLines=4)
        Text(copy(R.string.r_capacity))
        Button(onClick={outcome?.let{save(CheckIn(today,it,urge,triggers,habits,note))}},enabled=outcome!=null && !ui.busy,modifier=Modifier.fillMaxWidth()){
            Text(copy(R.string.r_save))
        }
        if(entry?.outcome==DayOutcome.SETBACK)Text(copy(R.string.r_kind))
    }
    Panel{
        Text(copy(R.string.r_why),style=MaterialTheme.typography.titleLarge)
        OutlinedTextField(motivation,{if(it.length<=240)motivation=it},label={Text(copy(R.string.r_why))},modifier=Modifier.fillMaxWidth(),enabled=!ui.busy)
        ToggleOption(copy(R.string.r_faith), faith, !ui.busy) { faith = it }
        Button(onClick={prefs(motivation,faith)},enabled=!ui.busy && (motivation!=d.motivation || faith!=d.faith),modifier=Modifier.fillMaxWidth()){Text(copy(R.string.r_save_prefs))}
        if(d.faith){Text(copy(R.string.r_faith_hope));Text(copy(R.string.r_faith_gaze))}
    }
    ExercisePanel(Coach.suggest(entry),d.motivation)
    OutlinedButton(onClick={confirmClear=true},enabled=!ui.busy){Text(copy(R.string.r_clear))}
    if(confirmClear)AlertDialog(onDismissRequest={confirmClear=false},title={Text(copy(R.string.r_clear))},
        text = { me.nooteen.design.DialogText(copy(R.string.r_clear_confirm)) },
        confirmButton={TextButton(onClick={confirmClear=false;clear()}){Text(copy(R.string.confirm))}},
        dismissButton={TextButton(onClick={confirmClear=false}){Text(copy(R.string.cancel))}})
}
@Composable fun ExercisePanel(suggestion:Exercise=Exercise.GROUNDING,motivation:String=""){
    var selected by remember(suggestion){mutableStateOf(suggestion)}
    Panel{
        Text(copy(R.string.r_coach),style=MaterialTheme.typography.titleLarge)
        Text(copy(R.string.r_coach_note))
        if(motivation.isNotBlank())Text(motivation)
        ChoiceChips(Exercise.entries.toList(), selected, { copy(exerciseTitle(it)) }) { selected = it }
        Text(copy(exerciseBody(selected)))
        Text(copy(R.string.r_professional),color=MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
@Composable fun RecoveryProgress(ui:RecoveryUi,self:Boolean,delete:(LocalDate)->Unit,retry:()->Unit){
    if(!self){Panel{Text(copy(R.string.black_self_only))};return}
    RecoveryStatus(ui,retry)
    val d=ui.data?:return
    val today=Today()
    var period by remember{mutableIntStateOf(7)}
    var remove by remember{mutableStateOf<LocalDate?>(null)}
    var visible by remember{mutableIntStateOf(14)}
    Panel{
        MetricGrid(listOf(copy(R.string.r_current) to RecoveryStats.currentStreak(d, today).toString(),
            copy(R.string.r_best) to RecoveryStats.bestStreak(d, today).toString()))
        Text(copy(R.string.r_self_report), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        ChoiceChips(listOf(7, 30, 90, 365), period, { it.toString() + " " + copy(R.string.commitment_days) }) { period = it }
        val p=RecoveryStats.period(d,today,period)
        Text(copy(R.string.r_checked)+" "+p.checked+" / "+period)
        LinearProgressIndicator(progress={p.checked.toFloat()/period},modifier=Modifier.fillMaxWidth())
        MetricGrid(listOf(copy(R.string.r_on_goal) to p.onGoal.toString(),
            copy(R.string.r_setback) to p.setbacks.toString(), copy(R.string.r_unsure) to p.unsure.toString(),
            copy(R.string.r_unlogged) to (period - p.checked).toString()))
        Text(copy(R.string.r_habit_total) + " " + p.habits)
        Text(copy(R.string.r_triggers),style=MaterialTheme.typography.titleMedium)
        p.triggers.filterValues{it>0}.entries.sortedByDescending{it.value}.forEach{(t,n)->
            Text(copy(triggerLabel(t))+" "+n)
            LinearProgressIndicator(progress={n.toFloat()/p.checked.coerceAtLeast(1)},modifier=Modifier.fillMaxWidth())
        }
    }
    Panel{
        Text(copy(R.string.r_history),style=MaterialTheme.typography.titleLarge)
        if(d.days.isEmpty())Text(copy(R.string.no_data))
        d.days.sortedByDescending{it.day}.take(visible).forEach{entry->
            Text(entry.day.toString()+" · "+copy(outcomeLabel(entry.outcome)))
            if(entry.note.isNotBlank())Text(entry.note)
            TextButton(onClick={remove=entry.day},enabled=!ui.busy){Text(copy(R.string.r_delete))}
            HorizontalDivider()
        }
        if(visible<d.days.size)TextButton(onClick={visible+=14}){Text(copy(R.string.r_more))}
    }
    remove?.let{day->AlertDialog(onDismissRequest={remove=null},title={Text(copy(R.string.r_delete))},text={Text(day.toString())},
        confirmButton={TextButton(onClick={remove=null;delete(day)}){Text(copy(R.string.confirm))}},
        dismissButton={TextButton(onClick={remove=null}){Text(copy(R.string.cancel))}})}
}
