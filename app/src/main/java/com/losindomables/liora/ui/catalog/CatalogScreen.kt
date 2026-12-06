package com.losindomables.liora.ui.catalog

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.losindomables.liora.R
import com.losindomables.liora.catalog.domain.Product
import com.losindomables.liora.ui.common.UiState
import com.losindomables.liora.ui.common.components.EmptyView
import com.losindomables.liora.ui.common.components.ErrorView
import com.losindomables.liora.ui.common.components.LoadingView
import com.losindomables.liora.ui.components.ProductCard

@Composable
fun CatalogScreen(
    viewModel: CatalogViewModel,
    onProductClick: (Long) -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val isServerWakingUp by viewModel.isServerWakingUp.collectAsStateWithLifecycle()

    CatalogScreenContent(
        uiState = uiState,
        isRefreshing = isRefreshing,
        isServerWakingUp = isServerWakingUp,
        onProductClick = onProductClick,
        onRefresh = viewModel::refresh,
        onRetry = viewModel::retry
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CatalogScreenContent(
    uiState: UiState<List<Product>>,
    isRefreshing: Boolean = false,
    isServerWakingUp: Boolean = false,
    onProductClick: (Long) -> Unit = {},
    onRefresh: () -> Unit = {},
    onRetry: () -> Unit = {}
) {
    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize()
    ) {
        when (uiState) {
            is UiState.Loading -> LoadingView(
                message = if (isServerWakingUp) stringResource(R.string.server_waking_up) else null
            )
            is UiState.Error -> ErrorView(error = uiState.error, onRetry = onRetry)
            is UiState.Success -> {
                if (uiState.data.isEmpty()) {
                    EmptyView(message = stringResource(R.string.catalog_empty))
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(160.dp),
                        contentPadding = PaddingValues(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(
                            items = uiState.data,
                            key = { it.id }
                        ) { product ->
                            ProductCard(
                                product = product,
                                onClick = { onProductClick(product.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}
