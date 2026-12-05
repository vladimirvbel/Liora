package com.losindomables.liora.ui.home

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.lifecycle.viewmodel.compose.viewModel
import com.losindomables.liora.R
import com.losindomables.liora.catalog.data.ProductRepository
import com.losindomables.liora.ui.catalog.CatalogScreen
import com.losindomables.liora.ui.catalog.CatalogViewModel
import com.losindomables.liora.ui.components.BottomNavItem
import com.losindomables.liora.ui.components.LioraBottomBar
import com.losindomables.liora.ui.components.RolePlaceholderScreen
import com.losindomables.liora.ui.navigation.AppRoutes
import com.losindomables.liora.ui.navigation.CatalogViewModelFactory

@Composable
fun CustomerHomeScreen(
    productRepository: ProductRepository,
    onLogoutClick: () -> Unit,
    onNavigateToProduct: (Long) -> Unit,
    onNavigateToLesson: (String) -> Unit
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val navItems = listOf(
        BottomNavItem("Inicio", R.drawable.icon_home, AppRoutes.CUSTOMER_START),
        BottomNavItem("Cursos", R.drawable.icon_course, AppRoutes.COURSES),
        BottomNavItem("Tienda", R.drawable.icon_shop, AppRoutes.CATALOG),
        BottomNavItem("Pedidos", R.drawable.icon_orders, AppRoutes.ORDERS),
        BottomNavItem("Perfil", R.drawable.icon_profile, AppRoutes.PROFILE)
    )

    Scaffold(
        bottomBar = {
            val showBottomBar = navItems.any { it.route == currentRoute }
            if (showBottomBar) {
                LioraBottomBar(
                    items = navItems,
                    currentRoute = currentRoute,
                    onItemClick = { route ->
                        navController.navigate(route) {
                            popUpTo(navController.graph.startDestinationId) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }
        }
    ) { paddingValues ->
        NavHost(
            navController = navController,
            startDestination = AppRoutes.CATALOG, // Comienza en la tienda/catálogo
            modifier = Modifier.padding(paddingValues)
        ) {
            // Main Tabs
            composable(AppRoutes.CUSTOMER_START) {
                RolePlaceholderScreen("Inicio", "Página principal del cliente")
            }
            composable(AppRoutes.CATALOG) {
                val catalogViewModel: CatalogViewModel = viewModel(
                    factory = CatalogViewModelFactory(productRepository)
                )
                CatalogScreen(
                    viewModel = catalogViewModel,
                    onProductClick = onNavigateToProduct
                )
            }
            composable(AppRoutes.COURSES) {
                RolePlaceholderScreen("Cursos", "Lista de cursos (Issue #28)") {
                    com.losindomables.liora.ui.components.LioraPrimaryButton("Ver Lección", onClick = { onNavigateToLesson("demo-id") })
                }
            }
            composable(AppRoutes.ORDERS) {
                RolePlaceholderScreen("Pedidos", "Historial de compras")
            }
            composable(AppRoutes.PROFILE) {
                RolePlaceholderScreen("Perfil", "Ajustes y cuenta", onLogoutClick = onLogoutClick)
            }

            // Detail Screens
            composable(AppRoutes.PRODUCT_DETAIL) { backStackEntry ->
                val id = backStackEntry.arguments?.getString("id")
                RolePlaceholderScreen("Detalle de Prenda", "ID: $id (Issue #27)")
            }
            composable(AppRoutes.LESSON_DETAIL) { backStackEntry ->
                val id = backStackEntry.arguments?.getString("courseId")
                RolePlaceholderScreen("Reproductor de Lección", "ID: $id (Issue #28)")
            }
        }
    }
}