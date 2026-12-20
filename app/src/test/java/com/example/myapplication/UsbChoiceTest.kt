package com.example.myapplication

import com.example.myapplication.ui.control.*
import org.junit.Assert.*
import org.junit.Test

class UsbChoiceTest {
    private val alternate = UsbChoice(3, 0x1020, 4, 0x81)
    private val standard = alternate.copy(number = 7, address = 0x83)

    @Test fun noSevenOffersManualChoice() {
        val ports = listOf(alternate)
        assertNull(chooseUsb(ports, null))
        assertEquals(alternate, chooseUsb(ports, alternate))
    }

    @Test fun neverGuessBetweenEndpointsOrReassignAnOldDevice() {
        val ports = listOf(alternate, standard)
        assertEquals(standard, chooseUsb(ports, null))
        assertNull(chooseUsb(ports + standard.copy(address = 0x82), null))
        assertNull(chooseUsb(ports, alternate.copy(device = 9)))
        assertNull(chooseUsb(emptyList(), standard))
    }

    @Test fun interruptIsManualAndSeparateFromBulk() {
        val interrupt = UsbChoice(1037, 0x1501, 0, 0x81, true)
        val bulk = UsbChoice(1085, 0x0040, 0, 0x81)
        val ports = listOf(interrupt, bulk)
        assertNull(chooseUsb(ports, null))
        assertEquals(interrupt, chooseUsb(ports, interrupt))
        assertNull(chooseUsb(ports, interrupt.copy(interrupt = false)))
        assertNull(chooseUsb(listOf(standard.copy(interrupt = true)), null))
    }

    @Test fun permissionUsesActualGrantAndDistinguishesTimeout() {
        assertEquals(UsbAccess.WAIT, usbPermission(true, false, false, 500))
        assertEquals(UsbAccess.GRANTED, usbPermission(true, true, false, 500))
        assertEquals(UsbAccess.MISSING, usbPermission(false, true, true, 500))
        assertEquals(UsbAccess.DENIED, usbPermission(true, false, true, 500))
        assertEquals(UsbAccess.TIMEOUT, usbPermission(true, false, false, 45000))
    }
}
