package ro.pub.cs.systems.eim.trailbuddy.ui.record

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import ro.pub.cs.systems.eim.trailbuddy.data.local.HikeEntity
import ro.pub.cs.systems.eim.trailbuddy.domain.stats.HikeFormat
import ro.pub.cs.systems.eim.trailbuddy.tracking.TrackingStatus
import ro.pub.cs.systems.eim.trailbuddy.tracking.TrackingUiState
import ro.pub.cs.systems.eim.trailbuddy.ui.components.ActionTone
import ro.pub.cs.systems.eim.trailbuddy.ui.components.DockButton
import ro.pub.cs.systems.eim.trailbuddy.ui.components.InlineBanner
import ro.pub.cs.systems.eim.trailbuddy.ui.components.MetricChip
import ro.pub.cs.systems.eim.trailbuddy.ui.components.PillTone
import ro.pub.cs.systems.eim.trailbuddy.ui.components.PrimaryActionButton
import ro.pub.cs.systems.eim.trailbuddy.ui.components.RollingStat
import ro.pub.cs.systems.eim.trailbuddy.ui.components.StatusPill
import ro.pub.cs.systems.eim.trailbuddy.ui.components.TrackMap
import ro.pub.cs.systems.eim.trailbuddy.ui.components.defaultToneIcon
import ro.pub.cs.systems.eim.trailbuddy.ui.components.rememberReducedMotion
import ro.pub.cs.systems.eim.trailbuddy.ui.components.splitValueUnit
import ro.pub.cs.systems.eim.trailbuddy.ui.components.toneColors
import ro.pub.cs.systems.eim.trailbuddy.ui.home.HomeMapControls
import ro.pub.cs.systems.eim.trailbuddy.ui.home.HomeMapSheet
import ro.pub.cs.systems.eim.trailbuddy.ui.home.HomeSheetState
import ro.pub.cs.systems.eim.trailbuddy.ui.home.HomeSheetStop
import ro.pub.cs.systems.eim.trailbuddy.ui.home.LastHikeCard
import ro.pub.cs.systems.eim.trailbuddy.ui.home.MapEdge
import ro.pub.cs.systems.eim.trailbuddy.ui.home.NextStep
import ro.pub.cs.systems.eim.trailbuddy.ui.home.NextStepKey
import ro.pub.cs.systems.eim.trailbuddy.ui.home.NextSteps
import ro.pub.cs.systems.eim.trailbuddy.ui.home.NextStepsCard
import ro.pub.cs.systems.eim.trailbuddy.ui.home.NextStepsInput
import ro.pub.cs.systems.eim.trailbuddy.ui.home.SheetChip
import ro.pub.cs.systems.eim.trailbuddy.ui.home.StartHikeButton
import ro.pub.cs.systems.eim.trailbuddy.ui.home.WeatherChip
import ro.pub.cs.systems.eim.trailbuddy.ui.home.icon
import ro.pub.cs.systems.eim.trailbuddy.ui.home.mapCapsuleColor
import ro.pub.cs.systems.eim.trailbuddy.ui.home.rememberHomeSheetState
import ro.pub.cs.systems.eim.trailbuddy.ui.home.sheetPeekSection
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.HeroNumberStyle
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.AlertRed
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.StatUnitStyle
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TbElevation
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TbIcons
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TbMotion
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TbSize
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TbSpacing
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TbTheme
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.WarnAmber
import ro.pub.cs.systems.eim.trailbuddy.util.Intents
import kotlin.math.roundToInt

private fun requiredPermissions(): Array<String> = buildList {
    add(Manifest.permission.ACCESS_FINE_LOCATION)
    add(Manifest.permission.ACCESS_COARSE_LOCATION)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) add(Manifest.permission.POST_NOTIFICATIONS)
}.toTypedArray()

private fun notificationsAllowed(context: Context): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

