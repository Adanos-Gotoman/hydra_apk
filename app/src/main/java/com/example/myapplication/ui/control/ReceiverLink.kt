package com.example.myapplication.ui.control

import java.net.*
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.atomic.AtomicLong

internal object ReceiverLink {
    @Volatile var address: String = "192.168.4.1"
    @Volatile var manager: android.net.ConnectivityManager? = null

    @Suppress("DEPRECATION")
    private fun bindLocal(socket: DatagramSocket, host: InetAddress) {
        val cm = manager ?: return
        val net = cm.allNetworks.firstOrNull { network ->
            val caps = cm.getNetworkCapabilities(network) ?: return@firstOrNull false
            (caps.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI) ||
                caps.hasTransport(android.net.NetworkCapabilities.TRANSPORT_ETHERNET)) &&
                cm.getLinkProperties(network)?.routes?.any { !it.isDefaultRoute && it.matches(host) } == true
        }
        net?.bindSocket(socket)
    }

    fun probe(): Long? = runCatching {
        DatagramSocket().use { socket ->
            val host = InetAddress.getByName(address)
            bindLocal(socket, host)
            socket.connect(host, 5008)
            socket.soTimeout = 350
            val data = ByteBuffer.allocate(12).put("HY2?".toByteArray()).putLong(nextId()).array()
            val reply = DatagramPacket(ByteArray(13),13)
            val start = System.nanoTime()
            socket.send(DatagramPacket(data,12,host,5008))
            socket.receive(reply)
            val elapsed = System.nanoTime() - start
            data[3] = '!'.code.toByte()
            require(reply.length == 12 && reply.data.copyOf(12).contentEquals(data))
            (elapsed / 1_000_000).coerceAtLeast(1)
        }
    }.getOrNull()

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
            bindLocal(socket, host)
            socket.connect(host, port)
            socket.soTimeout = 250
            socket.send(DatagramPacket(data, 16, host, port))
            val ack = DatagramPacket(ByteArray(17), 17)
            socket.receive(ack)
            ack.length == 16 && ack.data.copyOf(16).contentEquals(data)
        }
    }.getOrDefault(false)
}
