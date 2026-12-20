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
}
