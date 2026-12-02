package me.nooteen.app.network

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import me.nooteen.network.UserRules
import me.nooteen.network.DomainNames
import me.nooteen.storage.PrivateRecordStore
import javax.inject.Inject
import javax.inject.Singleton
import org.json.JSONObject

enum class NetworkPhase { OFF, STARTING, ACTIVE, DEGRADED, ERROR }
data class NetworkSnapshot(val phase: NetworkPhase=NetworkPhase.OFF, val blocked: Long=0, val forwarded: Long=0, val bundledDomains:Int=0)
object NetworkRuntime {
    private val mutable=MutableStateFlow(NetworkSnapshot())
    val state=mutable.asStateFlow()
    internal fun start(){mutable.value=NetworkSnapshot(NetworkPhase.STARTING)}
    internal fun phase(p: NetworkPhase){mutable.update{it.copy(phase=p)}}
    internal fun listLoaded(count:Int){mutable.update{it.copy(bundledDomains=count)}}
    internal fun blocked(){mutable.update{it.copy(blocked=it.blocked+1)}}
    internal fun forwarded(){mutable.update{it.copy(forwarded=it.forwarded+1)}}
}
@Singleton
class NetworkRuleStore @Inject constructor(private val records: PrivateRecordStore) {
    private val key="network-rules-v1"
    suspend fun read(): UserRules {
        val bytes=records.get(key) ?: return UserRules()
        try {
            val json=JSONObject(String(bytes,Charsets.UTF_8))
            return UserRules(DomainNames.parse(json.getString("blocked")),
                DomainNames.parse(json.getString("allowed")),json.getBoolean("safeSearch"))
        }finally{bytes.fill(0)}
    }
    suspend fun save(blocked: String, allowed: String, safe: Boolean): UserRules {
        val rules=UserRules(DomainNames.parse(blocked),DomainNames.parse(allowed),safe)
        val bytes=JSONObject().put("blocked",rules.blocked.sorted().joinToString("\n"))
            .put("allowed",rules.allowed.sorted().joinToString("\n")).put("safeSearch",safe)
            .toString().toByteArray(Charsets.UTF_8)
        try{records.put(key,bytes)}finally{bytes.fill(0)}
        return rules
    }
}
