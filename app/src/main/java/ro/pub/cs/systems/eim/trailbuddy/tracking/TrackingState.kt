package ro.pub.cs.systems.eim.trailbuddy.tracking

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import ro.pub.cs.systems.eim.trailbuddy.domain.model.TrackPoint
import ro.pub.cs.systems.eim.trailbuddy.domain.stats.ActiveTimer

enum class TrackingStatus { IDLE, RECORDING, PAUSED }

data class TrackingUiState(
    val status: TrackingStatus = TrackingStatus.IDLE,
    val hikeId: String? = null,
    val hikeName: String = "",
    val timer: ActiveTimer = ActiveTimer(),
    val distanceMeters: Double = 0.0,
    val movingTimeMs: Long = 0,
    val elevationGainMeters: Double = 0.0,
    val currentAltitude: Double? = null,
    val lastAccuracy: Float? = null,
    val path: List<TrackPoint> = emptyList(),

    val lastFix: TrackPoint? = null,
    val gpsSignalLost: Boolean = false,

    val lastFinishedHikeId: String? = null,
)

class TrackingStateHolder {
    private val _state = MutableStateFlow(TrackingUiState())
    val state: StateFlow<TrackingUiState> = _state.asStateFlow()

    fun update(transform: (TrackingUiState) -> TrackingUiState) = _state.update(transform)
}
