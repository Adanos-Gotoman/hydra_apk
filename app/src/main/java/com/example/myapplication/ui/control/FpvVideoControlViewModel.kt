package com.example.myapplication.ui.control

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Locale
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class FpvVideoControlViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(FpvVideoControlUiState())
    val uiState: StateFlow<FpvVideoControlUiState> = _uiState.asStateFlow()

    fun onPowerPresetSelected(preset: String) {
        _uiState.update { currentState ->
            currentState.copy(selectedPowerPreset = preset)
        }
    }

    fun onAmplifierSliderChanged(value: Float) {
        val clampedValue = value.coerceIn(0f, 100f)
        _uiState.update { currentState ->
            currentState.copy(
                amplifierSliderPosition = clampedValue,
                amplifierWattageReadout = calculateWattageReadout(clampedValue),
            )
        }
    }

    fun onReceiverDropdownToggled(expanded: Boolean) {
        _uiState.update { currentState ->
            currentState.copy(isReceiverDropdownExpanded = expanded)
        }
    }

    private data class Tuning(val band: String = "", val ch: Int = 0, val mhz: Int = 0) {
        val label get() = when {
            mhz == 0 -> "---"
            else -> "$band$ch $mhz"
        }
    }
    private val tuning = mutableMapOf<String, Tuning>()
    private val tables = mutableMapOf<String, List<FrequencyBand>>()
    private val status = mutableMapOf<String, String>()
    private val latest = LongArray(4)

    fun setTable(receiver: String, bands: List<FrequencyBand>, label: String) {
        tables[receiver] = bands
        _uiState.update { state ->
            state.copy(
                receiverNames = state.receiverNames + (receiver to label),
                frequencyBands = if (receiver == state.selectedReceiver) bands else state.frequencyBands,
            )
        }
    }

    fun onReceiverSelected(receiver: String) {
        if (receiver !in _uiState.value.receiversList) return
        val t = tuning[receiver] ?: Tuning()
        _uiState.update { it.copy(
            selectedReceiver = receiver, isReceiverDropdownExpanded = false,
            isFrequencyGridVisible = false, frequencyBands = tables[receiver].orEmpty(),
            selectedBand = t.band, selectedFrequency = t.mhz, selectedChannelIndex = t.ch,
            activeChannelText = t.label, tuneStatus = status[receiver].orEmpty(),
            routeStatus = "Выход не проверен"
        ) }
    }

    fun onFrequencyGridToggled() {
        _uiState.update { it.copy(isFrequencyGridVisible = !it.isFrequencyGridVisible) }
    }

    fun onChannelSelected(band: String, channelIndex: Int, frequency: Int): Boolean {
        val row = _uiState.value.frequencyBands.firstOrNull { it.name == band } ?: return false
        if (frequency <= 0 || row.frequencies.getOrNull(channelIndex - 1) != frequency) return false
        val t = Tuning(band, channelIndex, frequency)
        tuning[_uiState.value.selectedReceiver] = t
        _uiState.update { it.copy(selectedBand = band, selectedChannelIndex = channelIndex,
            selectedFrequency = frequency, activeChannelText = t.label, isFrequencyGridVisible = false) }
        return true
    }

    fun manual(mhz: Int): Boolean {
        val state = _uiState.value
        if (!state.frequencyBands.hasPreset(mhz)) return false
        val band = state.frequencyBands.firstOrNull { it.name == state.selectedBand && mhz in it.frequencies }
            ?: state.frequencyBands.first { mhz in it.frequencies }
        return onChannelSelected(band.name, band.frequencies.indexOf(mhz) + 1, mhz)
    }

    // Only explicit user actions send packets. Selection never tunes a receiver.
    fun transmit(receiver: String, mhz: Int) {
        val id = _uiState.value.receiversList.indexOf(receiver) + 1
        if (id == 0 || receiver != _uiState.value.selectedReceiver) return
        if (mhz != 0 && !tables[receiver].orEmpty().hasPreset(mhz)) return
        val lane = if (mhz == 0) 0 else id
        val seq = ReceiverLink.nextId()
        latest[lane] = seq
        fun display(message: String) {
            if (lane == 0) _uiState.update { it.copy(routeStatus = message) }
            else {
                status[receiver] = message
                if (_uiState.value.selectedReceiver == receiver)
                    _uiState.update { it.copy(tuneStatus = message) }
            }
        }
        display(if (lane == 0) "Выбор…" else "Частота…")
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) { ReceiverLink.send(id, mhz, seq) }
            if (latest[lane] == seq) display(when {
                lane == 0 -> if (ok) "GPIO ${_uiState.value.receiverName(receiver)}" else "Выход не подтверждён"
                ok -> "Запрос принят ESP"
                else -> "Нет ответа по частоте"
            })
        }
    }

    companion object {
        fun calculateWattageReadout(sliderValue: Float): String {
            val watts = (sliderValue.coerceIn(0f, 100f)) * 0.3f
            val formatted = String.format(Locale.US, "%.1f", watts).replace('.', ',')
            return "$formatted Вт"
        }
    }
}
