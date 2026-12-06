package com.losindomables.liora.courses.data

import com.losindomables.liora.courses.domain.Course

/**
 * Contrato de acceso a datos de cursos y sus lecciones.
 */
interface CourseRepository {
    suspend fun getCourses(): Result<List<Course>>
    suspend fun getCourse(courseId: String): Result<Course>
}
