package ro.pub.cs.systems.eim.trailbuddy.ui.settings

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ro.pub.cs.systems.eim.trailbuddy.BuildConfig
import ro.pub.cs.systems.eim.trailbuddy.TrailBuddyApp
import ro.pub.cs.systems.eim.trailbuddy.ui.components.ActionTone
import ro.pub.cs.systems.eim.trailbuddy.ui.components.InlineBanner
import ro.pub.cs.systems.eim.trailbuddy.ui.components.PillTone
import ro.pub.cs.systems.eim.trailbuddy.ui.components.PrimaryActionButton
import ro.pub.cs.systems.eim.trailbuddy.ui.components.SettingsDivider
import ro.pub.cs.systems.eim.trailbuddy.ui.components.SettingsGroup
import ro.pub.cs.systems.eim.trailbuddy.ui.components.SettingsRow
import ro.pub.cs.systems.eim.trailbuddy.ui.components.StatusPill
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TbIcons
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TbSpacing
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TrailBuddyTheme
import ro.pub.cs.systems.eim.trailbuddy.util.Intents
import ro.pub.cs.systems.eim.trailbuddy.watch.BluetoothLink

class DiagnosticsFragment : Fragment() {
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                TrailBuddyTheme {
                    DiagnosticsContent(onBack = { parentFragmentManager.popBackStack() })
                }
            }
        }

    companion object {
        const val TAG = "diagnostics"
    }
}

private fun Context.granted(permission: String) =
    ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED

private data class DiagnosticCheck(val label: String, val ok: Boolean, val icon: ImageVector)

private val IconRowTextInset: Dp = TbSpacing.lg + 36.dp + TbSpacing.md

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DiagnosticsContent(onBack: () -> Unit) {
    val context = LocalContext.current
    val container = (context.applicationContext as TrailBuddyApp).container
    val online by container.connectivity.online.collectAsStateWithLifecycle()

    var refresh by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) {
        refresh++
        onPauseOrDispose { }
    }

    val fineLocation = remember(refresh) { context.granted(Manifest.permission.ACCESS_FINE_LOCATION) }
    val coarseLocation = remember(refresh) { context.granted(Manifest.permission.ACCESS_COARSE_LOCATION) }
    val notificationsOn = remember(refresh) { NotificationManagerCompat.from(context).areNotificationsEnabled() }
    val ignoringBatteryOpt = remember(refresh) {
        context.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(context.packageName)
    }

    val permissionChecks = listOf(
        DiagnosticCheck("Locatie precisa (GPS)", fineLocation, Icons.Filled.LocationOn),
        DiagnosticCheck("Locatie aproximativa", coarseLocation, Icons.Filled.Place),
        DiagnosticCheck("Notificari", notificationsOn, Icons.Filled.Notifications),
    )
    val batteryCheck = DiagnosticCheck("Exceptata de la optimizarea bateriei", ignoringBatteryOpt, TbIcons.Shield)
    val serviceChecks = listOf(
        DiagnosticCheck("Conexiune la internet", online, TbIcons.Signal),
    )
    val missing = (permissionChecks + batteryCheck + serviceChecks).filterNot { it.ok }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Diagnostic") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Inapoi") }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(TbSpacing.screen),
            verticalArrangement = Arrangement.spacedBy(TbSpacing.section),
        ) {
            if (missing.isEmpty()) {
                InlineBanner(
                    title = "Totul e pregatit",
                    text = "Permisiunile, bateria si serviciile sunt in regula pentru inregistrarea in fundal.",
                    tone = PillTone.Success,
                )
            } else {
                InlineBanner(
                    title = thingsToFix(missing.size),
                    text = missing.joinToString(", ") { it.label },
                    tone = PillTone.Warning,
                )
            }

            SettingsGroup(title = "Permisiuni") {
                permissionChecks.forEachIndexed { index, check ->
                    if (index > 0) SettingsDivider(inset = IconRowTextInset)
                    CheckRow(check)
                }
                GroupButton("Deschide setarile aplicatiei") {
                    Intents.launch(
                        context,
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}")),
                    )
                }
            }

            SettingsGroup(
                title = "Baterie",
                footer = "Unii producatori (Xiaomi, Huawei, Samsung) opresc serviciile in fundal chiar si cu notificare. " +
                    "Exceptia de la optimizare ajuta ca inregistrarea sa nu se intrerupa cu ecranul stins.",
            ) {
                CheckRow(batteryCheck)
                GroupButton("Setari optimizare baterie") {
                    Intents.launch(context, Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                }
            }

            SettingsGroup(title = "Servicii") {
                serviceChecks.forEachIndexed { index, check ->
                    if (index > 0) SettingsDivider(inset = IconRowTextInset)
                    CheckRow(check)
                }
            }

            SettingsGroup(title = "Aplicatia") {
                ValueRow("Versiune", BuildConfig.VERSION_NAME)
                SettingsDivider()
                ValueRow("Android", Build.VERSION.RELEASE)
                SettingsDivider()
                ValueRow("Telefon", "${Build.MANUFACTURER} ${Build.MODEL}")
            }

            WatchSection()
            Spacer(Modifier.height(TbSpacing.lg))
        }
    }
}

@Composable
private fun WatchSection() {
    val context = LocalContext.current
    val container = (context.applicationContext as TrailBuddyApp).container
    val watch by container.watchLink.state.collectAsStateWithLifecycle()

    SettingsGroup(title = "Ceasul") {
        ValueRow("Stare", watchState(watch.bluetoothState))
        SettingsDivider()
        ValueRow("Nume", watch.deviceName ?: "—")
    }
}

private fun watchState(state: Int): String = when (state) {
    BluetoothLink.STATE_CONNECTED -> "Conectat"
    BluetoothLink.STATE_LISTEN -> "Astept ceasul"
    BluetoothLink.STATE_CONNECTING -> "Se conecteaza"
    else -> "Neconectat"
}

private fun thingsToFix(n: Int): String = when {
    n == 1 -> "Un lucru de rezolvat"
    n % 100 >= 20 -> "$n de lucruri de rezolvat"
    else -> "$n lucruri de rezolvat"
}

@Composable
private fun CheckRow(check: DiagnosticCheck) {
    SettingsRow(
        title = check.label,
        icon = check.icon,
        trailing = {
            StatusPill(
                text = if (check.ok) "OK" else "Lipseste",
                tone = if (check.ok) PillTone.Success else PillTone.Warning,
            )
        },
    )
}

@Composable
private fun ValueRow(label: String, value: String) {
    if (value.length > 22) {
        SettingsRow(title = label, subtitle = value)
    } else {
        SettingsRow(
            title = label,
            trailing = {
                Text(
                    value,
                    style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                )
            },
        )
    }
}

@Composable
private fun GroupButton(text: String, onClick: () -> Unit) {
    Box(Modifier.fillMaxWidth().padding(horizontal = TbSpacing.lg, vertical = TbSpacing.sm)) {
        PrimaryActionButton(text = text, onClick = onClick, tone = ActionTone.Outline)
    }
}
