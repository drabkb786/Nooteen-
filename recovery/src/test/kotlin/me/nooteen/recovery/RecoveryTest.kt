package me.nooteen.recovery
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test
class RecoveryTest{
    private val today=LocalDate.of(2026,12,2)
    private fun row(offset:Long,outcome:DayOutcome=DayOutcome.ON_GOAL)=CheckIn(today.plusDays(offset),outcome,null,setOf(Trigger.STRESS),setOf(Habit.WALK),"")
    @Test fun missingDaysAreNotSetbacks(){
        val d=RecoveryData(listOf(row(-3),row(-1),row(1)))
        assertEquals(1,RecoveryStats.currentStreak(d,today))
        assertEquals(1,RecoveryStats.bestStreak(d,today))
        val p=RecoveryStats.period(d,today,7)
        assertEquals(2,p.checked);assertEquals(2,p.onGoal);assertEquals(0,p.setbacks)
        assertEquals(2,p.habits);assertEquals(2,p.triggers[Trigger.STRESS])
    }
    @Test fun updatesDoNotDuplicateAndSetbackResetsOnlyStreak(){
        val d=RecoveryData(listOf(row(-2),row(-1))).save(row(0),today)
        assertEquals(3,RecoveryStats.currentStreak(d,today))
        val revised=d.save(row(0,DayOutcome.SETBACK),today)
        assertEquals(3,revised.days.size);assertEquals(0,RecoveryStats.currentStreak(revised,today))
        assertEquals(2,RecoveryStats.bestStreak(revised,today))
        assertEquals(1,RecoveryStats.period(revised,today,7).setbacks)
        assertEquals(Exercise.RESET,Coach.suggest(revised.days.last()))
        assertEquals(2,revised.delete(today).days.size)
    }
    @Test fun invalidEntriesRejected(){
        assertTrue(runCatching{RecoveryData().save(row(-1),today)}.isFailure)
        assertTrue(runCatching{row(0).copy(urge=6)}.isFailure)
        assertTrue(runCatching{row(0).copy(note="a".repeat(241))}.isFailure)
        assertTrue(runCatching{RecoveryData(listOf(row(0),row(0)))}.isFailure)
    }
    @Test fun capacityDoesNotSilentlyDelete(){
        val d=RecoveryData((1..400).map{row(-it.toLong())})
        assertTrue(runCatching{d.save(row(0),today)}.isFailure)
        assertEquals(400,d.delete(today.minusDays(400)).save(row(0),today).days.size)
    }
}
