package app.cekhargaretail.ui

import android.net.Uri
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import app.cekhargaretail.di.LocalAppContainer
import app.cekhargaretail.domain.model.ReportKind
import app.cekhargaretail.domain.model.Retailers
import app.cekhargaretail.ui.about.AboutScreen
import app.cekhargaretail.ui.account.AccountScreen
import app.cekhargaretail.ui.account.AccountViewModel
import app.cekhargaretail.ui.addproduct.AddProductScreen
import app.cekhargaretail.ui.addproduct.AddProductViewModel
import app.cekhargaretail.ui.branches.BranchesScreen
import app.cekhargaretail.ui.branches.BranchesViewModel
import app.cekhargaretail.ui.cart.CartScreen
import app.cekhargaretail.ui.cart.CartViewModel
import app.cekhargaretail.ui.cart.SavedCartsScreen
import app.cekhargaretail.ui.cart.SavedCartsViewModel
import app.cekhargaretail.ui.compare.CompareScreen
import app.cekhargaretail.ui.compare.CompareViewModel
import app.cekhargaretail.ui.dashboard.DashboardScreen
import app.cekhargaretail.ui.dashboard.DashboardViewModel
import app.cekhargaretail.ui.favorites.FavoritesScreen
import app.cekhargaretail.ui.favorites.FavoritesViewModel
import app.cekhargaretail.ui.history.HistoryScreen
import app.cekhargaretail.ui.history.HistoryViewModel
import app.cekhargaretail.ui.ocr.OcrScreen
import app.cekhargaretail.ui.ocr.OcrViewModel
import app.cekhargaretail.ui.price.PriceEntryScreen
import app.cekhargaretail.ui.price.PriceEntryViewModel
import app.cekhargaretail.ui.privacy.PrivacyScreen
import app.cekhargaretail.ui.product.ProductScreen
import app.cekhargaretail.ui.product.ProductViewModel
import app.cekhargaretail.ui.scanner.ScannerScreen
import app.cekhargaretail.ui.settings.SettingsScreen
import app.cekhargaretail.ui.settings.SettingsViewModel

object Routes {
    const val DASHBOARD = "dashboard"
    const val CART = "cart"
    const val FAVORITES = "favorites"
    const val HISTORY = "history"
    const val ACCOUNT = "account"
    const val SCANNER = "scanner"
    const val COMPARE = "compare"
    const val SAVED_CARTS = "saved_carts"
    const val BRANCHES = "branches"
    const val SETTINGS = "settings"
    const val ABOUT = "about"
    const val PRIVACY = "privacy"

    const val OCR = "ocr?barcode={barcode}"
    const val PRODUCT = "product/{barcode}"
    const val ADD_PRODUCT = "add_product?barcode={barcode}"
    const val PRICE_ENTRY = "price_entry/{barcode}/{retailerId}/{kind}?price={price}"

    fun product(barcode: String): String = "product/${Uri.encode(barcode)}"

    fun addProduct(barcode: String?): String =
        if (barcode.isNullOrBlank()) {
            "add_product"
        } else {
            "add_product?barcode=${Uri.encode(barcode)}"
        }

    fun ocr(barcode: String?): String =
        if (barcode.isNullOrBlank()) {
            "ocr"
        } else {
            "ocr?barcode=${Uri.encode(barcode)}"
        }

    fun priceEntry(
        barcode: String,
        retailerId: String,
        kind: ReportKind,
        price: Long = 0L,
    ): String = "price_entry/${Uri.encode(barcode)}/${Uri.encode(retailerId)}/" +
        "${kind.name}?price=$price"
}

private data class TopLevelDestination(
    val route: String,
    val label: String,
    val icon: ImageVector,
)

private val topLevelDestinations = listOf(
    TopLevelDestination(Routes.DASHBOARD, "Beranda", Icons.Rounded.Home),
    TopLevelDestination(Routes.CART, "Keranjang", Icons.Rounded.ShoppingCart),
    TopLevelDestination(Routes.FAVORITES, "Favorit", Icons.Rounded.FavoriteBorder),
    TopLevelDestination(Routes.HISTORY, "Riwayat", Icons.Rounded.History),
)

