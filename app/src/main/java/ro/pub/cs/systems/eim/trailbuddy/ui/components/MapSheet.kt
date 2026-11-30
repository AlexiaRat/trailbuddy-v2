package ro.pub.cs.systems.eim.trailbuddy.ui.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TbElevation
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TbRadius
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TbSize
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TbSpacing

@Composable
fun SheetHandle(modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(TbSize.sheetHandleWidth, TbSize.sheetHandleHeight)
            .background(MaterialTheme.colorScheme.outlineVariant, CircleShape),
    )
}

@Composable
fun MapStatsSheet(
    map: @Composable BoxScope.() -> Unit,
    modifier: Modifier = Modifier,
    mapFraction: Float = TbSize.MAP_HEADER_FRACTION,
    mapOverlay: @Composable BoxScope.() -> Unit = {},
    scrollState: ScrollState = rememberScrollState(),
    contentPadding: PaddingValues = PaddingValues(
        start = TbSpacing.screen,
        end = TbSpacing.screen,
        top = TbSpacing.sm,
        bottom = TbSpacing.xl,
    ),
    spacing: Dp = TbSpacing.lg,
    showHandle: Boolean = false,
    sheetContent: @Composable ColumnScope.() -> Unit,
) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        val mapHeight = maxHeight * mapFraction.coerceIn(0.15f, 0.85f)

        Box(Modifier.fillMaxWidth().height(mapHeight + TbRadius.lg), content = map)
        Box(Modifier.fillMaxWidth().height(mapHeight), content = mapOverlay)
        Surface(
            modifier = Modifier.fillMaxSize().padding(top = mapHeight),
            shape = RoundedCornerShape(topStart = TbRadius.lg, topEnd = TbRadius.lg),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = TbElevation.sheet,
        ) {
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(contentPadding),
                verticalArrangement = Arrangement.spacedBy(spacing),
            ) {
                if (showHandle) SheetHandle(Modifier.align(Alignment.CenterHorizontally))
                sheetContent()
            }
        }
    }
}
