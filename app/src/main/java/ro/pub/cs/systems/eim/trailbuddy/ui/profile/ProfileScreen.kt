package ro.pub.cs.systems.eim.trailbuddy.ui.profile

import android.app.Application
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import ro.pub.cs.systems.eim.trailbuddy.AppContainer
import ro.pub.cs.systems.eim.trailbuddy.BuildConfig
import ro.pub.cs.systems.eim.trailbuddy.TrailBuddyApp
import ro.pub.cs.systems.eim.trailbuddy.data.HikeRepository
import ro.pub.cs.systems.eim.trailbuddy.data.local.HikeTotals
import ro.pub.cs.systems.eim.trailbuddy.data.remote.UserSession
import ro.pub.cs.systems.eim.trailbuddy.domain.stats.HikeFormat
import ro.pub.cs.systems.eim.trailbuddy.tracking.TrackingService
import ro.pub.cs.systems.eim.trailbuddy.tracking.TrackingStatus
import ro.pub.cs.systems.eim.trailbuddy.ui.components.ActionTone
import ro.pub.cs.systems.eim.trailbuddy.ui.components.GradientHeader
import ro.pub.cs.systems.eim.trailbuddy.ui.components.InitialsAvatar
import ro.pub.cs.systems.eim.trailbuddy.ui.components.InlineBanner
import ro.pub.cs.systems.eim.trailbuddy.ui.components.PillTone
import ro.pub.cs.systems.eim.trailbuddy.ui.components.PrimaryActionButton
import ro.pub.cs.systems.eim.trailbuddy.ui.components.SettingsGroup
import ro.pub.cs.systems.eim.trailbuddy.ui.components.SettingsRow
import ro.pub.cs.systems.eim.trailbuddy.ui.components.StatGrid
import ro.pub.cs.systems.eim.trailbuddy.ui.components.StatItem
import ro.pub.cs.systems.eim.trailbuddy.ui.components.StatSize
import ro.pub.cs.systems.eim.trailbuddy.ui.components.rememberReducedMotion
import ro.pub.cs.systems.eim.trailbuddy.ui.components.staggeredAppear
import ro.pub.cs.systems.eim.trailbuddy.ui.components.statItem
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TbIcons
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TbSize
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TbSpacing
import java.util.Locale

class ProfileViewModel(private val app: Application, private val container: AppContainer) : ViewModel() {
    private val owner = container.authRepository.currentSession?.uid ?: HikeRepository.LOCAL_OWNER

    val totals: StateFlow<HikeTotals?> =
        container.hikeRepository.observeTotals(owner).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val tracking = container.trackingState.state

    val firebaseAvailable: Boolean = container.firebase.available

    fun signOut() {
        viewModelScope.launch {
            if (tracking.value.status != TrackingStatus.IDLE) {
                TrackingService.stop(app)
                withTimeoutOrNull(5_000) { tracking.first { it.status == TrackingStatus.IDLE } }
            }
            container.authRepository.signOut()
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as TrailBuddyApp
                ProfileViewModel(app, app.container)
            }
        }
    }
}

