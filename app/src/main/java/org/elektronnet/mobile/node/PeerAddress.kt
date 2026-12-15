package org.elektronnet.mobile.node

object PeerAddress {
    private val ONION = Regex("^[a-z2-7]{56}\\.onion(?::([0-9]{1,5}))?$")
    private val I2P = Regex("^[a-z2-7]{52}\\.b32\\.i2p(?::[0-9]{1,5})?$")
    private val HOST = Regex("^(?:[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?\\.)+[a-z][a-z0-9-]{0,61}[a-z0-9](?::([0-9]{1,5}))?$")
    private val IPV4 = Regex("^(?:(?:25[0-5]|2[0-4][0-9]|1?[0-9]?[0-9])\\.){3}(?:25[0-5]|2[0-4][0-9]|1?[0-9]?[0-9])(?::([0-9]{1,5}))?$")

    // returns the form handed to -addnode, or null when the text is not an onion v3 or b32 I2P address, a host name or an IPv4 address (I2P always uses port 0)
    fun parse(text: String): String? {
        val t = text.trim().lowercase()
        ONION.matchEntire(t)?.let { m ->
            val port = m.groupValues[1]
            return if (port.isEmpty() || port.toInt() in 1..65535) t else null
        }
        if (I2P.matches(t)) return t.substringBefore(':') + ":0"
        if (t.endsWith(".onion") || t.endsWith(".i2p")) return null
        val clear = HOST.matchEntire(t) ?: IPV4.matchEntire(t) ?: return null
        val port = clear.groupValues[1]
        return if (port.isEmpty() || port.toInt() in 1..65535) t else null
    }

    fun isOnion(arg: String): Boolean = arg.contains(".onion")

    fun isI2p(arg: String): Boolean = arg.contains(".b32.i2p")

    fun isClearnet(arg: String): Boolean = !isOnion(arg) && !isI2p(arg)

    fun shown(arg: String): String = arg.removeSuffix(":0")
}
