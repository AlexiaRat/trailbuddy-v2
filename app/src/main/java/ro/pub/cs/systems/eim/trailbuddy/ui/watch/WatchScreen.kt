package ro.pub.cs.systems.eim.trailbuddy.ui.watch

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.AssistChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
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
import ro.pub.cs.systems.eim.trailbuddy.util.Intents
import ro.pub.cs.systems.eim.trailbuddy.watch.BluetoothLink
import ro.pub.cs.systems.eim.trailbuddy.watch.ChatDirection
import ro.pub.cs.systems.eim.trailbuddy.watch.ChatEntry
import ro.pub.cs.systems.eim.trailbuddy.watch.WatchTexts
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

        link.sosAt?.let { at ->
            WatchSosBanner(
                at = at,
                onCall = { Intents.launch(context, Intent(Intent.ACTION_DIAL, Uri.parse("tel:112"))) },
                onDismiss = watchLink::dismissSos,
            )
        }

        WatchChat(
            messages = link.messages,
            connected = link.bluetoothState == BluetoothLink.STATE_CONNECTED,
            onSend = watchLink::sendText,
        )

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
            SettingsRow(
                title = "Mesaje si SOS",
                subtitle = "Ce scrii aici apare pe ceas cu vibratie. De pe ceas poti raspunde rapid sau trimite SOS",
            )
        }
    }
}

@Composable
private fun WatchSosBanner(at: Long, onCall: () -> Unit, onDismiss: () -> Unit) {
    InlineBanner(
        title = "SOS de pe ceas",
        text = "Trimis la ${TIME.format(Date(at))}. Daca nu a fost din greseala, suna la 112.",
        tone = PillTone.Danger,
        action = {
            Row(horizontalArrangement = Arrangement.spacedBy(TbSpacing.sm)) {
                PrimaryActionButton(text = "Suna la 112", onClick = onCall, tone = ActionTone.Danger)
                PrimaryActionButton(text = "Inchide", onClick = onDismiss, tone = ActionTone.Outline)
            }
        },
    )
}

@Composable
private fun WatchChat(messages: List<ChatEntry>, connected: Boolean, onSend: (String) -> Boolean) {
    var draft by rememberSaveable { mutableStateOf("") }
    val send: (String) -> Unit = { text -> if (onSend(text)) draft = "" }

    SettingsGroup(title = "Mesaje cu ceasul") {
        Column(
            Modifier.padding(TbSpacing.md),
            verticalArrangement = Arrangement.spacedBy(TbSpacing.sm),
        ) {
            if (messages.isEmpty()) {
                Text(
                    "Niciun mesaj inca. Scrie ceva si apare pe ceas.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            // cele mai vechi sus, ca intr-o conversatie
            messages.take(20).asReversed().forEach { ChatBubble(it) }

            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(TbSpacing.sm),
            ) {
                WatchTexts.PRESETS.forEach { preset ->
                    AssistChip(onClick = { send(preset) }, label = { Text(preset) }, enabled = connected)
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it.take(WatchTexts.MAX_LENGTH) },
                    placeholder = { Text(if (connected) "Mesaj pentru ceas" else "Conecteaza ceasul ca sa trimiti") },
                    enabled = connected,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { send(draft) }),
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = { send(draft) }, enabled = connected && draft.isNotBlank()) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Trimite")
                }
            }
        }
    }
}

@Composable
private fun ChatBubble(entry: ChatEntry) {
    val mine = entry.direction == ChatDirection.OUT
    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start) {
        Column(
            Modifier
                .widthIn(max = 280.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(if (mine) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalAlignment = if (mine) Alignment.End else Alignment.Start,
        ) {
            Text(
                entry.text,
                style = MaterialTheme.typography.bodyMedium,
                color = if (mine) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
            )
            val meta = TIME.format(Date(entry.at)) + if (mine) (if (entry.delivered) " · livrat" else " · trimis") else ""
            Text(
                meta,
                style = MaterialTheme.typography.labelSmall,
                color = if (mine) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.75f) else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private val TIME = SimpleDateFormat("HH:mm", Locale.forLanguageTag("ro-RO"))

private fun statusOf(link: WatchLinkState): Pair<String, PillTone> = when (link.bluetoothState) {
    BluetoothLink.STATE_CONNECTED -> "Conectat cu ${link.deviceName ?: "ceasul"}" to PillTone.Success
    BluetoothLink.STATE_LISTEN -> "Astept ceasul" to PillTone.Info
    BluetoothLink.STATE_CONNECTING -> "Ma conectez…" to PillTone.Info
    else -> "Neconectat" to PillTone.Neutral
}
