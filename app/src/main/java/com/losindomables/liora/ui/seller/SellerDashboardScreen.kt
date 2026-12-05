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
        title = "Panel Privado del Vendedor",
        subtitle = "Gestión de tus productos y cursos",
        onLogoutClick = onLogoutClick
    ) {
        LioraPrimaryButton(text = "Nueva Prenda", onClick = onNavigateToNewProduct)
        Spacer(modifier = Modifier.height(8.dp))
        LioraPrimaryButton(text = "Nuevo Curso", onClick = onNavigateToNewCourse)
    }
}
