package com.losindomables.liora.ui.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.lifecycle.viewmodel.compose.viewModel
import com.losindomables.liora.R
import com.losindomables.liora.catalog.data.ProductRepository
import com.losindomables.liora.courses.data.CourseRepository
import com.losindomables.liora.ui.catalog.CatalogScreen
import com.losindomables.liora.ui.catalog.CatalogViewModel
import com.losindomables.liora.ui.components.BottomNavItem
import com.losindomables.liora.ui.components.LioraBottomBar
import com.losindomables.liora.ui.components.RolePlaceholderScreen
import com.losindomables.liora.ui.courses.CoursesScreen
import com.losindomables.liora.ui.courses.CoursesViewModel
import com.losindomables.liora.ui.navigation.AppRoutes
import com.losindomables.liora.ui.navigation.CatalogViewModelFactory

@Composable
fun CustomerHomeScreen(
    productRepository: ProductRepository,
    courseRepository: CourseRepository,
    onLogoutClick: () -> Unit,
    onNavigateToProduct: (Long) -> Unit,
    onNavigateToCourse: (String) -> Unit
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
            startDestination = AppRoutes.CUSTOMER_START, // Comienza en el Inicio real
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
                PublicCoursesPlaceholderScreen(
                    onNavigateToMyCourses = {
                        navController.navigate(AppRoutes.MY_COURSES)
                    }
                )
            }
            composable(AppRoutes.MY_COURSES) {
                val coursesViewModel: CoursesViewModel = viewModel(
                    factory = CoursesViewModel.Factory(courseRepository)
                )
                CoursesScreen(
                    viewModel = coursesViewModel,
                    onCourseClick = onNavigateToCourse,
                    onBackClick = {
                        navController.navigate(AppRoutes.COURSES) {
                            popUpTo(AppRoutes.COURSES) { inclusive = true }
                            launchSingleTop = true
                        }
                    },
                    onProfileClick = {
                        navController.navigate(AppRoutes.PROFILE) {
                            popUpTo(navController.graph.startDestinationId) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }
            composable(AppRoutes.ORDERS) {
                RolePlaceholderScreen("Pedidos", "Historial de compras")
            }
            composable(AppRoutes.PROFILE) {
                RolePlaceholderScreen("Perfil", "Ajustes y cuenta", onLogoutClick = onLogoutClick)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PublicCoursesPlaceholderScreen(onNavigateToMyCourses: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Catálogo de Cursos") },
                actions = {
                    IconButton(onClick = onNavigateToMyCourses) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.MenuBook,
                            contentDescription = "Mis cursos"
                        )
                    }
                }
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentAlignment = Alignment.Center
        ) {
            Text("Catálogo público de cursos (En construcción)")
        }
    }
}