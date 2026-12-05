/*
 * OneCraft — Offline All Files Browser (Categories, Directories, Favorites & 30-Day Recycle Bin)
 * Copyright (C) 2025-2026 Tanmay Datta
 * Strictly deduplicated view with multi-select restore / delete / favorite actions.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tanmaydatta.onecraft.data.local.DocumentRecordEntity
import com.tanmaydatta.onecraft.docs.DocCategory
import com.tanmaydatta.onecraft.docs.DocumentRepository
import com.tanmaydatta.onecraft.ui.components.OneCraftSubScreenHeader
import com.tanmaydatta.onecraft.ui.theme.glassBorderColor
import java.util.Locale

private enum class FileBrowserSort(val label: String) {
    MODIFIED("Recent"),
    NAME("Name"),
    SIZE("Size")
}

@Composable
fun AllFilesScreen(
    category: DocCategory,
    initialFolderFilter: String? = null,
    activeDocuments: List<DocumentRecordEntity>,
    trashedDocuments: List<DocumentRecordEntity>,
    onBack: () -> Unit,
    onRefreshScan: () -> Unit,
    onOpenDocument: (DocumentRecordEntity) -> Unit,
    onToggleFavorite: (DocumentRecordEntity) -> Unit,
    onMoveToTrash: (List<String>) -> Unit,
    onRestoreFromTrash: (List<String>) -> Unit,
    onDeletePermanently: (List<String>) -> Unit
) {
    BackHandler { onBack() }

    var activeCategory by remember(category) { mutableStateOf(category) }
    var activeFolder by remember(initialFolderFilter) { mutableStateOf(initialFolderFilter) }
    var searchQuery by remember { mutableStateOf("") }
    var sortBy by remember { mutableStateOf(FileBrowserSort.MODIFIED) }
    var selectionMode by remember { mutableStateOf(false) }
    val selectedUris = remember { mutableStateListOf<String>() }

    val dedupedActive = remember(activeDocuments) { DocumentRepository.deduplicateDocuments(activeDocuments) }
    val dedupedTrashed = remember(trashedDocuments) { DocumentRepository.deduplicateDocuments(trashedDocuments) }

    val foldersSummary = remember(dedupedActive) {
        dedupedActive.groupBy { it.parentFolder }
            .map { (folder, docs) -> folder to docs.size }
            .sortedByDescending { it.second }
    }

    val displayedDocs = remember(dedupedActive, dedupedTrashed, activeCategory, activeFolder, searchQuery, sortBy) {
        val base = when (activeCategory) {
            DocCategory.ALL -> dedupedActive
            DocCategory.FAVORITES -> dedupedActive.filter { it.isFavorite }
            DocCategory.RECYCLE_BIN -> dedupedTrashed
            DocCategory.DIRECTORIES -> if (activeFolder != null) {
                dedupedActive.filter { it.parentFolder == activeFolder }
            } else {
                dedupedActive
            }
            else -> dedupedActive.filter { it.category == activeCategory.key }
        }
        val q = searchQuery.trim().lowercase(Locale.US)
        val filtered = if (q.isEmpty()) base else base.filter {
            it.displayName.lowercase(Locale.US).contains(q) || it.parentFolder.lowercase(Locale.US).contains(q)
        }
        when (sortBy) {
            FileBrowserSort.MODIFIED -> filtered.sortedByDescending { it.modifiedAtMs }
            FileBrowserSort.NAME -> filtered.sortedBy { it.displayName.lowercase(Locale.US) }
            FileBrowserSort.SIZE -> filtered.sortedByDescending { it.sizeBytes }
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier
            .fillMaxSize()
            .testTag("all_files_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            OneCraftSubScreenHeader(
                title = activeFolder ?: activeCategory.label,
                subtitle = "${displayedDocs.size} deduplicated local file(s)",
                onBack = {
                    if (activeFolder != null) {
                        activeFolder = null
                    } else {
                        onBack()
                    }
                },
                backTestTag = "all_files_back_btn"
            )

            // Search + Refresh + Sort + Multi-Select
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Filter files…") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onRefreshScan) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Rescan")
                }
            }

            // Category Pills + Sort Pill
            LazyRow(
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(DocCategory.entries) { cat ->
                    FilterChip(
                        selected = activeCategory == cat,
                        onClick = {
                            activeCategory = cat
                            activeFolder = null
                            selectedUris.clear()
                            selectionMode = false
                        },
                        label = { Text(cat.label) }
                    )
                }
                item {
                    FilterChip(
                        selected = true,
                        onClick = {
                            val entries = FileBrowserSort.entries
                            sortBy = entries[(entries.indexOf(sortBy) + 1) % entries.size]
                        },
                        label = { Text("Sort: ${sortBy.label}") }
                    )
                }
                item {
                    FilterChip(
                        selected = selectionMode,
                        onClick = {
                            selectionMode = !selectionMode
                            if (!selectionMode) selectedUris.clear()
                        },
                        label = { Text(if (selectionMode) "Done (${selectedUris.size})" else "Select") }
                    )
                }
            }

            // Folder Grid when Directories is selected and no folder drilled into
            if (activeCategory == DocCategory.DIRECTORIES && activeFolder == null) {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(foldersSummary, key = { it.first }) { (folderName, count) ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.glassBorderColor()),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { activeFolder = folderName }
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xFFF59E0B).copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Folder, contentDescription = null, tint = Color(0xFFF59E0B))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(folderName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text("$count document(s)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (displayedDocs.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = if (activeCategory == DocCategory.RECYCLE_BIN) {
                                        "Recycle Bin is empty. Deleted documents stay here for 30 days before auto-purge."
                                    } else {
                                        "No documents match this filter."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    } else {
                        items(displayedDocs, key = { it.uriString }) { doc ->
                            val isSelected = doc.uriString in selectedUris
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                if (selectionMode) {
                                    IconButton(onClick = {
                                        if (isSelected) selectedUris.remove(doc.uriString) else selectedUris.add(doc.uriString)
                                    }) {
                                        Icon(
                                            if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                            contentDescription = "Select",
                                            tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Box(modifier = Modifier.weight(1f)) {
                                    DocumentListRow(
                                        doc = doc,
                                        onClick = {
                                            if (selectionMode) {
                                                if (isSelected) selectedUris.remove(doc.uriString) else selectedUris.add(doc.uriString)
                                            } else if (activeCategory != DocCategory.RECYCLE_BIN) {
                                                onOpenDocument(doc)
                                            }
                                        }
                                    )
                                }
                                if (!selectionMode && activeCategory != DocCategory.RECYCLE_BIN) {
                                    IconButton(onClick = { onToggleFavorite(doc) }) {
                                        Icon(
                                            if (doc.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                            contentDescription = "Toggle Favorite",
                                            tint = if (doc.isFavorite) Color(0xFFEC4899) else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { onMoveToTrash(listOf(doc.uriString)) }) {
                                        Icon(
                                            Icons.Rounded.DeleteOutline,
                                            contentDescription = "Move to Recycle Bin",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                } else if (!selectionMode && activeCategory == DocCategory.RECYCLE_BIN) {
                                    IconButton(onClick = { onRestoreFromTrash(listOf(doc.uriString)) }) {
                                        Icon(Icons.Rounded.RestoreFromTrash, contentDescription = "Restore")
                                    }
                                    IconButton(onClick = { onDeletePermanently(listOf(doc.uriString)) }) {
                                        Icon(Icons.Rounded.DeleteForever, contentDescription = "Delete Permanently", tint = Color(0xFFEF4444))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Multi-Select Batch Action Bar
            if (selectionMode && selectedUris.isNotEmpty()) {
                Surface(
                    tonalElevation = 6.dp,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (activeCategory == DocCategory.RECYCLE_BIN) {
                            Button(
                                onClick = {
                                    onRestoreFromTrash(selectedUris.toList())
                                    selectedUris.clear()
                                    selectionMode = false
                                },
                                shape = CircleShape,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.RestoreFromTrash, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Restore (${selectedUris.size})")
                            }
                            Button(
                                onClick = {
                                    onDeletePermanently(selectedUris.toList())
                                    selectedUris.clear()
                                    selectionMode = false
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                                shape = CircleShape,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Delete Forever")
                            }
                        } else {
                            OutlinedButton(
                                onClick = {
                                    onMoveToTrash(selectedUris.toList())
                                    selectedUris.clear()
                                    selectionMode = false
                                },
                                shape = CircleShape,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Move ${selectedUris.size} to Recycle Bin")
                            }
                        }
                    }
                }
            }
        }
    }
}
