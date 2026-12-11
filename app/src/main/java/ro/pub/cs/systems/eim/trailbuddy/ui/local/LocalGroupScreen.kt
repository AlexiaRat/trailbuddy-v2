package ro.pub.cs.systems.eim.trailbuddy.ui.local

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ro.pub.cs.systems.eim.trailbuddy.TrailBuddyApp
import ro.pub.cs.systems.eim.trailbuddy.local.IncomingSos
import ro.pub.cs.systems.eim.trailbuddy.local.LocalChatEntry
import ro.pub.cs.systems.eim.trailbuddy.local.LocalProtocol
import ro.pub.cs.systems.eim.trailbuddy.local.WifiDirectHelper
import ro.pub.cs.systems.eim.trailbuddy.local.WifiDirectState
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LocalGroupScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val group = remember(context) { (context.applicationContext as TrailBuddyApp).container.localGroup }
    val state by group.state.collectAsStateWithLifecycle()
    val direct by group.wifiDirect.state.collectAsStateWithLifecycle()
    val p2pPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) group.wifiDirect.discover()
    }
    var draft by rememberSaveable { mutableStateOf("") }
    var manualIp by rememberSaveable { mutableStateOf("") }
    var confirmSos by remember { mutableStateOf(false) }

    // grupul porneste cand intri pe ecran si ramane pornit cat traieste aplicatia
    LifecycleResumeEffect(Unit) {
        group.start()
        onPauseOrDispose { }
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
            Text("Grup local", style = MaterialTheme.typography.headlineSmall)
        }

        val peerCount = state.peers.size
        StatusPill(
            text = when {
                !state.running -> "Oprit"
                peerCount == 0 -> "Caut telefoane in acelasi Wi-Fi…"
                peerCount == 1 -> "Conectat cu 1 telefon"
                else -> "Conectat cu $peerCount telefoane"
            },
            tone = if (peerCount > 0) PillTone.Success else PillTone.Info,
            icon = TbIcons.Group,
        )

        state.incomingSos?.let { sos ->
            IncomingSosBanner(
                sos = sos,
                onMap = { lat, lon -> Intents.launch(context, Intents.openInMaps(lat, lon, "SOS ${sos.from}")) },
                onDismiss = group::dismissIncomingSos,
            )
        }

        state.error?.let { InlineBanner(text = it, tone = PillTone.Info) }

        if (state.mySosActive) {
            InlineBanner(
                title = "Ai trimis SOS grupului",
                text = "Ceilalti vad alerta si locatia ta.",
                tone = PillTone.Danger,
                action = { PrimaryActionButton(text = "Sunt bine, anuleaza", onClick = group::cancelSos, tone = ActionTone.Safe) },
            )
        } else {
            PrimaryActionButton(
                text = "Trimite SOS grupului",
                onClick = { confirmSos = true },
                tone = ActionTone.Danger,
                enabled = peerCount > 0,
            )
        }

        SettingsGroup(title = "Mesaje") {
            Column(Modifier.padding(TbSpacing.md), verticalArrangement = Arrangement.spacedBy(TbSpacing.sm)) {
                if (state.messages.isEmpty()) {
                    Text(
                        "Niciun mesaj inca.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                state.messages.takeLast(30).forEach { Bubble(it) }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it.take(500) },
                        placeholder = { Text(if (peerCount > 0) "Mesaj pentru grup" else "Nimeni conectat inca") },
                        enabled = peerCount > 0,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { if (group.sendChat(draft)) draft = "" }),
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = { if (group.sendChat(draft)) draft = "" }, enabled = peerCount > 0 && draft.isNotBlank()) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Trimite")
                    }
                }
            }
        }

        WifiDirectSection(
            state = direct,
            onSearch = {
                if (group.wifiDirect.hasPermission()) {
                    group.wifiDirect.discover()
                } else {
                    p2pPermission.launch(
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            Manifest.permission.NEARBY_WIFI_DEVICES
                        } else {
                            Manifest.permission.ACCESS_FINE_LOCATION
                        },
                    )
                }
            },
            onConnect = group.wifiDirect::connect,
            onLeave = group.wifiDirect::leave,
        )

        SettingsGroup(title = "Telefoane conectate") {
            if (state.peers.isEmpty()) {
                SettingsRow(title = "Niciunul", subtitle = "Telefoanele cu TrailBuddy din acelasi Wi-Fi apar singure aici")
            }
            state.peers.forEach { peer -> SettingsRow(title = peer.name, subtitle = peer.address) }
        }

        SettingsGroup(
            title = "Conectare manuala",
            footer = "Pe emulator telefoanele nu se gasesc singure. Scrie IP-ul celuilalt telefon (il vezi pe ecranul lui, mai jos).",
        ) {
            Row(Modifier.padding(TbSpacing.md), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = manualIp,
                    onValueChange = { manualIp = it.trim() },
                    placeholder = { Text("ex. 192.168.1.23") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(onGo = { if (manualIp.isNotBlank()) group.connectTo(manualIp) }),
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = { group.connectTo(manualIp) }, enabled = manualIp.isNotBlank()) { Text("Conecteaza") }
            }
        }

        SettingsGroup(title = "Telefonul acesta") {
            SettingsRow(
                title = state.myAddresses.joinToString().ifEmpty { "Fara Wi-Fi" },
                subtitle = "Asculta pe portul ${state.port} (socket TCP), anuntat prin NSD ca ${LocalProtocol.SERVICE_TYPE}",
            )
        }
    }

    if (confirmSos) {
        AlertDialog(
            onDismissRequest = { confirmSos = false },
            title = { Text("Trimiti SOS?") },
            text = { Text("Toate telefoanele conectate primesc alerta si locatia ta.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmSos = false
                    group.sendSos()
                }) { Text("Trimite SOS") }
            },
            dismissButton = { TextButton(onClick = { confirmSos = false }) { Text("Renunta") } },
        )
    }
}

