package com.example.myapplication

import com.example.myapplication.ui.control.validateNetwork
import org.junit.Assert.*
import org.junit.Test

class NetworkSettingsTest {
    private val ip = "192.168.4.1"
    private val url = "rtsp://192.168.4.2:554/live"

    @Test fun emptyVideoUsesOneSlot() {
        for (fields in listOf(listOf(""), listOf("", " ", ""))) {
            val settings = validateNetwork(ip, fields)
            assertNull(settings.error)
            assertEquals(listOf(""), settings.urls)
        }
    }

    @Test fun invalidInputBlocksSave() {
        assertNotNull(validateNetwork("", listOf("")).error)
        assertNotNull(validateNetwork("192.168.4.256", listOf("")).error)
        assertNotNull(validateNetwork(ip, listOf("http://example.org")).error)
        assertNotNull(validateNetwork(ip, listOf(url, "", "")).error)
    }

    @Test fun configuredStreamsKeepTheirPositions() {
        assertNull(validateNetwork(ip, listOf(url)).error)
        val streams = listOf(url, "", "rtsp://192.168.4.3/live")
        val settings = validateNetwork(ip, streams)
        assertNull(settings.error)
        assertEquals(streams, settings.urls)
    }
}
