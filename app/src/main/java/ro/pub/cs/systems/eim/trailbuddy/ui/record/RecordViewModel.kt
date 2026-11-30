package ro.pub.cs.systems.eim.trailbuddy.ui.record

import android.app.Application
import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import com.google.android.gms.maps.model.LatLng
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ro.pub.cs.systems.eim.trailbuddy.AppContainer
import ro.pub.cs.systems.eim.trailbuddy.TrailBuddyApp
import ro.pub.cs.systems.eim.trailbuddy.data.HikeRepository
import ro.pub.cs.systems.eim.trailbuddy.data.local.HikeEntity
import ro.pub.cs.systems.eim.trailbuddy.data.local.timer
import ro.pub.cs.systems.eim.trailbuddy.data.settings.AppSettings
import ro.pub.cs.systems.eim.trailbuddy.data.weather.WeatherReport
import ro.pub.cs.systems.eim.trailbuddy.domain.stats.TrackAccumulator
import ro.pub.cs.systems.eim.trailbuddy.domain.weather.AdviceLevel
import ro.pub.cs.systems.eim.trailbuddy.domain.weather.WeatherAdvice
import ro.pub.cs.systems.eim.trailbuddy.domain.weather.WeatherAdvisor
import ro.pub.cs.systems.eim.trailbuddy.tracking.TrackingService
import ro.pub.cs.systems.eim.trailbuddy.tracking.TrackingStatus
import ro.pub.cs.systems.eim.trailbuddy.ui.home.MapLayer
import ro.pub.cs.systems.eim.trailbuddy.watch.BluetoothLink

sealed interface WeatherUiState {
    data object NeedsLocation : WeatherUiState
    data object Loading : WeatherUiState
    @Immutable
    data class Ready(val report: WeatherReport, val advice: List<WeatherAdvice>, val level: AdviceLevel) : WeatherUiState
    data class Error(val message: String) : WeatherUiState
}

@Immutable
data class WatchReadiness(val supported: Boolean, val paired: Boolean)

class RecordViewModel(private val app: Application, private val container: AppContainer) : ViewModel() {
    private val owner = container.authRepository.currentSession?.uid ?: HikeRepository.LOCAL_OWNER

    val tracking = container.trackingState.state
    val online: StateFlow<Boolean> = container.connectivity.online

    val settings: StateFlow<AppSettings> =
        container.settingsRepository.settings.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppSettings())

    val pendingSync: StateFlow<Int> = run {
        val session = container.authRepository.currentSession
        val canSync = session != null && !session.isLocal && container.firebase.available
        if (canSync) container.hikeRepository.observePendingSync(owner) else flowOf(0)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    private val _weather = MutableStateFlow<WeatherUiState>(WeatherUiState.NeedsLocation)
    val weather: StateFlow<WeatherUiState> = _weather.asStateFlow()

    private val _interrupted = MutableStateFlow<HikeEntity?>(null)
    val interrupted: StateFlow<HikeEntity?> = _interrupted.asStateFlow()

    private val homePrefs = app.getSharedPreferences(HOME_PREFS, Context.MODE_PRIVATE)

    private val _myPosition = MutableStateFlow<LatLng?>(null)
    val myPosition: StateFlow<LatLng?> = _myPosition.asStateFlow()

    val lastHike: StateFlow<HikeEntity?> =
        container.hikeRepository.observeHistory(owner)
            .map { it.firstOrNull() }
            .distinctUntilChanged()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val hikeCount: StateFlow<Int?> =
        container.hikeRepository.observeTotals(owner)
            .map<_, Int?> { it.count }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val watchReadiness: StateFlow<WatchReadiness> =
        container.watchLink.state
            .map { link ->
                WatchReadiness(supported = true, paired = link.bluetoothState == BluetoothLink.STATE_CONNECTED)
            }
            .distinctUntilChanged()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), WatchReadiness(supported = true, paired = false))

    private val _dismissedSteps = MutableStateFlow(homePrefs.getStringSet(KEY_DISMISSED_STEPS, null)?.toSet().orEmpty())
    val dismissedSteps: StateFlow<Set<String>> = _dismissedSteps.asStateFlow()

    private val _mapLayer = MutableStateFlow(MapLayer.fromName(homePrefs.getString(KEY_MAP_LAYER, null)))
    val mapLayer: StateFlow<MapLayer> = _mapLayer.asStateFlow()

    fun hasLocationPermission() = container.locationClient.hasPermission()

    fun locateMe() {
        if (!hasLocationPermission()) return
        viewModelScope.launch {
            container.locationClient.currentLocation()?.let { _myPosition.value = LatLng(it.latitude, it.longitude) }
        }
    }

    fun dismissNextSteps(keys: Set<String>) {
        val updated = _dismissedSteps.value + keys
        _dismissedSteps.value = updated
        homePrefs.edit().putStringSet(KEY_DISMISSED_STEPS, updated).apply()
    }

    fun setMapLayer(layer: MapLayer) {
        _mapLayer.value = layer
        homePrefs.edit().putString(KEY_MAP_LAYER, layer.name).apply()
    }

    fun refreshWeather() {
        if (!hasLocationPermission()) {
            _weather.value = WeatherUiState.NeedsLocation
            return
        }
        viewModelScope.launch {
            _weather.value = WeatherUiState.Loading
            val location = container.locationClient.currentLocation()
            if (location == null) {
                _weather.value = WeatherUiState.Error("Nu am putut afla locatia. Verifica daca GPS-ul e pornit.")
                return@launch
            }
            _myPosition.value = LatLng(location.latitude, location.longitude)
            try {
                val report = container.weatherRepository.forecast(location.latitude, location.longitude)
                val planned = settings.first().plannedHikeMinutes
                val advice = WeatherAdvisor().assess(report.snapshot, planned)
                _weather.value = WeatherUiState.Ready(report, advice, WeatherAdvisor.overallLevel(advice))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _weather.value = WeatherUiState.Error("Nu am putut incarca vremea si nu exista o prognoza salvata.")
            }
        }
    }

    fun checkInterrupted() {
        viewModelScope.launch {
            _interrupted.value = if (tracking.value.status == TrackingStatus.IDLE) {
                container.hikeRepository.getUnfinished(owner)
            } else {
                null
            }
        }
    }

    fun start(name: String?) {
        _interrupted.value = null
        TrackingService.start(app, name)
    }

    fun pause() = TrackingService.pause(app)
    fun resume() = TrackingService.resume(app)
    fun stop() = TrackingService.stop(app)

    fun finishInterrupted() {
        val hike = _interrupted.value ?: return
        viewModelScope.launch {
            val points = container.hikeRepository.getPoints(hike.id)
            container.hikeRepository.finishHike(hike.id, TrackAccumulator.compute(points), hike.timer(), points.size)
            _interrupted.value = null
        }
    }

    companion object {
        private const val HOME_PREFS = "home_screen"
        private const val KEY_DISMISSED_STEPS = "dismissed_next_steps"
        private const val KEY_MAP_LAYER = "map_layer"

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as TrailBuddyApp
                RecordViewModel(app, app.container)
            }
        }
    }
}
