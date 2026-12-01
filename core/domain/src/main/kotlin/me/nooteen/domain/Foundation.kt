package me.nooteen.domain

import kotlinx.coroutines.flow.Flow

enum class Shield { NETWORK, VISUAL, AUDIO }
enum class ShieldState { NOT_IMPLEMENTED, INACTIVE, ACTIVE, UNAVAILABLE, ERROR }
data class ShieldStatus(val shield: Shield, val state: ShieldState)
enum class Appearance { SYSTEM, LIGHT, DARK }
interface PreferencesRepository {
    val appearance: Flow<Appearance>
    suspend fun setAppearance(value: Appearance)
}
object FoundationStatus {
    fun shields(): List<ShieldStatus> = Shield.entries.map {
        ShieldStatus(it, ShieldState.NOT_IMPLEMENTED)
    }
    fun isProtected(status: List<ShieldStatus>): Boolean =
        status.isNotEmpty() && Shield.entries.all { shield ->
            status.count { it.shield == shield } == 1 &&
                status.any { it.shield == shield && it.state == ShieldState.ACTIVE }
        }
}
