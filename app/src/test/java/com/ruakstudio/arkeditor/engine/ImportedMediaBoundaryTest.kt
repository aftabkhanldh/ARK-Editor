package com.ruakstudio.arkeditor.engine

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class ImportedMediaBoundaryTest {

    @get:Rule
    val temp = TemporaryFolder()

    @Test
    fun refusesAppStorageAndOwnProvidersButKeepsManagedMediaAndSharedFiles() {
        val appData = temp.newFolder("data", "com.ruakstudio.arkeditor")
        val managed = File(appData, "files/media/imports").apply { mkdirs() }
        val shared = temp.newFolder("sdcard", "DCIM")
        val boundary = ImportedMediaBoundary(
            privateRoots = listOf(appData),
            allowedRoots = listOf(managed),
            ownPackage = "com.ruakstudio.arkeditor",
        )
        fun file(path: File) = boundary.refuses("file", null, path.path)

        assertTrue(file(File(appData, "databases/clearcut.db")))
        assertTrue(file(File(appData, "shared_prefs/settings.xml")))
        assertTrue(file(File(managed, "../../../databases/clearcut.db")))
        assertTrue(boundary.refuses("file", null, ""))
        assertTrue(boundary.refuses("content", "com.ruakstudio.arkeditor.fileprovider", "/cache/x"))
        assertTrue(boundary.refuses("CONTENT", "com.ruakstudio.arkeditor", "/x"))

        assertFalse(file(File(managed, "clip.mp4")))
        assertFalse(file(File(shared, "clip.mp4")))
        assertFalse(boundary.refuses("content", "media", "/external/video/media/1"))
        assertFalse(boundary.refuses("content", "com.ruakstudio.arkeditorx.provider", "/x"))
        assertFalse(boundary.refuses("https", "example.com", "/clip.mp4"))
    }
}
