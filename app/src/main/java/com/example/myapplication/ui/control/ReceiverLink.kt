package com.example.myapplication.ui.control

import java.net.*
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.atomic.AtomicLong

internal object ReceiverLink {
    @Volatile var address: String = "192.168.50.2"
    private val clock = AtomicLong()
    fun nextId(): Long = clock.updateAndGet { maxOf(it + 1, System.currentTimeMillis()) }

    fun packet(id: Int, mhz: Int, seq: Long): ByteArray {
        require(id in 1..3 && mhz in 0..9999)
        val data = ByteBuffer.allocate(16).order(ByteOrder.LITTLE_ENDIAN)
            .put(if (mhz == 0) "HY2S".toByteArray() else "HY2F".toByteArray())
            .put(id.toByte()).putShort(mhz.toShort()).putLong(seq).array()
        var crc = 0
        for (i in 0..14) {
            crc = crc xor (data[i].toInt() and 255)
            repeat(8) {
                crc = ((crc shl 1) xor (if ((crc and 128) != 0) 213 else 0)) and 255
            }
        }
        data[15] = crc.toByte()
        return data
    }

    fun send(id: Int, mhz: Int, seq: Long): Boolean = runCatching {
        val data = packet(id, mhz, seq)
        DatagramSocket().use { socket ->
            val host = InetAddress.getByName(address)
            val port = if (mhz == 0) 5006 else 5007
            socket.connect(host, port)
            socket.soTimeout = 250
            socket.send(DatagramPacket(data, 16, host, port))
            val ack = DatagramPacket(ByteArray(17), 17)
            socket.receive(ack)
            ack.length == 16 && ack.data.copyOf(16).contentEquals(data)
        }
    }.getOrDefault(false)
}
