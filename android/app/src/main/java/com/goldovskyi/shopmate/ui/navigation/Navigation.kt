package com.goldovskyi.shopmate.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.goldovskyi.shopmate.ui.ShopViewModel
import com.goldovskyi.shopmate.ui.screens.CartScreen
import com.goldovskyi.shopmate.ui.screens.CatalogScreen
import com.goldovskyi.shopmate.ui.screens.CheckoutScreen
import com.goldovskyi.shopmate.ui.screens.CouponsScreen
import com.goldovskyi.shopmate.ui.screens.HomeScreen
import com.goldovskyi.shopmate.ui.screens.LoginScreen
import com.goldovskyi.shopmate.ui.screens.OrdersScreen
import com.goldovskyi.shopmate.ui.screens.ProductScreen
import com.goldovskyi.shopmate.ui.screens.ProfileScreen
import com.goldovskyi.shopmate.ui.screens.WishlistScreen

/**
 * Структура меню (розділ 2).
 * Нижня панель — п'ять основних розділів, решта екранів відкривається з них.
 */
object Routes {
    const val HOME = "home"
    const val CATALOG = "catalog"
    const val CART = "cart"
    const val WISHLIST = "wishlist"
    const val PROFILE = "profile"
    const val PRODUCT = "product/{id}"
    const val CHECKOUT = "checkout"
    const val ORDERS = "orders"
    const val COUPONS = "coupons"
    const val LOGIN = "login"

    fun product(id: Long) = "product/$id"
}

enum class Tab(val route: String, val title: String, val icon: ImageVector, val selectedIcon: ImageVector) {
    HOME(Routes.HOME, "Головна", Icons.Outlined.Home, Icons.Filled.Home),
    CATALOG(Routes.CATALOG, "Каталог", Icons.Outlined.GridView, Icons.Filled.GridView),
    CART(Routes.CART, "Кошик", Icons.Outlined.ShoppingCart, Icons.Filled.ShoppingCart),
    WISHLIST(Routes.WISHLIST, "Обране", Icons.Outlined.FavoriteBorder, Icons.Filled.Favorite),
    PROFILE(Routes.PROFILE, "Профіль", Icons.Outlined.Person, Icons.Filled.Person),
}

/** Перехід на вкладку нижньої панелі без накопичення копій екранів у стеку. */
fun NavHostController.openTab(route: String) = navigate(route) {
    popUpTo(graph.findStartDestination().id) { saveState = true }
    launchSingleTop = true
    restoreState = true
}

@Composable
fun ShopApp(viewModel: ShopViewModel, navController: NavHostController = rememberNavController()) {
    val backStack by navController.currentBackStackEntryAsState()
    val route = backStack?.destination?.route?.substringBefore('?')
    val cart by viewModel.cart.collectAsStateWithLifecycle()
    val showBottomBar = Tab.entries.any { it.route == route }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    Tab.entries.forEach { tab ->
                        val selected = route == tab.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = { navController.openTab(tab.route) },
                            label = { Text(tab.title) },
                            colors = NavigationBarItemDefaults.colors(
                                indicatorColor = MaterialTheme.colorScheme.surface,
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                            ),
                            icon = {
                                BadgedBox(badge = {
                                    if (tab == Tab.CART && cart.count > 0) Badge { Text("${cart.count}") }
                                }) {
                                    Icon(if (selected) tab.selectedIcon else tab.icon, contentDescription = tab.title)
                                }
                            },
                        )
                    }
                }
            }
        },
    ) { padding ->
        NavHost(navController, startDestination = Routes.HOME, modifier = Modifier.padding(padding)) {
            composable(Routes.HOME) {
                HomeScreen(
                    viewModel,
                    onProduct = { navController.navigate(Routes.product(it)) },
                    onCategory = { c -> viewModel.setCategory(c); navController.openTab(Routes.CATALOG) },
                    onSearch = { navController.openTab(Routes.CATALOG) },
                    onCoupons = { navController.navigate(Routes.COUPONS) },
                )
            }
            composable(Routes.CATALOG) {
                CatalogScreen(viewModel, onProduct = { navController.navigate(Routes.product(it)) })
            }
            composable(Routes.PRODUCT, arguments = listOf(navArgument("id") { type = NavType.LongType })) { entry ->
                ProductScreen(
                    viewModel,
                    productId = entry.arguments?.getLong("id") ?: 0L,
                    onBack = { navController.popBackStack() },
                    onCart = { navController.openTab(Routes.CART) },
                )
            }
            composable(Routes.CART) {
                CartScreen(
                    viewModel,
                    onProduct = { navController.navigate(Routes.product(it)) },
                    onCheckout = { navController.navigate(Routes.CHECKOUT) },
                    onCatalog = { navController.openTab(Routes.CATALOG) },
                )
            }
            composable(Routes.CHECKOUT) {
                CheckoutScreen(
                    viewModel,
                    onBack = { navController.popBackStack() },
                    onDone = {
                        navController.navigate(Routes.ORDERS) { popUpTo(Routes.CART) { inclusive = false } }
                    },
                    onLogin = { navController.navigate(Routes.LOGIN) },
                )
            }
            composable(Routes.WISHLIST) {
                WishlistScreen(
                    viewModel,
                    onProduct = { navController.navigate(Routes.product(it)) },
                    onCatalog = { navController.openTab(Routes.CATALOG) },
                )
            }
            composable(Routes.PROFILE) {
                ProfileScreen(
                    viewModel,
                    onOrders = { navController.navigate(Routes.ORDERS) },
                    onCoupons = { navController.navigate(Routes.COUPONS) },
                    onWishlist = { navController.openTab(Routes.WISHLIST) },
                    onLogin = { navController.navigate(Routes.LOGIN) },
                )
            }
            composable(Routes.ORDERS) { OrdersScreen(viewModel, onBack = { navController.popBackStack() }) }
            composable(Routes.COUPONS) {
                CouponsScreen(viewModel, onBack = { navController.popBackStack() }, onUse = { navController.openTab(Routes.CART) })
            }
            composable(Routes.LOGIN) { LoginScreen(viewModel, onBack = { navController.popBackStack() }) }
        }
    }
}
