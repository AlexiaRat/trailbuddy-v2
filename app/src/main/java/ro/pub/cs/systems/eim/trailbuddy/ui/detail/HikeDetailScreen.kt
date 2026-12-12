package ro.pub.cs.systems.eim.trailbuddy.ui.detail

import android.widget.Toast
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ro.pub.cs.systems.eim.trailbuddy.BuildConfig
import kotlinx.coroutines.launch
import ro.pub.cs.systems.eim.trailbuddy.data.local.HikeEntity
import ro.pub.cs.systems.eim.trailbuddy.domain.model.TrackPoint
import ro.pub.cs.systems.eim.trailbuddy.domain.places.PlaceNames
import ro.pub.cs.systems.eim.trailbuddy.domain.stats.HikeFormat
import ro.pub.cs.systems.eim.trailbuddy.domain.sync.LocalSyncState
import ro.pub.cs.systems.eim.trailbuddy.ui.components.ActionTone
import ro.pub.cs.systems.eim.trailbuddy.ui.components.ConfirmSheet
import ro.pub.cs.systems.eim.trailbuddy.ui.components.ElevationChart
import ro.pub.cs.systems.eim.trailbuddy.ui.components.EmptyState
import ro.pub.cs.systems.eim.trailbuddy.ui.components.FloatingMapButton
import ro.pub.cs.systems.eim.trailbuddy.ui.components.MapStatsSheet
import ro.pub.cs.systems.eim.trailbuddy.ui.components.MetricChip
import ro.pub.cs.systems.eim.trailbuddy.ui.components.PillTone
import ro.pub.cs.systems.eim.trailbuddy.ui.components.PrimaryActionButton
import ro.pub.cs.systems.eim.trailbuddy.ui.components.SectionHeader
import ro.pub.cs.systems.eim.trailbuddy.ui.components.SkeletonBlock
import ro.pub.cs.systems.eim.trailbuddy.ui.components.StatBlock
import ro.pub.cs.systems.eim.trailbuddy.ui.components.StatGrid
import ro.pub.cs.systems.eim.trailbuddy.ui.components.StatItem
import ro.pub.cs.systems.eim.trailbuddy.ui.components.StatSize
import ro.pub.cs.systems.eim.trailbuddy.ui.components.StatusPill
import ro.pub.cs.systems.eim.trailbuddy.ui.components.TextInputSheet
import ro.pub.cs.systems.eim.trailbuddy.ui.components.TrackMap
import ro.pub.cs.systems.eim.trailbuddy.ui.components.popIn
import ro.pub.cs.systems.eim.trailbuddy.ui.components.rememberCountUpProgress
import ro.pub.cs.systems.eim.trailbuddy.ui.components.revealFromStart
import ro.pub.cs.systems.eim.trailbuddy.ui.components.splitValueUnit
import ro.pub.cs.systems.eim.trailbuddy.ui.components.staggeredAppear
import ro.pub.cs.systems.eim.trailbuddy.ui.components.statItem
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TbIcons
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TbRadius
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TbSize
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TbSpacing
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TbTheme
import ro.pub.cs.systems.eim.trailbuddy.util.Intents
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun HikeDetailScreen(
    onBack: () -> Unit,
    viewModel: HikeDetailViewModel = viewModel(factory = HikeDetailViewModel.Factory),
) {
    val hike by viewModel.hike.collectAsStateWithLifecycle()
    val hikeLoaded by viewModel.hikeLoaded.collectAsStateWithLifecycle()
    val points by viewModel.points.collectAsStateWithLifecycle()
    val loading by viewModel.loading.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var showRename by rememberSaveable { mutableStateOf(false) }
    var showDelete by rememberSaveable { mutableStateOf(false) }

    val drawProgress = remember { Animatable(0f) }
    LaunchedEffect(points.size) {
        if (points.size >= 2) {
            drawProgress.snapTo(0f)
            drawProgress.animateTo(1f, tween(durationMillis = 1_500, easing = FastOutSlowInEasing))
        }
    }

    val share: () -> Unit = { Intents.launch(context, Intents.shareText(viewModel.shareSummary())) }
    val exportScope = rememberCoroutineScope()
    val exportGpx: () -> Unit = {
        exportScope.launch {
            val file = viewModel.exportGpx()
            if (file != null) {
                Intents.launch(context, Intents.shareGpx(context, file))
            } else {
                Toast.makeText(context, "Nu am putut exporta traseul", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val sheetScroll = rememberScrollState()

    val countUp = rememberCountUpProgress(key = hike?.id)

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        val current = hike
        when {
            loading || (current == null && !hikeLoaded) -> Box(Modifier.fillMaxSize()) {
                DetailSkeleton()
                BackButton(onBack, Modifier.align(Alignment.TopStart))
            }

            current == null -> Box(Modifier.fillMaxSize()) {
                EmptyState(
                    title = "Drumetia nu mai exista",
                    message = "A fost stearsa de pe acest telefon sau de pe alt dispozitiv conectat la contul tau.",
                    icon = TbIcons.Mountain,
                    modifier = Modifier.align(Alignment.Center),
                    action = {
                        PrimaryActionButton("Inapoi", onClick = onBack, tone = ActionTone.Outline, fillWidth = false)
                    },
                )
                BackButton(onBack, Modifier.align(Alignment.TopStart))
            }

            else -> MapStatsSheet(
                scrollState = sheetScroll,
                map = {
                    DetailMap(
                        points = points,
                        progress = drawProgress.value,
                        modifier = Modifier.fillMaxSize(),
                        startLabel = current.startPlace,
                        endLabel = current.endPlace,
                        parallax = { sheetScroll.value.toFloat() },
                    )

                    val veil = MaterialTheme.colorScheme.surface
                    Box(
                        Modifier
                            .matchParentSize()
                            .drawBehind {
                                val fade = (sheetScroll.value / 900f).coerceIn(0f, 1f)
                                if (fade > 0f) drawRect(veil.copy(alpha = 0.45f * fade))
                            },
                    )
                },
                mapOverlay = {
                    BackButton(onBack, Modifier.align(Alignment.TopStart).popIn(delayMillis = 100))
                    Row(
                        Modifier
                            .align(Alignment.TopEnd)
                            .statusBarsPadding()
                            .padding(TbSpacing.lg),
                        horizontalArrangement = Arrangement.spacedBy(TbSpacing.sm),
                    ) {
                        FloatingMapButton(
                            Icons.Filled.Share,
                            contentDescription = "Partajeaza",
                            onClick = share,
                            modifier = Modifier.popIn(delayMillis = 180),
                        )
                        FloatingMapButton(
                            Icons.Filled.Edit,
                            contentDescription = "Redenumeste",
                            onClick = { showRename = true },
                            modifier = Modifier.popIn(delayMillis = 240),
                        )
                    }
                },
            ) {
                SheetContent(
                    hike = current,
                    countUp = countUp,
                    points = points,
                    canSync = viewModel.canSync,
                    onShare = share,
                    onExportGpx = exportGpx,
                    onOpenInMaps = { start ->
                        Intents.launch(context, Intents.openInMaps(start.latitude, start.longitude, "Start: ${current.name}"))
                    },
                    onDelete = { showDelete = true },
                )
            }
        }
    }

    if (showRename) {
        TextInputSheet(
            title = "Redenumeste drumetia",
            initialValue = hike?.name.orEmpty(),
            label = "Nume",
            confirmText = "Salveaza",
            icon = Icons.Filled.Edit,
            onConfirm = viewModel::rename,
            onDismiss = { showRename = false },
        )
    }

    if (showDelete) {
        ConfirmSheet(
            title = "Stergi drumetia?",
            message = "Se sterge de pe telefon si, la urmatoarea sincronizare, si din cloud.",
            confirmText = "Sterge",
            icon = Icons.Filled.Delete,
            destructive = true,
            onConfirm = { viewModel.delete(onDeleted = onBack) },
            onDismiss = { showDelete = false },
        )
    }
}

@Composable
private fun BackButton(onBack: () -> Unit, modifier: Modifier = Modifier) {
    FloatingMapButton(
        icon = Icons.AutoMirrored.Filled.ArrowBack,
        contentDescription = "Inapoi",
        onClick = onBack,
        modifier = modifier.statusBarsPadding().padding(TbSpacing.lg),
    )
}

@Composable
private fun DetailMap(
    points: List<TrackPoint>,
    progress: Float,
    modifier: Modifier = Modifier,
    startLabel: String? = null,
    endLabel: String? = null,
    parallax: () -> Float = { 0f },
) {
    if (BuildConfig.HAS_MAPS_KEY) {
        TrackMap(
            points = points,
            follow = false,
            progress = progress,
            modifier = modifier,
            startLabel = startLabel,
            endLabel = endLabel,

            contentPadding = PaddingValues(bottom = TbRadius.lg),
        )
    } else {
        Box(modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh)) {
            TrackMap(
                points = points,
                follow = false,
                progress = progress,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val shift = (parallax() * 0.35f).coerceAtMost(size.height * 0.25f)
                        translationY = -shift
                        alpha = 1f - (shift / (size.height * 0.25f).coerceAtLeast(1f)) * 0.3f
                    }
                    .statusBarsPadding()
                    .padding(top = TbSize.floatingButton, bottom = TbRadius.lg),
            )
        }
    }
}

@Composable
private fun DetailSkeleton() {
    Column(
        Modifier
            .fillMaxSize()
            .semantics { contentDescription = "Se incarca drumetia" },
    ) {
        SkeletonBlock(
            Modifier
                .fillMaxWidth()
                .fillMaxHeight(TbSize.MAP_HEADER_FRACTION),
            shape = RectangleShape,
        )
        Column(
            Modifier.padding(horizontal = TbSpacing.screen, vertical = TbSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(TbSpacing.lg),
        ) {
            SkeletonBlock(Modifier.fillMaxWidth(0.65f).height(28.dp))
            SkeletonBlock(Modifier.fillMaxWidth(0.45f).height(16.dp))
            SkeletonBlock(Modifier.width(180.dp).height(56.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(TbSpacing.lg)) {
                SkeletonBlock(Modifier.weight(1f).height(44.dp))
                SkeletonBlock(Modifier.weight(1f).height(44.dp))
            }
            SkeletonBlock(
                Modifier
                    .fillMaxWidth()
                    .height(160.dp),
                shape = MaterialTheme.shapes.large,
            )
        }
    }
}

@Composable
private fun ColumnScope.SheetContent(
    hike: HikeEntity,
    countUp: State<Float>,
    points: List<TrackPoint>,
    canSync: Boolean,
    onShare: () -> Unit,
    onExportGpx: () -> Unit,
    onOpenInMaps: (TrackPoint) -> Unit,
    onDelete: () -> Unit,
) {
    val meta = remember(hike.startTime, hike.endTime) { detailMeta(hike, ZoneId.systemDefault()) }
    Column(verticalArrangement = Arrangement.spacedBy(TbSpacing.xs), modifier = Modifier.staggeredAppear(0)) {
        Text(hike.name, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })
        Text(meta, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        val route = remember(hike.startPlace, hike.endPlace, points.size) { routeText(hike, points) }
        if (route != null) {
            Text(route, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
        }
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(TbSpacing.md),
        modifier = Modifier.staggeredAppear(1),
    ) {
        val synced = hike.syncState == LocalSyncState.SYNCED
        StatusPill(
            text = when {
                !canSync -> "Doar pe telefon"
                synced -> "Sincronizata"
                else -> "Nesincronizata"
            },
            tone = when {
                !canSync -> PillTone.Neutral
                synced -> PillTone.Success
                else -> PillTone.Warning
            },
            icon = if (canSync && synced) TbIcons.Cloud else null,
        )
        MetricChip(gpsPointsText(hike.pointCount), icon = TbIcons.Signal)
    }

    DetailStats(hike, countUp)

    SectionHeader("Profil de altitudine", modifier = Modifier.staggeredAppear(4))
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .staggeredAppear(5),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        ElevationChart(
            points = points,
            modifier = Modifier
                .padding(TbSpacing.lg)
                .fillMaxWidth()
                .height(160.dp)
                .revealFromStart(key = points.size, durationMillis = 1_300, delayMillis = 300),
            color = TbTheme.status.elevation,
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(TbSpacing.sm), modifier = Modifier.staggeredAppear(6)) {
        Row(horizontalArrangement = Arrangement.spacedBy(TbSpacing.sm), modifier = Modifier.fillMaxWidth()) {
            PrimaryActionButton(
                text = "Partajeaza",
                onClick = onShare,
                tone = ActionTone.Outline,
                modifier = Modifier.weight(1f),
            )
            val start = points.firstOrNull()
            if (start != null) {
                PrimaryActionButton(
                    text = "Vezi in Maps",
                    onClick = { onOpenInMaps(start) },
                    tone = ActionTone.Outline,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        PrimaryActionButton(
            text = "Exporta GPX",
            onClick = onExportGpx,
            tone = ActionTone.Outline,
            modifier = Modifier.fillMaxWidth(),
        )
    }

    TextButton(
        onClick = onDelete,
        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
        modifier = Modifier.align(Alignment.CenterHorizontally),
    ) {
        Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text("Sterge drumetia")
    }

    Spacer(Modifier.navigationBarsPadding())
}

@Composable
private fun DetailStats(hike: HikeEntity, progress: State<Float>) {
    val f = progress.value.coerceIn(0f, 1f)
    val (distanceValue, distanceUnit) = splitValueUnit(HikeFormat.formatDistance(hike.distanceMeters * f))
    StatBlock(
        value = distanceValue,
        label = "Distanta",
        unit = distanceUnit,
        size = StatSize.Hero,
        icon = TbIcons.Route,
        modifier = Modifier.staggeredAppear(2),
    )

    val paceSeconds = HikeFormat.paceSecondsPerKm(hike.distanceMeters, hike.movingTimeMs)
    StatGrid(
        stats = listOf(
            statItem("Timp in miscare", HikeFormat.formatDuration((hike.movingTimeMs * f).toLong()), TbIcons.Clock),
            StatItem(
                label = "Ritm mediu",
                value = HikeFormat.formatPace(paceSeconds),
                unit = if (paceSeconds != null) "/km" else null,
                icon = TbIcons.Gauge,
            ),
            statItem("Urcare", HikeFormat.formatElevation(hike.elevationGainMeters * f), TbIcons.ElevationGain),
            statItem("Coborare", HikeFormat.formatElevation(hike.elevationLossMeters * f)),
        ),
        columns = 2,
        size = StatSize.Large,
        modifier = Modifier.staggeredAppear(3),
    )

    val speed = String.format(RO, "%.1f", HikeFormat.speedKmh(hike.distanceMeters, hike.movingTimeMs))
    StatGrid(
        stats = listOf(
            statItem("Timp activ", HikeFormat.formatDuration((hike.activeTimeMs * f).toLong())),
            hike.maxAltitude?.let { statItem("Alt. max.", HikeFormat.formatElevation(it * f)) }
                ?: StatItem(label = "Alt. max.", value = "–"),
            StatItem(label = "Viteza medie", value = speed, unit = "km/h"),
        ),
        columns = 3,
        size = StatSize.Small,
        modifier = Modifier.staggeredAppear(3),
    )
}

private val RO: Locale = Locale.forLanguageTag("ro-RO")
private val DAY_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", RO)
private val TIME_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm", RO)

internal fun gpsPointsText(count: Int): String = when {
    count == 1 -> "1 punct GPS"
    count >= 20 && (count % 100 == 0 || count % 100 >= 20) -> "$count de puncte GPS"
    else -> "$count puncte GPS"
}

internal fun routeText(hike: HikeEntity, points: List<TrackPoint>): String? {
    val first = points.firstOrNull()
    val last = points.lastOrNull()
    return PlaceNames.routeLabel(
        start = hike.startPlace,
        end = hike.endPlace,
        startCoordinates = first?.let { it.latitude to it.longitude },
        endCoordinates = last?.let { it.latitude to it.longitude },
    )
}

internal fun detailMeta(hike: HikeEntity, zone: ZoneId): String {
    val start = Instant.ofEpochMilli(hike.startTime).atZone(zone)
    val day = DAY_FORMAT.format(start).replaceFirstChar { it.uppercase() }
    val end = hike.endTime?.let { Instant.ofEpochMilli(it).atZone(zone) }
    val time = if (end != null) "${TIME_FORMAT.format(start)}–${TIME_FORMAT.format(end)}" else TIME_FORMAT.format(start)
    return "$day · $time"
}
