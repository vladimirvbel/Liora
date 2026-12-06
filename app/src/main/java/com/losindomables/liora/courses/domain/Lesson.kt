package com.losindomables.liora.courses.domain

/**
 * Modelo de dominio inmutable para una lección de video perteneciente a un curso.
 */
data class Lesson(
    val id: String,
    val courseId: String,
    val title: String,
    val description: String,
    val videoUrl: String?,
    val order: Int,
    val durationLabel: String = ""
)
