package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.game.data.LocalizedStrings
import com.example.game.ui.GameScreen
import com.example.game.ui.GameViewModel
import com.example.game.ui.screens.GameplayScreen
import com.example.game.ui.screens.GarageScreen
import com.example.game.ui.screens.GraphicsSettingsScreen
import com.example.game.ui.screens.MissionsScreen
import com.example.game.ui.screens.TitleScreen
import com.example.ui.theme.ViceHorizonTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: GameViewModel = viewModel()
            val prefs by vm.preferences.collectAsStateWithLifecycle()
            val hud by vm.hudState.collectAsStateWithLifecycle()
            val screen by vm.currentScreen.collectAsStateWithLifecycle()
            val isPaused by vm.isPaused.collectAsStateWithLifecycle()
            val radioIdx by vm.radioIndex.collectAsStateWithLifecycle()
            val unlockedIds by vm.unlockedVehicleIds.collectAsStateWithLifecycle()
            val selectedVehicleId by vm.selectedVehicleId.collectAsStateWithLifecycle()

            val strings = LocalizedStrings.get(prefs.isPersian)
            val layoutDir = if (prefs.isPersian) LayoutDirection.Rtl else LayoutDirection.Ltr

            ViceHorizonTheme(isPersian = prefs.isPersian) {
                CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
                    when (screen) {
                        GameScreen.TITLE -> {
                            TitleScreen(
                                strings = strings,
                                isPersian = prefs.isPersian,
                                cash = hud.cash,
                                graphicsQuality = prefs.graphicsQuality,
                                onPlayClick = { vm.enterWorld() },
                                onGarageClick = { vm.openModal(GameScreen.GARAGE, fromGameplay = false) },
                                onMissionsClick = { vm.openModal(GameScreen.MISSIONS, fromGameplay = false) },
                                onSettingsClick = { vm.openModal(GameScreen.SETTINGS, fromGameplay = false) },
                                onToggleLanguage = { vm.toggleLanguage() }
                            )
                        }
                        GameScreen.PLAYING -> {
                            GameplayScreen(
                                renderer = vm.renderer,
                                simulation = vm.simulation,
                                hud = hud,
                                prefs = prefs,
                                strings = strings,
                                radioIndex = radioIdx,
                                isPaused = isPaused,
                                onTogglePause = { vm.setPaused(!isPaused) },
                                onCycleCamera = { vm.cycleCamera() },
                                onCycleRadio = { vm.cycleRadio() },
                                onOpenGarage = { vm.openModal(GameScreen.GARAGE, fromGameplay = true) },
                                onOpenMissions = { vm.openModal(GameScreen.MISSIONS, fromGameplay = true) },
                                onOpenSettings = { vm.openModal(GameScreen.SETTINGS, fromGameplay = true) },
                                onRepairVehicle = { vm.repairVehicle() },
                                onAbortMission = { vm.abortMission() },
                                onExitToTitle = { vm.exitToTitle() }
                            )
                        }
                        GameScreen.GARAGE -> {
                            GarageScreen(
                                strings = strings,
                                isPersian = prefs.isPersian,
                                cash = hud.cash,
                                unlockedIds = unlockedIds,
                                selectedId = selectedVehicleId,
                                onSelectAndDrive = { vm.selectVehicleAndPlay(it) },
                                onBack = { vm.navigateBack() }
                            )
                        }
                        GameScreen.MISSIONS -> {
                            MissionsScreen(
                                strings = strings,
                                isPersian = prefs.isPersian,
                                activeMission = hud.activeMission,
                                onStartMission = { vm.startMissionAndPlay(it) },
                                onAbortMission = { vm.abortMission() },
                                onBack = { vm.navigateBack() }
                            )
                        }
                        GameScreen.SETTINGS -> {
                            GraphicsSettingsScreen(
                                strings = strings,
                                prefs = prefs,
                                onSelectGraphics = { vm.setGraphicsQuality(it) },
                                onSelectTimeOfDay = { vm.setTimeOfDay(it) },
                                onSelectWeather = { vm.setWeather(it) },
                                onSelectCamera = { vm.setCameraMode(it) },
                                onToggleSound = { vm.setSoundEnabled(it) },
                                onToggleLanguage = { vm.toggleLanguage() },
                                onBack = { vm.navigateBack() }
                            )
                        }
                    }
                }
            }
        }
    }
}
