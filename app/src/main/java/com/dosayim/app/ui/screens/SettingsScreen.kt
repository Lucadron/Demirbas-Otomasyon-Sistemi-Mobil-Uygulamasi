package com.dosayim.app.ui.screens

import com.dosayim.app.ui.components.RecordText
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.dosayim.app.R
import com.dosayim.app.data.database.AppDatabase
import com.dosayim.app.data.local.SecureSettingsStore
import com.dosayim.app.data.repository.ItemRepository
import com.dosayim.app.ui.viewmodel.SettingsViewModel
import com.dosayim.app.ui.viewmodel.SettingsViewModelFactory

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit,
    onNavigateToKategoriler: () -> Unit,
    onNavigateToLokasyonlar: () -> Unit,
    onExportData: () -> Unit,
    onImportData: () -> Unit,
    onDownloadTemplate: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val database = AppDatabase.getDatabase(context)
    val itemRepository = ItemRepository(database.itemDao())
    val viewModel: SettingsViewModel = viewModel(
        factory = SettingsViewModelFactory(itemRepository, context)
    )

    val state by viewModel.state.collectAsState()

    // Tüm kayıtları silme onay dialog durumu
    var showDeleteAllDialog by remember { mutableStateOf(false) }
    var deleteAllConfirmed by remember { mutableStateOf(false) }

    // Tüm Kayıtları Sil onay dialog'u
    if (showDeleteAllDialog) {
        AlertDialog(
            onDismissRequest = {
                showDeleteAllDialog = false
                deleteAllConfirmed = false
            },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.Warning,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = { RecordText("Tüm Kayıtları Sil") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    RecordText(
                        "DİKKAT! Veritabanındaki ${state.totalRecords} kaydın tamamı kalıcı " +
                            "olarak silinecek. Bu işlem geri alınamaz!"
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Checkbox(
                            checked = deleteAllConfirmed,
                            onCheckedChange = { deleteAllConfirmed = it }
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        RecordText(
                            text = "Evet, tüm kayıtları silmek istiyorum",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteAllRecords()
                        showDeleteAllDialog = false
                        deleteAllConfirmed = false
                    },
                    enabled = deleteAllConfirmed && state.totalRecords > 0,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    RecordText("Tümünü Sil")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showDeleteAllDialog = false
                    deleteAllConfirmed = false
                }) {
                    RecordText("İptal")
                }
            }
        )
    }

    // File picker launcher
    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let {
            viewModel.importFromExcel(it)
        }
    }

    // Import result dialog
    if (state.importMessage != null) {
        AlertDialog(
            onDismissRequest = { viewModel.clearImportMessage() },
            icon = {
                Icon(
                    imageVector = if (state.importSuccess) Icons.Rounded.CheckCircle else Icons.Rounded.Error,
                    contentDescription = null,
                    modifier = Modifier.size(32.dp),
                    tint = if (state.importSuccess) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                )
            },
            title = {
                RecordText(
                    text = if (state.importSuccess) "İçe Aktarma Başarılı" else "İçe Aktarma Hatası",
                    style = MaterialTheme.typography.headlineSmall
                )
            },
            text = {
                RecordText(
                    text = state.importMessage ?: "",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(onClick = { viewModel.clearImportMessage() }) {
                    RecordText("Tamam")
                }
            }
        )
    }

    // Loading indicator
    if (state.isImporting) {
        AlertDialog(
            onDismissRequest = { },
            title = { RecordText("Excel Okunuyor...") },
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
    Scaffold(
        topBar = {
            TopAppBar(
                title = { RecordText(stringResource(R.string.settings)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.Rounded.Home,
                            contentDescription = "Ana Sayfa"
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // ---- Yapay Zeka (Gemini) Ayarları ----
            GeminiSettingsCard(context = context)

            RecordText(
                text = "Veri Yönetimi",
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            // Kategorileri Yönet Kartı
            Card(
                onClick = onNavigateToKategoriler,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Category,
                        contentDescription = null,
                        modifier = Modifier.size(48.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        RecordText(
                            text = "Kategorileri Yönet",
                            style = MaterialTheme.typography.titleLarge
                        )
                        RecordText(
                            text = "Ürün kategorilerini ekle, düzenle, sil",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null
                    )
                }
            }

            // Lokasyonları Yönet Kartı
            Card(
                onClick = onNavigateToLokasyonlar,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = null,
                        modifier = Modifier.size(48.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        RecordText(
                            text = "Lokasyonları Yönet",
                            style = MaterialTheme.typography.titleLarge
                        )
                        RecordText(
                            text = "Depo lokasyonlarını ekle, düzenle, sil",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            RecordText(
                text = "Veri Aktarımı",
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.padding(vertical = 8.dp)
            )

            // Verileri Dışa Aktar Kartı
            Card(
                onClick = onExportData,
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = null,
                        modifier = Modifier.size(48.dp),
                        tint = MaterialTheme.colorScheme.secondary
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        RecordText(
                            text = "Verileri Dışa Aktar ve Paylaş",
                            style = MaterialTheme.typography.titleLarge
                        )
                        RecordText(
                            text = "Excel dosyası oluştur ve WhatsApp ile paylaş",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null
                    )
                }
            }

            // Excel'den İçe Aktar Kartı
            Card(
                onClick = {
                    filePickerLauncher.launch("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
                },
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Upload,
                        contentDescription = null,
                        modifier = Modifier.size(48.dp),
                        tint = MaterialTheme.colorScheme.tertiary
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        RecordText(
                            text = "Excel'den İçe Aktar",
                            style = MaterialTheme.typography.titleLarge
                        )
                        RecordText(
                            text = "Cep telefonundan Excel dosyası seçip demirbaşları içe aktarın",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null
                    )
                }
            }

            // Şablon İndir Kartı
            Card(
                onClick = onDownloadTemplate,
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = null,
                        modifier = Modifier.size(48.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        RecordText(
                            text = "Excel Şablonu İndir",
                            style = MaterialTheme.typography.titleLarge
                        )
                        RecordText(
                            text = "Örnek Excel şablonunu indirin ve doldurun",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            RecordText(
                text = "Tehlikeli Bölge",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(vertical = 8.dp)
            )

            // Tüm Kayıtları Sil Kartı
            Card(
                onClick = { showDeleteAllDialog = true },
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteForever,
                        contentDescription = null,
                        modifier = Modifier.size(48.dp),
                        tint = MaterialTheme.colorScheme.error
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        RecordText(
                            text = "Tüm Kayıtları Sil",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        RecordText(
                            text = "Veritabanındaki tüm demirbaş kayıtlarını (${state.totalRecords}) kalıcı olarak siler",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
        }
    }
}

/**
 * Yapay Zeka (Gemini) ayarları: API anahtarı ve model.
 * Anahtar EncryptedSharedPreferences'ta şifreli saklanır; kaynak koda yazılmaz.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GeminiSettingsCard(context: android.content.Context) {
    val secureStore = remember { SecureSettingsStore(context) }
    var apiKeyInput by remember { mutableStateOf(secureStore.geminiApiKey) }
    var modelInput by remember { mutableStateOf(secureStore.geminiModel) }
    var showKey by remember { mutableStateOf(false) }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier.size(32.dp),
                    tint = MaterialTheme.colorScheme.secondary
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    RecordText(
                        text = "Yapay Zeka (Gemini)",
                        style = MaterialTheme.typography.titleLarge
                    )
                    RecordText(
                        text = "Fotoğraftan cihaz tanımlama için API anahtarı",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            OutlinedTextField(
                value = apiKeyInput,
                onValueChange = { apiKeyInput = it },
                label = { RecordText("Gemini API Anahtarı") },
                placeholder = { RecordText("AIza...") },
                singleLine = true,
                visualTransformation = if (showKey) VisualTransformation.None
                else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { showKey = !showKey }) {
                        Icon(
                            imageVector = if (showKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = if (showKey) "Gizle" else "Göster"
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = modelInput,
                onValueChange = { modelInput = it },
                label = { RecordText("Model") },
                placeholder = { RecordText(SecureSettingsStore.DEFAULT_MODEL) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        secureStore.geminiApiKey = apiKeyInput
                        secureStore.geminiModel = modelInput
                        modelInput = secureStore.geminiModel
                        android.widget.Toast.makeText(
                            context,
                            "✅ Gemini ayarları kaydedildi",
                            android.widget.Toast.LENGTH_SHORT
                        ).show()
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    RecordText("Kaydet")
                }
                if (apiKeyInput.isNotBlank()) {
                    OutlinedButton(
                        onClick = {
                            apiKeyInput = ""
                            secureStore.geminiApiKey = ""
                            android.widget.Toast.makeText(
                                context,
                                "Anahtar temizlendi",
                                android.widget.Toast.LENGTH_SHORT
                            ).show()
                        }
                    ) {
                        RecordText("Temizle")
                    }
                }
            }

            RecordText(
                text = "Anahtarınız cihazda şifreli saklanır. Google AI Studio'dan ücretsiz " +
                    "bir anahtar oluşturabilirsiniz.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
