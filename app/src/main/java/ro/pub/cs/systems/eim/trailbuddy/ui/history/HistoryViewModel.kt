package ro.pub.cs.systems.eim.trailbuddy.ui.history

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import ro.pub.cs.systems.eim.trailbuddy.AppContainer
import ro.pub.cs.systems.eim.trailbuddy.TrailBuddyApp
import ro.pub.cs.systems.eim.trailbuddy.data.HikeRepository
import ro.pub.cs.systems.eim.trailbuddy.data.local.HikeEntity
import ro.pub.cs.systems.eim.trailbuddy.data.sync.SyncScheduler

class HistoryViewModel(private val app: Application, private val container: AppContainer) : ViewModel() {
    private val repository = container.hikeRepository
    private val session = container.authRepository.currentSession
    private val owner = session?.uid ?: HikeRepository.LOCAL_OWNER

    val hikes: StateFlow<List<HikeEntity>?> =
        repository.observeHistory(owner).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val pendingSync: StateFlow<Int> =
        repository.observePendingSync(owner).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val syncing: StateFlow<Boolean> =
        SyncScheduler.observeRunning(app).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    val online: StateFlow<Boolean> = container.connectivity.online

    val canSync: Boolean = session != null && !session.isLocal && container.firebase.available

    fun syncNow() = SyncScheduler.requestSync(app)

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 2)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private val _refreshing = MutableStateFlow(false)
    val refreshing: StateFlow<Boolean> = _refreshing.asStateFlow()

    fun refresh() {
        if (!canSync || _refreshing.value) return
        if (!online.value) {
            _messages.tryEmit("Esti offline. Drumetiile se sincronizeaza cand revine internetul.")
            return
        }
        viewModelScope.launch {
            _refreshing.value = true
            try {
                syncNow()
                val started = withTimeoutOrNull(SYNC_START_TIMEOUT_MS) { syncing.first { it } } != null
                if (started) withTimeoutOrNull(SYNC_FINISH_TIMEOUT_MS) { syncing.first { running -> !running } }
            } finally {
                _refreshing.value = false
            }
        }
    }

    private val _hidden = MutableStateFlow<Set<String>>(emptySet())
    val hiddenIds: StateFlow<Set<String>> = _hidden.asStateFlow()

    private val committed = mutableSetOf<String>()

    fun hideForDelete(hikeId: String) {
        _hidden.update { it + hikeId }
    }

    fun undoDelete(hikeId: String) {
        if (hikeId !in committed) _hidden.update { it - hikeId }
    }

    fun commitDelete(hikeId: String) {
        if (hikeId !in _hidden.value || !committed.add(hikeId)) return

        container.appScope.launch { repository.delete(hikeId) }
    }

    override fun onCleared() {
        _hidden.value.forEach { commitDelete(it) }
        super.onCleared()
    }

    companion object {
        private const val SYNC_START_TIMEOUT_MS = 4_000L
        private const val SYNC_FINISH_TIMEOUT_MS = 30_000L

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as TrailBuddyApp
                HistoryViewModel(app, app.container)
            }
        }
    }
}
