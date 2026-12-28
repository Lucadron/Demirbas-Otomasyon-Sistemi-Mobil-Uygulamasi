package com.dosayim.app.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.dosayim.app.data.database.AppDatabase
import com.dosayim.app.data.repository.CatalogRepository
import com.dosayim.app.data.repository.CustomerDataRepository
import com.dosayim.app.data.repository.ItemRepository
import com.dosayim.app.data.repository.KategoriRepository
import com.dosayim.app.data.repository.LokasyonRepository
import com.dosayim.app.data.repository.SayimRepository
import com.dosayim.app.ui.screen.BulkManagementScreen
import com.dosayim.app.ui.screens.*
import com.dosayim.app.ui.viewmodel.*

@Composable
fun AppNavigation(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val database = AppDatabase.getDatabase(context)

    val itemRepository = remember(database) { ItemRepository(database.itemDao()) }
    val kategoriRepository = remember(database) { KategoriRepository(database.kategoriDao()) }
    val lokasyonRepository = remember(database) { LokasyonRepository(database.lokasyonDao()) }
    val catalogRepository = remember(database) { CatalogRepository(database.catalogDao()) }
    val customerDataRepository = remember(database) { CustomerDataRepository(database.customerDataDao()) }
    val sayimRepository = remember(database) { SayimRepository(database.sayimKayitDao()) }

    val navController = rememberNavController()
    val navigateToHome: () -> Unit = {
        navController.navigate(Screen.Home.route) {
            popUpTo(Screen.Home.route) {
                inclusive = false
            }
            launchSingleTop = true
        }
    }

    NavHost(
        navController = navController,
        startDestination = Screen.Home.route,
        modifier = modifier
    ) {
        composable(Screen.Home.route) {
            HomeScreen(
                recordCount = itemRepository.itemCount.collectAsState(initial = 0).value,
                customerCount = customerDataRepository.customerCount.collectAsState(initial = 0).value,
                onNavigateToScanner = {
                    navController.navigate(Screen.Scanner.route)
                },
                onNavigateToSettings = {
                    navController.navigate(Screen.Settings.route)
                },
                onNavigateToQuickScan = {
                    navController.navigate(Screen.QuickScan.route)
                },
                onNavigateToBulkManagement = {
                    navController.navigate(Screen.BulkManagement.route)
                },
                onNavigateToCatalog = {
                    navController.navigate(Screen.Catalog.route)
                },
                onNavigateToCustomerData = {
                    navController.navigate(Screen.CustomerData.route)
                },
                onNavigateToSayim = {
                    navController.navigate(Screen.Sayim.route)
                }
            )
        }

        composable(
            route = "${Screen.Scanner.route}?catalogId={catalogId}&customerId={customerId}&itemId={itemId}",
            arguments = listOf(
                navArgument("itemId") {
                    type = NavType.IntType
                    defaultValue = -1
                },
                navArgument("customerId") {
                    type = NavType.IntType
                    defaultValue = -1
                },
                navArgument("catalogId") {
                    type = NavType.IntType
                    defaultValue = -1
                }
            )
        ) { backStackEntry ->
            val itemId = backStackEntry.arguments?.getInt("itemId") ?: -1
            val customerId = backStackEntry.arguments?.getInt("customerId") ?: -1
            val catalogId = backStackEntry.arguments?.getInt("catalogId") ?: -1
            val viewModel: ItemFormViewModel = viewModel(
                factory = ItemFormViewModelFactory(itemRepository, context.applicationContext, customerDataRepository, customerId, itemId)
            )
            MainCountScreen(
                viewModel = viewModel,
                kategoriRepository = kategoriRepository,
                lokasyonRepository = lokasyonRepository,
                itemRepository = itemRepository,
                catalogRepository = catalogRepository,
                catalogId = catalogId,
                onNavigateBack = {
                    if (!navController.popBackStack()) navigateToHome()
                },
                onNavigateToBulkManagement = {
                    if (navController.previousBackStackEntry?.destination?.route == Screen.BulkManagement.route) {
                        navController.popBackStack()
                    } else {
                        navController.navigate(Screen.BulkManagement.route) {
                            popUpTo(backStackEntry.destination.id) { inclusive = true }
                        }
                    }
                },
                onNavigateToCatalog = {
                    navController.navigate(Screen.Catalog.route)
                }
            )
        }

        composable(Screen.Settings.route) {
            SettingsScreen(
                onNavigateBack = navigateToHome,
                onNavigateToKategoriler = {
                    navController.navigate(Screen.KategoriYonetim.route)
                },
                onNavigateToLokasyonlar = {
                    navController.navigate(Screen.LokasyonYonetim.route)
                },
                onExportData = {
                    navController.navigate(Screen.Export.route)
                }
            )
        }

        composable(Screen.KategoriYonetim.route) {
            val viewModel: KategoriViewModel = viewModel(
                factory = KategoriViewModelFactory(kategoriRepository, context)
            )
            KategoriYonetimScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(Screen.LokasyonYonetim.route) {
            val viewModel: LokasyonViewModel = viewModel(
                factory = LokasyonViewModelFactory(lokasyonRepository, context)
            )
            LokasyonYonetimScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(Screen.QuickScan.route) {
            val viewModel: QuickScanViewModel = viewModel(
                factory = QuickScanViewModelFactory(itemRepository, context)
            )
            QuickScanScreen(
                viewModel = viewModel,
                onNavigateBack = navigateToHome
            )
        }

        composable(Screen.Export.route) {
            val viewModel: ExportViewModel = viewModel(
                factory = ExportViewModelFactory(itemRepository, context)
            )
            ExportScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(Screen.BulkManagement.route) {
            BulkManagementScreen(
                onAddItem = { navController.navigate(Screen.Scanner.route) },
                onOpenItem = { id ->
                    navController.navigate("${Screen.Scanner.route}?itemId=$id") { launchSingleTop = true }
                },
                itemRepository = itemRepository,
                onNavigateBack = navigateToHome
            )
        }

        composable(Screen.Catalog.route) {
            CatalogScreen(
                catalogRepository = catalogRepository,
                onNavigateBack = navigateToHome,
                onCatalogSelected = { catalogId ->
                    navController.navigate("${Screen.Scanner.route}?catalogId=$catalogId")
                }
            )
        }

        composable(Screen.CustomerData.route) {
            CustomerDataScreen(
                itemRepository = itemRepository,
                customerDataRepository = customerDataRepository,
                onCreateFromCustomer = { id ->
                    navController.navigate("${Screen.Scanner.route}?customerId=$id") {
                        launchSingleTop = true
                    }
                },
                onNavigateBack = navigateToHome
            )
        }

        composable(Screen.Sayim.route) {
            SayimScreen(
                sayimRepository = sayimRepository,
                itemRepository = itemRepository,
                onNavigateBack = navigateToHome
            )
        }
    }
}
