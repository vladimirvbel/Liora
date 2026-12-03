package com.losindomables.liora.ui.seller

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.losindomables.liora.ui.components.LioraPrimaryButton
import com.losindomables.liora.ui.components.RolePlaceholderScreen

@Composable
fun SellerDashboardScreen(
    onLogoutClick: () -> Unit,
    onNavigateToNewProduct: () -> Unit,
    onNavigateToNewCourse: () -> Unit
) {
    RolePlaceholderScreen(
        title = "Panel Vendedor",
        subtitle = "Gestión de productos (pendiente de diseño)",
        onLogoutClick = onLogoutClick
    ) {
        LioraPrimaryButton(text = "Nuevo Producto", onClick = onNavigateToNewProduct)
        Spacer(modifier = Modifier.height(8.dp))
        LioraPrimaryButton(text = "Nuevo Curso/Lección", onClick = onNavigateToNewCourse)
    }
}
