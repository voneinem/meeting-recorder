package app.meetingrecorder.core.folder

import app.meetingrecorder.core.model.Photo
import kotlin.test.Test
import kotlin.test.assertEquals

class PhotoCountTest {

    private fun photos(vararg files: String) = files.mapIndexed { i, file -> Photo(file, atFrame = i * 48_000L, atMs = i * 1_000L) }

    @Test
    fun `listed counts the distinct photos of the meeting data`() {
        assertEquals(0, PhotoCount.listed(emptyList()))
        assertEquals(3, PhotoCount.listed(photos("photos/photo-001.jpg", "photos/photo-002.jpg", "photos/photo-003.jpg")))
    }

    @Test
    fun `listed counts a duplicate path once`() {
        assertEquals(1, PhotoCount.listed(photos("photos/photo-001.jpg", "photos/photo-001.jpg")))
    }

    @Test
    fun `listed ignores paths outside the photos folder`() {
        val outside = photos("../x.jpg", "audio.wav", "photos/", "photos", "photos/sub/x.jpg", "photos/../x.jpg", "photos/.", "photos/..")
        assertEquals(0, PhotoCount.listed(outside))
        assertEquals(1, PhotoCount.listed(outside + photos("photos/photo-004.jpg")))
    }

    @Test
    fun `viewable counts only listed photos whose file exists`() {
        val listed = photos("photos/photo-001.jpg", "photos/photo-002.jpg", "photos/photo-003.jpg")
        assertEquals(3, PhotoCount.viewable(listed, setOf("photo-001.jpg", "photo-002.jpg", "photo-003.jpg")))
        assertEquals(2, PhotoCount.viewable(listed, setOf("photo-001.jpg", "photo-003.jpg")))
    }

    @Test
    fun `viewable is zero when the photos folder is missing or empty`() {
        assertEquals(0, PhotoCount.viewable(photos("photos/photo-001.jpg"), emptySet()))
    }

    @Test
    fun `viewable ignores files that are not listed and counts duplicates once`() {
        val listed = photos("photos/photo-001.jpg", "photos/photo-001.jpg", "../photo-002.jpg")
        assertEquals(1, PhotoCount.viewable(listed, setOf("photo-001.jpg", "photo-002.jpg", "photo-009.jpg")))
    }

    @Test
    fun `fromFiles counts only files named like the writer names photos`() {
        assertEquals(0, PhotoCount.fromFiles(emptyList()))
        assertEquals(
            2,
            PhotoCount.fromFiles(listOf("photo-001.jpg", "photo-002.jpg", ".nomedia", "x.pdf", "photo-001.jpg.part", "photo-003.JPG")),
        )
    }

    @Test
    fun `fromFiles counts a repeated name once`() {
        assertEquals(1, PhotoCount.fromFiles(listOf("photo-001.jpg", "photo-001.jpg")))
    }
}
