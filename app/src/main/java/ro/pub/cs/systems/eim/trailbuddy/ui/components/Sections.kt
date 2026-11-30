package ro.pub.cs.systems.eim.trailbuddy.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.OverlineStyle
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TbIcons
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TbSize
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TbSpacing
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TbTheme
import kotlin.math.abs

enum class TrailMarkShape { Band, Dot, Triangle, Cross }

@Immutable
data class TrailMark(val shape: TrailMarkShape, val color: Color) {
    companion object {
        val Red = Color(0xFFC62828)
        val Blue = Color(0xFF1565C0)
        val Yellow = Color(0xFFF9A825)
        private val colors = listOf(Red, Blue, Yellow)

        fun forKey(key: String): TrailMark {
            val hash = key.hashCode().let { if (it == Int.MIN_VALUE) 0 else abs(it) }
            val shapes = TrailMarkShape.entries
            return TrailMark(shapes[hash % shapes.size], colors[(hash / shapes.size) % colors.size])
        }
    }
}

@Composable
fun TrailMarker(
    mark: TrailMark,
    modifier: Modifier = Modifier,
    height: Dp = TbSize.trailMarkerHeight,
) {
    val edge = MaterialTheme.colorScheme.outlineVariant
    val width = if (mark.shape == TrailMarkShape.Band) height * 0.6f else height
    Canvas(modifier.size(width, height)) {
        val radius = CornerRadius(2.dp.toPx())
        drawRoundRect(Color.White, cornerRadius = radius)
        drawRoundRect(edge, cornerRadius = radius, style = Stroke(width = 1.dp.toPx()))
        val w = size.width
        val h = size.height
        when (mark.shape) {
            TrailMarkShape.Band -> drawRect(mark.color, topLeft = Offset(0f, h / 3f), size = Size(w, h / 3f))
            TrailMarkShape.Dot -> drawCircle(mark.color, radius = w * 0.28f, center = Offset(w / 2f, h / 2f))
            TrailMarkShape.Triangle -> {
                val path = Path().apply {
                    moveTo(w * 0.5f, h * 0.2f)
                    lineTo(w * 0.82f, h * 0.78f)
                    lineTo(w * 0.18f, h * 0.78f)
                    close()
                }
                drawPath(path, mark.color)
            }
            TrailMarkShape.Cross -> {
                val stroke = w * 0.16f
                drawLine(mark.color, Offset(w * 0.25f, h * 0.25f), Offset(w * 0.75f, h * 0.75f), stroke, StrokeCap.Butt)
                drawLine(mark.color, Offset(w * 0.75f, h * 0.25f), Offset(w * 0.25f, h * 0.75f), stroke, StrokeCap.Butt)
            }
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    showMarker: Boolean = true,
    markerColor: Color = MaterialTheme.colorScheme.secondary,
    action: (@Composable () -> Unit)? = null,
) {
    Row(modifier.fillMaxWidth().padding(vertical = TbSpacing.xs), verticalAlignment = Alignment.CenterVertically) {
        if (showMarker) {
            TrailMarker(TrailMark(TrailMarkShape.Band, markerColor), height = 16.dp)
            Spacer(Modifier.width(10.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        action?.invoke()
    }
}

@Composable
fun SettingsGroup(
    title: String?,
    modifier: Modifier = Modifier,
    footer: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(TbSpacing.sm)) {
        if (title != null) {
            Text(
                title.uppercase(),
                style = OverlineStyle,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = TbSpacing.xs).semantics { heading() },
            )
        }
        Surface(
            shape = MaterialTheme.shapes.large,
            color = TbTheme.status.card,
            border = BorderStroke(1.dp, TbTheme.status.cardBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(vertical = TbSpacing.xs), content = content)
        }
        if (footer != null) {
            Text(
                footer,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = TbSpacing.sm),
            )
        }
    }
}

@Composable
fun SettingsRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    iconTint: Color = MaterialTheme.colorScheme.primary,
    onClick: (() -> Unit)? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .heightIn(min = TbSize.listItemMinHeight)
            .padding(horizontal = TbSpacing.lg, vertical = TbSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leading != null) {
            leading()
            Spacer(Modifier.width(TbSpacing.md))
        } else if (icon != null) {
            Box(
                Modifier
                    .size(TbSize.settingsIcon)
                    .background(iconTint.copy(alpha = 0.14f), RoundedCornerShape(TbSpacing.md)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(TbSpacing.md))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(TbSpacing.md))
            trailing()
        } else if (onClick != null) {
            Icon(TbIcons.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun SettingsDivider(inset: Dp = TbSpacing.lg) {
    HorizontalDivider(
        modifier = Modifier.padding(start = inset),
        thickness = 1.dp,
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
    )
}
