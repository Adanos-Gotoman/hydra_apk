// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.google.devtools.ksp) apply false
    alias(libs.plugins.jetbrains.kotlin.plugin.serialization) apply false
}
apply(from = "firmware/hydra.gradle.kts")

val rcPython = file("firmware/.venv/" + if (System.getProperty("os.name").startsWith("Windows")) "Scripts/python.exe" else "bin/python")
val rcSerial = providers.gradleProperty("rcSerial").orNull
for (taskName in listOf("rcDebug", "rcLive", "rcAxes")) {
    tasks.register<Exec>(taskName) {
        group = "hydra"
        description = if (taskName == "rcLive") "Stream HYDRA_RC via ADB" else "Collect a local RC diagnostic report"
        workingDir(rootDir)
        if (rcPython.isFile) executable(rcPython.absolutePath)
        else if (System.getProperty("os.name").startsWith("Windows")) commandLine("py", "-3")
        else executable("python3")
        args("-u", "tools/rc_debug.py")
        if (rcSerial != null) args("--serial", rcSerial)
        if (taskName == "rcLive") args("--live")
        if (taskName == "rcAxes") args("--axes")
    }
}
