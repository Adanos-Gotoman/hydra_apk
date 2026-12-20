package com.example.myapplication.ui.control

import java.net.URI

internal data class NetworkSettings(val urls: List<String>, val error: String? = null)

internal fun validateNetwork(address: String, streams: List<String>): NetworkSettings {
    val parts = address.split('.')
    if (parts.size != 4 || parts.any { part ->
            part.length !in 1..3 || part.any { it !in '0'..'9' } || part.toInt() > 255
        }) {
        return NetworkSettings(streams, "Укажите IPv4 платы ESP32, например 192.168.4.1")
    }
    val urls = streams.map { it.trim() }
    val count = urls.count { it.isNotEmpty() }
    // One empty slot keeps receiver switching on the ESP32 with no player running.
    if (count == 0) return NetworkSettings(listOf(""))
    for ((index, url) in urls.withIndex()) {
        if (url.isEmpty()) continue
        val uri = runCatching { URI(url) }.getOrNull()
        if (uri == null || uri.scheme != "rtsp" || uri.host.isNullOrBlank() ||
            uri.userInfo != null || uri.query != null || uri.fragment != null) {
            return NetworkSettings(urls, "Проверьте RTSP №${index + 1}. Нужен адрес rtsp:// без логина, пароля и параметров.")
        }
    }
    if (urls.size > 1 && count < 2) {
        return NetworkSettings(urls, "Укажите минимум два потока или отключите отдельные потоки.")
    }
    return NetworkSettings(urls)
}
