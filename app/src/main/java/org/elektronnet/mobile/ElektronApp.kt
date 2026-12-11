package org.elektronnet.mobile

import android.app.Application

class ElektronApp : Application() {
    override fun onCreate() {
        super.onCreate()
        ChainConfig.init(this)
    }
}