@Composable
private fun WifiDirectSection(
    state: WifiDirectState,
    onSearch: () -> Unit,
    onConnect: (String) -> Unit,
    onLeave: () -> Unit,
) {
    SettingsGroup(
        title = "Wi-Fi Direct (fara router)",
        footer = "Telefoanele fac o retea intre ele, fara internet si fara hotspot. Celalalt telefon " +
            "trebuie sa accepte invitatia. Mesajele trec mai departe din telefon in telefon.",
    ) {
        when {
            !state.supported -> SettingsRow(title = "Telefonul acesta nu are Wi-Fi Direct", subtitle = "Pe emulator nu exista")
            state.isOwner != null -> {
                SettingsRow(
                    title = if (state.isOwner) "Esti proprietarul grupului" else "Esti in grup",
                    subtitle = "Ceilalti se conecteaza prin TCP la proprietar (192.168.49.1)",
                )
                Row(Modifier.padding(TbSpacing.md)) {
                    PrimaryActionButton(text = "Iesi din grup", onClick = onLeave, tone = ActionTone.Outline)
                }
            }
            else -> {
                Row(Modifier.padding(TbSpacing.md)) {
                    PrimaryActionButton(
                        text = if (state.searching) "Caut telefoane…" else "Cauta telefoane din jur",
                        onClick = onSearch,
                        tone = ActionTone.Tonal,
                    )
                }
                state.devices.forEach { device ->
                    SettingsRow(
                        title = device.name,
                        subtitle = WifiDirectHelper.statusText(device.status),
                        onClick = { onConnect(device.address) },
                    )
                }
            }
        }
        state.error?.let { Text(it, Modifier.padding(TbSpacing.md), color = MaterialTheme.colorScheme.error) }
    }
}

@Composable
private fun IncomingSosBanner(sos: IncomingSos, onMap: (Double, Double) -> Unit, onDismiss: () -> Unit) {
    InlineBanner(
        title = "SOS de la ${sos.from}",
        text = "Primit la ${TIME.format(Date(sos.at))}" + viaText(sos.hops) + if (sos.lat == null) ", fara locatie." else ".",
        tone = PillTone.Danger,
        action = {
            Row(horizontalArrangement = Arrangement.spacedBy(TbSpacing.sm)) {
                if (sos.lat != null && sos.lon != null) {
                    PrimaryActionButton(text = "Vezi pe harta", onClick = { onMap(sos.lat, sos.lon) }, tone = ActionTone.Danger)
                }
                PrimaryActionButton(text = "Inchide", onClick = onDismiss, tone = ActionTone.Outline)
            }
        },
    )
}

@Composable
private fun Bubble(entry: LocalChatEntry) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (entry.mine) Arrangement.End else Arrangement.Start) {
        Column(
            Modifier
                .widthIn(max = 280.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(if (entry.mine) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalAlignment = if (entry.mine) Alignment.End else Alignment.Start,
        ) {
            if (!entry.mine) {
                Text(entry.from, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
            Text(
                entry.text,
                style = MaterialTheme.typography.bodyMedium,
                color = if (entry.mine) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
            )
            val meta = TIME.format(Date(entry.at)) +
                if (entry.mine) (if (entry.delivered) " · livrat" else " · trimis") else viaText(entry.hops)
            Text(
                meta,
                style = MaterialTheme.typography.labelSmall,
                color = if (entry.mine) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.75f) else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

// mesajul a trecut prin alte telefoane pana la noi
private fun viaText(hops: Int): String = when (hops) {
    0 -> ""
    1 -> " · prin 1 telefon"
    else -> " · prin $hops telefoane"
}

private val TIME = SimpleDateFormat("HH:mm", Locale.forLanguageTag("ro-RO"))
