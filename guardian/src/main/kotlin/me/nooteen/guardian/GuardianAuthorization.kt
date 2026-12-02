package me.nooteen.guardian

internal class GuardianAuthorization {
    private var request: String? = null
    private var issuedAt = 0L

    fun issue(token: String, now: Long) {
        require(now >= 0)
        request = token
        issuedAt = now
    }

    fun clear() {
        request = null
        issuedAt = 0L
    }

    fun consume(token: String, now: Long): Boolean {
        val valid = request == token && now >= issuedAt && now - issuedAt < 120000L
        clear()
        return valid
    }
}
