package ro.pub.cs.systems.eim.trailbuddy.ui.record

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ro.pub.cs.systems.eim.trailbuddy.domain.weather.AdviceLevel
import ro.pub.cs.systems.eim.trailbuddy.domain.weather.WeatherAdvisor
import ro.pub.cs.systems.eim.trailbuddy.domain.weather.WmoCode
import ro.pub.cs.systems.eim.trailbuddy.ui.components.InlineBanner
import ro.pub.cs.systems.eim.trailbuddy.ui.components.MetricChip
import ro.pub.cs.systems.eim.trailbuddy.ui.components.PillTone
import ro.pub.cs.systems.eim.trailbuddy.ui.components.SkeletonBlock
import ro.pub.cs.systems.eim.trailbuddy.ui.components.StatBlock
import ro.pub.cs.systems.eim.trailbuddy.ui.components.StatSize
import ro.pub.cs.systems.eim.trailbuddy.ui.components.StatusPill
import ro.pub.cs.systems.eim.trailbuddy.ui.components.WeatherGlyph
import ro.pub.cs.systems.eim.trailbuddy.ui.components.staggeredAppear
import ro.pub.cs.systems.eim.trailbuddy.ui.components.toneColors
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.LakeBlue
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.OverlineStyle
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.SafeGreen
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.AlertRed
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TbIcons
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TbSpacing
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TbTheme
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.WarnAmber
import kotlin.math.roundToInt

fun AdviceLevel.color(): Color = when (this) {
    AdviceLevel.OK -> SafeGreen
    AdviceLevel.INFO -> LakeBlue
    AdviceLevel.WARNING -> WarnAmber
    AdviceLevel.DANGER -> AlertRed
}

fun AdviceLevel.tone(): PillTone = when (this) {
    AdviceLevel.OK -> PillTone.Success
    AdviceLevel.INFO -> PillTone.Info
    AdviceLevel.WARNING -> PillTone.Warning
    AdviceLevel.DANGER -> PillTone.Danger
}

private fun AdviceLevel.verdict(): String = when (this) {
    AdviceLevel.OK -> "Conditii bune"
    AdviceLevel.INFO -> "Conditii bune, cu mentiuni"
    AdviceLevel.WARNING -> "Atentie la conditii"
    AdviceLevel.DANGER -> "Conditii periculoase"
}

