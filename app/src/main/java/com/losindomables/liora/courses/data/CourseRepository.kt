package com.losindomables.liora.courses.data

import com.losindomables.liora.catalog.domain.PagedResult
import com.losindomables.liora.courses.domain.Course
import com.losindomables.liora.courses.domain.CourseAccess
import com.losindomables.liora.courses.domain.CourseLevel

/**
 * Contrato de acceso a datos de cursos y sus lecciones.
 */
interface CourseRepository {
    /** Mis cursos (C-06): los que creó el vendedor o en los que está inscrito el cliente. */
    suspend fun getCourses(): Result<List<Course>>

    /** Catálogo público (C-01): cursos publicados, visibles sin inscripción. */
    suspend fun getPublishedCourses(
        page: Int = 0,
        size: Int = 10,
        search: String? = null,
        level: CourseLevel? = null
    ): Result<PagedResult<Course>>

    /** Detalle con lecciones y video firmado; requiere token e inscripción (C-02 + L-01 + L-03). */
    suspend fun getCourse(courseId: String): Result<Course>

    /** Si el cliente ya tiene el curso, si puede comprarlo y si es gratis. */
    suspend fun getCourseAccess(courseId: String): Result<CourseAccess> =
        Result.failure(UnsupportedOperationException("getCourseAccess no implementado"))
}
