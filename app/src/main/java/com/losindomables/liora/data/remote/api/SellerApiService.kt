package com.losindomables.liora.data.remote.api

import com.losindomables.liora.data.remote.dto.CourseRequestDto
import com.losindomables.liora.data.remote.dto.CreatedResourceDto
import com.losindomables.liora.data.remote.dto.LessonRequestDto
import com.losindomables.liora.data.remote.dto.ProductRequestDto
import com.losindomables.liora.data.remote.dto.UploadSignatureDto
import com.losindomables.liora.data.remote.dto.UploadSignatureRequestDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Path

/**
 * Endpoints del vendedor. Ninguno recibe archivos: el binario viaja directo a Cloudinary
 * con la firma de U-01 y estos endpoints solo reciben JSON con el `publicId` resultante.
 */
interface SellerApiService {

    @POST("api/v1/uploads/signature")
    suspend fun createUploadSignature(@Body body: UploadSignatureRequestDto): Response<UploadSignatureDto>

    @POST("api/v1/productos")
    suspend fun createProduct(@Body body: ProductRequestDto): Response<CreatedResourceDto>

    @POST("api/v1/cursos")
    suspend fun createCourse(@Body body: CourseRequestDto): Response<CreatedResourceDto>

    @POST("api/v1/cursos/{courseId}/lecciones")
    suspend fun createLesson(
        @Path("courseId") courseId: Long,
        @Body body: LessonRequestDto
    ): Response<CreatedResourceDto>
}
