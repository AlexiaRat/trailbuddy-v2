package ro.pub.cs.systems.eim.trailbuddy.ui.history

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxState
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import ro.pub.cs.systems.eim.trailbuddy.data.local.HikeEntity
import ro.pub.cs.systems.eim.trailbuddy.domain.places.PlaceNames
import ro.pub.cs.systems.eim.trailbuddy.domain.stats.HikeFormat
import ro.pub.cs.systems.eim.trailbuddy.domain.sync.LocalSyncState
import ro.pub.cs.systems.eim.trailbuddy.ui.components.ActionTone
import ro.pub.cs.systems.eim.trailbuddy.ui.components.ActivityCard
import ro.pub.cs.systems.eim.trailbuddy.ui.components.ChipGroupDivider
import ro.pub.cs.systems.eim.trailbuddy.ui.components.ChipScrollRow
import ro.pub.cs.systems.eim.trailbuddy.ui.components.DropdownChip
import ro.pub.cs.systems.eim.trailbuddy.ui.components.EmptyState
import ro.pub.cs.systems.eim.trailbuddy.ui.components.GrowingBarChart
import ro.pub.cs.systems.eim.trailbuddy.ui.components.PillTone
import ro.pub.cs.systems.eim.trailbuddy.ui.components.PrimaryActionButton
import ro.pub.cs.systems.eim.trailbuddy.ui.components.RollingNumberText
import ro.pub.cs.systems.eim.trailbuddy.ui.components.RollingStat
import ro.pub.cs.systems.eim.trailbuddy.ui.components.SearchField
import ro.pub.cs.systems.eim.trailbuddy.ui.components.SelectableChip
import ro.pub.cs.systems.eim.trailbuddy.ui.components.SkeletonBlock
import ro.pub.cs.systems.eim.trailbuddy.ui.components.SlidingSegmentedSelector
import ro.pub.cs.systems.eim.trailbuddy.ui.components.SortLinesIcon
import ro.pub.cs.systems.eim.trailbuddy.ui.components.StatGrid
import ro.pub.cs.systems.eim.trailbuddy.ui.components.StatSize
import ro.pub.cs.systems.eim.trailbuddy.ui.components.StatusPill
import ro.pub.cs.systems.eim.trailbuddy.ui.components.TrailMark
import ro.pub.cs.systems.eim.trailbuddy.ui.components.TrailMarker
import ro.pub.cs.systems.eim.trailbuddy.ui.components.rememberReducedMotion
import ro.pub.cs.systems.eim.trailbuddy.ui.components.splitValueUnit
import ro.pub.cs.systems.eim.trailbuddy.ui.components.staggeredAppear
import ro.pub.cs.systems.eim.trailbuddy.ui.components.statItem
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.HeroNumberStyle
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.OverlineStyle
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.StatUnitStyle
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TbIcons
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TbMotion
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TbSpacing
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import kotlin.math.abs

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HistoryScreen(
    onOpenHike: (String) -> Unit,
    viewModel: HistoryViewModel = viewModel(factory = HistoryViewModel.Factory),
) {
    val hikes by viewModel.hikes.collectAsStateWithLifecycle()
    val pending by viewModel.pendingSync.collectAsStateWithLifecycle()
    val syncing by viewModel.syncing.collectAsStateWithLifecycle()
    val online by viewModel.online.collectAsStateWithLifecycle()
    val refreshing by viewModel.refreshing.collectAsStateWithLifecycle()
    val hidden by viewModel.hiddenIds.collectAsStateWithLifecycle()

    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val reduced = rememberReducedMotion()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.messages.collect { snackbar.showSnackbar(it) }
    }

    var periodIndex by rememberSaveable { mutableIntStateOf(HistoryPeriod.MONTH.ordinal) }
    val period = HistoryPeriod.entries[periodIndex.coerceIn(0, HistoryPeriod.entries.lastIndex)]
    var query by rememberSaveable(stateSaver = HistoryQuerySaver) { mutableStateOf(HistoryQuery()) }

    val zone = remember { ZoneId.systemDefault() }

    val today = LocalDate.now(zone)

    val all = remember(hikes, hidden) {
        hikes?.let { list -> if (hidden.isEmpty()) list else list.filterNot { it.id in hidden } }
    }
    val results = remember(all, query, today) { all?.let { filterHikes(it, query, today, zone) } }
    val summary = remember(all, period, today) { all?.let { summarizePeriod(it, period, today, zone) } }

    val grouped = query.sort == HikeSort.RECENT
    val months = remember(results, grouped) {
        if (grouped) results?.let { groupByMonth(it, zone) }.orEmpty() else emptyList()
    }
    val resultsDistance = remember(results) { results?.sumOf { it.distanceMeters } ?: 0.0 }

    var introDone by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(hikes != null) {
        if (hikes != null && !introDone) {
            delay(900)
            introDone = true
        }
    }

    val listState = rememberLazyListState()
    var toolsCollapsed by remember { mutableStateOf(false) }
    var searchFocused by remember { mutableStateOf(false) }
    val atTop by remember {
        derivedStateOf { listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0 }
    }
    val density = LocalDensity.current
    val quickReturn = remember(density) {
        QuickReturnConnection(thresholdPx = with(density) { QuickReturnThreshold.toPx() }) { collapse ->
            if (collapse != toolsCollapsed) {
                if (collapse) focusManager.clearFocus()
                toolsCollapsed = collapse
            }
        }
    }
    val showTools = all?.isNotEmpty() == true && (!toolsCollapsed || atTop || searchFocused)

    val clearFilters: () -> Unit = {
        haptics.performHapticFeedback(HapticFeedbackType.ToggleOff)
        focusManager.clearFocus()
        query = query.cleared()
    }

    val deleteWithUndo: (HikeEntity) -> Unit = { hike ->
        viewModel.hideForDelete(hike.id)
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            var undone = false
            try {
                undone = snackbar.showSnackbar(
                    message = "Ai sters „${hike.name}”",
                    actionLabel = "Anuleaza",
                    duration = SnackbarDuration.Long,
                ) == SnackbarResult.ActionPerformed
            } finally {
                if (undone) viewModel.undoDelete(hike.id) else viewModel.commitDelete(hike.id)
            }
        }
    }

    val hikeCard: @Composable (Int, HikeEntity, Modifier) -> Unit = { index, hike, modifier ->

        SwipeableHikeCard(
            hike = hike,
            showSyncState = viewModel.canSync,
            onOpen = { onOpenHike(hike.id) },
            onDelete = { deleteWithUndo(hike) },
            modifier = modifier.then(if (introDone) Modifier else Modifier.staggeredAppear(index)),
        )
    }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Text(
                "Istoric",
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier
                    .padding(start = TbSpacing.screen, end = TbSpacing.screen, top = TbSpacing.lg)
                    .semantics { heading() },
            )
            AnimatedVisibility(
                visible = showTools,
                enter = if (reduced) EnterTransition.None else expandVertically(tween(TbMotion.MEDIUM, easing = TbMotion.Enter)) + fadeIn(tween(TbMotion.MEDIUM)),
                exit = if (reduced) ExitTransition.None else shrinkVertically(tween(TbMotion.MEDIUM)) + fadeOut(tween(TbMotion.SHORT)),
            ) {
                HistoryTools(
                    query = query,
                    onQueryChange = { query = it },
                    onSearchFocus = { searchFocused = it },
                )
            }
            RefreshableList(
                enabled = viewModel.canSync,
                refreshing = refreshing,
                onRefresh = {
                    haptics.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
                    viewModel.refresh()
                },
                modifier = Modifier
                    .weight(1f)
                    .nestedScroll(quickReturn),
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = TbSpacing.screen,
                        end = TbSpacing.screen,
                        top = TbSpacing.sm,
                        bottom = TbSpacing.lg,
                    ),
                    verticalArrangement = Arrangement.spacedBy(TbSpacing.md),
                ) {
                    item(key = "sync", contentType = "sync") {
                        SyncRow(
                            canSync = viewModel.canSync,
                            online = online,
                            syncing = syncing,
                            pending = pending,
                            onSync = viewModel::syncNow,
                        )
                    }

                    when {
                        all == null -> item(key = "loading", contentType = "loading") {
                            HistorySkeleton()
                        }

                        all.isEmpty() -> item(key = "empty", contentType = "empty") {
                            EmptyState(
                                title = "Nicio drumetie inca",
                                message = "Porneste primul traseu din tab-ul Traseu. Drumetiile se salveaza pe telefon " +
                                    "si apar aici chiar si fara internet.",
                                icon = TbIcons.Mountain,
                            )
                        }

                        else -> {
                            val found = results.orEmpty()
                            if (!query.narrowsResults) {
                                summary?.let { s ->
                                    item(key = "summary", contentType = "summary") {
                                        SummaryCard(
                                            summary = s,
                                            selectedIndex = period.ordinal,
                                            onSelect = { periodIndex = it },
                                            modifier = Modifier
                                                .animateItem()
                                                .then(if (introDone) Modifier else Modifier.staggeredAppear(0)),
                                        )
                                    }
                                }
                            } else if (found.isNotEmpty()) {
                                item(key = "results", contentType = "results") {
                                    ResultsRow(
                                        count = found.size,
                                        distanceMeters = resultsDistance,
                                        onClear = clearFilters,
                                        modifier = Modifier.animateItem(),
                                    )
                                }
                            }

                            when {
                                found.isEmpty() -> item(key = "no-results", contentType = "empty") {
                                    EmptyState(
                                        title = "Niciun traseu gasit",
                                        message = if (query.text.isNotBlank()) {
                                            "Nimic pentru „${query.text.trim()}” cu filtrele alese. " +
                                                "Incearca alt cuvant sau sterge filtrele."
                                        } else {
                                            "Nicio drumetie nu se potriveste filtrelor alese."
                                        },
                                        icon = TbIcons.Route,
                                        modifier = Modifier.animateItem(),
                                        action = {
                                            PrimaryActionButton(
                                                text = "Sterge filtrele",
                                                onClick = clearFilters,
                                                tone = ActionTone.Tonal,
                                                fillWidth = false,
                                            )
                                        },
                                    )
                                }

                                grouped -> {
                                    var position = 1
                                    months.forEach { (month, monthHikes) ->

                                        stickyHeader(key = "month-$month", contentType = "month") {
                                            MonthHeader(month, monthHikes)
                                        }
                                        val firstIndex = position
                                        position += monthHikes.size
                                        itemsIndexed(monthHikes, key = { _, hike -> hike.id }, contentType = { _, _ -> "hike" }) { index, hike ->
                                            hikeCard(firstIndex + index, hike, Modifier.animateItem())
                                        }
                                    }
                                }

                                else -> itemsIndexed(found, key = { _, hike -> hike.id }, contentType = { _, _ -> "hike" }) { index, hike ->
                                    hikeCard(1 + index, hike, Modifier.animateItem())
                                }
                            }
                        }
                    }
                }
            }
        }

        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(TbSpacing.screen))
    }
}

