package com.example.myapplication

import com.example.myapplication.ui.control.FpvVideoControlViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class FpvVideoControlViewModelTest {

    private lateinit var viewModel: FpvVideoControlViewModel

    @Before
    fun setUp() {
        viewModel = FpvVideoControlViewModel()
    }

    @Test
    fun defaultUiState_hasCorrectInitialValues() {
        val state = viewModel.uiState.value

        assertEquals("VRX-1", state.selectedReceiver)
        assertEquals(listOf("VRX-1"), state.receiversList)
        assertFalse(state.isReceiverDropdownExpanded)

        assertEquals("PWR-3", state.selectedPowerPreset)
        assertEquals(listOf("PWR-1", "PWR-2", "PWR-3"), state.availablePowerPresets)

        assertEquals(0f, state.amplifierSliderPosition, 0.001f)
        assertEquals("0,0 Вт", state.amplifierWattageReadout)

        assertEquals("", state.selectedBand)
        assertEquals(0, state.selectedChannelIndex)
        assertEquals(0, state.selectedFrequency)
        assertEquals("---", state.activeChannelText)
        assertFalse(state.isFrequencyGridVisible)

        assertEquals(8, state.frequencyBands.size)
        assertTrue(state.frequencyBands.all { it.frequencies.isEmpty() })
    }

    @Test
    fun onPowerPresetSelected_updatesSelectedPowerPreset() {
        viewModel.onPowerPresetSelected("PWR-2")
        assertEquals("PWR-2", viewModel.uiState.value.selectedPowerPreset)

        viewModel.onPowerPresetSelected("PWR-1")
        assertEquals("PWR-1", viewModel.uiState.value.selectedPowerPreset)
    }

    @Test
    fun onAmplifierSliderChanged_updatesPositionAndCalculatesWattageReadout() {
        viewModel.onAmplifierSliderChanged(50f)
        assertEquals(50f, viewModel.uiState.value.amplifierSliderPosition, 0.001f)
        assertEquals("15,0 Вт", viewModel.uiState.value.amplifierWattageReadout)

        viewModel.onAmplifierSliderChanged(100f)
        assertEquals(100f, viewModel.uiState.value.amplifierSliderPosition, 0.001f)
        assertEquals("30,0 Вт", viewModel.uiState.value.amplifierWattageReadout)

        viewModel.onAmplifierSliderChanged(0f)
        assertEquals(0f, viewModel.uiState.value.amplifierSliderPosition, 0.001f)
        assertEquals("0,0 Вт", viewModel.uiState.value.amplifierWattageReadout)
    }

    @Test
    fun onReceiverDropdownToggled_updatesDropdownState() {
        viewModel.onReceiverDropdownToggled(true)
        assertTrue(viewModel.uiState.value.isReceiverDropdownExpanded)

        viewModel.onReceiverDropdownToggled(false)
        assertFalse(viewModel.uiState.value.isReceiverDropdownExpanded)
    }

    @Test
    fun onReceiverSelected_updatesReceiverAndClosesDropdown() {
        viewModel.onReceiverDropdownToggled(true)
        viewModel.onReceiverSelected("VRX-1")

        assertEquals("VRX-1", viewModel.uiState.value.selectedReceiver)
        assertFalse(viewModel.uiState.value.isReceiverDropdownExpanded)
    }

    @Test
    fun onFrequencyGridToggled_togglesVisibility() {
        assertFalse(viewModel.uiState.value.isFrequencyGridVisible)

        viewModel.onFrequencyGridToggled()
        assertTrue(viewModel.uiState.value.isFrequencyGridVisible)

        viewModel.onFrequencyGridToggled()
        assertFalse(viewModel.uiState.value.isFrequencyGridVisible)
    }

    @Test
    fun onChannelSelected_updatesBandChannelFrequencyActiveTextAndHidesGrid() {
        viewModel.onFrequencyGridToggled()
        assertTrue(viewModel.uiState.value.isFrequencyGridVisible)

        viewModel.onChannelSelected("E", 4, 5645)

        val state = viewModel.uiState.value
        assertEquals("E", state.selectedBand)
        assertEquals(4, state.selectedChannelIndex)
        assertEquals(5645, state.selectedFrequency)
        assertEquals("E4 5645", state.activeChannelText)
        assertFalse(state.isFrequencyGridVisible)
    }

    @Test
    fun wattageCalculationHelper_formatsCorrectly() {
        assertEquals("22,5 Вт", FpvVideoControlViewModel.calculateWattageReadout(75f))
        assertEquals("15,0 Вт", FpvVideoControlViewModel.calculateWattageReadout(50f))
        assertEquals("0,0 Вт", FpvVideoControlViewModel.calculateWattageReadout(0f))
        assertEquals("30,0 Вт", FpvVideoControlViewModel.calculateWattageReadout(100f))
    }
}
