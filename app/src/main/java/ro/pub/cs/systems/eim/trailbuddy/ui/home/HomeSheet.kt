package ro.pub.cs.systems.eim.trailbuddy.ui.home

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import ro.pub.cs.systems.eim.trailbuddy.ui.components.SheetHandle
import ro.pub.cs.systems.eim.trailbuddy.ui.components.rememberReducedMotion
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TbElevation
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TbRadius
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TbSpacing
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TbTheme
import kotlin.math.abs
import kotlin.math.roundToInt

enum class HomeSheetStop { Peek, Half, Full }

internal data class SheetMetrics(
    val topGapPx: Float = 0f,
    val handlePx: Float = 0f,
    val bottomPadPx: Float = 0f,
    val minGapPx: Float = 0f,
    val flingVelocityPx: Float = 0f,
)

private const val HALF_COVER = 0.56f

private val HandleArea = 28.dp
private val BottomPad = TbSpacing.lg

@Stable
class HomeSheetState(initialStop: HomeSheetStop) {
    var stop: HomeSheetStop by mutableStateOf(initialStop)
        private set

    internal var metrics by mutableStateOf(SheetMetrics())
    internal var containerPx by mutableIntStateOf(0)

    internal var peekSectionPx by mutableIntStateOf(0)

    internal var contentPx by mutableIntStateOf(0)

    private var offset by mutableFloatStateOf(Float.NaN)
    private var lastVelocity = 0f
    private var animationJob: Job? = null

    internal var userDragging by mutableStateOf(false)

    internal val anchors: Map<HomeSheetStop, Float> by derivedStateOf { computeAnchors() }

    private fun computeAnchors(): Map<HomeSheetStop, Float> {
        val m = metrics
        val height = containerPx.toFloat()
        if (height <= 0f || peekSectionPx <= 0) return emptyMap()
        val minTop = m.topGapPx.coerceAtMost(height)
        val peek = (height - (m.handlePx + peekSectionPx + m.bottomPadPx)).coerceIn(minTop, height)
        val full = (height - (m.handlePx + contentPx)).coerceIn(minTop, peek)
        val half = (height * (1f - HALF_COVER)).coerceIn(full, peek)
        return buildMap {
            put(HomeSheetStop.Peek, peek)
            if (peek - half >= m.minGapPx && half - full >= m.minGapPx) put(HomeSheetStop.Half, half)
            if (peek - full >= m.minGapPx) put(HomeSheetStop.Full, full)
        }
    }

    internal fun visibleOffset(): Float {
        val o = offset
        return if (o.isNaN()) containerPx.toFloat() else o
    }

    fun expandProgress(): Float {
        val a = anchors
        val peek = a[HomeSheetStop.Peek] ?: return 0f
        val top = a.values.minOrNull() ?: return 0f
        if (peek - top < 1f) return 0f
        return ((peek - visibleOffset()) / (peek - top)).coerceIn(0f, 1f)
    }

    fun coveredHeightPx(): Int {
        val a = anchors
        val y = a[stop] ?: return 0
        val clamped = maxOf(y, a[HomeSheetStop.Half] ?: y)
        return (containerPx - clamped).roundToInt().coerceAtLeast(0)
    }

    internal fun dragBy(delta: Float): Float {
        val a = anchors
        if (a.isEmpty() || offset.isNaN()) return 0f
        animationJob?.cancel()
        animationJob = null
        val min = a.values.min()
        val max = a.values.max()
        val old = offset
        val new = (old + delta).coerceIn(min, max)
        offset = new
        return new - old
    }

    suspend fun animateTo(target: HomeSheetStop, velocity: Float = lastVelocity, reducedMotion: Boolean = false) {
        val a = anchors
        if (a.isEmpty()) return
        val resolved = when {
            target in a -> target
            target == HomeSheetStop.Half -> if (HomeSheetStop.Full in a) HomeSheetStop.Full else HomeSheetStop.Peek
            target == HomeSheetStop.Full -> if (HomeSheetStop.Half in a) HomeSheetStop.Half else HomeSheetStop.Peek
            else -> HomeSheetStop.Peek
        }
        val y = a.getValue(resolved)
        stop = resolved
        animationJob?.cancel()
        val from = visibleOffset()
        if (reducedMotion || abs(from - y) < 0.5f) {
            offset = y
            lastVelocity = 0f
            return
        }

        coroutineScope {
            val job = launch {
                animate(
                    initialValue = from,
                    targetValue = y,
                    initialVelocity = velocity,
                    animationSpec = spring(dampingRatio = 0.82f, stiffness = 420f),
                ) { value, v ->
                    offset = value
                    lastVelocity = v
                }
                lastVelocity = 0f
            }
            animationJob = job
            job.join()
        }
    }