private val QuickReturnThreshold: Dp = 24.dp

private class QuickReturnConnection(
    private val thresholdPx: Float,
    private val onCollapse: (Boolean) -> Unit,
) : NestedScrollConnection {
    private var accumulated = 0f

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        val dy = available.y
        if (dy != 0f) {
            if ((dy > 0f) != (accumulated > 0f)) accumulated = 0f
            accumulated += dy
            when {
                accumulated <= -thresholdPx -> onCollapse(true)
                accumulated >= thresholdPx -> onCollapse(false)
            }
        }
        return Offset.Zero
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RefreshableList(
    enabled: Boolean,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    if (enabled) {
        PullToRefreshBox(isRefreshing = refreshing, onRefresh = onRefresh, modifier = modifier) { content() }
    } else {
        Box(modifier) { content() }
    }
}

@Composable
private fun HistoryTools(
    query: HistoryQuery,
    onQueryChange: (HistoryQuery) -> Unit,
    onSearchFocus: (Boolean) -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = TbSpacing.md),
    ) {
        SearchField(
            query = query.text,
            onQueryChange = { onQueryChange(query.copy(text = it)) },
            placeholder = "Cauta dupa nume sau loc",
            onFocusChange = onSearchFocus,
            modifier = Modifier.padding(horizontal = TbSpacing.screen),
        )
        Spacer(Modifier.height(TbSpacing.xs))
        ChipScrollRow {
            DateFilter.entries.forEach { filter ->
                SelectableChip(
                    label = filter.label,
                    selected = query.date == filter,
                    role = Role.RadioButton,
                    onClick = {
                        if (query.date != filter) {
                            haptics.performHapticFeedback(HapticFeedbackType.ToggleOn)
                            onQueryChange(query.copy(date = filter))
                        }
                    },
                )
            }
        }
        ChipScrollRow {
            DropdownChip(
                options = HikeSort.entries,
                selected = query.sort,
                label = { it.label },
                onSelect = { onQueryChange(query.copy(sort = it)) },
                menuTitle = "Ordoneaza dupa",
                leadingIcon = SortLinesIcon,
            )
            ChipGroupDivider()
            DistanceChoices.forEach { filter ->
                val selected = query.distance == filter
                SelectableChip(
                    label = filter.label,
                    selected = selected,
                    onClick = {
                        haptics.performHapticFeedback(if (selected) HapticFeedbackType.ToggleOff else HapticFeedbackType.ToggleOn)
                        onQueryChange(query.copy(distance = if (selected) DistanceFilter.ANY else filter))
                    },
                )
            }
        }
    }
}

