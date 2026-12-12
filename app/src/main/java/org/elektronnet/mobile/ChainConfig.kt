package org.elektronnet.mobile

import org.elektronnet.mobile.node.NetworkPorts

enum class NetworkParams(
    val chain: String,
    val nodeChainArg: String,
    val datadirName: String,
    val bech32Hrp: String,
    val p2pPort: Int,
    val rpcPort: Int,
    val uriScheme: String,
    val defaultTheme: String,
    val defaultPeers: List<String>,
) {
    Mainnet("main", "", "node", "be", 8333, 8332, "elek", "teal", emptyList()),
    Testnet4("testnet", "-testnet4", "node-testnet4", "tbe", 48333, 48332, "elektest", "red", listOf("testnet4.phtn.space")),
    ;

    val isTestnet: Boolean get() = this != Mainnet
}

// The network of the app is fixed by its flavor: the mainnet app runs Mainnet, the testnet app runs Testnet4
object ChainConfig {
    val network: NetworkParams = if (BuildConfig.IS_TESTNET) NetworkParams.Testnet4 else NetworkParams.Mainnet

    val chain: String get() = network.chain
    val nodeChainArg: String get() = network.nodeChainArg
    val datadirName: String get() = network.datadirName
    val bech32Hrp: String get() = network.bech32Hrp
    val p2pPort: Int get() = network.p2pPort
    val rpcPort: Int get() = network.rpcPort
    val isTestnet: Boolean get() = network.isTestnet
    val uriScheme: String get() = network.uriScheme
    val defaultTheme: String get() = network.defaultTheme
    val defaultPeers: List<String> get() = network.defaultPeers
    const val ticker: String = "ELEK"
    val networkPorts: NetworkPorts get() = if (isTestnet) NetworkPorts.Testnet else NetworkPorts()
}
