package ro.pub.cs.systems.eim.trailbuddy.ui.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.google.maps.android.compose.MapType
import ro.pub.cs.systems.eim.trailbuddy.ui.components.pressScale
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TbElevation
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TbIcons
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TbMotion
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TbSize
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TbSpacing
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TbTheme

enum class MapLayer(val label: String, val mapType: MapType) {
    Terrain("Teren", MapType.TERRAIN),
    Satellite("Satelit", MapType.HYBRID),
    Normal("Normal", MapType.NORMAL),
    ;

    companion object {
        fun fromName(name: String?): MapLayer = entries.firstOrNull { it.name == name } ?: Terrain
    }
}

private val LayersIcon: ImageVector by lazy {
    ImageVector.Builder("Layers", 24.dp, 24.dp, 24f, 24f)
        .path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(12f, 3f); lineTo(21f, 8f); lineTo(12f, 13f); lineTo(3f, 8f); close()
            moveTo(3f, 12.5f); lineTo(12f, 17.5f); lineTo(21f, 12.5f)
            moveTo(3f, 16.5f); lineTo(12f, 21.5f); lineTo(21f, 16.5f)
        }
        .build()
}

@Composable
fun HomeMapControls(
    following: Boolean,
    layer: MapLayer,
    onRecenter: () -> Unit,
    onLayerChange: (MapLayer) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(TbSpacing.sm), horizontalAlignment = Alignment.End) {
        val cs = MaterialTheme.colorScheme
        val status = TbTheme.status
        val spec = tween<Color>(TbMotion.MEDIUM, easing = TbMotion.Standard)
        val container by animateColorAsState(if (following) cs.primary else status.mapControl, spec, label = "recenterBg")
        val tint by animateColorAsState(if (following) cs.onPrimary else status.onMapControl, spec, label = "recenterTint")
        RoundMapButton(
            icon = TbIcons.Crosshair,
            label = if (following) "Harta te urmareste" else "Centreaza pe mine",
            container = container,
            tint = tint,
            onClick = onRecenter,
            state = if (following) "activ" else null,
        )

        var menuOpen by remember { mutableStateOf(false) }
        Box {
            RoundMapButton(
                icon = LayersIcon,
                label = "Stratul hartii: ${layer.label}",
                container = status.mapControl,
                tint = status.onMapControl,
                onClick = { menuOpen = true },
            )
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                MapLayer.entries.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(option.label) },
                        onClick = {
                            menuOpen = false
                            onLayerChange(option)
                        },
                        trailingIcon = {
                            if (option == layer) Icon(Icons.Filled.Check, contentDescription = "ales")
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun RoundMapButton(
    icon: ImageVector,
    label: String,
    container: Color,
    tint: Color,
    onClick: () -> Unit,
    state: String? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        Modifier
            .size(TbSize.floatingButton)
            .pressScale(interaction, pressedScale = 0.9f)
            .shadow(TbElevation.overlay, CircleShape)
            .clip(CircleShape)
            .drawBehind { drawRect(container) }
            .clickable(
                interactionSource = interaction,
                indication = ripple(),
                role = Role.Button,
                onClick = onClick,
            )
            .semantics {
                contentDescription = label
                if (state != null) stateDescription = state
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
    }
}

@Composable
internal fun mapCapsuleColor(): Color = MaterialTheme.colorScheme.inverseSurface.copy(alpha = 0.82f)

internal val MapEdge = TbSpacing.md
