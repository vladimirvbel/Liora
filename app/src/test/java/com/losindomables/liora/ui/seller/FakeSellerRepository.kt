package com.losindomables.liora.ui.seller

import android.net.Uri
import com.losindomables.liora.seller.data.SellerRepository
import com.losindomables.liora.seller.domain.MediaFileInfo
import com.losindomables.liora.seller.domain.MediaFolder
import com.losindomables.liora.seller.domain.NewCourse
import com.losindomables.liora.seller.domain.NewLesson
import com.losindomables.liora.seller.domain.NewProduct
import com.losindomables.liora.seller.domain.UploadedMedia
import kotlinx.coroutines.CompletableDeferred

/** Repositorio falso con resultados configurables y registro de llamadas. */
class FakeSellerRepository : SellerRepository {

    var inspectResult: Result<MediaFileInfo> =
        Result.success(MediaFileInfo("foto.jpg", "image/jpeg", 1_000_000L))
    var uploadResult: Result<UploadedMedia> = Result.success(UploadedMedia("liora/1/products/abc"))
    var createResult: Result<Long> = Result.success(42L)

    /** Si no es `null`, la subida queda suspendida hasta completarlo (para probar cancelar). */
    var uploadGate: CompletableDeferred<Unit>? = null

    var uploadCalls = 0
    var createCalls = 0
    var lastFolder: MediaFolder? = null
    var lastProduct: NewProduct? = null
    var lastCourse: NewCourse? = null
    var lastLesson: NewLesson? = null
    var lastCourseId: Long? = null

    override suspend fun inspectMedia(uri: Uri): Result<MediaFileInfo> = inspectResult

    override suspend fun uploadMedia(
        uri: Uri,
        info: MediaFileInfo,
        folder: MediaFolder,
        onProgress: (Float) -> Unit
    ): Result<UploadedMedia> {
        uploadCalls++
        lastFolder = folder
        onProgress(0.5f)
        uploadGate?.await()
        return uploadResult
    }

    override suspend fun createProduct(product: NewProduct): Result<Long> {
        createCalls++
        lastProduct = product
        return createResult
    }

    override suspend fun createCourse(course: NewCourse): Result<Long> {
        createCalls++
        lastCourse = course
        return createResult
    }

    override suspend fun createLesson(courseId: Long, lesson: NewLesson): Result<Long> {
        createCalls++
        lastCourseId = courseId
        lastLesson = lesson
        return createResult
    }
}
