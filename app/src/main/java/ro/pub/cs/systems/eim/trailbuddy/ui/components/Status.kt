package ro.pub.cs.systems.eim.trailbuddy.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TbElevation
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TbMotion
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TbSpacing
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TbTheme

enum class PillTone { Neutral, Brand, Success, Warning, Danger, Info }

@Immutable
data class ToneColors(val content: Color, val container: Color, val accent: Color)

@Composable
@ReadOnlyComposable
fun toneColors(tone: PillTone): ToneColors {
    val cs = MaterialTheme.colorScheme
    val s = TbTheme.status
    return when (tone) {
        PillTone.Neutral -> ToneColors(cs.onSurfaceVariant, cs.surfaceContainerHigh, cs.outline)
        PillTone.Brand -> ToneColors(cs.onPrimaryContainer, cs.primaryContainer, cs.primary)
        PillTone.Success -> ToneColors(s.onSuccessContainer, s.successContainer, s.success)
        PillTone.Warning -> ToneColors(s.onWarningContainer, s.warningContainer, s.warning)
        PillTone.Danger -> ToneColors(s.onDangerContainer, s.dangerContainer, s.danger)
        PillTone.Info -> ToneColors(s.onInfoContainer, s.infoContainer, s.info)
    }
}

@Composable
fun StatusPill(
    text: String,
    modifier: Modifier = Modifier,
    tone: PillTone = PillTone.Neutral,
    icon: ImageVector? = null,
    showDot: Boolean = icon == null,
    elevated: Boolean = false,
    onClick: (() -> Unit)? = null,
    pulse: Boolean = false,
) {
    val target = toneColors(tone)
    val spec = tween<Color>(TbMotion.MEDIUM, easing = TbMotion.Standard)
    val container by animateColorAsState(target.container, spec, label = "pillContainer")
    val content by animateColorAsState(target.content, spec, label = "pillContent")
    val accent by animateColorAsState(target.accent, spec, label = "pillAccent")
    Row(
        modifier
            .then(if (elevated) Modifier.shadow(TbElevation.raised, CircleShape) else Modifier)
            .clip(CircleShape)

            .drawBehind { drawRect(container) }
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .animateContentSize(tween(TbMotion.MEDIUM, easing = TbMotion.Standard))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(6.dp))
        } else if (showDot) {
            PulsingDot(color = accent, size = 7.dp, pulse = pulse)
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text,
            style = MaterialTheme.typography.labelMedium,
            color = content,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun PulsingDot(
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 8.dp,
    pulse: Boolean = true,
) {
    val animate = pulse && !rememberReducedMotion()
    val progress: State<Float>? = if (animate) {
        rememberInfiniteTransition(label = "dotPulse").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(TbMotion.PULSE, easing = LinearEasing)),
            label = "dotPulseProgress",
        )
    } else {
        null
    }
    Box(
        modifier
            .size(size)
            .drawBehind {
                val radius = this.size.minDimension / 2f
                val p = progress?.value
                if (p != null) {
                    drawCircle(color.copy(alpha = 0.4f * (1f - p)), radius = radius * (1f + 1.6f * p))
                }
                drawCircle(color, radius = radius)
            },
    )
}

@Composable
fun InlineBanner(
    text: String,
    modifier: Modifier = Modifier,
    tone: PillTone = PillTone.Warning,
    title: String? = null,
    icon: ImageVector? = defaultToneIcon(tone),
    action: (@Composable () -> Unit)? = null,
) {
    val target = toneColors(tone)
    val spec = tween<Color>(TbMotion.MEDIUM, easing = TbMotion.Standard)
    val container by animateColorAsState(target.container, spec, label = "bannerContainer")
    val colors = target
    Row(
        modifier
            .fillMaxWidth()
            .staggeredAppear(0)
            .clip(MaterialTheme.shapes.medium)
            .drawBehind { drawRect(container) }
            .animateContentSize(tween(TbMotion.MEDIUM, easing = TbMotion.Standard))
            .padding(TbSpacing.md),
        horizontalArrangement = Arrangement.spacedBy(TbSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Box(
                Modifier
                    .size(36.dp)
                    .background(colors.accent.copy(alpha = 0.16f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = colors.accent, modifier = Modifier.size(20.dp))
            }
        }
        Column(Modifier.weight(1f)) {
            if (title != null) Text(title, style = MaterialTheme.typography.titleSmall, color = colors.content)
            Text(text, style = MaterialTheme.typography.bodyMedium, color = colors.content)
        }
        action?.invoke()
    }
}

fun defaultToneIcon(tone: PillTone): ImageVector? = when (tone) {
    PillTone.Warning, PillTone.Danger -> Icons.Filled.Warning
    PillTone.Success -> Icons.Filled.CheckCircle
    PillTone.Info, PillTone.Brand -> Icons.Filled.Info
    PillTone.Neutral -> null
}
