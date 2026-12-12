package ro.pub.cs.systems.eim.trailbuddy.ui.detail

import android.app.Application
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ro.pub.cs.systems.eim.trailbuddy.TrailBuddyApp
import ro.pub.cs.systems.eim.trailbuddy.data.HikeRepository
import ro.pub.cs.systems.eim.trailbuddy.data.local.HikeEntity
import ro.pub.cs.systems.eim.trailbuddy.data.local.Visibility
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import ro.pub.cs.systems.eim.trailbuddy.domain.gpx.GpxWriter
import ro.pub.cs.systems.eim.trailbuddy.domain.model.TrackPoint
import java.io.File
import ro.pub.cs.systems.eim.trailbuddy.domain.stats.HikeFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class HikeDetailViewModel(
    private val app: Application,
    private val repository: HikeRepository,
    private val ensurePlaces: suspend (String) -> Unit,
    savedStateHandle: SavedStateHandle,

    val canSync: Boolean = true,
) : ViewModel() {
    val hikeId: String = checkNotNull(savedStateHandle.get<String>(HikeDetailActivity.EXTRA_HIKE_ID)) {
        "HikeDetailActivity trebuie pornita cu ${HikeDetailActivity.EXTRA_HIKE_ID}"
    }

    private val _hikeLoaded = MutableStateFlow(false)

    val hikeLoaded: StateFlow<Boolean> = _hikeLoaded.asStateFlow()

    val hike: StateFlow<HikeEntity?> =
        repository.observeHike(hikeId)
            .onEach { _hikeLoaded.value = true }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _points = MutableStateFlow<List<TrackPoint>>(emptyList())
    val points: StateFlow<List<TrackPoint>> = _points.asStateFlow()

    private val _loading = MutableStateFlow(true)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()

    init {
        viewModelScope.launch {
            _points.value = repository.getPoints(hikeId)
            _loading.value = false
            runCatching { ensurePlaces(hikeId) }
        }
    }

    fun rename(name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch { repository.rename(hikeId, clean) }
    }

    fun setVisibility(visibility: Visibility) {
        viewModelScope.launch { repository.setVisibility(hikeId, visibility) }
    }

    fun delete(onDeleted: () -> Unit) {
        viewModelScope.launch {
            repository.delete(hikeId)
            onDeleted()
        }
    }

    suspend fun exportGpx(): File? {
        val current = hike.value ?: return null
        val pts = points.value.ifEmpty { repository.getPoints(hikeId) }
        if (pts.isEmpty()) return null
        return withContext(Dispatchers.IO) {
            runCatching {
                val dir = File(app.cacheDir, "gpx").apply { mkdirs() }
                val safeName = current.name.replace(Regex("[^A-Za-z0-9 _-]"), "_").trim().ifEmpty { "traseu" }
                File(dir, "$safeName.gpx").apply { writeText(GpxWriter.write(current.name, pts)) }
            }.getOrNull()
        }
    }

    fun shareSummary(): String {
        val h = hike.value ?: return ""
        val date = SimpleDateFormat("d MMMM yyyy", Locale.forLanguageTag("ro-RO")).format(Date(h.startTime))
        val pace = HikeFormat.formatPace(HikeFormat.paceSecondsPerKm(h.distanceMeters, h.movingTimeMs))
        return buildString {
            append("🥾 ").append(h.name).append(" (").append(date).append(")\n")
            append("Distanta: ").append(HikeFormat.formatDistance(h.distanceMeters)).append('\n')
            append("Timp: ").append(HikeFormat.formatDuration(h.activeTimeMs)).append('\n')

            if (pace != "--:--") append("Ritm: ").append(pace).append(" min/km\n")
            append("Urcare: ").append(HikeFormat.formatElevation(h.elevationGainMeters)).append('\n')
            append("Inregistrat cu TrailBuddy")
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as TrailBuddyApp
                val container = app.container
                val session = container.authRepository.currentSession
                HikeDetailViewModel(
                    app = app,
                    repository = container.hikeRepository,
                    ensurePlaces = { id -> container.hikePlaces.ensure(id) },
                    savedStateHandle = createSavedStateHandle(),
                    canSync = session != null && !session.isLocal && container.firebase.available,
                )
            }
        }
    }
}
