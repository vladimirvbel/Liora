package com.losindomables.liora.courses.data

import com.losindomables.liora.courses.domain.Course
import com.losindomables.liora.courses.domain.Lesson
import kotlinx.coroutines.delay

/**
 * Repositorio de prueba en memoria con cursos y lecciones de costura con videos HTTPS de muestra.
 * Se reemplazará por RemoteCourseRepository en [com.losindomables.liora.di.AppContainer] al integrar #20/#33.
 */
class FakeCourseRepository : CourseRepository {

    enum class Mode {
        NORMAL, EMPTY, ERROR
    }

    var mode: Mode = Mode.NORMAL

    private val sampleVideoUrl1 =
        "https://storage.googleapis.com/exoplayer-test-media-0/BigBuckBunny_320x180.mp4"
    private val sampleVideoUrl2 =
        "https://storage.googleapis.com/exoplayer-test-media-1/mp4/dizzy-with-tx3g.mp4"
    private val sampleVideoUrl3 =
        "https://storage.googleapis.com/exoplayer-test-media-1/mp4/frame-counter-one-hour.mp4"

    private val fakeCourses = listOf(
        Course(
            id = "course-1",
            title = "Curso de costura de patrones básicos",
            description = "Costura de Patrones Básicos, domina la costura de Patrones Básicos.",
            thumbnailUrl = "https://images.unsplash.com/photo-1558769132-cb1aea458c5e?auto=format&fit=crop&w=800&q=80",
            instructorName = "Atelier Liora",
            progressPercent = 65,
            lessons = listOf(
                Lesson(
                    id = "c1-l2",
                    courseId = "course-1",
                    title = "Corte y Confección",
                    description = "Toma de medidas y corte preciso sobre tela.",
                    videoUrl = sampleVideoUrl2,
                    order = 2,
                    durationLabel = "24 min"
                ),
                Lesson(
                    id = "c1-l1",
                    courseId = "course-1",
                    title = "Herramientas y Materiales",
                    description = "Reglas curvas, papel trazo, alfileres y preparación de mesa.",
                    videoUrl = sampleVideoUrl1,
                    order = 1,
                    durationLabel = "12 min"
                ),
                Lesson(
                    id = "c1-l3",
                    courseId = "course-1",
                    title = "Ensamblaje y Costura recta",
                    description = "Unión de piezas y acabados limpios en máquina.",
                    videoUrl = sampleVideoUrl3,
                    order = 3,
                    durationLabel = "30 min"
                )
            )
        ),
        Course(
            id = "course-2",
            title = "Aprende costura en máquina",
            description = "Iniciación a la Costura a Máquina y acabados profesionales.",
            thumbnailUrl = "https://images.unsplash.com/photo-1605289355680-75fb41239154?auto=format&fit=crop&w=800&q=80",
            instructorName = "Sofía Méndez",
            progressPercent = 65,
            lessons = listOf(
                Lesson(
                    id = "c2-l1",
                    courseId = "course-2",
                    title = "Enhebrado y ajuste de tensión",
                    description = "Configura aguja, bobina e hilo superior sin enredos.",
                    videoUrl = sampleVideoUrl1,
                    order = 1,
                    durationLabel = "15 min"
                ),
                Lesson(
                    id = "c2-l2",
                    courseId = "course-2",
                    title = "Costura francesa y sobrehilado",
                    description = "Acabados profesionales por el revés para telas delicadas.",
                    videoUrl = sampleVideoUrl2,
                    order = 2,
                    durationLabel = "20 min"
                ),
                Lesson(
                    id = "c2-l3",
                    courseId = "course-2",
                    title = "Colocación de cierre invisible",
                    description = "Técnica precisa usando prensatelas para cierre invisible.",
                    videoUrl = sampleVideoUrl3,
                    order = 3,
                    durationLabel = "25 min"
                )
            )
        ),
        Course(
            id = "course-3",
            title = "Costura de Prendas para Niños",
            description = "Costura prendas para niños. Patrones cómodos y confección paso a paso.",
            thumbnailUrl = "https://images.unsplash.com/photo-1595777457583-95e059d581b8?auto=format&fit=crop&w=800&q=80",
            instructorName = "Valentina Cruz",
            progressPercent = 0,
            lessons = listOf(
                Lesson(
                    id = "c3-l1",
                    courseId = "course-3",
                    title = "Selección de telas suaves y seguras",
                    description = "Cómo elegir algodón y lino para prendas infantiles.",
                    videoUrl = sampleVideoUrl1,
                    order = 1,
                    durationLabel = "14 min"
                ),
                Lesson(
                    id = "c3-l2",
                    courseId = "course-3",
                    title = "Armado de vestido infantil",
                    description = "Unión de canesú, fruncido y costuras reforzadas.",
                    videoUrl = sampleVideoUrl2,
                    order = 2,
                    durationLabel = "22 min"
                ),
                Lesson(
                    id = "c3-l3",
                    courseId = "course-3",
                    title = "Dobladillo y terminaciones finales",
                    description = "Acabados resistentes al lavado y planchado final.",
                    videoUrl = sampleVideoUrl3,
                    order = 3,
                    durationLabel = "18 min"
                )
            )
        )
    )

    override suspend fun getCourses(): Result<List<Course>> {
        delay(350)
        return when (mode) {
            Mode.NORMAL -> Result.success(fakeCourses)
            Mode.EMPTY -> Result.success(emptyList())
            Mode.ERROR -> Result.failure(Exception("Error de conexión al cargar cursos"))
        }
    }

    override suspend fun getPublishedCourses(
        page: Int,
        size: Int,
        search: String?,
        level: com.losindomables.liora.courses.domain.CourseLevel?
    ): Result<com.losindomables.liora.catalog.domain.PagedResult<Course>> {
        delay(350)
        return when (mode) {
            Mode.NORMAL -> {
                val filtered = fakeCourses.filter { course ->
                    val matchesSearch = search.isNullOrBlank() ||
                        course.title.contains(search, ignoreCase = true)
                    val matchesLevel = level == null || course.level == level
                    matchesSearch && matchesLevel
                }
                Result.success(
                    com.losindomables.liora.catalog.domain.PagedResult(
                        filtered, 0, filtered.size, filtered.size.toLong(), 1, true
                    )
                )
            }
            Mode.EMPTY -> Result.success(
                com.losindomables.liora.catalog.domain.PagedResult(emptyList(), 0, size, 0L, 0, true)
            )
            Mode.ERROR -> Result.failure(Exception("Error de conexión al cargar cursos"))
        }
    }

    override suspend fun getCourse(courseId: String): Result<Course> {
        delay(350)
        if (mode == Mode.ERROR) {
            return Result.failure(Exception("Error de conexión al cargar el curso"))
        }
        val course = fakeCourses.find { it.id == courseId }
        return if (course != null) {
            Result.success(course)
        } else {
            Result.failure(Exception("Curso no encontrado"))
        }
    }
}
