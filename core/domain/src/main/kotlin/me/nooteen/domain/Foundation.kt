package me.nooteen.domain

import kotlinx.coroutines.flow.Flow

enum class Shield { NETWORK, VISUAL, AUDIO }
enum class ShieldState { NOT_IMPLEMENTED, INACTIVE, ACTIVE, UNAVAILABLE, ERROR }
data class ShieldStatus(val shield: Shield, val state: ShieldState)
enum class Appearance { SYSTEM, LIGHT, DARK }
enum class UiLanguage(val tag: String, val label: String, val rtl: Boolean = false) {
    ENGLISH("en", "English"),
    ROMAN_URDU("ur-Latn", "Roman Urdu"),
    URDU("ur-PK", "اردو", true),
    ARABIC("ar", "العربية", true),
    HINDI("hi", "हिन्दी"),
    SPANISH("es", "Español"),
    TURKISH("tr", "Türkçe"),
    CHINESE_SIMPLIFIED("zh-Hans", "简体中文"),
    GERMAN("de", "Deutsch"),
    BENGALI("bn", "বাংলা")
}
enum class SetupMode { SELF, FAMILY }
data class UiPreferences(
    val appearance: Appearance = Appearance.SYSTEM,
    val language: UiLanguage = UiLanguage.ENGLISH,
    val mode: SetupMode? = null,
    val onboardingComplete: Boolean = false
) {
    val setupComplete: Boolean get() = onboardingComplete && mode != null
}
interface PreferencesRepository {
    val preferences: Flow<UiPreferences>
    suspend fun setAppearance(value: Appearance)
    suspend fun setLanguage(value: UiLanguage)
    suspend fun completeSetup(mode: SetupMode)
    suspend fun resetSetup()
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
