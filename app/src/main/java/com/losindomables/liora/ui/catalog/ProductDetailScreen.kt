package com.losindomables.liora.ui.catalog

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.losindomables.liora.R
import com.losindomables.liora.catalog.domain.Product
import com.losindomables.liora.catalog.domain.formattedPrice
import com.losindomables.liora.ui.cart.AddToCartViewModel
import com.losindomables.liora.ui.cart.toCartErrorMessage
import com.losindomables.liora.ui.common.UiState
import com.losindomables.liora.ui.common.components.ErrorView
import com.losindomables.liora.ui.common.components.LoadingView
import com.losindomables.liora.ui.components.LioraProductImage
import com.losindomables.liora.ui.components.ZoomableImageDialog
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductDetailScreen(
    viewModel: ProductDetailViewModel,
    addToCartViewModel: AddToCartViewModel,
    onBack: () -> Unit,
    onGoToCart: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isServerWakingUp by viewModel.isServerWakingUp.collectAsStateWithLifecycle()
    val isAdding by addToCartViewModel.isAdding.collectAsStateWithLifecycle()
    val addEvent by addToCartViewModel.event.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedSize by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(addEvent?.id) {
        val event = addEvent ?: return@LaunchedEffect
        val messageText = if (event.error != null) {
            event.error.toCartErrorMessage(context)
        } else {
            context.getString(event.textRes)
        }
        val result = snackbarHostState.showSnackbar(
            message = messageText,
            actionLabel = if (event.success) context.getString(R.string.cart_open) else null,
            duration = SnackbarDuration.Short
        )
        if (result == SnackbarResult.ActionPerformed) onGoToCart()
        addToCartViewModel.onEventShown()
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Detalle de Producto",
                        fontWeight = FontWeight.Medium
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Regresar"
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onGoToCart) {
                        Icon(
                            imageVector = Icons.Default.ShoppingCart,
                            contentDescription = stringResource(R.string.cart_open)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                    navigationIconContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        },
        bottomBar = {
            val product = (uiState as? UiState.Success)?.data
            if (product != null) {
                val needsSize = product.sizes.isNotEmpty()
                Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 12.dp) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                            .padding(16.dp)
                    ) {
                        Button(
                            onClick = {
                                // Sin talla el backend responde 400 INVALID_CART_ITEM; avisamos antes.
                                if (needsSize && selectedSize == null) {
                                    scope.launch {
                                        snackbarHostState.showSnackbar(
                                            context.getString(R.string.cart_select_size_first)
                                        )
                                    }
                                } else {
                                    addToCartViewModel.addProduct(product.id, selectedSize)
                                }
                            },
                            enabled = product.stock > 0 && !isAdding,
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                        ) {
                            if (isAdding) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            } else {
                                Text(
                                    text = stringResource(R.string.cart_add_to_cart),
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { paddingValues ->
        ProductDetailScreenContent(
            uiState = uiState,
            isServerWakingUp = isServerWakingUp,
            selectedSize = selectedSize,
            onSizeSelected = { selectedSize = it },
            onRetry = viewModel::retry,
            modifier = Modifier.padding(paddingValues)
        )
    }
}

/** Sin talla el backend responde 400 INVALID_CART_ITEM; avisamos antes de pedir. */
@Composable
fun ProductDetailScreenContent(
    modifier: Modifier = Modifier,
    uiState: UiState<Product>,
    isServerWakingUp: Boolean = false,
    selectedSize: String? = null,
    onSizeSelected: (String?) -> Unit = {},
    onRetry: () -> Unit = {}
) {
    var selectedImageForZoom by remember { mutableStateOf<String?>(null) }

    if (selectedImageForZoom != null) {
        ZoomableImageDialog(
            imageUrl = selectedImageForZoom!!,
            onDismiss = { selectedImageForZoom = null }
        )
    }

    when (uiState) {
        is UiState.Loading -> LoadingView(
            message = if (isServerWakingUp) stringResource(R.string.server_waking_up) else null,
            modifier = modifier
        )
        is UiState.Error -> ErrorView(error = uiState.error, onRetry = onRetry, modifier = modifier)
        is UiState.Success -> {
            val product = uiState.data
            val pagerState = rememberPagerState(pageCount = { product.images.size })

            Column(
                modifier = modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    if (product.images.isEmpty()) {
                        LioraProductImage(
                            imageUrl = null,
                            contentDescription = product.name,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(4f / 5f)
                        )
                    } else {
                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(4f / 5f)
                        ) { page ->
                            val imageUrl = product.images[page].url
                            LioraProductImage(
                                imageUrl = imageUrl,
                                contentDescription = product.name,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clickable {
                                        selectedImageForZoom = imageUrl
                                    }
                            )
                        }
                    }

                    if (product.images.size > 1) {
                        Row(
                            Modifier
                                .wrapContentHeight()
                                .fillMaxWidth()
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 16.dp),
                            horizontalArrangement = Arrangement.Center
                        ) {
                            repeat(pagerState.pageCount) { iteration ->
                                val color = if (pagerState.currentPage == iteration) 
                                    MaterialTheme.colorScheme.primary 
                                else 
                                    Color.White.copy(alpha = 0.5f)
                                
                                Box(
                                    modifier = Modifier
                                        .padding(2.dp)
                                        .clip(CircleShape)
                                        .background(color)
                                        .size(8.dp)
                                )
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = product.name,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Normal,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = product.formattedPrice(),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    if (product.stock == 0) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = MaterialTheme.shapes.small
                        ) {
                            Text(
                                text = stringResource(R.string.product_out_of_stock),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                    }

                    if (product.sizes.isNotEmpty()) {
                        Text(
                            text = stringResource(R.string.product_sizes),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            product.sizes.forEach { size ->
                                val isSelected = selectedSize == size
                                Surface(
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.clickable {
                                        onSizeSelected(if (isSelected) null else size)
                                    }
                                ) {
                                    Text(
                                        text = size,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                    }

                    Text(
                        text = product.description,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Light,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(32.dp))
                }
            }
        }
    }
}
