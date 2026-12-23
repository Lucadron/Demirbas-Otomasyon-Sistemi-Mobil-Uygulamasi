package com.dosayim.app.ui.screens

import com.dosayim.app.ui.components.RecordField
import com.dosayim.app.ui.components.RecordText
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.dosayim.app.ui.viewmodel.ExportViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportScreen(
    viewModel: ExportViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val exportState by viewModel.exportState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    // İzin durumu
    var hasPermission by remember { mutableStateOf(false) }

    // Barkod aralığı seçimi
    var useRange by remember { mutableStateOf(false) }
    var minBarkodText by remember { mutableStateOf("") }
    var maxBarkodText by remember { mutableStateOf("") }

    // Seçili barkod aralığını çözümler.
    // null to null  -> tüm kayıtlar
    // (min to max)   -> belirtilen aralık
    // null (Pair)    -> geçersiz giriş (hata gösterildi, işlem iptal)
    fun resolveBarkodRange(): Pair<Long?, Long?>? {
        if (!useRange) return null to null
        val min = minBarkodText.trim().toLongOrNull()
        val max = maxBarkodText.trim().toLongOrNull()
        if (min == null || max == null) {
            viewModel.setError("Geçerli bir barkod aralığı girin (örn: 1 - 200)")
            return null
        }
        if (min > max) {
            viewModel.setError("Başlangıç barkodu bitişten büyük olamaz")
            return null
        }
        return min to max
    }

    // İzin launcher (Android 13+)
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        hasPermission = permissions.values.all { it }
        if (!hasPermission) {
            viewModel.setError("Depolama izni gerekli")
        }
    }

    // İzin launcher (Android 11+)
    val manageStorageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        hasPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            android.os.Environment.isExternalStorageManager()
        } else {
            true
        }
        if (!hasPermission) {
            viewModel.setError("Tüm dosyalara erişim izni gerekli")
        }
    }

    // Paylaşım için Activity başlatma fonksiyonu
    fun startShareActivity(intent: Intent) {
        try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        } catch (e: Exception) {
            viewModel.setError("Paylaşım başlatılamadı: ${e.message}")
        }
    }

    // İzin kontrolü
    LaunchedEffect(Unit) {
        hasPermission = when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> {
                // Android 11+
                android.os.Environment.isExternalStorageManager()
            }
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> {
                // Android 13+
                ContextCompat.checkSelfPermission(
                    context,
                    android.Manifest.permission.READ_MEDIA_IMAGES
                ) == PackageManager.PERMISSION_GRANTED
            }
            else -> {
                // Android 10 ve altı
                ContextCompat.checkSelfPermission(
                    context,
                    android.Manifest.permission.WRITE_EXTERNAL_STORAGE
                ) == PackageManager.PERMISSION_GRANTED
            }
        }
    }

    // İzin isteme fonksiyonu
    fun requestPermission() {
        when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> {
                // Android 11+ - Tüm dosyalara erişim
                val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
                    data = Uri.parse("package:${context.packageName}")
                }
                manageStorageLauncher.launch(intent)
            }
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> {
                // Android 13+ - Medya izinleri
                permissionLauncher.launch(arrayOf(
                    android.Manifest.permission.READ_MEDIA_IMAGES
                ))
            }
            else -> {
                // Android 10 ve altı
                permissionLauncher.launch(arrayOf(
                    android.Manifest.permission.READ_EXTERNAL_STORAGE,
                    android.Manifest.permission.WRITE_EXTERNAL_STORAGE
                ))
            }
        }
    }

    // Hata/başarı mesajlarını göster
    LaunchedEffect(exportState.errorMessage, exportState.successMessage) {
        exportState.errorMessage?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.clearMessage()
        }
        exportState.successMessage?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.clearMessage()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { RecordText("Verileri Dışa Aktar") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.Rounded.Home,
                            contentDescription = "Ana Sayfa"
                        )
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // İkon ve Başlık
            Icon(
                imageVector = Icons.Rounded.CloudUpload,
                contentDescription = null,
                modifier = Modifier.size(80.dp),
                tint = MaterialTheme.colorScheme.primary
            )

            RecordText(
                text = "Verileri Dışa Aktar",
                style = MaterialTheme.typography.headlineMedium
            )

            RecordText(
                text = "Tüm sayım verilerinizi Excel formatında dışa aktarıp paylaşabilirsiniz.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Loading indicator
            if (exportState.isExporting || exportState.isCompressingImages) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(32.dp)
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        RecordText(
                            text = exportState.exportProgress,
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            // İzin uyarısı
            if (!hasPermission) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Warning,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            RecordText(
                                text = "Depolama İzni Gerekli",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        RecordText(
                            text = "Dosya paylaşımı için depolama erişim izni vermelisiniz.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Button(
                            onClick = { requestPermission() },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            RecordText("İzin Ver")
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            // Barkod Aralığı Seçimi
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.FilterList,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        RecordText(
                            text = "Barkod Aralığı",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !useRange,
                            onClick = { useRange = false },
                            label = { RecordText("Tümü") }
                        )
                        FilterChip(
                            selected = useRange,
                            onClick = { useRange = true },
                            label = { RecordText("Aralık Seç") }
                        )
                    }

                    if (useRange) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            RecordField(
                                value = minBarkodText,
                                onValueChange = { input ->
                                    minBarkodText = input.filter { it.isDigit() }
                                },
                                label = { RecordText("Başlangıç") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                            RecordField(
                                value = maxBarkodText,
                                onValueChange = { input ->
                                    maxBarkodText = input.filter { it.isDigit() }
                                },
                                label = { RecordText("Bitiş") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        RecordText(
                            text = "Örn: 1 - 200 veya 350 - 1000 arasındaki barkodları aktarır",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Excel + Resimler Butonu (Ana Buton)
            Button(
                onClick = {
                    if (!hasPermission) {
                        requestPermission()
                    } else {
                        val range = resolveBarkodRange()
                        if (range != null) {
                            viewModel.exportWithImages(range.first, range.second) { intent ->
                                startShareActivity(intent)
                            }
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp),
                enabled = hasPermission && !exportState.isExporting && !exportState.isCompressingImages
            ) {
                Icon(
                    imageVector = Icons.Rounded.Archive,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                RecordText(
                    text = "Excel + Resimler (ZIP)",
                    style = MaterialTheme.typography.titleMedium
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Sadece Excel Butonu
            OutlinedButton(
                onClick = {
                    if (!hasPermission) {
                        requestPermission()
                    } else {
                        val range = resolveBarkodRange()
                        if (range != null) {
                            viewModel.exportAndShare(range.first, range.second) { intent ->
                                startShareActivity(intent)
                            }
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                enabled = hasPermission && !exportState.isExporting && !exportState.isCompressingImages
            ) {
                Icon(
                    imageVector = Icons.Rounded.Description,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                RecordText(
                    text = "Sadece Excel",
                    style = MaterialTheme.typography.titleSmall
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Sadece Resimler Butonu
            OutlinedButton(
                onClick = {
                    if (!hasPermission) {
                        requestPermission()
                    } else {
                        val range = resolveBarkodRange()
                        if (range != null) {
                            viewModel.exportOnlyImages(range.first, range.second) { intent ->
                                startShareActivity(intent)
                            }
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                enabled = hasPermission && !exportState.isExporting && !exportState.isCompressingImages
            ) {
                Icon(
                    imageVector = Icons.Rounded.Image,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                RecordText(
                    text = "Sadece Resimler (ZIP)",
                    style = MaterialTheme.typography.titleSmall
                )
            }

            // Bilgilendirme kartı
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        RecordText(
                            text = "Bilgi",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }

                    RecordText(
                        text = "• Excel: Seçili barkod aralığındaki kayıtlar (.xlsx)",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    RecordText(
                        text = "• ZIP: Seçili aralıktaki ürün resimleri sıkıştırılmış",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    RecordText(
                        text = "• Dosyalar cihazınızda saklanır",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    RecordText(
                        text = "• WhatsApp, Email, Drive ile paylaşabilirsiniz",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    RecordText(
                        text = "• ZIP'teki resim adları yalnızca barkod no (örn: 1.jpg, 2.jpg)",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Geri / İptal butonu
            OutlinedButton(
                onClick = onNavigateBack,
                enabled = !exportState.isExporting && !exportState.isCompressingImages,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ArrowBack,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                RecordText(
                    text = "Geri Dön",
                    style = MaterialTheme.typography.titleSmall
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
