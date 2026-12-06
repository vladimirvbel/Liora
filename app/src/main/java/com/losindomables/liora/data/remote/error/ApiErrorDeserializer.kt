package com.losindomables.liora.data.remote.error

import com.google.gson.JsonDeserializationContext
import com.google.gson.JsonDeserializer
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import java.lang.reflect.Type

/**
 * Deserializador de Gson para tolerar múltiples formatos de error:
 * - El contrato nuevo donde `errors` es una List<FieldErrorDto>.
 * - El formato viejo donde `errors` es un Map<String, String>.
 * - El formato viejo donde el mensaje viene en el campo `error` en lugar de `message`.
 */
class ApiErrorDeserializer : JsonDeserializer<ApiErrorDto> {
    override fun deserialize(json: JsonElement?, typeOfT: Type?, context: JsonDeserializationContext?): ApiErrorDto {
        if (json == null || !json.isJsonObject) {
            return ApiErrorDto()
        }

        val obj = json.asJsonObject
        val timestamp = obj.get("timestamp")?.asString
        val status = obj.get("status")?.asInt
        val code = obj.get("code")?.asString
        val message = obj.get("message")?.asString
        val error = obj.get("error")?.asString

        val fieldErrors = mutableListOf<FieldErrorDto>()

        if (obj.has("errors")) {
            val errorsElement = obj.get("errors")
            if (errorsElement.isJsonArray) {
                // Formato nuevo: List<FieldErrorDto>
                for (item in errorsElement.asJsonArray) {
                    val field = item.asJsonObject.get("field")?.asString ?: ""
                    val msg = item.asJsonObject.get("message")?.asString ?: ""
                    fieldErrors.add(FieldErrorDto(field, msg))
                }
            } else if (errorsElement.isJsonObject) {
                // Formato viejo: { "field": "message" }
                val mapObj = errorsElement.asJsonObject
                for ((key, valueElement) in mapObj.entrySet()) {
                    fieldErrors.add(FieldErrorDto(key, valueElement.asString))
                }
            }
        }

        return ApiErrorDto(
            timestamp = timestamp,
            status = status,
            code = code,
            message = message,
            error = error,
            errors = fieldErrors
        )
    }
}
