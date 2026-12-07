package com.losindomables.liora.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import com.losindomables.liora.cart.data.CartRepository
import com.losindomables.liora.courses.data.CourseRepository
import com.losindomables.liora.ui.cart.AddToCartViewModel
import com.losindomables.liora.ui.cart.CartScreen
import com.losindomables.liora.ui.cart.CartViewModel
import com.losindomables.liora.ui.cart.CheckoutScreen
import com.losindomables.liora.ui.cart.CheckoutViewModel
import com.losindomables.liora.domain.model.AuthSession
import com.losindomables.liora.data.local.SessionManager
import com.losindomables.liora.ui.settings.SettingsViewModel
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
import com.losindomables.liora.ui.courses.LessonPlayerScreen
import com.losindomables.liora.ui.courses.LessonPlayerViewModel
import com.losindomables.liora.ui.home.CustomerHomeScreen
import com.losindomables.liora.seller.data.SellerRepository
import com.losindomables.liora.ui.seller.ui.course.CourseFormViewModel
import com.losindomables.liora.ui.seller.ui.course.LessonFormViewModel
import com.losindomables.liora.ui.seller.ui.dashboard.SellerDashboardScreen
import com.losindomables.liora.ui.seller.ui.product.ProductFormViewModel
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
    const val MY_COURSES = "my_courses"
    const val COURSE_PLAYER = "courses/{courseId}"
    const val ORDERS = "orders"
    const val PROFILE = "profile"
    const val SETTINGS = "settings"
    const val CART = "cart"
    const val CHECKOUT = "checkout"

    const val SELLER_NEW_PRODUCT = "seller_new_product"
    const val SELLER_NEW_COURSE = "seller_new_course"
    const val SELLER_NEW_LESSON = "seller_new_lesson/{courseId}"

    fun productDetail(productId: Long) = "product/$productId"
    fun coursePlayer(courseId: String) = "courses/$courseId"
    fun sellerNewLesson(courseId: Long) = "seller_new_lesson/$courseId"
}

/** Único lugar donde se decide el destino por rol. Sin `else`: si agregan un rol, no compila hasta mapearlo. */
fun Role.homeRoute(): String = when (this) {
    Role.CLIENTE -> AuthRoutes.CUSTOMER_HOME
    Role.VENDEDOR -> AuthRoutes.SELLER_DASHBOARD
    Role.ADMIN -> AuthRoutes.ADMIN_DASHBOARD
}

