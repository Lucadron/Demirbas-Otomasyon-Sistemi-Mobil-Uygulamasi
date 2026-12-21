package com.dosayim.app.ui.screens

import com.dosayim.app.ui.components.RecordField
import com.dosayim.app.ui.components.RecordText
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Camera
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.viewmodel.compose.viewModel
import com.dosayim.app.data.entity.SayimKayitEntity
import com.dosayim.app.data.repository.ItemRepository
import com.dosayim.app.data.repository.SayimRepository
import com.dosayim.app.ui.camera.BarcodeScannerScreen
import com.dosayim.app.ui.camera.CameraCapture
import com.dosayim.app.ui.viewmodel.SayimViewModel
import com.dosayim.app.ui.viewmodel.SayimViewModelFactory
import com.dosayim.app.ui.viewmodel.ScanStatus
import com.dosayim.app.utils.ImageUtils
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SayimScreen(
    sayimRepository: SayimRepository,
    itemRepository: ItemRepository,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val viewModel: SayimViewModel = viewModel(
        factory = SayimViewModelFactory(sayimRepository, itemRepository, context)
    )
    val state by viewModel.state.collectAsState()

    var showForm by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<SayimKayitEntity?>(null) }
    var itemToDelete by remember { mutableStateOf<SayimKayitEntity?>(null) }
    var showDeleteAll by remember { mutableStateOf(false) }
    var showScanner by remember { mutableStateOf(false) }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri -> uri?.let { viewModel.importFromExcel(it) } }

    fun startShare(intent: Intent) {
        try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        } catch (_: Exception) {
        }
    }

    // Kamera barkod okuma ekranı (Yeni Kayıt Formu ile aynı akış)
    if (showScanner) {
        BarcodeScannerScreen(
            onBarcodeDetected = { barcode ->
                showScanner = false
                viewModel.processBarkod(barcode)
            },
            onClose = { showScanner = false }
        )
        return
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { RecordText("Sayım ve Kontrol") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.Home, contentDescription = "Ana Sayfa")
                    }
                },
                actions = {
                    IconButton(onClick = {
                        importLauncher.launch(
                            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                        )
                    }) {
                        Icon(Icons.Default.FileDownload, contentDescription = "Excel Aktar (İçe)")
                    }
                    IconButton(onClick = { viewModel.exportToExcel { startShare(it) } }) {
                        Icon(Icons.Default.FileUpload, contentDescription = "Excel'e Al (Dışa)")
                    }
                    IconButton(
                        onClick = { showDeleteAll = true },
                        enabled = state.items.isNotEmpty()
                    ) {
                        Icon(
                            Icons.Default.DeleteSweep,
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
                Icon(Icons.Default.Add, contentDescription = "Yeni Kayıt")
            }
        }
    ) { padding ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // ---- Üst bölüm: büyük Barkod alanı + kamera butonu ----
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    RecordField(
                        value = state.barkodQuery,
                        onValueChange = { viewModel.onBarkodQueryChanged(it) },
                        label = { RecordText("Barkod") },
                        placeholder = { RecordText("Barkodu okutun veya yazın") },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.headlineSmall,
                        trailingIcon = {
                            IconButton(
                                onClick = {
                                    focusManager.clearFocus()
                                    viewModel.processBarkod(state.barkodQuery)
                                },
                                enabled = state.barkodQuery.isNotBlank()
                            ) {
                                Icon(
                                    Icons.Default.Search,
                                    contentDescription = "Ara",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = {
                                focusManager.clearFocus()
                                viewModel.processBarkod(state.barkodQuery)
                            }
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(Modifier.height(12.dp))

                    Button(
                        onClick = { showScanner = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp)
                    ) {
                        Icon(
                            Icons.Default.QrCodeScanner,
                            contentDescription = null,
                            modifier = Modifier.size(28.dp)
                        )
                        RecordText(
                            "Kamerayla Barkod Okut",
                            modifier = Modifier.padding(start = 10.dp),
                            fontSize = 18.sp
                        )
                    }

                    // Son okutma sonucu
                    state.lastScan?.let { scan ->
                        Spacer(Modifier.height(12.dp))
                        ScanResultCard(scan.kayit, scan.status)
                    }
                }
            }

            // ---- Yeni Kayıt Formu ile aktarım butonları ----
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { viewModel.pullFromYeniKayit() },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    RecordText("Yeni Kayıttan Çek", modifier = Modifier.padding(start = 6.dp))
                }
                Button(
                    onClick = { viewModel.requestTransferToYeniKayit() },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                    RecordText("Yeni Kayıta Aktar", modifier = Modifier.padding(start = 6.dp))
                }
            }

            Spacer(Modifier.height(8.dp))

            // ---- Kayıt listesi ----
            Box(modifier = Modifier.fillMaxSize()) {
                when {
                    state.isLoading -> {
                        CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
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
                                Icons.Default.Inventory2,
                                contentDescription = null,
                                modifier = Modifier.size(64.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(12.dp))
                            RecordText(
                                "Henüz sayım kaydı yok.\nBarkod okutun, \"Yeni Kayıttan Çek\" veya \"Excel Aktar\" kullanın.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    else -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            item {
                                RecordText(
                                    text = "Toplam ${state.items.size} kayıt",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(bottom = 4.dp)
                                )
                            }
                            items(state.items, key = { it.id }) { item ->
                                SayimCard(
                                    item = item,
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
    }

    // Ekleme / Düzenleme formu
    if (showForm) {
        SayimFormDialog(
            existing = editing,
            onDismiss = {
                showForm = false
                editing = null
            },
            onSave = { entity ->
                if (editing != null) {
                    viewModel.updateKayit(entity.copy(id = editing!!.id, kayitTarihi = editing!!.kayitTarihi))
                } else {
                    viewModel.addKayit(entity)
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
            icon = { Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            title = { RecordText("Kaydı Sil") },
            text = { RecordText("\"${item.barkod}\" barkodlu kaydı silmek istediğinize emin misiniz?") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteKayit(item)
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
            icon = { Icon(Icons.Default.DeleteSweep, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            title = { RecordText("Tümünü Sil") },
            text = { RecordText("Tüm sayım kayıtları kalıcı olarak silinecek. Emin misiniz?") },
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

    // Yeni Kayıt Formu'na aktarım: üzerine yazma uyarısı/onayı
    state.transferConfirmExistingCount?.let { existingCount ->
        AlertDialog(
            onDismissRequest = { viewModel.cancelTransfer() },
            icon = { Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            title = { RecordText("Üzerine Yazma Uyarısı") },
            text = {
                RecordText(
                    "Yeni Kayıt Formu'nda halihazırda $existingCount kayıt bulunuyor. " +
                        "Devam ederseniz bu kayıtların tamamı silinip yerine ${state.items.size} sayım kaydı yazılacaktır.\n\n" +
                        "İşleme devam edilsin mi?"
                )
            },
            confirmButton = {
                TextButton(
                    onClick = { viewModel.confirmTransferToYeniKayit() },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { RecordText("Üzerine Yaz") }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.cancelTransfer() }) { RecordText("İptal") }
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
        val isWarning = !state.isError && message.startsWith("⚠")

        AlertDialog(
            onDismissRequest = { viewModel.clearMessage() },
            icon = {
                Icon(
                    imageVector = when {
                        state.isError -> Icons.Default.Error
                        isWarning -> Icons.Default.Warning
                        else -> Icons.Default.CheckCircle
                    },
                    contentDescription = null,
                    tint = when {
                        state.isError -> MaterialTheme.colorScheme.error
                        isWarning -> MaterialTheme.colorScheme.tertiary
                        else -> MaterialTheme.colorScheme.primary
                    }
                )
            },
            title = {
                RecordText(
                    when {
                        state.isError -> "Hata"
                        isWarning -> "Uyarı"
                        else -> "İşlem Tamamlandı"
                    }
                )
            },
            text = { RecordText(message) },
            confirmButton = {
                TextButton(onClick = { viewModel.clearMessage() }) { RecordText("Tamam") }
            }
        )
    }
}

@Composable
private fun ScanResultCard(item: SayimKayitEntity, status: ScanStatus) {
    val isVar = status == ScanStatus.VAR
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (isVar) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.tertiaryContainer
        )
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (isVar) Icons.Default.CheckCircle else Icons.Default.NewReleases,
                    contentDescription = null,
                    tint = if (isVar) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary
                )
                Spacer(Modifier.size(8.dp))
                RecordText(
                    text = if (isVar) "VAR — Bulundu ve işaretlendi" else "YENİ ÜRÜN — Yeni eklendi",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.height(6.dp))
            RecordText("Barkod: ${item.barkod}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            val detay = listOfNotNull(
                item.kategori.takeIf { it.isNotBlank() }?.let { "Kategori: $it" },
                item.urunAdi.takeIf { it.isNotBlank() }?.let { "Ürün: $it" },
                item.marka.takeIf { it.isNotBlank() }?.let { "Marka: $it" },
                item.model.takeIf { it.isNotBlank() }?.let { "Model: $it" },
                item.seriNo.takeIf { it.isNotBlank() }?.let { "Seri No: $it" },
                item.lokasyonBarkodu.takeIf { it.isNotBlank() }?.let { "Lokasyon: $it" },
                item.zimmet.takeIf { it.isNotBlank() }?.let { "Zimmet: $it" }
            )
            if (detay.isNotEmpty()) {
                Spacer(Modifier.height(2.dp))
                detay.forEach {
                    RecordText(it, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun SayimCard(
    item: SayimKayitEntity,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (item.resimDosyaYolu.isNotBlank()) {
                val bitmap = remember(item.resimDosyaYolu) {
                    ImageUtils.loadBitmapFromFile(item.resimDosyaYolu)
                }
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = "Ürün Resmi",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(48.dp)
                            .padding(end = 10.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RecordText(
                        text = item.barkod.ifBlank { "(Barkod yok)" },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (item.sayimNotu.isNotBlank()) {
                        Spacer(Modifier.size(8.dp))
                        SayimNotuBadge(item.sayimNotu)
                    }
                }
                val baslik = item.urunAdi.takeIf { it.isNotBlank() }
                if (baslik != null) {
                    Spacer(Modifier.height(2.dp))
                    RecordText(baslik, style = MaterialTheme.typography.bodyMedium)
                }
                val detay = listOfNotNull(
                    item.kategori.takeIf { it.isNotBlank() },
                    item.marka.takeIf { it.isNotBlank() },
                    item.model.takeIf { it.isNotBlank() },
                    item.lokasyonBarkodu.takeIf { it.isNotBlank() }?.let { "Lok: $it" },
                    item.zimmet.takeIf { it.isNotBlank() }?.let { "Zimmet: $it" }
                ).joinToString(" • ")
                if (detay.isNotBlank()) {
                    RecordText(
                        text = detay,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            IconButton(onClick = onEdit) {
                Icon(Icons.Default.Edit, contentDescription = "Düzenle")
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "Sil", tint = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
private fun SayimNotuBadge(not: String) {
    val isVar = not.trim().equals("Var", ignoreCase = true)
    val isYeni = not.trim().equals("Yeni Ürün", ignoreCase = true)
    val (bg, fg) = when {
        isVar -> MaterialTheme.colorScheme.primary to MaterialTheme.colorScheme.onPrimary
        isYeni -> MaterialTheme.colorScheme.tertiary to MaterialTheme.colorScheme.onTertiary
        else -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Card(colors = CardDefaults.cardColors(containerColor = bg)) {
        RecordText(
            text = not,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalPermissionsApi::class)
@Composable
private fun SayimFormDialog(
    existing: SayimKayitEntity?,
    onDismiss: () -> Unit,
    onSave: (SayimKayitEntity) -> Unit
) {
    val context = LocalContext.current
    val cameraPermissionState = rememberPermissionState(android.Manifest.permission.CAMERA)

    var barkod by remember { mutableStateOf(existing?.barkod ?: "") }
    var kategori by remember { mutableStateOf(existing?.kategori ?: "") }
    var urunAdi by remember { mutableStateOf(existing?.urunAdi ?: "") }
    var marka by remember { mutableStateOf(existing?.marka ?: "") }
    var model by remember { mutableStateOf(existing?.model ?: "") }
    var seriNo by remember { mutableStateOf(existing?.seriNo ?: "") }
    var lokasyonBarkodu by remember { mutableStateOf(existing?.lokasyonBarkodu ?: "") }
    var zimmet by remember { mutableStateOf(existing?.zimmet ?: "") }
    var sayimNotu by remember { mutableStateOf(existing?.sayimNotu ?: "") }
    var resimDosyaYolu by remember { mutableStateOf(existing?.resimDosyaYolu ?: "") }
    var showCamera by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { RecordText(if (existing == null) "Yeni Sayım Kaydı" else "Kaydı Düzenle") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RecordField(
                    value = barkod, onValueChange = { barkod = it },
                    label = { RecordText("Barkod *") }, singleLine = true,
                    isError = barkod.isBlank(), modifier = Modifier.fillMaxWidth()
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
                    value = lokasyonBarkodu, onValueChange = { lokasyonBarkodu = it },
                    label = { RecordText("Lokasyon Barkodu") }, singleLine = true, modifier = Modifier.fillMaxWidth()
                )
                RecordField(
                    value = zimmet, onValueChange = { zimmet = it },
                    label = { RecordText("Zimmet") }, singleLine = true, modifier = Modifier.fillMaxWidth()
                )
                RecordField(
                    value = sayimNotu, onValueChange = { sayimNotu = it },
                    label = { RecordText("Sayım Notu") }, singleLine = true, modifier = Modifier.fillMaxWidth()
                )

                // Resim çekme ve önizleme alanı (Yeni Kayıt ile aynı akış/boyut)
                SayimImageSection(
                    imagePath = resimDosyaYolu,
                    onTakePhoto = {
                        if (cameraPermissionState.status.isGranted) {
                            showCamera = true
                        } else {
                            cameraPermissionState.launchPermissionRequest()
                        }
                    },
                    onDeleteImage = {
                        if (resimDosyaYolu.isNotBlank()) {
                            ImageUtils.deleteImage(resimDosyaYolu)
                        }
                        resimDosyaYolu = ""
                    }
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSave(
                        SayimKayitEntity(
                            barkod = barkod.trim(),
                            kategori = kategori.trim(),
                            urunAdi = urunAdi.trim(),
                            marka = marka.trim(),
                            model = model.trim(),
                            seriNo = seriNo.trim(),
                            lokasyonBarkodu = lokasyonBarkodu.trim(),
                            zimmet = zimmet.trim(),
                            sayimNotu = sayimNotu.trim(),
                            resimDosyaYolu = resimDosyaYolu
                        )
                    )
                },
                enabled = barkod.isNotBlank()
            ) { RecordText("Kaydet") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { RecordText("İptal") }
        }
    )

    // Kamera - tam ekran Dialog (Yeni Kayıt Formu ile aynı CameraCapture bileşeni)
    if (showCamera) {
        Dialog(
            onDismissRequest = { showCamera = false },
            properties = DialogProperties(
                dismissOnBackPress = true,
                dismissOnClickOutside = false,
                usePlatformDefaultWidth = false
            )
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                CameraCapture(
                    onImageCaptured = { uri, _ ->
                        val tempPath = uri.path ?: ""
                        val savedPath = if (barkod.isNotBlank()) {
                            ImageUtils.saveImageWithBarcode(context, tempPath, barkod.trim(), urunAdi.trim())
                        } else {
                            ImageUtils.saveCatalogImage(context, tempPath)
                        }
                        if (savedPath != null) {
                            resimDosyaYolu = savedPath
                        }
                        showCamera = false
                    },
                    onError = { showCamera = false },
                    onClose = { showCamera = false }
                )
            }
        }
    }
}

/**
 * Sayım formu için resim çekme/önizleme bileşeni.
 * Resim, Yeni Kayıt Formu'ndaki ile aynı boyut/sıkıştırma ile (ImageUtils) kaydedilir.
 */
@Composable
private fun SayimImageSection(
    imagePath: String,
    onTakePhoto: () -> Unit,
    onDeleteImage: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(160.dp),
        contentAlignment = Alignment.Center
    ) {
        if (imagePath.isNotEmpty()) {
            val bitmap = remember(imagePath) { ImageUtils.loadBitmapFromFile(imagePath) }
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = "Ürün Resmi",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit
                )
            } else {
                Icon(
                    imageVector = Icons.Default.Image,
                    contentDescription = null,
                    modifier = Modifier.size(40.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Camera,
                    contentDescription = null,
                    modifier = Modifier.size(44.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))
                RecordText(
                    text = "Resim Ekle",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onTakePhoto,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Camera,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(4.dp))
                RecordText(text = if (imagePath.isEmpty()) "Çek" else "Değiştir")
            }
            if (imagePath.isNotEmpty()) {
                Button(
                    onClick = onDeleteImage,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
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
}
