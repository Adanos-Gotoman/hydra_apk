package com.example.myapplication.ui.control

internal data class UsbChoice(val device: Int, val product: Int, val number: Int, val address: Int, val interrupt: Boolean = false)

// Only the documented interface has an automatic preference. A manual selection
// must match exactly, even after detach, permission prompts or re-enumeration.
internal fun chooseUsb(ports: List<UsbChoice>, selected: UsbChoice?): UsbChoice? =
    if (selected == null) ports.singleOrNull { it.number == 7 && !it.interrupt }
    else ports.singleOrNull { it == selected }

internal enum class UsbAccess(val text: String = "") {
    WAIT, GRANTED, MISSING("USB переподключён"), DENIED("Android ответил без доступа"),
    TIMEOUT("Нет ответа Android за 45 с")
}

internal fun usbPermission(present: Boolean, granted: Boolean, answered: Boolean, elapsed: Long) = when {
    !present -> UsbAccess.MISSING
    granted -> UsbAccess.GRANTED
    answered -> UsbAccess.DENIED
    elapsed >= 45000L -> UsbAccess.TIMEOUT
    else -> UsbAccess.WAIT
}
