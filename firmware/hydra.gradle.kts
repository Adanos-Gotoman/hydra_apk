val hydraDir = rootProject.file("firmware")
val hydraPio = hydraDir.resolve(if (System.getProperty("os.name").startsWith("Windows")) ".venv/Scripts/pio.exe" else ".venv/bin/pio")
val board = providers.gradleProperty("espBoard").orElse("s3mini").get()
val port = providers.gradleProperty("espPort").orNull
for (name in listOf("espBuild","espUpload","espMonitor")) {
    tasks.register<org.gradle.api.tasks.Exec>(name) {
        group = "hydra"
        workingDir(hydraDir)
        executable(hydraPio.absolutePath)
        when(name) {
            "espBuild" -> args("run", "-e", board)
            "espUpload" -> {
                args("run", "-e", board, "-t", "upload")
                if(port != null) args("--upload-port", port)
            }
            else -> {
                val python = if (System.getProperty("os.name").startsWith("Windows")) "python.exe" else "python"
                executable(hydraPio.resolveSibling(python).absolutePath)
                args("-u", "tools/monitor.py")
                if (port != null) args(port)
            }
        }
    }
}
