package ro.pub.cs.systems.eim.trailbuddy.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.Forest
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.ForestDeep
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.OverlineStyle
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.StatNumberStyle
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.StatUnitStyle
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TbMotion
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TbSpacing
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TbTheme
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.WarnAmber
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

private val TWO_PI: Float = (2.0 * PI).toFloat()

@Composable
private fun rememberLoop(
    durationMillis: Int,
    running: Boolean,
    label: String,
    repeatMode: RepeatMode = RepeatMode.Restart,
    easing: Easing = LinearEasing,
    idleValue: Float = 0f,
): State<Float> {
    if (!running) return remember(idleValue) { mutableFloatStateOf(idleValue) }
    val transition = rememberInfiniteTransition(label = label)
    return transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(durationMillis, easing = easing), repeatMode),
        label = label,
    )
}

@Composable
fun LivingHeroHeader(
    title: String,
    modifier: Modifier = Modifier,
    eyebrow: String? = null,
    subtitle: String? = null,
    colors: List<Color> = HeaderGradient,
    contentColor: Color = Color.White,
    shape: Shape = MaterialTheme.shapes.extraLarge,
    trailing: (@Composable () -> Unit)? = null,
    content: (@Composable ColumnScope.() -> Unit)? = null,
) {
    val reduced = rememberReducedMotion()
    val drift = rememberLoop(18_000, !reduced, "heroDrift")
    val glow = rememberLoop(4_800, !reduced, "heroGlow", RepeatMode.Reverse, TbMotion.Standard, idleValue = 0.5f)
    Box(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .livingBackdrop(colors, contentColor, drift, glow),
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(TbSpacing.xl),
                verticalArrangement = Arrangement.spacedBy(TbSpacing.lg),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(
                        Modifier
                            .weight(1f)
                            .staggeredAppear(0),
                    ) {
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
                    if (trailing != null) {
                        Box(
                            Modifier
                                .staggeredAppear(1)
                                .graphicsLayer {
                                    translationY = sin(drift.value * TWO_PI * 4f) * 3.dp.toPx()
                                    rotationZ = sin(drift.value * TWO_PI * 2f) * 2f
                                },
                        ) { trailing() }
                    }
                }
                content?.invoke(this)
            }
        }
    }
}

private fun Modifier.livingBackdrop(
    colors: List<Color>,
    lineColor: Color,
    drift: State<Float>,
    glow: State<Float>,
): Modifier = drawWithCache {
    val w = size.width
    val h = size.height
    val stops = when {
        colors.size >= 2 -> colors
        colors.size == 1 -> listOf(colors[0], colors[0])
        else -> listOf(Forest, ForestDeep)
    }
    val peak = Offset(w * 0.84f, h * 0.18f)
    val maxRadius = hypot(w, h) * 0.95f
    val ringCount = 10
    val contours = (1..ringCount).map { ring -> contourRing(peak, maxRadius * ring / ringCount, ring) }
    val hairline = Stroke(width = 1.dp.toPx())
    val lightRadius = max(w, h) * 0.65f
    onDrawBehind {
        if (w <= 0f || h <= 0f) return@onDrawBehind
        val a = drift.value * TWO_PI
        val g = glow.value
        val sx = cos(a) * w * 0.3f
        val sy = sin(a) * h * 0.3f
        drawRect(Brush.linearGradient(stops, start = Offset(-sx, -sy), end = Offset(w + sx, h + sy)))

        val light = Offset(w * (0.72f + 0.14f * cos(a)), h * (0.2f + 0.16f * sin(2f * a)))
        drawCircle(
            brush = Brush.radialGradient(
                listOf(lineColor.copy(alpha = 0.08f + 0.10f * g), Color.Transparent),
                center = light,
                radius = lightRadius,
            ),
            radius = lightRadius,
            center = light,
        )

        translate(left = w * 0.025f * sin(a), top = h * 0.035f * cos(a)) {
            scale(1f + 0.025f * g, pivot = peak) {
                contours.forEach { drawPath(it, lineColor.copy(alpha = 0.11f), style = hairline) }
            }
        }
    }
}

