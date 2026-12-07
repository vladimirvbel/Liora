package com.losindomables.liora.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.losindomables.liora.R
import com.losindomables.liora.catalog.domain.Product
import com.losindomables.liora.catalog.domain.formattedPrice
import com.losindomables.liora.ui.common.UiState
import com.losindomables.liora.ui.common.components.ErrorView
import com.losindomables.liora.ui.common.components.LoadingView
import com.losindomables.liora.ui.components.LioraLogo
import com.losindomables.liora.ui.components.LioraProductImage
import com.losindomables.liora.ui.courses.CourseUi
import com.losindomables.liora.ui.courses.labelRes
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Inicio del cliente (prototipo "Inicio"): carrusel, prendas, promoción y academia.
 * Todo el contenido sale del backend; solo la promoción y "a pedido" son diseño fijo.
 */
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onOpenMenu: () -> Unit,
    onNavigateToProduct: (Long) -> Unit,
    onNavigateToCart: () -> Unit,
    onNavigateToStore: () -> Unit,
    onNavigateToCourses: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(message?.id) {
        val current = message ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(context.getString(current.textRes))
        viewModel.onMessageShown()
    }

    // El contador del carrito cambia desde otras pantallas; se actualiza al volver al inicio.
    LaunchedEffect(Unit) { viewModel.refreshCartCount() }

    HomeContent(
        state = state,
        snackbarHostState = snackbarHostState,
        onOpenMenu = onOpenMenu,
        onNavigateToCart = onNavigateToCart,
        onNavigateToStore = onNavigateToStore,
        onNavigateToCourses = onNavigateToCourses,
        onNotificationsClick = viewModel::showComingSoon,
        onProductClick = onNavigateToProduct,
        onAddProduct = { product ->
            // Con tallas, el backend exige elegir una: se manda al detalle en lugar de adivinar.
            if (product.sizes.isNotEmpty()) onNavigateToProduct(product.id) else viewModel.addProduct(product)
        },
        onCustomOrderClick = viewModel::showComingSoon,
        onPromoClick = viewModel::showComingSoon,
        onRefresh = viewModel::refresh,
        onRetry = viewModel::retry
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeContent(
    state: HomeUiState,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    onOpenMenu: () -> Unit = {},
    onNavigateToCart: () -> Unit = {},
    onNavigateToStore: () -> Unit = {},
    onNavigateToCourses: () -> Unit = {},
    onNotificationsClick: () -> Unit = {},
    onProductClick: (Long) -> Unit = {},
    onAddProduct: (Product) -> Unit = {},
    onCustomOrderClick: () -> Unit = {},
    onPromoClick: () -> Unit = {},
    onRefresh: () -> Unit = {},
    onRetry: () -> Unit = {}
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                navigationIcon = {
                    IconButton(onClick = onOpenMenu) {
                        Icon(Icons.Default.Menu, contentDescription = stringResource(R.string.home_menu))
                    }
                },
                title = {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        LioraLogo(modifier = Modifier.height(40.dp))
                    }
                },
                actions = {
                    IconButton(onClick = onNavigateToCart) {
                        BadgedBox(
                            badge = {
                                if (state.cartCount > 0) {
                                    Badge { Text(if (state.cartCount > 99) "99+" else state.cartCount.toString()) }
                                }
                            }
                        ) {
                            Icon(Icons.Default.ShoppingCart, contentDescription = stringResource(R.string.cart_open))
                        }
                    }
                    IconButton(onClick = onNotificationsClick) {
                        Icon(
                            Icons.Default.NotificationsNone,
                            contentDescription = stringResource(R.string.home_notifications)
                        )
                    }
                }
            )
        }
    ) { padding ->
        when {
            state.isLoading -> LoadingView(modifier = Modifier.padding(padding))
            state.allFailed -> ErrorView(
                error = (state.products as UiState.Error).error,
                onRetry = onRetry,
                modifier = Modifier.padding(padding)
            )
            else -> PullToRefreshBox(
                isRefreshing = state.isRefreshing,
                onRefresh = onRefresh,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    if (state.isEmpty) {
                        EmptyHome()
                    } else {
                        HeroCarousel(
                            slides = state.slides,
                            onSlideClick = { slide ->
                                if (slide.isCourse) onNavigateToCourses()
                                else slide.targetId.toLongOrNull()?.let(onProductClick)
                            }
                        )
                    }

                    GarmentsSection(
                        products = state.products,
                        addingProductId = state.addingProductId,
                        onSeeAll = onNavigateToStore,
                        onProductClick = onProductClick,
                        onAddProduct = onAddProduct,
                        onRetry = onRetry
                    )

                    CustomOrderRow(onClick = onCustomOrderClick)

                    PromoCard(onClick = onPromoClick)

                    AcademySection(
                        courses = state.courses,
                        onGoToCourses = onNavigateToCourses,
                        onRetry = onRetry
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyHome() {
    Text(
        text = stringResource(R.string.home_empty),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 32.dp)
    )
}

// --- Carrusel ---

@Composable
private fun HeroCarousel(
    slides: List<HeroSlide>,
    onSlideClick: (HeroSlide) -> Unit
) {
    if (slides.isEmpty()) return
    val pagerState = rememberPagerState(pageCount = { slides.size })
    val scope = rememberCoroutineScope()
    var interactions by remember { mutableIntStateOf(0) }

    // Avanza solo cada 5 s; si el usuario interactúa se reinicia la cuenta en vez de saltar encima.
    LaunchedEffect(slides.size, interactions) {
        if (slides.size < 2) return@LaunchedEffect
        while (true) {
            delay(AUTO_ADVANCE_MS)
            pagerState.animateScrollToPage((pagerState.currentPage + 1) % slides.size)
        }
    }

    Box(
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .aspectRatio(1.05f)
            .clip(RoundedCornerShape(24.dp))
    ) {
        HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
            HeroSlideContent(slide = slides[page], onClick = { onSlideClick(slides[page]) })
        }

        if (slides.size > 1) {
            CarouselArrow(
                icon = Icons.Default.ChevronLeft,
                description = stringResource(R.string.home_hero_previous),
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 8.dp),
                onClick = {
                    interactions++
                    scope.launch {
                        pagerState.animateScrollToPage((pagerState.currentPage - 1 + slides.size) % slides.size)
                    }
                }
            )
            CarouselArrow(
                icon = Icons.Default.ChevronRight,
                description = stringResource(R.string.home_hero_next),
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 8.dp),
                onClick = {
                    interactions++
                    scope.launch {
                        pagerState.animateScrollToPage((pagerState.currentPage + 1) % slides.size)
                    }
                }
            )

            Row(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                repeat(slides.size) { index ->
                    val selected = pagerState.currentPage == index
                    Box(
                        modifier = Modifier
                            .height(8.dp)
                            .width(if (selected) 24.dp else 8.dp)
                            .clip(CircleShape)
                            .background(
                                if (selected) MaterialTheme.colorScheme.primary
                                else Color.White.copy(alpha = 0.6f)
                            )
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroSlideContent(slide: HeroSlide, onClick: () -> Unit) {
    Box(modifier = Modifier
        .fillMaxSize()
        .clickable(onClick = onClick)) {
        LioraProductImage(
            imageUrl = slide.imageUrl,
            contentDescription = slide.title,
            modifier = Modifier.fillMaxSize()
        )
        // Degradado para que el texto blanco se lea sobre cualquier foto.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.7f)),
                        startY = 250f
                    )
                )
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 20.dp, end = 20.dp, bottom = 44.dp)
        ) {
            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.primary) {
                Text(
                    text = stringResource(
                        if (slide.isCourse) R.string.home_badge_course else R.string.home_badge_product
                    ).uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = slide.title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (slide.subtitle.isNotBlank()) {
                Text(
                    text = slide.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.85f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.height(12.dp))
            Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.primary) {
                Text(
                    text = stringResource(
                        if (slide.isCourse) R.string.home_hero_view_course else R.string.home_hero_view_product
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                )
            }
        }
    }
}

@Composable
private fun CarouselArrow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    modifier: Modifier,
    onClick: () -> Unit
) {
    FilledIconButton(
        onClick = onClick,
        modifier = modifier.size(36.dp),
        colors = IconButtonDefaults.filledIconButtonColors(containerColor = Color.White.copy(alpha = 0.4f))
    ) {
        Icon(icon, contentDescription = description, tint = Color.White)
    }
}

// --- Prendas ---

@Composable
private fun GarmentsSection(
    products: UiState<List<Product>>,
    addingProductId: Long?,
    onSeeAll: () -> Unit,
    onProductClick: (Long) -> Unit,
    onAddProduct: (Product) -> Unit,
    onRetry: () -> Unit
) {
    Column {
        SectionHeader(
            eyebrow = stringResource(R.string.home_garments_eyebrow),
            title = stringResource(R.string.home_garments_title),
            actionLabel = stringResource(R.string.home_see_all),
            onAction = onSeeAll
        )
        Spacer(Modifier.height(12.dp))
        when (products) {
            is UiState.Loading -> Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp),
                contentAlignment = Alignment.Center
            ) { CircularProgressIndicator() }

            is UiState.Error -> SectionError(onRetry = onRetry)

            is UiState.Success -> {
                // Sin prendas la sección se omite en vez de mostrar un carril vacío.
                if (products.data.isNotEmpty()) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(products.data, key = { it.id }) { product ->
                            ProductCard(
                                product = product,
                                isAdding = addingProductId == product.id,
                                onClick = { onProductClick(product.id) },
                                onAdd = { onAddProduct(product) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProductCard(
    product: Product,
    isAdding: Boolean,
    onClick: () -> Unit,
    onAdd: () -> Unit
) {
    ElevatedCard(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 3.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.width(190.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            LioraProductImage(
                imageUrl = product.coverUrl,
                contentDescription = product.name,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.85f)
                    .clip(RoundedCornerShape(14.dp))
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.home_product_label),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = product.name,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = product.formattedPrice(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f, fill = false),
                    maxLines = 1
                )
                FilledIconButton(
                    onClick = onAdd,
                    enabled = product.stock > 0 && !isAdding,
                    modifier = Modifier.size(40.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    if (isAdding) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(
                            Icons.Default.Add,
                            contentDescription = stringResource(R.string.home_add_product, product.name)
                        )
                    }
                }
            }
        }
    }
}

// --- Bloques de diseño fijo ---

@Composable
private fun CustomOrderRow(onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 2.dp,
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.home_custom_order),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f)
            )
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
        }
    }
}

