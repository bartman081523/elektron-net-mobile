package org.elektronnet.mobile.ui.settings

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.elektronnet.mobile.R
import org.elektronnet.mobile.node.NetworkSettings
import org.elektronnet.mobile.node.PeerAddress
import org.elektronnet.mobile.service.NodeHost
import org.elektronnet.mobile.ui.theme.ElektronMono
import org.elektronnet.mobile.ui.tools.Hint

// Peers that are reached by host name or IP address. The list belongs to the user, the testnet app only brings its default entry
@Composable
fun ClearnetPeersCard() {
    val scope = rememberCoroutineScope()
    val network = NodeHost.peerVersion.let { NodeHost.store?.loadNetwork() } ?: NetworkSettings()
    val peers = network.peers.filter { PeerAddress.isClearnet(it) }
    var text by remember { mutableStateOf("") }
    val result = NodeHost.peerResult
    SettingsCard(R.string.net_clearnet_title) {
        if (peers.isEmpty()) {
            Hint(stringResource(R.string.net_peer_none))
        } else {
            peers.forEach { peer ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(peer, fontFamily = ElektronMono, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    TextButton(onClick = { scope.launch(Dispatchers.IO) { NodeHost.removePeer(peer) } }) { Text(stringResource(R.string.net_peer_remove)) }
                }
            }
        }
        OutlinedTextField(
            value = text,
            onValueChange = { text = it; NodeHost.peerResult = null },
            label = { Text(stringResource(R.string.net_clearnet_field)) },
            isError = result == NodeHost.PeerResult.Invalid,
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedButton(
            enabled = text.isNotBlank(),
            onClick = {
                scope.launch {
                    val outcome = withContext(Dispatchers.IO) { NodeHost.addPeer(text) }
                    if (outcome == NodeHost.PeerResult.Added || outcome == NodeHost.PeerResult.Saved) text = ""
                }
            },
        ) { Text(stringResource(R.string.net_peer_add)) }
        result?.let {
            Text(
                stringResource(
                    when (it) {
                        NodeHost.PeerResult.Added -> R.string.net_peer_added
                        NodeHost.PeerResult.Saved -> R.string.net_peer_saved
                        NodeHost.PeerResult.Exists -> R.string.net_peer_exists
                        NodeHost.PeerResult.Invalid -> R.string.net_peer_invalid
                    },
                ),
                color = if (it == NodeHost.PeerResult.Invalid) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
            )
        }
        Hint(stringResource(R.string.net_clearnet_hint))
    }
}
