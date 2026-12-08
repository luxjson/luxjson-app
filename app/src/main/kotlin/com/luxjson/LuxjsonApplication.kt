package com.luxjson

import android.app.Application
import com.luxjson.data.NativeDebugLog

class LuxjsonApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        NativeDebugLog.install(this)
    }
}