private val DistanceChoices = listOf(DistanceFilter.SHORT, DistanceFilter.MEDIUM, DistanceFilter.LONG)

private val HistoryQuerySaver: Saver<HistoryQuery, Any> = listSaver(
    save = { listOf(it.text, it.date.name, it.distance.name, it.sort.name) },
    restore = { saved ->
        HistoryQuery(
            text = saved[0],
            date = DateFilter.valueOf(saved[1]),
            distance = DistanceFilter.valueOf(saved[2]),
            sort = HikeSort.valueOf(saved[3]),
        )
    },
)

@Composable
private fun ResultsRow(count: Int, distanceMeters: Double, onClear: () -> Unit, modifier: Modifier = Modifier) {
    val distance = HikeFormat.formatDistance(distanceMeters)
    Row(
        modifier
            .fillMaxWidth()
            .padding(start = TbSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            Modifier
                .weight(1f)
                .clearAndSetSemantics { contentDescription = "${resultsCountText(count)}, $distance in total" },
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                RollingNumberText(count.toString(), style = MaterialTheme.typography.titleMedium)
                Text(" " + resultsCountText(count).substringAfter(' '), style = MaterialTheme.typography.titleMedium)
            }
            Text(
                "$distance in total",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        TextButton(onClick = onClear) {
            Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Sterge filtrele")
        }
    }
}

@Composable
private fun SyncRow(canSync: Boolean, online: Boolean, syncing: Boolean, pending: Int, onSync: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Box(Modifier.weight(1f)) {
            val (text, tone) = when {
                !canSync -> "Salvate doar pe telefon" to PillTone.Neutral
                syncing -> "Se sincronizeaza…" to PillTone.Info
                !online -> (if (pending > 0) "Offline · $pending de sincronizat" else "Offline") to PillTone.Warning
                pending > 0 -> "$pending de sincronizat" to PillTone.Info
                else -> "Totul sincronizat" to PillTone.Success
            }
            StatusPill(
                text,
                tone = tone,
                icon = if (canSync && online && !syncing) TbIcons.Cloud else null,
                pulse = syncing,
            )
        }
        if (canSync) {
            TextButton(onClick = onSync, enabled = !syncing) {
                SyncIcon(spinning = syncing)
                Spacer(Modifier.width(6.dp))
                Text("Sincronizeaza")
            }
        }
    }
}