private fun contourRing(peak: Offset, radius: Float, ring: Int, seed: Int = 11): Path = Path().apply {
    val steps = 72
    for (i in 0..steps) {
        val angle = i.toFloat() / steps * TWO_PI
        val wobble = 1f +
            0.08f * sin(3f * angle + seed + ring * 0.6f) +
            0.05f * sin(5f * angle - seed * 0.7f + ring)
        val r = radius * wobble
        val x = peak.x + r * cos(angle)
        val y = peak.y + r * sin(angle) * 0.8f
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

private enum class GlyphKind { ClearDay, ClearNight, PartlyDay, PartlyNight, Overcast, Fog, Rain, Snow, Storm }

private fun glyphKind(code: Int?, isDay: Boolean): GlyphKind = when (code) {
    0, 1 -> if (isDay) GlyphKind.ClearDay else GlyphKind.ClearNight
    2 -> if (isDay) GlyphKind.PartlyDay else GlyphKind.PartlyNight
    45, 48 -> GlyphKind.Fog
    in 51..67, in 80..82 -> GlyphKind.Rain
    in 71..77, 85, 86 -> GlyphKind.Snow
    in 95..99 -> GlyphKind.Storm
    else -> GlyphKind.Overcast
}

@Composable
fun WeatherGlyph(
    code: Int?,
    isDay: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
    animated: Boolean = true,
    contentDescription: String? = null,
) {
    val kind = glyphKind(code, isDay)
    val run = animated && !rememberReducedMotion()
    val hasSun = kind == GlyphKind.ClearDay || kind == GlyphKind.PartlyDay
    val falls = kind == GlyphKind.Rain || kind == GlyphKind.Snow || kind == GlyphKind.Storm
    val spin = rememberLoop(30_000, run && hasSun, "sunSpin")
    val sway = rememberLoop(3_600, run, "cloudSway", RepeatMode.Reverse, TbMotion.Standard, idleValue = 0.5f)
    val fall = rememberLoop(if (kind == GlyphKind.Storm) 2_600 else 1_300, run && falls, "precipitation")

    val cs = MaterialTheme.colorScheme
    val sunColor = WarnAmber
    val moonColor = WarnAmber.copy(alpha = 0.85f)
    val cloudFill = cs.surfaceContainerHighest
    val cloudBack = cs.outlineVariant
    val cloudLine = cs.outline
    val water = TbTheme.status.info

    Spacer(
        modifier
            .size(size)
            .then(if (contentDescription != null) Modifier.semantics { this.contentDescription = contentDescription } else Modifier)
            .drawWithCache {
                val u = this.size.minDimension
                val ox = (this.size.width - u) / 2f
                val oy = (this.size.height - u) / 2f
                fun at(x: Float, y: Float) = Offset(ox + x * u, oy + y * u)

                val outline = Stroke(width = u * 0.03f, join = StrokeJoin.Round)
                val sunCenter = if (kind == GlyphKind.ClearDay) at(0.5f, 0.5f) else at(0.36f, 0.34f)
                val sunRadius = u * if (kind == GlyphKind.ClearDay) 0.2f else 0.15f
                val moonCenter = if (kind == GlyphKind.ClearNight) at(0.5f, 0.5f) else at(0.38f, 0.34f)
                val moonRadius = u * if (kind == GlyphKind.ClearNight) 0.26f else 0.17f
                val crescent = crescentPath(moonCenter, moonRadius)
                val front = when (kind) {
                    GlyphKind.PartlyDay, GlyphKind.PartlyNight -> cloudPath(ox + u * 0.2f, oy + u * 0.38f, u * 0.7f, u * 0.38f)
                    GlyphKind.Overcast -> cloudPath(ox + u * 0.24f, oy + u * 0.36f, u * 0.68f, u * 0.38f)
                    else -> cloudPath(ox + u * 0.12f, oy + u * 0.12f, u * 0.76f, u * 0.42f)
                }
                val back = cloudPath(ox + u * 0.08f, oy + u * 0.16f, u * 0.58f, u * 0.32f)
                val bolt = Path().apply {
                    moveTo(ox + u * 0.53f, oy + u * 0.50f)
                    lineTo(ox + u * 0.41f, oy + u * 0.72f)
                    lineTo(ox + u * 0.50f, oy + u * 0.72f)
                    lineTo(ox + u * 0.45f, oy + u * 0.93f)
                    lineTo(ox + u * 0.63f, oy + u * 0.64f)
                    lineTo(ox + u * 0.54f, oy + u * 0.64f)
                    lineTo(ox + u * 0.61f, oy + u * 0.50f)
                    close()
                }

                onDrawBehind {
                    if (u <= 0f) return@onDrawBehind
                    val s = sway.value
                    val drift = (s - 0.5f) * u * 0.08f
                    fun cloud(path: Path, dx: Float) {
                        translate(left = dx) {
                            drawPath(path, cloudFill)
                            drawPath(path, cloudLine, style = outline)
                        }
                    }
                    when (kind) {
                        GlyphKind.ClearDay -> drawSun(sunCenter, sunRadius, spin.value * 360f, sunColor)

                        GlyphKind.ClearNight -> {
                            rotate((s - 0.5f) * 14f, pivot = moonCenter) { drawPath(crescent, moonColor) }
                            drawCircle(moonColor.copy(alpha = 0.35f + 0.6f * s), radius = u * 0.022f, center = at(0.8f, 0.22f))
                            drawCircle(moonColor.copy(alpha = 0.95f - 0.6f * s), radius = u * 0.018f, center = at(0.74f, 0.74f))
                        }

                        GlyphKind.PartlyDay -> {
                            drawSun(sunCenter, sunRadius, spin.value * 360f, sunColor)
                            cloud(front, drift)
                        }

                        GlyphKind.PartlyNight -> {
                            rotate((s - 0.5f) * 10f, pivot = moonCenter) { drawPath(crescent, moonColor) }
                            cloud(front, drift)
                        }

                        GlyphKind.Overcast -> {
                            translate(left = -drift * 0.7f) { drawPath(back, cloudBack) }
                            cloud(front, drift)
                        }

                        GlyphKind.Fog -> repeat(4) { i ->
                            val dir = if (i % 2 == 0) 1f else -1f
                            val dx = (s - 0.5f) * u * 0.12f * dir
                            val y = oy + u * (0.3f + 0.14f * i)
                            val inset = if (i % 2 == 0) 0.14f else 0.22f
                            drawLine(
                                color = cloudLine.copy(alpha = 0.85f - 0.12f * i),
                                start = Offset(ox + u * inset + dx, y),
                                end = Offset(ox + u * (1f - inset) + dx, y),
                                strokeWidth = u * 0.06f,
                                cap = StrokeCap.Round,
                            )
                        }

                        GlyphKind.Rain -> {
                            drawDrops(fall.value, ox, oy, u, water)
                            cloud(front, drift * 0.5f)
                        }

                        GlyphKind.Snow -> {
                            repeat(3) { i ->
                                val phase = (fall.value + i / 3f) % 1f
                                val x = ox + u * (0.32f + 0.18f * i) + sin((phase * 2f + i) * PI.toFloat()) * u * 0.03f
                                val y = oy + u * (0.56f + 0.32f * phase)
                                drawCircle(water.copy(alpha = 1f - phase * 0.8f), radius = u * 0.04f, center = Offset(x, y))
                            }
                            cloud(front, drift * 0.5f)
                        }

                        GlyphKind.Storm -> {
                            val f = fall.value
                            val flash = when {
                                f < 0.06f -> 1f
                                f < 0.12f -> 0.3f
                                f < 0.18f -> 1f
                                else -> 0.55f
                            }
                            drawPath(bolt, sunColor.copy(alpha = flash))
                            cloud(front, drift * 0.5f)
                        }
                    }
                }
            },
    )
}

private fun DrawScope.drawSun(center: Offset, radius: Float, degrees: Float, color: Color) {
    drawCircle(color.copy(alpha = 0.16f), radius = radius * 1.75f, center = center)
    rotate(degrees, pivot = center) {
        val inner = radius * 1.3f
        val outer = radius * 1.62f
        repeat(8) { i ->
            val a = i * TWO_PI / 8f
            drawLine(
                color = color,
                start = Offset(center.x + cos(a) * inner, center.y + sin(a) * inner),
                end = Offset(center.x + cos(a) * outer, center.y + sin(a) * outer),
                strokeWidth = radius * 0.2f,
                cap = StrokeCap.Round,
            )
        }
    }
    drawCircle(color, radius = radius, center = center)
}

private fun DrawScope.drawDrops(fall: Float, ox: Float, oy: Float, u: Float, color: Color) {
    repeat(3) { i ->
        val phase = (fall + i / 3f) % 1f
        val x = ox + u * (0.32f + 0.18f * i)
        val y = oy + u * (0.52f + 0.34f * phase)
        val length = u * 0.1f
        drawLine(
            color = color.copy(alpha = 1f - phase),
            start = Offset(x + length * 0.25f, y),
            end = Offset(x, y + length),
            strokeWidth = u * 0.045f,
            cap = StrokeCap.Round,
        )
    }
}

private fun cloudPath(left: Float, top: Float, width: Float, height: Float): Path {
    val baseTop = top + height * 0.48f
    val bottom = top + height
    val base = Path().apply {
        addRoundRect(RoundRect(left, baseTop, left + width, bottom, CornerRadius((bottom - baseTop) / 2f)))
    }
    val small = Path().apply { addOval(Rect(Offset(left + width * 0.32f, top + height * 0.56f), height * 0.32f)) }
    val big = Path().apply { addOval(Rect(Offset(left + width * 0.6f, top + height * 0.44f), height * 0.44f)) }
    val partial = Path().apply { op(base, small, PathOperation.Union) }
    return Path().apply { op(partial, big, PathOperation.Union) }
}

private fun crescentPath(center: Offset, radius: Float): Path {
    val disc = Path().apply { addOval(Rect(center, radius)) }
    val bite = Path().apply { addOval(Rect(Offset(center.x + radius * 0.42f, center.y - radius * 0.32f), radius * 0.82f)) }
    return Path().apply { op(disc, bite, PathOperation.Difference) }
}

fun Modifier.breathingGlow(
    color: Color,
    diameter: Dp,
    enabled: Boolean = true,
    spread: Dp = 12.dp,
): Modifier = composed {
    val run = enabled && !rememberReducedMotion()
    val breath = rememberLoop(2_600, run, "breath", RepeatMode.Reverse, TbMotion.Standard, idleValue = 0.6f)
    drawBehind {
        if (!enabled) return@drawBehind
        val b = breath.value
        val r = diameter.toPx() / 2f
        if (r <= 0f) return@drawBehind
        val spreadPx = spread.toPx()
        val center = Offset(this.size.width / 2f, r)
        val reach = r + spreadPx * (0.55f + 0.45f * b)
        drawCircle(
            brush = Brush.radialGradient(
                (r * 0.9f / reach) to color.copy(alpha = 0.34f * (0.55f + 0.45f * b)),
                1f to Color.Transparent,
                center = center,
                radius = reach,
            ),
            radius = reach,
            center = center,
        )
        if (run) {
            drawCircle(
                color = color.copy(alpha = 0.4f * (1f - b)),
                radius = r + spreadPx * b,
                center = center,
                style = Stroke(width = 1.5.dp.toPx()),
            )
        }
    }
}

fun Modifier.rippleRings(
    color: Color,
    enabled: Boolean = true,
    rings: Int = 3,
    spread: Dp = 28.dp,
    durationMillis: Int = 2_400,
): Modifier = composed {
    val run = enabled && !rememberReducedMotion()
    val t = rememberLoop(durationMillis, run, "ripples")
    drawBehind {
        if (!enabled) return@drawBehind
        val base = this.size.minDimension / 2f
        val reach = spread.toPx()
        if (!run) {
            drawCircle(color.copy(alpha = 0.18f), radius = base + reach * 0.35f)
            return@drawBehind
        }
        val count = rings.coerceAtLeast(1)
        repeat(count) { i ->
            val p = (t.value + i.toFloat() / count) % 1f
            drawCircle(color.copy(alpha = 0.26f * (1f - p)), radius = base + reach * p)
            drawCircle(
                color = color.copy(alpha = 0.5f * (1f - p)),
                radius = base + reach * p,
                style = Stroke(width = 1.5.dp.toPx()),
            )
        }
    }
}

@Composable
fun DrawnCheckmark(
    modifier: Modifier = Modifier,
    color: Color = Color.White,
    circleColor: Color = color.copy(alpha = 0.16f),
    strokeWidth: Dp = 6.dp,
) {
    val reduced = rememberReducedMotion()
    val circle = remember { Animatable(if (reduced) 1f else 0f) }
    val check = remember { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (check.value < 1f) {
            launch { circle.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = 260f)) }
            delay(220)
            check.animateTo(1f, tween(520, easing = TbMotion.Enter))
        }
    }
    Spacer(
        modifier.drawWithCache {
            val s = this.size.minDimension
            val c = Offset(this.size.width / 2f, this.size.height / 2f)
            val path = Path().apply {
                moveTo(c.x - s * 0.2f, c.y + s * 0.01f)
                lineTo(c.x - s * 0.06f, c.y + s * 0.15f)
                lineTo(c.x + s * 0.22f, c.y - s * 0.14f)
            }
            val measure = PathMeasure().apply { setPath(path, false) }
            val length = measure.length
            val segment = Path()
            val stroke = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            val ring = Stroke(width = 2.dp.toPx())
            onDrawBehind {
                val cp = circle.value
                if (cp > 0f) {
                    drawCircle(circleColor, radius = s / 2f * cp)
                    drawCircle(color.copy(alpha = 0.45f * cp.coerceAtMost(1f)), radius = s / 2f * cp, style = ring)
                }
                val p = check.value
                if (p > 0f) {
                    segment.reset()
                    measure.getSegment(0f, length * p, segment, true)
                    drawPath(segment, color, style = stroke)
                }
            }
        },
    )
}

