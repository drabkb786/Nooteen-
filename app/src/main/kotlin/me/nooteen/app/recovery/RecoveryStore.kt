package me.nooteen.app.recovery
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import me.nooteen.recovery.*
import me.nooteen.storage.PrivateRecordStore
import org.json.JSONArray
import org.json.JSONObject

@Singleton
class RecoveryStore @Inject constructor(private val records:PrivateRecordStore){
    private val lock=Mutex()
    private val key="recovery-v1"
    private inline fun <reified T:Enum<T>> readSet(a:JSONArray):Set<T>{
        require(a.length()<=enumValues<T>().size)
        return (0 until a.length()).map{enumValueOf<T>(a.getString(it))}.toSet()
    }
    private suspend fun read():RecoveryData{
        val bytes=records.get(key)?:return RecoveryData()
        try{
            val j=JSONObject(String(bytes,Charsets.UTF_8));require(j.getInt("version")==1)
            val a=j.getJSONArray("days");require(a.length()<=400)
            val entries=(0 until a.length()).map{i->
                val d=a.getJSONObject(i)
                CheckIn(LocalDate.parse(d.getString("day")),DayOutcome.valueOf(d.getString("outcome")),
                    if(d.isNull("urge"))null else d.getInt("urge"),readSet<Trigger>(d.getJSONArray("triggers")),
                    readSet<Habit>(d.getJSONArray("habits")),d.getString("note"))
            }
            return RecoveryData(entries,j.getString("motivation"),j.getBoolean("faith"))
        }finally{bytes.fill(0)}
    }
    private suspend fun write(data:RecoveryData):RecoveryData{
        val days=JSONArray()
        for(d in data.days)days.put(JSONObject().put("day",d.day.toString()).put("outcome",d.outcome.name)
            .put("urge",d.urge?:JSONObject.NULL).put("triggers",JSONArray(d.triggers.map{it.name}))
            .put("habits",JSONArray(d.habits.map{it.name})).put("note",d.note))
        val bytes=JSONObject().put("version",1).put("days",days).put("motivation",data.motivation)
            .put("faith",data.faith).toString().toByteArray(Charsets.UTF_8)
        try{require(bytes.size<=900000);records.put(key,bytes);return data}finally{bytes.fill(0)}
    }
    suspend fun snapshot()=withContext(Dispatchers.IO){lock.withLock{read()}}
    suspend fun save(entry:CheckIn)=withContext(Dispatchers.IO){lock.withLock{write(read().save(entry,LocalDate.now()))}}
    suspend fun preferences(motivation:String,faith:Boolean)=withContext(Dispatchers.IO){lock.withLock{write(read().copy(motivation=motivation,faith=faith))}}
    suspend fun delete(day:LocalDate)=withContext(Dispatchers.IO){lock.withLock{write(read().delete(day))}}
    suspend fun clear()=withContext(Dispatchers.IO){lock.withLock{records.delete(key);RecoveryData()}}
}
