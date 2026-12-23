package com.dosayim.app.ui.screens

import com.dosayim.app.ui.components.RecordField
import com.dosayim.app.ui.components.RecordText
import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Divider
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
import com.dosayim.app.data.entity.matches
import com.dosayim.app.data.repository.CustomerDataRepository
import com.dosayim.app.ui.viewmodel.CustomerDataViewModel
import com.dosayim.app.ui.viewmodel.CustomerDataViewModelFactory

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerDataScreen(
    customerDataRepository: CustomerDataRepository,
    onCreateFromCustomer: (Int) -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val viewModel: CustomerDataViewModel = viewModel(
        factory = CustomerDataViewModelFactory(customerDataRepository, context)
    )
    val state by viewModel.state.collectAsState()

    var query by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") }
    val results = remember(state.items, query) { state.items.filter { it.matches(query) } }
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
            RecordText("${results.size} KAYIT", Modifier.padding(start = 16.dp, top = 10.dp),
                style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            when {
                results.isEmpty() && state.items.isNotEmpty() -> RecordText("EŞLEŞME YOK", Modifier.padding(20.dp))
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
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 92.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(results, key = { it.id }) { item ->
                            CustomerCard(
                                item = item,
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
private fun CustomerCard(
    item: CustomerDataEntity,
    onCreate: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = colors.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, colors.outlineVariant)
    ) {
        Column(Modifier.clickable(onClickLabel = "KAYIT EKLE FORMUNU AÇ", onClick = onCreate)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(shape = RoundedCornerShape(9.dp), color = colors.primaryContainer,
                        modifier = Modifier.weight(1f, fill = false)) {
                        Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Pin, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            RecordText(item.barkod.ifBlank { item.seriNo.ifBlank { "PLAKA YOK" } },
                                fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    RecordText("${item.adet} ADET", style = MaterialTheme.typography.labelMedium,
                        color = colors.onSurfaceVariant)
                }
                RecordText(item.urunAdi.ifBlank { "ÜRÜN ADI YOK" },
                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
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
            Divider(color = colors.outlineVariant)
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.PostAdd, null, Modifier.size(22.dp), tint = colors.primary)
                RecordText("KAYIT EKLE", Modifier.weight(1f).padding(start = 8.dp),
                    color = colors.primary, style = MaterialTheme.typography.labelLarge)
                IconButton(onClick = onEdit) { Icon(Icons.Rounded.Edit, "MÜŞTERİ KAYDINI DÜZENLE") }
                IconButton(onClick = onDelete) { Icon(Icons.Rounded.DeleteOutline, "MÜŞTERİ KAYDINI SİL", tint = colors.error) }
            }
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
