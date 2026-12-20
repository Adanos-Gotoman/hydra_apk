# Project Plan

FPV drone video control UI layout in landscape orientation with clean dark gray background viewport (video stream placeholder, no OSD/HUD/mountains/crosshair). Interactive bottom controls with dark tactical theme and red neon borders: 1) Video Power panel with preset buttons 'PWR-1', 'PWR-2', 'PWR-3'; 2) Power amplifier panel titled 'ПРД-1 400-600 · 30 Вт' with '22,5 Вт' readout and 0-100% slider; 3) Video Channel panel containing receiver selection dropdown defaulting to 'Видеоприемник 1' (3 receivers total) and channel selection button (e.g. 'R2 5695'); 4) Collapsible FPV Frequency Grid Matrix overlay (CH1-CH8 across bands A, B, E, F, R, U) toggling on/off when pressing the channel button. All buttons have dummy functions.

## Project Brief

# FPV Drone Video Control App - Project Brief

## Features
1. **Landscape Video Viewport Canvas**: A clean, dark gray solid background surface serving as a video stream canvas placeholder in landscape orientation, free from HUD/OSD graphics or extraneous elements.
2. **Video Power Preset Control**: Interactive tactical panel featuring preset buttons (`PWR-1`, `PWR-2`, `PWR-3`) for quick power output configuration.
3. **Power Amplifier Adjustment**: Transmitter control titled `ПРД-1 400-600 · 30 Вт` featuring a `22,5 Вт` readout and an interactive 0–100% slider.
4. **Video Receiver Dropdown & Channel Selector**: Dropdown menu offering 3 receiver choices (`Видеоприемник 1`, `Видеоприемник 2`, `Видеоприемник 3`) alongside an active channel display button (e.g. `R2 5695`).
5. **Collapsible Frequency Grid Matrix Overlay**: Interactive frequency overlay displaying channels CH1–CH8 across bands A, B, E, F, R, and U, toggled on/off by pressing the channel button.

## High-Level Tech Stack
- **Language**: Kotlin
- **UI Framework**: Jetpack Compose (Material 3)
- **Navigation & Layout Strategy**: Jetpack Navigation 3 (state-driven) & Compose Material Adaptive Library
- **State Management & Concurrency**: Android ViewModel, StateFlow, Kotlin Coroutines
- **Styling**: Custom Dark Tactical Design System with Red Neon Borders

## Implementation Steps
**Total Duration:** 9m 24s

### Task_1_Setup_Theme_And_Orientation: Configure activity for forced landscape orientation and implement dark tactical theme with red neon borders and dark backgrounds.
- **Status:** COMPLETED
- **Updates:** Configured landscape orientation in AndroidManifest.xml and MainActivity. Created Dark Tactical Compose Theme with red neon accents, translucent dark panels, dark gray canvas background, and custom modifiers. Build assembleDebug verified.
- **Acceptance Criteria:**
  - Activity configured for forced landscape orientation in AndroidManifest.xml or Activity
  - Dark tactical Compose theme created with dark canvas background and red neon styling
  - Project builds successfully
- **Duration:** 3m 38s

### Task_2_Build_State_And_ViewModel: Implement UI state data models and ViewModel with StateFlow for video receiver selection, power presets, power amplifier slider, active channel selection, and frequency grid matrix overlay.
- **Status:** COMPLETED
- **Updates:** Implemented FpvVideoControlUiState and FpvVideoControlViewModel with StateFlow managing video power presets, power amplifier slider with readout, receiver dropdown state, active channel selection, and frequency grid matrix toggle. Added unit tests that passed successfully. Build assembleDebug clean.
- **Acceptance Criteria:**
  - ViewModel manages UI state for receiver selection (Видеоприемник 1, 2, 3), power presets (PWR-1, PWR-2, PWR-3), power amplifier slider (ПРД-1 400-600 · 30 Вт), active channel (e.g., R2 5695), and matrix overlay visibility
  - State updates reactively upon user interactions
  - Project builds successfully
- **Duration:** 2m 12s

### Task_3_Implement_Tactical_UI_Components_And_Overlay: Build Jetpack Compose interface with dark gray video viewport canvas, tactical control panels, power presets, power amplifier slider with readout, receiver dropdown, channel display button, and collapsible frequency matrix grid overlay (CH1-CH8 across bands A, B, E, F, R, U).
- **Status:** COMPLETED
- **Updates:** Implemented FpvVideoControlScreen with dark gray video canvas, bottom control panels (Video Power preset buttons PWR-1, PWR-2, PWR-3, Power Amplifier slider ПРД-1 400-600 · 30 Вт with readout, Video Receiver dropdown for 3 receivers, and Channel Button R2 5695), and collapsible FPV Frequency Matrix Grid overlay for CH1-CH8 across bands A, B, E, F, R, U. Connected to ViewModel. Build assembleDebug and unit tests verified cleanly.
- **Acceptance Criteria:**
  - Landscape UI with solid dark gray video viewport canvas background
  - Tactical control panels styled with red neon borders
  - PWR-1, PWR-2, PWR-3 preset buttons and interactive power amplifier slider with readout (ПРД-1 400-600 · 30 Вт, 22,5 Вт)
  - Video receiver dropdown (Видеоприемник 1, 2, 3) and channel button displaying active channel (e.g., R2 5695)
  - Pressing channel button toggles frequency grid matrix overlay displaying channels CH1-CH8 across bands A, B, E, F, R, U
  - Selecting a channel from matrix updates active channel
  - Project builds successfully
- **Duration:** 3m 34s

### Task_4_Run_And_Verify: Run and verify the FPV Drone Video Control app. Verify application stability (no crashes), confirm alignment with user requirements, and report critical UI issues.
- **Status:** IN_PROGRESS
- **Acceptance Criteria:**
  - build pass
  - app does not crash
  - make sure all existing tests pass
  - FPV Drone Video Control UI operates seamlessly in forced landscape orientation with tactical dark styling and red neon borders
- **StartTime:** 2026-11-06 01:06:47 MSK

