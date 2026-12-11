package ro.pub.cs.systems.eim.trailbuddy.wear.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.material.Chip
import androidx.wear.compose.material.ChipDefaults
import androidx.wear.compose.material.Colors
import androidx.wear.compose.material.LocalContentColor
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.PositionIndicator
import androidx.wear.compose.material.Scaffold
import androidx.wear.compose.material.Text
import androidx.wear.compose.material.TimeText
import androidx.wear.compose.material.Vignette
import androidx.wear.compose.material.VignettePosition
import kotlinx.coroutines.delay
import ro.pub.cs.systems.eim.trailbuddy.domain.stats.ActiveTimer
import ro.pub.cs.systems.eim.trailbuddy.domain.stats.HikeFormat
import ro.pub.cs.systems.eim.trailbuddy.watch.BluetoothLink
import ro.pub.cs.systems.eim.trailbuddy.watch.ChatDirection
import ro.pub.cs.systems.eim.trailbuddy.watch.ChatEntry
import ro.pub.cs.systems.eim.trailbuddy.watch.QuickReplyCode
import ro.pub.cs.systems.eim.trailbuddy.watch.WatchMessage
import ro.pub.cs.systems.eim.trailbuddy.wear.SosPhase
import ro.pub.cs.systems.eim.trailbuddy.wear.WatchUiState
import ro.pub.cs.systems.eim.trailbuddy.wear.WearApp

private val WearColors = Colors(
    primary = Color(0xFF8FD1AE),
    primaryVariant = Color(0xFF2E6B4F),
    secondary = Color(0xFFFFB86C),
    secondaryVariant = Color(0xFFE8892B),
    background = Color.Black,
    surface = Color(0xFF1B211D),
    error = Color(0xFFFF6B6B),
    onPrimary = Color(0xFF00391E),
    onSecondary = Color(0xFF2E1600),
    onBackground = Color.White,
    onSurface = Color.White,
    onSurfaceVariant = Color(0xFFB7C2BA),
    onError = Color(0xFF2A0505),
)

@Composable
fun WearRoot(app: WearApp) {
    val state by app.watchState.state.collectAsStateWithLifecycle()

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        if (it) app.link.connect()
    }

    MaterialTheme(colors = WearColors) {
        HikeScreen(
            state = state,
            onCommand = { action -> app.link.send(WatchMessage.Command(action)) },
            onQuickReply = app.link::sendQuickReply,
            onSos = app.link::startSos,
            onCancelSos = app.link::cancelSos,
            onConnect = {
                if (state.permissionMissing && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    permissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
                } else {
                    app.link.connect()
                }
            },
        )
    }
}

