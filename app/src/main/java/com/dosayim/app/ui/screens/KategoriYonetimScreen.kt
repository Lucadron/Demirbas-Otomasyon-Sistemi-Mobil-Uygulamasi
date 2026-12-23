package com.dosayim.app.ui.screens

import com.dosayim.app.ui.components.RecordField
import com.dosayim.app.ui.components.RecordText
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.dosayim.app.data.entity.KategoriEntity
import com.dosayim.app.ui.viewmodel.KategoriViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KategoriYonetimScreen(
    viewModel: KategoriViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val kategoriler by viewModel.allKategoriler.collectAsState(initial = emptyList())
    val excelState by viewModel.excelState.collectAsState()
    val context = LocalContext.current
    var showAddDialog by remember { mutableStateOf(false) }
    var editingKategori by remember { mutableStateOf<KategoriEntity?>(null) }
    var showDeleteDialog by remember { mutableStateOf<KategoriEntity?>(null) }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let { viewModel.importFromExcel(it) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { RecordText("Kategoriler") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.Rounded.Home,
                            contentDescription = "Ana Sayfa"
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
                    IconButton(onClick = { showAddDialog = true }) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Yeni Kategori"
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true }
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Yeni Kategori"
                )
            }
        }
    ) { paddingValues ->
        if (kategoriler.isEmpty()) {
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
                        imageVector = Icons.Rounded.Category,
                        contentDescription = null,
                        modifier = Modifier.size(64.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    RecordText(
                        text = "Henüz kategori eklenmemiş",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    RecordText(
                        text = "Yeni kategori eklemek için + butonuna tıklayın",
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
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(kategoriler, key = { it.kategoriNo }) { kategori ->
                    KategoriItem(
                        kategori = kategori,
                        onEdit = { editingKategori = it },
                        onDelete = { showDeleteDialog = it }
                    )
                }
            }
        }
    }

    // Ekleme/Düzenleme Dialog
    if (showAddDialog || editingKategori != null) {
        KategoriDialog(
            kategori = editingKategori,
            onDismiss = {
                showAddDialog = false
                editingKategori = null
            },
            onSave = { kategoriAdi ->
                if (editingKategori != null) {
                    // Güncelleme
                    viewModel.updateKategori(
                        editingKategori!!.copy(kategoriAdi = kategoriAdi)
                    )
                } else {
                    // Yeni ekleme
                    viewModel.insertKategori(KategoriEntity(kategoriAdi = kategoriAdi))
                }
                showAddDialog = false
                editingKategori = null
            }
        )
    }

    // Silme Dialog
    showDeleteDialog?.let { kategori ->
        AlertDialog(
            onDismissRequest = { showDeleteDialog = null },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.Delete,
                    contentDescription = null
                )
            },
            title = { RecordText("Kategoriyi Sil") },
            text = { RecordText("'${kategori.kategoriAdi}' kategorisini silmek istediğinizden emin misiniz?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteKategori(kategori)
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
private fun KategoriItem(
    kategori: KategoriEntity,
    onEdit: (KategoriEntity) -> Unit,
    onDelete: (KategoriEntity) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Category,
                contentDescription = null,
                modifier = Modifier.size(40.dp),
                tint = MaterialTheme.colorScheme.primary
            )

            Spacer(modifier = Modifier.width(16.dp))

            RecordText(
                text = kategori.kategoriAdi,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f)
            )

            IconButton(onClick = { onEdit(kategori) }) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = "Düzenle"
                )
            }

            IconButton(onClick = { onDelete(kategori) }) {
                Icon(
                    imageVector = Icons.Rounded.Delete,
                    contentDescription = "Sil",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun KategoriDialog(
    kategori: KategoriEntity?,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var kategoriAdi by remember { mutableStateOf(kategori?.kategoriAdi ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Category,
                contentDescription = null
            )
        },
        title = {
            RecordText(if (kategori == null) "Yeni Kategori" else "Kategoriyi Düzenle")
        },
        text = {
            RecordField(
                value = kategoriAdi,
                onValueChange = { kategoriAdi = it },
                label = { RecordText("Kategori Adı") },
                placeholder = { RecordText("Örn: Bilgisayar, Mobilya") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(kategoriAdi) },
                enabled = kategoriAdi.isNotBlank()
            ) {
                RecordText("Kaydet")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                RecordText("İptal")
            }
        }
    )
}
