package com.losindomables.liora.ui.navigation

import com.losindomables.liora.domain.model.Role

sealed interface SessionState {
    data object Loading : SessionState
    data object LoggedOut : SessionState
    data class LoggedIn(val role: Role) : SessionState
}