@Composable
fun VoiceBars(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    active: Boolean = true,
    bars: Int = 5,
) {
    val run = active && !rememberReducedMotion()
    val t = rememberLoop(1_100, run, "voiceBars")
    Spacer(
        modifier
            .size(width = 56.dp, height = 28.dp)
            .drawBehind {
                val n = bars.coerceAtLeast(1)
                val barWidth = this.size.width / (n * 2f - 1f)
                val phase = t.value * TWO_PI
                repeat(n) { i ->
                    val level = if (run) {
                        0.22f + 0.78f * abs(sin(phase + i * 1.1f) * cos(phase * 0.5f + i * 0.7f))
                    } else {
                        if (i % 2 == 0) 0.3f else 0.45f
                    }
                    val h = this.size.height * level
                    drawRoundRect(
                        color = color.copy(alpha = if (active) 1f else 0.5f),
                        topLeft = Offset(i * barWidth * 2f, (this.size.height - h) / 2f),
                        size = Size(barWidth, h),
                        cornerRadius = CornerRadius(barWidth / 2f),
                    )
                }
            },
    )
}

fun Modifier.popIn(delayMillis: Int = 0): Modifier = composed {
    val reduced = rememberReducedMotion()
    val progress = remember { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (progress.value < 1f) {
            delay(delayMillis.toLong())
            progress.animateTo(1f, spring(dampingRatio = 0.6f, stiffness = 380f))
        }
    }
    graphicsLayer {
        val p = progress.value
        alpha = p.coerceIn(0f, 1f)
        val s = 0.8f + 0.2f * p
        scaleX = s
        scaleY = s
    }
}

