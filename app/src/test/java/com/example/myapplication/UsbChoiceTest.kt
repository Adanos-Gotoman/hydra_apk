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
}
