package com.losindomables.liora.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.losindomables.liora.catalog.data.ProductRepository
import com.losindomables.liora.domain.model.AuthSession
import com.losindomables.liora.domain.model.Role
import com.losindomables.liora.domain.repository.AuthRepository
import com.losindomables.liora.ui.admin.AdminDashboardScreen
import com.losindomables.liora.ui.auth.AuthViewModel
import com.losindomables.liora.ui.auth.LoginScreen
import com.losindomables.liora.ui.auth.RegisterScreen
import com.losindomables.liora.ui.catalog.CatalogScreen
import com.losindomables.liora.ui.catalog.CatalogViewModel
import com.losindomables.liora.ui.catalog.ProductDetailScreen
import com.losindomables.liora.ui.catalog.ProductDetailViewModel
import com.losindomables.liora.ui.home.CustomerHomeScreen
import com.losindomables.liora.ui.seller.SellerDashboardScreen
import com.losindomables.liora.ui.splash.SplashScreen
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

object AuthRoutes {
    const val SPLASH = "splash"
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val CUSTOMER_HOME = "customer_home"
    const val SELLER_DASHBOARD = "seller_dashboard"
    const val ADMIN_DASHBOARD = "admin_dashboard"
}

object AppRoutes {
    const val CUSTOMER_START = "customer_start"
    const val CATALOG = "catalog"
    const val PRODUCT_DETAIL = "product/{productId}" // Se usa productId aquí
    const val COURSES = "courses"
    const val LESSON_DETAIL = "lessons/{courseId}"
    const val ORDERS = "orders"
    const val PROFILE = "profile"

    const val SELLER_NEW_PRODUCT = "seller_new_product"
    const val SELLER_NEW_COURSE = "seller_new_course"

    fun productDetail(productId: Long) = "product/$productId"
    fun lessonDetail(courseId: String) = "lessons/$courseId"
}

/** Único lugar donde se decide el destino por rol. Sin `else`: si agregan un rol, no compila hasta mapearlo. */
fun Role.homeRoute(): String = when (this) {
    Role.CLIENTE -> AuthRoutes.CUSTOMER_HOME // Cambiaremos temporalmente al CATALOGO en AppNavigation
    Role.VENDEDOR -> AuthRoutes.SELLER_DASHBOARD
    Role.ADMIN -> AuthRoutes.ADMIN_DASHBOARD
}

private fun NavHostController.goToRoleHomeOrLogin(role: Role?) {
    // Si es cliente, llevarlo directo al catálogo como prueba, sino, usar homeRoute()
    val route = if (role == Role.CLIENTE) AppRoutes.CATALOG else role?.homeRoute() ?: AuthRoutes.LOGIN
    navigate(route) {
        popUpTo(0) { inclusive = true }
        launchSingleTop = true
    }
}

