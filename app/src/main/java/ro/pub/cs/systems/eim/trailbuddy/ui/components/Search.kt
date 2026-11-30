package ro.pub.cs.systems.eim.trailbuddy.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TbMotion
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TbSpacing

@Composable
fun SearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    onFocusChange: (Boolean) -> Unit = {},
) {
    val cs = MaterialTheme.colorScheme
    val focusManager = LocalFocusManager.current
    val reduced = rememberReducedMotion()
    var focused by remember { mutableStateOf(false) }
    val ring by animateColorAsState(
        targetValue = if (focused) cs.primary else Color.Transparent,
        animationSpec = if (reduced) snap<Color>() else tween<Color>(TbMotion.MEDIUM),
        label = "searchRing",
    )
    TextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier
            .fillMaxWidth()
            .border(BorderStroke(2.dp, ring), CircleShape)
            .onFocusChanged {
                focused = it.isFocused
                onFocusChange(it.isFocused)
            },
        placeholder = { Text(placeholder, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        trailingIcon = {
            AnimatedVisibility(
                visible = query.isNotEmpty(),
                enter = scaleIn() + fadeIn(),
                exit = scaleOut() + fadeOut(),
            ) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(Icons.Filled.Close, contentDescription = "Sterge cautarea")
                }
            }
        },
        singleLine = true,
        shape = CircleShape,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = cs.surfaceContainerHigh,
            unfocusedContainerColor = cs.surfaceContainerHigh,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            disabledIndicatorColor = Color.Transparent,
        ),
    )
}

@Composable
fun ChipScrollRow(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    Row(
        modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = TbSpacing.screen),
        horizontalArrangement = Arrangement.spacedBy(TbSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

@Composable
fun ChipGroupDivider() {
    Box(
        Modifier
            .width(1.dp)
            .height(20.dp)
            .background(MaterialTheme.colorScheme.outlineVariant),
    )
}

@Composable
fun SelectableChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    role: Role = Role.Checkbox,
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
) {
    val cs = MaterialTheme.colorScheme
    val reduced = rememberReducedMotion()
    val interaction = remember { MutableInteractionSource() }
    val container by animateColorAsState(
        targetValue = if (selected) cs.secondaryContainer else Color.Transparent,
        animationSpec = if (reduced) snap<Color>() else tween<Color>(TbMotion.MEDIUM),
        label = "chipContainer",
    )
    val content by animateColorAsState(
        targetValue = if (selected) cs.onSecondaryContainer else cs.onSurfaceVariant,
        animationSpec = if (reduced) snap<Color>() else tween<Color>(TbMotion.MEDIUM),
        label = "chipContent",
    )
    val outline by animateColorAsState(
        targetValue = if (selected) Color.Transparent else cs.outlineVariant,
        animationSpec = if (reduced) snap<Color>() else tween<Color>(TbMotion.MEDIUM),
        label = "chipOutline",
    )
    val shape = MaterialTheme.shapes.small
    Row(
        modifier
            .minimumInteractiveComponentSize()
            .pressScale(interaction, pressedScale = 0.94f)
            .clip(shape)
            .background(container)
            .border(BorderStroke(1.dp, outline), shape)
            .selectable(
                selected = selected,
                onClick = onClick,
                role = role,
                interactionSource = interaction,
                indication = ripple(),
            )
            .height(32.dp)
            .padding(start = if (selected || leadingIcon != null) TbSpacing.sm else TbSpacing.md, end = TbSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leadingIcon != null) {
            Icon(leadingIcon, contentDescription = null, tint = content, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(TbSpacing.xs + TbSpacing.xxs))
        } else {
            AnimatedVisibility(
                visible = selected,
                enter = if (reduced) fadeIn(snap()) else expandHorizontally(tween(TbMotion.MEDIUM, easing = TbMotion.Enter)) +
                    scaleIn(tween(TbMotion.MEDIUM, easing = TbMotion.Enter)) + fadeIn(tween(TbMotion.SHORT)),
                exit = if (reduced) fadeOut(snap()) else shrinkHorizontally(tween(TbMotion.SHORT)) + fadeOut(tween(TbMotion.SHORT)),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Check, contentDescription = null, tint = content, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(TbSpacing.xs + TbSpacing.xxs))
                }
            }
        }
        Text(label, style = MaterialTheme.typography.labelLarge, color = content, maxLines = 1)
        if (trailingIcon != null) {
            Spacer(Modifier.width(TbSpacing.xxs))
            Icon(trailingIcon, contentDescription = null, tint = content, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
fun <T> DropdownChip(
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    default: T = options.first(),
    menuTitle: String? = null,
    leadingIcon: ImageVector? = null,
) {
    val haptics = LocalHapticFeedback.current
    var open by remember { mutableStateOf(false) }
    Box(modifier) {
        SelectableChip(
            label = label(selected),
            selected = selected != default,
            onClick = { open = true },
            role = Role.Button,
            leadingIcon = leadingIcon,
            trailingIcon = Icons.Filled.ArrowDropDown,
            modifier = Modifier.semantics {
                contentDescription = (menuTitle?.let { "$it: " } ?: "") + label(selected)
            },
        )
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            if (menuTitle != null) {
                Text(
                    menuTitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = TbSpacing.lg, vertical = TbSpacing.sm),
                )
            }
            options.forEach { option ->
                val isSelected = option == selected
                DropdownMenuItem(
                    text = { Text(label(option)) },
                    onClick = {
                        open = false
                        if (!isSelected) {
                            haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                            onSelect(option)
                        }
                    },
                    trailingIcon = if (isSelected) {
                        { Icon(Icons.Filled.Check, contentDescription = "Ales") }
                    } else {
                        null
                    },
                )
            }
        }
    }
}

val SortLinesIcon: ImageVector by lazy {
    ImageVector.Builder("Sort", 24.dp, 24.dp, 24f, 24f)
        .path(fill = SolidColor(Color.Black)) {
            moveTo(3f, 6f)
            horizontalLineTo(21f)
            verticalLineTo(8f)
            horizontalLineTo(3f)
            close()
            moveTo(3f, 11f)
            horizontalLineTo(15f)
            verticalLineTo(13f)
            horizontalLineTo(3f)
            close()
            moveTo(3f, 16f)
            horizontalLineTo(9f)
            verticalLineTo(18f)
            horizontalLineTo(3f)
            close()
        }
        .build()
}
