package com.dosayim.app.ui.screen

import com.dosayim.app.ui.components.RecordField
import com.dosayim.app.ui.components.RecordActions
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
import com.dosayim.app.ui.viewmodel.locationCounts
import com.dosayim.app.ui.viewmodel.SortField
import com.dosayim.app.ui.viewmodel.SortOrder
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BulkManagementScreen(
    itemRepository: ItemRepository,
    onAddItem: () -> Unit,
    onOpenItem: (Int) -> Unit,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val viewModel: BulkManagementViewModel = viewModel(
        factory = BulkManagementViewModelFactory(itemRepository, context)
    )

    val state by viewModel.state.collectAsState()
    val focusManager = LocalFocusManager.current

    // Dialog states
    var showLocationPicker by remember { mutableStateOf(false) }
    var showSearchDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var batchMenu by remember { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf(false) }

    // Barkod aralığı filtre alanları
    var ilkBarkodText by remember(state.searchCriteria) { mutableStateOf(state.searchCriteria.ilkBarkod.takeIf { it > 0 }?.toString().orEmpty()) }
    var sonBarkodText by remember(state.searchCriteria) { mutableStateOf(state.searchCriteria.sonBarkod.takeIf { it > 0 }?.toString().orEmpty()) }
    var generalQuery by remember(state.searchCriteria) { mutableStateOf(state.searchCriteria.genelArama) }
    var showSearchScanner by remember { mutableStateOf(false) }

    // Satır bazlı işlemler
    var itemToDelete by remember { mutableStateOf<ItemEntity?>(null) }
    var itemToEdit by remember { mutableStateOf<ItemEntity?>(null) }

    val locationCode = state.searchCriteria.lokasyonNo
    fun searchWithInputs(query: String, location: String = locationCode, typing: Boolean = false) {
        if (!typing) focusManager.clearFocus()
        viewModel.search(state.searchCriteria.copy(
            genelArama = query.trim(), lokasyonNo = location,
            ilkBarkod = ilkBarkodText.toLongOrNull() ?: 0L,
            sonBarkod = sonBarkodText.toLongOrNull() ?: 0L
        ))
    }

    // Genel arama için barkod okutma ekranı
    if (showSearchScanner) {
        BarcodeScannerScreen(
            onBarcodeDetected = { barcode ->
                generalQuery = barcode.caps()
                searchWithInputs(generalQuery)
                showSearchScanner = false
            },
            onClose = { showSearchScanner = false }
        )
        return
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    RecordText(
                        "TÜM KAYITLAR",
                        style = MaterialTheme.typography.titleMedium
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Rounded.ArrowBack, contentDescription = "GERİ")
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
            // Genel arama filtresi (tüm alanlarda arar - yazarak veya okutarak)
            RecordField(
                value = generalQuery,
                onValueChange = { generalQuery = it },
                label = { RecordText("GENEL ARAMA") },
                placeholder = { RecordText("PLAKA, BARKOD, ÜRÜN…") },
                keyboardOptions = KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Search),
                keyboardActions = androidx.compose.foundation.text.KeyboardActions(onSearch = { searchWithInputs(generalQuery) }),
                singleLine = true,
                trailingIcon = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (generalQuery.isNotEmpty()) {
                            IconButton(onClick = { generalQuery = ""; searchWithInputs("") }) {
                                Icon(Icons.Rounded.Clear, contentDescription = "Aramayı Temizle")
                            }
                        }
                        IconButton(onClick = { showSearchScanner = true }) {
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

            RecordField(
                value = locationCode,
                onValueChange = { searchWithInputs(generalQuery, location = it, typing = true) },
                label = { RecordText("LOKASYON KODU") },
                placeholder = { RecordText("KOD GİRİN VEYA SEÇİN", style = MaterialTheme.typography.bodySmall) },
                keyboardOptions = KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Search),
                keyboardActions = androidx.compose.foundation.text.KeyboardActions(onSearch = { searchWithInputs(generalQuery) }),
                trailingIcon = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (locationCode.isNotEmpty()) {
                            IconButton(onClick = { searchWithInputs(generalQuery, location = "") }) {
                                Icon(Icons.Rounded.Clear, "LOKASYON FİLTRESİNİ KALDIR")
                            }
                        }
                        IconButton(onClick = {
                            focusManager.clearFocus()
                            showLocationPicker = true
                        }) {
                            Icon(Icons.Rounded.LocationOn, "LOKASYON SEÇ", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))

            // Barkod aralığı filtresi (İlk - Son barkod)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RecordField(
                    value = ilkBarkodText,
                    onValueChange = { input -> ilkBarkodText = input.filter { it.isDigit() } },
                    label = { RecordText("İLK BARKOD") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
                RecordField(
                    value = sonBarkodText,
                    onValueChange = { input -> sonBarkodText = input.filter { it.isDigit() } },
                    label = { RecordText("SON BARKOD") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(8.dp))

            // Barkod ile Bul / Temizle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        searchWithInputs(generalQuery)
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
                        generalQuery = ""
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

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { showSearchDialog = true }, contentPadding = PaddingValues(4.dp)) {
                    Icon(Icons.Rounded.Tune, null, Modifier.size(18.dp))
                    val activeFilters = with(state.searchCriteria) {
                        listOf(urunAdi, marka, model, seriNo).count { it.isNotBlank() }
                    }
                    RecordText(if (activeFilters > 0) " FİLTRELER ($activeFilters)" else " FİLTRELER",
                        style = MaterialTheme.typography.labelMedium)
                }
                Box {
                    TextButton(onClick = { batchMenu = true }, contentPadding = PaddingValues(4.dp)) {
                        RecordText("TOPLU İŞLEMLER", style = MaterialTheme.typography.labelMedium)
                        Icon(Icons.Rounded.ExpandMore, null)
                    }
                    DropdownMenu(expanded = batchMenu, onDismissRequest = { batchMenu = false }) {
                        DropdownMenuItem(text = { RecordText("TOPLU DÜZENLE") },
                            leadingIcon = { Icon(Icons.Rounded.Edit, null) },
                            enabled = state.filteredItems.isNotEmpty(),
                            onClick = { batchMenu = false; showEditDialog = true })
                        DropdownMenuItem(text = { RecordText("TOPLU SİL") },
                            leadingIcon = { Icon(Icons.Rounded.DeleteSweep, null) },
                            enabled = state.isFiltered && state.filteredItems.isNotEmpty(),
                            onClick = { batchMenu = false; showDeleteDialog = true })
                    }
                }
            }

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
                text = when {
                    state.duplicatesOnly -> "${state.filteredItems.size} KAYIT • YİNELENEN BARKODLAR"
                    locationCode.isNotBlank() -> "LOKASYON  ${locationCode.trim()}  •  ${state.filteredItems.size} KAYIT"
                    else -> "${state.filteredItems.size} KAYIT"
                },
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
                        onOpen = { focusManager.clearFocus(); onOpenItem(item.id) },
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

    if (showLocationPicker) {
        LocationPicker(
            rows = state.allItems, current = locationCode,
            onDismiss = { showLocationPicker = false },
            onSelect = { code ->
                showLocationPicker = false
                searchWithInputs(generalQuery, location = code)
            }
        )
    }

    // Arama Dialog
    if (showSearchDialog) {
        SearchDialog(
            initial = state.searchCriteria.copy(
                genelArama = generalQuery.trim(), ilkBarkod = ilkBarkodText.toLongOrNull() ?: 0L,
                sonBarkod = sonBarkodText.toLongOrNull() ?: 0L),
            onDismiss = { showSearchDialog = false },
            onSearch = { criteria ->
                viewModel.search(criteria)
                showSearchDialog = false
            },
            onClear = {
                generalQuery = ""; ilkBarkodText = ""; sonBarkodText = ""
                viewModel.clearSearch()
                showSearchDialog = false
            },
            onFindDuplicates = {
                generalQuery = ""; ilkBarkodText = ""; sonBarkodText = ""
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
private fun LocationPicker(
    rows: List<ItemEntity>, current: String, onDismiss: () -> Unit, onSelect: (String) -> Unit
) {
    val locations = remember(rows) { locationCounts(rows) }
    var query by remember { mutableStateOf("") }
    val options = remember(locations, query) {
        locations.entries.filter { it.key.contains(query.trim(), ignoreCase = true) }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { RecordText("LOKASYON SEÇ") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                RecordField(
                    value = query, onValueChange = { query = it },
                    label = { RecordText("LOKASYON ARA") },
                    trailingIcon = { Icon(Icons.Rounded.Search, null) },
                    modifier = Modifier.fillMaxWidth()
                )
                if (options.isEmpty()) {
                    RecordText("LOKASYON BULUNAMADI", Modifier.padding(vertical = 16.dp))
                } else {
                    LazyColumn(Modifier.fillMaxWidth().heightIn(max = 320.dp)) {
                        items(options, key = { it.key }) { entry ->
                            val selected = entry.key.equals(current.trim(), ignoreCase = true)
                            Row(Modifier.fillMaxWidth().clickable { onSelect(entry.key) }
                                .heightIn(min = 54.dp).padding(horizontal = 6.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.LocationOn,
                                    null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
                                RecordText(entry.key, Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                                RecordText("${entry.value} KAYIT", style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Divider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onSelect("") }) { RecordText("TÜM LOKASYONLAR") } },
        dismissButton = { TextButton(onClick = onDismiss) { RecordText("İPTAL") } }
    )
}

@Composable
private fun RecordCard(item: ItemEntity, query: String, onOpen: () -> Unit, onEdit: () -> Unit, onDelete: () -> Unit) {
    val found = item.matchingFields(query)
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
        shape = MaterialTheme.shapes.large,
        border = androidx.compose.foundation.BorderStroke(1.dp, colors.outlineVariant)
    ) {
        Column {
            Column(Modifier.fillMaxWidth().clickable(onClickLabel = "KAYDA GİT", onClick = onOpen).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (found.isNotEmpty()) {
                    RecordText(found.joinToString("  •  ") { "$it BULUNDU" },
                        color = colors.primary, style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(Modifier.weight(1f, fill = false), shape = MaterialTheme.shapes.small,
                        color = colors.primaryContainer) {
                        RecordText("BARKOD  ${item.barkod}", Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    RecordText("${item.adet} ADET", style = MaterialTheme.typography.labelMedium,
                        color = colors.onSurfaceVariant)
                }
                RecordText(item.urunAdi.ifBlank { "ÜRÜN ADI YOK" }, style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold)
                val info = listOf(item.kategori, item.marka, item.model).filter { it.isNotBlank() }.joinToString(" • ")
                if (info.isNotBlank()) RecordText(info, style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant)
                listOf("PLAKA / SERİ" to item.seriNo, "LOKASYON" to item.lokasyonNo, "ZİMMET" to item.zimmet,
                    "SAYIM NOTU" to item.sayimNotu, "AÇIKLAMA" to item.aciklama).forEach { (name, value) ->
                    if (!value.isNullOrBlank()) Row {
                        RecordText(name, Modifier.width(88.dp), style = MaterialTheme.typography.labelMedium,
                            color = colors.onSurfaceVariant)
                        RecordText(value, Modifier.weight(1f), style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            RecordActions(create = false, onOpen = onOpen, onEdit = onEdit, onDelete = onDelete)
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
    initial: SearchCriteria,
    onDismiss: () -> Unit,
    onSearch: (SearchCriteria) -> Unit,
    onClear: () -> Unit,
    onFindDuplicates: () -> Unit
) {
    var urunAdi by remember { mutableStateOf(initial.urunAdi) }
    var marka by remember { mutableStateOf(initial.marka) }
    var model by remember { mutableStateOf(initial.model) }
    var seriNo by remember { mutableStateOf(initial.seriNo) }
    var lokasyonNo by remember { mutableStateOf(initial.lokasyonNo) }
    var ilkBarkod by remember { mutableStateOf(initial.ilkBarkod.takeIf { it > 0 }?.toString().orEmpty()) }
    var sonBarkod by remember { mutableStateOf(initial.sonBarkod.takeIf { it > 0 }?.toString().orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { RecordText("FİLTRELER") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(onClick = onFindDuplicates, modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(8.dp)) {
                    Icon(Icons.Rounded.CopyAll, null, Modifier.size(18.dp))
                    RecordText(" YİNELENEN BARKODLARI BUL", style = MaterialTheme.typography.labelMedium)
                }
                if (initial.genelArama.isNotBlank()) RecordText("ARAMA  ${initial.genelArama}",
                    style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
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
                    label = { RecordText("LOKASYON KODU") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Divider()

                RecordText("Barkod Aralığı", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)

                RecordField(
                    value = ilkBarkod,
                    onValueChange = { ilkBarkod = it },
                    label = { RecordText("İLK BARKOD") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = { RecordText("Örn: 1001") }
                )

                RecordField(
                    value = sonBarkod,
                    onValueChange = { sonBarkod = it },
                    label = { RecordText("SON BARKOD") },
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
                        initial.copy(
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
