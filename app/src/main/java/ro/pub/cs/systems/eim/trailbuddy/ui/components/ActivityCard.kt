package ro.pub.cs.systems.eim.trailbuddy.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TbSpacing
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TbTheme

@Composable
fun ActivityCard(
    title: String,
    meta: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    leading: (@Composable () -> Unit)? = null,
    stats: List<StatItem> = emptyList(),
    badges: (@Composable RowScope.() -> Unit)? = null,
    preview: (@Composable BoxScope.() -> Unit)? = null,
    previewHeight: Dp = 150.dp,
    footer: (@Composable () -> Unit)? = null,
) {
    val shape = MaterialTheme.shapes.large
    val interaction = remember { MutableInteractionSource() }
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier
                        .pressScale(interaction, pressedScale = 0.97f)
                        .clip(shape)
                        .clickable(
                            interactionSource = interaction,
                            indication = ripple(),
                            role = Role.Button,
                            onClick = onClick,
                        )
                } else {
                    Modifier.clip(shape)
                },
            ),
        shape = shape,
        color = TbTheme.status.card,
        border = BorderStroke(1.dp, TbTheme.status.cardBorder),
    ) {
        Column {
            Column(
                Modifier.padding(TbSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(TbSpacing.md),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (leading != null) {
                        leading()
                        Spacer(Modifier.width(TbSpacing.md))
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            title,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            meta,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (badges != null) {
                        Spacer(Modifier.width(TbSpacing.sm))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(TbSpacing.xs),
                            verticalAlignment = Alignment.CenterVertically,
                            content = badges,
                        )
                    }
                }
                if (stats.isNotEmpty()) {
                    StatGrid(stats, columns = stats.size.coerceAtMost(3), size = StatSize.Small, dividers = false)
                }
            }
            if (preview != null) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = TbSpacing.md)
                        .padding(bottom = if (footer == null) TbSpacing.md else 0.dp)
                        .height(previewHeight)
                        .clip(MaterialTheme.shapes.medium)
                        .background(MaterialTheme.colorScheme.surfaceContainer),
                    content = preview,
                )
            }
            if (footer != null) {
                Box(Modifier.fillMaxWidth().padding(horizontal = TbSpacing.lg, vertical = TbSpacing.sm)) { footer() }
            }
        }
    }
}
