package org.elektronnet.mobile

import org.elektronnet.mobile.node.Chain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NetworkChoiceTest {
    @Test
    fun mainnetIsTheDefaultAndKeepsItsOldFiles() {
        val main = NetworkChoice.Mainnet
        assertEquals("be", main.bech32Hrp)
        assertEquals(8333, main.p2pPort)
        assertEquals(8332, main.rpcPort)
        assertEquals("node", main.datadirName)
        assertEquals("policy", main.prefsName)
        assertEquals("elek", main.uriScheme)
        assertTrue(main.defaultPeers.isEmpty())
    }

    @Test
    fun testnet4HasItsOwnHrpPortsFilesAndStartPeer() {
        val test = NetworkChoice.Testnet4
        assertEquals("tbe", test.bech32Hrp)
        assertEquals(48333, test.p2pPort)
        assertEquals(48332, test.rpcPort)
        assertEquals("-testnet4", test.nodeChainArg)
        assertEquals("elektest", test.uriScheme)
        assertEquals(listOf("testnet4.phtn.space"), test.defaultPeers)
        assertTrue(test.isTestnet)
    }

    @Test
    fun theNetworksNeverShareFiles() {
        val a = NetworkChoice.Mainnet
        val b = NetworkChoice.Testnet4
        assertNotEquals(a.datadirName, b.datadirName)
        assertNotEquals(a.prefsName, b.prefsName)
        assertNotEquals(a.p2pPort, b.p2pPort)
        assertNotEquals(a.rpcPort, b.rpcPort)
    }

    @Test
    fun theChainOfEachNetworkExistsForTheNode() {
        NetworkChoice.entries.forEach { assertEquals(it.chain, Chain.fromBuildName(it.chain).buildName) }
        assertEquals("-testnet4", Chain.fromBuildName(NetworkChoice.Testnet4.chain).arg)
        assertNull(Chain.fromBuildName(NetworkChoice.Mainnet.chain).arg)
    }

    @Test
    fun aStoredKeyIsParsedAndAnUnknownOneIsIgnored() {
        assertEquals(NetworkChoice.Testnet4, NetworkChoice.parse("testnet4"))
        assertEquals(NetworkChoice.Mainnet, NetworkChoice.parse("mainnet"))
        assertNull(NetworkChoice.parse("testnet3"))
        assertNull(NetworkChoice.parse(null))
    }
}
