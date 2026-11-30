package ro.pub.cs.systems.eim.trailbuddy.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TbSpacing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConfirmSheet(
    title: String,
    message: String,
    confirmText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    icon: ImageVector? = null,
    destructive: Boolean = false,
    dismissText: String = "Renunta",
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    var closing by remember { mutableStateOf(false) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        SheetBody {
            SheetHeading(title = title, message = message, icon = icon, destructive = destructive)
            Spacer(Modifier.height(TbSpacing.xs))
            SheetButtons(
                dismissText = dismissText,
                confirmText = confirmText,
                destructive = destructive,
                confirmEnabled = !closing,
                onDismiss = {
                    if (!closing) {
                        closing = true
                        scope.hideThen(sheetState, onDismiss) {}
                    }
                },
                onConfirm = {
                    if (!closing) {
                        closing = true
                        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                        scope.hideThen(sheetState, onDismiss, onConfirm)
                    }
                },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TextInputSheet(
    title: String,
    initialValue: String,
    label: String,
    confirmText: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
    message: String? = null,
    icon: ImageVector? = null,
    dismissText: String = "Renunta",
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val keyboard = LocalSoftwareKeyboardController.current
    val focusRequester = remember { FocusRequester() }
    var value by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(initialValue, selection = TextRange(0, initialValue.length)))
    }
    var closing by remember { mutableStateOf(false) }
    val canSave = value.text.isNotBlank() && !closing

    val close: (after: () -> Unit) -> Unit = { after ->
        if (!closing) {
            closing = true

            keyboard?.hide()
            scope.hideThen(sheetState, onDismiss, after)
        }
    }
    val save = {
        if (canSave) {
            haptics.performHapticFeedback(HapticFeedbackType.Confirm)
            val text = value.text.trim()
            close { onConfirm(text) }
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        SheetBody {
            SheetHeading(title = title, message = message, icon = icon, destructive = false)
            OutlinedTextField(
                value = value,
                onValueChange = { value = it },
                label = { Text(label) },
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                trailingIcon = {
                    if (value.text.isNotEmpty()) {
                        IconButton(onClick = { value = TextFieldValue("") }) {
                            Icon(Icons.Filled.Close, contentDescription = "Goleste campul")
                        }
                    }
                },
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(onDone = { save() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester),
            )
            SheetButtons(
                dismissText = dismissText,
                confirmText = confirmText,
                destructive = false,
                confirmEnabled = canSave,
                onDismiss = { close {} },
                onConfirm = save,
            )
        }
        LaunchedEffect(Unit) {
            try {
                focusRequester.requestFocus()
            } catch (e: IllegalStateException) {
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
private fun CoroutineScope.hideThen(sheetState: SheetState, onDismiss: () -> Unit, after: () -> Unit) {
    launch { sheetState.hide() }.invokeOnCompletion {
        onDismiss()
        after()
    }
}

@Composable
private fun SheetBody(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .imePadding()
            .padding(horizontal = TbSpacing.xl)
            .padding(bottom = TbSpacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(TbSpacing.md),
        content = content,
    )
}

@Composable
private fun SheetHeading(title: String, message: String?, icon: ImageVector?, destructive: Boolean) {
    val cs = MaterialTheme.colorScheme
    if (icon != null) {
        Box(
            Modifier
                .popIn()
                .size(56.dp)
                .background(if (destructive) cs.errorContainer else cs.primaryContainer, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (destructive) cs.onErrorContainer else cs.onPrimaryContainer,
                modifier = Modifier.size(28.dp),
            )
        }
    }
    Text(
        title,
        style = MaterialTheme.typography.titleLarge,
        textAlign = TextAlign.Center,
        modifier = Modifier.semantics { heading() },
    )
    if (message != null) {
        Text(
            message,
            style = MaterialTheme.typography.bodyMedium,
            color = cs.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun SheetButtons(
    dismissText: String,
    confirmText: String,
    destructive: Boolean,
    confirmEnabled: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = TbSpacing.xs),
        horizontalArrangement = Arrangement.spacedBy(TbSpacing.sm),
    ) {
        PrimaryActionButton(
            text = dismissText,
            onClick = onDismiss,
            tone = ActionTone.Tonal,
            modifier = Modifier.weight(1f),
        )
        PrimaryActionButton(
            text = confirmText,
            onClick = onConfirm,
            tone = if (destructive) ActionTone.Danger else ActionTone.Primary,
            enabled = confirmEnabled,
            modifier = Modifier.weight(1f),
        )
    }
}
