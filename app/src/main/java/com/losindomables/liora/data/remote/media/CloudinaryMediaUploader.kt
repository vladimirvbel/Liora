package com.losindomables.liora.data.remote.media

import android.net.Uri
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.losindomables.liora.data.remote.error.ErrorMapper
import com.losindomables.liora.domain.error.AppError
import com.losindomables.liora.seller.domain.MediaUploader
import com.losindomables.liora.seller.domain.UploadSignature
import com.losindomables.liora.seller.domain.UploadedMedia
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.Callback
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.IOException
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Subida firmada directa a Cloudinary (api-contract §6.4).
 *
 * IMPORTANTE: [client] debe ser un cliente SIN `AuthInterceptor` ni `UnauthorizedInterceptor`
 * (ni logging de body): el destino es un tercero y no debe recibir el JWT del usuario.
 * Los errores de Cloudinary tienen su propio formato (`{"error":{"message":"..."}}`).
 */
class CloudinaryMediaUploader(
    private val client: OkHttpClient,
    private val partFactory: UriPartFactory,
    private val errorMapper: ErrorMapper,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : MediaUploader {

    override suspend fun upload(
        uri: Uri,
        signature: UploadSignature,
        onProgress: (Float) -> Unit
    ): Result<UploadedMedia> = withContext(ioDispatcher) {
        try {
            val url = signature.uploadUrl.toHttpUrlOrNull()?.takeIf { it.isHttps }
                ?: return@withContext Result.failure(AppError.Unknown("URL de subida no válida."))

            val filePart = partFactory.createPartFromUri("file", uri)
            val trackedPart = MultipartBody.Part.create(
                filePart.headers,
                ProgressRequestBody(filePart.body) { sent, total ->
                    if (total > 0) onProgress((sent.toFloat() / total).coerceIn(0f, 1f))
                }
            )

            // Exactamente los parámetros firmados por el backend; el archivo va al final.
            val body = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("api_key", signature.apiKey)
                .addFormDataPart("timestamp", signature.timestamp.toString())
                .addFormDataPart("signature", signature.signature)
                .addFormDataPart("folder", signature.folder)
                .addFormDataPart("type", signature.type)
                .addFormDataPart("allowed_formats", signature.allowedFormats)
                .addPart(trackedPart)
                .build()

            val request = Request.Builder().url(url).post(body).build()
            client.newCall(request).await().use { response -> parse(response) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(errorMapper.mapException(e))
        }
    }

    private fun parse(response: Response): Result<UploadedMedia> {
        val text = response.body.string()
        val json: JsonObject? = runCatching { JsonParser.parseString(text).asJsonObject }.getOrNull()

        if (response.isSuccessful) {
            val publicId = json?.get("public_id")?.takeIf { it.isJsonPrimitive }?.asString
            return if (publicId.isNullOrBlank()) {
                Result.failure(AppError.Unknown("Cloudinary respondió sin public_id."))
            } else {
                Result.success(UploadedMedia(publicId))
            }
        }

        val message = json?.getAsJsonObject("error")?.get("message")?.asString
        val error = when {
            response.code == 413 || message?.contains("too large", ignoreCase = true) == true ->
                AppError.PayloadTooLarge()
            response.code == 401 || response.code == 403 ->
                AppError.Unknown("La firma de subida expiró o no es válida. Inténtalo de nuevo.")
            response.code in 500..599 -> AppError.Server(response.code)
            else -> AppError.Unknown(message ?: "No se pudo subir el archivo (${response.code}).")
        }
        return Result.failure(error)
    }
}

/** Ejecuta la llamada cancelando el [Call] de OkHttp si la corrutina se cancela. */
private suspend fun Call.await(): Response = suspendCancellableCoroutine { cont ->
    cont.invokeOnCancellation { cancel() }
    enqueue(object : Callback {
        override fun onFailure(call: Call, e: IOException) {
            if (!cont.isCancelled) cont.resumeWithException(e)
        }

        override fun onResponse(call: Call, response: Response) {
            cont.resume(response) { _, value, _ -> value.close() }
        }
    })
}
