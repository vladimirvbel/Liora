package com.losindomables.liora.ui.seller

import androidx.compose.runtime.Composable
import com.losindomables.liora.ui.components.RolePlaceholderScreen

@Composable
fun SellerDashboardScreen(onLogoutClick: () -> Unit) =
    RolePlaceholderScreen("Panel Vendedor", "Gestión de productos (pendiente de diseño)", onLogoutClick)
