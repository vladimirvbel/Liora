package com.losindomables.liora.ui.home

import androidx.compose.runtime.Composable
import com.losindomables.liora.ui.components.RolePlaceholderScreen

@Composable
fun CustomerHomeScreen(onLogoutClick: () -> Unit) =
    RolePlaceholderScreen("Inicio", "Panel de cliente (pendiente de diseño)", onLogoutClick)