fun Modifier.revealFromStart(key: Any?, durationMillis: Int = 1_100, delayMillis: Int = 150): Modifier = composed {
    val reduced = rememberReducedMotion()
    val progress = remember(key) { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(key) {
        if (progress.value < 1f) {
            delay(delayMillis.toLong())
            progress.animateTo(1f, tween(durationMillis, easing = TbMotion.Standard))
        }
    }
    drawWithContent {
        val p = progress.value
        if (p >= 1f) {
            drawContent()
        } else if (p > 0f) {
            clipRect(right = this.size.width * p) { this@drawWithContent.drawContent() }
        }
    }
}

@Composable
fun rememberCountUpProgress(key: Any?, durationMillis: Int = 900, delayMillis: Int = 120): State<Float> {
    val reduced = rememberReducedMotion()
    val progress = remember(key) { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(key) {
        if (progress.value < 1f) {
            delay(delayMillis.toLong())
            progress.animateTo(1f, tween(durationMillis, easing = TbMotion.Standard))
        }
    }
    return progress.asState()
}

@Composable
fun SlidingSegmentedSelector(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val reduced = rememberReducedMotion()
    val position by animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = if (reduced) snap<Float>() else spring<Float>(dampingRatio = 0.75f, stiffness = 420f),
        label = "segmentThumb",
    )
    val thumb = cs.surfaceBright
    val edge = cs.outlineVariant
    val count = options.size.coerceAtLeast(1)
    Row(
        modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(cs.surfaceContainerHigh)
            .drawBehind {
                val inset = 4.dp.toPx()
                val segment = (this.size.width - inset * 2f) / count
                val h = this.size.height - inset * 2f
                if (segment <= 0f || h <= 0f) return@drawBehind
                val left = inset + segment * position.coerceIn(0f, (count - 1).toFloat())
                val radius = CornerRadius(h / 2f)
                drawRoundRect(thumb, topLeft = Offset(left, inset), size = Size(segment, h), cornerRadius = radius)
                drawRoundRect(
                    edge,
                    topLeft = Offset(left, inset),
                    size = Size(segment, h),
                    cornerRadius = radius,
                    style = Stroke(width = 1.dp.toPx()),
                )
            }
            .padding(4.dp),
    ) {
        options.forEachIndexed { index, label ->
            val isSelected = index == selectedIndex
            val textColor by animateColorAsState(
                if (isSelected) cs.onSurface else cs.onSurfaceVariant,
                tween(TbMotion.MEDIUM),
                label = "segmentText",
            )
            Box(
                Modifier
                    .weight(1f)

                    .height(40.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Tab) { onSelect(index) }
                    .semantics { this.selected = isSelected },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelLarge,
                    color = textColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
        }
    }
}

@Composable
fun GrowingBarChart(
    values: List<Float>,
    labels: List<String>,
    modifier: Modifier = Modifier,
    highlightIndex: Int? = values.lastIndex.takeIf { it >= 0 },
    barColor: Color = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
    highlightColor: Color = MaterialTheme.colorScheme.primary,
    chartHeight: Dp = 120.dp,
    contentDescription: String? = null,
) {
    val reduced = rememberReducedMotion()
    val grow = remember { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(values, labels) {
        if (reduced) {
            grow.snapTo(1f)
        } else {
            grow.snapTo(0f)
            grow.animateTo(1f, tween(750, easing = TbMotion.Standard))
        }
    }
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    Column(modifier) {
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(chartHeight)
                .then(if (contentDescription != null) Modifier.semantics { this.contentDescription = contentDescription } else Modifier),
        ) {
            drawLine(gridColor, Offset(0f, this.size.height), Offset(this.size.width, this.size.height), 1.dp.toPx())
            val count = values.size
            if (count == 0) return@Canvas
            val maxValue = values.maxOrNull()?.takeIf { it > 0f } ?: 1f
            val slot = this.size.width / count
            val barWidth = min(slot * 0.56f, 28.dp.toPx())
            val minBar = 3.dp.toPx()
            val usable = this.size.height - 4.dp.toPx()
            val g = grow.value

            val step = if (count > 1) 0.4f / (count - 1) else 0f
            values.forEachIndexed { i, v ->
                val p = ((g - i * step) / 0.6f).coerceIn(0f, 1f)
                val eased = 1f - (1f - p) * (1f - p)
                val full = if (v <= 0f) minBar else max(usable * (v / maxValue), minBar)
                val h = full * eased
                if (h < 0.5f) return@forEachIndexed
                val left = slot * i + (slot - barWidth) / 2f
                drawRoundRect(
                    color = if (i == highlightIndex) highlightColor else barColor,
                    topLeft = Offset(left, this.size.height - h),
                    size = Size(barWidth, h),
                    cornerRadius = CornerRadius(min(min(barWidth / 2f, 6.dp.toPx()), h / 2f)),
                )
            }
        }
        if (labels.isNotEmpty()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
            ) {
                labels.forEachIndexed { i, label ->
                    Text(
                        label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (i == highlightIndex) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        maxLines = 1,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
fun RollingStat(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    unit: String? = null,
    icon: ImageVector? = null,
    valueStyle: TextStyle = StatNumberStyle,
    unitStyle: TextStyle = StatUnitStyle,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    valueColor: Color = Color.Unspecified,
) {
    val content = LocalContentColor.current
    val secondary = content.copy(alpha = 0.72f)
    val spoken = if (unit != null) "$label: $value $unit" else "$label: $value"
    Column(
        modifier.clearAndSetSemantics { contentDescription = spoken },
        horizontalAlignment = horizontalAlignment,
    ) {
        FitWidth {
            Row {
                RollingNumberText(
                    text = value,
                    modifier = Modifier.alignByBaseline(),
                    style = valueStyle,
                    color = if (valueColor == Color.Unspecified) content else valueColor,
                )
                if (unit != null) {
                    Spacer(Modifier.width(4.dp))
                    Text(
                        unit,
                        style = unitStyle,
                        color = secondary,
                        maxLines = 1,
                        modifier = Modifier.alignByBaseline(),
                    )
                }
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(vertical = 2.dp),
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = secondary, modifier = Modifier.size(13.dp))
                Spacer(Modifier.width(4.dp))
            }
            Text(label.uppercase(), style = OverlineStyle, color = secondary, maxLines = 1)
        }
    }
}

@Composable
private fun FitWidth(modifier: Modifier = Modifier, minScale: Float = 0.55f, content: @Composable () -> Unit) {
    Layout(content = content, modifier = modifier) { measurables, constraints ->
        val placeable = measurables.first().measure(Constraints(maxHeight = constraints.maxHeight))
        val fits = !constraints.hasBoundedWidth || placeable.width <= constraints.maxWidth
        val scale = if (fits || placeable.width == 0) 1f else (constraints.maxWidth.toFloat() / placeable.width).coerceAtLeast(minScale)
        val width = (placeable.width * scale).roundToInt().coerceIn(constraints.minWidth, constraints.maxWidth)
        val height = (placeable.height * scale).roundToInt().coerceIn(constraints.minHeight, constraints.maxHeight)
        layout(width, height) {
            placeable.placeWithLayer(0, 0) {
                scaleX = scale
                scaleY = scale
                transformOrigin = TransformOrigin(0f, 0f)
            }
        }
    }
}
