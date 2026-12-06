package com.losindomables.liora.data.remote.media

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import okio.Buffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileOutputStream

@RunWith(AndroidJUnit4::class)
class ContentResolverUriPartFactoryTest {

    @Test
    fun createPartFromUri_conArchivoReal_creaMultipartBodyCorrecto() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        // 1. Crear un archivo temporal real en caché
        val file = File(context.cacheDir, "test_image.jpg")
        val testContent = "dummy_image_data".toByteArray()
        FileOutputStream(file).use { it.write(testContent) }

        // 2. Obtener un Uri hacia ese archivo
        val uri = Uri.fromFile(file)

        // 3. Crear el Part
        val factory = ContentResolverUriPartFactory(context.contentResolver)
        val part = factory.createPartFromUri("image", uri)

        // 4. Validar contenido
        val requestBody = part.body
        val buffer = Buffer()
        requestBody.writeTo(buffer)
        val writtenBytes = buffer.readByteArray()

        // A través del ContentResolver, si no encuentra extensión asume application/octet-stream
        // o si es archivo directo, lo deduce.
        val typeStr = requestBody.contentType()?.toString()
        assertTrue(typeStr == "application/octet-stream" || typeStr == "image/jpeg")

        assertTrue(writtenBytes.contentEquals(testContent))

        // Limpieza
        file.delete()
    }
}