@Composable
private fun HikeScreen(
    state: WatchUiState,
    onCommand: (String) -> Unit,
    onQuickReply: (QuickReplyCode) -> Unit,
    onSos: () -> Unit,
    onCancelSos: () -> Unit,
    onConnect: () -> Unit,
) {
    val listState = rememberScalingLazyListState()
    val hike = state.hike
    val connected = state.bluetoothState == BluetoothLink.STATE_CONNECTED

    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(hike?.runningSinceEpochMs) {
        while (hike?.runningSinceEpochMs != null) {
            now = System.currentTimeMillis()
            delay(1_000)
        }
    }
    val elapsed = hike?.let { ActiveTimer(it.accumulatedMs, it.runningSinceEpochMs).elapsedMs(now) } ?: 0L
    val paused = hike?.status == "PAUSED"

    var confirmStop by remember { mutableStateOf(false) }
    LaunchedEffect(confirmStop) {
        if (confirmStop) {
            delay(3_000)
            confirmStop = false
        }
    }

    Scaffold(
        timeText = { TimeText() },
        vignette = { Vignette(vignettePosition = VignettePosition.TopAndBottom) },
        positionIndicator = { PositionIndicator(scalingLazyListState = listState) },
        modifier = Modifier.background(Color.Black),
    ) {
        ScalingLazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
            state = listState,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            item { ConnectionRow(state) }

            when (val sos = state.sos) {
                is SosPhase.Countdown -> item { SosCountdown(sos.secondsLeft, onCancelSos) }
                is SosPhase.Sent -> item { SosSent(sos.delivered, onCancelSos) }
                SosPhase.None -> Unit
            }

            item {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        HikeFormat.formatDuration(elapsed),
                        style = MaterialTheme.typography.display2.copy(fontFeatureSettings = "tnum"),
                        color = if (paused) MaterialTheme.colors.onSurfaceVariant else MaterialTheme.colors.onBackground,
                        maxLines = 1,
                    )
                    Text(
                        if (paused) "PAUZA" else "TIMP ACTIV",
                        style = MaterialTheme.typography.caption3,
                        color = if (paused) MaterialTheme.colors.secondary else MaterialTheme.colors.onSurfaceVariant,
                    )
                }
            }

            item {
                val distance = hike?.distanceMeters ?: 0.0
                val pace = HikeFormat.formatPace(HikeFormat.paceSecondsPerKm(distance, elapsed))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    WearStat(HikeFormat.formatDistance(distance), "Distanta", Modifier.weight(1f))
                    Box(
                        Modifier
                            .width(1.dp)
                            .height(28.dp)
                            .background(MaterialTheme.colors.onSurfaceVariant.copy(alpha = 0.3f)),
                    )
                    WearStat("$pace /km", "Ritm", Modifier.weight(1f))
                }
            }

            item {
                Text(
                    "↑ " + HikeFormat.formatElevation(hike?.elevationGainMeters ?: 0.0),
                    style = MaterialTheme.typography.body2.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colors.primary,
                )
            }

            when {
                !connected -> item {
                    val error = state.lastError
                    Chip(
                        onClick = onConnect,
                        label = { Text("Conecteaza telefonul") },
                        secondaryLabel = if (error != null) {
                            { Text(error, maxLines = 2) }
                        } else {
                            null
                        },
                        icon = { Glyph(GlyphKind.Link) },
                        colors = ChipDefaults.primaryChipColors(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                hike?.status == "RECORDING" || paused -> {
                    item {
                        if (paused) {
                            Chip(
                                onClick = { onCommand(WatchMessage.Command.RESUME) },
                                label = { Text("Continua") },
                                icon = { Glyph(GlyphKind.Play) },
                                colors = ChipDefaults.primaryChipColors(),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        } else {
                            Chip(
                                onClick = { onCommand(WatchMessage.Command.PAUSE) },
                                label = { Text("Pauza") },
                                icon = { Glyph(GlyphKind.Pause) },
                                colors = ChipDefaults.secondaryChipColors(),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                    item {
                        Chip(
                            onClick = {
                                if (confirmStop) {
                                    confirmStop = false
                                    onCommand(WatchMessage.Command.STOP)
                                } else {
                                    confirmStop = true
                                }
                            },
                            label = { Text(if (confirmStop) "Confirma Stop" else "Stop") },
                            secondaryLabel = if (confirmStop) {
                                { Text("Apasa iar") }
                            } else {
                                null
                            },
                            icon = { Glyph(GlyphKind.Stop) },
                            colors = ChipDefaults.chipColors(
                                backgroundColor = MaterialTheme.colors.error,
                                contentColor = MaterialTheme.colors.onError,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
                else -> item {
                    Text(
                        "Porneste traseul de pe telefon",
                        style = MaterialTheme.typography.caption2,
                        color = MaterialTheme.colors.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            item { SectionLabel("Mesaje") }
            val recent = state.messages.take(3)
            if (recent.isEmpty()) {
                item {
                    Text(
                        "Ce scrii pe telefon apare aici",
                        style = MaterialTheme.typography.caption2,
                        color = MaterialTheme.colors.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
            items(recent.size) { index -> MessageCard(recent[index]) }

            if (connected) {
                items(QuickReplyCode.entries.size) { index ->
                    val code = QuickReplyCode.entries[index]
                    Chip(
                        onClick = { onQuickReply(code) },
                        label = { Text(code.label) },
                        colors = ChipDefaults.secondaryChipColors(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            if (state.sos == SosPhase.None) {
                item {
                    Chip(
                        onClick = onSos,
                        label = { Text("SOS") },
                        secondaryLabel = { Text("Porneste numaratoarea") },
                        colors = ChipDefaults.chipColors(
                            backgroundColor = MaterialTheme.colors.error,
                            contentColor = MaterialTheme.colors.onError,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun SosCountdown(secondsLeft: Int, onCancel: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text("SOS in", style = MaterialTheme.typography.caption2, color = MaterialTheme.colors.error)
        Text(
            secondsLeft.toString(),
            style = MaterialTheme.typography.display1,
            color = MaterialTheme.colors.error,
        )
        Chip(
            onClick = onCancel,
            label = { Text("Anuleaza") },
            colors = ChipDefaults.primaryChipColors(),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun SosSent(delivered: Boolean, onCancel: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            if (delivered) "SOS trimis telefonului" else "Telefonul nu e conectat. Trimit SOS-ul cand se conecteaza",
            style = MaterialTheme.typography.caption1,
            color = MaterialTheme.colors.error,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(4.dp))
        Chip(
            onClick = onCancel,
            label = { Text("Sunt OK") },
            secondaryLabel = { Text("Anuleaza alerta") },
            colors = ChipDefaults.primaryChipColors(),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text.uppercase(),
        style = MaterialTheme.typography.caption3,
        color = MaterialTheme.colors.onSurfaceVariant,
        modifier = Modifier.padding(top = 8.dp),
    )
}

@Composable
private fun MessageCard(entry: ChatEntry) {
    val mine = entry.direction == ChatDirection.OUT
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(if (mine) MaterialTheme.colors.primaryVariant else MaterialTheme.colors.surface)
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Text(if (mine) "Tu" else "Telefon", style = MaterialTheme.typography.caption3, color = MaterialTheme.colors.onSurfaceVariant)
        Text(entry.text, style = MaterialTheme.typography.body2)
        if (mine) {
            Text(
                if (entry.delivered) "livrat" else "trimis",
                style = MaterialTheme.typography.caption3,
                color = MaterialTheme.colors.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun WearStat(value: String, label: String, modifier: Modifier = Modifier) {
    Column(
        modifier.semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            value,
            style = MaterialTheme.typography.title3.copy(fontFeatureSettings = "tnum"),
            maxLines = 1,
        )
        Text(label.uppercase(), style = MaterialTheme.typography.caption3, color = MaterialTheme.colors.onSurfaceVariant)
    }
}

@Composable
private fun ConnectionRow(state: WatchUiState) {
    val (dot, text) = when (state.bluetoothState) {
        BluetoothLink.STATE_CONNECTED -> MaterialTheme.colors.primary to "Conectat · ${state.phoneName ?: "telefon"}"
        BluetoothLink.STATE_CONNECTING -> MaterialTheme.colors.secondary to "Ma conectez la telefon…"
        else -> MaterialTheme.colors.error to "Telefon neconectat"
    }
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
        Canvas(Modifier.size(6.dp)) { drawCircle(dot) }
        Spacer(Modifier.width(6.dp))
        Text(
            text,
            style = MaterialTheme.typography.caption2,
            color = MaterialTheme.colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
    }
}

private enum class GlyphKind { Play, Pause, Stop, Link }

@Composable
private fun Glyph(kind: GlyphKind) {
    val color = LocalContentColor.current
    Canvas(Modifier.size(ChipDefaults.IconSize)) {
        val w = size.width
        val h = size.height
        when (kind) {
            GlyphKind.Play -> drawPath(
                Path().apply {
                    moveTo(w * 0.3f, h * 0.2f)
                    lineTo(w * 0.82f, h * 0.5f)
                    lineTo(w * 0.3f, h * 0.8f)
                    close()
                },
                color,
            )
            GlyphKind.Pause -> {
                drawRect(color, topLeft = Offset(w * 0.25f, h * 0.2f), size = Size(w * 0.17f, h * 0.6f))
                drawRect(color, topLeft = Offset(w * 0.58f, h * 0.2f), size = Size(w * 0.17f, h * 0.6f))
            }
            GlyphKind.Stop -> drawRect(color, topLeft = Offset(w * 0.25f, h * 0.25f), size = Size(w * 0.5f, h * 0.5f))
            GlyphKind.Link -> {
                val r = w * 0.13f
                drawCircle(color, radius = r, center = Offset(w * 0.25f, h * 0.5f))
                drawCircle(color, radius = r, center = Offset(w * 0.75f, h * 0.5f))
                drawRect(color, topLeft = Offset(w * 0.25f, h * 0.45f), size = Size(w * 0.5f, h * 0.1f))
            }
        }
    }
}
