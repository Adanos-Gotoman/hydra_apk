package com.example.myapplication

import com.example.myapplication.ui.control.InputMonitor
import com.example.myapplication.ui.control.RcDecoder
import com.example.myapplication.ui.control.RcFrame
import org.junit.Assert.*
import org.junit.Test

class RcDecoderTest {
    private val packet = "551e048a0602010000060510800600460004010400030005000400042dea"
        .chunked(2).map { it.toInt(16).toByte() }.toByteArray()

    @Test fun splitAtEveryBoundary() {
        for (split in 0..packet.size) {
            val decoder = RcDecoder()
            val out = mutableListOf<RcFrame>()
            decoder.feed(packet, split) { out.add(it) }
            decoder.feed(packet.copyOfRange(split, packet.size), packet.size - split) { out.add(it) }
            val frame = out.single()
            assertEquals(listOf(256, -256, 0, 1, 0, 0), frame.axes)
            assertEquals(2, frame.mode)
            assertEquals(-3, frame.wheelDelta)
        }
    }

    @Test fun rejectDamageAndRecover() {
        val bad = packet.copyOf().apply { this[16] = 100 }
        val header = packet.copyOf().apply { this[3] = 0 }
        val data = byteArrayOf(85, 30, 4) + bad + header + packet + packet
        val monitor = InputMonitor()
        RcDecoder().feed(data, data.size) { it.show(monitor, 10L) }
        assertEquals(2, monitor.motions)
        assertEquals(setOf("Пауза", "5D •", "C1"), monitor.held.keys.toSet())
        assertEquals(3, monitor.history.size)
        RcFrame(List(6) { 0 }, 0, 0, 0).show(monitor, 20L)
        assertTrue(monitor.held.isEmpty())
        assertEquals(6, monitor.history.size)
    }
}
