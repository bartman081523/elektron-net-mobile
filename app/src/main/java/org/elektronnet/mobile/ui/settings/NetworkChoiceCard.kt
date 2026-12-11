package org.elektronnet.mobile.ui.settings

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.elektronnet.mobile.ChainConfig
import org.elektronnet.mobile.NetworkChoice
import org.elektronnet.mobile.R
import org.elektronnet.mobile.node.NetworkSettings
import org.elektronnet.mobile.node.PeerAddress
import org.elektronnet.mobile.service.NetworkSwitch
import org.elektronnet.mobile.service.NodeHost
import org.elektronnet.mobile.ui.theme.ElektronMono
import org.elektronnet.mobile.ui.tools.Hint

internal fun networkLabel(choice: NetworkChoice): Int = when (choice) {
    NetworkChoice.Mainnet -> R.string.network_mainnet
    NetworkChoice.Testnet4 -> R.string.network_testnet4
}

internal fun networkHint(choice: NetworkChoice): Int = when (choice) {
    NetworkChoice.Mainnet -> R.string.network_mainnet_hint
    NetworkChoice.Testnet4 -> R.string.network_testnet4_hint
}

// The wallets, the node data and the settings of each network are kept apart, the switch restarts the app
@Composable
fun NetworkChoiceRows() {
    val context = LocalContext.current
    var pending by remember { mutableStateOf<NetworkChoice?>(null) }
    NetworkChoice.entries.forEach { choice ->
        ChoiceRow(ChainConfig.network == choice, { if (choice != ChainConfig.network) pending = choice }, stringResource(networkLabel(choice)), stringResource(networkHint(choice))) {}
    }
    pending?.let { choice ->
        AlertDialog(
            onDismissRequest = { pending = null },
            title = { Text(stringResource(R.string.settings_network_confirm_title, stringResource(networkLabel(choice)))) },
            text = { Text(stringResource(R.string.settings_network_confirm_body)) },
            confirmButton = {
                TextButton(onClick = {
                    pending = null
                    NetworkSwitch.apply(context, choice)
                }) { Text(stringResource(R.string.settings_network_switch)) }
            },
            dismissButton = { TextButton(onClick = { pending = null }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }
}

@Composable
fun NetworkChoiceCard() {
    if (!ChainConfig.selectable) return
    SettingsCard(R.string.settings_network_title) {
        NetworkChoiceRows()
        Hint(stringResource(R.string.settings_network_hint))
    }
}

// Peers that are reached by host name or IP address. The list belongs to the user, a network only brings its default entries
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
