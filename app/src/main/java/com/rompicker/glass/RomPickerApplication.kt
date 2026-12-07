package com.rompicker.glass

import android.app.Application
import android.os.Build
import android.util.Log
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Keeps a small crash report in the app's private storage. If the app ever closes
 * unexpectedly, this file helps identify the exact cause instead of failing silently.
 */
class RomPickerApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        val previous = Thread.getDefaultUncaughtExceptionHandler()

        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                val whenText = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
                    .format(Date())
                val report = buildString {
                    appendLine("Android Custom ROM Picker · reporte de cierre")
                    appendLine("Fecha: $whenText")
                    appendLine("Hilo: ${thread.name}")
                    appendLine(
                        "Dispositivo: ${Build.MANUFACTURER} ${Build.MODEL} · " +
                            "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"
                    )
                    appendLine("Versión: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
                    appendLine()
                    append(Log.getStackTraceString(throwable))
                }
                File(filesDir, "last_crash.txt").writeText(report)
                Log.e("RomPicker", report)
            }
            previous?.uncaughtException(thread, throwable)
        }
    }
}