@Composable
fun WeatherCard(
    state: WeatherUiState,
    onRefresh: () -> Unit,
    onRequestLocation: () -> Unit,
    modifier: Modifier = Modifier,
    autoExpand: Boolean = false,
) {
    Surface(
        modifier = modifier.fillMaxWidth().animateContentSize(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        AnimatedContent(
            targetState = state,
            contentKey = { it::class },
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "weather",
        ) { s ->
            when (s) {
                WeatherUiState.NeedsLocation -> Column(
                    Modifier.padding(TbSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(TbSpacing.xs),
                ) {
                    CardOverline("Vremea din zona")
                    Text(
                        "Permite accesul la locatie ca sa vezi prognoza inainte de plecare.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    TextButton(onClick = onRequestLocation) {
                        Icon(Icons.Filled.LocationOn, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(TbSpacing.sm))
                        Text("Permite locatia")
                    }
                }

                WeatherUiState.Loading -> WeatherSkeleton()

                is WeatherUiState.Error -> Column(
                    Modifier.padding(TbSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(TbSpacing.sm),
                ) {
                    CardOverline("Vremea din zona")
                    InlineBanner(text = s.message, tone = PillTone.Warning)
                    TextButton(onClick = onRefresh) { Text("Incearca din nou") }
                }

                is WeatherUiState.Ready -> ReadyWeather(s, onRefresh, autoExpand)
            }
        }
    }
}

@Composable
private fun CardOverline(text: String, modifier: Modifier = Modifier) {
    Text(text.uppercase(), style = OverlineStyle, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = modifier)
}

@Composable
private fun ReadyWeather(state: WeatherUiState.Ready, onRefresh: () -> Unit, autoExpand: Boolean) {
    val snap = state.report.snapshot
    var expanded by rememberSaveable { mutableStateOf(state.level >= AdviceLevel.WARNING) }
    LaunchedEffect(autoExpand) { if (autoExpand) expanded = true }
    Column(
        Modifier.padding(start = TbSpacing.lg, end = TbSpacing.sm, top = TbSpacing.xs, bottom = TbSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(TbSpacing.md),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.staggeredAppear(0)) {
            CardOverline("Vremea acum", Modifier.weight(1f))
            IconButton(onClick = onRefresh) { Icon(Icons.Filled.Refresh, contentDescription = "Actualizeaza vremea") }
        }

        Row(
            Modifier
                .padding(end = TbSpacing.sm)
                .staggeredAppear(1),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            WeatherGlyph(snap.weatherCode, state.report.isDay, size = 64.dp)
            Spacer(Modifier.width(TbSpacing.md))
            Column(Modifier.weight(1f)) {
                StatBlock(
                    value = "${snap.temperatureC.roundToInt()}",
                    unit = "°C",
                    label = snap.apparentTemperatureC?.let { "Se simte ${it.roundToInt()}°" } ?: "Acum",
                    size = StatSize.Large,
                )
                Text(WmoCode.describe(snap.weatherCode), style = MaterialTheme.typography.bodyMedium)
            }
        }

        Row(
            Modifier
                .fillMaxWidth()
                .staggeredAppear(2)
                .horizontalScroll(rememberScrollState())
                .padding(end = TbSpacing.sm),
            horizontalArrangement = Arrangement.spacedBy(TbSpacing.sm),
        ) {
            StatusPill(state.level.verdict(), tone = state.level.tone())
            if (state.report.fromCache) {
                val minutes = ((System.currentTimeMillis() - state.report.fetchedAt) / 60_000).coerceAtLeast(0)
                StatusPill("Offline · prognoza de acum $minutes min", tone = PillTone.Warning, icon = TbIcons.Cloud)
            }
        }

        val chips = buildList<Pair<ImageVector?, String>> {
            snap.windKmh?.let { add(null to "Vant ${it.roundToInt()} km/h") }
            snap.gustsKmh?.let { add(null to "Rafale ${it.roundToInt()} km/h") }
            val min = state.report.todayMinC
            val max = state.report.todayMaxC
            if (min != null && max != null) add(null to "${min.roundToInt()}° / ${max.roundToInt()}°")
            state.report.elevation?.let { add(TbIcons.Mountain to "${it.roundToInt()} m") }
        }
        if (chips.isNotEmpty()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .staggeredAppear(3)
                    .horizontalScroll(rememberScrollState())
                    .padding(end = TbSpacing.sm),
                horizontalArrangement = Arrangement.spacedBy(TbSpacing.lg),
            ) {
                chips.forEach { (icon, text) -> MetricChip(text, icon = icon) }
            }
        }

        val top = state.advice.firstOrNull() ?: return@Column
        val more = state.advice.size - 1

        HorizontalDivider(Modifier.padding(end = TbSpacing.sm), color = MaterialTheme.colorScheme.outlineVariant)

        Row(
            Modifier
                .fillMaxWidth()
                .staggeredAppear(4)
                .padding(end = TbSpacing.sm)
                .then(if (more > 0) Modifier.clickable(role = Role.Button) { expanded = !expanded } else Modifier),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LevelDot(top.level)
            Spacer(Modifier.width(TbSpacing.sm))
            Text(top.message, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            if (more > 0) {
                Spacer(Modifier.width(TbSpacing.sm))
                if (!expanded) {
                    Text("+$more", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Icon(
                    if (expanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                    contentDescription = if (expanded) "Ascunde detaliile" else "Arata detaliile",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        AnimatedVisibility(
            visible = expanded && more > 0,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            Column(Modifier.padding(end = TbSpacing.sm), verticalArrangement = Arrangement.spacedBy(TbSpacing.sm)) {
                state.advice.drop(1).forEach { advice ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LevelDot(advice.level)
                        Spacer(Modifier.width(TbSpacing.sm))
                        Text(advice.message, style = MaterialTheme.typography.bodySmall)
                    }
                }
                HourlyStrip(state)
            }
        }
    }
}

@Composable
private fun WeatherSkeleton() {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(TbSpacing.lg)
            .semantics { contentDescription = "Se incarca prognoza" },
        verticalArrangement = Arrangement.spacedBy(TbSpacing.md),
    ) {
        SkeletonBlock(Modifier.width(96.dp).height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            SkeletonBlock(Modifier.size(56.dp), shape = CircleShape)
            Spacer(Modifier.width(TbSpacing.md))
            Column(verticalArrangement = Arrangement.spacedBy(TbSpacing.sm)) {
                SkeletonBlock(Modifier.width(88.dp).height(32.dp))
                SkeletonBlock(Modifier.width(132.dp).height(14.dp))
            }
        }
        SkeletonBlock(Modifier.width(150.dp).height(24.dp), shape = CircleShape)
    }
}

@Composable
private fun LevelDot(level: AdviceLevel) {
    Box(Modifier.size(8.dp).background(toneColors(level.tone()).accent, CircleShape))
}

@Composable
private fun HourlyStrip(state: WeatherUiState.Ready) {
    val snap = state.report.snapshot
    val next = snap.hourly.filter { it.epochSeconds >= snap.nowEpochSeconds }.take(6)
    if (next.isEmpty()) return
    Row(Modifier.fillMaxWidth().padding(top = TbSpacing.sm), horizontalArrangement = Arrangement.SpaceBetween) {
        next.forEach { h ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    WeatherAdvisor.formatTime(h.epochSeconds, snap.utcOffsetSeconds),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                WeatherGlyph(h.weatherCode, isDay = true, size = 26.dp, animated = false)
                Text(
                    h.temperatureC?.let { "${it.roundToInt()}°" } ?: "–",
                    style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                )
                Text(
                    "${h.precipitationProbability ?: 0}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = TbTheme.status.info,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
