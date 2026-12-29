package com.shizuku.appmgr

import android.app.Application
import android.content.Context

class AppManagerApp : Application() {

    companion object {
        lateinit var context: Context
            private set
    }

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(LocaleManager.wrap(base))
    }

    override fun onCreate() {
        super.onCreate()
        context = this
    }
}
