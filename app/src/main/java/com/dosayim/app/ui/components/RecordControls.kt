package com.dosayim.app.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.dosayim.app.data.entity.caps

@Composable
fun RecordText(
    text: String, modifier: Modifier = Modifier, color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified, fontStyle: FontStyle? = null,
    fontWeight: FontWeight? = null, textAlign: TextAlign? = null,
    maxLines: Int = Int.MAX_VALUE, softWrap: Boolean = true,
    overflow: TextOverflow = TextOverflow.Clip, style: TextStyle = LocalTextStyle.current
) {
    Text(text.caps(), modifier, color = color, fontSize = fontSize, fontStyle = fontStyle,
        fontWeight = fontWeight, textAlign = textAlign, maxLines = maxLines,
        softWrap = softWrap, overflow = overflow, style = style)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordField(
    value: String, onValueChange: (String) -> Unit, modifier: Modifier = Modifier,
    enabled: Boolean = true, readOnly: Boolean = false, singleLine: Boolean = true,
    label: @Composable (() -> Unit)? = null, placeholder: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null, supportingText: @Composable (() -> Unit)? = null,
    plateInput: Boolean = false,
    isError: Boolean = false, keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    colors: TextFieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = MaterialTheme.colorScheme.surface,
        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
        unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.68f)
    ),
    textStyle: TextStyle = LocalTextStyle.current
) {
    var focused by remember { mutableStateOf(false) }
    var editor by remember { mutableStateOf(TextFieldValue(value.caps(), TextRange(value.length))) }
    val current = editor.copy(text = value.caps())
    fun change(next: TextFieldValue) {
        val upper = next.text.caps()
        if (keyboardOptions.keyboardType == KeyboardType.Number && upper.any { !it.isDigit() }) return
        editor = next.copy(text = upper)
        if (upper != current.text) onValueChange(upper)
    }

    Column(modifier) {
        OutlinedTextField(
            value = current, onValueChange = ::change,
            modifier = Modifier.fillMaxWidth().onFocusChanged { focused = it.isFocused },
            enabled = enabled, readOnly = readOnly, singleLine = singleLine,
            label = label, placeholder = placeholder, trailingIcon = trailingIcon,
            supportingText = supportingText, isError = isError, textStyle = textStyle,
            shape = RoundedCornerShape(14.dp), colors = colors, keyboardActions = keyboardActions,
            keyboardOptions = keyboardOptions.copy(
                capitalization = KeyboardCapitalization.Characters,
                autoCorrect = false
            )
        )
        if (plateInput && focused && !readOnly && enabled) {
            Surface(Modifier.fillMaxWidth().padding(top = 4.dp), shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.secondaryContainer) {
                Row(Modifier.fillMaxWidth()) {
                    for (digit in "1234567890") {
                        Box(Modifier.weight(1f).height(48.dp).clickable {
                            val range = current.selection
                            val updated = current.text.replaceRange(range.min, range.max, digit.toString())
                            change(TextFieldValue(updated, TextRange(range.min + 1)))
                        }, contentAlignment = Alignment.Center) {
                            Text(digit.toString(), style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
            }
        }
    }
}
