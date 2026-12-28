package org.elektronnet.mobile

import org.elektronnet.mobile.node.Chain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NetworkParamsTest {
    @Test
    fun mainnetValues() {
        val main = NetworkParams.Mainnet
        assertEquals("be", main.bech32Hrp)
        assertEquals(8333, main.p2pPort)
        assertEquals(8332, main.rpcPort)
        assertEquals("node", main.datadirName)
        assertEquals("elek", main.uriScheme)
        assertTrue(main.defaultPeers.isEmpty())
    }

    @Test
    fun testnet4HasItsOwnHrpPortsFilesAndStartPeer() {
        val test = NetworkParams.Testnet4
        assertEquals("tbe", test.bech32Hrp)
        assertEquals(48333, test.p2pPort)
        assertEquals(48332, test.rpcPort)
        assertEquals("-testnet4", test.nodeChainArg)
        assertEquals("elektest", test.uriScheme)
        assertEquals(listOf("testnet4.phtn.space"), test.defaultPeers)
        assertTrue(test.isTestnet)
    }

    @Test
    fun theNetworksNeverShareFilesOrPorts() {
        val a = NetworkParams.Mainnet
        val b = NetworkParams.Testnet4
        assertNotEquals(a.datadirName, b.datadirName)
        assertNotEquals(a.p2pPort, b.p2pPort)
        assertNotEquals(a.rpcPort, b.rpcPort)
    }

    @Test
    fun theChainOfEachNetworkExistsForTheNode() {
        NetworkParams.entries.forEach { assertEquals(it.chain, Chain.fromBuildName(it.chain).buildName) }
        assertEquals("-testnet4", Chain.fromBuildName(NetworkParams.Testnet4.chain).arg)
        assertNull(Chain.fromBuildName(NetworkParams.Mainnet.chain).arg)
    }
}
