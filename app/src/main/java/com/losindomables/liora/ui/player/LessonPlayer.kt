package com.losindomables.liora.ui.player

import kotlinx.coroutines.flow.StateFlow

/**
 * Abstracción del reproductor de video para lecciones (OCP / DIP).
 * Desacopla ViewModels y pantallas Compose de la librería concreta de reproducción.
 */
interface LessonPlayer {
    val isPlaying: StateFlow<Boolean>
    val currentPositionMs: StateFlow<Long>
    val durationMs: StateFlow<Long>
    val isBuffering: StateFlow<Boolean>
    val hasError: StateFlow<Boolean>

    fun prepare(url: String, startPositionMs: Long = 0L)
    fun play()
    fun pause()
    fun seekTo(positionMs: Long)
    fun release()
}
