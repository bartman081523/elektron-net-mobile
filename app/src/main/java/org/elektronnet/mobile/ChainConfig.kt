package org.elektronnet.mobile

import android.content.Context
import org.elektronnet.mobile.node.NetworkPorts

enum class NetworkChoice(
    val key: String,
    val chain: String,
    val nodeChainArg: String,
    val datadirName: String,
    val bech32Hrp: String,
    val p2pPort: Int,
    val rpcPort: Int,
    val uriScheme: String,
    val prefsName: String,
    val defaultTheme: String,
    val defaultPeers: List<String>,
) {
    Mainnet("mainnet", "main", "", "node", "be", 8333, 8332, "elek", "policy", "teal", emptyList()),
    Testnet4("testnet4", "testnet", "-testnet4", "node-testnet4", "tbe", 48333, 48332, "elektest", "policy-testnet4", "red", listOf("testnet4.phtn.space")),
    ;

    val isTestnet: Boolean get() = this != Mainnet

    companion object {
        fun parse(key: String?): NetworkChoice? = entries.firstOrNull { it.key == key }
    }
}

// The network is chosen once per process: the choice is read at start, a change is stored and the app restarts
object ChainConfig {
    private const val PREFS = "network_choice"
    private const val KEY = "network"
    private const val LEGACY_PREFS = "policy"

    private val flavorNetwork: NetworkChoice = if (BuildConfig.IS_TESTNET) NetworkChoice.Testnet4 else NetworkChoice.Mainnet

    // the testnet flavor stays on Testnet4, only the mainnet flavor lets the user choose
    val selectable: Boolean = BuildConfig.NETWORK_SELECTABLE

    @Volatile
    var network: NetworkChoice = flavorNetwork
        private set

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

    // a fixed flavor keeps the settings file it always had, a selectable one has a file per network
    val prefsName: String get() = if (selectable) network.prefsName else LEGACY_PREFS

    fun init(context: Context) {
        network = if (selectable) stored(context) ?: NetworkChoice.Mainnet else flavorNetwork
    }

    // written at once, the caller restarts the app afterwards
    fun choose(context: Context, choice: NetworkChoice): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, choice.key).commit()

    private fun stored(context: Context): NetworkChoice? =
        NetworkChoice.parse(context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null))
}
