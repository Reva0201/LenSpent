package org.umn.lensspent.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import org.umn.lensspent.data.model.Category
import org.umn.lensspent.ui.theme.*

/** Fields expose their validation next to the editable value and keep height content-driven. */
@Composable
fun LensField(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    supporting: String? = null,
    error: Boolean = false,
    enabled: Boolean = true,
    singleLine: Boolean = true,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    textStyle: TextStyle = LensType.body,
    prefix: String? = null
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        modifier = modifier.fillMaxWidth(),
        label = { Text(label, style = LensType.label) },
        supportingText = supporting?.let { message -> { Text(message, style = LensType.supporting) } },
        prefix = prefix?.let { marker -> { Text(marker, style = textStyle) } },
        textStyle = textStyle,
        isError = error,
        enabled = enabled,
        singleLine = singleLine,
        maxLines = maxLines,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        shape = LensShape.field,
        colors = OutlinedTextFieldDefaults.colors(
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            cursorColor = MaterialTheme.colorScheme.primary
        )
    )
}

/** Keeps glyph and label together as category buttons reflow. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LensCategoryPicker(
    categories: List<Category>,
    selected: Long?,
    onSelect: (Long) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    FlowRow(
        modifier.fillMaxWidth().selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs)
    ) {
        categories.forEach { category ->
            LensAction(
                { onSelect(category.id) },
                selected = selected == category.id,
                enabled = enabled
            ) {
                LensCategoryMarker(category)
                Text(category.name, style = LensType.action)
            }
        }
    }
}

@Preview(fontScale = 1.3f)
@Composable
private fun FieldsPreview() {
    LensSpentTheme { LensField("0", {}, "Amount", supporting = "Enter a positive amount", error = true) }
}
