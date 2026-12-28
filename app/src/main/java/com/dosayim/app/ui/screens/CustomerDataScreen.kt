package com.dosayim.app.ui.screens

import com.dosayim.app.ui.components.RecordField
import com.dosayim.app.ui.components.RecordText
import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import com.dosayim.app.ui.components.RecordActions
import androidx.compose.material.icons.rounded.*
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.dosayim.app.data.entity.CustomerDataEntity
import com.dosayim.app.data.entity.CountFilter
import com.dosayim.app.data.entity.CustomerResults
import com.dosayim.app.data.entity.plate
import com.dosayim.app.data.repository.ItemRepository
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.key
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import com.dosayim.app.data.repository.CustomerDataRepository
import com.dosayim.app.ui.viewmodel.CustomerDataViewModel
import com.dosayim.app.ui.viewmodel.CustomerDataViewModelFactory

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerDataScreen(
    customerDataRepository: CustomerDataRepository,
    itemRepository: ItemRepository,
    onCreateFromCustomer: (Int) -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val viewModel: CustomerDataViewModel = viewModel(
        factory = CustomerDataViewModelFactory(customerDataRepository, itemRepository, context.applicationContext)
    )
    val state by viewModel.state.collectAsState()

    val focus = LocalFocusManager.current
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf(CountFilter.ALL) }
    val counts = remember(state.items, query) { CustomerResults(state.items, query) }
    val results = counts[filter]
    var showForm by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<CustomerDataEntity?>(null) }
    var itemToDelete by remember { mutableStateOf<CustomerDataEntity?>(null) }
    var showDeleteAll by remember { mutableStateOf(false) }

    // Excel Aktar (içe aktarma)
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { viewModel.importFromExcel(it) }
    }

    fun startShare(intent: Intent) {
        try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        } catch (_: Exception) {
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { RecordText("MÜŞTERİ KAYITLARI", style = MaterialTheme.typography.titleSmall) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Rounded.ArrowBack, contentDescription = "GERİ")
                    }
                },
                actions = {
                    // Excel Aktar (içe aktarma)
                    IconButton(onClick = {
                        importLauncher.launch(
                            arrayOf("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                "application/vnd.ms-excel", "text/csv", "text/comma-separated-values", "text/plain")
                        )
                    }) {
                        Icon(Icons.Rounded.FileDownload, contentDescription = "EXCEL VEYA CSV İÇE AKTAR")
                    }
                    // Excel'e Al (dışa aktarma)
                    IconButton(onClick = { viewModel.exportToExcel { startShare(it) } }) {
                        Icon(Icons.Rounded.FileUpload, contentDescription = "Excel'e Al (Dışa)")
                    }
                    // Tümünü Sil
                    IconButton(
                        onClick = { showDeleteAll = true },
                        enabled = state.items.isNotEmpty()
                    ) {
                        Icon(
                            Icons.Rounded.DeleteSweep,
                            contentDescription = "Tümünü Sil",
                            tint = if (state.items.isNotEmpty()) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = {
                editing = null
                showForm = true
            }) {
                Icon(Icons.Rounded.Add, contentDescription = "Yeni Kayıt")
            }
        }
    ) { padding ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            RecordField(value = query, onValueChange = { query = it },
                label = { RecordText("PLAKA, CARİ KOD VEYA ÜRÜN") },
                trailingIcon = {
                    if (query.isEmpty()) Icon(Icons.Rounded.Search, null)
                    else IconButton(onClick = { query = "" }) { Icon(Icons.Rounded.Close, "ARAMAYI TEMİZLE") }
                },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp))
            if (!state.isLoading && state.items.isNotEmpty()) {
                CountFilters(counts, filter) {
                    focus.clearFocus()
                    filter = it
                }
            }
            when {
                results.isEmpty() && state.items.isNotEmpty() -> RecordText(
                    when {
                        query.isNotBlank() -> "ARAMA VE FİLTREYLE EŞLEŞEN KAYIT YOK"
                        filter == CountFilter.PENDING -> "TÜM PLAKALAR SAYILDI"
                        else -> "HENÜZ SAYILAN KAYIT YOK"
                    }, Modifier.padding(20.dp), style = MaterialTheme.typography.bodyMedium)
                state.isLoading -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
                }
                state.items.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            Icons.Rounded.Inventory2,
                            contentDescription = null,
                            modifier = Modifier.size(64.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(12.dp))
                        RecordText(
                            "ÜSTTEKİ İNDİRME SİMGESİYLE EXCEL VEYA CSV YÜKLEYİN.\nYENİ KAYIT İÇİN + DÜĞMESİNE DOKUNUN.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                else -> key(query, filter) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 92.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(results, key = { it.customer.id }) { row ->
                            val item = row.customer
                            CustomerCard(
                                item = item,
                                counted = row.counted,
                                onCreate = { onCreateFromCustomer(item.id) },
                                onEdit = {
                                    editing = item
                                    showForm = true
                                },
                                onDelete = { itemToDelete = item }
                            )
                        }
                    }
                }
            }
        }
    }

    // Ekleme / Düzenleme formu
    if (showForm) {
        CustomerFormDialog(
            existing = editing,
            onDismiss = {
                showForm = false
                editing = null
            },
            onSave = { entity ->
                if (editing != null) {
                    viewModel.updateCustomer(entity.copy(id = editing!!.id))
                } else {
                    viewModel.addCustomer(entity)
                }
                showForm = false
                editing = null
            }
        )
    }

    // Tekli silme onayı
    itemToDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { itemToDelete = null },
            icon = { Icon(Icons.Rounded.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            title = { RecordText("Kaydı Sil") },
            text = { RecordText("\"${item.urunAdi}\" (${item.barkod}) kaydını silmek istediğinize emin misiniz?") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteCustomer(item)
                    itemToDelete = null
                }) { RecordText("Sil") }
            },
            dismissButton = {
                TextButton(onClick = { itemToDelete = null }) { RecordText("İptal") }
            }
        )
    }

    // Tümünü sil onayı
    if (showDeleteAll) {
        AlertDialog(
            onDismissRequest = { showDeleteAll = false },
            icon = { Icon(Icons.Rounded.DeleteSweep, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            title = { RecordText("Tümünü Sil") },
            text = { RecordText("Tüm müşteri verileri kalıcı olarak silinecek. Emin misiniz?") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteAll()
                    showDeleteAll = false
                }) { RecordText("Tümünü Sil") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAll = false }) { RecordText("İptal") }
            }
        )
    }

    // İşlem ilerlemesi
    if (state.isBusy) {
        AlertDialog(
            onDismissRequest = { },
            title = { RecordText("İşleniyor...") },
            text = {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            },
            confirmButton = { }
        )
    }

    // Sonuç / bilgi mesajı
    state.message?.let { message ->
        AlertDialog(
            onDismissRequest = { viewModel.clearMessage() },
            icon = {
                Icon(
                    imageVector = if (state.isError) Icons.Rounded.Error else Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = if (state.isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                )
            },
            title = { RecordText(if (state.isError) "Hata" else "İşlem Tamamlandı") },
            text = { RecordText(message) },
            confirmButton = {
                TextButton(onClick = { viewModel.clearMessage() }) { RecordText("Tamam") }
            }
        )
    }
}

