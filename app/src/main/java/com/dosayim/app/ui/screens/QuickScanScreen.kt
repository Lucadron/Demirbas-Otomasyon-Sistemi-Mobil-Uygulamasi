package com.dosayim.app.ui.screens

import com.dosayim.app.ui.components.RecordText
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.dosayim.app.ui.camera.BarcodeScannerScreen
import com.dosayim.app.ui.viewmodel.QuickScanViewModel

data class ScanResult(
    val barcode: String,
    val found: Boolean,
    val itemName: String? = null,
    val timestamp: Long = System.currentTimeMillis()
)

/**
 * Uyuyakalma Arama Modu Ekranı
 * Sürekli barkod tarar ve veritabanında arar
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickScanScreen(
    viewModel: QuickScanViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showScanner by remember { mutableStateOf(true) }
    var closingAfterScan by remember { mutableStateOf(false) }
    var currentResult by remember { mutableStateOf<ScanResult?>(null) }
    val scanHistory = remember { mutableStateListOf<ScanResult>() }
    val snackbarHostState = remember { SnackbarHostState() }

    // Sonuç bildirimi
    LaunchedEffect(currentResult) {
        currentResult?.let { result ->
            if (result.found) {
                snackbarHostState.showSnackbar(
                    message = "✓ Barkod bulundu: ${result.barcode}" +
                        (result.itemName?.let { " • $it" } ?: "") +
                        " • VAR yazıldı",
                    duration = SnackbarDuration.Short
                )
            } else {
                snackbarHostState.showSnackbar(
                    message = "✗ Barkod bulunamadı: ${result.barcode}",
                    duration = SnackbarDuration.Short
                )
            }

            onNavigateBack()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { RecordText("Uyuyakalma Arama Modu") },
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
        ) {
            // İstatistik kartı
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    StatItem(
                        label = "Toplam",
                        value = scanHistory.size.toString()
                    )
                    StatItem(
                        label = "Bulundu",
                        value = scanHistory.count { it.found }.toString(),
                        color = MaterialTheme.colorScheme.primary
                    )
                    StatItem(
                        label = "Bulunamadı",
                        value = scanHistory.count { !it.found }.toString(),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            // Tarama geçmişi
            if (scanHistory.isNotEmpty()) {
                RecordText(
                    text = "Tarama Geçmişi",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(scanHistory.reversed()) { result ->
                        ScanResultItem(result)
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    RecordText(
                        text = "Barkod taramaya başlamak için\nkamerayı hazırlayın",
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Barkod tarayıcı overlay
        if (showScanner) {
            BarcodeScannerScreen(
                onBarcodeDetected = { barcode ->
                    closingAfterScan = true
                    showScanner = false

                    // Veritabanında ara ve güncelle
                    viewModel.searchAndUpdateItem(barcode) { found, itemName ->
                        val result = ScanResult(
                            barcode = barcode,
                            found = found,
                            itemName = itemName
                        )
                        currentResult = result
                        scanHistory.add(result)
                    }
                },
                onClose = {
                    if (closingAfterScan) {
                        closingAfterScan = false
                    } else {
                        showScanner = false
                        onNavigateBack()
                    }
                }
            )
        }
    }
}

@Composable
private fun StatItem(
    label: String,
    value: String,
    color: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onPrimaryContainer
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        RecordText(
            text = value,
            style = MaterialTheme.typography.headlineMedium,
            color = color
        )
        RecordText(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer
        )
    }
}

@Composable
private fun ScanResultItem(result: ScanResult) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (result.found) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.errorContainer
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (result.found) Icons.Rounded.CheckCircle else Icons.Rounded.Error,
                contentDescription = null,
                tint = if (result.found) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.error
                },
                modifier = Modifier.size(24.dp)
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                RecordText(
                    text = result.barcode,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (result.found) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onErrorContainer
                    }
                )

                if (result.found && result.itemName != null) {
                    RecordText(
                        text = result.itemName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            RecordText(
                text = if (result.found) "VAR" else "YOK",
                style = MaterialTheme.typography.labelLarge,
                color = if (result.found) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.error
                }
            )
        }
    }
}
