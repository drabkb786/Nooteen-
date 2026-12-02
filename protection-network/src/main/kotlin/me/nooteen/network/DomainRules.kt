package me.nooteen.network

import java.net.IDN
import java.util.Locale

object DomainNames {
    fun normalize(input: String): String? {
        val value = input.trim().removeSuffix(".")
        if (value.isEmpty() || value.length > 253) return null
        val ascii = try { IDN.toASCII(value, IDN.USE_STD3_ASCII_RULES).lowercase(Locale.ROOT) }
            catch (_: IllegalArgumentException) { return null }
        if (ascii.length > 253) return null
        val labels = ascii.split('.')
        if (labels.size < 2 || labels.last().all { it.isDigit() }) return null
        if (labels.any { it.isEmpty() || it.length > 63 || it.first() == '-' || it.last() == '-' ||
                    it.any { c -> c !in 'a'..'z' && c !in '0'..'9' && c != '-' } }) return null
        return ascii
    }
    fun parse(text: String): Set<String> {
        require(text.length <= 16384) { "Rule input too long" }
        val lines = text.lineSequence().map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("#") }.toList()
        require(lines.size <= 500) { "Too many rules" }
        return lines.map { requireNotNull(normalize(it)) { "Invalid domain rule" } }.toSet()
    }
    fun matches(name: String, rules: Set<String>): Boolean {
        var suffix = normalize(name) ?: return false
        while (true) {
            if (suffix in rules) return true
            val next = suffix.indexOf('.')
            if (next < 0) return false
            suffix = suffix.substring(next + 1)
        }
    }
}
data class UserRules(val blocked: Set<String> = emptySet(), val allowed: Set<String> = emptySet(), val safeSearch: Boolean = true)
enum class RuleDecision { BLOCK, SAFE_SEARCH, FORWARD }
class DomainRules(private val custom: UserRules, private val bundled:Set<String> = emptySet()) {
    // Small manually curated starter set, NOT a comprehensive or independently verified database.
    private val starter = setOf("pornhub.com", "xvideos.com", "xnxx.com", "redtube.com",
        "youporn.com", "xhamster.com", "tube8.com", "spankbang.com", "youjizz.com", "tnaflix.com")
    private val google = setOf("google.com", "www.google.com", "google.com.pk", "www.google.com.pk",
        "google.co.uk", "www.google.co.uk", "google.co.in", "www.google.co.in")
    fun decide(name: String): RuleDecision {
        val normalized = DomainNames.normalize(name) ?: return RuleDecision.FORWARD
        if (!DomainNames.matches(normalized, custom.allowed) &&
            (DomainNames.matches(normalized, custom.blocked) || DomainNames.matches(normalized, starter) || DomainNames.matches(normalized, bundled)))
            return RuleDecision.BLOCK
        if (custom.safeSearch && normalized in google) return RuleDecision.SAFE_SEARCH
        return RuleDecision.FORWARD
    }
}
