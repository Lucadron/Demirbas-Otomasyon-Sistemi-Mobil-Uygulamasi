package com.dosayim.app.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun RecordActions(
    create: Boolean, onOpen: () -> Unit, onEdit: () -> Unit, onDelete: () -> Unit
) {
    val type = if (create) "MÜŞTERİ KAYDINI" else "DEMİRBAŞI"
    Divider(color = MaterialTheme.colorScheme.outlineVariant)
    Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically) {
        FilledTonalButton(
            onClick = onOpen, modifier = Modifier.weight(1f).heightIn(min = 48.dp),
            contentPadding = PaddingValues(horizontal = 8.dp), shape = MaterialTheme.shapes.small
        ) {
            Icon(if (create) Icons.Rounded.PostAdd else Icons.Rounded.ArrowForward, null, Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            RecordText(if (create) "KAYIT EKLE" else "KAYDA GİT", style = MaterialTheme.typography.labelLarge)
        }
        Spacer(Modifier.width(6.dp))
        IconButton(onClick = onEdit) { Icon(Icons.Rounded.Edit, "$type DÜZENLE", Modifier.size(21.dp)) }
        IconButton(onClick = onDelete) {
            Icon(Icons.Rounded.DeleteOutline, "$type SİL", Modifier.size(22.dp), tint = MaterialTheme.colorScheme.error)
        }
    }
}
