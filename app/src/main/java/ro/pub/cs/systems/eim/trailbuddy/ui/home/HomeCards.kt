package ro.pub.cs.systems.eim.trailbuddy.ui.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ro.pub.cs.systems.eim.trailbuddy.data.local.HikeEntity
import ro.pub.cs.systems.eim.trailbuddy.domain.stats.HikeFormat
import ro.pub.cs.systems.eim.trailbuddy.domain.weather.AdviceLevel
import ro.pub.cs.systems.eim.trailbuddy.domain.weather.WmoCode
import ro.pub.cs.systems.eim.trailbuddy.ui.components.DrawnCheckmark
import ro.pub.cs.systems.eim.trailbuddy.ui.components.PillTone
import ro.pub.cs.systems.eim.trailbuddy.ui.components.SkeletonBlock
import ro.pub.cs.systems.eim.trailbuddy.ui.components.WeatherGlyph
import ro.pub.cs.systems.eim.trailbuddy.ui.components.pressScale
import ro.pub.cs.systems.eim.trailbuddy.ui.components.rememberReducedMotion
import ro.pub.cs.systems.eim.trailbuddy.ui.components.springClickable
import ro.pub.cs.systems.eim.trailbuddy.ui.components.toneColors
import ro.pub.cs.systems.eim.trailbuddy.ui.record.WeatherUiState
import ro.pub.cs.systems.eim.trailbuddy.ui.record.tone
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.OverlineStyle
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TbIcons
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TbMotion
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TbSpacing
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TbTheme
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.roundToInt

private val RO = Locale.forLanguageTag("ro-RO")
private val DAY_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE, d MMM", RO)

@Composable
fun StartHikeButton(onClick: () -> Unit, modifier: Modifier = Modifier, nudge: Int = 0) {
    val reduced = rememberReducedMotion()
    val cs = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val sheen: State<Float> = if (!reduced) {
        rememberInfiniteTransition(label = "startSheen").animateFloat(
            initialValue = -0.6f,
            targetValue = 2.4f,
            animationSpec = infiniteRepeatable(tween(3_600, easing = LinearEasing), RepeatMode.Restart),
            label = "startSheenX",
        )
    } else {
        remember { mutableFloatStateOf(-1f) }
    }
    val bounce = remember { Animatable(1f) }
    LaunchedEffect(nudge) {
        if (nudge > 0 && !reduced) {
            bounce.snapTo(0.9f)
            bounce.animateTo(1f, spring(dampingRatio = Spring.DampingRatioHighBouncy, stiffness = Spring.StiffnessMediumLow))
        }
    }
    val highlight = cs.onPrimary.copy(alpha = 0.22f)
    Row(
        modifier
            .heightIn(min = 56.dp)
            .graphicsLayer {
                scaleX = bounce.value
                scaleY = bounce.value
            }
            .pressScale(interaction, pressedScale = 0.96f)
            .clip(CircleShape)
            .background(cs.primary)

            .drawWithContent {
                drawContent()
                val x = sheen.value * size.width
                if (x > -size.width && x < size.width * 2f) {
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(Color.Transparent, highlight, Color.Transparent),
                            start = Offset(x - size.width * 0.25f, 0f),
                            end = Offset(x + size.width * 0.05f, size.height),
                        ),
                    )
                }
            }
            .clickable(interactionSource = interaction, indication = ripple(), role = Role.Button, onClick = onClick)
            .padding(horizontal = TbSpacing.xl),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = cs.onPrimary, modifier = Modifier.size(26.dp))
        Spacer(Modifier.width(TbSpacing.sm))
        Text(
            "Porneste traseul",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = cs.onPrimary,
            maxLines = 1,
        )
    }
}

