package app.meetingrecorder.core.folder

import app.meetingrecorder.core.model.Photo

/**
 * How many photos a meeting has, for the photo indicator of the meeting list (specs/005-photo-indicator,
 * data-model.md). With readable metadata the result equals the photos the playback screen shows (FR-004); with
 * unreadable metadata it falls back to the photo files in `photos/` (FR-005).
 */
public object PhotoCount {

    /** Distinct photos listed in `meeting.json` that lie directly in `photos/`, without checking the files. */
    public fun listed(listed: List<Photo>): Int = listedNames(listed).size

    /** Distinct listed photos whose file is among [existingFileNames] (the names in `photos/`). */
    public fun viewable(listed: List<Photo>, existingFileNames: Set<String>): Int =
        listedNames(listed).count { it in existingFileNames }

    /** Distinct files in `photos/` named like the writer names photos; used when the metadata is unreadable. */
    public fun fromFiles(fileNames: Collection<String>): Int =
        fileNames.filter(MeetingFolderLayout::isPhotoFileName).toSet().size

    /** The file names (inside `photos/`) of the valid listed paths, without duplicates. */
    private fun listedNames(listed: List<Photo>): Set<String> =
        listed.mapNotNull { nameInPhotosDir(it.file) }.toSet()

    private fun nameInPhotosDir(path: String): String? {
        val prefix = "${MeetingFolderLayout.PHOTOS_DIR}/"
        if (!path.startsWith(prefix)) return null
        val name = path.removePrefix(prefix)
        return name.takeIf { it.isNotEmpty() && '/' !in it && it != "." && it != ".." }
    }
}
