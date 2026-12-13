package com.example.game.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.game.data.SettingsDataStore
import com.example.game.data.UserPreferences
import com.example.game.engine.GameSimulation
import com.example.game.engine.ViceSoundEngine
import com.example.game.model.CameraMode
import com.example.game.model.GameCatalog
import com.example.game.model.GameHudState
import com.example.game.model.GraphicsQuality
import com.example.game.model.MissionSpec
import com.example.game.model.TimeOfDayMode
import com.example.game.model.VehicleSpec
import com.example.game.model.WeatherMode
import com.example.game.render.ViceGLRenderer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class GameScreen {
    TITLE,
    PLAYING,
    GARAGE,
    MISSIONS,
    SETTINGS
}

class GameViewModel(application: Application) : AndroidViewModel(application) {
    private val settingsStore = SettingsDataStore(application)
    val simulation = GameSimulation()
    private val soundEngine = ViceSoundEngine()

    private val _hudState = MutableStateFlow(simulation.buildHudSnapshot(60))
    val hudState: StateFlow<GameHudState> = _hudState.asStateFlow()

    val preferences: StateFlow<UserPreferences> = settingsStore.preferencesFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = UserPreferences()
    )

    private val _currentScreen = MutableStateFlow(GameScreen.TITLE)
    val currentScreen: StateFlow<GameScreen> = _currentScreen.asStateFlow()

    private var returnToPlayingAfterModal = false

    private val _isPaused = MutableStateFlow(false)
    val isPaused: StateFlow<Boolean> = _isPaused.asStateFlow()

    private val _radioIndex = MutableStateFlow(0)
    val radioIndex: StateFlow<Int> = _radioIndex.asStateFlow()

    private val _unlockedVehicleIds = MutableStateFlow(simulation.unlockedVehicleIds.toSet())
    val unlockedVehicleIds: StateFlow<Set<String>> = _unlockedVehicleIds.asStateFlow()

    private val _selectedVehicleId = MutableStateFlow(simulation.selectedVehicleId)
    val selectedVehicleId: StateFlow<String> = _selectedVehicleId.asStateFlow()

    val renderer: ViceGLRenderer = ViceGLRenderer(simulation) { snapshot ->
        _hudState.value = snapshot
        val prefs = preferences.value
        soundEngine.updateState(
            isEnabled = prefs.soundEnabled && _currentScreen.value == GameScreen.PLAYING && !_isPaused.value,
            speedKmh = snapshot.speedKmh,
            isNitro = snapshot.isNitroActive,
            hasWanted = snapshot.wantedStars > 0,
            stationId = _radioIndex.value
        )
    }

    init {
        soundEngine.start()
        viewModelScope.launch {
            preferences.collect { prefs ->
                renderer.graphicsQuality = prefs.graphicsQuality
                renderer.timeOfDayMode = prefs.timeOfDayMode
                renderer.weatherMode = prefs.weatherMode
                renderer.cameraMode = prefs.cameraMode
            }
        }
    }

    fun enterWorld() {
        _isPaused.value = false
        renderer.isPaused = false
        _currentScreen.value = GameScreen.PLAYING
    }

    fun openModal(screen: GameScreen, fromGameplay: Boolean) {
        returnToPlayingAfterModal = fromGameplay
        _isPaused.value = true
        renderer.isPaused = true
        _currentScreen.value = screen
    }

    fun navigateBack() {
        when (_currentScreen.value) {
            GameScreen.PLAYING -> {
                val nextPaused = !_isPaused.value
                _isPaused.value = nextPaused
                renderer.isPaused = nextPaused
            }
            GameScreen.GARAGE, GameScreen.MISSIONS, GameScreen.SETTINGS -> {
                if (returnToPlayingAfterModal) {
                    _isPaused.value = false
                    renderer.isPaused = false
                    _currentScreen.value = GameScreen.PLAYING
                } else {
                    _currentScreen.value = GameScreen.TITLE
                }
            }
            GameScreen.TITLE -> Unit
        }
    }

    fun setPaused(paused: Boolean) {
        _isPaused.value = paused
        renderer.isPaused = paused
    }

    fun exitToTitle() {
        _isPaused.value = false
        renderer.isPaused = false
        returnToPlayingAfterModal = false
        _currentScreen.value = GameScreen.TITLE
    }

    fun selectVehicleAndPlay(spec: VehicleSpec) {
        val ok = simulation.selectOrDriveVehicle(spec)
        _unlockedVehicleIds.value = simulation.unlockedVehicleIds.toSet()
        _selectedVehicleId.value = simulation.selectedVehicleId
        _hudState.value = simulation.buildHudSnapshot(_hudState.value.fps)
        if (ok) {
            enterWorld()
        }
    }

    fun startMissionAndPlay(mission: MissionSpec) {
        simulation.startMission(mission)
        _hudState.value = simulation.buildHudSnapshot(_hudState.value.fps)
        enterWorld()
    }

    fun abortMission() {
        simulation.abortMission()
        _hudState.value = simulation.buildHudSnapshot(_hudState.value.fps)
    }

    fun repairVehicle() {
        simulation.repairPlayerVehicle()
        _hudState.value = simulation.buildHudSnapshot(_hudState.value.fps)
    }

    fun cycleRadio() {
        _radioIndex.value = (_radioIndex.value + 1) % GameCatalog.radioStations.size
    }

    fun cycleCamera() {
        val values = CameraMode.entries
        val next = values[(preferences.value.cameraMode.ordinal + 1) % values.size]
        setCameraMode(next)
    }

    fun setGraphicsQuality(quality: GraphicsQuality) {
        viewModelScope.launch { settingsStore.setGraphicsQuality(quality) }
    }

    fun setTimeOfDay(mode: TimeOfDayMode) {
        viewModelScope.launch { settingsStore.setTimeOfDay(mode) }
    }

    fun setWeather(mode: WeatherMode) {
        viewModelScope.launch { settingsStore.setWeather(mode) }
    }

    fun setCameraMode(mode: CameraMode) {
        viewModelScope.launch { settingsStore.setCamera(mode) }
    }

    fun toggleLanguage() {
        viewModelScope.launch { settingsStore.setIsPersian(!preferences.value.isPersian) }
    }

    fun setSoundEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setSoundEnabled(enabled) }
    }

    override fun onCleared() {
        super.onCleared()
        soundEngine.stop()
    }
}
