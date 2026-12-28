package org.elektronnet.mobile.runtime

import org.elektronnet.mobile.node.NodeFailure
import org.elektronnet.mobile.node.NodeState
import org.elektronnet.mobile.node.NodeStatus
import org.elektronnet.mobile.policy.PolicyDecision
import org.elektronnet.mobile.policy.PolicyReason

sealed interface Headline {
    data object Stopped : Headline
    data object Starting : Headline
    data object Stopping : Headline
    data class Paused(val reasons: Set<PolicyReason>) : Headline
    data class Syncing(val blocks: Long, val headers: Long, val progress: Double, val peers: Long) : Headline
    data class Synchronized(val blocks: Long, val peers: Long) : Headline
    data class Connecting(val reasons: Set<PolicyReason>) : Headline
    data class Crashed(val failure: NodeFailure) : Headline

    companion object {
        // quietChain: a test network can stand still for days or be empty, so its node keeps the initial block download flag although it has all there is
        fun from(decision: PolicyDecision, state: NodeState?, status: NodeStatus?, quietChain: Boolean = false): Headline = when {
            state is NodeState.Crashed -> Crashed(state.failure)
            state == NodeState.Stopping -> Stopping
            !decision.run || state == null || state == NodeState.Stopped -> Stopped
            state == NodeState.Starting -> Starting
            !decision.networkActive -> Paused(decision.reasons)
            status == null -> Connecting(decision.reasons)
            (!status.initialBlockDownload || (quietChain && status.connections > 0)) && status.blocks >= status.headers - 1 -> Synchronized(status.blocks, status.connections)
            else -> Syncing(status.blocks, status.headers, progress(status), status.connections)
        }

        // The node's verificationprogress is a time-based estimate that already reports 1.0 while tens of
        // thousands of blocks are still missing, so the bar would sit at 99 percent for the whole download.
        // Blocks over headers is the honest measure; the estimate is only a fallback before headers arrive.
        private fun progress(status: NodeStatus): Double =
            if (status.headers > 0) (status.blocks.toDouble() / status.headers).coerceIn(0.0, 1.0) else status.verificationProgress
    }
}
