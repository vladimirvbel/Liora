package com.losindomables.liora.courses.domain

/**
 * Nivel de dificultad de un curso. Los nombres coinciden con el enum del backend, que es lo que
 * viaja en el filtro `level` de C-01 (cualquier otro valor responde 400 MALFORMED_REQUEST).
 */
enum class CourseLevel {
    BEGINNER,
    INTERMEDIATE,
    ADVANCED;

    companion object {
        fun fromApi(value: String?): CourseLevel? =
            entries.firstOrNull { it.name.equals(value?.trim(), ignoreCase = true) }
    }
}
