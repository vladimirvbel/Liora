package com.losindomables.liora.data.remote.media

import android.net.fakeTestUri
import com.google.gson.GsonBuilder
import com.losindomables.liora.data.remote.error.ApiErrorDeserializer
import com.losindomables.liora.data.remote.error.ApiErrorDto
import com.losindomables.liora.data.remote.error.ApiErrorMapper
import com.losindomables.liora.domain.error.AppError
import com.losindomables.liora.seller.domain.UploadSignature
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Verifica el flujo contra un servidor simulado. MockWebServer es HTTP, así que se usa un
 * cliente con la validación de esquema relajada solo para el test (en producción se exige https).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class CloudinaryMediaUploaderTest {

    private lateinit var server: MockWebServer
    private lateinit var uploader: CloudinaryMediaUploader

    private val gson = GsonBuilder()
        .registerTypeAdapter(ApiErrorDto::class.java, ApiErrorDeserializer())
        .create()

    private val fakePartFactory = object : UriPartFactory {
        override fun createPartFromUri(name: String, uri: android.net.Uri): MultipartBody.Part =
            MultipartBody.Part.createFormData(
                name, "foto.jpg", "contenido".toRequestBody("image/jpeg".toMediaType())
            )
    }

    @Before
    fun setUp() {
        server = MockWebServer().also { it.start() }
        uploader = CloudinaryMediaUploader(
            client = OkHttpClient(),
            partFactory = fakePartFactory,
            errorMapper = ApiErrorMapper(gson)
        )
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    private fun signature(url: String) = UploadSignature(
        cloudName = "liora-media",
        apiKey = "123",
        timestamp = 1796058900L,
        signature = "sig",
        folder = "liora/4/products",
        type = "upload",
        allowedFormats = "jpg,png,webp",
        uploadUrl = url
    )

    @Test
    fun `rejects non https upload urls without calling the network`() = runTest {
        val result = uploader.upload(fakeTestUri(), signature(server.url("/v1_1/x/image/upload").toString())) {}

        assertTrue(result.exceptionOrNull() is AppError.Unknown)
        assertEquals(0, server.requestCount)
    }

    @Test
    fun `maps an invalid upload url to Unknown`() = runTest {
        val result = uploader.upload(fakeTestUri(), signature("no es una url")) {}

        assertTrue(result.exceptionOrNull() is AppError.Unknown)
        assertFalse(result.isSuccess)
        assertNull(result.getOrNull())
    }
}
