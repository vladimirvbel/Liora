package com.losindomables.liora.data.remote.mapper

import com.losindomables.liora.courses.domain.Course
import com.losindomables.liora.courses.domain.Lesson
import com.losindomables.liora.data.remote.dto.CourseDto
import com.losindomables.liora.data.remote.dto.LessonDto

class CourseMapper {

    fun toDomain(dto: CourseDto): Course {
        val thumbnailUrl = dto.thumbnailUrl?.let { ensureHttps(it) }

        val lessons = dto.lessons?.map { toDomain(it, dto.id) }
            ?.sortedBy { it.order }
            ?: emptyList()

        return Course(
            id = dto.id,
            title = dto.title,
            description = dto.description,
            thumbnailUrl = thumbnailUrl,
            instructorName = dto.instructorName ?: "Instructor",
            lessons = lessons,
            progressPercent = 0
        )
    }

    private fun toDomain(dto: LessonDto, courseId: String): Lesson {
        val videoUrl = dto.videoUrl?.let { ensureHttps(it) }

        return Lesson(
            id = dto.id,
            courseId = dto.courseId ?: courseId,
            title = dto.title,
            description = dto.description ?: "",
            videoUrl = videoUrl,
            order = dto.order,
            durationLabel = "" // Add appropriate formatting if duration is available in the DTO
        )
    }

    private fun ensureHttps(url: String): String {
        return if (url.startsWith("http://")) {
            url.replaceFirst("http://", "https://")
        } else {
            url
        }
    }
}