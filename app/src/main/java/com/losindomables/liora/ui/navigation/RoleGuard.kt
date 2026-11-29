package com.losindomables.liora.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.losindomables.liora.domain.model.Role

@Composable
fun RoleGuard(
    allowed: Set<Role>,
    currentRole: Role?,
    onDenied: () -> Unit,
    content: @Composable () -> Unit,
) {
    if (currentRole != null && currentRole in allowed) {
        content()
    } else {
        LaunchedEffect(currentRole) { onDenied() }
    }
}
