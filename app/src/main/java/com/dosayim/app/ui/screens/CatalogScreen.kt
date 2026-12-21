package com.dosayim.app.ui.screens

import com.dosayim.app.ui.components.RecordField
import com.dosayim.app.ui.components.RecordText
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.dosayim.app.data.entity.CatalogItemEntity
import com.dosayim.app.data.repository.CatalogRepository
import com.dosayim.app.ui.viewmodel.CatalogViewModel
import com.dosayim.app.ui.viewmodel.CatalogViewModelFactory
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import java.io.File

@OptIn(ExperimentalMaterial3Api::class, ExperimentalPermissionsApi::class)
@Composable
fun CatalogScreen(
    catalogRepository: CatalogRepository,
    onNavigateBack: () -> Unit,
    onCatalogSelected: (Int) -> Unit
) {
    val context = LocalContext.current
    val viewModel: CatalogViewModel = viewModel(
        factory = CatalogViewModelFactory(catalogRepository, context)
    )
    val state by viewModel.state.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    var showAddModal by remember { mutableStateOf(false) }
    var itemToDelete by remember { mutableStateOf<CatalogItemEntity?>(null) }
    var itemToCreate by remember { mutableStateOf<CatalogItemEntity?>(null) }

    LaunchedEffect(state.errorMessage, state.successMessage) {
        state.errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessages()
        }
        state.successMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessages()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { RecordText("Katalog ve Numune") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.Home, contentDescription = "Ana Sayfa")
                    }
                },
                actions = {
                    Button(
                        onClick = { showAddModal = true },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        RecordText("Yeni Katalog")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (state.isLoading) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            } else if (state.items.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        Icons.Default.Image,
                        contentDescription = null,
                        modifier = Modifier.size(64.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))
                    RecordText(
                        "Henüz katalog ürünü eklenmedi.\nSağ üstteki \"Yeni Katalog\" ile ekleyebilirsiniz.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(state.items, key = { it.id }) { item ->
                        CatalogCard(
                            item = item,
                            onClick = { itemToCreate = item },
                            onDelete = { itemToDelete = item }
                        )
                    }
                }
            }
        }
    }

    // Yeni katalog ekleme modalı
    if (showAddModal) {
        AddCatalogModal(
            onDismiss = { showAddModal = false },
            onSave = { kategori, urunAdi, marka, model, seriNo, sayimNotu, tempImagePath ->
                viewModel.addCatalogItem(
                    kategori = kategori,
                    urunAdi = urunAdi,
                    marka = marka,
                    model = model,
                    seriNo = seriNo,
                    sayimNotu = sayimNotu,
                    tempImagePath = tempImagePath,
                    onSaved = { showAddModal = false }
                )
            },
            isSaving = state.isSaving
        )
    }

    // Katalogdan yeni kayıt oluşturma onayı
    itemToCreate?.let { catalog ->
        AlertDialog(
            onDismissRequest = { itemToCreate = null },
            icon = { Icon(Icons.Default.Add, contentDescription = null) },
            title = { RecordText("Yeni Kayıt Oluştur") },
            text = {
                RecordText(
                    "\"${catalog.urunAdi}\" numunesinin bilgileri yeni kayıt formuna doldurulacak ve " +
                        "otomatik olarak yeni bir barkod atanacaktır. Devam etmek istiyor musunuz?"
                )
            },
            confirmButton = {
                Button(onClick = {
                    val id = catalog.id
                    itemToCreate = null
                    onCatalogSelected(id)
                }) {
                    RecordText("Evet, Oluştur")
                }
            },
            dismissButton = {
                TextButton(onClick = { itemToCreate = null }) {
                    RecordText("İptal")
                }
            }
        )
    }

    // Silme onayı
    itemToDelete?.let { catalog ->
        AlertDialog(
            onDismissRequest = { itemToDelete = null },
            icon = { Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            title = { RecordText("Katalog Kaydını Sil") },
            text = { RecordText("\"${catalog.urunAdi}\" katalog kaydını silmek istediğinize emin misiniz?") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteCatalogItem(catalog)
                        itemToDelete = null
                    }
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
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CatalogCard(
    item: CatalogItemEntity,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        onClick = onClick,
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
            ) {
                if (item.resimDosyaYolu.isNotBlank() && File(item.resimDosyaYolu).exists()) {
                    AsyncImage(
                        model = File(item.resimDosyaYolu),
                        contentDescription = item.urunAdi,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clickable(enabled = false) {},
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Image,
                            contentDescription = null,
                            modifier = Modifier.size(48.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Silme butonu (sağ üst)
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                ) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = "Sil",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            RecordText(
                text = item.urunAdi,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp)
            )
        }
    }
}

@OptIn(ExperimentalPermissionsApi::class)
@Composable
private fun AddCatalogModal(
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, String, String) -> Unit,
    isSaving: Boolean
) {
    val cameraPermissionState = rememberPermissionState(android.Manifest.permission.CAMERA)

    var kategori by remember { mutableStateOf("") }
    var urunAdi by remember { mutableStateOf("") }
    var marka by remember { mutableStateOf("") }
    var model by remember { mutableStateOf("") }
    var seriNo by remember { mutableStateOf("") }
    var sayimNotu by remember { mutableStateOf("") }
    var tempImagePath by remember { mutableStateOf("") }
    var showCamera by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .padding(vertical = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RecordText(
                        "Yeni Katalog Ekle",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Kapat")
                    }
                }

                Spacer(Modifier.height(12.dp))

                // Fotoğraf çekme alanı
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            if (cameraPermissionState.status.isGranted) {
                                showCamera = true
                            } else {
                                cameraPermissionState.launchPermissionRequest()
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (tempImagePath.isNotBlank() && File(tempImagePath).exists()) {
                        AsyncImage(
                            model = File(tempImagePath),
                            contentDescription = "Ürün Görseli",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                Icons.Default.CameraAlt,
                                contentDescription = null,
                                modifier = Modifier.size(40.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.height(6.dp))
                            RecordText(
                                "Fotoğraf Çek",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                RecordField(
                    value = kategori,
                    onValueChange = { kategori = it },
                    label = { RecordText("Kategori") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                RecordField(
                    value = urunAdi,
                    onValueChange = { urunAdi = it },
                    label = { RecordText("Ürün Adı *") },
                    singleLine = true,
                    isError = urunAdi.isBlank(),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                RecordField(
                    value = marka,
                    onValueChange = { marka = it },
                    label = { RecordText("Marka") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                RecordField(
                    value = model,
                    onValueChange = { model = it },
                    label = { RecordText("Model") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                RecordField(
                    value = seriNo,
                    onValueChange = { seriNo = it },
                    label = { RecordText("Seri Numarası") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                RecordField(
                    value = sayimNotu,
                    onValueChange = { sayimNotu = it },
                    label = { RecordText("Sayım Notu") },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) {
                        RecordText("İptal")
                    }
                    Button(
                        onClick = {
                            onSave(kategori, urunAdi, marka, model, seriNo, sayimNotu, tempImagePath)
                        },
                        enabled = urunAdi.isNotBlank() && !isSaving,
                        modifier = Modifier.weight(1f)
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            RecordText("Kaydet")
                        }
                    }
                }
            }
        }
    }

    // Kamera (tam ekran)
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
                com.dosayim.app.ui.camera.CameraCapture(
                    onImageCaptured = { uri, _ ->
                        tempImagePath = uri.path ?: ""
                        showCamera = false
                    },
                    onError = { showCamera = false },
                    onClose = { showCamera = false }
                )
            }
        }
    }
}
