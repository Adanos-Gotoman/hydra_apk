package com.example.myapplication.ui.control

internal data class UsbChoice(val device: Int, val product: Int, val number: Int, val address: Int)

// Only the documented interface has an automatic preference. A manual selection
// must match exactly, even after detach, permission prompts or re-enumeration.
internal fun chooseUsb(ports: List<UsbChoice>, selected: UsbChoice?): UsbChoice? =
    if (selected == null) ports.singleOrNull { it.number == 7 }
    else ports.singleOrNull { it == selected }
