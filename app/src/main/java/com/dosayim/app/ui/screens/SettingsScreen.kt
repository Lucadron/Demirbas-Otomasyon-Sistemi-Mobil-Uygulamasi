package com.dosayim.app.ui.screens

import com.dosayim.app.ui.components.RecordText
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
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
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val database = AppDatabase.getDatabase(context)
    val itemRepository = ItemRepository(database.itemDao())
    val viewModel: SettingsViewModel = viewModel(
        factory = SettingsViewModelFactory(itemRepository, context.applicationContext)
    )

    val state by viewModel.state.collectAsState()

    var showRecognition by remember { mutableStateOf(false) }
    val templateLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
    ) { uri -> uri?.let { viewModel.saveTemplate(it) } }

    if (showRecognition) RecognitionDialog { showRecognition = false }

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
            title = { RecordText("DEMİRBAŞLARI SİL") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    RecordText(
                        "${state.totalRecords} DEMİRBAŞ KAYDI KALICI OLARAK SİLİNECEK. " +
                            "MÜŞTERİLER, KATEGORİLER VE LOKASYONLAR KORUNUR. BU İŞLEM GERİ ALINAMAZ."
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
                            text = "SİLME İŞLEMİNİ ONAYLIYORUM",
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
                    RecordText("KAYITLARI SİL")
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
                title = { RecordText(stringResource(R.string.settings), style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) { Icon(Icons.Rounded.ArrowBack, "GERİ") }
                }
            )
        }
    ) { padding ->
        Column(
            modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            SettingsSection("DEMİRBAŞ TANIMLARI") {
                SettingsAction("KATEGORİLER", "ÜRÜN GRUPLARINI DÜZENLE", Icons.Rounded.Category,
                    onClick = onNavigateToKategoriler)
                SettingsDivider()
                SettingsAction("LOKASYONLAR", "KONUM ADLARINI VE KODLARINI DÜZENLE", Icons.Rounded.LocationOn,
                    onClick = onNavigateToLokasyonlar)
            }
            SettingsSection("DEMİRBAŞ AKTARIMI") {
                SettingsAction("EXCEL’DEN İÇE AKTAR", "XLSX DOSYASINDAN KAYIT EKLE", Icons.Rounded.FileDownload) {
                    filePickerLauncher.launch("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
                }
                SettingsDivider()
                SettingsAction("DIŞA AKTAR VE PAYLAŞ", "KAYITLARI VEYA FOTOĞRAFLARI PAYLAŞ", Icons.Rounded.FileUpload,
                    onClick = onExportData)
                SettingsDivider()
                SettingsAction("EXCEL ŞABLONUNU KAYDET", "BOŞ İÇE AKTARMA DOSYASI", Icons.Rounded.TableChart) {
                    templateLauncher.launch("Demirbas_Sablonu.xlsx")
                }
            }
            SettingsSection("FOTOĞRAF") {
                SettingsAction("CİHAZ TANIMA", "GEMINI API ANAHTARI VE MODELİ", Icons.Rounded.AutoAwesome) {
                    showRecognition = true
                }
            }
            SettingsSection("KAYIT SİLME") {
                SettingsAction("TÜM DEMİRBAŞLARI SİL",
                    if (state.totalRecords == 0) "SİLİNECEK KAYIT YOK"
                    else "${state.totalRecords} KAYIT • GERİ ALINAMAZ",
                    Icons.Rounded.DeleteForever, destructive = true,
                    enabled = state.totalRecords > 0 && !state.isDeletingAll) {
                    deleteAllConfirmed = false
                    showDeleteAllDialog = true
                }
            }
        }
    }
}

@Composable
private fun SettingsSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        RecordText(title, Modifier.padding(start = 4.dp), style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold)
        Surface(shape = MaterialTheme.shapes.large, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
            Column(content = content)
        }
    }
}

@Composable
private fun SettingsDivider() {
    Divider(Modifier.padding(start = 68.dp), color = MaterialTheme.colorScheme.outlineVariant)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsAction(
    title: String, description: String, icon: ImageVector, destructive: Boolean = false,
    enabled: Boolean = true, onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val accent = if (destructive) colors.error else colors.primary
    Surface(onClick = onClick, enabled = enabled, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 13.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = MaterialTheme.shapes.small, color = accent.copy(alpha = 0.10f)) {
                Icon(icon, null, Modifier.padding(10.dp).size(22.dp), tint = accent)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                RecordText(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold,
                    color = if (destructive) colors.error else colors.onSurface)
                RecordText(description, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
            }
            if (enabled) Icon(Icons.Rounded.ChevronRight, null, tint = colors.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RecognitionDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val store = remember { SecureSettingsStore(context.applicationContext) }
    var apiKey by remember { mutableStateOf(store.geminiApiKey) }
    var model by remember { mutableStateOf(store.geminiModel) }
    var visible by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.AutoAwesome, null) },
        title = { RecordText("CİHAZ TANIMA") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                RecordText("CİHAZI TANIMLA SEÇENEĞİ ÇEKTİĞİNİZ FOTOĞRAFI GEMINI’YE GÖNDERİR.",
                    style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    value = apiKey, onValueChange = { apiKey = it }, singleLine = true,
                    label = { RecordText("GEMINI API ANAHTARI") },
                    visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { visible = !visible }) {
                            Icon(if (visible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                if (visible) "ANAHTARI GİZLE" else "ANAHTARI GÖSTER")
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = model, onValueChange = { model = it }, singleLine = true,
                    label = { RecordText("GEMINI MODELİ") },
                    placeholder = { Text(SecureSettingsStore.DEFAULT_MODEL) },
                    modifier = Modifier.fillMaxWidth()
                )
                if (apiKey.isNotBlank()) TextButton(onClick = { apiKey = "" }) {
                    RecordText("ANAHTARI TEMİZLE", color = MaterialTheme.colorScheme.error)
                }
                RecordText("DEĞİŞİKLİKLER KAYDETTİĞİNİZDE UYGULANIR.", style = MaterialTheme.typography.labelSmall)
            }
        },
        confirmButton = {
            Button(onClick = {
                store.geminiApiKey = apiKey
                store.geminiModel = model
                onDismiss()
            }) { RecordText("KAYDET") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { RecordText("İPTAL") } }
    )
}