// Factories para inyectar repositorios a los ViewModels del Catálogo
class CatalogViewModelFactory(private val repository: ProductRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(CatalogViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return CatalogViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}

class ProductDetailViewModelFactory(
    private val repository: ProductRepository,
    private val savedStateHandle: SavedStateHandle
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ProductDetailViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return ProductDetailViewModel(savedStateHandle, repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}

@Composable
fun AppNavigation(
    authRepository: AuthRepository,
    productRepository: ProductRepository,
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
    onAuthSuccess: () -> Unit = {},
) {
    val scope = rememberCoroutineScope()
    val authViewModel: AuthViewModel = viewModel(
        factory = AuthViewModel.Factory(authRepository),
    )
    val uiState by authViewModel.uiState.collectAsState()

    val sessionFlow = remember(authRepository) {
        authRepository.activeSession.map<AuthSession?, SessionState> { session ->
            if (session == null) SessionState.LoggedOut else SessionState.LoggedIn(session.role)
        }
    }
    
    val sessionState by sessionFlow.collectAsState(initial = SessionState.Loading)
    val currentRole = (sessionState as? SessionState.LoggedIn)?.role

    // Mantenemos el splash activo un tiempo mínimo para que la animación se aprecie
    val isSplashFinished = remember { androidx.compose.runtime.mutableStateOf(false) }

    LaunchedEffect(Unit) {
        // 2000 ms (2 segundos) es ideal: permite que el ciclo de la aguja y el hilo se repita unas 3 veces.
        kotlinx.coroutines.delay(2000L)
        isSplashFinished.value = true
    }

    LaunchedEffect(sessionState, isSplashFinished.value) {
        if (!isSplashFinished.value) return@LaunchedEffect

        when (val state = sessionState) {
            SessionState.Loading -> Unit // se queda en el splash
            is SessionState.LoggedIn -> {
                onAuthSuccess()
                navController.goToRoleHomeOrLogin(state.role)
            }
            SessionState.LoggedOut -> {
                val route = navController.currentDestination?.route
                // Siempre redirige a LOGIN si está deslogueado y no está ni en Login ni en Registro
                if (route != AuthRoutes.LOGIN && route != AuthRoutes.REGISTER) {
                    navController.goToRoleHomeOrLogin(null)
                }
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = AuthRoutes.SPLASH,
        modifier = modifier
    ) {
        composable(AuthRoutes.SPLASH) { 
            SplashScreen() 
        }
        
        composable(AuthRoutes.LOGIN) {
            LoginScreen(
                uiState = uiState,
                onEmailChanged = authViewModel::onEmailChanged,
                onPasswordChanged = authViewModel::onPasswordChanged,
                onLoginClick = authViewModel::onLoginSubmitted,
                onNavigateToRegister = {
                    authViewModel.clearGeneralError()
                    navController.navigate(AuthRoutes.REGISTER)
                }
            )
        }

        composable(AuthRoutes.REGISTER) {
            RegisterScreen(
                uiState = uiState,
                onNameChanged = authViewModel::onNameChanged,
                onEmailChanged = authViewModel::onEmailChanged,
                onPasswordChanged = authViewModel::onPasswordChanged,
                onConfirmPasswordChanged = authViewModel::onConfirmPasswordChanged,
                onAcceptTermsChanged = authViewModel::onAcceptTermsChanged,
                onRegisterClick = authViewModel::onRegisterSubmitted,
                onNavigateToLogin = {
                    authViewModel.clearGeneralError()
                    navController.popBackStack()
                }
            )
        }

        val logout: () -> Unit = { scope.launch { authRepository.logout() } }
        val onDenied = { navController.goToRoleHomeOrLogin(currentRole) }

        composable(AuthRoutes.CUSTOMER_HOME) {
            RoleGuard(setOf(Role.CLIENTE), currentRole, onDenied) {
                CustomerHomeScreen(onLogoutClick = logout)
            }
        }

        composable(AppRoutes.CATALOG) {
            RoleGuard(setOf(Role.CLIENTE), currentRole, onDenied) {
                val catalogViewModel: CatalogViewModel = viewModel(
                    factory = CatalogViewModelFactory(productRepository)
                )
                CatalogScreen(
                    viewModel = catalogViewModel,
                    onProductClick = { productId ->
                        navController.navigate(AppRoutes.productDetail(productId))
                    }
                )
            }
        }

        composable(
            route = AppRoutes.PRODUCT_DETAIL,
            arguments = listOf(navArgument("productId") { type = NavType.LongType })
        ) { backStackEntry ->
            RoleGuard(setOf(Role.CLIENTE), currentRole, onDenied) {
                // Instanciar SavedStateHandle aquí
                val savedStateHandle = SavedStateHandle(
                    mapOf("productId" to backStackEntry.arguments?.getLong("productId"))
                )
                val productDetailViewModel: ProductDetailViewModel = viewModel(
                    factory = ProductDetailViewModelFactory(productRepository, savedStateHandle)
                )

                ProductDetailScreen(
                    viewModel = productDetailViewModel,
                    onBack = { navController.popBackStack() }
                )
            }
        }

        composable(AuthRoutes.SELLER_DASHBOARD) {
            RoleGuard(setOf(Role.VENDEDOR, Role.ADMIN), currentRole, onDenied) {
                SellerDashboardScreen(
                    onLogoutClick = logout,
                    onNavigateToNewProduct = { navController.navigate(AppRoutes.SELLER_NEW_PRODUCT) },
                    onNavigateToNewCourse = { navController.navigate(AppRoutes.SELLER_NEW_COURSE) }
                )
            }
        }
        composable(AuthRoutes.ADMIN_DASHBOARD) {
            RoleGuard(setOf(Role.ADMIN), currentRole, onDenied) {
                AdminDashboardScreen(onLogoutClick = logout)
            }
        }
        
        // Rutas secundarias del vendedor
        composable(AppRoutes.SELLER_NEW_PRODUCT) {
            RoleGuard(setOf(Role.VENDEDOR, Role.ADMIN), currentRole, onDenied) {
                com.losindomables.liora.ui.components.RolePlaceholderScreen(
                    title = "Nuevo Producto", 
                    subtitle = "Formulario de prenda (Issue #29)"
                )
            }
        }

        composable(AppRoutes.SELLER_NEW_COURSE) {
            RoleGuard(setOf(Role.VENDEDOR, Role.ADMIN), currentRole, onDenied) {
                com.losindomables.liora.ui.components.RolePlaceholderScreen(
                    title = "Nuevo Curso", 
                    subtitle = "Formulario de curso (Issue #29)"
                )
            }
        }
    }
}