@Composable
private fun SyncIcon(spinning: Boolean) {
    val reduced = rememberReducedMotion()
    val angle = remember { Animatable(0f) }
    LaunchedEffect(spinning) {
        if (spinning && !reduced) {
            while (true) {
                angle.snapTo(angle.value % 360f)
                angle.animateTo(angle.value + 360f, tween(900, easing = LinearEasing))
            }
        } else {
            val rest = (360f - angle.value % 360f) % 360f
            if (rest > 0f) angle.animateTo(angle.value + rest, tween(TbMotion.LONG, easing = TbMotion.Standard))
        }
    }
    Icon(
        Icons.Filled.Refresh,
        contentDescription = null,
        modifier = Modifier
            .size(18.dp)
            .graphicsLayer { rotationZ = angle.value },
    )
}

@Composable
private fun HistorySkeleton() {
    Column(
        Modifier.semantics { contentDescription = "Se incarca istoricul" },
        verticalArrangement = Arrangement.spacedBy(TbSpacing.md),
    ) {
        SkeletonBlock(
            Modifier
                .fillMaxWidth()
                .height(260.dp),
            shape = MaterialTheme.shapes.large,
        )
        SkeletonBlock(
            Modifier
                .width(140.dp)
                .height(14.dp),
        )
        repeat(3) {
            SkeletonBlock(
                Modifier
                    .fillMaxWidth()
                    .height(104.dp),
                shape = MaterialTheme.shapes.large,
            )
        }
    }
}

