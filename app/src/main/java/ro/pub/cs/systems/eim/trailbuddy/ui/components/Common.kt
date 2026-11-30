package ro.pub.cs.systems.eim.trailbuddy.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.StatNumberStyle
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TbSize
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TbSpacing

@Composable
fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier.padding(vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = StatNumberStyle, maxLines = 1)
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun StatRow(vararg stats: Pair<String, String>, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
        stats.forEach { (label, value) -> StatTile(label, value, Modifier.weight(1f)) }
    }
}

@Composable
fun StatusChip(text: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = color.copy(alpha = 0.15f),
        contentColor = color,
    ) {
        Text(text, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
    }
}

@Composable
fun HoldToConfirmButton(
    text: String,
    color: Color,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
    holdMillis: Int = 1_500,
    fillContentColor: Color = Color.White,
    minHeight: Dp = TbSize.holdButtonHeight,
) {
    val progress = remember { Animatable(0f) }

    val pastHalf by remember { derivedStateOf { progress.value > 0.5f } }
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current

    val currentOnConfirm by rememberUpdatedState(onConfirm)
    val currentHoldMillis by rememberUpdatedState(holdMillis)
    Box(
        modifier

            .heightIn(min = minHeight)
            .clip(RoundedCornerShape(percent = 50))
            .background(color.copy(alpha = 0.18f))

            .drawBehind { drawRect(color, size = Size(size.width * progress.value, size.height)) }

            .semantics(mergeDescendants = true) {
                role = Role.Button
                onClick(label = text) {
                    currentOnConfirm()
                    true
                }
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown()
                    val job = scope.launch {
                        progress.animateTo(1f, tween(currentHoldMillis))
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        currentOnConfirm()
                        progress.snapTo(0f)
                    }
                    waitForUpOrCancellation()
                    if (progress.value < 1f) {
                        job.cancel()
                        scope.launch { progress.animateTo(0f, tween(250)) }
                    }
                }
            }
            .padding(horizontal = 16.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            color = if (pastHalf) fillContentColor else color,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun HoldToConfirmCircle(
    text: String,
    label: String,
    color: Color,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = TbSize.dockButton,
    holdMillis: Int = 1_500,
    contentColor: Color = Color.White,
) {
    val progress = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val currentOnConfirm by rememberUpdatedState(onConfirm)
    val currentHoldMillis by rememberUpdatedState(holdMillis)
    val pastHalf by remember { derivedStateOf { progress.value > 0.5f } }

    Column(
        modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(TbSpacing.xs),
    ) {
        Box(
            Modifier
                .size(size)
                .clip(CircleShape)
                .drawBehind {
                    drawCircle(color.copy(alpha = 0.16f))
                    val p = progress.value
                    if (p > 0f) drawCircle(color, radius = this.size.minDimension / 2f * p)

                    val stroke = 3.dp.toPx()
                    drawArc(
                        color = color,
                        startAngle = -90f,
                        sweepAngle = 360f * p,
                        useCenter = false,
                        topLeft = Offset(stroke / 2f, stroke / 2f),
                        size = Size(this.size.width - stroke, this.size.height - stroke),
                        style = Stroke(width = stroke, cap = StrokeCap.Round),
                    )
                }
                .semantics(mergeDescendants = true) {
                    role = Role.Button
                    contentDescription = label
                    onClick(label = label) {
                        currentOnConfirm()
                        true
                    }
                }
                .pointerInput(Unit) {
                    awaitEachGesture {
                        awaitFirstDown()
                        val job = scope.launch {
                            progress.animateTo(1f, tween(currentHoldMillis))
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            currentOnConfirm()
                            progress.snapTo(0f)
                        }
                        waitForUpOrCancellation()
                        if (progress.value < 1f) {
                            job.cancel()
                            scope.launch { progress.animateTo(0f, tween(250)) }
                        }
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text,
                color = if (pastHalf) contentColor else color,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Black,
                modifier = Modifier.clearAndSetSemantics { },
            )
        }
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            modifier = Modifier.clearAndSetSemantics { },
        )
    }
}

@Composable
fun InfoCard(title: String, message: String, modifier: Modifier = Modifier, action: (@Composable () -> Unit)? = null) {
    Surface(modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(message, style = MaterialTheme.typography.bodyMedium)
            action?.invoke()
        }
    }
}
