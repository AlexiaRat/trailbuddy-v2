package ro.pub.cs.systems.eim.trailbuddy.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.runtime.State
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.Forest
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.ForestBright
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.ForestDeep
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.ForestTeal
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.OverlineStyle
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TbMotion
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TbSize
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TbSpacing
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

fun Modifier.topoLines(
    color: Color,
    rings: Int = 9,
    centerX: Float = 0.85f,
    centerY: Float = 0.15f,
    seed: Int = 7,
    strokeWidth: Dp = 1.dp,
): Modifier = drawWithCache {
    val center = Offset(size.width * centerX, size.height * centerY)
    val maxRadius = hypot(size.width, size.height) * 0.9f
    val steps = 72
    val paths = (1..rings).map { ring ->
        val base = maxRadius * ring / rings
        Path().apply {
            for (i in 0..steps) {
                val angle = (i.toFloat() / steps) * 2f * PI.toFloat()
                val wobble = 1f +
                    0.08f * sin(3f * angle + seed + ring * 0.6f) +
                    0.05f * sin(5f * angle - seed * 0.7f + ring)
                val r = base * wobble
                val x = center.x + r * cos(angle)
                val y = center.y + r * sin(angle) * 0.8f
                if (i == 0) moveTo(x, y) else lineTo(x, y)
            }
            close()
        }
    }
    val stroke = Stroke(width = strokeWidth.toPx())
    onDrawBehind {
        paths.forEach { drawPath(it, color, style = stroke) }
    }
}

val HeaderGradient: List<Color> = listOf(ForestBright, Forest, ForestTeal, ForestDeep)

@Composable
fun GradientHeader(
    title: String,
    modifier: Modifier = Modifier,
    eyebrow: String? = null,
    subtitle: String? = null,
    colors: List<Color> = HeaderGradient,
    contentColor: Color = Color.White,
    shape: Shape = MaterialTheme.shapes.extraLarge,
    showTopo: Boolean = true,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    content: (@Composable ColumnScope.() -> Unit)? = null,
    animateTopo: Boolean = true,
) {
    val fill = if (colors.size >= 2) {
        Modifier.background(Brush.linearGradient(colors))
    } else {
        Modifier.background(colors.firstOrNull() ?: Forest)
    }
    val drift = rememberAmbientDrift(enabled = showTopo && animateTopo)
    Box(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .then(fill)

            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = 0.14f), Color.Transparent),
                        center = Offset(size.width * 0.1f, 0f),
                        radius = size.maxDimension * 0.7f,
                    ),
                    radius = size.maxDimension * 0.7f,
                    center = Offset(size.width * 0.1f, 0f),
                )
            },
    ) {
        if (showTopo) {
            Box(
                Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        val d = drift?.value ?: 0f
                        translationX = d * 10.dp.toPx()
                        translationY = d * -6.dp.toPx()
                        val scale = 1f + 0.03f * d
                        scaleX = scale
                        scaleY = scale
                    }
                    .topoLines(contentColor.copy(alpha = 0.10f)),
            )
        }
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            Column(
                Modifier.fillMaxWidth().padding(TbSpacing.xl),
                verticalArrangement = Arrangement.spacedBy(TbSpacing.lg),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (leading != null) {
                        leading()
                        Spacer(Modifier.width(TbSpacing.lg))
                    }
                    Column(Modifier.weight(1f)) {
                        if (eyebrow != null) {
                            Text(eyebrow.uppercase(), style = OverlineStyle, color = contentColor.copy(alpha = 0.8f))
                        }
                        Text(
                            title,
                            style = MaterialTheme.typography.headlineMedium,
                            color = contentColor,
                            modifier = Modifier.semantics { heading() },
                        )
                        if (subtitle != null) {
                            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = contentColor.copy(alpha = 0.85f))
                        }
                    }
                    trailing?.invoke()
                }
                content?.invoke(this)
            }
        }
    }
}

@Composable
private fun rememberAmbientDrift(enabled: Boolean, durationMs: Int = TbMotion.AMBIENT): State<Float>? {
    if (!enabled || rememberReducedMotion()) return null
    return rememberInfiniteTransition(label = "ambientDrift").animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(durationMs, easing = TbMotion.Standard), RepeatMode.Reverse),
        label = "ambientDriftValue",
    )
}

