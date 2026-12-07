package com.losindomables.liora.data.repository

import android.net.Uri
import com.losindomables.liora.data.remote.api.SellerApiService
import com.losindomables.liora.data.remote.dto.CreatedResourceDto
import com.losindomables.liora.data.remote.dto.UploadSignatureRequestDto
import com.losindomables.liora.data.remote.dto.toDto
import com.losindomables.liora.data.remote.error.ErrorMapper
import com.losindomables.liora.domain.error.AppError
import com.losindomables.liora.seller.data.SellerRepository
import com.losindomables.liora.seller.domain.MediaFileInfo
import com.losindomables.liora.seller.domain.MediaFolder
import com.losindomables.liora.seller.domain.MediaInspector
import com.losindomables.liora.seller.domain.MediaPolicy
import com.losindomables.liora.seller.domain.MediaUploader
import com.losindomables.liora.seller.domain.NewCourse
import com.losindomables.liora.seller.domain.NewLesson
import com.losindomables.liora.seller.domain.NewProduct
import com.losindomables.liora.seller.domain.UploadedMedia
import kotlinx.coroutines.CancellationException
import retrofit2.Response

class SellerRepositoryImpl(
    private val api: SellerApiService,
    private val inspector: MediaInspector,
    private val uploader: MediaUploader,
    private val errorMapper: ErrorMapper
) : SellerRepository {

    override suspend fun inspectMedia(uri: Uri): Result<MediaFileInfo> = inspector.inspect(uri)

    override suspend fun uploadMedia(
        uri: Uri,
        info: MediaFileInfo,
        folder: MediaFolder,
        onProgress: (Float) -> Unit
    ): Result<UploadedMedia> {
        val dto = call {
            api.createUploadSignature(
                UploadSignatureRequestDto(
                    resourceType = folder.resourceType,
                    mimeType = MediaPolicy.normalizeMime(info.mimeType),
                    fileSizeBytes = info.sizeBytes,
                    folder = folder.segment
                )
            )
        }.getOrElse { return Result.failure(it) }

        val signature = dto.toDomain()
            ?: return Result.failure(AppError.Unknown("El servidor devolvió una firma de subida incompleta."))

        return uploader.upload(uri, signature, onProgress)
    }

    override suspend fun createProduct(product: NewProduct): Result<Long> =
        call { api.createProduct(product.toDto()) }.toCreatedId()

    override suspend fun createCourse(course: NewCourse): Result<Long> =
        call { api.createCourse(course.toDto()) }.toCreatedId()

    override suspend fun createLesson(courseId: Long, lesson: NewLesson): Result<Long> =
        call { api.createLesson(courseId, lesson.toDto()) }.toCreatedId()

    private fun Result<CreatedResourceDto>.toCreatedId(): Result<Long> = mapCatching {
        it.id ?: throw AppError.Unknown("El servidor no devolvió el id del recurso creado.")
    }

    private suspend fun <T> call(block: suspend () -> Response<T>): Result<T> = try {
        val response = block()
        val body = response.body()
        when {
            !response.isSuccessful -> Result.failure(errorMapper.mapHttpError(response))
            body == null -> Result.failure(AppError.Unknown("Respuesta vacía del servidor."))
            else -> Result.success(body)
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(errorMapper.mapException(e))
    }
}
