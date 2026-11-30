package ro.pub.cs.systems.eim.trailbuddy.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.HeroNumberStyle
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.OverlineStyle
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.StatNumberLargeStyle
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.StatNumberSmallStyle
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.StatNumberStyle
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.StatUnitStyle
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TbSpacing

enum class StatSize { Hero, Large, Medium, Small }

@Immutable
data class StatItem(
    val label: String,
    val value: String,
    val unit: String? = null,
    val icon: ImageVector? = null,
)

fun splitValueUnit(formatted: String): Pair<String, String?> {
    val text = formatted.trim()
    val space = text.lastIndexOf(' ')
    if (space <= 0 || space == text.lastIndex) return text to null
    val unit = text.substring(space + 1)
    val value = text.substring(0, space)

    if (unit.any { it.isDigit() } || value.any { it.isLetter() }) return text to null
    return value to unit
}

fun statItem(label: String, formatted: String, icon: ImageVector? = null): StatItem {
    val (value, unit) = splitValueUnit(formatted)
    return StatItem(label, value, unit, icon)
}

private fun numberStyle(size: StatSize): TextStyle = when (size) {
    StatSize.Hero -> HeroNumberStyle
    StatSize.Large -> StatNumberLargeStyle
    StatSize.Medium -> StatNumberStyle
    StatSize.Small -> StatNumberSmallStyle
}

private fun unitStyle(size: StatSize): TextStyle = when (size) {
    StatSize.Hero -> StatUnitStyle.copy(fontSize = 22.sp, lineHeight = 26.sp)
    StatSize.Large -> StatUnitStyle.copy(fontSize = 17.sp, lineHeight = 22.sp)
    StatSize.Medium -> StatUnitStyle
    StatSize.Small -> StatUnitStyle.copy(fontSize = 12.sp, lineHeight = 16.sp)
}

@Composable
fun StatBlock(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    unit: String? = null,
    size: StatSize = StatSize.Medium,
    icon: ImageVector? = null,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    valueColor: Color = Color.Unspecified,
    labelOnTop: Boolean = false,
    animated: Boolean = false,
) {
    val content = LocalContentColor.current
    val secondary = content.copy(alpha = 0.72f)
    if (animated) {
        Column(
            modifier.semantics(mergeDescendants = true) {},
            horizontalAlignment = horizontalAlignment,
        ) {
            if (labelOnTop) StatLabel(label, icon, secondary)
            Row(verticalAlignment = Alignment.Bottom) {
                RollingNumberText(
                    text = value,
                    style = numberStyle(size),
                    color = if (valueColor == Color.Unspecified) content else valueColor,
                )
                if (unit != null) {
                    Spacer(Modifier.width(4.dp))
                    Text(
                        unit,
                        style = unitStyle(size),
                        color = secondary,
                        maxLines = 1,
                        modifier = Modifier.padding(bottom = 3.dp),
                    )
                }
            }
            if (!labelOnTop) StatLabel(label, icon, secondary)
        }
        return
    }

    var scale by remember(value.length, unit, size) { mutableFloatStateOf(1f) }
    var fitted by remember(value.length, unit, size) { mutableStateOf(false) }
    val valueStyle = numberStyle(size).scaled(scale)
    val text = remember(value, unit, size, scale, secondary) {
        buildAnnotatedString {
            append(value)
            if (unit != null) {
                append(' ')
                withStyle(unitStyle(size).scaled(scale).toSpanStyle().copy(color = secondary)) { append(unit) }
            }
        }
    }

    Column(
        modifier.semantics(mergeDescendants = true) {},
        horizontalAlignment = horizontalAlignment,
    ) {
        if (labelOnTop) StatLabel(label, icon, secondary)
        Text(
            text,
            style = valueStyle,
            color = if (valueColor == Color.Unspecified) content else valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            onTextLayout = { result ->
                if (result.hasVisualOverflow && scale > MIN_STAT_SCALE) {
                    scale = (scale - 0.1f).coerceAtLeast(MIN_STAT_SCALE)
                } else {
                    fitted = true
                }
            },

            modifier = Modifier.drawWithContent { if (fitted) drawContent() },
        )
        if (!labelOnTop) StatLabel(label, icon, secondary)
    }
}

private const val MIN_STAT_SCALE = 0.6f

private fun TextStyle.scaled(factor: Float): TextStyle =
    if (factor == 1f) this else copy(fontSize = fontSize.scaledBy(factor), lineHeight = lineHeight.scaledBy(factor))

private fun TextUnit.scaledBy(factor: Float): TextUnit = if (isSpecified) this * factor else this

@Composable
private fun StatLabel(label: String, icon: ImageVector?, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 2.dp)) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(13.dp))
            Spacer(Modifier.width(4.dp))
        }
        Text(label.uppercase(), style = OverlineStyle, color = color, maxLines = 1)
    }
}

@Composable
fun StatBlock(
    item: StatItem,
    modifier: Modifier = Modifier,
    size: StatSize = StatSize.Medium,
    labelOnTop: Boolean = false,
    animated: Boolean = false,
) {
    StatBlock(item.value, item.label, modifier, item.unit, size, item.icon, labelOnTop = labelOnTop, animated = animated)
}

@Composable
fun StatGrid(
    stats: List<StatItem>,
    modifier: Modifier = Modifier,
    columns: Int = 2,
    size: StatSize = StatSize.Medium,
    dividers: Boolean = true,
    labelOnTop: Boolean = false,
    animated: Boolean = false,
) {
    val cols = columns.coerceAtLeast(1)
    val dividerColor = MaterialTheme.colorScheme.outlineVariant
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(TbSpacing.lg)) {
        stats.chunked(cols).forEach { row ->
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                row.forEachIndexed { index, item ->
                    if (index > 0 && dividers) {
                        Box(Modifier.fillMaxHeight().width(1.dp).background(dividerColor))
                    }
                    StatBlock(
                        item = item,
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = if (index > 0) TbSpacing.md else 0.dp),
                        size = size,
                        labelOnTop = labelOnTop,
                        animated = animated,
                    )
                }
                repeat(cols - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
fun MetricChip(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
        }
        Text(
            text,
            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
            color = LocalContentColor.current,
            maxLines = 1,
        )
    }
}
