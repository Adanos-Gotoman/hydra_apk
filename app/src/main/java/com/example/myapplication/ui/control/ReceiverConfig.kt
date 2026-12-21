package com.example.myapplication.ui.control

import android.content.Context
import android.content.res.AssetManager
import android.net.ConnectivityManager

internal data class ReceiverTable(val label: String, val bands: List<FrequencyBand>)

internal fun loadReceiverTable(assets: AssetManager, id: Int): ReceiverTable {
    val json = assets.open("receivers/vrx$id.json")
        .bufferedReader().use { org.json.JSONObject(it.readText()) }
    require(json.getInt("id") == id)
    val rows = json.getJSONArray("bands")
    val bands = List(rows.length()) { i ->
        val row = rows.getJSONObject(i)
        val f = row.getJSONArray("frequencies")
        FrequencyBand(row.getString("name"), List(f.length()) { j ->
            if (f.isNull(j)) 0 else f.getInt(j).also { require(it in 1..9999) }
        })
    }
    require(bands.isNotEmpty() && bands.all { it.frequencies.isNotEmpty() })
    return ReceiverTable(json.getString("label"), bands)
}

// Keep the original preference keys so existing controllers retain their settings.
internal class NetworkPreferences(context: Context, private val receiverCount: Int) {
    private val app = context.applicationContext
    private val prefs = app.getSharedPreferences("hydra_network", Context.MODE_PRIVATE)

    fun streams(): List<String> {
        val count = if (prefs.getBoolean("separate", false)) receiverCount else 1
        return List(count) { prefs.getString("url$it", "").orEmpty() }
    }

    fun connect() {
        ReceiverLink.manager = app.getSystemService(ConnectivityManager::class.java)
        ReceiverLink.address = prefs.getString("esp", DEFAULT_ADDRESS) ?: DEFAULT_ADDRESS
    }

    fun save(address: String, urls: List<String>) {
        val editor = prefs.edit().putString("esp", address).putBoolean("separate", urls.size > 1)
        repeat(receiverCount) { editor.putString("url$it", urls.getOrNull(it).orEmpty()) }
        editor.apply()
        ReceiverLink.address = address
    }

    private companion object {
        const val DEFAULT_ADDRESS = "192.168.4.1"
    }
}
