package ro.pub.cs.systems.eim.trailbuddy.ui.settings

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import ro.pub.cs.systems.eim.trailbuddy.data.settings.AppSettings
import ro.pub.cs.systems.eim.trailbuddy.domain.geo.ReturnToStart
import ro.pub.cs.systems.eim.trailbuddy.tracking.ReturnToStartGeofence
import ro.pub.cs.systems.eim.trailbuddy.ui.components.InlineBanner
import ro.pub.cs.systems.eim.trailbuddy.ui.components.PillTone
import ro.pub.cs.systems.eim.trailbuddy.ui.components.SettingsGroup
import ro.pub.cs.systems.eim.trailbuddy.ui.components.SettingsRow

@Composable
internal fun ReturnToStartSection(settings: AppSettings, onEnabled: (Boolean) -> Unit) {
    val context = LocalContext.current

    var refresh by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) {
        refresh++
        onPauseOrDispose { }
    }
    val permitted = remember(refresh) { ReturnToStartGeofence.hasPermission(context) }

    var showRationale by remember { mutableStateOf(false) }
    var denied by remember { mutableStateOf(false) }

    val backgroundLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        denied = !granted
        if (granted) onEnabled(true)
    }
    val fineLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        when {
            !granted -> denied = true
            Build.VERSION.SDK_INT < Build.VERSION_CODES.Q -> onEnabled(true)
            else -> showRationale = true
        }
    }

    fun enable() {
        denied = false
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        when {
            !fine -> fineLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
            ReturnToStartGeofence.hasPermission(context) -> onEnabled(true)
            else -> showRationale = true
        }
    }

    SettingsGroup(
        title = "Intoarcerea la start",
        footer = "Un geofence de ${ReturnToStart.GEOFENCE_RADIUS_METERS.toInt()} m in jurul punctului de plecare, armat dupa ce " +
            "te-ai indepartat ${ReturnToStart.ARM_DISTANCE_METERS.toInt()} m. Cand intri din nou in cerc primesti o " +
            "notificare: "Opresti inregistrarea?". Il urmareste sistemul, deci cere locatia "Permite tot timpul".",
    ) {
        val checked = settings.returnToStartAlert && permitted
        SettingsRow(
            title = "Alerta la intoarcerea la start",
            subtitle = "Geofence pe punctul de plecare",
            icon = Icons.Filled.Home,
            modifier = Modifier.toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = { on -> if (on) enable() else onEnabled(false) },
            ),
            trailing = { Switch(checked = checked, onCheckedChange = null) },
        )
        if (settings.returnToStartAlert && !permitted) {
            InlineBanner(
                text = "Optiunea e pornita, dar lipseste locatia "Permite tot timpul", asa ca geofence-ul nu se poate " +
                    "inregistra. Activeaz-o din nou ca sa dai permisiunea.",
                tone = PillTone.Warning,
            )
        } else if (denied) {
            InlineBanner(
                text = "Fara locatia "Permite tot timpul" sistemul nu poate urmari geofence-ul, asa ca optiunea ramane " +
                    "oprita. Inregistrarea traseului merge oricum, doar cu permisiunea obisnuita.",
                tone = PillTone.Info,
            )
        }
    }

    if (showRationale) {
        AlertDialog(
            onDismissRequest = { showRationale = false },
            title = { Text("Locatie "tot timpul"") },
            text = {
                Text(
                    "Geofence-ul e urmarit de sistem chiar daca aplicatia nu e pe ecran. Pe pagina urmatoare alege " +
                        ""Permite tot timpul". Traseul se inregistreaza in continuare doar cat ruleaza drumetia.",
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showRationale = false
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        backgroundLauncher.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
                    }
                }) { Text("Continua") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showRationale = false
                    denied = true
                }) { Text("Nu acum") }
            },
        )
    }
}