@Composable
fun ProfileScreen(
    user: UserSession,
    onOpenSettings: () -> Unit,
    viewModel: ProfileViewModel = viewModel(factory = ProfileViewModel.Factory),
    onOpenWatch: () -> Unit = {},
    onOpenLocalGroup: () -> Unit = {},
) {
    val totals by viewModel.totals.collectAsStateWithLifecycle()
    val tracking by viewModel.tracking.collectAsStateWithLifecycle()
    var confirmSignOut by rememberSaveable { mutableStateOf(false) }
    val recording = tracking.status != TrackingStatus.IDLE
    val onSignOut: () -> Unit = { if (recording) confirmSignOut = true else viewModel.signOut() }
    val scroll = rememberScrollState()
    val parallax = !rememberReducedMotion()

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(TbSpacing.screen),
        verticalArrangement = Arrangement.spacedBy(TbSpacing.section),
    ) {
        GradientHeader(
            modifier = Modifier.graphicsLayer {
                if (parallax) {
                    val offset = scroll.value.toFloat()
                    translationY = offset * 0.35f
                    alpha = (1f - offset / (size.height * 1.4f)).coerceIn(0f, 1f)
                }
            },
            title = user.displayName,
            eyebrow = "Profil",
            subtitle = if (user.isLocal) "Mod local, fara cont" else user.email.orEmpty(),
            leading = {
                InitialsAvatar(
                    name = user.displayName,
                    size = TbSize.avatarLarge,
                    ring = Color.White.copy(alpha = 0.7f),
                    pulseRing = recording,
                )
            },
            content = {
                StatGrid(
                    stats = profileStats(totals),
                    columns = 2,
                    size = StatSize.Large,
                    dividers = false,
                    animated = true,
                )
            },
        )

        if (user.isLocal) {
            InlineBanner(
                title = "Mod local",
                text = "Drumetiile raman doar pe acest telefon. " +
                    "Cand iti faci cont, drumetiile locale se muta automat in cont si se sincronizeaza.",
                tone = PillTone.Warning,
                action = { TextButton(onClick = onSignOut) { Text("Creeaza cont") } },
            )
        } else if (!(BuildConfig.HAS_FIREBASE_CONFIG && viewModel.firebaseAvailable)) {
            InlineBanner(
                title = "Fara sincronizare",
                text = "In aceasta versiune a aplicatiei drumetiile raman doar pe telefon.",
                tone = PillTone.Info,
            )
        }

        Column(
            Modifier.staggeredAppear(1),
            verticalArrangement = Arrangement.spacedBy(TbSpacing.lg),
        ) {
            SettingsGroup(title = "Ceas") {
                SettingsRow(
                    title = "Legatura cu ceasul",
                    subtitle = "Distanta si timpul pe ceas, prin Bluetooth",
                    icon = TbIcons.Watch,
                    onClick = onOpenWatch,
                )
            }
            SettingsGroup(title = "Fara semnal") {
                SettingsRow(
                    title = "Grup local (Wi-Fi)",
                    subtitle = "Mesaje si SOS cu telefoanele din acelasi Wi-Fi, fara internet",
                    icon = TbIcons.Group,
                    onClick = onOpenLocalGroup,
                )
            }
            SettingsGroup(title = "Cont") {
                SettingsRow(
                    title = "Setari",
                    subtitle = "GPS, durata planificata, confidentialitate",
                    icon = Icons.Filled.Settings,
                    onClick = onOpenSettings,
                )
            }
            PrimaryActionButton(
                text = if (user.isLocal) "Conecteaza-te sau creeaza cont" else "Deconectare",
                onClick = onSignOut,
                tone = if (user.isLocal) ActionTone.Primary else ActionTone.Outline,
            )
            Text(
                "TrailBuddy ${BuildConfig.VERSION_NAME}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    if (confirmSignOut) {
        AlertDialog(
            onDismissRequest = { confirmSignOut = false },
            title = { Text("Se inregistreaza un traseu") },
            text = { Text("Daca te deconectezi acum, traseul se opreste si se salveaza pe contul curent.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmSignOut = false
                    viewModel.signOut()
                }) { Text("Opreste si deconecteaza") }
            },
            dismissButton = {
                TextButton(onClick = { confirmSignOut = false }) { Text("Renunta") }
            },
        )
    }
}

private val RO: Locale = Locale.forLanguageTag("ro-RO")

private fun profileStats(t: HikeTotals?): List<StatItem> {
    if (t == null) {
        return listOf(
            StatItem("Drumetii", "–", icon = TbIcons.Flag),
            StatItem("Distanta", "–", icon = TbIcons.Route),
            StatItem("Urcare totala", "–", icon = TbIcons.ElevationGain),
            StatItem("Timp in miscare", "–", icon = TbIcons.Clock),
        )
    }
    val distance = if (t.distance >= 100_000) {
        StatItem("Distanta", String.format(RO, "%.0f", t.distance / 1000.0), "km", TbIcons.Route)
    } else {
        statItem("Distanta", HikeFormat.formatDistance(t.distance), TbIcons.Route)
    }
    return listOf(
        StatItem("Drumetii", t.count.toString(), icon = TbIcons.Flag),
        distance,
        statItem("Urcare totala", HikeFormat.formatElevation(t.gain), TbIcons.ElevationGain),
        movingTimeItem(t.moving),
    )
}

private fun movingTimeItem(ms: Long): StatItem {
    val minutes = ms.coerceAtLeast(0) / 60_000
    return if (minutes < 60) {
        StatItem("Timp in miscare", minutes.toString(), "min", TbIcons.Clock)
    } else {
        StatItem("Timp in miscare", String.format(RO, "%.1f", minutes / 60.0), "h", TbIcons.Clock)
    }
}