@Composable
fun CekHargaApp(appViewModel: AppViewModel) {
    val navController = rememberNavController()
    val container = LocalAppContainer.current
    val settings by appViewModel.settings.collectAsStateWithLifecycle()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = topLevelDestinations.any { it.route == currentRoute }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp,
                ) {
                    topLevelDestinations.forEach { destination ->
                        NavigationBarItem(
                            selected = currentRoute == destination.route,
                            onClick = {
                                if (currentRoute != destination.route) {
                                    navController.openTopLevel(destination.route)
                                }
                            },
                            icon = {
                                Icon(
                                    destination.icon,
                                    contentDescription = destination.label,
                                )
                            },
                            label = { Text(destination.label) },
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.DASHBOARD,
            modifier = Modifier.padding(innerPadding),
        ) {
            composable(Routes.DASHBOARD) {
                val viewModel: DashboardViewModel = viewModel { DashboardViewModel(container) }
                DashboardScreen(
                    viewModel = viewModel,
                    onOpenScanner = { navController.navigate(Routes.SCANNER) },
                    onOpenOcr = { navController.navigate(Routes.ocr(null)) },
                    onOpenProduct = { navController.navigate(Routes.product(it)) },
                    onOpenCompare = { navController.navigate(Routes.COMPARE) },
                    onOpenSavedCarts = { navController.navigate(Routes.SAVED_CARTS) },
                    onOpenHistory = { navController.openTopLevel(Routes.HISTORY) },
                    onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                    onOpenAccount = { navController.navigate(Routes.ACCOUNT) },
                )
            }
            composable(Routes.CART) {
                val viewModel: CartViewModel = viewModel { CartViewModel(container) }
                CartScreen(
                    viewModel = viewModel,
                    onOpenScanner = { navController.navigate(Routes.SCANNER) },
                    onOpenCompare = { navController.navigate(Routes.COMPARE) },
                    onOpenSavedCarts = { navController.navigate(Routes.SAVED_CARTS) },
                    onAddPrice = { barcode, retailerId ->
                        navController.navigate(
                            Routes.priceEntry(barcode, retailerId, ReportKind.PRICE),
                        )
                    },
                    onOpenProduct = { navController.navigate(Routes.product(it)) },
                )
            }
            composable(Routes.FAVORITES) {
                val viewModel: FavoritesViewModel = viewModel { FavoritesViewModel(container) }
                FavoritesScreen(
                    viewModel = viewModel,
                    onOpenProduct = { navController.navigate(Routes.product(it)) },
                    onOpenDashboard = { navController.openTopLevel(Routes.DASHBOARD) },
                )
            }
            composable(Routes.HISTORY) {
                val viewModel: HistoryViewModel = viewModel { HistoryViewModel(container) }
                HistoryScreen(
                    viewModel = viewModel,
                    onOpenProduct = { navController.navigate(Routes.product(it)) },
                )
            }
            composable(Routes.SCANNER) {
                ScannerScreen(
                    settings = settings,
                    onBack = { navController.popBackStack() },
                    onBarcode = { barcode ->
                        navController.navigate(Routes.product(barcode)) {
                            popUpTo(Routes.SCANNER) { inclusive = true }
                        }
                    },
                )
            }
            composable(
                route = Routes.OCR,
                arguments = listOf(
                    navArgument("barcode") {
                        type = NavType.StringType
                        defaultValue = ""
                    },
                ),
            ) { entry ->
                val initialBarcode = entry.arguments?.getString("barcode").orEmpty()
                val viewModel: OcrViewModel = viewModel {
                    OcrViewModel(container, initialBarcode)
                }
                OcrScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onContinue = { barcode, price ->
                        navController.navigate(
                            Routes.priceEntry(
                                barcode = barcode,
                                retailerId = settings.preferredRetailerId,
                                kind = ReportKind.PRICE,
                                price = price,
                            ),
                        )
                    },
                )
            }
            composable(
                route = Routes.PRODUCT,
                arguments = listOf(navArgument("barcode") { type = NavType.StringType }),
            ) { entry ->
                val barcode = entry.arguments?.getString("barcode").orEmpty()
                val viewModel: ProductViewModel = viewModel {
                    ProductViewModel(container, barcode)
                }
                ProductScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onOpenCart = { navController.openTopLevel(Routes.CART) },
                    onAddProduct = { navController.navigate(Routes.addProduct(it)) },
                    onAddPrice = { code, retailerId, kind ->
                        navController.navigate(Routes.priceEntry(code, retailerId, kind))
                    },
                    onOpenOcr = { navController.navigate(Routes.ocr(it)) },
                )
            }
            composable(
                route = Routes.ADD_PRODUCT,
                arguments = listOf(
                    navArgument("barcode") {
                        type = NavType.StringType
                        defaultValue = ""
                    },
                ),
            ) { entry ->
                val initialBarcode = entry.arguments?.getString("barcode").orEmpty()
                val viewModel: AddProductViewModel = viewModel {
                    AddProductViewModel(container, initialBarcode)
                }
                AddProductScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onSaved = { barcode ->
                        navController.navigate(Routes.product(barcode)) {
                            popUpTo(navController.graph.findStartDestination().id)
                        }
                    },
                )
            }
            composable(
                route = Routes.PRICE_ENTRY,
                arguments = listOf(
                    navArgument("barcode") { type = NavType.StringType },
                    navArgument("retailerId") {
                        type = NavType.StringType
                        defaultValue = Retailers.ALFAMIDI
                    },
                    navArgument("kind") {
                        type = NavType.StringType
                        defaultValue = ReportKind.PRICE.name
                    },
                    navArgument("price") {
                        type = NavType.LongType
                        defaultValue = 0L
                    },
                ),
            ) { entry ->
                val barcode = entry.arguments?.getString("barcode").orEmpty()
                val retailerId = entry.arguments?.getString("retailerId")
                    ?: Retailers.ALFAMIDI
                val kind = entry.arguments?.getString("kind") ?: ReportKind.PRICE.name
                val price = entry.arguments?.getLong("price") ?: 0L
                val viewModel: PriceEntryViewModel = viewModel {
                    PriceEntryViewModel(container, barcode, retailerId, kind, price)
                }
                PriceEntryScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onOpenProduct = { code ->
                        navController.navigate(Routes.product(code)) {
                            popUpTo(navController.graph.findStartDestination().id)
                        }
                    },
                )
            }
            composable(Routes.COMPARE) {
                val viewModel: CompareViewModel = viewModel { CompareViewModel(container) }
                CompareScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onOpenCart = { navController.openTopLevel(Routes.CART) },
                    onAddPrice = { barcode, retailerId ->
                        navController.navigate(
                            Routes.priceEntry(barcode, retailerId, ReportKind.PRICE),
                        )
                    },
                )
            }
            composable(Routes.SAVED_CARTS) {
                val viewModel: SavedCartsViewModel = viewModel {
                    SavedCartsViewModel(container)
                }
                SavedCartsScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onOpenCart = { navController.openTopLevel(Routes.CART) },
                )
            }
            composable(Routes.SETTINGS) {
                val viewModel: SettingsViewModel = viewModel { SettingsViewModel(container) }
                SettingsScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onOpenAccount = { navController.navigate(Routes.ACCOUNT) },
                    onOpenBranches = { navController.navigate(Routes.BRANCHES) },
                    onOpenAbout = { navController.navigate(Routes.ABOUT) },
                    onOpenPrivacy = { navController.navigate(Routes.PRIVACY) },
                )
            }
            composable(Routes.BRANCHES) {
                val viewModel: BranchesViewModel = viewModel { BranchesViewModel(container) }
                BranchesScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                )
            }
            composable(Routes.ACCOUNT) {
                val viewModel: AccountViewModel = viewModel { AccountViewModel(container) }
                AccountScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                    onOpenPrivacy = { navController.navigate(Routes.PRIVACY) },
                )
            }
            composable(Routes.ABOUT) {
                AboutScreen(
                    onBack = { navController.popBackStack() },
                    onOpenPrivacy = { navController.navigate(Routes.PRIVACY) },
                )
            }
            composable(Routes.PRIVACY) {
                PrivacyScreen(onBack = { navController.popBackStack() })
            }
        }
    }
}

private fun NavHostController.openTopLevel(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
