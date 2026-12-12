package ro.pub.cs.systems.eim.trailbuddy.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ro.pub.cs.systems.eim.trailbuddy.TrailBuddyApp
import ro.pub.cs.systems.eim.trailbuddy.data.settings.AppSettings
import ro.pub.cs.systems.eim.trailbuddy.data.settings.SettingsRepository

class SettingsViewModel(private val repository: SettingsRepository) : ViewModel() {
    val settings: StateFlow<AppSettings> =
        repository.settings.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppSettings())

    fun setGpsInterval(seconds: Int) = save { repository.setGpsInterval(seconds) }
    fun setPlannedHikeMinutes(minutes: Int) = save { repository.setPlannedHikeMinutes(minutes) }
    fun setReturnToStartAlert(enabled: Boolean) = save { repository.setReturnToStartAlert(enabled) }

    private fun save(block: suspend () -> Unit) {
        viewModelScope.launch { block() }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as TrailBuddyApp
                SettingsViewModel(app.container.settingsRepository)
            }
        }
    }
}
