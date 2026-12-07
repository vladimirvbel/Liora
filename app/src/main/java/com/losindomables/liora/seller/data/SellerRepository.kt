package com.losindomables.liora.seller.data

import android.net.Uri
import com.losindomables.liora.seller.domain.MediaFileInfo
import com.losindomables.liora.seller.domain.MediaFolder
import com.losindomables.liora.seller.domain.NewCourse
import com.losindomables.liora.seller.domain.NewLesson
import com.losindomables.liora.seller.domain.NewProduct
import com.losindomables.liora.seller.domain.UploadedMedia

/**
 * Flujo de publicación del vendedor:
 * 1) [uploadMedia] (firma U-01 + subida directa a Cloudinary) devuelve el `publicId`.
 * 2) `create*` envía JSON con ese `publicId` al backend.
 *
 * Los fallos llegan como `Result.failure(AppError)`.
 */
interface SellerRepository {
    suspend fun inspectMedia(uri: Uri): Result<MediaFileInfo>

    suspend fun uploadMedia(
        uri: Uri,
        info: MediaFileInfo,
        folder: MediaFolder,
        onProgress: (Float) -> Unit
    ): Result<UploadedMedia>

    suspend fun createProduct(product: NewProduct): Result<Long>
    suspend fun createCourse(course: NewCourse): Result<Long>
    suspend fun createLesson(courseId: Long, lesson: NewLesson): Result<Long>
}