@Composable
private fun PromoCard(onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f),
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surface) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Box(
                            Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF1FA463))
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.home_promo_badge).uppercase(),
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surface) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Icon(Icons.Default.Schedule, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.home_promo_days), style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = stringResource(R.string.home_promo_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.home_promo_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = onClick,
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF1E1D1D),
                    contentColor = Color.White
                ),
                modifier = Modifier.align(Alignment.End)
            ) {
                Text(stringResource(R.string.home_promo_cta), fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

// --- Academia ---

@Composable
private fun AcademySection(
    courses: UiState<List<CourseUi>>,
    onGoToCourses: () -> Unit,
    onRetry: () -> Unit
) {
    Column {
        SectionHeader(
            eyebrow = stringResource(R.string.home_academy_eyebrow),
            title = stringResource(R.string.home_academy_title),
            actionLabel = null,
            onAction = {}
        )
        Spacer(Modifier.height(12.dp))
        when (courses) {
            is UiState.Loading -> Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp),
                contentAlignment = Alignment.Center
            ) { CircularProgressIndicator() }

            is UiState.Error -> SectionError(onRetry = onRetry)

            is UiState.Success -> {
                // Se destaca el primer curso del catálogo.
                courses.data.firstOrNull()?.let { course ->
                    FeaturedCourseCard(course = course, onGoToCourses = onGoToCourses)
                }
            }
        }
    }
}

