package com.dosayim.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun HomeScreen(
    recordCount: Int,
    customerCount: Int,
    onNavigateToScanner: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToQuickScan: () -> Unit,
    onNavigateToBulkManagement: () -> Unit,
    onNavigateToCatalog: () -> Unit,
    onNavigateToCustomerData: () -> Unit,
    onNavigateToSayim: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = RoundedCornerShape(13.dp), color = MaterialTheme.colorScheme.primary) {
                Icon(Icons.Default.Inventory2, null, Modifier.padding(10.dp).size(24.dp))
            }
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text(androidx.compose.ui.res.stringResource(com.dosayim.app.R.string.app_name), fontWeight = FontWeight.Black, fontSize = 24.sp, letterSpacing = 2.sp)
                Text("AYS BİLİŞİM", style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = onNavigateToSettings) { Icon(Icons.Default.Settings, "AYARLAR") }
        }
        Spacer(Modifier.height(2.dp))
        Surface(shape = RoundedCornerShape(24.dp), contentColor = Color.White) {
            Column(Modifier.fillMaxWidth().background(Brush.linearGradient(
                listOf(Color(0xFF112F49), Color(0xFF005F62)))).padding(22.dp)) {
                Text("DEMİRBAŞ OTOMASYON SİSTEMİ", style = MaterialTheme.typography.labelMedium,
                    letterSpacing = 1.sp, color = Color(0xFFB0F3E5))
                Spacer(Modifier.height(18.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text(recordCount.toString(), style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                        Text("DEMİRBAŞ", style = MaterialTheme.typography.labelMedium)
                    }
                    Column(Modifier.weight(1f)) {
                        Text(customerCount.toString(), style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                        Text("MÜŞTERİ KAYDI", style = MaterialTheme.typography.labelMedium)
                    }
                }
                Spacer(Modifier.height(20.dp))
                Button(onNavigateToScanner, Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF83EADA), contentColor = Color(0xFF053C39))) {
                    Icon(Icons.Default.Add, null)
                    Spacer(Modifier.width(8.dp))
                    Text("KAYIT EKLE", fontWeight = FontWeight.Bold)
                }
            }
        }
        HomeAction("TÜM KAYITLAR", Icons.Default.ListAlt, onNavigateToBulkManagement)
        HomeAction("MÜŞTERİ KAYITLARI", Icons.Default.Groups, onNavigateToCustomerData)
        Text("SAHA ARAÇLARI", Modifier.padding(top = 10.dp), style = MaterialTheme.typography.labelMedium,
            letterSpacing = 1.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        HomeAction("HIZLI TARAMA", Icons.Default.QrCodeScanner, onNavigateToQuickScan)
        HomeAction("SAYIM VE KONTROL", Icons.Default.FactCheck, onNavigateToSayim)
        HomeAction("KATALOG VE NUMUNE", Icons.Default.Collections, onNavigateToCatalog)
        Text("AYS BİLİŞİM   •   0216 316 68 82", Modifier.align(Alignment.CenterHorizontally).padding(8.dp),
            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeAction(title: String, icon: ImageVector, open: () -> Unit) {
    Surface(onClick = open, shape = RoundedCornerShape(18.dp), tonalElevation = 1.dp,
        shadowElevation = 1.dp) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                Icon(icon, null, Modifier.padding(9.dp).size(22.dp))
            }
            Text(title, Modifier.padding(horizontal = 12.dp).weight(1f),
                fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleSmall)
            Icon(Icons.Default.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
