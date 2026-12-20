package com.example.myapplication.ui.control

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Locale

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

    fun onReceiverSelected(receiver: String) {
        _uiState.update { currentState ->
            currentState.copy(
                selectedReceiver = receiver,
                isReceiverDropdownExpanded = false,
            )
        }
    }

    fun onFrequencyGridToggled() {
        _uiState.update { currentState ->
            currentState.copy(isFrequencyGridVisible = !currentState.isFrequencyGridVisible)
        }
    }

    fun onChannelSelected(band: String, channelIndex: Int, frequency: Int) {
        _uiState.update { currentState ->
            currentState.copy(
                selectedBand = band,
                selectedChannelIndex = channelIndex,
                selectedFrequency = frequency,
                activeChannelText = "$band$channelIndex $frequency",
                isFrequencyGridVisible = false,
            )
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
