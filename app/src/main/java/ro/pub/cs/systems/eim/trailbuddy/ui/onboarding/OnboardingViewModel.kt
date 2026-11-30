package ro.pub.cs.systems.eim.trailbuddy.ui.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.launch
import ro.pub.cs.systems.eim.trailbuddy.TrailBuddyApp
import ro.pub.cs.systems.eim.trailbuddy.data.settings.SettingsRepository

class OnboardingViewModel(private val settings: SettingsRepository) : ViewModel() {
    fun finish() {
        viewModelScope.launch { settings.setOnboardingDone(true) }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val container = (this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as TrailBuddyApp).container
                OnboardingViewModel(container.settingsRepository)
            }
        }
    }
}
