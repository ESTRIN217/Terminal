package com.estrin217.filemanager.compose

import java.io.File

/**
 * Fixed bookmarks of the file manager drawer (spec 032, RF-1).
 *
 * Pure so it can be tested without Android: the caller decides whether the Debian home exists
 * and resolves the external storage directory and the localized trash label.
 */
object FileManagerBookmarks {
    /**
     * @param homeDir Debian home, or null when it does not exist (no Home bookmark then)
     * @param sdCardDir External storage root
     * @param trashDir The managed-trash directory opened by the Papelera bookmark
     * @param trashLabel Localized label of the trash bookmark
     * @return The fixed bookmarks, with trash between SDCard and Root
     */
    fun fixed(
        homeDir: File?,
        sdCardDir: File,
        trashDir: File,
        trashLabel: String
    ): List<Pair<String, File>> = buildList {
        if (homeDir != null) add("Home" to homeDir)
        add("SDCard" to sdCardDir)
        add(trashLabel to trashDir)
        add("Root" to File("/"))
    }
}
