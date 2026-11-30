package ro.pub.cs.systems.eim.trailbuddy.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.NightInk
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TbElevation
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TbSize
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TbSpacing
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TbTheme

enum class ActionTone { Primary, Tonal, Danger, Safe, Outline, Inverse }

@Composable
fun PrimaryActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    tone: ActionTone = ActionTone.Primary,
    large: Boolean = false,
    enabled: Boolean = true,
    loading: Boolean = false,
    fillWidth: Boolean = true,
    emergency: Boolean = false,
) {
    val height = when {
        emergency -> TbSize.buttonHeightLarge
        large -> TbSize.buttonHeightProminent
        else -> TbSize.buttonHeight
    }
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "buttonPress",
    )
    val sized = modifier
        .then(if (fillWidth) Modifier.fillMaxWidth() else Modifier)
        .height(height)

        .graphicsLayer {
            scaleX = pressScale
            scaleY = pressScale
        }
    val padding = PaddingValues(horizontal = if (emergency || large) TbSpacing.xl else TbSpacing.lg + TbSpacing.xs)
    val iconSize = when {
        emergency -> 26.dp
        large -> 22.dp
        else -> 20.dp
    }
    val textStyle = when {
        emergency -> MaterialTheme.typography.titleLarge
        large -> MaterialTheme.typography.titleMedium
        else -> MaterialTheme.typography.titleSmall
    }
    val content: @Composable RowScope.() -> Unit = {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = LocalContentColor.current,
            )
            Spacer(Modifier.width(TbSpacing.sm))
        } else if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(iconSize))
            Spacer(Modifier.width(TbSpacing.sm))
        }
        Text(
            text,
            style = textStyle,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }

    if (tone == ActionTone.Outline) {
        OutlinedButton(
            onClick = onClick,
            modifier = sized,
            enabled = enabled && !loading,
            contentPadding = padding,
            interactionSource = interaction,
            content = content,
        )
    } else {
        val cs = MaterialTheme.colorScheme
        val status = TbTheme.status
        val (container, contentColor) = when (tone) {
            ActionTone.Primary -> cs.primary to cs.onPrimary
            ActionTone.Tonal -> cs.primaryContainer to cs.onPrimaryContainer
            ActionTone.Danger -> status.danger to status.onDanger
            ActionTone.Safe -> status.success to status.onSuccess
            ActionTone.Inverse -> Color.White to NightInk
            ActionTone.Outline -> cs.surface to cs.primary
        }
        Button(
            onClick = onClick,
            modifier = sized,
            enabled = enabled && !loading,
            colors = ButtonDefaults.buttonColors(containerColor = container, contentColor = contentColor),
            contentPadding = padding,
            interactionSource = interaction,
            content = content,
        )
    }
}

@Composable
fun FloatingMapButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    container: Color = TbTheme.status.mapControl,
    tint: Color = TbTheme.status.onMapControl,
) {
    Box(
        modifier
            .size(TbSize.floatingButton)
            .shadow(TbElevation.overlay, CircleShape)
            .clip(CircleShape)
            .background(container)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(22.dp))
    }
}

@Composable
fun DockButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = TbSize.dockButton,
    container: Color = MaterialTheme.colorScheme.secondaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onSecondaryContainer,
    elevated: Boolean = false,
    enabled: Boolean = true,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "dockPress",
    )
    Column(
        modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(TbSpacing.xs),
    ) {
        Box(
            Modifier
                .size(size)
                .graphicsLayer {
                    scaleX = pressScale
                    scaleY = pressScale
                }
                .then(if (elevated) Modifier.shadow(TbElevation.raised, CircleShape) else Modifier)
                .clip(CircleShape)
                .background(if (enabled) container else container.copy(alpha = 0.4f))
                .clickable(
                    interactionSource = interaction,
                    indication = androidx.compose.material3.ripple(),
                    enabled = enabled,
                    role = Role.Button,
                    onClickLabel = label,
                    onClick = onClick,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                icon,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier.size(if (size >= TbSize.dockButtonPrimary) 30.dp else 24.dp),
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
