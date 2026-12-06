package com.losindomables.liora.data.remote.interceptor

/**
 * Eventos relacionados con el estado de la sesión, originados típicamente desde
 * la capa de red al detectar tokens inválidos.
 */
sealed interface SessionEvent {
    data object LoggedOut : SessionEvent
}
