package app.meetingrecorder.storage

import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.meetingrecorder.TestTree
import app.meetingrecorder.core.folder.MeetingFolderLayout
import app.meetingrecorder.core.json.MeetingJson
import app.meetingrecorder.core.model.AudioInfo
import app.meetingrecorder.core.model.ChannelLayout
import app.meetingrecorder.core.model.MeetingMetadata
import app.meetingrecorder.core.model.MeetingStatus
import app.meetingrecorder.core.model.Photo
import app.meetingrecorder.core.model.Source
import app.meetingrecorder.core.model.SourceType
import app.meetingrecorder.targetContext
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The photo count of the meeting list (specs/005-photo-indicator): `list()` takes it from `meeting.json` only, and
 * `verifyPhotoCounts` checks the files and covers unreadable metadata (FR-004 to FR-006).
 */
@RunWith(AndroidJUnit4::class)
class MeetingRepositoryPhotoCountTest {
    private lateinit var tree: TestTree
    private lateinit var storage: SafMeetingStorage
    private lateinit var repository: MeetingRepository

    @Before
    fun setUp() {
        tree = TestTree(targetContext, "photo-count-test")
        storage = SafMeetingStorage(targetContext, tree.uri)
        repository = MeetingRepository(storage)
    }

    @After
    fun tearDown() {
        tree.close()
    }

    @Test
    fun listTakesTheCountFromTheMetadataAndVerifyChecksTheFiles() {
        meeting("2026-01-01_10-00-00", listed = 3, files = listOf("photo-001.jpg", "photo-002.jpg", "photo-003.jpg"))
        // SC-003: list() must not read photos/, so it still reports the 3 listed photos although one file is missing.
        meeting("2026-01-02_10-00-00", listed = 3, files = listOf("photo-001.jpg", "photo-003.jpg"))
        meeting("2026-01-03_10-00-00", listed = 0, files = emptyList())
        meeting("2026-01-04_10-00-00", listed = null, files = listOf("photo-001.jpg", "photo-002.jpg", ".nomedia"))
        meeting("2026-01-05_10-00-00", listed = 2, files = null)
        val namesBefore = folderContents()

        val listed = repository.list().associate { it.folderName to it.photoCount }
        assertEquals(
            mapOf(
                "2026-01-01_10-00-00" to 3,
                "2026-01-02_10-00-00" to 3,
                "2026-01-03_10-00-00" to 0,
                "2026-01-04_10-00-00" to 0,
                "2026-01-05_10-00-00" to 2,
            ),
            listed,
        )

        val verified = repository.verifyPhotoCounts(repository.list()).associate { it.folderName to it.photoCount }
        assertEquals(
            mapOf(
                "2026-01-01_10-00-00" to 3,
                "2026-01-02_10-00-00" to 2,
                "2026-01-03_10-00-00" to 0,
                "2026-01-04_10-00-00" to 2,
                "2026-01-05_10-00-00" to 0,
            ),
            verified,
        )
        // FR-006: counting never writes to a meeting folder.
        assertEquals(namesBefore, folderContents())
    }

    /**
     * Creates a meeting folder with `audio.wav`. [listed] photos go into `meeting.json` (null writes an unreadable
     * `meeting.json`); [files] are created in `photos/` (null creates no `photos/` folder).
     */
    private fun meeting(name: String, listed: Int?, files: List<String>?) {
        val folder = checkNotNull(storage.createDirectory(storage.rootUri, name))
        checkNotNull(storage.createFile(folder, MeetingFolderLayout.AUDIO_FILE, SafMeetingStorage.MIME_WAV))
        val metadataUri = checkNotNull(storage.createFile(folder, MeetingFolderLayout.METADATA_FILE, SafMeetingStorage.MIME_JSON))
        storage.writeText(metadataUri, if (listed == null) "{ not json" else MeetingJson.encode(metadata(listed)))
        if (files != null) {
            val photos = checkNotNull(storage.createDirectory(folder, MeetingFolderLayout.PHOTOS_DIR))
            files.forEach { file ->
                val uri = checkNotNull(storage.createFile(photos, file, SafMeetingStorage.MIME_JPEG))
                storage.writeText(uri, "jpeg")
            }
        }
    }

    private fun metadata(photoCount: Int) = MeetingMetadata(
        title = "Photo test",
        startedAt = "2026-01-01T10:00:00+00:00",
        status = MeetingStatus.COMPLETE,
        audio = AudioInfo(sampleRate = SAMPLE_RATE, channels = 1, channelLayout = ChannelLayout.MONO, durationFrames = SAMPLE_RATE * 60L, durationMs = 60_000),
        sources = listOf(Source(id = 0, name = "Built-in microphone", type = SourceType.BUILTIN, deliveredChannels = 1, channels = 1)),
        initialSourceId = 0,
        photos = (1..photoCount).map { n ->
            Photo(file = MeetingFolderLayout.photoPath(n), atFrame = n * SAMPLE_RATE.toLong(), atMs = n * 1_000L)
        },
    )

    /** Every path below the tree root, to prove that nothing was created, renamed or deleted. */
    private fun folderContents(): Set<String> {
        fun walk(uri: Uri, prefix: String): List<String> = storage.listChildren(uri).flatMap { child ->
            val path = prefix + child.name
            listOf(path) + if (child.isDirectory) walk(child.uri, "$path/") else emptyList()
        }
        return walk(storage.rootUri, "").toSet()
    }

    private companion object {
        const val SAMPLE_RATE = 48_000
    }
}
