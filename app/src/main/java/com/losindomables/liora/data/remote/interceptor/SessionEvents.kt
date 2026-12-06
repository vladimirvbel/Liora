package com.losindomables.liora.data.remote.interceptor

import kotlinx.coroutines.flow.SharedFlow

/**
 * Permite emitir y observar eventos globales de sesión, aislando los interceptores de la UI.
 */
interface SessionEvents {
    val events: SharedFlow<SessionEvent>
    fun emit(event: SessionEvent)
}
