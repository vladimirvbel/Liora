package com.losindomables.liora.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.losindomables.liora.R
import com.losindomables.liora.catalog.data.ProductRepository
import com.losindomables.liora.cart.data.CartRepository
import com.losindomables.liora.courses.data.CourseRepository
import com.losindomables.liora.data.local.SessionManager
import com.losindomables.liora.ui.cart.AddToCartViewModel
import com.losindomables.liora.ui.catalog.CatalogScreen
import com.losindomables.liora.ui.catalog.CatalogViewModel
import com.losindomables.liora.ui.components.BottomNavItem
import com.losindomables.liora.ui.components.LioraBottomBar
import com.losindomables.liora.ui.components.RolePlaceholderScreen
import com.losindomables.liora.ui.courses.CoursesScreen
import com.losindomables.liora.ui.courses.CoursesViewModel
import com.losindomables.liora.ui.courses.PublicCoursesScreen
import com.losindomables.liora.ui.courses.PublicCoursesViewModel
import com.losindomables.liora.ui.navigation.AppRoutes
import com.losindomables.liora.ui.navigation.CatalogViewModelFactory
import com.losindomables.liora.ui.profile.ProfileScreen
import com.losindomables.liora.ui.settings.SettingsScreen
import com.losindomables.liora.ui.settings.SettingsViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerHomeScreen(
    startTab: String = AppRoutes.CUSTOMER_START,
    sessionManager: SessionManager,
    productRepository: ProductRepository,
    courseRepository: CourseRepository,
    cartRepository: CartRepository,
    onLogoutClick: () -> Unit,
    onNavigateToProduct: (Long) -> Unit,
    onNavigateToCourse: (String) -> Unit,
    onNavigateToCart: () -> Unit
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    val navItems = listOf(
        BottomNavItem("Tienda", R.drawable.icon_shop, AppRoutes.CATALOG),
        BottomNavItem("Cursos", R.drawable.icon_course, AppRoutes.COURSES),
        BottomNavItem("Inicio", R.drawable.icon_home, AppRoutes.CUSTOMER_START),
        BottomNavItem("Pedidos", R.drawable.icon_orders, AppRoutes.ORDERS),
        BottomNavItem("Perfil", R.drawable.icon_profile, AppRoutes.PROFILE)
    )

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet {
                Spacer(Modifier.height(24.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val profileViewModel: com.losindomables.liora.ui.profile.ProfileViewModel = viewModel(
                            factory = com.losindomables.liora.ui.profile.ProfileViewModel.Factory(sessionManager)
                        )
                        val avatarUri by profileViewModel.avatarUri.collectAsState()

                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(Color.LightGray),
                            contentAlignment = Alignment.Center
                        ) {
                            if (avatarUri != null) {
                                coil.compose.AsyncImage(
                                    model = avatarUri,
                                    contentDescription = "Perfil",
                                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(Icons.Default.Person, contentDescription = "Perfil", tint = Color.White)
                            }
                        }
                        Spacer(Modifier.width(16.dp))
                        Column {
                            val userName by profileViewModel.userName.collectAsState()
                            
                            Text("¡Hola, ${userName.split(" ").first()}!", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                "Ver perfil",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.clickable {
                                    scope.launch { drawerState.close() }
                                    navController.navigate(AppRoutes.PROFILE) {
                                        popUpTo(navController.graph.startDestinationId) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            )
                        }
                    }
                }

                HorizontalDivider()
                Spacer(Modifier.height(16.dp))

                NavigationDrawerItem(
                    icon = { Icon(Icons.Default.ShoppingCart, contentDescription = null) },
                    label = { Text("Mis Pedidos") },
                    selected = false,
                    onClick = {
                        scope.launch { drawerState.close() }
                        navController.navigate(AppRoutes.ORDERS) {
                            popUpTo(navController.graph.startDestinationId) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                NavigationDrawerItem(
                    icon = { Icon(Icons.Default.Settings, contentDescription = null) },
                    label = { Text("Ajustes") },
                    selected = false,
                    onClick = {
                        scope.launch { drawerState.close() }
                        navController.navigate(AppRoutes.SETTINGS) {
                            popUpTo(navController.graph.startDestinationId) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )

                Spacer(Modifier.weight(1f))

                NavigationDrawerItem(
                    label = { Text("Cerrar Sesión", color = MaterialTheme.colorScheme.error) },
                    selected = false,
                    onClick = onLogoutClick,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp)
                )
            }
        }
    ) {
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
                startDestination = startTab,
                modifier = Modifier.padding(paddingValues)
            ) {
                composable(AppRoutes.CUSTOMER_START) {
                    val homeViewModel: HomeViewModel = viewModel(
                        factory = HomeViewModel.Factory(productRepository, courseRepository, cartRepository)
                    )
                    HomeScreen(
                        viewModel = homeViewModel,
                        onOpenMenu = { scope.launch { drawerState.open() } },
                        onNavigateToProduct = onNavigateToProduct,
                        onNavigateToCart = onNavigateToCart,
                        onNavigateToStore = {
                            navController.navigate(AppRoutes.CATALOG) {
                                popUpTo(navController.graph.startDestinationId) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        onNavigateToCourses = {
                            navController.navigate(AppRoutes.COURSES) {
                                popUpTo(navController.graph.startDestinationId) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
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
                    val publicCoursesViewModel: PublicCoursesViewModel = viewModel(
                        factory = PublicCoursesViewModel.Factory(courseRepository)
                    )
                    PublicCoursesScreen(
                        viewModel = publicCoursesViewModel,
                        addToCartViewModel = viewModel(
                            key = "courses_add_to_cart",
                            factory = AddToCartViewModel.Factory(cartRepository)
                        ),
                        onCourseClick = onNavigateToCourse,
                        onNavigateToCart = onNavigateToCart,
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
                    val profileViewModel: com.losindomables.liora.ui.profile.ProfileViewModel = viewModel(
                        factory = com.losindomables.liora.ui.profile.ProfileViewModel.Factory(sessionManager)
                    )
                    ProfileScreen(
                        viewModel = profileViewModel,
                        onNavigateBack = { navController.popBackStack() },
                        onNavigateToSettings = { navController.navigate(AppRoutes.SETTINGS) },
                        onLogoutClick = onLogoutClick
                    )
                }

                composable(AppRoutes.SETTINGS) {
                    val settingsViewModel: SettingsViewModel = viewModel(
                        factory = SettingsViewModel.Factory(sessionManager)
                    )
                    SettingsScreen(
                        viewModel = settingsViewModel,
                        onNavigateBack = { navController.popBackStack() }
                    )
                }
            }
        }
    }
}
