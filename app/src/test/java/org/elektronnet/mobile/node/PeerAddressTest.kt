package org.elektronnet.mobile.node

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PeerAddressTest {
    private val onion = "a".repeat(56) + ".onion"
    private val i2p = "b".repeat(52) + ".b32.i2p"

    @Test
    fun acceptsOnionAndI2pAddressesAndNothingElse() {
        assertEquals(onion, PeerAddress.parse(onion))
        assertEquals("$onion:8333", PeerAddress.parse("  ${onion.uppercase()}:8333 "))
        assertEquals("$i2p:0", PeerAddress.parse(i2p))
        assertEquals("$i2p:0", PeerAddress.parse("$i2p:1234"))
        assertEquals(i2p, PeerAddress.shown("$i2p:0"))
        assertNull(PeerAddress.parse("a".repeat(55) + ".onion"))
        assertNull(PeerAddress.parse("$onion:0"))
        assertNull(PeerAddress.parse("$onion:70000"))
        assertNull(PeerAddress.parse("$onion -connect=evil"))
        assertNull(PeerAddress.parse(""))
        assertTrue(PeerAddress.isOnion(onion) && !PeerAddress.isI2p(onion))
        assertTrue(PeerAddress.isI2p("$i2p:0") && !PeerAddress.isOnion(i2p))
    }

    @Test
    fun acceptsHostNamesAndIpv4Addresses() {
        assertEquals("testnet4.phtn.space", PeerAddress.parse("testnet4.phtn.space"))
        assertEquals("example.com:48333", PeerAddress.parse(" Example.COM:48333 "))
        assertEquals("1.2.3.4:8333", PeerAddress.parse("1.2.3.4:8333"))
        assertEquals("10.0.0.255", PeerAddress.parse("10.0.0.255"))
        assertTrue(PeerAddress.isClearnet("testnet4.phtn.space") && !PeerAddress.isClearnet(onion) && !PeerAddress.isClearnet("$i2p:0"))
    }

    @Test
    fun refusesWhatIsNoAddress() {
        listOf(
            "example", "-evil.com", "evil-.com", "a b.com", "1.2.3", "256.1.1.1", "1.2.3.4.5", "host.com:0", "host.com:70000",
            "host.com -connect=evil", "host.com:", "evil.onion", "short.b32.i2p", "https://host.com", "host.com/path", "[::1]:8333",
        ).forEach { assertNull(it, PeerAddress.parse(it)) }
    }

    @Test
    fun hostNamesAreUsedWithoutTorOrI2p() {
        val settings = NetworkSettings(TorSettings(enabled = false), I2pSettings(enabled = false), listOf("testnet4.phtn.space", onion, "$i2p:1"))
        assertEquals(listOf("testnet4.phtn.space"), settings.activePeers())
    }

    @Test
    fun peersGoIntoTheNodeArgumentsWithoutTriggeringARestart() {
        val tor = TorSettings(enabled = true)
        val withPeers = NetworkSettings(tor, I2pSettings(enabled = true), listOf(onion, "$i2p:1", "junk", onion))
        val without = NetworkSettings(tor, I2pSettings(enabled = true))
        val config = NodeConfig(File("elektrond"), File("data"), Chain.Regtest, 18443, 18444, network = withPeers)
        val args = config.arguments()
        assertTrue("-addnode=$onion" in args)
        assertTrue("-addnode=$i2p:0" in args)
        assertEquals(2, args.count { it.startsWith("-addnode=") })
        assertEquals(config.networkArgs(), config.copy(network = without).networkArgs())
        assertFalse(config.copy(network = NetworkSettings(TorSettings(enabled = false), I2pSettings(enabled = true), listOf(onion))).arguments().any { it.startsWith("-addnode=") })
    }
}

class PeerQrTest {
    @Test
    fun anUpperCaseAddressStillParsesSoItCanBeShownAsACompactQrCode() {
        val onion = "a".repeat(56) + ".onion:8333"
        assertEquals(onion, PeerAddress.parse(onion.uppercase()))
        val i2p = "b".repeat(52) + ".b32.i2p"
        assertEquals("$i2p:0", PeerAddress.parse(i2p.uppercase()))
    }
}