@Composable
fun RecordScreen(
    onOpenHike: (String) -> Unit,
    onOpenWatch: () -> Unit = {},
    viewModel: RecordViewModel = viewModel(factory = RecordViewModel.Factory),
) {
    val tracking by viewModel.tracking.collectAsStateWithLifecycle()
    val online by viewModel.online.collectAsStateWithLifecycle()
    val pending by viewModel.pendingSync.collectAsStateWithLifecycle()
    val weather by viewModel.weather.collectAsStateWithLifecycle()
    val interrupted by viewModel.interrupted.collectAsStateWithLifecycle()
    val myPosition by viewModel.myPosition.collectAsStateWithLifecycle()
    val lastHike by viewModel.lastHike.collectAsStateWithLifecycle()
    val hikeCount by viewModel.hikeCount.collectAsStateWithLifecycle()
    val watchReadiness by viewModel.watchReadiness.collectAsStateWithLifecycle()
    val dismissedSteps by viewModel.dismissedSteps.collectAsStateWithLifecycle()
    val mapLayer by viewModel.mapLayer.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val reduced = rememberReducedMotion()
    val snackbarHostState = remember { SnackbarHostState() }

    var hasPermission by remember { mutableStateOf(viewModel.hasLocationPermission()) }
    var notificationsGranted by remember { mutableStateOf(notificationsAllowed(context)) }
    var startAfterPermission by rememberSaveable { mutableStateOf(false) }
    var explainNotifications by rememberSaveable { mutableStateOf(false) }
    var shownFinishedId by rememberSaveable { mutableStateOf<String?>(null) }

    LifecycleResumeEffect(Unit) {
        val now = viewModel.hasLocationPermission()
        if (now && !hasPermission) viewModel.refreshWeather()
        hasPermission = now
        notificationsGranted = notificationsAllowed(context)
        onPauseOrDispose { }
    }

    val showSettingsSnackbar: (String) -> Unit = { message ->
        scope.launch {
            val action = snackbarHostState.showSnackbar(message = message, actionLabel = "Setari", duration = SnackbarDuration.Long)
            if (action == SnackbarResult.ActionPerformed) {
                Intents.launch(context, Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}")))
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        hasPermission = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        notificationsGranted = notificationsAllowed(context)
        if (hasPermission) {
            viewModel.refreshWeather()
            if (startAfterPermission) {
                viewModel.start(null)
            } else if (explainNotifications && !notificationsGranted) {
                showSettingsSnackbar("Notificarile sunt oprite. Le poti porni din Setari.")
            }
        } else {
            showSettingsSnackbar("Fara locatie nu pot inregistra traseul.")
        }
        startAfterPermission = false
        explainNotifications = false
    }
    val requestPermissions: (Boolean) -> Unit = { thenStart ->
        startAfterPermission = thenStart
        explainNotifications = !thenStart
        permissionLauncher.launch(requiredPermissions())
    }

    val startHike: () -> Unit = {
        if (hasPermission && notificationsGranted) viewModel.start(null) else requestPermissions(true)
    }

    val sheetState = rememberHomeSheetState()
    val idle = tracking.status == TrackingStatus.IDLE
    var followUser by rememberSaveable { mutableStateOf(true) }
    var recenterRequest by remember { mutableIntStateOf(0) }
    var startNudge by remember { mutableIntStateOf(0) }
    var showStopSheet by rememberSaveable { mutableStateOf(false) }
    val onUserMovedMap: () -> Unit = remember { { followUser = false } }

    LaunchedEffect(Unit) {
        viewModel.checkInterrupted()
        if (hasPermission && weather is WeatherUiState.NeedsLocation) {
            viewModel.refreshWeather()
        } else if (hasPermission && myPosition == null) {
            viewModel.locateMe()
        }
    }

    var lastIdle by rememberSaveable { mutableStateOf(idle) }
    LaunchedEffect(idle) {
        if (idle != lastIdle) {
            lastIdle = idle
            followUser = true
            if (idle) showStopSheet = false
            sheetState.animateTo(HomeSheetStop.Peek, 0f, reduced)
        }
    }

    BackHandler(enabled = sheetState.stop != HomeSheetStop.Peek) {
        scope.launch { sheetState.animateTo(HomeSheetStop.Peek, 0f, reduced) }
    }

    val finishedId = tracking.lastFinishedHikeId
    LaunchedEffect(finishedId) {
        if (finishedId != null && finishedId != shownFinishedId) {
            shownFinishedId = finishedId
            val result = snackbarHostState.showSnackbar("Drumetie salvata", actionLabel = "Vezi", duration = SnackbarDuration.Long)
            if (result == SnackbarResult.ActionPerformed) onOpenHike(finishedId)
        }
    }

    val steps = remember(hasPermission, notificationsGranted, watchReadiness, hikeCount) {
        NextSteps.build(
            NextStepsInput(
                locationGranted = hasPermission,
                notificationsGranted = notificationsGranted,
                watchSupported = watchReadiness.supported,
                watchPaired = watchReadiness.paired,
                hikeCount = hikeCount,
            ),
        )
    }
    val onStep: (NextStepKey) -> Unit = { key ->
        when (key) {
            NextStepKey.PERMISSIONS -> requestPermissions(false)
            NextStepKey.WATCH -> onOpenWatch()
            NextStepKey.FIRST_HIKE -> scope.launch {
                sheetState.animateTo(HomeSheetStop.Peek, 0f, reduced)
                startNudge++
            }
        }
    }
    val openSheet: (HomeSheetStop) -> Unit = { stop -> scope.launch { sheetState.animateTo(stop, 0f, reduced) } }

    val density = LocalDensity.current
    val coveredPx by remember(sheetState) { derivedStateOf { sheetState.coveredHeightPx() } }
    val mapPadding = with(density) { PaddingValues(bottom = coveredPx.toDp()) }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { inner ->
        HomeMapSheet(
            state = sheetState,
            modifier = Modifier
                .fillMaxSize()
                .padding(inner),
            map = {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                ) {
                    TrackMap(
                        points = if (idle) emptyList() else tracking.path,
                        modifier = Modifier.fillMaxSize(),
                        follow = true,
                        showMyLocation = hasPermission,
                        contentPadding = mapPadding,
                        mapType = mapLayer.mapType,
                        myPosition = myPosition,
                        followUser = followUser,
                        recenterRequest = recenterRequest,
                        onUserMovedMap = onUserMovedMap,
                        showMyLocationButton = false,
                        pulseUserPosition = tracking.status == TrackingStatus.RECORDING,
                    )
                }
            },
            overlay = {
                val scrim = MaterialTheme.colorScheme.scrim
                Box(
                    Modifier
                        .fillMaxSize()
                        .drawBehind { drawRect(scrim, alpha = 0.3f * sheetState.expandProgress()) },
                )
                MapStatusPills(
                    idle = idle,
                    tracking = tracking,
                    online = online,
                    pending = pending,
                    hasPermission = hasPermission,
                    onRequestPermissions = { requestPermissions(false) },
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(MapEdge)
                        .widthIn(max = 240.dp),
                )
                HomeMapControls(
                    following = followUser,
                    layer = mapLayer,
                    onRecenter = {
                        if (!hasPermission) {
                            requestPermissions(false)
                        } else {
                            followUser = true
                            recenterRequest++
                            if (idle) viewModel.locateMe()
                        }
                    },
                    onLayerChange = viewModel::setMapLayer,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(MapEdge)

                        .graphicsLayer { alpha = 1f - sheetState.expandProgress() },
                )
            },
        ) {
            AnimatedContent(
                targetState = idle,
                transitionSpec = {
                    val enter = if (targetState) {
                        fadeIn(tween(TbMotion.MEDIUM, delayMillis = TbMotion.FADE_THROUGH_OUT)) +
                            slideInVertically(tween(TbMotion.LONG, easing = TbMotion.Enter)) { it / 6 }
                    } else {
                        fadeIn(tween(TbMotion.MEDIUM, delayMillis = TbMotion.FADE_THROUGH_OUT)) +
                            scaleIn(
                                tween(TbMotion.LONG, easing = TbMotion.Enter),
                                initialScale = TbMotion.FADE_THROUGH_SCALE,
                                transformOrigin = TransformOrigin(0.5f, 0f),
                            )
                    }
                    val exit = fadeOut(tween(TbMotion.FADE_THROUGH_OUT)) +
                        slideOutVertically(tween(TbMotion.MEDIUM, easing = TbMotion.Exit)) { -it / 12 }
                    (enter togetherWith exit).using(SizeTransform(clip = false))
                },
                contentAlignment = Alignment.TopCenter,
                label = "homeSheetMode",
            ) { isIdle ->
                if (isIdle) {
                    IdleSheet(
                        sheetState = sheetState,
                        active = idle,
                        weather = weather,
                        interrupted = interrupted,
                        steps = steps,
                        dismissedSteps = dismissedSteps,
                        lastHike = lastHike,
                        startNudge = startNudge,
                        expanded = sheetState.stop == HomeSheetStop.Full,
                        onStart = startHike,
                        onResumeInterrupted = startHike,
                        onFinishInterrupted = viewModel::finishInterrupted,
                        onOpenWeather = { openSheet(HomeSheetStop.Half) },
                        onRequestPermissions = { requestPermissions(false) },
                        onRefreshWeather = viewModel::refreshWeather,
                        onStep = onStep,
                        onDismissSteps = { viewModel.dismissNextSteps(NextSteps.keysToDismiss(steps)) },
                        onOpenHike = onOpenHike,
                    )
                } else {
                    RecordingSheet(
                        sheetState = sheetState,
                        active = !idle,
                        tracking = tracking,
                        onPause = viewModel::pause,
                        onResume = viewModel::resume,
                        onStopRequest = { showStopSheet = true },
                    )
                }
            }
        }
    }

    if (showStopSheet && !idle) {
        StopHikeSheet(
            tracking = tracking,
            onConfirm = {
                showStopSheet = false
                viewModel.stop()
            },
            onDismiss = { showStopSheet = false },
        )
    }
}

@Composable
private fun MapStatusPills(
    idle: Boolean,
    tracking: TrackingUiState,
    online: Boolean,
    pending: Int,
    hasPermission: Boolean,
    onRequestPermissions: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedContent(
        targetState = idle,
        transitionSpec = { fadeIn(tween(TbMotion.MEDIUM)) togetherWith fadeOut(tween(TbMotion.SHORT)) },
        contentAlignment = Alignment.TopStart,
        label = "mapPills",
        modifier = modifier,
    ) { isIdle ->
        Column(verticalArrangement = Arrangement.spacedBy(TbSpacing.xs)) {
            if (isIdle) {
                PopVisibility(!hasPermission) {
                    StatusPill(
                        "Locatia e oprita",
                        tone = PillTone.Warning,
                        icon = Icons.Filled.LocationOn,
                        elevated = true,
                        onClick = onRequestPermissions,
                    )
                }
                PopVisibility(!online) { StatusPill("Offline", tone = PillTone.Warning, elevated = true) }
                PopVisibility(pending > 0) {
                    StatusPill("$pending de sincronizat", tone = PillTone.Info, icon = TbIcons.Cloud, elevated = true)
                }
            } else {
                RecIndicator(tracking.status)

                val accuracy = tracking.lastAccuracy
                val searching = !tracking.gpsSignalLost && accuracy == null
                val (gpsText, gpsTone) = when {
                    tracking.gpsSignalLost -> "Fara GPS" to PillTone.Danger
                    accuracy != null -> "GPS ±${accuracy.roundToInt()} m" to (if (accuracy <= 15f) PillTone.Success else PillTone.Warning)
                    else -> "Caut GPS…" to PillTone.Neutral
                }
                StatusPill(gpsText, tone = gpsTone, icon = if (searching) null else TbIcons.Signal, elevated = true, pulse = searching)
                PopVisibility(!online) { StatusPill("Offline", tone = PillTone.Warning, elevated = true) }
            }
        }
    }
}

@Composable
private fun PopVisibility(visible: Boolean, content: @Composable () -> Unit) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(TbMotion.MEDIUM)) + scaleIn(tween(TbMotion.MEDIUM, easing = TbMotion.Enter), initialScale = 0.8f, transformOrigin = TransformOrigin(0f, 0.5f)),
        exit = fadeOut(tween(TbMotion.SHORT)) + scaleOut(tween(TbMotion.SHORT), targetScale = 0.8f, transformOrigin = TransformOrigin(0f, 0.5f)),
    ) {
        content()
    }
}

