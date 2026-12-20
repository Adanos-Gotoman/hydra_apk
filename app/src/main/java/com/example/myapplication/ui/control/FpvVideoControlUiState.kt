package com.example.myapplication.ui.control

data class FrequencyBand(
    val name: String,
    val frequencies: List<Int> = emptyList(),
)

data class FpvVideoControlUiState(
    val selectedReceiver: String = "VRX-1",
    val receiverNames: Map<String, String> = mapOf(
        "VRX-1" to "Сова 1.2", "VRX-2" to "Сова 3.3", "VRX-3" to "Сова 5.8",
    ),
    val routeStatus: String = "Выход не проверен",
    val tuneStatus: String = "",
    val receiversList: List<String> = listOf("VRX-1", "VRX-2", "VRX-3"),
    val isReceiverDropdownExpanded: Boolean = false,
    val selectedPowerPreset: String = "PWR-3",
    val availablePowerPresets: List<String> = listOf("PWR-1", "PWR-2", "PWR-3"),
    val amplifierSliderPosition: Float = 0f,
    val amplifierWattageReadout: String = "0,0 Вт",
    val selectedBand: String = "",
    val selectedChannelIndex: Int = 0,
    val selectedFrequency: Int = 0,
    val activeChannelText: String = "---",
    val isFrequencyGridVisible: Boolean = false,
    val frequencyBands: List<FrequencyBand> = DEFAULT_EMPTY_BANDS,
) {
    fun receiverName(id: String) = receiverNames[id] ?: id

    companion object {
        val DEFAULT_EMPTY_BANDS: List<FrequencyBand> = listOf(
            FrequencyBand("A"),
            FrequencyBand("B"),
            FrequencyBand("E"),
            FrequencyBand("F"),
            FrequencyBand("X"),
            FrequencyBand("U"),
            FrequencyBand("O"),
            FrequencyBand("R"),
        )
    }
}

// Keep tuning limits separate from the preset grids.
internal fun tuningRange(receiver: String): IntRange =
    if (receiver == "VRX-1") 1000..1450 else 1..9999
