package com.losindomables.liora.courses.domain

/**
 * Modelo de dominio inmutable para un curso publicado.
 *
 * [lessons] puede venir vacío en listados (el backend solo manda el conteo); [lessonCount]
 * es la fuente para mostrar "N lecciones" en las tarjetas.
 */
data class Course(
    val id: String,
    val title: String,
    val description: String,
    val thumbnailUrl: String?,
    val instructorName: String,
    val level: CourseLevel? = null,
    val lessons: List<Lesson> = emptyList(),
    val progressPercent: Int = 0,
    val lessonCount: Int = lessons.size
)