    internal suspend fun settle(velocity: Float, reducedMotion: Boolean) {
        userDragging = false
        val a = anchors
        if (a.isEmpty() || offset.isNaN()) return
        val sorted = a.entries.sortedBy { it.value }
        val current = offset
        val target = when {
            velocity < -metrics.flingVelocityPx -> sorted.lastOrNull { it.value < current - 1f } ?: sorted.first()
            velocity > metrics.flingVelocityPx -> sorted.firstOrNull { it.value > current + 1f } ?: sorted.last()
            else -> sorted.minBy { abs(it.value - current) }
        }
        animateTo(target.key, velocity, reducedMotion)
    }

    companion object {
        val Saver: Saver<HomeSheetState, String> = Saver(
            save = { it.stop.name },
            restore = { saved -> HomeSheetState(runCatching { HomeSheetStop.valueOf(saved) }.getOrDefault(HomeSheetStop.Peek)) },
        )
    }
}

@Composable
fun rememberHomeSheetState(initialStop: HomeSheetStop = HomeSheetStop.Peek): HomeSheetState =
    rememberSaveable(saver = HomeSheetState.Saver) { HomeSheetState(initialStop) }

@Composable
fun HomeMapSheet(
    state: HomeSheetState,
    map: @Composable BoxScope.() -> Unit,
    modifier: Modifier = Modifier,
    overlay: @Composable BoxScope.() -> Unit = {},
    topGap: Dp = 72.dp,
    sheetContent: @Composable ColumnScope.() -> Unit,
) {
    val density = LocalDensity.current
    val reduced = rememberReducedMotion()
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    val metrics = remember(density, topGap) {
        with(density) {
            SheetMetrics(
                topGapPx = topGap.toPx(),
                handlePx = HandleArea.toPx(),
                bottomPadPx = BottomPad.toPx(),
                minGapPx = 56.dp.toPx(),
                flingVelocityPx = 400.dp.toPx(),
            )
        }
    }
    SideEffect { state.metrics = metrics }

    val settleWithFeedback by rememberUpdatedState<suspend (Float) -> Unit> { velocity ->
        val before = state.stop
        state.settle(velocity, reduced)
        if (state.stop != before) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    LaunchedEffect(state, reduced) {
        snapshotFlow { state.anchors }.collectLatest { anchors ->
            if (anchors.isNotEmpty() && !state.userDragging) state.animateTo(state.stop, reducedMotion = reduced)
        }
    }

    LaunchedEffect(state) {
        snapshotFlow { state.stop }.collect { if (it == HomeSheetStop.Peek) scrollState.animateScrollTo(0) }
    }

    val nestedScroll = remember(state) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source != NestedScrollSource.UserInput || available.y >= 0f) return Offset.Zero
                state.userDragging = true
                return Offset(0f, state.dragBy(available.y))
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (source != NestedScrollSource.UserInput || available.y == 0f) return Offset.Zero
                state.userDragging = true
                return Offset(0f, state.dragBy(available.y))
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                val top = state.anchors.values.minOrNull() ?: return Velocity.Zero

                return if (available.y < 0f && state.visibleOffset() > top + 0.5f) {
                    settleWithFeedback(available.y)
                    available
                } else {
                    Velocity.Zero
                }
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                settleWithFeedback(available.y)
                return available
            }
        }
    }

    Box(
        modifier
            .fillMaxSize()
            .clipToBounds()
            .onSizeChanged { state.containerPx = it.height },
    ) {
        map()
        overlay()

        val sheetHeight = with(density) { (state.containerPx - metrics.topGapPx).coerceAtLeast(0f).toDp() }
        val dragState = rememberDraggableState { delta ->
            state.userDragging = true
            state.dragBy(delta)
        }
        val shape = RoundedCornerShape(topStart = TbRadius.lg, topEnd = TbRadius.lg)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(sheetHeight)

                .offset { IntOffset(0, state.visibleOffset().roundToInt()) }
                .draggable(
                    state = dragState,
                    orientation = Orientation.Vertical,
                    onDragStopped = { velocity -> settleWithFeedback(velocity) },
                ),
            shape = shape,

            color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.97f),
            shadowElevation = TbElevation.overlay,
        ) {
            Column(
                Modifier
                    .fillMaxSize()
                    .border(1.dp, TbTheme.status.cardBorder, shape),
            ) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(HandleArea)
                        .clickable(
                            role = Role.Button,
                            onClickLabel = if (state.stop == HomeSheetStop.Peek) "Deschide panoul" else "Strange panoul",
                        ) {
                            scope.launch {
                                val next = if (state.stop == HomeSheetStop.Peek) HomeSheetStop.Half else HomeSheetStop.Peek
                                state.animateTo(next, 0f, reduced)
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    SheetHandle()
                }
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .nestedScroll(nestedScroll)
                        .verticalScroll(scrollState),
                ) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .onSizeChanged { state.contentPx = it.height }
                            .padding(bottom = BottomPad),
                        content = sheetContent,
                    )
                }
            }
        }
    }
}

fun Modifier.sheetPeekSection(state: HomeSheetState, active: Boolean = true): Modifier =
    onSizeChanged { if (active) state.peekSectionPx = it.height }
