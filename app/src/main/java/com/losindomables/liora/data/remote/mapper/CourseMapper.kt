package com.losindomables.liora.data.remote.mapper

import com.losindomables.liora.courses.domain.Course
import com.losindomables.liora.courses.domain.CourseLevel
import com.losindomables.liora.courses.domain.Lesson
import com.losindomables.liora.data.remote.dto.CourseDetailDto
import com.losindomables.liora.data.remote.dto.CourseDto
import com.losindomables.liora.data.remote.dto.LessonDto
import com.losindomables.liora.data.remote.dto.LessonSummaryDto
import java.math.BigDecimal
import java.util.Locale

/** Convierte los DTOs del backend (`CourseResponse`, `LessonResponse`...) al dominio. */
class CourseMapper {

    /** Tarjeta de listado (C-01 / C-06): sin lecciones, solo el conteo. */
    fun toDomain(dto: CourseDto): Course = Course(
        id = dto.id?.toString().orEmpty(),
        title = dto.title.orEmpty(),
        description = dto.description.orEmpty(),
        thumbnailUrl = dto.coverUrl?.let(::ensureHttps),
        instructorName = dto.sellerName ?: DEFAULT_INSTRUCTOR,
        level = CourseLevel.fromApi(dto.level),
        lessons = emptyList(),
        lessonCount = (dto.lessonsCount ?: 0L).toInt(),
        price = money(dto.price),
        currency = dto.currency ?: DEFAULT_CURRENCY
    )

    /** Detalle (C-02) combinado con las lecciones del curso (L-01), ya ordenadas. */
    fun toDomain(dto: CourseDetailDto, lessons: List<LessonSummaryDto>): Course {
        val courseId = dto.id?.toString().orEmpty()
        val mapped = lessons.map { toDomain(it, courseId) }.sortedBy { it.order }
        return Course(
            id = courseId,
            title = dto.title.orEmpty(),
            description = dto.description.orEmpty(),
            thumbnailUrl = dto.coverUrl?.let(::ensureHttps),
            instructorName = dto.sellerName ?: DEFAULT_INSTRUCTOR,
            level = CourseLevel.fromApi(dto.level),
            lessons = mapped,
            lessonCount = mapped.size,
            price = money(dto.price),
            currency = dto.currency ?: DEFAULT_CURRENCY
        )
    }

    /** Lección sin video: la URL firmada caduca, así que se pide aparte con [toDomain] de `LessonDto`. */
    fun toDomain(dto: LessonSummaryDto, courseId: String): Lesson = Lesson(
        id = dto.id?.toString().orEmpty(),
        courseId = dto.courseId?.toString() ?: courseId,
        title = dto.title.orEmpty(),
        description = dto.description.orEmpty(),
        videoUrl = null,
        order = dto.orderIndex ?: 0,
        durationLabel = formatDuration(dto.durationSeconds)
    )

    /** Lección completa (L-03) con la URL firmada del video. */
    fun toDomain(dto: LessonDto): Lesson = Lesson(
        id = dto.id?.toString().orEmpty(),
        courseId = dto.courseId?.toString().orEmpty(),
        title = dto.title.orEmpty(),
        description = dto.description.orEmpty(),
        videoUrl = dto.video?.url?.let(::ensureHttps),
        order = dto.orderIndex ?: 0,
        durationLabel = formatDuration(dto.durationSeconds)
    )

    private fun formatDuration(seconds: Int?): String {
        if (seconds == null || seconds <= 0) return ""
        val h = seconds / 3600
        val m = (seconds % 3600) / 60
        val s = seconds % 60
        return if (h > 0) String.format(Locale.US, "%d:%02d:%02d", h, m, s)
        else String.format(Locale.US, "%d:%02d", m, s)
    }

    private fun ensureHttps(url: String): String =
        if (url.startsWith("http://")) url.replaceFirst("http://", "https://") else url

    /** El backend manda el dinero como texto ("499.00"). */
    private fun money(value: String?): BigDecimal = value?.trim()?.toBigDecimalOrNull() ?: BigDecimal.ZERO

    private companion object {
        const val DEFAULT_INSTRUCTOR = "Instructor"
        const val DEFAULT_CURRENCY = "MXN"
    }
}
