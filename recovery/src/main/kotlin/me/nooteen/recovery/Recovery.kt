package me.nooteen.recovery

import java.time.LocalDate

enum class DayOutcome { ON_GOAL, SETBACK, UNSURE }
enum class Trigger { STRESS, BOREDOM, LONELINESS, TIREDNESS, ROUTINE, OTHER }
enum class Habit { WALK, READ, CONNECT, REST }
data class CheckIn(val day:LocalDate,val outcome:DayOutcome,val urge:Int?,val triggers:Set<Trigger>,
    val habits:Set<Habit>,val note:String) {
    init { require(urge==null || urge in 0..5);require(note.length<=240) }
}
data class RecoveryData(val days:List<CheckIn> = emptyList(),val motivation:String="",val faith:Boolean=false){
    init { require(days.size<=400 && days.map{it.day}.distinct().size==days.size);require(motivation.length<=240) }
    fun save(entry:CheckIn,today:LocalDate):RecoveryData{
        require(entry.day==today)
        val next=(days.filter{it.day!=entry.day}+entry).sortedBy{it.day}
        require(next.size<=400){"History capacity reached; delete an entry first"}
        return copy(days=next)
    }
    fun delete(day:LocalDate)=copy(days=days.filter{it.day!=day})
}
data class PeriodStats(val checked:Int,val onGoal:Int,val setbacks:Int,val unsure:Int,val habits:Int,
    val triggers:Map<Trigger,Int>)
object RecoveryStats{
    fun period(data:RecoveryData,today:LocalDate,length:Int):PeriodStats{
        require(length in 1..400)
        val start=today.minusDays(length.toLong()-1)
        val rows=data.days.filter{it.day in start..today}
        return PeriodStats(rows.size,rows.count{it.outcome==DayOutcome.ON_GOAL},
            rows.count{it.outcome==DayOutcome.SETBACK},rows.count{it.outcome==DayOutcome.UNSURE},
            rows.sumOf{it.habits.size},Trigger.entries.associateWith{t->rows.count{t in it.triggers}})
    }
    fun currentStreak(data:RecoveryData,today:LocalDate):Int{
        val map=data.days.filter{it.day<=today}.associateBy{it.day}
        var day=if(today in map)today else today.minusDays(1)
        var count=0
        while(map[day]?.outcome==DayOutcome.ON_GOAL){count++;day=day.minusDays(1)}
        return count
    }
    fun bestStreak(data:RecoveryData,today:LocalDate):Int{
        var prev:LocalDate?=null;var current=0;var best=0
        for(row in data.days.filter{it.day<=today}.sortedBy{it.day}){
            current=if(row.outcome!=DayOutcome.ON_GOAL)0 else if(prev?.plusDays(1)==row.day)current+1 else 1
            best=maxOf(best,current);prev=row.day
        }
        return best
    }
}
enum class Exercise { GROUNDING, URGE, VALUES, RESET, SLEEP }
object Coach{
    // Suggestions, never medical diagnoses or proof of a lapse.
    fun suggest(entry:CheckIn?):Exercise=when{
        entry?.outcome==DayOutcome.SETBACK -> Exercise.RESET
        (entry?.urge ?: 0)>=4 -> Exercise.URGE
        entry!=null && Trigger.TIREDNESS in entry.triggers -> Exercise.SLEEP
        entry!=null && Trigger.STRESS in entry.triggers -> Exercise.GROUNDING
        else -> Exercise.VALUES
    }
}
