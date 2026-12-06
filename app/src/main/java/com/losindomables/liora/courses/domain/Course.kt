package com.losindomables.liora.courses.domain

/**
 * Modelo de dominio inmutable para un curso publicado.
 */
data class Course(
    val id: String,
    val title: String,
    val description: String,
    val thumbnailUrl: String?,
    val instructorName: String,
    val lessons: List<Lesson> = emptyList(),
    val progressPercent: Int = 0
)
