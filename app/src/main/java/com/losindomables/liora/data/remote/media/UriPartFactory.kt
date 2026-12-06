package com.losindomables.liora.data.remote.media

import android.net.Uri
import okhttp3.MultipartBody

/**
 * Interfaz para convertir un Uri de Android (como el devuelto por el Photo Picker)
 * en una parte de un MultipartBody para enviarlo con Retrofit.
 */
interface UriPartFactory {
    /**
     * Crea un [MultipartBody.Part] a partir de un Uri, leyendo su contenido a demanda
     * y obteniendo su nombre y tipo MIME original.
     *
     * @param name Nombre del campo en el form data (ej: "image", "file").
     * @param uri El [Uri] a leer.
     * @return El [MultipartBody.Part] construido. Lanza una excepción (ej: IllegalArgumentException)
     *         si no se puede abrir el Uri.
     */
    @Throws(Exception::class)
    fun createPartFromUri(name: String, uri: Uri): MultipartBody.Part
}
