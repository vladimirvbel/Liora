package com.losindomables.liora.data.remote.media

import okhttp3.MediaType
import okhttp3.RequestBody
import okio.Buffer
import okio.BufferedSink
import okio.ForwardingSink
import okio.buffer

/**
 * Envuelve un [RequestBody] para informar cuántos bytes se han escrito hacia la red.
 *
 * El callback se invoca como máximo una vez por cada punto porcentual (y solo si se conoce
 * el tamaño total) para no saturar la UI con una actualización por cada chunk de 8 KB.
 * Puede llamarse desde un hilo de OkHttp.
 */
class ProgressRequestBody(
    private val delegate: RequestBody,
    private val onProgress: (bytesSent: Long, totalBytes: Long) -> Unit
) : RequestBody() {

    override fun contentType(): MediaType? = delegate.contentType()

    override fun contentLength(): Long = delegate.contentLength()

    override fun isOneShot(): Boolean = delegate.isOneShot()

    override fun writeTo(sink: BufferedSink) {
        val total = contentLength()
        // Se reinicia en cada escritura: OkHttp puede reintentar el envío tras un fallo de conexión.
        var written = 0L
        var lastPercent = -1

        val counting = object : ForwardingSink(sink) {
            override fun write(source: Buffer, byteCount: Long) {
                super.write(source, byteCount)
                written += byteCount
                val percent = if (total > 0) (written * 100 / total).toInt() else -1
                if (percent != lastPercent) {
                    lastPercent = percent
                    onProgress(written, total)
                }
            }
        }

        val buffered = counting.buffer()
        delegate.writeTo(buffered)
        buffered.flush()
    }
}