@Composable
private fun countColor(filter: CountFilter): Color {
    val colors = MaterialTheme.colorScheme
    val dark = colors.surface.luminance() < 0.5f
    return when (filter) {
        CountFilter.ALL -> colors.secondary
        CountFilter.COUNTED -> if (dark) Color(0xFF83E6A4) else Color(0xFF12683C)
        CountFilter.PENDING -> if (dark) Color(0xFFFFA59F) else Color(0xFFAA2630)
    }
}

@Composable
private fun CountFilters(counts: CustomerResults, filter: CountFilter, onSelect: (CountFilter) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().selectableGroup().padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        CountFilter.values().forEach { option ->
            val active = option == filter
            val accent = countColor(option)
            Surface(
                modifier = Modifier.weight(1f), shape = MaterialTheme.shapes.medium,
                color = if (active) accent else accent.copy(alpha = 0.075f).compositeOver(colors.surface),
                contentColor = if (active) {
                    if (accent.luminance() < 0.35f) Color.White else Color(0xFF10212B)
                } else accent,
                border = BorderStroke(1.dp, accent.copy(alpha = if (active) 1f else 0.32f))
            ) {
                Column(Modifier.fillMaxWidth().selectable(active, role = Role.Tab, onClick = { onSelect(option) })
                    .heightIn(min = 60.dp).padding(horizontal = 2.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    RecordText(counts[option].size.toString(), style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold)
                    RecordText(option.title, style = MaterialTheme.typography.labelSmall,
                        textAlign = TextAlign.Center, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun CustomerCard(
    item: CustomerDataEntity,
    counted: Boolean,
    onCreate: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val status = if (counted) CountFilter.COUNTED else CountFilter.PENDING
    val accent = countColor(status)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = accent.copy(alpha = 0.055f).compositeOver(colors.surface),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
    ) {
        Column(Modifier.clickable(onClickLabel = "KAYIT EKLE FORMUNU AÇ", onClick = onCreate)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RecordText(item.plate.ifBlank { "PLAKA YOK" }, Modifier.weight(1f).padding(end = 8.dp),
                        color = accent, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                    Surface(shape = RoundedCornerShape(10.dp), contentColor = accent,
                        color = accent.copy(alpha = 0.12f).compositeOver(colors.surface)) {
                        Row(Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Icon(if (counted) Icons.Rounded.CheckCircle else Icons.Rounded.Cancel,
                                null, Modifier.size(17.dp))
                            Spacer(Modifier.width(5.dp))
                            RecordText(status.title, fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RecordText(item.urunAdi.ifBlank { "ÜRÜN ADI YOK" }, Modifier.weight(1f).padding(end = 8.dp),
                        style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    RecordText("${item.adet} ADET", style = MaterialTheme.typography.labelMedium,
                        color = colors.onSurfaceVariant)
                }
                val details = listOf(item.kategori, item.marka, item.model).filter { it.isNotBlank() }
                if (details.isNotEmpty()) RecordText(details.joinToString(" • "),
                    style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                val fields = listOf("CARİ KOD" to item.cariKod, "SERİ NO" to item.seriNo,
                    "LOKASYON" to item.lokasyonNo, "ZİMMET" to item.zimmet)
                fields.forEach { (label, value) ->
                    if (value.isNotBlank()) Row {
                        RecordText(label, Modifier.width(88.dp), style = MaterialTheme.typography.labelMedium,
                            color = colors.onSurfaceVariant)
                        RecordText(value, Modifier.weight(1f), style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            RecordActions(create = true, onOpen = onCreate, onEdit = onEdit, onDelete = onDelete)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CustomerFormDialog(
    existing: CustomerDataEntity?,
    onDismiss: () -> Unit,
    onSave: (CustomerDataEntity) -> Unit
) {
    var cariKod by remember { mutableStateOf(existing?.cariKod.orEmpty()) }
    var kategori by remember { mutableStateOf(existing?.kategori ?: "") }
    var urunAdi by remember { mutableStateOf(existing?.urunAdi ?: "") }
    var marka by remember { mutableStateOf(existing?.marka ?: "") }
    var model by remember { mutableStateOf(existing?.model ?: "") }
    var seriNo by remember { mutableStateOf(existing?.seriNo ?: "") }
    var barkod by remember { mutableStateOf(existing?.barkod ?: "") }
    var adet by remember { mutableStateOf((existing?.adet ?: 1).toString()) }
    var lokasyonNo by remember { mutableStateOf(existing?.lokasyonNo ?: "") }
    var zimmet by remember { mutableStateOf(existing?.zimmet ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { RecordText(if (existing == null) "Yeni Müşteri Kaydı" else "Kaydı Düzenle") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RecordField(
                    value = cariKod, onValueChange = { cariKod = it },
                    label = { RecordText("CARİ KOD") }, modifier = Modifier.fillMaxWidth()
                )
                RecordField(
                    value = kategori, onValueChange = { kategori = it },
                    label = { RecordText("Kategori") }, singleLine = true, modifier = Modifier.fillMaxWidth()
                )
                RecordField(
                    value = urunAdi, onValueChange = { urunAdi = it },
                    label = { RecordText("Ürün Adı") }, singleLine = true, modifier = Modifier.fillMaxWidth()
                )
                RecordField(
                    value = marka, onValueChange = { marka = it },
                    label = { RecordText("Marka") }, singleLine = true, modifier = Modifier.fillMaxWidth()
                )
                RecordField(
                    value = model, onValueChange = { model = it },
                    label = { RecordText("Model") }, singleLine = true, modifier = Modifier.fillMaxWidth()
                )
                RecordField(
                    value = seriNo, onValueChange = { seriNo = it },
                    label = { RecordText("Seri No") }, singleLine = true, modifier = Modifier.fillMaxWidth()
                )
                RecordField(
                    value = barkod, onValueChange = { barkod = it },
                    plateInput = true, label = { RecordText("PLAKA / BARKOD") }, singleLine = true, modifier = Modifier.fillMaxWidth()
                )
                RecordField(
                    value = adet,
                    onValueChange = { v -> if (v.isEmpty() || v.all { it.isDigit() }) adet = v },
                    label = { RecordText("Adet") }, singleLine = true, modifier = Modifier.fillMaxWidth()
                )
                RecordField(
                    value = lokasyonNo, onValueChange = { lokasyonNo = it },
                    label = { RecordText("Lokasyon No") }, singleLine = true, modifier = Modifier.fillMaxWidth()
                )
                RecordField(
                    value = zimmet, onValueChange = { zimmet = it },
                    label = { RecordText("Zimmet") }, singleLine = true, modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSave(
                        CustomerDataEntity(
                            cariKod = cariKod.trim(),
                            kategori = kategori.trim(),
                            urunAdi = urunAdi.trim(),
                            marka = marka.trim(),
                            model = model.trim(),
                            seriNo = seriNo.trim(),
                            barkod = barkod.trim(),
                            adet = adet.toIntOrNull()?.takeIf { it > 0 } ?: 1,
                            lokasyonNo = lokasyonNo.trim(),
                            zimmet = zimmet.trim()
                        )
                    )
                },
                enabled = urunAdi.isNotBlank() || barkod.isNotBlank() || cariKod.isNotBlank() || seriNo.isNotBlank()
            ) { RecordText("Kaydet") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { RecordText("İptal") }
        }
    )
}
