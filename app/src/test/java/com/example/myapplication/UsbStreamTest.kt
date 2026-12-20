package com.example.myapplication

import com.example.myapplication.ui.control.RcDecoder
import org.junit.Assert.*
import org.junit.Test

class UsbStreamTest {
    @Test fun countValidPacketsWithoutReportingUnknownLayoutsAsAxes() {
        val bytes = "550d043306020100000605409c550d043306020100000608a547".chunked(2).map { it.toInt(16).toByte() }.toByteArray()
        val decoder = RcDecoder()
        repeat(100) {
            decoder.feed(bytes, bytes.size) { fail("unexpected axes") }
        }
        assertEquals(200L, decoder.packets)
        assertEquals(100L, decoder.rcPackets)
    }
}
