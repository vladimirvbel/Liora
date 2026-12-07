package com.losindomables.liora.ui.courses

import com.losindomables.liora.courses.domain.Course
import com.losindomables.liora.courses.domain.CourseLevel
import com.losindomables.liora.courses.domain.Lesson
import com.losindomables.liora.ui.cart.formatMoney
import com.losindomables.liora.domain.model.AppError
import com.losindomables.liora.domain.error.AppError as DomainAppError

/**
 * Filtro de pestañas en la pantalla "Mis cursos".
 */
enum class CourseFilter {
    IN_PROGRESS,
    COMPLETED
}

/**
 * Modelo de UI inmutable para mostrar una tarjeta de curso en la lista.
 */
data class CourseUi(
    val id: String,
    val title: String,
    val description: String,
    val thumbnailUrl: String?,
    val instructorName: String,
    val lessonCount: Int,
    val progressPercent: Int = 0,
    val level: CourseLevel? = null,
    /** Precio ya formateado ("$499.00 MXN"); vacío si es gratis. */
    val priceLabel: String = "",
    val isFree: Boolean = false
) {
    val isCompleted: Boolean get() = progressPercent >= 100
}

/**
 * Modelo de UI inmutable para una lección dentro del reproductor.
 */
data class LessonUi(
    val id: String,
    val title: String,
    val description: String,
    val videoUrl: String?,
    val order: Int,
    val durationLabel: String
)

/**
 * Modelo de UI inmutable para una pregunta del foro del curso.
 */
data class CourseQuestionUi(
    val id: String,
    val authorHandle: String,
    val timeAgo: String,
    val question: String,
    val tutorRepliesCount: Int
)

/**
 * Estado inmutable del contenido cargado para la pantalla de reproducción de un curso.
 */
data class LessonPlayerContentUi(
    val courseTitle: String,
    val lessons: List<LessonUi>,
    val selectedLessonId: String?,
    val initialPositionMs: Long = 0L,
    val forumQuestions: List<CourseQuestionUi> = defaultForumQuestions(),
    val totalForumQuestionsCount: Int = 18
) {
    val selectedLesson: LessonUi?
        get() = lessons.firstOrNull { it.id == selectedLessonId } ?: lessons.firstOrNull()

    val progressPercent: Int
        get() {
            if (lessons.isEmpty()) return 0
            val activeIndex = lessons.indexOfFirst { it.id == selectedLesson?.id }.coerceAtLeast(0)
            return (((activeIndex + 1) * 100f) / lessons.size).toInt().coerceIn(0, 100)
        }
}

private fun defaultForumQuestions(): List<CourseQuestionUi> = listOf(
    CourseQuestionUi(
        id = "q-1",
        authorHandle = "@maria_cv",
        timeAgo = "hace 24 min",
        question = "Tengo problemas con el entalle trasero ¿cómo ajusto la pinza de entalle ?",
        tutorRepliesCount = 2
    )
)

fun Course.toUi(): CourseUi = CourseUi(
    id = id,
    title = title,
    description = description,
    thumbnailUrl = thumbnailUrl,
    instructorName = instructorName,
    lessonCount = lessonCount,
    progressPercent = progressPercent.coerceIn(0, 100),
    level = level,
    priceLabel = if (isFree) "" else price.formatMoney(currency),
    isFree = isFree
)

fun Lesson.toUi(): LessonUi = LessonUi(
    id = id,
    title = title,
    description = description,
    videoUrl = videoUrl,
    order = order,
    durationLabel = durationLabel
)

internal fun Throwable.toCourseAppError(): AppError {
    return when (this) {
        is DomainAppError.NotFound -> AppError.NotFound
        is DomainAppError.Network -> AppError.NetworkError(this.message)
        is DomainAppError.Server -> AppError.ServerError(this.code, this.message)
        is DomainAppError.Unauthorized -> AppError.ServerError(401, this.message)
        is DomainAppError.Forbidden -> AppError.Forbidden
        is DomainAppError.Unknown -> AppError.UnknownError(this.message)
        else -> if (message?.contains("no encontrado", ignoreCase = true) == true) {
            AppError.NotFound
        } else {
            AppError.NetworkError(message)
        }
    }
}