private fun NavHostController.goToRoleHomeOrLogin(role: Role?) {
    navigate(role?.homeRoute() ?: AuthRoutes.LOGIN) {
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
    sessionManager: SessionManager,
    authRepository: AuthRepository,
    productRepository: ProductRepository,
    courseRepository: CourseRepository,
    sellerRepository: SellerRepository,
    cartRepository: CartRepository,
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
    var lastKnownRoleName by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(sessionState) {
        when (val state = sessionState) {
            is SessionState.LoggedIn -> lastKnownRoleName = state.role.name
            SessionState.LoggedOut -> lastKnownRoleName = null
            SessionState.Loading -> Unit
        }
    }

    val currentRole = (sessionState as? SessionState.LoggedIn)?.role
        ?: if (sessionState is SessionState.Loading) {
            lastKnownRoleName?.let { runCatching { Role.valueOf(it) }.getOrNull() }
        } else {
            null
        }

    // Mantenemos el splash activo un tiempo mínimo solo en el arranque inicial (sobrevive a rotación)
    var isSplashFinished by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(isSplashFinished) {
        if (!isSplashFinished) {
            // 2000 ms (2 segundos) es ideal: permite que el ciclo de la aguja y el hilo se repita unas 3 veces.
            kotlinx.coroutines.delay(2000L)
            isSplashFinished = true
        }
    }

    LaunchedEffect(sessionState, isSplashFinished) {
        if (!isSplashFinished) return@LaunchedEffect

        when (val state = sessionState) {
            SessionState.Loading -> Unit // se queda en el splash o conserva ruta actual durante rotación
            is SessionState.LoggedIn -> {
                val route = navController.currentDestination?.route
                if (route == null || route == AuthRoutes.SPLASH || route == AuthRoutes.LOGIN || route == AuthRoutes.REGISTER) {
                    onAuthSuccess()
                    navController.goToRoleHomeOrLogin(state.role)
                }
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
                onGoogleLoginSuccess = authViewModel::onGoogleLoginSubmitted,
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

        composable(
            route = "${AuthRoutes.CUSTOMER_HOME}?tab={tab}",
            arguments = listOf(navArgument("tab") { 
                type = NavType.StringType
                nullable = true
                defaultValue = AppRoutes.CUSTOMER_START 
            })
        ) { backStackEntry ->
            val tab = backStackEntry.arguments?.getString("tab") ?: AppRoutes.CUSTOMER_START
            RoleGuard(setOf(Role.CLIENTE), currentRole, onDenied) {
                CustomerHomeScreen(
                    startTab = tab,
                    sessionManager = sessionManager,
                    productRepository = productRepository,
                    courseRepository = courseRepository,
                    cartRepository = cartRepository,
                    onLogoutClick = logout,
                    onNavigateToProduct = { productId ->
                        navController.navigate(AppRoutes.productDetail(productId))
                    },
                    onNavigateToCourse = { courseId ->
                        navController.navigate(AppRoutes.coursePlayer(courseId))
                    },
                    onNavigateToCart = { navController.navigate(AppRoutes.CART) }
                )
            }
        }

        composable(AppRoutes.CART) {
            RoleGuard(setOf(Role.CLIENTE), currentRole, onDenied) {
                CartScreen(
                    viewModel = viewModel(factory = CartViewModel.Factory(cartRepository)),
                    onBack = { navController.popBackStack() },
                    onCheckout = { navController.navigate(AppRoutes.CHECKOUT) },
                    onExploreStore = {
                        navController.navigate(AuthRoutes.CUSTOMER_HOME) {
                            popUpTo(AuthRoutes.CUSTOMER_HOME) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                )
            }
        }

        composable(AppRoutes.CHECKOUT) {
            RoleGuard(setOf(Role.CLIENTE), currentRole, onDenied) {
                // Tras pagar el carrito ya no existe: se sale del flujo de compra hacia el inicio.
                val exitToHome: () -> Unit = {
                    navController.navigate(AuthRoutes.CUSTOMER_HOME) {
                        popUpTo(AuthRoutes.CUSTOMER_HOME) { inclusive = true }
                        launchSingleTop = true
                    }
                }
                val exitToMyCourses: () -> Unit = {
                    navController.navigate("${AuthRoutes.CUSTOMER_HOME}?tab=${AppRoutes.MY_COURSES}") {
                        popUpTo(AuthRoutes.CUSTOMER_HOME) { inclusive = true }
                        launchSingleTop = true
                    }
                }
                CheckoutScreen(
                    viewModel = viewModel(factory = CheckoutViewModel.Factory(cartRepository)),
                    onBack = { navController.popBackStack() },
                    onGoToMyCourses = exitToMyCourses,
                    onGoToOrders = exitToHome
                )
            }
        }

        composable(
            route = AppRoutes.COURSE_PLAYER,
            arguments = listOf(navArgument("courseId") { type = NavType.StringType })
        ) {
            RoleGuard(setOf(Role.CLIENTE), currentRole, onDenied) {
                val lessonPlayerViewModel: LessonPlayerViewModel = viewModel(
                    factory = LessonPlayerViewModel.Factory(courseRepository)
                )
                LessonPlayerScreen(
                    viewModel = lessonPlayerViewModel,
                    onBack = { navController.popBackStack() }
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
                    addToCartViewModel = viewModel(
                        key = "product_add_to_cart",
                        factory = AddToCartViewModel.Factory(cartRepository)
                    ),
                    onBack = { navController.popBackStack() },
                    onGoToCart = { navController.navigate(AppRoutes.CART) }
                )
            }
        }

        composable(AuthRoutes.SELLER_DASHBOARD) {
            RoleGuard(setOf(Role.VENDEDOR, Role.ADMIN), currentRole, onDenied) {
                SellerDashboardScreen(
                    onLogoutClick = logout,
                    onNewProduct = { navController.navigate(AppRoutes.SELLER_NEW_PRODUCT) },
                    onNewCourse = { navController.navigate(AppRoutes.SELLER_NEW_COURSE) }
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
                com.losindomables.liora.ui.seller.ui.product.ProductFormRoute(
                    viewModel = viewModel(factory = ProductFormViewModel.Factory(sellerRepository)),
                    onNavigateBack = { navController.popBackStack() },
                    onSwitchToCourse = {
                        navController.navigate(AppRoutes.SELLER_NEW_COURSE) {
                            popUpTo(AppRoutes.SELLER_NEW_PRODUCT) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                )
            }
        }

        composable(AppRoutes.SELLER_NEW_COURSE) {
            RoleGuard(setOf(Role.VENDEDOR, Role.ADMIN), currentRole, onDenied) {
                com.losindomables.liora.ui.seller.ui.course.CourseFormRoute(
                    viewModel = viewModel(factory = CourseFormViewModel.Factory(sellerRepository)),
                    onNavigateBack = { navController.popBackStack() },
                    onSwitchToProduct = {
                        navController.navigate(AppRoutes.SELLER_NEW_PRODUCT) {
                            popUpTo(AppRoutes.SELLER_NEW_COURSE) { inclusive = true }
                            launchSingleTop = true
                        }
                    },
                    onNavigateToLesson = { courseId ->
                        navController.navigate(AppRoutes.sellerNewLesson(courseId))
                    }
                )
            }
        }

        composable(
            route = AppRoutes.SELLER_NEW_LESSON,
            arguments = listOf(navArgument("courseId") { type = NavType.LongType })
        ) { backStackEntry ->
            val courseId = backStackEntry.arguments?.getLong("courseId") ?: 0L
            RoleGuard(setOf(Role.VENDEDOR, Role.ADMIN), currentRole, onDenied) {
                com.losindomables.liora.ui.seller.ui.course.LessonFormRoute(
                    courseId = courseId,
                    viewModel = viewModel(
                        key = "lesson_form_$courseId",
                        factory = LessonFormViewModel.Factory(courseId, sellerRepository)
                    ),
                    onNavigateBack = { navController.popBackStack() }
                )
            }
        }
    }
}
