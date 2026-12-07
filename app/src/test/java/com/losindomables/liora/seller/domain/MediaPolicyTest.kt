package com.losindomables.liora.seller.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MediaPolicyTest {

    private val mb = 1024L * 1024

    private fun image(mime: String = "image/jpeg", size: Long = mb) = MediaFileInfo("f", mime, size)
    private fun video(mime: String = "video/mp4", size: Long = 10 * mb, duration: Int? = 60) =
        MediaFileInfo("v", mime, size, duration)

    @Test
    fun `valid image passes`() {
        assertNull(MediaPolicy.validate(image(), MediaFolder.PRODUCTS))
        assertNull(MediaPolicy.validate(image("image/webp"), MediaFolder.COURSES))
    }

    @Test
    fun `image size limit is 5 MB inclusive`() {
        assertNull(MediaPolicy.validate(image(size = 5 * mb), MediaFolder.PRODUCTS))
        assertEquals(MediaIssue.TOO_LARGE, MediaPolicy.validate(image(size = 5 * mb + 1), MediaFolder.PRODUCTS))
    }

    @Test
    fun `video size limit is 100 MB inclusive`() {
        assertNull(MediaPolicy.validate(video(size = 100 * mb), MediaFolder.LESSONS))
        assertEquals(MediaIssue.TOO_LARGE, MediaPolicy.validate(video(size = 100 * mb + 1), MediaFolder.LESSONS))
    }

    @Test
    fun `unsupported formats are rejected`() {
        assertEquals(MediaIssue.UNSUPPORTED_FORMAT, MediaPolicy.validate(image("image/gif"), MediaFolder.PRODUCTS))
        assertEquals(MediaIssue.UNSUPPORTED_FORMAT, MediaPolicy.validate(image(""), MediaFolder.PRODUCTS))
        assertEquals(MediaIssue.UNSUPPORTED_FORMAT, MediaPolicy.validate(video("video/quicktime"), MediaFolder.LESSONS))
        // Un video no vale como portada y viceversa.
        assertEquals(MediaIssue.UNSUPPORTED_FORMAT, MediaPolicy.validate(video(), MediaFolder.COURSES))
    }

    @Test
    fun `mime parameters and case are ignored`() {
        assertNull(MediaPolicy.validate(image("IMAGE/JPEG; charset=binary"), MediaFolder.PRODUCTS))
    }

    @Test
    fun `empty or unknown size is rejected as empty`() {
        assertEquals(MediaIssue.EMPTY, MediaPolicy.validate(image(size = 0), MediaFolder.PRODUCTS))
        assertEquals(MediaIssue.EMPTY, MediaPolicy.validate(image(size = -1), MediaFolder.PRODUCTS))
    }

    @Test
    fun `video needs a readable duration within the backend limit`() {
        assertEquals(MediaIssue.UNREADABLE, MediaPolicy.validate(video(duration = null), MediaFolder.LESSONS))
        assertEquals(MediaIssue.UNREADABLE, MediaPolicy.validate(video(duration = 0), MediaFolder.LESSONS))
        assertNull(MediaPolicy.validate(video(duration = 14_400), MediaFolder.LESSONS))
        assertEquals(MediaIssue.TOO_LONG, MediaPolicy.validate(video(duration = 14_401), MediaFolder.LESSONS))
    }

    @Test
    fun `format is checked before size like the backend does`() {
        assertEquals(
            MediaIssue.UNSUPPORTED_FORMAT,
            MediaPolicy.validate(image("image/gif", size = 50 * mb), MediaFolder.PRODUCTS)
        )
    }
}
