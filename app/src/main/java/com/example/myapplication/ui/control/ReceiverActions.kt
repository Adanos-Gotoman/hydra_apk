package com.example.myapplication.ui.control

/** Only explicit gestures can dispatch a command. Zero MHz means route only. */
internal class ReceiverActions(
    private val model: FpvVideoControlViewModel,
    private val send: (receiver: String, mhz: Int) -> Unit,
) {
    fun select(receiver: String, sharedVideo: Boolean) {
        if (receiver !in model.uiState.value.receiversList) return
        model.onReceiverSelected(receiver)
        if (sharedVideo) send(receiver, 0)
    }

    fun channel(receiver: String, band: String, channel: Int, mhz: Int) {
        if (receiver != model.uiState.value.selectedReceiver) return
        if (model.onChannelSelected(band, channel, mhz)) send(receiver, mhz)
    }

    fun manual(receiver: String, mhz: Int) {
        if (receiver != model.uiState.value.selectedReceiver) return
        if (model.manual(mhz)) send(receiver, mhz)
    }
}
