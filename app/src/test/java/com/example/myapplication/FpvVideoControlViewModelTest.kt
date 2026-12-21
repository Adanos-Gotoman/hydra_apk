package com.example.myapplication

import com.example.myapplication.ui.control.FpvVideoControlViewModel
import com.example.myapplication.ui.control.FrequencyBand
import com.example.myapplication.ui.control.ReceiverActions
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
        assertEquals(listOf("VRX-1", "VRX-2", "VRX-3"), state.receiversList)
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
        viewModel.onReceiverSelected("VRX-3")
        viewModel.onFrequencyGridToggled()
        assertTrue(viewModel.uiState.value.isFrequencyGridVisible)

        viewModel.setTable("VRX-3", listOf(FrequencyBand("E", listOf(5705,5685,5665,5645))), "Сова 5.8")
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

    @Test
    fun independentTuningAndDuplicateChannels() {
        viewModel.setTable("VRX-1", listOf(
            com.example.myapplication.ui.control.FrequencyBand("A", listOf(1120,1160,1200,1240,1280,1320,1360,1258))
        ), "1.2")
        viewModel.manual(1258)
        assertEquals("A8 1258", viewModel.uiState.value.activeChannelText)
        viewModel.onReceiverSelected("VRX-3")
        viewModel.setTable("VRX-3", listOf(
            com.example.myapplication.ui.control.FrequencyBand("F", listOf(5740,5760,5780,5800,5820,5840,5860,5880)),
            com.example.myapplication.ui.control.FrequencyBand("R", listOf(5658,5695,5732,5769,5806,5843,5880,5917))
        ), "Сова 5.8")
        viewModel.manual(5880)
        assertEquals("F8 5880", viewModel.uiState.value.activeChannelText)
        viewModel.manual(5695)
        viewModel.manual(5880)
        assertEquals("R7 5880", viewModel.uiState.value.activeChannelText)
        viewModel.onReceiverSelected("VRX-2")
        assertEquals("---", viewModel.uiState.value.activeChannelText)
        viewModel.onReceiverSelected("VRX-1")
        assertEquals("A8 1258", viewModel.uiState.value.activeChannelText)
        viewModel.manual(1259)
        assertEquals("A8 1258", viewModel.uiState.value.activeChannelText)
        viewModel.manual(4850)
        assertEquals("A8 1258", viewModel.uiState.value.activeChannelText)
        viewModel.manual(0)
        assertEquals("A8 1258", viewModel.uiState.value.activeChannelText)
        viewModel.onReceiverSelected("VRX-3")
        assertEquals("R7 5880", viewModel.uiState.value.activeChannelText)
    }

    @Test
    fun receiverListUsesDisplayNamesWithoutSelectingAFrequency() {
        val initial = viewModel.uiState.value
        assertEquals(listOf("Сова 1.2", "Сова 3.3", "Сова 5.8"),
            initial.receiversList.map(initial::receiverName))
        viewModel.onFrequencyGridToggled()
        viewModel.onReceiverSelected("VRX-3")
        val state = viewModel.uiState.value
        assertFalse(state.isFrequencyGridVisible)
        assertEquals(0, state.selectedFrequency)
        assertEquals("---", state.activeChannelText)
        assertEquals("Сова 5.8", state.receiverName(state.selectedReceiver))
    }

    @Test
    fun onlyExactCellsOfSelectedReceiverCanBeTuned() {
        val rows = listOf(
            listOf(1120,1160,1200,1240,1280,1320,1360,1258),
            listOf(3320,3345,3370,3395,3420,3445,3470,3495),
            listOf(5865,5845,5825,5805,5785,5765,5745,5725)
        )
        rows.forEachIndexed { index, cells ->
            val id = "VRX-${index + 1}"
            viewModel.setTable(id, listOf(FrequencyBand("A", cells)), id)
            viewModel.onReceiverSelected(id)
            viewModel.manual(cells.last())
            assertEquals("A8 ${cells.last()}", viewModel.uiState.value.activeChannelText)
            viewModel.onFrequencyGridToggled()
            val before = viewModel.uiState.value
            for (invalid in listOf(cells.first()+1, cells.last()-1, rows[(index+1)%3].first())) {
                viewModel.manual(invalid)
                viewModel.onChannelSelected("A", 1, invalid)
                viewModel.transmit(id, invalid)
                assertEquals(before, viewModel.uiState.value)
            }
        }
    }

    @Test
    fun selectingReceiverNeverReplaysPreviousFrequency() {
        val sent = mutableListOf<Pair<String, Int>>()
        val actions = ReceiverActions(viewModel) { id, mhz -> sent.add(id to mhz) }
        viewModel.setTable("VRX-1", listOf(FrequencyBand("A", listOf(1120))), "Сова 1.2")
        actions.manual("VRX-1", 1120)
        actions.select("VRX-2", sharedVideo = false)
        actions.select("VRX-1", sharedVideo = true)
        assertEquals(listOf("VRX-1" to 1120, "VRX-1" to 0), sent)
        assertEquals("A1 1120", viewModel.uiState.value.activeChannelText)
    }

    @Test
    fun onlySendMatchingCellsFromCurrentReceiver() {
        val sent = mutableListOf<Pair<String, Int>>()
        val actions = ReceiverActions(viewModel) { id, mhz -> sent.add(id to mhz) }
        viewModel.setTable("VRX-1", listOf(FrequencyBand("A", listOf(1120, 1160))), "Сова 1.2")
        actions.channel("VRX-1", "A", 2, 1120)
        actions.channel("VRX-1", "B", 1, 1120)
        actions.manual("VRX-1", 1121)
        actions.manual("VRX-2", 1120)
        actions.channel("VRX-2", "A", 1, 1120)
        actions.select("VRX-4", sharedVideo = true)
        assertTrue(sent.isEmpty())
        actions.channel("VRX-1", "A", 2, 1160)
        assertEquals(listOf("VRX-1" to 1160), sent)
    }
}
