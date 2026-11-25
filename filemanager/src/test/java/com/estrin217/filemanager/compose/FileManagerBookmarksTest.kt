package com.estrin217.filemanager.compose

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

/** Plain JUnit tests for the fixed bookmarks list (spec 032, RNF-2). */
class FileManagerBookmarksTest {

    @Test
    fun fixed_includesTrashBetweenSdCardAndRoot() {
        val home = File("/tmp/debian-home")
        val sdCard = File("/storage/emulated/0")
        val trash = File("/tmp/cache/fm_trash")

        val result = FileManagerBookmarks.fixed(home, sdCard, trash, "Trash")

        assertEquals(
            listOf("Home" to home, "SDCard" to sdCard, "Trash" to trash, "Root" to File("/")),
            result
        )
    }

    @Test
    fun fixed_withoutHome_stillHasTrash() {
        val sdCard = File("/storage/emulated/0")
        val trash = File("/tmp/cache/fm_trash")

        val result = FileManagerBookmarks.fixed(null, sdCard, trash, "Papelera")

        assertEquals(
            listOf("SDCard" to sdCard, "Papelera" to trash, "Root" to File("/")),
            result
        )
    }
}