@Composable
private fun SummaryCard(
    summary: PeriodSummary,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val (distanceValue, distanceUnit) = splitValueUnit(HikeFormat.formatDistance(summary.distanceMeters))
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(Modifier.padding(TbSpacing.lg), verticalArrangement = Arrangement.spacedBy(TbSpacing.md)) {
            SlidingSegmentedSelector(
                options = PeriodLabels,
                selectedIndex = selectedIndex,
                onSelect = onSelect,
            )
            Column {
                Text(
                    summary.caption,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                RollingStat(
                    value = distanceValue,
                    label = "Distanta",
                    unit = distanceUnit,
                    icon = TbIcons.Route,
                    valueStyle = HeroNumberStyle,
                    unitStyle = HeroUnitStyle,
                )
            }
            StatGrid(
                stats = listOf(
                    statItem("Drumetii", summary.count.toString()),
                    statItem("Urcare", HikeFormat.formatElevation(summary.gainMeters), TbIcons.ElevationGain),
                    statItem("Timp", HikeFormat.formatDuration(summary.activeMs), TbIcons.Clock),
                ),
                columns = 3,
                size = StatSize.Small,
            )

            GrowingBarChart(
                values = summary.barKm,
                labels = summary.barLabels,
                highlightIndex = summary.highlightIndex,
                chartHeight = 96.dp,
                contentDescription = "${summary.caption}: ${HikeFormat.formatDistance(summary.distanceMeters)}, " +
                    hikeCountText(summary.count),
            )
            if (summary.count == 0) {
                Text(
                    "Nicio drumetie in aceasta perioada.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun MonthHeader(month: YearMonth, hikes: List<HikeEntity>, modifier: Modifier = Modifier) {
    val distance = remember(hikes) { hikes.sumOf { it.distanceMeters } }
    Row(
        modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .padding(top = TbSpacing.sm, bottom = TbSpacing.xs, start = TbSpacing.xs, end = TbSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            MONTH_FORMAT.format(month).uppercase(RO),
            style = OverlineStyle,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        Text(
            "${hikeCountText(hikes.size)} · ${HikeFormat.formatDistance(distance)}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun HikeCard(hike: HikeEntity, showSyncState: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val meta = remember(hike.startTime, hike.startPlace, hike.endPlace) {
        val base = cardMeta(hike.startTime, ZoneId.systemDefault())
        val route = PlaceNames.routeLabel(hike.startPlace, hike.endPlace)
        if (route != null) "$base · $route" else base
    }
    ActivityCard(
        title = hike.name,
        meta = meta,
        modifier = modifier,
        onClick = onClick,
        leading = {
            Box(
                Modifier
                    .size(44.dp)
                    .clip(MaterialTheme.shapes.small)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center,
            ) {
                TrailMarker(TrailMark.forKey(hike.id), height = 28.dp)
            }
        },
        stats = listOf(
            statItem("Distanta", HikeFormat.formatDistance(hike.distanceMeters), TbIcons.Route),
            statItem("Timp", HikeFormat.formatDuration(hike.activeTimeMs), TbIcons.Clock),
            statItem("Urcare", HikeFormat.formatElevation(hike.elevationGainMeters), TbIcons.ElevationGain),
        ),
        badges = {
            if (showSyncState) {
                val synced = hike.syncState == LocalSyncState.SYNCED
                StatusPill(
                    if (synced) "In cloud" else "In asteptare",
                    tone = if (synced) PillTone.Success else PillTone.Warning,
                    icon = if (synced) TbIcons.Cloud else null,
                )
            }
        },
    )
}

private const val SWIPE_THRESHOLD = 0.4f

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeableHikeCard(
    hike: HikeEntity,
    showSyncState: Boolean,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val swipeScope = rememberCoroutineScope()
    val state = rememberSwipeToDismissBoxState(positionalThreshold = { distance -> distance * SWIPE_THRESHOLD })

    LaunchedEffect(state) {
        snapshotFlow { state.targetValue }
            .drop(1)
            .collect { target ->
                if (target != SwipeToDismissBoxValue.Settled) {
                    haptics.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
                }
            }
    }

    SwipeToDismissBox(
        state = state,
        backgroundContent = { SwipeActionBackground(state) },
        enableDismissFromStartToEnd = false,
        modifier = modifier.semantics {
            customActions = listOf(
                CustomAccessibilityAction("Sterge drumetia") {
                    onDelete()
                    true
                },
            )
        },
        onDismiss = { direction ->
            when (direction) {
                SwipeToDismissBoxValue.EndToStart -> {
                    haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                    onDelete()
                    swipeScope.launch { state.snapTo(SwipeToDismissBoxValue.Settled) }
                }

                SwipeToDismissBoxValue.StartToEnd, SwipeToDismissBoxValue.Settled -> Unit
            }
        },
    ) {
        HikeCard(hike = hike, showSyncState = showSyncState, onClick = onOpen)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeActionBackground(state: SwipeToDismissBoxState) {
    val direction = state.dismissDirection
    if (direction == SwipeToDismissBoxValue.Settled) return
    val delete = direction == SwipeToDismissBoxValue.EndToStart
    val cs = MaterialTheme.colorScheme
    val soft = if (delete) cs.errorContainer else cs.primaryContainer
    val strong = if (delete) cs.error else cs.primary
    val reduced = rememberReducedMotion()

    var widthPx by remember { mutableFloatStateOf(0f) }

    val pastHalf by remember(state) { derivedStateOf { swipeFraction(state, widthPx) > 0.5f } }
    val content by animateColorAsState(
        targetValue = when {
            pastHalf && delete -> cs.onError
            pastHalf -> cs.onPrimary
            delete -> cs.onErrorContainer
            else -> cs.onPrimaryContainer
        },
        animationSpec = if (reduced) snap<Color>() else tween<Color>(TbMotion.SHORT),
        label = "swipeContent",
    )

    Box(
        Modifier
            .fillMaxSize()
            .onSizeChanged { widthPx = it.width.toFloat() }
            .clip(MaterialTheme.shapes.large)
            .drawBehind { drawRect(lerp(soft, strong, swipeFraction(state, size.width))) }
            .padding(horizontal = TbSpacing.xl),
        contentAlignment = if (delete) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(TbSpacing.sm),
            modifier = Modifier.graphicsLayer {
                val scale = 0.85f + 0.25f * swipeFraction(state, widthPx)
                scaleX = scale
                scaleY = scale
            },
        ) {
            if (!delete) Icon(Icons.Filled.Share, contentDescription = null, tint = content)
            Text(
                "Sterge",
                style = MaterialTheme.typography.labelLarge,
                color = content,
            )
            if (delete) Icon(Icons.Filled.Delete, contentDescription = null, tint = content)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
private fun swipeFraction(state: SwipeToDismissBoxState, widthPx: Float): Float {
    if (widthPx <= 0f) return 0f
    val offset = try {
        state.requireOffset()
    } catch (e: IllegalStateException) {
        0f
    }
    return (abs(offset) / (widthPx * SWIPE_THRESHOLD)).coerceIn(0f, 1f)
}

private val HeroUnitStyle = StatUnitStyle.copy(fontSize = 22.sp, lineHeight = 26.sp)

private val RO: Locale = Locale.forLanguageTag("ro-RO")
private val MONTH_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", RO)
private val CARD_DAY_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE, d MMM", RO)
private val CARD_TIME_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm", RO)

private val WEEKDAY_LABELS = listOf("L", "M", "M", "J", "V", "S", "D")
private val MONTH_LABELS = listOf("I", "F", "M", "A", "M", "I", "I", "A", "S", "O", "N", "D")

private val PeriodLabels: List<String> = HistoryPeriod.entries.map { it.label }

internal enum class HistoryPeriod(val label: String) {
    WEEK("Sapt."),
    MONTH("Luna"),
    YEAR("An"),
    ALL("Tot"),
}

@Immutable
internal data class PeriodSummary(
    val caption: String,
    val count: Int,
    val distanceMeters: Double,
    val gainMeters: Double,
    val activeMs: Long,
    val barKm: List<Float>,
    val barLabels: List<String>,
    val highlightIndex: Int?,
)

internal fun summarizePeriod(
    hikes: List<HikeEntity>,
    period: HistoryPeriod,
    today: LocalDate,
    zone: ZoneId,
): PeriodSummary {
    val dated = hikes.map { it to Instant.ofEpochMilli(it.startTime).atZone(zone).toLocalDate() }
    return when (period) {
        HistoryPeriod.WEEK -> {
            val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            bucketed(dated, "Saptamana aceasta", WEEKDAY_LABELS, today.dayOfWeek.value - 1) { date ->
                val offset = ChronoUnit.DAYS.between(monday, date)
                if (offset in 0L..6L) offset.toInt() else null
            }
        }

        HistoryPeriod.MONTH -> {
            val month = YearMonth.from(today)
            val weeks = (month.lengthOfMonth() - 1) / 7 + 1
            val caption = MONTH_FORMAT.format(month).replaceFirstChar { it.uppercase() }
            bucketed(dated, caption, (1..weeks).map { "S$it" }, (today.dayOfMonth - 1) / 7) { date ->
                if (YearMonth.from(date) == month) (date.dayOfMonth - 1) / 7 else null
            }
        }

        HistoryPeriod.YEAR -> bucketed(dated, "Anul ${today.year}", MONTH_LABELS, today.monthValue - 1) { date ->
            if (date.year == today.year) date.monthValue - 1 else null
        }

        HistoryPeriod.ALL -> {
            val firstYear = dated.minOfOrNull { it.second.year } ?: today.year

            val fromYear = minOf(firstYear, today.year - 2).coerceAtLeast(today.year - 4)
            val years = (fromYear..today.year).toList()
            val bars = bucketed(dated, "Toate drumetiile", years.map { it.toString() }, years.lastIndex) { date ->
                (date.year - fromYear).takeIf { it in years.indices }
            }

            bars.copy(
                count = hikes.size,
                distanceMeters = hikes.sumOf { it.distanceMeters },
                gainMeters = hikes.sumOf { it.elevationGainMeters },
                activeMs = hikes.sumOf { it.activeTimeMs },
            )
        }
    }
}

private fun bucketed(
    dated: List<Pair<HikeEntity, LocalDate>>,
    caption: String,
    labels: List<String>,
    highlight: Int,
    bucketOf: (LocalDate) -> Int?,
): PeriodSummary {
    val km = FloatArray(labels.size)
    var count = 0
    var distance = 0.0
    var gain = 0.0
    var active = 0L
    for ((hike, date) in dated) {
        val index = bucketOf(date) ?: continue
        if (index !in labels.indices) continue
        km[index] += (hike.distanceMeters / 1000.0).toFloat()
        count++
        distance += hike.distanceMeters
        gain += hike.elevationGainMeters
        active += hike.activeTimeMs
    }
    return PeriodSummary(
        caption = caption,
        count = count,
        distanceMeters = distance,
        gainMeters = gain,
        activeMs = active,
        barKm = km.toList(),
        barLabels = labels,
        highlightIndex = highlight.takeIf { it in labels.indices },
    )
}

internal fun groupByMonth(hikes: List<HikeEntity>, zone: ZoneId): List<Pair<YearMonth, List<HikeEntity>>> =
    hikes.groupBy { YearMonth.from(Instant.ofEpochMilli(it.startTime).atZone(zone)) }.toList()

internal fun cardMeta(startTime: Long, zone: ZoneId): String {
    val start = Instant.ofEpochMilli(startTime).atZone(zone)
    val day = CARD_DAY_FORMAT.format(start).replaceFirstChar { it.uppercase() }
    return "$day · ${CARD_TIME_FORMAT.format(start)}"
}

internal fun hikeCountText(count: Int): String = when {
    count == 1 -> "1 drumetie"
    count >= 20 && (count % 100 == 0 || count % 100 >= 20) -> "$count de drumetii"
    else -> "$count drumetii"
}
