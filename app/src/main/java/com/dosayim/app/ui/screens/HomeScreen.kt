package com.dosayim.app.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.ui.draw.scale
import androidx.compose.ui.res.painterResource
import com.dosayim.app.R
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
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

@OptIn(ExperimentalMaterial3Api::class)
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
            Surface(shape = RoundedCornerShape(14.dp), color = Color(0xFF102C43)) {
                Image(painterResource(R.drawable.dos_mark), null, Modifier.size(48.dp).scale(1.38f))
            }
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text(androidx.compose.ui.res.stringResource(com.dosayim.app.R.string.app_name), fontWeight = FontWeight.Black, fontSize = 24.sp, letterSpacing = 2.sp)
                Text("AYS BİLİŞİM", style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = onNavigateToSettings) { Icon(Icons.Rounded.Settings, "AYARLAR") }
        }
        Spacer(Modifier.height(2.dp))
        Surface(shape = RoundedCornerShape(24.dp), contentColor = Color.White) {
            Column(Modifier.fillMaxWidth().background(Brush.linearGradient(
                listOf(Color(0xFF102C43), Color(0xFF08585F)))).padding(16.dp)) {
                Text("DEMİRBAŞ OTOMASYON SİSTEMİ", style = MaterialTheme.typography.labelMedium,
                    letterSpacing = 1.sp, color = Color(0xFFB0F3E5))
                Spacer(Modifier.height(18.dp))
                Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CountTile("TÜM KAYITLAR", recordCount, Icons.Rounded.Inventory2,
                        onNavigateToBulkManagement, Modifier.weight(1f).fillMaxHeight())
                    CountTile("MÜŞTERİ KAYITLARI", customerCount, Icons.Rounded.Groups,
                        onNavigateToCustomerData, Modifier.weight(1f).fillMaxHeight())
                }
                Spacer(Modifier.height(20.dp))
                Button(onNavigateToScanner, Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF83EADA), contentColor = Color(0xFF053C39))) {
                    Icon(Icons.Rounded.AddCircle, null)
                    Spacer(Modifier.width(8.dp))
                    Text("KAYIT EKLE", fontWeight = FontWeight.Bold)
                }
            }
        }
        Text("SAHA ARAÇLARI", Modifier.padding(top = 10.dp), style = MaterialTheme.typography.labelMedium,
            letterSpacing = 1.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Surface(shape = MaterialTheme.shapes.large) {
            Column {
                HomeAction("HIZLI TARAMA", Icons.Rounded.QrCodeScanner, onNavigateToQuickScan)
                Divider(Modifier.padding(start = 66.dp), color = MaterialTheme.colorScheme.outlineVariant)
                HomeAction("SAYIM VE KONTROL", Icons.Rounded.FactCheck, onNavigateToSayim)
                Divider(Modifier.padding(start = 66.dp), color = MaterialTheme.colorScheme.outlineVariant)
                HomeAction("KATALOG VE NUMUNE", Icons.Rounded.Collections, onNavigateToCatalog)
            }
        }
        Text("AYS BİLİŞİM   •   0216 316 68 82", Modifier.align(Alignment.CenterHorizontally).padding(8.dp),
            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeAction(title: String, icon: ImageVector, open: () -> Unit) {
    Surface(onClick = open) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                Icon(icon, null, Modifier.padding(9.dp).size(22.dp))
            }
            Text(title, Modifier.padding(horizontal = 12.dp).weight(1f),
                fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleSmall)
            Icon(Icons.Rounded.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CountTile(title: String, count: Int, icon: ImageVector, open: () -> Unit, modifier: Modifier) {
    Surface(onClick = open, modifier = modifier, shape = MaterialTheme.shapes.medium,
        color = Color.White.copy(alpha = 0.11f), contentColor = Color.White) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Icon(icon, null, tint = Color(0xFF98F3DE))
                Icon(Icons.Rounded.ChevronRight, null, tint = Color.White.copy(alpha = 0.75f))
            }
            Text(count.toString(), style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold)
            Text(title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
        }
    }
}
