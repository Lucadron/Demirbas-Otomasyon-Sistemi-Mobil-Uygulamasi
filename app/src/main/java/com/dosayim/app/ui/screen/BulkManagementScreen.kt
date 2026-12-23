package com.dosayim.app.ui.screen

import com.dosayim.app.ui.components.RecordField
import com.dosayim.app.ui.components.RecordText
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.dosayim.app.data.entity.ItemEntity
import com.dosayim.app.data.entity.matchingFields
import com.dosayim.app.data.entity.caps
import androidx.compose.ui.platform.LocalFocusManager
import com.dosayim.app.data.repository.ItemRepository
import com.dosayim.app.ui.camera.BarcodeScannerScreen
import com.dosayim.app.ui.viewmodel.BulkManagementViewModel
import com.dosayim.app.ui.viewmodel.BulkManagementViewModelFactory
import com.dosayim.app.ui.viewmodel.SearchCriteria
import com.dosayim.app.ui.viewmodel.SortField
import com.dosayim.app.ui.viewmodel.SortOrder
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BulkManagementScreen(
    itemRepository: ItemRepository,
    onAddItem: () -> Unit,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val viewModel: BulkManagementViewModel = viewModel(
        factory = BulkManagementViewModelFactory(itemRepository, context)
    )

    val state by viewModel.state.collectAsState()
    val focusManager = LocalFocusManager.current

    // Dialog states
    var showSearchDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf(false) }

    // Barkod aralığı filtre alanları
    var ilkBarkodText by remember { mutableStateOf(state.searchCriteria.ilkBarkod.takeIf { it > 0 }?.toString().orEmpty()) }
    var sonBarkodText by remember { mutableStateOf(state.searchCriteria.sonBarkod.takeIf { it > 0 }?.toString().orEmpty()) }
    var lokasyonText by remember { mutableStateOf(state.searchCriteria.genelArama) }
    var showLokasyonScanner by remember { mutableStateOf(false) }

    // Satır bazlı işlemler
    var itemToDelete by remember { mutableStateOf<ItemEntity?>(null) }
    var itemToEdit by remember { mutableStateOf<ItemEntity?>(null) }

    // Genel arama için barkod okutma ekranı
    if (showLokasyonScanner) {
        BarcodeScannerScreen(
            onBarcodeDetected = { barcode ->
                lokasyonText = barcode.caps()
                viewModel.search(SearchCriteria(genelArama = lokasyonText, ilkBarkod = ilkBarkodText.toLongOrNull() ?: 0, sonBarkod = sonBarkodText.toLongOrNull() ?: 0))
                showLokasyonScanner = false
            },
            onClose = { showLokasyonScanner = false }
        )
        return
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    RecordText(
                        "TÜM KAYITLAR",
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Rounded.Home, contentDescription = "Ana Sayfa")
                    }
                },
                actions = {
                    // Yeni Kayıt Ekle butonu
                    IconButton(onClick = onAddItem) {
                        Icon(Icons.Rounded.Add, "Yeni Kayıt")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            // Barkod aralığı filtresi (İlk - Son barkod)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RecordField(
                    value = ilkBarkodText,
                    onValueChange = { input -> ilkBarkodText = input.filter { it.isDigit() } },
                    label = { RecordText("İlk Barkod") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
                RecordField(
                    value = sonBarkodText,
                    onValueChange = { input -> sonBarkodText = input.filter { it.isDigit() } },
                    label = { RecordText("Son Barkod") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(8.dp))

            // Genel arama filtresi (tüm alanlarda arar - yazarak veya okutarak)
            RecordField(
                value = lokasyonText,
                onValueChange = { lokasyonText = it },
                label = { RecordText("GENEL ARAMA") },
                placeholder = { RecordText("PLAKA, BARKOD, ÜRÜN…") },
                singleLine = true,
                trailingIcon = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (lokasyonText.isNotEmpty()) {
                            IconButton(onClick = { lokasyonText = ""; viewModel.clearSearch() }) {
                                Icon(Icons.Rounded.Clear, contentDescription = "Aramayı Temizle")
                            }
                        }
                        IconButton(onClick = { showLokasyonScanner = true }) {
                            Icon(
                                imageVector = Icons.Rounded.QrCodeScanner,
                                contentDescription = "Barkod Okut",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(8.dp))

            // Barkod ile Bul / Temizle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        focusManager.clearFocus()
                        viewModel.search(
                            SearchCriteria(
                                genelArama = lokasyonText.trim(),
                                ilkBarkod = ilkBarkodText.toLongOrNull() ?: 0L,
                                sonBarkod = sonBarkodText.toLongOrNull() ?: 0L
                            )
                        )
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Search, null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(4.dp))
                    RecordText("Bul")
                }

                OutlinedButton(
                    onClick = {
                        ilkBarkodText = ""
                        sonBarkodText = ""
                        lokasyonText = ""
                        viewModel.clearSearch()
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Clear, null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(4.dp))
                    RecordText("Temizle")
                }
            }

            Spacer(Modifier.height(8.dp))

            // İşlem butonları
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { showSearchDialog = true },
                    contentPadding = PaddingValues(horizontal = 6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.ManageSearch, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    RecordText(
                        "Detaylı",
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                Button(
                    onClick = { showDeleteDialog = true },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    ),
                    enabled = state.isFiltered && state.filteredItems.isNotEmpty(),
                    contentPadding = PaddingValues(horizontal = 6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.DeleteSweep, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    RecordText(
                        "Toplu Sil",
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                Button(
                    onClick = { showEditDialog = true },
                    enabled = state.filteredItems.isNotEmpty(),
                    contentPadding = PaddingValues(horizontal = 6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Edit, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    RecordText(
                        "Düzenle",
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // Başarı/Hata mesajları
            state.successMessage?.let { message ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RecordText(message, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        IconButton(onClick = { viewModel.clearMessages() }) {
                            Icon(Icons.Rounded.Close, "Kapat", tint = MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }

            state.errorMessage?.let { message ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RecordText(message, color = MaterialTheme.colorScheme.onErrorContainer)
                        IconButton(onClick = { viewModel.clearMessages() }) {
                            Icon(Icons.Rounded.Close, "Kapat", tint = MaterialTheme.colorScheme.onErrorContainer)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }

            // Kayıt sayısı bilgisi
            RecordText(
                text = "Toplam ${state.filteredItems.size} kayıt",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )

            Spacer(Modifier.height(8.dp))

            val labels = mapOf(
                SortField.BARKOD to "BARKOD", SortField.URUN_ADI to "ÜRÜN ADI", SortField.SERI_NO to "PLAKA",
                SortField.LOKASYON_NO to "LOKASYON", SortField.MARKA to "MARKA",
                SortField.MODEL to "MODEL", SortField.KATEGORI to "KATEGORİ"
            )
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                labels.forEach { (field, title) ->
                    val selected = state.sortField == field
                    FilterChip(selected = selected, onClick = { viewModel.sortBy(field) },
                        label = { RecordText(title + if (!selected) "" else if (state.sortOrder == SortOrder.ASCENDING) " ↑" else " ↓") })
                }
            }
            if (state.isLoading) CircularProgressIndicator()
            else if (state.filteredItems.isEmpty()) {
                RecordText("KAYIT BULUNAMADI", Modifier.padding(vertical = 24.dp))
            } else {
                viewModel.getCurrentPageItems().forEach { item ->
                    RecordCard(item, state.searchCriteria.genelArama,
                        onEdit = { itemToEdit = item }, onDelete = { itemToDelete = item })
                }
            }
            Spacer(Modifier.height(16.dp))
            // Pagination kontrolleri
            PaginationControls(
                currentPage = state.currentPage,
                totalItems = state.filteredItems.size,
                itemsPerPage = state.itemsPerPage,
                onPreviousPage = { viewModel.previousPage() },
                onNextPage = { viewModel.nextPage() }
            )
        }
    }

    // Arama Dialog
    if (showSearchDialog) {
        SearchDialog(
            onDismiss = { showSearchDialog = false },
            onSearch = { criteria ->
                viewModel.search(criteria)
                showSearchDialog = false
            },
            onClear = {
                viewModel.clearSearch()
                showSearchDialog = false
            },
            onFindDuplicates = {
                viewModel.findDuplicateBarcodes()
                showSearchDialog = false
            }
        )
    }

    // Silme Onay Dialog
    if (showDeleteDialog) {
        DeleteConfirmationDialog(
            itemCount = state.filteredItems.size,
            onConfirm = {
                viewModel.bulkDelete(state.filteredItems)
                showDeleteDialog = false
            },
            onDismiss = { showDeleteDialog = false }
        )
    }

    // Düzenleme Dialog
    if (showEditDialog) {
        EditDialog(
            itemCount = state.filteredItems.size,
            onConfirm = { fieldName, newValue ->
                viewModel.bulkEdit(state.filteredItems, fieldName, newValue)
                showEditDialog = false
            },
            onDismiss = { showEditDialog = false }
        )
    }

    // Satır bazlı silme onayı
    itemToDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { itemToDelete = null },
            icon = { Icon(Icons.Rounded.Warning, null, tint = MaterialTheme.colorScheme.error) },
            title = { RecordText("Kaydı Sil") },
            text = {
                RecordText(
                    "Barkod ${item.barkod} - ${item.urunAdi} kaydı kalıcı olarak silinecek.\n\n" +
                        "Bu işlem geri alınamaz!"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteSingle(item)
                        itemToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    RecordText("Sil")
                }
            },
            dismissButton = {
                TextButton(onClick = { itemToDelete = null }) {
                    RecordText("İptal")
                }
            }
        )
    }

    // Satır bazlı düzenleme
    itemToEdit?.let { item ->
        SingleEditDialog(
            item = item,
            itemRepository = itemRepository,
            onConfirm = { updated ->
                viewModel.updateSingle(updated)
                itemToEdit = null
            },
            onDismiss = { itemToEdit = null }
        )
    }
}

@Composable
private fun RecordCard(item: ItemEntity, query: String, onEdit: () -> Unit, onDelete: () -> Unit) {
    val found = item.matchingFields(query)
    Card(Modifier.fillMaxWidth().padding(vertical = 5.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (found.isNotEmpty()) {
                Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = MaterialTheme.shapes.small) {
                    RecordText(found.joinToString("  •  ") { "$it BULUNDU" },
                        Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    RecordText(item.urunAdi.ifBlank { "İSİMSİZ ÜRÜN" }, style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold)
                    RecordText("BARKOD  ${item.barkod}   •   ADET  ${item.adet}",
                        style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }
                IconButton(onClick = onEdit) { Icon(Icons.Rounded.Edit, "DÜZENLE") }
                IconButton(onClick = onDelete) { Icon(Icons.Rounded.Delete, "SİL", tint = MaterialTheme.colorScheme.error) }
            }
            if (item.seriNo.isNotBlank()) RecordText("PLAKA / SERİ NO  ${item.seriNo}", fontWeight = FontWeight.SemiBold)
            val info = listOf(item.kategori, item.marka, item.model).filter { it.isNotBlank() }.joinToString(" • ")
            if (info.isNotBlank()) RecordText(info, style = MaterialTheme.typography.bodyMedium)
            listOf("LOKASYON" to item.lokasyonNo, "ZİMMET" to item.zimmet,
                "SAYIM NOTU" to item.sayimNotu, "AÇIKLAMA" to item.aciklama).forEach { (name, value) ->
                if (!value.isNullOrBlank()) RecordText("$name  $value", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun PaginationControls(
    currentPage: Int,
    totalItems: Int,
    itemsPerPage: Int,
    onPreviousPage: () -> Unit,
    onNextPage: () -> Unit
) {
    val totalPages = if (totalItems == 0) 1 else (totalItems - 1) / itemsPerPage + 1
    val startItem = if (totalItems == 0) 0 else currentPage * itemsPerPage + 1
    val endItem = minOf((currentPage + 1) * itemsPerPage, totalItems)

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Sayfa bilgisi üstte
        RecordText(
            text = "Sayfa ${currentPage + 1} / $totalPages ($startItem-$endItem / $totalItems)",
            style = MaterialTheme.typography.bodyMedium
        )

        // Navigasyon butonları altta
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // İlk sayfaya git
            IconButton(
                onClick = {
                    // İlk sayfaya gitmek için currentPage kadar geri git
                    repeat(currentPage) { onPreviousPage() }
                },
                enabled = currentPage > 0
            ) {
                Icon(
                    Icons.Rounded.KeyboardDoubleArrowLeft,
                    contentDescription = "İlk Sayfa",
                    tint = if (currentPage > 0) MaterialTheme.colorScheme.primary
                           else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                )
            }

            Spacer(Modifier.width(8.dp))

            // Önceki sayfa
            IconButton(
                onClick = onPreviousPage,
                enabled = currentPage > 0
            ) {
                Icon(
                    Icons.Rounded.ArrowBack,
                    contentDescription = "Önceki Sayfa",
                    tint = if (currentPage > 0) MaterialTheme.colorScheme.primary
                           else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                )
            }

            Spacer(Modifier.width(8.dp))

            // Sonraki sayfa
            IconButton(
                onClick = onNextPage,
                enabled = currentPage < totalPages - 1
            ) {
                Icon(
                    Icons.Rounded.ArrowForward,
                    contentDescription = "Sonraki Sayfa",
                    tint = if (currentPage < totalPages - 1) MaterialTheme.colorScheme.primary
                           else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                )
            }

            Spacer(Modifier.width(8.dp))

            // Son sayfaya git
            IconButton(
                onClick = {
                    // Son sayfaya gitmek için kalan sayfa kadar ileri git
                    val remainingPages = totalPages - 1 - currentPage
                    repeat(remainingPages) { onNextPage() }
                },
                enabled = currentPage < totalPages - 1
            ) {
                Icon(
                    Icons.Rounded.KeyboardDoubleArrowRight,
                    contentDescription = "Son Sayfa",
                    tint = if (currentPage < totalPages - 1) MaterialTheme.colorScheme.primary
                           else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchDialog(
    onDismiss: () -> Unit,
    onSearch: (SearchCriteria) -> Unit,
    onClear: () -> Unit,
    onFindDuplicates: () -> Unit
) {
    var urunAdi by remember { mutableStateOf("") }
    var marka by remember { mutableStateOf("") }
    var model by remember { mutableStateOf("") }
    var seriNo by remember { mutableStateOf("") }
    var lokasyonNo by remember { mutableStateOf("") }
    var ilkBarkod by remember { mutableStateOf("") }
    var sonBarkod by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                RecordText("Detaylı Arama")
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    IconButton(
                        onClick = onFindDuplicates,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CopyAll,
                            contentDescription = "Tekrarlanan Barkodları Bul",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    RecordText(
                        text = "Tekrar Eden",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 8.dp.value.toInt().sp
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                RecordText("Standart Alanlar", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)

                RecordField(
                    value = urunAdi,
                    onValueChange = { urunAdi = it },
                    label = { RecordText("Ürün Adı") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                RecordField(
                    value = marka,
                    onValueChange = { marka = it },
                    label = { RecordText("Marka") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                RecordField(
                    value = model,
                    onValueChange = { model = it },
                    label = { RecordText("Model") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                RecordField(
                    value = seriNo,
                    onValueChange = { seriNo = it },
                    label = { RecordText("PLAKA / SERİ NO") },
                    plateInput = true,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                RecordField(
                    value = lokasyonNo,
                    onValueChange = { lokasyonNo = it },
                    label = { RecordText("Lokasyon No / Barkodu") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Divider()

                RecordText("Barkod Aralığı", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)

                RecordField(
                    value = ilkBarkod,
                    onValueChange = { ilkBarkod = it },
                    label = { RecordText("İlk Barkod") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = { RecordText("Örn: 1001") }
                )

                RecordField(
                    value = sonBarkod,
                    onValueChange = { sonBarkod = it },
                    label = { RecordText("Son Barkod") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = { RecordText("Örn: 1200") }
                )
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onClear) {
                    RecordText("Temizle")
                }
                Button(onClick = {
                    onSearch(
                        SearchCriteria(
                            urunAdi = urunAdi,
                            marka = marka,
                            model = model,
                            seriNo = seriNo,
                            lokasyonNo = lokasyonNo,
                            ilkBarkod = ilkBarkod.toLongOrNull() ?: 0L,
                            sonBarkod = sonBarkod.toLongOrNull() ?: 0L
                        )
                    )
                }) {
                    RecordText("Ara")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                RecordText("İptal")
            }
        }
    )
}

@Composable
fun DeleteConfirmationDialog(
    itemCount: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.Warning, null, tint = MaterialTheme.colorScheme.error) },
        title = { RecordText("Toplu Silme Onayı") },
        text = {
            RecordText(
                "Emin misiniz? Bulunan $itemCount adet kayıt kalıcı olarak silinecektir.\n\n" +
                "Bu işlem geri alınamaz!"
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error
                )
            ) {
                RecordText("Sil")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                RecordText("İptal")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditDialog(
    itemCount: Int,
    onConfirm: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedField by remember { mutableStateOf("Ürün Adı") }
    var newValue by remember { mutableStateOf("") }
    var expandedDropdown by remember { mutableStateOf(false) }

    val editableFields = listOf(
        "Ürün Adı",
        "Marka",
        "Model",
        "Kategori",
        "Lokasyon No",
        "Sayım Notu",
        "Açıklama"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { RecordText("Toplu Düzenleme") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                RecordText(
                    "$itemCount kayıt güncellenecek",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                )

                // Alan seçimi
                ExposedDropdownMenuBox(
                    expanded = expandedDropdown,
                    onExpandedChange = { expandedDropdown = it }
                ) {
                    RecordField(
                        value = selectedField,
                        onValueChange = {},
                        readOnly = true,
                        label = { RecordText("Düzenlenecek Alan") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedDropdown) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor()
                    )

                    ExposedDropdownMenu(
                        expanded = expandedDropdown,
                        onDismissRequest = { expandedDropdown = false }
                    ) {
                        editableFields.forEach { field ->
                            DropdownMenuItem(
                                text = { RecordText(field) },
                                onClick = {
                                    selectedField = field
                                    expandedDropdown = false
                                }
                            )
                        }
                    }
                }

                // Yeni değer
                RecordField(
                    value = newValue,
                    onValueChange = { newValue = it },
                    label = { RecordText("Yeni Değer") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = { RecordText("Yeni değeri girin") }
                )

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer
                    )
                ) {
                    RecordText(
                        "Tüm kayıtların '$selectedField' alanı '$newValue' olarak değiştirilecek.",
                        modifier = Modifier.padding(12.dp),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(selectedField, newValue) },
                enabled = newValue.isNotBlank()
            ) {
                RecordText("Uygula")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                RecordText("İptal")
            }
        }
    )
}

/**
 * Tek bir kaydın (satırın) alanlarını düzenlemek için dialog.
 * Kategori, Ürün Adı, Marka, Model gibi alanlardaki hataları düzeltmek için kullanılır.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SingleEditDialog(
    item: ItemEntity,
    itemRepository: ItemRepository,
    onConfirm: (ItemEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var kategori by remember { mutableStateOf(item.kategori) }
    var urunAdi by remember { mutableStateOf(item.urunAdi) }
    var marka by remember { mutableStateOf(item.marka) }
    var model by remember { mutableStateOf(item.model) }
    var seriNo by remember { mutableStateOf(item.seriNo) }
    var lokasyonNo by remember { mutableStateOf(item.lokasyonNo) }
    var isDuplicateSerial by remember { mutableStateOf(false) }
    var checking by remember { mutableStateOf(false) }
    LaunchedEffect(seriNo) {
        checking = true
        isDuplicateSerial = itemRepository.isSeriNoUsed(seriNo, item.id)
        checking = false
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { RecordText("Kaydı Düzenle · Barkod ${item.barkod}") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                RecordField(
                    value = kategori,
                    onValueChange = { kategori = it },
                    label = { RecordText("Kategori") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                RecordField(
                    value = urunAdi,
                    onValueChange = { urunAdi = it },
                    label = { RecordText("Ürün Adı") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                RecordField(
                    value = marka,
                    onValueChange = { marka = it },
                    label = { RecordText("Marka") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                RecordField(
                    value = model,
                    onValueChange = { model = it },
                    label = { RecordText("Model") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                RecordField(
                    value = seriNo,
                    onValueChange = {
                        seriNo = it
                        checking = true
                    },
                    label = { RecordText("PLAKA / SERİ NO") },
                    plateInput = true,
                    singleLine = true,
                    isError = isDuplicateSerial,
                    modifier = Modifier.fillMaxWidth()
                )
                if (isDuplicateSerial) {
                    RecordText(
                        text = "Bu Seri No daha önce girilmiştir.",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                RecordField(
                    value = lokasyonNo,
                    onValueChange = { lokasyonNo = it },
                    label = { RecordText("Lokasyon No") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(
                        item.copy(
                            kategori = kategori.trim(),
                            urunAdi = urunAdi.trim(),
                            marka = marka.trim(),
                            model = model.trim(),
                            seriNo = seriNo.trim(),
                            lokasyonNo = lokasyonNo.trim()
                        )
                    )
                },
                enabled = !checking && !isDuplicateSerial && urunAdi.isNotBlank() && lokasyonNo.isNotBlank()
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