@Composable
fun SheetChip(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tone: PillTone = PillTone.Neutral,
    leading: (@Composable () -> Unit)? = null,
    showChevron: Boolean = true,
) {
    val colors = toneColors(tone)
    val container by animateColorAsState(colors.container, tween(TbMotion.MEDIUM), label = "chipBg")
    Row(
        modifier
            .heightIn(min = 36.dp)
            .clip(CircleShape)
            .drawBehind { drawRect(container) }
            .springClickable(onClick = onClick)
            .animateContentSize(tween(TbMotion.MEDIUM, easing = TbMotion.Standard))
            .padding(start = if (leading != null) 6.dp else 14.dp, end = if (showChevron) 8.dp else 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leading != null) {
            leading()
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text,
            style = MaterialTheme.typography.labelLarge,
            color = colors.content,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = 220.dp),
        )
        if (showChevron) {
            Icon(TbIcons.ChevronRight, contentDescription = null, tint = colors.content, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
fun WeatherChip(state: WeatherUiState, onOpen: () -> Unit, onRequestLocation: () -> Unit, onRetry: () -> Unit) {
    AnimatedContent(
        targetState = state,
        contentKey = { it::class },
        transitionSpec = { fadeIn(tween(TbMotion.MEDIUM)) togetherWith fadeOut(tween(TbMotion.SHORT)) },
        label = "weatherChip",
    ) { s ->
        when (s) {
            WeatherUiState.Loading -> SkeletonBlock(Modifier.width(150.dp).height(36.dp), shape = CircleShape)
            WeatherUiState.NeedsLocation -> SheetChip(
                text = "Vremea: permite locatia",
                onClick = onRequestLocation,
                tone = PillTone.Warning,
                leading = { Icon(Icons.Filled.LocationOn, contentDescription = null, modifier = Modifier.size(18.dp)) },
            )
            is WeatherUiState.Error -> SheetChip(
                text = "Vremea indisponibila",
                onClick = onRetry,
                tone = PillTone.Neutral,
                leading = { Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp)) },
            )
            is WeatherUiState.Ready -> {
                val snap = s.report.snapshot
                val verdict = when (s.level) {
                    AdviceLevel.OK, AdviceLevel.INFO -> null
                    AdviceLevel.WARNING -> "atentie"
                    AdviceLevel.DANGER -> "periculos"
                }
                SheetChip(
                    text = buildString {
                        append("${snap.temperatureC.roundToInt()}° · ${WmoCode.describe(snap.weatherCode)}")
                        if (verdict != null) append(" · $verdict")
                    },
                    onClick = onOpen,
                    tone = if (s.level >= AdviceLevel.WARNING) s.level.tone() else PillTone.Neutral,
                    leading = {
                        WeatherGlyph(snap.weatherCode, s.report.isDay, size = 26.dp, animated = false)
                    },
                )
            }
        }
    }
}

internal fun NextStepKey.icon(): ImageVector = when (this) {
    NextStepKey.PERMISSIONS -> Icons.Filled.Notifications
    NextStepKey.WATCH -> TbIcons.Watch
    NextStepKey.FIRST_HIKE -> TbIcons.Flag
}

@Composable
fun NextStepsCard(
    steps: List<NextStep>,
    onStep: (NextStepKey) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val done = NextSteps.doneCount(steps)
    val total = steps.size
    val allDone = done == total && total > 0
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(spring(dampingRatio = 0.9f, stiffness = Spring.StiffnessMediumLow)),
        shape = MaterialTheme.shapes.large,
        color = TbTheme.status.card,
        border = BorderStroke(1.dp, TbTheme.status.cardBorder),
    ) {
        Column(Modifier.padding(TbSpacing.lg), verticalArrangement = Arrangement.spacedBy(TbSpacing.md)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AnimatedContent(
                    targetState = allDone,
                    transitionSpec = {
                        (fadeIn(tween(TbMotion.MEDIUM)) + scaleIn(tween(TbMotion.LONG, easing = TbMotion.Enter), initialScale = 0.7f)) togetherWith
                            fadeOut(tween(TbMotion.SHORT))
                    },
                    label = "stepsBadge",
                ) { finished ->
                    if (finished) {
                        DrawnCheckmark(
                            modifier = Modifier.size(48.dp),
                            color = TbTheme.status.success,
                            strokeWidth = 4.dp,
                        )
                    } else {
                        ProgressRing(done = done, total = total, modifier = Modifier.size(48.dp))
                    }
                }
                Spacer(Modifier.width(TbSpacing.md))
                Column(Modifier.weight(1f)) {
                    Text(
                        if (allDone) "Esti gata de drum" else "Ce urmeaza",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        if (allDone) "Toti pasii sunt facuti. Drum bun!" else "$done din $total gata",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Ascunde lista", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (!allDone) {
                Column(verticalArrangement = Arrangement.spacedBy(TbSpacing.xxs)) {
                    steps.forEach { step ->
                        androidx.compose.runtime.key(step.key) {
                            NextStepRow(step, onClick = { onStep(step.key) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NextStepRow(step: NextStep, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val spec = tween<Color>(TbMotion.MEDIUM, easing = TbMotion.Standard)
    val titleColor by animateColorAsState(if (step.done) cs.onSurfaceVariant else cs.onSurface, spec, label = "stepTitle")
    Row(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .then(if (step.done) Modifier else Modifier.springClickable(onClick = onClick))
            .padding(vertical = TbSpacing.sm, horizontal = TbSpacing.xs)
            .semantics(mergeDescendants = true) {
                contentDescription = if (step.done) "${step.title}: gata" else "${step.title}. ${step.hint}"
            },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AnimatedContent(
            targetState = step.done,
            transitionSpec = {
                (fadeIn(tween(TbMotion.MEDIUM)) + scaleIn(spring(dampingRatio = 0.5f, stiffness = 500f), initialScale = 0.6f)) togetherWith
                    (fadeOut(tween(TbMotion.SHORT)) + scaleOut(tween(TbMotion.SHORT), targetScale = 0.6f))
            },
            label = "stepIcon",
        ) { finished ->
            val tone = if (finished) toneColors(PillTone.Success) else toneColors(PillTone.Brand)
            Box(
                Modifier
                    .size(36.dp)
                    .background(tone.container, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    if (finished) Icons.Filled.Check else step.key.icon(),
                    contentDescription = null,
                    tint = tone.accent,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        Spacer(Modifier.width(TbSpacing.md))
        Column(Modifier.weight(1f)) {
            Text(
                step.title,
                style = MaterialTheme.typography.bodyLarge,
                color = titleColor,
                textDecoration = if (step.done) TextDecoration.LineThrough else null,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!step.done) {
                Text(
                    step.hint,
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                    maxLines = 2,
                )
            }
        }
        if (!step.done) {
            Icon(TbIcons.ChevronRight, contentDescription = null, tint = cs.onSurfaceVariant, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
fun ProgressRing(done: Int, total: Int, modifier: Modifier = Modifier) {
    val target = if (total == 0) 0f else done.toFloat() / total
    val progress by animateFloatAsState(
        targetValue = target,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessLow),
        label = "stepsProgress",
    )
    val track = MaterialTheme.colorScheme.surfaceContainerHighest
    val fill = MaterialTheme.colorScheme.primary
    Box(
        modifier
            .drawBehind {
                val stroke = 5.dp.toPx()
                val inset = stroke / 2f
                val arcSize = Size(size.width - stroke, size.height - stroke)
                drawArc(track, 0f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(stroke))
                if (progress > 0f) {
                    drawArc(fill, -90f, 360f * progress, false, Offset(inset, inset), arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
                }
            }
            .clearAndSetSemantics { contentDescription = "$done din $total pasi gata" },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            "$done/$total",
            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.SemiBold,
        )
    }
}

internal fun relativeDay(epochMs: Long, today: LocalDate = LocalDate.now()): String {
    val day = Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault()).toLocalDate()
    val days = ChronoUnit.DAYS.between(day, today)
    return when {
        days <= 0L -> "Azi"
        days == 1L -> "Ieri"
        days < 7L -> "Acum $days zile"
        else -> DAY_FORMAT.format(day).replaceFirstChar { it.titlecase(RO) }
    }
}

@Composable
fun LastHikeCard(hike: HikeEntity, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .springClickable(onClick = onOpen),
        shape = MaterialTheme.shapes.large,
        color = TbTheme.status.card,
        border = BorderStroke(1.dp, TbTheme.status.cardBorder),
    ) {
        Row(Modifier.padding(TbSpacing.lg), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(48.dp)
                    .clip(MaterialTheme.shapes.medium)
                    .background(cs.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(TbIcons.Route, contentDescription = null, tint = cs.onPrimaryContainer, modifier = Modifier.size(26.dp))
            }
            Spacer(Modifier.width(TbSpacing.md))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    "ULTIMA DRUMETIE · ${relativeDay(hike.startTime).uppercase(RO)}",
                    style = OverlineStyle,
                    color = cs.onSurfaceVariant,
                    maxLines = 1,
                )
                Text(hike.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    listOf(
                        HikeFormat.formatDistance(hike.distanceMeters),
                        HikeFormat.formatDuration(hike.activeTimeMs.takeIf { it > 0 } ?: hike.movingTimeMs),
                        "↑ " + HikeFormat.formatElevation(hike.elevationGainMeters),
                    ).joinToString("  ·  "),
                    style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                    color = cs.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(TbIcons.ChevronRight, contentDescription = null, tint = cs.onSurfaceVariant, modifier = Modifier.size(20.dp))
        }
    }
}
