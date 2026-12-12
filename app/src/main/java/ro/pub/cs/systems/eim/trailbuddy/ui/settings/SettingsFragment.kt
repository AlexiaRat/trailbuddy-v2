package ro.pub.cs.systems.eim.trailbuddy.ui.settings

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import ro.pub.cs.systems.eim.trailbuddy.TrailBuddyApp
import ro.pub.cs.systems.eim.trailbuddy.data.settings.AppSettings
import ro.pub.cs.systems.eim.trailbuddy.domain.weather.WeatherAdvisor
import ro.pub.cs.systems.eim.trailbuddy.ui.MainActivity
import ro.pub.cs.systems.eim.trailbuddy.ui.components.SettingsDivider
import ro.pub.cs.systems.eim.trailbuddy.ui.components.SettingsGroup
import ro.pub.cs.systems.eim.trailbuddy.ui.components.SettingsRow
import ro.pub.cs.systems.eim.trailbuddy.ui.components.staggeredAppear
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TbSize
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TbSpacing
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TrailBuddyTheme

class SettingsFragment : Fragment() {
    private val viewModel: SettingsViewModel by viewModels { SettingsViewModel.Factory }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                TrailBuddyTheme {
                    SettingsContent(
                        viewModel = viewModel,
                        onBack = { requireActivity().onBackPressedDispatcher.onBackPressed() },
                        onOpenDiagnostics = { (requireActivity() as SettingsActivity).openDiagnostics() },
                        onReplayIntro = { replayIntro() },
                    )
                }
            }
        }

    private fun replayIntro() {
        val activity = requireActivity()
        val settings = (activity.application as TrailBuddyApp).container.settingsRepository
        viewLifecycleOwner.lifecycleScope.launch {
            settings.setOnboardingDone(false)
            activity.startActivity(
                Intent(activity, MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            )
            activity.finish()
        }
    }

    companion object {
        const val TAG = "settings"
    }
}

private val IconRowTextInset: Dp = TbSpacing.lg + TbSize.settingsIcon + TbSpacing.md

@Composable
private fun Staggered(index: Int, content: @Composable () -> Unit) {
    Box(Modifier.staggeredAppear(index)) { content() }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsContent(
    viewModel: SettingsViewModel,
    onBack: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    onReplayIntro: () -> Unit,
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LargeTopAppBar(
                title = { Text("Setari") },
                scrollBehavior = scrollBehavior,
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Inapoi") }
                },
                actions = {
                    IconButton(onClick = onOpenDiagnostics) { Icon(Icons.Filled.Build, contentDescription = "Diagnostic") }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding)
                .verticalScroll(rememberScrollState())
                .padding(TbSpacing.screen),
            verticalArrangement = Arrangement.spacedBy(TbSpacing.section),
        ) {
            Staggered(0) {
                TrackingSection(
                    settings = settings,
                    onGpsInterval = viewModel::setGpsInterval,
                    onPlannedMinutes = viewModel::setPlannedHikeMinutes,
                )
            }
            Staggered(1) {
                ReturnToStartSection(settings = settings, onEnabled = viewModel::setReturnToStartAlert)
            }
            SettingsGroup(title = "Avansat", modifier = Modifier.staggeredAppear(2)) {
                SettingsRow(
                    title = "Revezi prezentarea",
                    subtitle = "Ecranele de la prima pornire si permisiunile, explicate pe rand",
                    icon = Icons.Filled.PlayArrow,
                    onClick = onReplayIntro,
                )
                SettingsDivider(inset = IconRowTextInset)
                SettingsRow(
                    title = "Diagnostic",
                    subtitle = "Permisiuni, baterie si starea aplicatiei",
                    icon = Icons.Filled.Build,
                    onClick = onOpenDiagnostics,
                )
            }
            Spacer(Modifier.height(TbSpacing.lg))
        }
    }
}

@Composable
private fun TrackingSection(settings: AppSettings, onGpsInterval: (Int) -> Unit, onPlannedMinutes: (Int) -> Unit) {
    SettingsGroup(
        title = "Inregistrare si vreme",
        footer = "Cardul de vreme te avertizeaza daca pana la apus ramane mai putin decat durata obisnuita a unei drumetii.",
    ) {
        SettingBlock {
            var interval by remember(settings.gpsIntervalSeconds) { mutableFloatStateOf(settings.gpsIntervalSeconds.toFloat()) }
            LabelValue("Cat de des se salveaza pozitia", "${interval.roundToInt()} s")
            Slider(
                value = interval,
                onValueChange = { interval = it },
                valueRange = 2f..30f,
                steps = 27,
                onValueChangeFinished = { onGpsInterval(interval.roundToInt()) },
            )
            Hint("Mai des = traseu mai precis, dar consum mai mare.")
        }
        SettingsDivider(inset = TbSpacing.lg)
        SettingBlock {
            var planned by remember(settings.plannedHikeMinutes) { mutableFloatStateOf(settings.plannedHikeMinutes.toFloat()) }
            LabelValue("Durata obisnuita a unei drumetii", WeatherAdvisor.formatMinutes(planned.roundToInt()))
            Slider(
                value = planned,
                onValueChange = { planned = it },
                valueRange = 30f..720f,
                steps = 22,
                onValueChangeFinished = { onPlannedMinutes(planned.roundToInt()) },
            )
        }
    }
}

@Composable
private fun SettingBlock(content: @Composable () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = TbSpacing.lg, vertical = TbSpacing.md),
        verticalArrangement = Arrangement.spacedBy(TbSpacing.sm),
    ) {
        content()
    }
}

@Composable
private fun LabelValue(label: String, value: String?) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        if (value != null) {
            Text(
                value,
                style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }
    }
}

@Composable
private fun Hint(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}