@Composable
private fun IdleSheet(
    sheetState: HomeSheetState,
    active: Boolean,
    weather: WeatherUiState,
    interrupted: HikeEntity?,
    steps: List<NextStep>,
    dismissedSteps: Set<String>,
    lastHike: HikeEntity?,
    startNudge: Int,
    expanded: Boolean,
    onStart: () -> Unit,
    onResumeInterrupted: () -> Unit,
    onFinishInterrupted: () -> Unit,
    onOpenWeather: () -> Unit,
    onRequestPermissions: () -> Unit,
    onRefreshWeather: () -> Unit,
    onStep: (NextStepKey) -> Unit,
    onDismissSteps: () -> Unit,
    onOpenHike: (String) -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = TbSpacing.screen),
        verticalArrangement = Arrangement.spacedBy(TbSpacing.lg),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .sheetPeekSection(sheetState, active),
            verticalArrangement = Arrangement.spacedBy(TbSpacing.md),
        ) {
            interrupted?.let { hike ->
                ActionBanner(
                    title = "Drumetie neterminata",
                    text = "„${hike.name}” s-a oprit inainte de Stop (${HikeFormat.formatDistance(hike.distanceMeters)} inregistrati). " +
                        "O poti continua sau o poti incheia acum.",
                    tone = PillTone.Info,
                ) {
                    OutlinedButton(onClick = onFinishInterrupted) { Text("Incheie") }
                    Button(onClick = onResumeInterrupted) { Text("Continua") }
                }
            }
            StartHikeButton(onClick = onStart, nudge = startNudge, modifier = Modifier.fillMaxWidth())
            Row(
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(TbSpacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                WeatherChip(
                    state = weather,
                    onOpen = onOpenWeather,
                    onRequestLocation = onRequestPermissions,
                    onRetry = onRefreshWeather,
                )
                val suggestion = NextSteps.suggestion(steps, dismissedSteps)
                AnimatedContent(
                    targetState = suggestion,
                    contentKey = { it?.key },
                    transitionSpec = { fadeIn(tween(TbMotion.MEDIUM)) togetherWith fadeOut(tween(TbMotion.SHORT)) },
                    label = "nextStepChip",
                ) { step ->
                    if (step != null) {
                        SheetChip(
                            text = step.title,
                            onClick = { onStep(step.key) },
                            tone = PillTone.Brand,
                            leading = { Icon(step.key.icon(), contentDescription = null, modifier = Modifier.size(18.dp)) },
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = NextSteps.isVisible(steps, dismissedSteps),
            enter = fadeIn(tween(TbMotion.MEDIUM)) + expandVertically(tween(TbMotion.LONG, easing = TbMotion.Enter)),
            exit = fadeOut(tween(TbMotion.SHORT)) + shrinkVertically(tween(TbMotion.MEDIUM, easing = TbMotion.Exit)),
        ) {
            NextStepsCard(steps = steps, onStep = onStep, onDismiss = onDismissSteps)
        }

        WeatherCard(
            state = weather,
            onRefresh = onRefreshWeather,
            onRequestLocation = onRequestPermissions,
            autoExpand = expanded,
        )

        lastHike?.let { hike ->
            LastHikeCard(hike = hike, onOpen = { onOpenHike(hike.id) })
        }
    }
}

@Composable
private fun RecordingSheet(
    sheetState: HomeSheetState,
    active: Boolean,
    tracking: TrackingUiState,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStopRequest: () -> Unit,
) {
    val recording = tracking.status == TrackingStatus.RECORDING
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = TbSpacing.screen),
        verticalArrangement = Arrangement.spacedBy(TbSpacing.lg),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .sheetPeekSection(sheetState, active),
            verticalArrangement = Arrangement.spacedBy(TbSpacing.md),
        ) {
            AnimatedVisibility(visible = tracking.gpsSignalLost, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                InlineBanner(
                    text = "Semnal GPS pierdut. Continui sa caut; punctele lipsa nu se aduna la distanta.",
                    tone = PillTone.Warning,
                )
            }

            Column(
                Modifier.pausedPulse(paused = !recording),
                verticalArrangement = Arrangement.spacedBy(TbSpacing.md),
            ) {
                ElapsedTimeHero(tracking, recording)
                LiveStatsGrid(tracking)
            }

            RecordingControls(
                recording = recording,
                onPause = onPause,
                onResume = onResume,
                onStopRequest = onStopRequest,
            )
        }

        if (tracking.hikeName.isNotBlank()) {
            Text(
                tracking.hikeName,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(TbSpacing.lg),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MetricChip(
                tracking.currentAltitude?.let { "Altitudine ${HikeFormat.formatElevation(it)}" } ?: "Altitudine –",
                icon = TbIcons.Mountain,
            )
        }
    }
}

@Composable
private fun RecordingControls(
    recording: Boolean,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStopRequest: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.Bottom,
    ) {
        DockButton(
            icon = TbIcons.Stop,
            label = "Stop",
            onClick = onStopRequest,
            container = TbTheme.status.danger,
            contentColor = TbTheme.status.onDanger,
        )
        AnimatedContent(
            targetState = recording,
            transitionSpec = {
                (fadeIn(tween(TbMotion.MEDIUM)) + scaleIn(tween(TbMotion.MEDIUM, easing = TbMotion.Enter), initialScale = 0.8f)) togetherWith
                    (fadeOut(tween(TbMotion.SHORT)) + scaleOut(tween(TbMotion.SHORT), targetScale = 0.8f))
            },
            label = "pauseResume",
        ) { isRecording ->
            if (isRecording) {
                DockButton(
                    icon = TbIcons.Pause,
                    label = "Pauza",
                    onClick = onPause,
                    size = TbSize.dockButtonPrimary,
                    container = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    elevated = true,
                )
            } else {
                DockButton(
                    icon = Icons.Filled.PlayArrow,
                    label = "Continua",
                    onClick = onResume,
                    size = TbSize.dockButtonPrimary,
                    container = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    elevated = true,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StopHikeSheet(tracking: TrackingUiState, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val closeThen: (() -> Unit) -> Unit = { after ->
        scope.launch { sheetState.hide() }.invokeOnCompletion { if (!sheetState.isVisible) after() }
    }
    val elapsed = remember { HikeFormat.formatDuration(tracking.timer.elapsedMs(System.currentTimeMillis())) }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(start = TbSpacing.screen, end = TbSpacing.screen, bottom = TbSpacing.xl),
            verticalArrangement = Arrangement.spacedBy(TbSpacing.lg),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val danger = toneColors(PillTone.Danger)
                Box(
                    Modifier
                        .size(48.dp)
                        .background(danger.container, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(TbIcons.Flag, contentDescription = null, tint = danger.accent, modifier = Modifier.size(24.dp))
                }
                Spacer(Modifier.width(TbSpacing.md))
                Column {
                    Text("Inchei drumetia?", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Traseul se salveaza pe telefon si se sincronizeaza in cloud cand ai internet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.medium)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .padding(TbSpacing.md),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                MetricChip(HikeFormat.formatDistance(tracking.distanceMeters), icon = TbIcons.Route)
                MetricChip(elapsed, icon = TbIcons.Clock)
                MetricChip(HikeFormat.formatElevation(tracking.elevationGainMeters), icon = TbIcons.ElevationGain)
            }
            PrimaryActionButton(
                text = "Incheie si salveaza",
                onClick = { closeThen(onConfirm) },
                icon = TbIcons.Stop,
                tone = ActionTone.Danger,
                large = true,
            )
            PrimaryActionButton(
                text = "Mai merg",
                onClick = { closeThen(onDismiss) },
                tone = ActionTone.Outline,
            )
        }
    }
}

@Composable
private fun ElapsedTimeHero(tracking: TrackingUiState, recording: Boolean) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(recording) {
        now = System.currentTimeMillis()
        while (recording) {
            delay(1_000)
            now = System.currentTimeMillis()
        }
    }

    RollingStat(
        value = HikeFormat.formatDuration(tracking.timer.elapsedMs(now)),
        label = if (recording) "Timp activ" else "Timp activ · pauza",
        valueStyle = HeroNumberStyle,
        unitStyle = HeroUnitStyle,
        icon = TbIcons.Clock,
        horizontalAlignment = Alignment.CenterHorizontally,
        valueColor = if (recording) Color.Unspecified else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.fillMaxWidth(),
    )
}

private val HeroUnitStyle = StatUnitStyle.copy(fontSize = 22.sp, lineHeight = 26.sp)

@Composable
private fun LiveStatsGrid(tracking: TrackingUiState) {
    val pace = HikeFormat.paceSecondsPerKm(tracking.distanceMeters, tracking.movingTimeMs)
    val (distanceValue, distanceUnit) = splitValueUnit(HikeFormat.formatDistance(tracking.distanceMeters))
    val (gainValue, gainUnit) = splitValueUnit(HikeFormat.formatElevation(tracking.elevationGainMeters))
    val divider = MaterialTheme.colorScheme.outlineVariant
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        RollingStat(
            value = distanceValue,
            unit = distanceUnit,
            label = "Distanta",
            icon = TbIcons.Route,
            modifier = Modifier.weight(1f),
        )
        Box(Modifier.width(1.dp).height(40.dp).background(divider))
        RollingStat(
            value = HikeFormat.formatPace(pace),
            unit = "/km",
            label = "Ritm",
            icon = TbIcons.Gauge,
            modifier = Modifier
                .weight(1f)
                .padding(start = TbSpacing.md),
        )
        Box(Modifier.width(1.dp).height(40.dp).background(divider))
        RollingStat(
            value = gainValue,
            unit = gainUnit,
            label = "Urcare",
            icon = TbIcons.ElevationGain,
            modifier = Modifier
                .weight(1f)
                .padding(start = TbSpacing.md),
        )
    }
}

private fun Modifier.pausedPulse(paused: Boolean): Modifier = composed {
    val reduced = rememberReducedMotion()
    val dim by animateFloatAsState(
        targetValue = if (paused) 1f else 0f,
        animationSpec = tween(TbMotion.LONG, easing = TbMotion.Standard),
        label = "pauseDim",
    )
    val wave: State<Float> = if (paused && !reduced) {
        rememberInfiniteTransition(label = "pausePulse").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(1_400, easing = TbMotion.Standard), RepeatMode.Reverse),
            label = "pauseWave",
        )
    } else {
        remember { mutableFloatStateOf(0f) }
    }
    graphicsLayer {
        alpha = 1f - dim * (0.5f - 0.25f * wave.value)
    }
}

