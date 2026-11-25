package com.estrin217.filemanager.compose

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.estrin217.filemanager.R
import java.io.File

/**
 * Bookmarks and favorites rows of the file manager drawer (spec 008, RF-5).
 *
 * Exposed so the host app can render this section inside its own global navigation drawer
 * (spec 030, RF-1) instead of mounting a second, file-manager-only drawer.
 *
 * @param viewModel The file manager state and navigation for the active session
 * @param onEnsureStorageAccess Host callback that checks permission before navigating
 * @param onCloseDrawer Callback to close whichever drawer hosts this content
 * @param modifier Modifier to apply
 */
@Composable
fun FileManagerDrawerContent(
    viewModel: FileManagerViewModel,
    onEnsureStorageAccess: (File, () -> Unit) -> Unit,
    onCloseDrawer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    // Spec 032 (RF-3): the host provides the scrolling container. Adding verticalScroll here
    // nested it inside the global drawer's scrollable column and crashed on infinite height.
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.action_bookmarks),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
        )
        val bookmarks = remember { viewModel.bookmarkDirs() }
        bookmarks.forEach { (label, dir) ->
            DrawerBookmarkRow(
                label = label,
                path = dir.absolutePath,
                favorite = false,
                onClick = {
                    onCloseDrawer()
                    onEnsureStorageAccess(dir) { viewModel.navigateTo(dir) }
                },
                onRemove = null
            )
        }
        if (state.favorites.isNotEmpty()) {
            Text(
                text = stringResource(R.string.filemanager_favorites),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }
        state.favorites.forEach { favorite ->
            DrawerBookmarkRow(
                label = favorite.label,
                path = favorite.path,
                favorite = true,
                onClick = {
                    onCloseDrawer()
                    val dir = File(favorite.path)
                    onEnsureStorageAccess(dir) { viewModel.navigateTo(dir) }
                },
                onRemove = { viewModel.removeFavorite(favorite.path) }
            )
        }
    }
}

/**
 * One bookmarks-drawer entry (spec 008, RF-5): fixed bookmarks and user
 * favorites share the row shape; only favorites can be removed.
 *
 * @param label Friendly label (Home / SDCard / breadcrumb tail).
 * @param path Absolute path the entry navigates to.
 * @param favorite Whether the row is a user favorite (removable).
 * @param onClick Navigates to the entry folder.
 * @param onRemove Removes the favorite, or null for fixed bookmarks.
 */
@Composable
private fun DrawerBookmarkRow(
    label: String,
    path: String,
    favorite: Boolean,
    onClick: () -> Unit,
    onRemove: (() -> Unit)?
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.Default.Bookmark,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                path,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (favorite && onRemove != null) {
            IconButton(onClick = onRemove) {
                Icon(Icons.Default.Close, contentDescription = stringResource(R.string.action_remove_favorite))
            }
        }
    }
}
