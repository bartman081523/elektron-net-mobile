package org.elektronnet.mobile.service

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Process
import androidx.core.content.IntentCompat
import org.elektronnet.mobile.ChainConfig
import org.elektronnet.mobile.NetworkChoice

// Stores the chosen network, stops the node and starts the app again, so every part of it reads the new network
object NetworkSwitch {
    fun apply(context: Context, choice: NetworkChoice) {
        val app = context.applicationContext
        if (!ChainConfig.selectable || choice == ChainConfig.network) return
        NodeHost.switching = true
        Thread {
            NodeHost.stopNow()
            if (ChainConfig.choose(app, choice)) AppRestart.perform(app) else NodeHost.switching = false
        }.start()
    }
}

object AppRestart {
    fun perform(context: Context) {
        val launch = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: return
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        context.startActivity(
            Intent(context, RestartActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                .putExtra(RestartActivity.EXTRA_TARGET, launch)
                .putExtra(RestartActivity.EXTRA_PID, Process.myPid()),
        )
    }
}

// Runs in its own process: it ends the process of the app first, then opens the app, which starts a fresh process
class RestartActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val pid = intent.getIntExtra(EXTRA_PID, -1)
        val target = IntentCompat.getParcelableExtra(intent, EXTRA_TARGET, Intent::class.java)
        if (pid > 0) Process.killProcess(pid)
        target?.let { startActivity(it) }
        finish()
        Runtime.getRuntime().exit(0)
    }

    companion object {
        const val EXTRA_TARGET = "target"
        const val EXTRA_PID = "pid"
    }
}
