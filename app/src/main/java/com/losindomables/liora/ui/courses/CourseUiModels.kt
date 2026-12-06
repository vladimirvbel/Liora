package com.losindomables.liora.ui.courses

import com.losindomables.liora.courses.domain.Course
import com.losindomables.liora.courses.domain.Lesson
import com.losindomables.liora.domain.model.AppError

/**
 * Modelo de UI inmutable para mostrar una tarjeta de curso en la lista.
 */
data class CourseUi(
    val id: String,
    val title: String,
    val description: String,
    val thumbnailUrl: String?,
    val instructorName: String,
    val lessonCount: Int
)

/**
 * Modelo de UI inmutable para una lección dentro del reproductor.
 */
data class LessonUi(
    val id: String,
    val title: String,
    val description: String,
    val videoUrl: String,
    val order: Int,
    val durationLabel: String
)

/**
 * Estado inmutable del contenido cargado para la pantalla de reproducción de un curso.
 */
data class LessonPlayerContentUi(
    val courseTitle: String,
    val lessons: List<LessonUi>,
    val selectedLessonId: String?,
    val initialPositionMs: Long = 0L
) {
    val selectedLesson: LessonUi?
        get() = lessons.firstOrNull { it.id == selectedLessonId } ?: lessons.firstOrNull()
}

fun Course.toUi(): CourseUi = CourseUi(
    id = id,
    title = title,
    description = description,
    thumbnailUrl = thumbnailUrl,
    instructorName = instructorName,
    lessonCount = lessons.size
)

fun Lesson.toUi(): LessonUi = LessonUi(
    id = id,
    title = title,
    description = description,
    videoUrl = videoUrl,
    order = order,
    durationLabel = durationLabel
)

internal fun Throwable.toCourseAppError(): AppError =
    if (message?.contains("no encontrado", ignoreCase = true) == true) {
        AppError.NotFound
    } else {
        AppError.NetworkError(message)
    }
