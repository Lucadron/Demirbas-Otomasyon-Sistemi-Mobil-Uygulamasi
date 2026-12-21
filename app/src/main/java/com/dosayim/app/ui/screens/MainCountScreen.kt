package com.dosayim.app.ui.screens

import com.dosayim.app.ui.components.RecordField
import com.dosayim.app.ui.components.RecordText
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.imePadding
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Surface
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Camera
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.ManageSearch
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.ButtonDefaults
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Divider
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material.icons.filled.LibraryAdd
import androidx.compose.material.icons.filled.SwapHoriz
import com.dosayim.app.ui.camera.BarcodeScannerScreen
import com.dosayim.app.ui.components.AutocompleteTextField
import com.dosayim.app.ui.viewmodel.ItemFormViewModel
import com.dosayim.app.utils.ImageUtils
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState

/**
 * Barkod tarayıcının hangi alan için açıldığını belirtir
 */
enum class ScannerTargetField {
    BARCODE,
    SERIAL_NO,
    MODEL_CODE // Model kodu için QR/Barcode okuma
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalPermissionsApi::class)
@Composable
fun MainCountScreen(
    viewModel: ItemFormViewModel,
    kategoriRepository: com.dosayim.app.data.repository.KategoriRepository,
    lokasyonRepository: com.dosayim.app.data.repository.LokasyonRepository,
    itemRepository: com.dosayim.app.data.repository.ItemRepository,
    catalogRepository: com.dosayim.app.data.repository.CatalogRepository,
    catalogId: Int = -1,
    onNavigateBack: () -> Unit = {},
    onNavigateToBulkManagement: () -> Unit = {},
    onNavigateToCatalog: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val formState by viewModel.formState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scrollState = rememberScrollState()

    // Kategori ve lokasyon listelerini çek
    val kategoriler by kategoriRepository.allKategoriler.collectAsState(initial = emptyList())
    val lokasyonlar by lokasyonRepository.allLokasyonlar.collectAsState(initial = emptyList())

    val kategoriNames = kategoriler.map { it.kategoriAdi }
    val lokasyonNames = lokasyonlar.map { it.lokasyonNo }

    // Autocomplete için geçmiş veriler
    val allUrunAdlari by itemRepository.allUrunAdlari.collectAsState(initial = emptyList())
    val allMarkalar by itemRepository.allMarkalar.collectAsState(initial = emptyList())
    val allModeller by itemRepository.allModeller.collectAsState(initial = emptyList())

    // Marka'ya göre filtrelenmiş modeller
    val modellerByMarka by remember(formState.marka) { itemRepository.getModellerByMarka(formState.marka) }.collectAsState(initial = emptyList())

    // Context ve database
    val context = androidx.compose.ui.platform.LocalContext.current
    val database = com.dosayim.app.data.database.AppDatabase.getDatabase(context)
    val autocompleteUsageDao = database.autocompleteUsageDao()
    val scope = rememberCoroutineScope()

    // Frekans bazlı sık kullanılanlar
    val frequentUrunAdlari by remember { autocompleteUsageDao.getFrequentValues(com.dosayim.app.data.entity.AutocompleteType.URUN_ADI) }
        .collectAsState(initial = emptyList())
    val frequentMarkalar by remember { autocompleteUsageDao.getFrequentValues(com.dosayim.app.data.entity.AutocompleteType.MARKA) }
        .collectAsState(initial = emptyList())
    val frequentModeller by remember { autocompleteUsageDao.getFrequentValues(com.dosayim.app.data.entity.AutocompleteType.MODEL) }
        .collectAsState(initial = emptyList())

    // Dropdown states
    var kategoriExpanded by remember { mutableStateOf(false) }

    // Barcode scanner state
    var showBarcodeScanner by remember { mutableStateOf(false) }
    var scannerTargetField by remember { mutableStateOf<ScannerTargetField?>(null) }

    // Toplu çoğaltma dialog state
    var showBulkDuplicateDialog by remember { mutableStateOf(false) }
    var bulkDuplicateCount by remember { mutableStateOf("") }

    // Silme onay dialog state
    var showDeleteDialog by remember { mutableStateOf(false) }

    // Hızlı gezinti modal state
    var showQuickNavDialog by remember { mutableStateOf(false) }
    val allItemsList by itemRepository.allItems.collectAsState(initial = emptyList())
    var sliderPosition by remember { mutableStateOf(0f) }

    // Camera state
    var showCamera by remember { mutableStateOf(false) }
    var showAiCamera by remember { mutableStateOf(false) }
    val cameraPermissionState = rememberPermissionState(android.Manifest.permission.CAMERA)

    // Yapay zeka cihaz tanımlama durumu
    val aiState by viewModel.aiState.collectAsState()

    // Hata mesajı göster
    LaunchedEffect(formState.errorMessage) {
        formState.errorMessage?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.clearError()
        }
    }

    val focus = LocalFocusManager.current
    var menu by remember { mutableStateOf(false) }
    var chooseCustomer by remember { mutableStateOf(false) }
    var pending by remember { mutableStateOf<(() -> Unit)?>(null) }
    fun navigate(action: () -> Unit) {
        if (formState.isLoading) return
        if (formState.isDirty) pending = action else action()
    }
    BackHandler(enabled = !showBarcodeScanner) { navigate(onNavigateBack) }
    pending?.let { action ->
        AlertDialog(
            onDismissRequest = { pending = null },
            title = { RecordText("DEĞİŞİKLİKLER KAYDEDİLMEDİ") },
            text = { RecordText("DEVAM EDERSENİZ TASLAK SİLİNECEK.") },
            confirmButton = { TextButton(onClick = {
                pending = null
                viewModel.clearColumns()
                action()
            }) { RecordText("VAZGEÇ VE DEVAM ET") } },
            dismissButton = { TextButton(onClick = { pending = null }) { RecordText("GERİ DÖN") } }
        )
    }
    if (chooseCustomer) {
        AlertDialog(
            onDismissRequest = { chooseCustomer = false },
            title = { RecordText("MÜŞTERİ KAYDINI SEÇİN") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    formState.customerMatches.forEach { row ->
                        TextButton(onClick = { viewModel.fetchMatch(row); chooseCustomer = false }) {
                            RecordText("#${row.id}  ${row.urunAdi} • ${row.model} • ${row.zimmet} • ${row.lokasyonNo} • ${row.cariKod}")
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { chooseCustomer = false }) { RecordText("İPTAL") } }
        )
    }

    // Katalog/numune kaydından geldiyse bilgileri forma doldur (tek seferlik)
    var catalogApplied by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(catalogId) {
        if (catalogId > 0 && !catalogApplied) {
            catalogApplied = true
            val catalog = catalogRepository.getCatalogItemById(catalogId)
            if (catalog != null) {
                viewModel.applyCatalogItem(catalog)
            }
        }
    }

    // Barkod tarayıcı göster
    if (showBarcodeScanner) {
        BarcodeScannerScreen(
            onBarcodeDetected = { barcode ->
                when (scannerTargetField) {
                    ScannerTargetField.BARCODE -> {
                        viewModel.onBarkodChanged(barcode)
                    }
                    ScannerTargetField.SERIAL_NO -> viewModel.onSeriNoChanged(barcode)
                    ScannerTargetField.MODEL_CODE -> viewModel.onModelChanged(barcode)
                    null -> {}
                }
                showBarcodeScanner = false
                scannerTargetField = null
            },
            onClose = {
                showBarcodeScanner = false
                scannerTargetField = null
            }
        )
        return // Tarayıcı açıkken form gösterme
    }

    // Toplu Çoğaltma Dialog
    if (showBulkDuplicateDialog) {
        AlertDialog(
            onDismissRequest = { showBulkDuplicateDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Default.ContentCopy,
                    contentDescription = null,
                    modifier = Modifier.size(32.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = {
                RecordText(
                    text = "Toplu Çoğaltma",
                    style = MaterialTheme.typography.headlineSmall
                )
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    RecordText(
                        text = "Mevcut kaydın kopyalarını oluşturun. Her kopya farklı bir barkod alacaktır.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (formState.seriNo.isNotBlank()) {
                        RecordText(
                            text = "Seri No alanı toplu çolatılacak kayıtlarda boşaltılacaktır. Seri No alanı Barkod Barkod gibi Tekil olmalıdır.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    RecordField(
                        value = bulkDuplicateCount,
                        onValueChange = {
                            // Sadece sayı girişi
                            if (it.isEmpty() || it.all { char -> char.isDigit() }) {
                                bulkDuplicateCount = it
                            }
                        },
                        label = { RecordText("Adet") },
                        placeholder = { RecordText("Örn: 10") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        supportingText = {
                            RecordText(
                                "Maksimum 1000 adet",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    )

                    // Önizleme kartı
                    if (bulkDuplicateCount.isNotEmpty() && bulkDuplicateCount.toIntOrNull() != null) {
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                RecordText(
                                    text = "Oluşturulacak Kayıtlar:",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                val count = bulkDuplicateCount.toInt()
                                RecordText(
                                    text = "• $count adet yeni kayıt",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                RecordText(
                                    text = "• Barkod: ${formState.barkod} - ${formState.barkod + count - 1}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val count = bulkDuplicateCount.toIntOrNull()
                        if (count != null && count > 0) {
                            viewModel.bulkDuplicateItem(count)
                            showBulkDuplicateDialog = false
                            bulkDuplicateCount = ""
                        }
                    },
                    enabled = bulkDuplicateCount.toIntOrNull()?.let { it > 0 && it <= 1000 } ?: false
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    RecordText("Çoğalt")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showBulkDuplicateDialog = false
                        bulkDuplicateCount = ""
                    }
                ) {
                    RecordText("İptal")
                }
            }
        )
    }

    // Silme Onay Dialog
    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = null,
                    modifier = Modifier.size(32.dp),
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = {
                RecordText(
                    text = "Kaydı Sil",
                    style = MaterialTheme.typography.headlineSmall
                )
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    RecordText(
                        text = "Bu kaydı silmek istediğinizden emin misiniz?",
                        style = MaterialTheme.typography.bodyLarge
                    )

                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            RecordText(
                                text = "Silinecek Kayıt:",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            RecordText(
                                text = "• Ürün: ${formState.urunAdi}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            RecordText(
                                text = "• Barkod: ${formState.barkod}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            RecordText(
                                text = "• Lokasyon: ${formState.lokasyonNo}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }

                    RecordText(
                        text = "⚠️ Bu işlem geri alınamaz!",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteItem {
                            scope.launch {
                                snackbarHostState.showSnackbar("Kayıt başarıyla silindi")
                            }
                        }
                        showDeleteDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    RecordText("Sil")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeleteDialog = false }
                ) {
                    RecordText("İptal")
                }
            }
        )
    }

    // Hızlı Gezinti Modalı
    if (showQuickNavDialog && allItemsList.isNotEmpty()) {
        Dialog(
            onDismissRequest = { showQuickNavDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth(0.9f)
                    .padding(16.dp),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
            ) {
                Column(
                    modifier = Modifier
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    // Başlık
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RecordText(
                            text = "Hızlı Gezinti",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(
                            onClick = { showQuickNavDialog = false },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Kapat"
                            )
                        }
                    }

                    Divider()

                    // Kayıt Sayacı
                    val currentRecordNumber = sliderPosition.toInt() + 1
                    val totalRecords = allItemsList.size

                    RecordText(
                        text = "Kayıt: $currentRecordNumber / $totalRecords",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    // Mevcut Kayıt Bilgisi
                    if (sliderPosition.toInt() in allItemsList.indices) {
                        val currentItem = allItemsList[sliderPosition.toInt()]
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer
                            )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    RecordText(
                                        text = "Ürün:",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    RecordText(
                                        text = currentItem.urunAdi,
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 1
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    RecordText(
                                        text = "Barkod:",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    RecordText(
                                        text = currentItem.barkod.toString(),
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    RecordText(
                                        text = "Lokasyon:",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    RecordText(
                                        text = currentItem.lokasyonNo,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                            }
                        }
                    }

                    // Slider
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Slider(
                            value = sliderPosition,
                            onValueChange = { sliderPosition = it },
                            valueRange = 0f..(allItemsList.size - 1).toFloat(),
                            steps = (allItemsList.size - 2).coerceAtLeast(0),
                            colors = SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.primary,
                                activeTrackColor = MaterialTheme.colorScheme.primary,
                                inactiveTrackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Alt göstergeler
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            RecordText(
                                text = "İlk",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            RecordText(
                                text = "Son",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Butonlar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showQuickNavDialog = false },
                            modifier = Modifier.weight(1f)
                        ) {
                            RecordText("İptal")
                        }
                        Button(
                            onClick = {
                                // Seçili kayda git
                                if (sliderPosition.toInt() in allItemsList.indices) {
                                    val selectedItem = allItemsList[sliderPosition.toInt()]
                                    navigate { viewModel.loadItem(selectedItem.id) }
                                }
                                showQuickNavDialog = false
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            RecordText("Git")
                        }
                    }
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { RecordText(if (formState.id == 0) "KAYIT EKLE" else "KAYIT #${formState.id}",
                    style = MaterialTheme.typography.titleMedium) },
                navigationIcon = {
                    IconButton(onClick = { navigate(onNavigateBack) }) { Icon(Icons.Default.ArrowBack, "GERİ") }
                },
                actions = {
                    IconButton(onClick = { navigate(onNavigateToBulkManagement) }) { Icon(Icons.Default.List, "TÜM KAYITLAR") }
                    IconButton(onClick = { menu = true }) { Icon(Icons.Default.MoreVert, "İŞLEMLER") }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(text = { RecordText("KATALOG VE NUMUNE") },
                            onClick = { menu = false; navigate(onNavigateToCatalog) })
                        DropdownMenuItem(text = { RecordText("ÇOĞALT") },
                            enabled = formState.id > 0 && !formState.isDirty && !formState.isLoading,
                            onClick = { menu = false; viewModel.duplicateItem() })
                        DropdownMenuItem(text = { RecordText("TOPLU ÇOĞALT") },
                            enabled = formState.id > 0 && !formState.isDirty && !formState.isLoading,
                            onClick = { menu = false; bulkDuplicateCount = ""; showBulkDuplicateDialog = true })
                        DropdownMenuItem(text = { RecordText("KAYDI SİL", color = MaterialTheme.colorScheme.error) },
                            enabled = formState.id > 0 && !formState.isLoading,
                            onClick = { menu = false; showDeleteDialog = true })
                    }
                }
            )
        },
        bottomBar = {
            Surface(tonalElevation = 3.dp) {
                Row(Modifier.fillMaxWidth().imePadding().padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(onClick = { focus.clearFocus(); navigate { viewModel.resetForm() } },
                        enabled = !formState.isLoading, modifier = Modifier.weight(1f).height(48.dp)) {
                        Icon(Icons.Default.Add, null, Modifier.size(18.dp))
                        RecordText(" YENİ")
                    }
                    Button(onClick = { focus.clearFocus(); viewModel.saveItem() },
                        enabled = formState.canSave, modifier = Modifier.weight(1.45f).height(48.dp)) {
                        RecordText(when {
                            formState.isSaved -> "✓ KAYDEDİLDİ"
                            formState.id > 0 -> "GÜNCELLE"
                            else -> "KAYDET"
                        })
                    }
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(scrollState)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Loading indicator
            if (formState.isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }

            // Önce plaka seçilir, varsa müşteri bilgileri forma taşınır.
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Seri No
                Column(modifier = Modifier.fillMaxWidth()) {
                    RecordField(
                        value = formState.seriNo,
                        onValueChange = { viewModel.onSeriNoChanged(it) },
                        label = { RecordText("PLAKA / SERİ NO") },
                        placeholder = { RecordText("") },
                        trailingIcon = {
                            Row {
                                IconButton(onClick = {
                                    scannerTargetField = ScannerTargetField.SERIAL_NO
                                    showBarcodeScanner = true
                                }) {
                                    Icon(
                                        imageVector = Icons.Default.QrCodeScanner,
                                        contentDescription = "Seri No Tara",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        isError = formState.isDuplicateSerial,
                        colors = TextFieldDefaults.colors(
                            errorContainerColor = MaterialTheme.colorScheme.errorContainer,
                            errorTextColor = MaterialTheme.colorScheme.onErrorContainer
                        )
                    )
                    if (formState.decisionRequired) {
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                            modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                RecordText(if (formState.isDuplicateSerial) "PLAKA ZATEN KAYITLI" else "MÜŞTERİ KAYDI BULUNDU",
                                    fontWeight = FontWeight.Bold)
                                RecordText(formState.existingItem?.let { "#${it.barkod} • ${it.urunAdi}" }
                                    ?: formState.customerMatches.singleOrNull()?.let { "${it.urunAdi}  ${it.marka}  ${it.model}" }
                                    ?: "${formState.customerMatches.size} EŞLEŞME",
                                    style = MaterialTheme.typography.bodyMedium)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Button(onClick = {
                                        focus.clearFocus()
                                        if (!formState.isDuplicateSerial && formState.customerMatches.size > 1)
                                            chooseCustomer = true
                                        else viewModel.fetchMatch()
                                    }, modifier = Modifier.weight(1f), contentPadding = PaddingValues(6.dp)) {
                                        RecordText("KAYDI GETİR", style = MaterialTheme.typography.labelMedium)
                                    }
                                    OutlinedButton(onClick = { focus.clearFocus(); viewModel.clearColumns() },
                                        modifier = Modifier.weight(1.25f), contentPadding = PaddingValues(6.dp)) {
                                        RecordText("SÜTUNLARI TEMİZLE", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }
                    } else if (formState.isSerialChecking && formState.seriNo.isNotBlank()) {
                        RecordText("KAYITLAR KONTROL EDİLİYOR…", style = MaterialTheme.typography.labelSmall)
                    }
                }

            }
            RecordText("* ÜRÜN ADI, BARKOD VE LOKASYON ZORUNLU",
                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

            // 1. Kategori (60% genişlik) + İleri/Geri butonları
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Kategori alanı - %60 genişlik
                Box(modifier = Modifier.weight(0.6f)) {
                    RecordField(
                        value = formState.kategori,
                        onValueChange = { },
                        label = { RecordText("Kategori") },
                        placeholder = { RecordText("") },
                        readOnly = true,
                        trailingIcon = {
                            IconButton(onClick = { kategoriExpanded = true }) {
                                Icon(
                                    imageVector = Icons.Default.ArrowDropDown,
                                    contentDescription = "Kategori Seç"
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    DropdownMenu(
                        expanded = kategoriExpanded,
                        onDismissRequest = { kategoriExpanded = false }
                    ) {
                        if (kategoriNames.isEmpty()) {
                            DropdownMenuItem(
                                text = { RecordText("Kategori bulunamadı") },
                                onClick = { }
                            )
                        } else {
                            kategoriNames.forEach { kategori ->
                                DropdownMenuItem(
                                    text = { RecordText(kategori) },
                                    onClick = {
                                        viewModel.onKategoriChanged(kategori)
                                        kategoriExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                // İleri/Geri navigasyon butonları - %40 genişlik
                Row(
                    modifier = Modifier.weight(0.4f),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Geri butonu
                    IconButton(
                        onClick = { navigate { viewModel.loadPreviousItem() } },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Önceki Kayıt",
                            modifier = Modifier.size(32.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }

                    // Hızlı Gezinti Butonu (Turuncu Daire)
                    FloatingActionButton(
                        onClick = {
                            // Mevcut kayıt pozisyonunu bul
                            val currentIndex = allItemsList.indexOfFirst { it.id == formState.id }
                            sliderPosition = if (currentIndex >= 0) currentIndex.toFloat() else 0f
                            showQuickNavDialog = allItemsList.isNotEmpty()
                        },
                        modifier = Modifier.size(40.dp),
                        containerColor = MaterialTheme.colorScheme.primary, // Koyu Turuncu
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ) {
                        Icon(
                            imageVector = Icons.Default.SwapHoriz,
                            contentDescription = "Hızlı Gezinti",
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    // İleri butonu
                    IconButton(
                        onClick = { navigate { viewModel.loadNextItem() } },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ArrowForward,
                            contentDescription = "Sonraki Kayıt",
                            modifier = Modifier.size(32.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // 2. Ürün Adı - Tam genişlik
            AutocompleteTextField(
                value = formState.urunAdi,
                onValueChange = { viewModel.onUrunAdiChanged(it) },
                suggestions = allUrunAdlari,
                frequentSuggestions = frequentUrunAdlari,
                label = "Ürün Adı",
                placeholder = "",
                modifier = Modifier.fillMaxWidth(),
                required = true,
                singleLine = true,
                enableVoiceInput = false,
                onValueSelected = { value ->
                    kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                        autocompleteUsageDao.incrementUsage(value, com.dosayim.app.data.entity.AutocompleteType.URUN_ADI)
                    }
                }
            )

            // 3. Marka - Tam genişlik
            AutocompleteTextField(
                value = formState.marka,
                onValueChange = { viewModel.onMarkaChanged(it) },
                suggestions = allMarkalar,
                frequentSuggestions = frequentMarkalar,
                label = "Marka",
                placeholder = "",
                modifier = Modifier.fillMaxWidth(),
                required = false,
                singleLine = true,
                enableVoiceInput = false,
                onValueSelected = { value ->
                    kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                        autocompleteUsageDao.incrementUsage(value, com.dosayim.app.data.entity.AutocompleteType.MARKA)
                    }
                }
            )

            // 4. Model - Tam genişlik (Marka'nın altında)
            AutocompleteTextField(
                value = formState.model,
                onValueChange = { viewModel.onModelChanged(it) },
                suggestions = if (formState.marka.isNotBlank()) modellerByMarka else allModeller,
                frequentSuggestions = frequentModeller,
                label = "Model",
                placeholder = "",
                modifier = Modifier.fillMaxWidth(),
                required = false,
                singleLine = true,
                enableVoiceInput = false,
                enableQrScanner = false,
                onValueSelected = { value ->
                    kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                        autocompleteUsageDao.incrementUsage(value, com.dosayim.app.data.entity.AutocompleteType.MODEL)
                    }
                }
            )

            Column(Modifier.fillMaxWidth()) {
                // Barkod alanı ve uyarısı
                Column(modifier = Modifier.fillMaxWidth()) {
                    RecordField(
                        value = if (formState.barkod > 0) formState.barkod.toString() else "",
                        onValueChange = { viewModel.onBarkodChanged(it) },
                        label = { RecordText("Barkod *") },
                        placeholder = { RecordText("") },
                        trailingIcon = {
                            IconButton(onClick = {
                                scannerTargetField = ScannerTargetField.BARCODE
                                showBarcodeScanner = true
                            }) {
                                Icon(
                                    imageVector = Icons.Default.QrCodeScanner,
                                    contentDescription = "Barkod Tara",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        isError = formState.isDuplicateBarcode,
                        colors = TextFieldDefaults.colors(
                            errorContainerColor = MaterialTheme.colorScheme.errorContainer,
                            errorTextColor = MaterialTheme.colorScheme.onErrorContainer
                        )
                    )

                    // Mükerrer barkod uyarısı
                    if (formState.isDuplicateBarcode) {
                        RecordText(
                            text = "⚠️ Bu barkod zaten kayıtlı!",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(start = 16.dp, top = 4.dp)
                        )
                    }
                }
            }

            // 6. Adet + Lokasyon No (50%/50%)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Adet
                RecordField(
                    value = if (formState.adet > 0) formState.adet.toString() else "",
                    onValueChange = {
                        if (it.isEmpty()) viewModel.onAdetChanged(0) else it.toIntOrNull()?.let { adet ->
                            if (adet >= 0) {
                                viewModel.onAdetChanged(adet)
                            }
                        }
                    },
                    label = { RecordText("Adet") },
                    placeholder = { RecordText("") },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )

                // Lokasyon No (Autocomplete)
                Box(modifier = Modifier.weight(1f)) {
                    AutocompleteTextField(
                        value = formState.lokasyonNo,
                        onValueChange = { viewModel.onLokasyonNoChanged(it) },
                        label = "Lokasyon No *",
                        suggestions = lokasyonNames,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // 7. Açıklama + Sayım Notu (50%/50%)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Açıklama
                RecordField(
                    value = formState.aciklama,
                    onValueChange = { viewModel.onAciklamaChanged(it) },
                    label = { RecordText("Açıklama") },
                    placeholder = { RecordText("") },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )

                // Sayım Notu
                RecordField(
                    value = formState.sayimNotu,
                    onValueChange = { viewModel.onSayimNotuChanged(it) },
                    label = { RecordText("Sayım Notu") },
                    placeholder = { RecordText("") },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
            }

            // 8. Zimmet - Tam genişlik
            RecordField(
                value = formState.zimmet,
                onValueChange = { viewModel.onZimmetChanged(it) },
                label = { RecordText("Zimmet") },
                placeholder = { RecordText("") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            // Resim Çekme ve Önizleme Alanı
            ImageCaptureSection(
                imagePath = formState.tempImagePath.ifBlank { formState.resimDosyaYolu },
                onTakePhoto = {
                    if (cameraPermissionState.status.isGranted) {
                        showCamera = true
                    } else {
                        cameraPermissionState.launchPermissionRequest()
                    }
                },
                onDeleteImage = { viewModel.deleteImage() },
                onIdentifyDevice = {
                    if (cameraPermissionState.status.isGranted) {
                        showAiCamera = true
                    } else {
                        cameraPermissionState.launchPermissionRequest()
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )

            // Kamera göster - Tam ekran Dialog
            if (showCamera) {
                Dialog(
                    onDismissRequest = { showCamera = false },
                    properties = DialogProperties(
                        dismissOnBackPress = true,
                        dismissOnClickOutside = false,
                        usePlatformDefaultWidth = false
                    )
                ) {
                    androidx.compose.foundation.layout.Box(
                        modifier = Modifier.fillMaxSize()
                    ) {
                        com.dosayim.app.ui.camera.CameraCapture(
                            onImageCaptured = { uri, _ ->
                                viewModel.onPhotoCaptured(uri.path ?: "")
                                showCamera = false
                            },
                            onError = { _ ->
                                scope.launch { snackbarHostState.showSnackbar("KAMERA AÇILAMADI") }
                                showCamera = false
                            },
                            onClose = { showCamera = false }
                        )
                    }
                }
            }

            // AI Cihaz Tanımlama kamerası - yüksek çözünürlüklü, ayrı geçici foto
            if (showAiCamera) {
                Dialog(
                    onDismissRequest = { showAiCamera = false },
                    properties = DialogProperties(
                        dismissOnBackPress = true,
                        dismissOnClickOutside = false,
                        usePlatformDefaultWidth = false
                    )
                ) {
                    androidx.compose.foundation.layout.Box(
                        modifier = Modifier.fillMaxSize()
                    ) {
                        com.dosayim.app.ui.camera.CameraCapture(
                            onImageCaptured = { uri, _ ->
                                showAiCamera = false
                                viewModel.identifyDevice(uri.path ?: "")
                            },
                            onError = { showAiCamera = false },
                            onClose = { showAiCamera = false },
                            highResolution = true,
                            captureButtonText = "Cihazı veya marka/model etiketini net çekin"
                        )
                    }
                }
            }

            // AI: "Cihaz analiz ediliyor..." göstergesi
            if (aiState.isAnalyzing) {
                AlertDialog(
                    onDismissRequest = { },
                    icon = {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    },
                    title = { RecordText(aiState.progressMessage) },
                    text = {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(28.dp))
                            Spacer(Modifier.height(8.dp))
                            RecordText(
                                text = if (aiState.progressMessage.startsWith("Sunucu yoğun")) {
                                    "Geçici sunucu yoğunluğu algılandı. İşlem arka planda tekrar ediliyor."
                                } else {
                                    "Görsel Gemini ile analiz ediliyor."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    confirmButton = { }
                )
            }

            // AI: Tespit sonucu / onay penceresi
            aiState.result?.let { info ->
                val hasFilled = formState.kategori.isNotBlank() || formState.urunAdi.isNotBlank() ||
                    formState.marka.isNotBlank() || formState.model.isNotBlank()
                AlertDialog(
                    onDismissRequest = { viewModel.clearAiState() },
                    icon = {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    },
                    title = { RecordText("Tespit Edilen Cihaz") },
                    text = {
                        Column {
                            AiResultRow("Kategori", info.kategori)
                            AiResultRow("Ürün Adı", info.urunAdi)
                            AiResultRow("Marka", info.marka)
                            AiResultRow("Model", info.model)
                            if (info.guvenSkoru.isNotBlank()) {
                                Spacer(Modifier.height(6.dp))
                                RecordText(
                                    text = "Güven: ${info.guvenSkoru}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (hasFilled) {
                                Spacer(Modifier.height(8.dp))
                                RecordText(
                                    text = "Bazı alanlar zaten dolu. Üzerine yazabilir veya yalnızca boş alanları doldurabilirsiniz.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = { viewModel.applyRecognition(overwrite = true) }) {
                            RecordText("Üzerine Yaz")
                        }
                    },
                    dismissButton = {
                        Row {
                            if (hasFilled) {
                                TextButton(onClick = { viewModel.applyRecognition(overwrite = false) }) {
                                    RecordText("Boş Alanları Doldur")
                                }
                            }
                            TextButton(onClick = { viewModel.clearAiState() }) {
                                RecordText("İptal")
                            }
                        }
                    }
                )
            }

            // AI: Hata / uyarı mesajı
            aiState.message?.let { msg ->
                AlertDialog(
                    onDismissRequest = { viewModel.clearAiState() },
                    icon = {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error
                        )
                    },
                    title = { RecordText("Cihaz Tanımlama") },
                    text = { RecordText(msg) },
                    confirmButton = {
                        TextButton(onClick = { viewModel.clearAiState() }) { RecordText("Tamam") }
                    }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

/**
 * Resim çekme ve önizleme bileşeni
 */
@Composable
fun AiResultRow(label: String, value: String) {
    Row(modifier = Modifier.padding(vertical = 2.dp)) {
        RecordText(
            text = "$label: ",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold
        )
        RecordText(
            text = value.ifBlank { "—" },
            style = MaterialTheme.typography.bodyMedium,
            color = if (value.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant
            else MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun ImageCaptureSection(
    imagePath: String,
    onTakePhoto: () -> Unit,
    onDeleteImage: () -> Unit,
    onIdentifyDevice: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var showFullScreen by remember { mutableStateOf(false) }

    // Resim alanı
    Box(
        modifier = modifier
            .height(200.dp)
            .clickable {
                if (imagePath.isNotEmpty()) {
                    showFullScreen = true
                }
            },
        contentAlignment = Alignment.Center
    ) {
        if (imagePath.isNotEmpty()) {
            // Resim varsa göster
            val bitmap = remember(imagePath) {
                ImageUtils.loadBitmapFromFile(imagePath)
            }

            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = "Ürün Resmi",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit
                )
            } else {
                // Resim yüklenemedi
                Icon(
                    imageVector = Icons.Default.Image,
                    contentDescription = null,
                    modifier = Modifier.size(40.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            // Resim yok
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Camera,
                    contentDescription = null,
                    modifier = Modifier.size(48.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                RecordText(
                    text = "Resim Ekle",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Butonlar - Sağ alt köşe
        Row(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Resim çek/değiştir butonu
            Button(
                onClick = onTakePhoto,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Camera,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                RecordText(text = if (imagePath.isEmpty()) "Çek" else "Değiştir")
            }

            // Cihazı Tanımla (AI) butonu - ayrı yüksek çözünürlüklü foto çeker
            Button(
                onClick = onIdentifyDevice,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondary
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = "Cihazı Tanımla",
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                RecordText(text = "Tanımla")
            }

            if (imagePath.isNotEmpty()) {
                // Resim sil butonu
                Button(
                    onClick = onDeleteImage,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }

    // Tam ekran resim görüntüleyici
    if (showFullScreen && imagePath.isNotEmpty()) {
        FullScreenImageViewer(
            imagePath = imagePath,
            onDismiss = { showFullScreen = false }
        )
    }
}

@Composable
fun FullScreenImageViewer(
    imagePath: String,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            var scale by remember { mutableStateOf(1f) }
            var offsetX by remember { mutableStateOf(0f) }
            var offsetY by remember { mutableStateOf(0f) }

            val bitmap = remember(imagePath) {
                ImageUtils.loadBitmapFromFile(imagePath)
            }

            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = "Tam Ekran Resim",
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                scale = maxOf(1f, minOf(scale * zoom, 5f))
                                val maxX = (size.width * (scale - 1)) / 2
                                val maxY = (size.height * (scale - 1)) / 2
                                offsetX = maxOf(-maxX, minOf(maxX, offsetX + pan.x))
                                offsetY = maxOf(-maxY, minOf(maxY, offsetY + pan.y))
                            }
                        }
                        .graphicsLayer(
                            scaleX = scale,
                            scaleY = scale,
                            translationX = offsetX,
                            translationY = offsetY
                        ),
                    contentScale = ContentScale.Fit
                )
            }

            // Kapat butonu
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp)
                    .background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(50))
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Kapat",
                    tint = Color.White
                )
            }
        }
    }
}
