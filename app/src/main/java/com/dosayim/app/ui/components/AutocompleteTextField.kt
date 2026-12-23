package com.dosayim.app.ui.components

import com.dosayim.app.ui.components.RecordField
import com.dosayim.app.ui.components.RecordText
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.PopupProperties
import com.dosayim.app.utils.FuzzySearchUtil

/**
 * Otomatik tamamlama özellikli TextField
 *
 * @param value Mevcut metin değeri
 * @param onValueChange Değer değiştiğinde callback
 * @param suggestions Öneri listesi
 * @param label Alan etiketi
 * @param placeholder Placeholder metni
 * @param modifier Modifier
 * @param enabled Aktif/pasif durumu
 * @param required Zorunlu alan mı?
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AutocompleteTextField(
    value: String,
    onValueChange: (String) -> Unit,
    suggestions: List<String>,
    label: String,
    placeholder: String = "",
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    required: Boolean = false,
    singleLine: Boolean = true,
    frequentSuggestions: List<String> = emptyList(), // Sık kullanılan öneriler (üstte)
    onValueSelected: ((String) -> Unit)? = null, // Seçim callback (frekans için)
    enableVoiceInput: Boolean = true, // Sesli girdi aktif mi?
    onVoiceInput: ((String) -> Unit)? = null, // Sesli girdi callback
    enableQrScanner: Boolean = false, // QR/Barcode tarama aktif mi?
    onQrScan: (() -> Unit)? = null // QR tarama callback
) {
    var expanded by remember { mutableStateOf(false) }
    var hasFocus by remember { mutableStateOf(false) }

    // Filtrelenmiş öneriler - Fuzzy Search ve Frekans Bazlı Sıralama
    val filteredSuggestions = remember(value, suggestions, frequentSuggestions) {
        if (value.isBlank()) {
            // Boşsa önce sık kullanılanları, sonra diğerlerini göster
            val frequent = frequentSuggestions.take(5) // İlk 5 sık kullanılan
            val remaining = suggestions.filter { it !in frequent }
            frequent + remaining
        } else {
            // Fuzzy search ile filtreleme (yazım hatalarını tolere eder)
            val allSuggestions = (frequentSuggestions + suggestions).distinct()
            val fuzzyResults = FuzzySearchUtil.fuzzyFilter(
                query = value,
                items = allSuggestions,
                threshold = 0.5 // Minimum %50 benzerlik
            )
            fuzzyResults.map { it.first }
        }
    }

    // Dropdown'u göster/gizle
    val showDropdown = hasFocus && filteredSuggestions.isNotEmpty() && expanded

    Box(modifier = modifier) {
        RecordField(
            value = value,
            onValueChange = { newValue ->
                onValueChange(newValue)
                expanded = true
            },
            label = {
                RecordText(if (required) "$label *" else label)
            },
            placeholder = {
                RecordText(placeholder)
            },
            trailingIcon = {
                Row {
                    // QR/Barcode tarama butonu
                    if (enableQrScanner && onQrScan != null) {
                        IconButton(
                            onClick = {
                                onQrScan.invoke() // QR tarama başlat
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.QrCodeScanner,
                                contentDescription = "QR/Barcode Tara",
                                tint = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }

                    // Mikrofon butonu (sesli girdi)
                    if (enableVoiceInput && onVoiceInput != null) {
                        IconButton(
                            onClick = {
                                onVoiceInput.invoke("") // Callback tetikle
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Mic,
                                contentDescription = "Sesli Girdi",
                                tint = MaterialTheme.colorScheme.tertiary
                            )
                        }
                    }

                    // Temizle butonu (değer varsa)
                    if (value.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                onValueChange("")
                                expanded = false
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Clear,
                                contentDescription = "Temizle",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Dropdown butonu
                    IconButton(
                        onClick = {
                            expanded = !expanded
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ArrowDropDown,
                            contentDescription = if (expanded) "Kapat" else "Aç",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { focusState ->
                    hasFocus = focusState.isFocused
                    // Focus kaybedildiğinde expanded'i kapatma - sadece hasFocus durumunu güncelle
                    // Böylece klavye açık kalır
                },
            singleLine = singleLine,
            enabled = enabled
        )

        // Öneri listesi dropdown
        DropdownMenu(
            expanded = showDropdown,
            onDismissRequest = {
                expanded = false
            },
            properties = PopupProperties(
                focusable = false, // Dropdown focus almasın, TextField focus'ta kalsın
                dismissOnBackPress = true,
                dismissOnClickOutside = true
            ),
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .heightIn(max = 250.dp)
        ) {
            if (filteredSuggestions.isEmpty()) {
                DropdownMenuItem(
                    text = {
                        RecordText(
                            "Yeni Girdi",
                            style = MaterialTheme.typography.bodyMedium,
                            fontStyle = FontStyle.Italic,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    onClick = { }
                )
            } else {
                filteredSuggestions.take(30).forEachIndexed { index, suggestion ->
                    val isFrequent = frequentSuggestions.contains(suggestion) && index < 5

                    DropdownMenuItem(
                        text = {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RecordText(
                                    text = suggestion,
                                    style = MaterialTheme.typography.bodyLarge
                                )
                                // Sık kullanılan işareti
                                if (isFrequent) {
                                    RecordText(
                                        text = "★",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        },
                        onClick = {
                            onValueChange(suggestion)
                            onValueSelected?.invoke(suggestion) // Frekans sayacı artır
                            expanded = false
                            // focusManager.clearFocus() kaldırıldı - klavye açık kalsın
                        }
                    )
                }
            }
        }
    }
}