@Composable
fun EmptyState(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    action: (@Composable () -> Unit)? = null,
) {
    val cs = MaterialTheme.colorScheme
    val float = rememberAmbientDrift(enabled = true, durationMs = TbMotion.AMBIENT / 2)
    val spin: State<Float>? = if (float != null) {
        rememberInfiniteTransition(label = "emptySpin").animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(60_000, easing = LinearEasing)),
            label = "emptySpinAngle",
        )
    } else {
        null
    }
    Column(
        modifier
            .fillMaxWidth()
            .staggeredAppear(0)
            .padding(horizontal = TbSpacing.xl, vertical = TbSpacing.xxl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(TbSpacing.md),
    ) {
        Box(
            Modifier
                .size(120.dp)
                .clip(CircleShape)
                .background(cs.surfaceContainerLow),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier
                    .matchParentSize()
                    .graphicsLayer { rotationZ = spin?.value ?: 0f }
                    .topoLines(cs.primary.copy(alpha = 0.22f), rings = 6, centerX = 0.5f, centerY = 0.5f),
            )
            Box(
                Modifier
                    .graphicsLayer { translationY = (float?.value ?: 0f) * 4.dp.toPx() }
                    .size(64.dp)
                    .background(cs.primaryContainer, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                if (icon != null) {
                    Icon(icon, contentDescription = null, tint = cs.onPrimaryContainer, modifier = Modifier.size(32.dp))
                }
            }
        }
        Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Text(message, style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant, textAlign = TextAlign.Center)
        if (action != null) {
            Spacer(Modifier.height(TbSpacing.xs))
            action()
        }
    }
}

private val AvatarPalette: List<Pair<Color, Color>> = listOf(
    Color(0xFFCDE8D8) to Color(0xFF0B2A1C),
    Color(0xFFFFDDB8) to Color(0xFF2E1600),
    Color(0xFFCAE6FF) to Color(0xFF001E30),
    Color(0xFFEBDDF5) to Color(0xFF2A1438),
    Color(0xFFF5E6A8) to Color(0xFF2B2300),
)

fun initialsOf(name: String): String {
    val letters = name.replace(Regex("\\([^)]*\\)"), " ")
        .split(' ', '-', '.')
        .mapNotNull { word -> word.firstOrNull { it.isLetterOrDigit() } }
    return when {
        letters.isEmpty() -> "?"
        letters.size == 1 -> letters[0].uppercase()
        else -> (letters[0].toString() + letters[1]).uppercase()
    }
}

@Composable
fun InitialsAvatar(
    name: String,
    modifier: Modifier = Modifier,
    size: Dp = TbSize.avatarSmall,
    ring: Color? = null,
    pulseRing: Boolean = false,
) {
    val hash = name.hashCode().let { if (it == Int.MIN_VALUE) 0 else abs(it) }
    val (container, content) = AvatarPalette[hash % AvatarPalette.size]
    val ringColor by animateColorAsState(
        targetValue = ring ?: Color.Transparent,
        animationSpec = tween(TbMotion.MEDIUM, easing = TbMotion.Standard),
        label = "avatarRing",
    )
    val wave: State<Float>? = if (ring != null && pulseRing && !rememberReducedMotion()) {
        rememberInfiniteTransition(label = "avatarWave").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(TbMotion.PULSE * 2, easing = LinearEasing)),
            label = "avatarWaveProgress",
        )
    } else {
        null
    }
    Box(
        modifier
            .size(size)
            .drawBehind {
                val radius = this.size.minDimension / 2f
                val stroke = 2.dp.toPx()
                val p = wave?.value
                if (p != null) {
                    drawCircle(
                        color = ringColor.copy(alpha = ringColor.alpha * 0.6f * (1f - p)),
                        radius = radius + p * 8.dp.toPx(),
                        style = Stroke(width = stroke),
                    )
                }
                if (ring != null) {
                    drawCircle(ringColor, radius = radius - stroke / 2f, style = Stroke(width = stroke))
                }
            }
            .padding(if (ring != null) 4.dp else 0.dp)
            .clip(CircleShape)
            .background(container),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            initialsOf(name),
            color = content,
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = 16.sp * (size.value / 40f),
                lineHeight = TextUnit.Unspecified,
                fontWeight = FontWeight.SemiBold,
            ),
            maxLines = 1,
        )
    }
}
