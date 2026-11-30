package ro.pub.cs.systems.eim.trailbuddy.ui.watch

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ro.pub.cs.systems.eim.trailbuddy.TrailBuddyApp
import ro.pub.cs.systems.eim.trailbuddy.ui.components.ActionTone
import ro.pub.cs.systems.eim.trailbuddy.ui.components.InlineBanner
import ro.pub.cs.systems.eim.trailbuddy.ui.components.PillTone
import ro.pub.cs.systems.eim.trailbuddy.ui.components.PrimaryActionButton
import ro.pub.cs.systems.eim.trailbuddy.ui.components.SettingsGroup
import ro.pub.cs.systems.eim.trailbuddy.ui.components.SettingsRow
import ro.pub.cs.systems.eim.trailbuddy.ui.components.StatusPill
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TbIcons
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TbSpacing
import ro.pub.cs.systems.eim.trailbuddy.watch.BluetoothLink
import ro.pub.cs.systems.eim.trailbuddy.watch.WatchLinkState

@Composable
fun WatchScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val watchLink = remember(context) { (context.applicationContext as TrailBuddyApp).container.watchLink }
    val link by watchLink.state.collectAsStateWithLifecycle()

    LifecycleResumeEffect(Unit) {
        watchLink.start()
        onPauseOrDispose { }
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        watchLink.start()
    }
    val enableLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        watchLink.start()
    }

    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(TbSpacing.screen),
        verticalArrangement = Arrangement.spacedBy(TbSpacing.lg),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Inapoi")
            }
            Text("Ceasul", style = MaterialTheme.typography.headlineSmall)
        }

        val (statusText, statusTone) = statusOf(link)
        StatusPill(statusText, tone = statusTone, icon = TbIcons.Watch)

        when {
            link.permissionMissing && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                InlineBanner(
                    title = "Lipseste permisiunea Bluetooth",
                    text = "Fara ea telefonul nu poate asculta conexiunea de la ceas.",
                    tone = PillTone.Warning,
                )
                PrimaryActionButton(
                    text = "Permite Bluetooth",
                    onClick = { permissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT) },
                )
            }
            !link.adapterEnabled -> {
                InlineBanner(text = "Bluetooth e oprit pe telefon.", tone = PillTone.Warning)
                PrimaryActionButton(
                    text = "Porneste Bluetooth",
                    onClick = {
                        try {
                            enableLauncher.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE))
                        } catch (e: ActivityNotFoundException) {
                            watchLink.start()
                        } catch (e: SecurityException) {
                            watchLink.start()
                        }
                    },
                )
            }
            link.bluetoothState == BluetoothLink.STATE_CONNECTED -> {
                PrimaryActionButton(text = "Deconecteaza", onClick = watchLink::disconnect, tone = ActionTone.Outline)
            }
        }

        link.error?.let { error ->
            if (link.bluetoothState != BluetoothLink.STATE_CONNECTED) InlineBanner(text = error, tone = PillTone.Info)
        }

        SettingsGroup(title = "Cum il conectezi") {
            SettingsRow(
                title = "Imperecheaza ceasul",
                subtitle = "Din setarile Bluetooth ale telefonului, daca nu e deja",
            )
            SettingsRow(
                title = "Deschide TrailBuddy pe ceas",
                subtitle = "Se conecteaza singur la telefon",
            )
            SettingsRow(
                title = "Porneste o drumetie",
                subtitle = "Pe ceas vezi timpul si distanta, poti pune pauza sau opri traseul",
            )
        }
    }
}

private fun statusOf(link: WatchLinkState): Pair<String, PillTone> = when (link.bluetoothState) {
    BluetoothLink.STATE_CONNECTED -> "Conectat cu ${link.deviceName ?: "ceasul"}" to PillTone.Success
    BluetoothLink.STATE_LISTEN -> "Astept ceasul" to PillTone.Info
    BluetoothLink.STATE_CONNECTING -> "Ma conectez…" to PillTone.Info
    else -> "Neconectat" to PillTone.Neutral
}
