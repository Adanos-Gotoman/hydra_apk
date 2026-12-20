package com.example.myapplication.ui.control

// RM510 physical-status field layout: https://github.com/Axel9813/rc-monitor#payload-format-reference
internal data class RcFrame(val axes: List<Int>, val keys: Int, val mode: Int, val wheelDelta: Int) {
    companion object {
        val labels = listOf("Левый X", "Левый Y", "Правый X", "Правый Y", "Колесо L", "Колесо R")
        val keyBits = mapOf(4 to "Пауза", 5 to "RTH", 6 to "Фото", 8 to "Запись",
            11 to "5D →", 12 to "5D ↑", 13 to "5D ↓", 14 to "5D ←", 15 to "5D •",
            18 to "C1", 19 to "C2", 20 to "C3")
    }

    fun show(m: InputMonitor, time: Long) {
        m.count++
        m.motions++
        m.device = "RM510B • режим $mode • ΔR $wheelDelta"
        axes.forEachIndexed { index, value ->
            m.axes[labels[index]] = AxisSample(value.toFloat(), -660f, 660f)
        }
        for ((bit, name) in keyBits) {
            val down = (keys and (1 shl bit)) != 0
            if (down != (name in m.held)) m.record(name, name, down, 0, time, false)
        }
    }
}

// Bounded rolling window. A bad length or checksum never consumes the following frame.
internal class RcDecoder {
    private val ring = IntArray(30)
    private var head = 0
    private var size = 0
    private fun byte(index: Int) = ring[(head + index) % ring.size]
    private fun word(index: Int) = byte(index) or (byte(index + 1) shl 8)

    private fun checksum(length: Int, seed: Int, poly: Int): Int {
        var crc = seed
        for (i in 0 until length) {
            crc = crc xor byte(i)
            repeat(8) { crc = (crc ushr 1) xor (if (crc and 1 != 0) poly else 0) }
        }
        return crc
    }

    fun feed(data: ByteArray, length: Int, emit: (RcFrame) -> Unit) {
        require(length in 0..data.size)
        for (i in 0 until length) {
            ring[head] = data[i].toInt() and 255
            head = (head + 1) % ring.size
            if (size < ring.size) size++
            if (size < ring.size || byte(0) != 0x55 || word(1) != 0x041e ||
                byte(9) != 6 || byte(10) != 5 || byte(8) and 7 != 0) continue
            if (checksum(3, 0x77, 0x8c) != byte(3) || checksum(28, 0x3692, 0x8408) != word(28)) continue
            val axes = listOf(22, 20, 16, 18, 24, 26).map { word(it) - 1024 }
            val delta = (byte(15) ushr 1) and 31
            emit(RcFrame(axes, word(11) or (byte(13) shl 16), byte(13) and 3,
                if (byte(15) and 64 != 0) -delta else delta))
            size = 0
        }
    }
}
