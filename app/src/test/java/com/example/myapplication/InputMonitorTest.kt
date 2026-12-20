package com.example.myapplication

import com.example.myapplication.ui.control.AxisSample
import com.example.myapplication.ui.control.InputMonitor
import org.junit.Assert.*
import org.junit.Test

class InputMonitorTest {
    @Test fun axisScaleUsesDeviceRange() {
        assertEquals(0.5f, AxisSample(0f, -1f, 1f).position, 0.001f)
        assertEquals(0.25f, AxisSample(256f, 0f, 1024f).position, 0.001f)
        assertEquals(1f, AxisSample(9f, 0f, 1f).position, 0.001f)
        assertEquals(0.5f, AxisSample(0f, 0f, 0f).position, 0.001f)
    }

    @Test fun leavingTestClearsLiveValuesAndResetClearsHistory() {
        val monitor = InputMonitor()
        monitor.axes["X"] = AxisSample(1f, -1f, 1f)
        monitor.held["1"] = "A"
        monitor.history.add("A")
        monitor.count = 2
        monitor.release()
        assertTrue(monitor.axes.isEmpty() && monitor.held.isEmpty())
        assertEquals(1, monitor.history.size)
        monitor.reset()
        assertTrue(monitor.history.isEmpty())
        assertEquals(0, monitor.count)
    }

    @Test fun onlyNewPressToggles() {
        val m = InputMonitor()
        fun input(down: Boolean, repeat: Int = 0) = m.record("8:102:310", "L1", down, repeat, 123L, false)
        input(true)
        input(true, 1)
        input(true)
        assertEquals(1, m.held.size)
        input(false)
        input(false)
        assertTrue(m.held.isEmpty())
        assertTrue(m.buttons.values.single().toggled)
        assertEquals(1, m.buttons.values.single().presses)
        assertEquals(2, m.buttons.values.single().releases)
        assertEquals(5, m.history.size)
        assertTrue(m.history.first().contains("нет пары"))
        input(true)
        assertFalse(m.buttons.values.single().toggled)
        m.reset()
        assertTrue(m.buttons.isEmpty())
    }
}
