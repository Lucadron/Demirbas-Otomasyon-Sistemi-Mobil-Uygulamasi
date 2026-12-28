package com.dosayim.app.ui.screens

import com.dosayim.app.ui.components.RecordField
import com.dosayim.app.ui.components.RecordText
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.dosayim.app.data.entity.LokasyonEntity
import com.dosayim.app.ui.viewmodel.LokasyonViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LokasyonYonetimScreen(
    viewModel: LokasyonViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lokasyonlar by viewModel.allLokasyonlar.collectAsState(initial = emptyList())
    val excelState by viewModel.excelState.collectAsState()
    val context = LocalContext.current
    var showAddDialog by remember { mutableStateOf(false) }
    var editingLokasyon by remember { mutableStateOf<LokasyonEntity?>(null) }
    var showDeleteDialog by remember { mutableStateOf<LokasyonEntity?>(null) }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let { viewModel.importFromExcel(it) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { RecordText("LOKASYONLAR", style = MaterialTheme.typography.titleMedium) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.Rounded.ArrowBack,
                            contentDescription = "AYARLARA DÖN"
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            importLauncher.launch(
                                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                            )
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FileDownload,
                            contentDescription = "Excel'den İçe Aktar"
                        )
                    }
                    IconButton(
                        onClick = {
                            viewModel.exportToExcel { intent -> context.startActivity(intent) }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FileUpload,
                            contentDescription = "Excel'e Dışa Aktar"
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAddDialog = true },
                icon = { Icon(Icons.Rounded.Add, null) },
                text = { RecordText("LOKASYON EKLE") }
            )
        }
    ) { paddingValues ->
        if (lokasyonlar.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = null,
                        modifier = Modifier.size(64.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    RecordText(
                        text = "Henüz lokasyon eklenmemiş",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    RecordText(
                        text = "İLK LOKASYONUNUZU EKLEYİN",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 96.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(lokasyonlar, key = { it.lokasyonNo }) { lokasyon ->
                    LokasyonItem(
                        lokasyon = lokasyon,
                        onEdit = { editingLokasyon = it },
                        onDelete = { showDeleteDialog = it }
                    )
                }
            }
        }
    }

    // Ekleme/Düzenleme Dialog
    if (showAddDialog || editingLokasyon != null) {
        LokasyonDialog(
            lokasyon = editingLokasyon,
            onDismiss = {
                showAddDialog = false
                editingLokasyon = null
            },
            onSave = { lokasyon ->
                if (editingLokasyon != null) {
                    // Güncelleme
                    viewModel.updateLokasyon(lokasyon)
                } else {
                    // Yeni ekleme
                    viewModel.insertLokasyon(lokasyon)
                }
                showAddDialog = false
                editingLokasyon = null
            }
        )
    }

    // Silme Dialog
    showDeleteDialog?.let { lokasyon ->
        AlertDialog(
            onDismissRequest = { showDeleteDialog = null },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = null
                )
            },
            title = { RecordText("Lokasyonu Sil") },
            text = { RecordText("'${lokasyon.lokasyonAdi}' lokasyonunu silmek istediğinizden emin misiniz?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteLokasyon(lokasyon)
                        showDeleteDialog = null
                    }
                ) {
                    RecordText("Sil")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = null }) {
                    RecordText("İptal")
                }
            }
        )
    }

    // Excel içe/dışa aktarma ilerleme göstergesi
    if (excelState.isBusy) {
        AlertDialog(
            onDismissRequest = { },
            title = { RecordText("Excel İşleniyor...") },
            text = {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            },
            confirmButton = { }
        )
    }

    // Excel içe/dışa aktarma sonuç mesajı
    excelState.message?.let { message ->
        AlertDialog(
            onDismissRequest = { viewModel.clearExcelMessage() },
            icon = {
                Icon(
                    imageVector = if (excelState.isError) Icons.Rounded.Error else Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = if (excelState.isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                )
            },
            title = { RecordText(if (excelState.isError) "Hata" else "İşlem Tamamlandı") },
            text = { RecordText(message) },
            confirmButton = {
                TextButton(onClick = { viewModel.clearExcelMessage() }) {
                    RecordText("Tamam")
                }
            }
        )
    }
}

@Composable
private fun LokasyonItem(
    lokasyon: LokasyonEntity,
    onEdit: (LokasyonEntity) -> Unit,
    onDelete: (LokasyonEntity) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.LocationOn,
                contentDescription = null,
                modifier = Modifier.size(26.dp),
                tint = MaterialTheme.colorScheme.primary
            )

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                RecordText(
                    text = lokasyon.lokasyonAdi,
                    style = MaterialTheme.typography.titleMedium
                )
                RecordText(
                    text = "LOKASYON KODU  ${lokasyon.lokasyonNo}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                RecordText(
                    text = listOf(lokasyon.organizasyon, lokasyon.firma, lokasyon.kat).filter { it.isNotBlank() }.joinToString(" • "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            IconButton(onClick = { onEdit(lokasyon) }) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = "Düzenle"
                )
            }

            IconButton(onClick = { onDelete(lokasyon) }) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Sil",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun LokasyonDialog(
    lokasyon: LokasyonEntity?,
    onDismiss: () -> Unit,
    onSave: (LokasyonEntity) -> Unit
) {
    var lokasyonNo by remember { mutableStateOf(lokasyon?.lokasyonNo ?: "") }
    var organizasyon by remember { mutableStateOf(lokasyon?.organizasyon ?: "") }
    var firma by remember { mutableStateOf(lokasyon?.firma ?: "") }
    var kat by remember { mutableStateOf(lokasyon?.kat ?: "") }
    var lokasyonAdi by remember { mutableStateOf(lokasyon?.lokasyonAdi ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.LocationOn,
                contentDescription = null
            )
        },
        title = {
            RecordText(if (lokasyon == null) "Yeni Lokasyon" else "Lokasyonu Düzenle")
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                RecordField(
                    value = lokasyonNo,
                    onValueChange = { lokasyonNo = it },
                    label = { RecordText("Lokasyon No *") },
                    placeholder = { RecordText("Örn: A-01") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = lokasyon == null // Primary key, sadece yeni eklerken değiştirilebilir
                )

                RecordField(
                    value = organizasyon,
                    onValueChange = { organizasyon = it },
                    label = { RecordText("Organizasyon *") },
                    placeholder = { RecordText("Örn: İstanbul Merkez") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                RecordField(
                    value = firma,
                    onValueChange = { firma = it },
                    label = { RecordText("Firma *") },
                    placeholder = { RecordText("Örn: ABC Ltd.") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                RecordField(
                    value = kat,
                    onValueChange = { kat = it },
                    label = { RecordText("Kat *") },
                    placeholder = { RecordText("Örn: Zemin Kat") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                RecordField(
                    value = lokasyonAdi,
                    onValueChange = { lokasyonAdi = it },
                    label = { RecordText("Lokasyon Adı *") },
                    placeholder = { RecordText("Örn: Depo-1") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val newLokasyon = LokasyonEntity(
                        lokasyonNo = lokasyonNo,
                        organizasyon = organizasyon,
                        firma = firma,
                        kat = kat,
                        lokasyonAdi = lokasyonAdi
                    )
                    onSave(newLokasyon)
                },
                enabled = lokasyonNo.isNotBlank() &&
                        organizasyon.isNotBlank() &&
                        firma.isNotBlank() &&
                        kat.isNotBlank() &&
                        lokasyonAdi.isNotBlank()
            ) {
                RecordText(if (lokasyon == null) "EKLE" else "GÜNCELLE")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                RecordText("İptal")
            }
        }
    )
}