@Composable
private fun FeaturedCourseCard(course: CourseUi, onGoToCourses: () -> Unit) {
    ElevatedCard(
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 3.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Box {
                LioraProductImage(
                    imageUrl = course.thumbnailUrl,
                    contentDescription = course.title,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1.5f)
                        .clip(RoundedCornerShape(18.dp))
                )
                val lessons = stringResource(R.string.courses_lessons_count, course.lessonCount)
                val meta = course.level?.let {
                    stringResource(R.string.home_course_meta, lessons, stringResource(it.labelRes()))
                } ?: lessons
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                ) {
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.Black,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = course.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Spacer(Modifier.width(8.dp))
                Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                    Text(
                        text = stringResource(R.string.home_course_online),
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = course.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(14.dp))
            Button(
                onClick = onGoToCourses,
                shape = RoundedCornerShape(24.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text(stringResource(R.string.home_go_to_courses), fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.width(8.dp))
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
            }
        }
    }
}

// --- Comunes ---

@Composable
private fun SectionHeader(
    eyebrow: String,
    title: String,
    actionLabel: String?,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier
            .padding(horizontal = 20.dp)
            .fillMaxWidth(),
        verticalAlignment = Alignment.Bottom
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = eyebrow.uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(text = title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
        if (actionLabel != null) {
            TextButton(onClick = onAction) {
                Text(actionLabel, color = MaterialTheme.colorScheme.onBackground)
            }
        }
    }
}

@Composable
private fun SectionError(onRetry: () -> Unit) {
    Row(
        modifier = Modifier
            .padding(horizontal = 20.dp)
            .fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(R.string.home_section_error),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.weight(1f)
        )
        TextButton(onClick = onRetry) { Text(stringResource(R.string.retry)) }
    }
}

private const val AUTO_ADVANCE_MS = 5000L
