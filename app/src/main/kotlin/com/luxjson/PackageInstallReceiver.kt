package com.luxjson

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import com.luxjson.data.NativeDebugLog
import java.io.File

class PackageInstallReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_INSTALL_STATUS) return
        when (intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                val confirmation = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(Intent.EXTRA_INTENT)
                }
                confirmation?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)?.let { context.startActivity(it) }
            }
            PackageInstaller.STATUS_SUCCESS -> {
                deleteCachedApk(context, intent.getStringExtra(EXTRA_APK_PATH))
                NativeDebugLog.record("INFO", "update-install", "Android completed the luxjson update.")
            }
            else -> {
                val detail = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE).orEmpty()
                NativeDebugLog.record("WARNING", "update-install", detail.ifBlank { "Android did not complete the APK installation." })
            }
        }
    }

    private fun deleteCachedApk(context: Context, path: String?) {
        if (path.isNullOrBlank()) return
        runCatching {
            val updateDirectory = File(context.cacheDir, "updates").canonicalFile
            val apk = File(path).canonicalFile
            if (apk.parentFile == updateDirectory) apk.delete()
        }
    }

    companion object {
        const val ACTION_INSTALL_STATUS = "com.luxjson.UPDATE_INSTALL_STATUS"
        const val EXTRA_APK_PATH = "apk_path"
    }
}
