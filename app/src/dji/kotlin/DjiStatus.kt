package com.example.myapplication.ui.control

import android.app.Application
import android.content.Context
import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import dji.sdk.keyvalue.key.DJIKey
import dji.sdk.keyvalue.key.KeyTools
import dji.sdk.keyvalue.key.RemoteControllerKey
import dji.v5.common.error.IDJIError
import dji.v5.common.register.DJISDKInitEvent
import dji.v5.manager.KeyManager
import dji.v5.manager.SDKManager
import dji.v5.manager.interfaces.SDKManagerCallback

internal const val hasDjiSdk = true

class HydraDjiApplication : Application() {
    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(base)
        @Suppress("DEPRECATION")
        val key = packageManager.getApplicationInfo(packageName, PackageManager.GET_META_DATA)
            .metaData?.getString("com.dji.sdk.API_KEY")
        if (key.isNullOrBlank() || key == "HYDRA_NO_KEY") return
        try {
            com.cySdkyc.clx.Helper.install(this)
            Registration.app = this
            Registration.message = "Готов к запуску"
        } catch (e: LinkageError) {
            Registration.message = "Ошибка загрузки DJI: ${e.javaClass.simpleName}"
        } catch (e: Exception) {
            Registration.message = "Ошибка DJI: ${e.javaClass.simpleName}"
        }
    }
}

private val mainThread = Handler(Looper.getMainLooper())

private object Registration {
    var app: Application? = null
    var message by mutableStateOf("Нет DJI_APP_KEY • пересоберите с ключом")
    var busy by mutableStateOf(false)
    var ready by mutableStateOf(false)
    var initialized = false

    fun start() {
        val context = app ?: return
        if (busy || ready) return
        busy = true
        message = "Инициализация DJI…"
        runCatching {
            if (initialized) register() else SDKManager.getInstance().init(context, object : SDKManagerCallback {
                override fun onInitProcess(event: DJISDKInitEvent, totalProcess: Int) {
                    if (event == DJISDKInitEvent.INITIALIZE_COMPLETE) mainThread.post {
                        initialized = true
                        register()
                    }
                }
                override fun onRegisterSuccess() {
                    mainThread.post {
                        ready = true
                        busy = false
                        message = "SDK зарегистрирован"
                    }
                }
                override fun onRegisterFailure(error: IDJIError) {
                    mainThread.post { failed("Регистрация: ${error.errorCode()}") }
                }
                override fun onProductConnect(productId: Int) = Unit
                override fun onProductDisconnect(productId: Int) = Unit
                override fun onProductChanged(productId: Int) = Unit
                override fun onDatabaseDownloadProgress(current: Long, total: Long) = Unit
            })
        }.onFailure { failed(it.javaClass.simpleName) }
    }

    private fun register() {
        message = "Регистрация DJI…"
        runCatching { SDKManager.getInstance().registerApp() }.onFailure { failed(it.javaClass.simpleName) }
    }

    private fun failed(reason: String) {
        message = reason
        busy = false
    }
}

@Composable
internal fun DjiStatus(monitor: InputMonitor) {
    var rc by remember { mutableStateOf("пульт • ожидание") }
    if (Registration.app != null && !Registration.ready && !Registration.busy) {
        TextButton(onClick = Registration::start) { Text("Запустить") }
    }
    if (Registration.ready) {
        LifecycleResumeEffect(monitor) {
            val session = RcSession(monitor) { rc = it }
            session.begin()
            onPauseOrDispose { session.close() }
        }
    }
    Text(Registration.message + if (Registration.ready) " • $rc" else "", color = Color.White, fontSize = 12.sp)
}

private class RcSession(val monitor: InputMonitor, val status: (String) -> Unit) {
    private var active = true
    private var connected: Boolean? = null
    private var errors = 0
    private val states = mutableMapOf<String, Boolean>()

    private fun <T : Any> watch(key: DJIKey<T>, update: (T) -> Unit) {
        runCatching {
            KeyManager.getInstance().listen(key, this, true) { _, value ->
                if (value != null) mainThread.post { if (active) update(value) }
            }
        }.onFailure { errors++ }
    }

    private fun showStatus() {
        status(when (connected) {
            true -> "пульт подключён"
            false -> "нет связи с пультом"
            null -> "пульт • ожидание"
        } + if (errors > 0) " • ошибок: $errors" else "")
    }

    fun begin() {
        monitor.device = "DJI • RemoteController"
        watch(KeyTools.createKey(RemoteControllerKey.KeyConnection)) {
            connected = it
            if (!it) {
                monitor.release()
                states.clear()
            }
            showStatus()
        }
        fun axis(label: String, key: DJIKey<Int>) = watch(key) {
            if (connected != false) {
                monitor.axes[label] = AxisSample(it.toFloat(), -660f, 660f)
                monitor.count++
                monitor.motions++
            }
        }
        axis("Левый X", KeyTools.createKey(RemoteControllerKey.KeyStickLeftHorizontal))
        axis("Левый Y", KeyTools.createKey(RemoteControllerKey.KeyStickLeftVertical))
        axis("Правый X", KeyTools.createKey(RemoteControllerKey.KeyStickRightHorizontal))
        axis("Правый Y", KeyTools.createKey(RemoteControllerKey.KeyStickRightVertical))
        axis("Колесо L", KeyTools.createKey(RemoteControllerKey.KeyLeftDial))
        axis("Колесо R", KeyTools.createKey(RemoteControllerKey.KeyRightDial))

        fun button(name: String, key: DJIKey<Boolean>) = watch(key) { down ->
            if (connected != false) {
                val previous = states.put(name, down)
                if (previous != down && (down || previous != null)) {
                    monitor.record(name, name, down, 0, SystemClock.uptimeMillis(), false)
                    monitor.count++
                }
            }
        }
        button("C1", KeyTools.createKey(RemoteControllerKey.KeyCustomButton1Down))
        button("C2", KeyTools.createKey(RemoteControllerKey.KeyCustomButton2Down))
        button("C3", KeyTools.createKey(RemoteControllerKey.KeyCustomButton3Down))
        button("RTH", KeyTools.createKey(RemoteControllerKey.KeyGoHomeButtonDown))
        button("Пауза", KeyTools.createKey(RemoteControllerKey.KeyPauseButtonDown))
        button("Фото", KeyTools.createKey(RemoteControllerKey.KeyShutterButtonDown))
        button("Запись", KeyTools.createKey(RemoteControllerKey.KeyRecordButtonDown))
        showStatus()
    }

    fun close() {
        active = false
        KeyManager.getInstance().cancelListen(this)
        monitor.release()
    }
}
