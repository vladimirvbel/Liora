package com.losindomables.liora.ui.admin

import androidx.compose.runtime.Composable
import com.losindomables.liora.ui.components.RolePlaceholderScreen

@Composable
fun AdminDashboardScreen(onLogoutClick: () -> Unit) =
    RolePlaceholderScreen("Panel Admin", "Administración del sistema (pendiente de diseño)", onLogoutClick)