@Composable
private fun ActionBanner(
    title: String,
    text: String,
    tone: PillTone,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit,
) {
    val colors = toneColors(tone)
    Column(
        modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(colors.container)
            .padding(TbSpacing.md),
        verticalArrangement = Arrangement.spacedBy(TbSpacing.sm),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(TbSpacing.md)) {
            defaultToneIcon(tone)?.let { icon ->
                Icon(icon, contentDescription = null, tint = colors.accent, modifier = Modifier.size(22.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = colors.content)
                Text(text, style = MaterialTheme.typography.bodyMedium, color = colors.content)
            }
        }
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(TbSpacing.sm, Alignment.End),
            content = actions,
        )
    }
}

@Composable
private fun RecIndicator(status: TrackingStatus, modifier: Modifier = Modifier) {
    val recording = status == TrackingStatus.RECORDING
    val transition = rememberInfiniteTransition(label = "rec")
    val pulse by transition.animateFloat(
        initialValue = 1f,
        targetValue = 0.2f,
        animationSpec = infiniteRepeatable(tween(TbMotion.NUMBER), RepeatMode.Reverse),
        label = "recPulse",
    )
    Row(
        modifier
            .shadow(TbElevation.raised, CircleShape)
            .clip(CircleShape)
            .background(mapCapsuleColor())
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(10.dp)
                .graphicsLayer { alpha = if (recording) pulse else 1f }
                .background(if (recording) AlertRed else WarnAmber, CircleShape),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            if (recording) "REC" else "PAUZA",
            color = MaterialTheme.colorScheme.inverseOnSurface,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
        )
    }
}
