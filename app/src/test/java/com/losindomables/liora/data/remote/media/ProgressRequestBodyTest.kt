package com.losindomables.liora.data.remote.media

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okio.Buffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressRequestBodyTest {

    @Test
    fun `reports increasing progress up to the total and forwards the bytes unchanged`() {
        val payload = ByteArray(100_000) { (it % 251).toByte() }
        val reported = mutableListOf<Pair<Long, Long>>()
        val body = ProgressRequestBody(payload.toRequestBody("video/mp4".toMediaType())) { sent, total ->
            reported += sent to total
        }

        val sink = Buffer()
        body.writeTo(sink)

        assertTrue(sink.readByteArray().contentEquals(payload))
        assertTrue(reported.isNotEmpty())
        assertEquals(payload.size.toLong(), reported.last().first)
        assertTrue(reported.all { it.second == payload.size.toLong() })
        assertEquals(reported.map { it.first }.sorted(), reported.map { it.first })
    }

    @Test
    fun `delegates content type and length`() {
        val delegate = "hola".toRequestBody("text/plain".toMediaType())
        val body = ProgressRequestBody(delegate) { _, _ -> }

        assertEquals(delegate.contentType(), body.contentType())
        assertEquals(4L, body.contentLength())
    }

    @Test
    fun `does not report anything when the length is unknown`() {
        val unknownLength = object : RequestBody() {
            override fun contentType() = "video/mp4".toMediaType()
            override fun contentLength() = -1L
            override fun writeTo(sink: okio.BufferedSink) {
                sink.write(ByteArray(1000))
            }
        }
        var calls = 0
        val body = ProgressRequestBody(unknownLength) { _, total -> if (total > 0) calls++ }

        body.writeTo(Buffer())

        assertEquals(0, calls)
    }
}
