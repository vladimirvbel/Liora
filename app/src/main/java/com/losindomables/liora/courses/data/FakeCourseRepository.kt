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

    private val sampleVideoUrl =
        "https://storage.googleapis.com/exoplayer-test-media-0/BigBuckBunny_320x180.mp4"

    private val fakeCourses = listOf(
        Course(
            id = "course-1",
            title = "Patronaje y Corte desde Cero",
            description = "Aprende a tomar medidas exactas y trazar tus primeros patrones base.",
            thumbnailUrl = "https://images.unsplash.com/photo-1558769132-cb1aea458c5e?auto=format&fit=crop&w=800&q=80",
            instructorName = "Atelier Liora",
            lessons = listOf(
                Lesson(
                    id = "c1-l2",
                    courseId = "course-1",
                    title = "Toma de medidas corporales",
                    description = "Guía práctica para medir contorno de busto, cintura y cadera.",
                    videoUrl = sampleVideoUrl,
                    order = 2,
                    durationLabel = "09:56"
                ),
                Lesson(
                    id = "c1-l1",
                    courseId = "course-1",
                    title = "Herramientas esenciales de patronaje",
                    description = "Reglas curvas, papel trazo, alfileres y preparación de mesa.",
                    videoUrl = sampleVideoUrl,
                    order = 1,
                    durationLabel = "09:56"
                ),
                Lesson(
                    id = "c1-l3",
                    courseId = "course-1",
                    title = "Trazado del corpiño base",
                    description = "Construye paso a paso tu plantilla base delantera y trasera.",
                    videoUrl = sampleVideoUrl,
                    order = 3,
                    durationLabel = "09:56"
                )
            )
        ),
        Course(
            id = "course-2",
            title = "Costura a Máquina para Principiantes",
            description = "Domina puntadas rectas, remates, tensiones y acabados limpios en tela.",
            thumbnailUrl = "https://images.unsplash.com/photo-1605289355680-75fb41239154?auto=format&fit=crop&w=800&q=80",
            instructorName = "Sofía Méndez",
            lessons = listOf(
                Lesson(
                    id = "c2-l1",
                    courseId = "course-2",
                    title = "Enhebrado y ajuste de tensión",
                    description = "Configura aguja, bobina e hilo superior sin enredos.",
                    videoUrl = sampleVideoUrl,
                    order = 1,
                    durationLabel = "09:56"
                ),
                Lesson(
                    id = "c2-l2",
                    courseId = "course-2",
                    title = "Costura francesa y sobrehilado",
                    description = "Acabados profesionales por el revés para telas delicadas.",
                    videoUrl = sampleVideoUrl,
                    order = 2,
                    durationLabel = "09:56"
                ),
                Lesson(
                    id = "c2-l3",
                    courseId = "course-2",
                    title = "Colocación de cierre invisible",
                    description = "Técnica precisa usando prensatelas para cierre invisible.",
                    videoUrl = sampleVideoUrl,
                    order = 3,
                    durationLabel = "09:56"
                )
            )
        ),
        Course(
            id = "course-3",
            title = "Confección de Vestido Wrap",
            description = "Diseña, corta y confecciona un vestido cruzado con caída fluida.",
            thumbnailUrl = "https://images.unsplash.com/photo-1595777457583-95e059d581b8?auto=format&fit=crop&w=800&q=80",
            instructorName = "Valentina Cruz",
            lessons = listOf(
                Lesson(
                    id = "c3-l1",
                    courseId = "course-3",
                    title = "Selección de tela y corte al bies",
                    description = "Cómo aprovechar la caída natural del lino y el crepé.",
                    videoUrl = sampleVideoUrl,
                    order = 1,
                    durationLabel = "09:56"
                ),
                Lesson(
                    id = "c3-l2",
                    courseId = "course-3",
                    title = "Armado de escote y cintas",
                    description = "Refuerzo con entretela y pespunte limpio en vistas.",
                    videoUrl = sampleVideoUrl,
                    order = 2,
                    durationLabel = "09:56"
                ),
                Lesson(
                    id = "c3-l3",
                    courseId = "course-3",
                    title = "Dobladillo fino y planchado final",
                    description = "Terminaciones de boutique listas para estrenar.",
                    videoUrl = sampleVideoUrl,
                    order = 3,
                    durationLabel = "09:56"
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
