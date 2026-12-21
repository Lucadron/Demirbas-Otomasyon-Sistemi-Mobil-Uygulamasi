package com.dosayim.app.navigation

sealed class Screen(val route: String) {
    object Home : Screen("home")
    object Scanner : Screen("scanner")
    object Settings : Screen("settings")
    object QuickScan : Screen("quick_scan")
    object KategoriYonetim : Screen("kategori_yonetim")
    object LokasyonYonetim : Screen("lokasyon_yonetim")
    object Export : Screen("export")
    object BulkManagement : Screen("bulk_management")
    object Catalog : Screen("catalog")
    object CustomerData : Screen("customer_data")
    object Sayim : Screen("sayim")
}
