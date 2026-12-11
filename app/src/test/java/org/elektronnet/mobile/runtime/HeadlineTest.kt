package org.elektronnet.mobile.runtime

import org.elektronnet.mobile.node.NodeFailure
import org.elektronnet.mobile.node.NodeProfile
import org.elektronnet.mobile.node.NodeState
import org.elektronnet.mobile.node.NodeStatus
import org.elektronnet.mobile.policy.PolicyDecision
import org.elektronnet.mobile.policy.PolicyReason
import org.junit.Assert.assertEquals
import org.junit.Test

class HeadlineTest {
    private fun decision(run: Boolean = true, net: Boolean = true, reasons: Set<PolicyReason> = emptySet()) =
        PolicyDecision(run, net, NodeProfile.Balanced, listen = false, serveSnapshots = false, reasons = reasons)

    private fun status(blocks: Long, headers: Long, ibd: Boolean = false) =
        NodeStatus("main", blocks, headers, 0.5, ibd, true, 100, 7, "/Elektron/")

    @Test
    fun stoppedWhenPolicyDoesNotRun() {
        assertEquals(Headline.Stopped, Headline.from(decision(run = false, net = false), NodeState.Stopped, null))
        assertEquals(Headline.Stopped, Headline.from(decision(), null, null))
    }

    @Test
    fun startingAndStopping() {
        assertEquals(Headline.Starting, Headline.from(decision(), NodeState.Starting, null))
        assertEquals(Headline.Stopping, Headline.from(decision(run = false), NodeState.Stopping, null))
    }

    @Test
    fun crashWinsOverEverything() {
        assertEquals(Headline.Crashed(NodeFailure.DiskFull), Headline.from(decision(), NodeState.Crashed(1, NodeFailure.DiskFull), null))
    }

    @Test
    fun pausedCarriesTheReasons() {
        val reasons = setOf(PolicyReason.BatteryLow)
        assertEquals(Headline.Paused(reasons), Headline.from(decision(net = false, reasons = reasons), NodeState.Running, null))
    }

    @Test
    fun syncingVersusSynchronized() {
        assertEquals(Headline.Syncing(100, 500, 0.2, 7), Headline.from(decision(), NodeState.Running, status(100, 500)))
        assertEquals(Headline.Syncing(500, 500, 1.0, 7), Headline.from(decision(), NodeState.Running, status(500, 500, ibd = true)))
        assertEquals(Headline.Synchronized(499, 7), Headline.from(decision(), NodeState.Running, status(499, 500)))
    }

    // The node reports verificationprogress 1.0 long before the last blocks arrive, which pinned the bar at
    // 99 percent for the whole download. Progress has to follow blocks over headers.
    @Test
    fun progressFollowsBlocksNotTheNodeEstimate() {
        val status = NodeStatus("main", blocks = 300_000, headers = 350_600, verificationProgress = 1.0, initialBlockDownload = true, pruned = true, pruneHeight = 197_281, connections = 5, subversion = "/Elektron/")
        val syncing = Headline.from(decision(), NodeState.Running, status) as Headline.Syncing

        assertEquals(0.855, syncing.progress, 0.001)
    }

    @Test
    fun progressFallsBackToTheNodeEstimateBeforeHeadersArrive() {
        val status = NodeStatus("main", blocks = 0, headers = 0, verificationProgress = 0.42, initialBlockDownload = true, pruned = true, pruneHeight = 197_281, connections = 1, subversion = "/Elektron/")
        val syncing = Headline.from(decision(), NodeState.Running, status) as Headline.Syncing

        assertEquals(0.42, syncing.progress, 0.001)
    }

    @Test
    fun connectingWhileStatusIsMissing() {
        assertEquals(Headline.Connecting(emptySet()), Headline.from(decision(), NodeState.Running, null))
    }

    @Test
    fun anEmptyOrQuietTestChainCountsAsSynchronizedWithPeers() {
        val empty = status(0, 0, ibd = true)
        assertEquals(Headline.Syncing(0, 0, 0.5, 7), Headline.from(decision(), NodeState.Running, empty))
        assertEquals(Headline.Synchronized(0, 7), Headline.from(decision(), NodeState.Running, empty, quietChain = true))
        assertEquals(Headline.Synchronized(1200, 7), Headline.from(decision(), NodeState.Running, status(1200, 1200, ibd = true), quietChain = true))
    }

    @Test
    fun aQuietChainIsNotSynchronizedWithoutPeersOrBehindTheHeaders() {
        val noPeers = NodeStatus("testnet", 0, 0, 0.5, true, true, 100, 0, "/Elektron/")
        assertEquals(Headline.Syncing(0, 0, 0.5, 0), Headline.from(decision(), NodeState.Running, noPeers, quietChain = true))
        // progress follows blocks over headers (100/500), not the node estimate, so the fixture's 0.5 does not apply
        assertEquals(Headline.Syncing(100, 500, 0.2, 7), Headline.from(decision(), NodeState.Running, status(100, 500, ibd = true), quietChain = true))
    }
}

