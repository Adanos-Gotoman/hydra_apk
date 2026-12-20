package com.example.myapplication.ui.control

import android.content.Context
import android.content.pm.ApplicationInfo
import android.util.Log
import java.io.File
import java.util.concurrent.Executors

/** Debug builds only. Callers pass fixed labels, numeric counters and USB descriptors. */
internal object RcTrace {
    private val worker = Executors.newSingleThreadExecutor()
    fun write(context: Context, event: String) {
        if (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE == 0) return
        val app = context.applicationContext
        val row = "HYDRA_RC ${System.currentTimeMillis()} $event\n"
        Log.i("HYDRA_RC", event)
        worker.execute {
            try {
                val file = File(app.noBackupFilesDir, "hydra-rc.log")
                if (file.length() >= 65536L) {
                    file.writeText(file.readLines().takeLast(120).joinToString("\n", postfix = "\n"))
                }
                file.appendText(row)
            } catch (e: java.io.IOException) {
                Log.w("HYDRA_RC", "Log write failed: ${e.javaClass.simpleName}")
            }
        }
    }
}
