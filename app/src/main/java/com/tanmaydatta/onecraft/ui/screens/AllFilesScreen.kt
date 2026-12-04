/*
 * OneCraft — Local All Files, Directories, Favorites & Recycle Bin Browser
 * Copyright (C) 2025-2026 Tanmay Datta
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tanmaydatta.onecraft.data.local.DocumentRecordEntity
import com.tanmaydatta.onecraft.docs.DocCategory
import com.tanmaydatta.onecraft.docs.DocumentFolderSummary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class FileSortOrder(val label: String) {
    DATE_DESC("Newest first"),
    NAME_ASC("Name (A–Z)"),
    SIZE_DESC("Largest first")
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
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
    val context = LocalContext.current
    var selectedFolder by remember(initialFolderFilter) { mutableStateOf(initialFolderFilter) }
    var searchQuery by remember { mutableStateOf("") }
    var sortOrder by remember { mutableStateOf(FileSortOrder.DATE_DESC) }
    var showSortMenu by remember { mutableStateOf(false) }
    var selectionMode by remember { mutableStateOf(false) }
    var selectedUris by remember { mutableStateOf<Set<String>>(emptySet()) }

    BackHandler {
        when {
            selectionMode -> {
                selectionMode = false
                selectedUris = emptySet()
            }
            category == DocCategory.DIRECTORIES && selectedFolder != null -> {
                selectedFolder = null
            }
            else -> onBack()
        }
    }

    val isRecycleBin = category == DocCategory.RECYCLE_BIN
    val showingFoldersList = category == DocCategory.DIRECTORIES && selectedFolder == null

    val folderSummaries = remember(activeDocuments, searchQuery) {
        val q = searchQuery.trim().lowercase()
        activeDocuments
            .groupBy { it.parentFolder.ifBlank { "Documents" } }
            .map { (folder, list) ->
                DocumentFolderSummary(
                    folderName = folder,
                    fileCount = list.size,
                    totalSizeBytes = list.sumOf { it.sizeBytes }
                )
            }
            .filter { q.isBlank() || it.folderName.lowercase().contains(q) }
            .sortedByDescending { it.fileCount }
    }

    val filteredDocs = remember(activeDocuments, trashedDocuments, category, selectedFolder, searchQuery, sortOrder) {
        val base = when (category) {
            DocCategory.RECYCLE_BIN -> trashedDocuments
            DocCategory.FAVORITES -> activeDocuments.filter { it.isFavorite }
            DocCategory.ALL, DocCategory.DIRECTORIES -> activeDocuments
            else -> activeDocuments.filter { it.category == category.key }
        }
        val byFolder = if (!selectedFolder.isNullOrBlank()) {
            base.filter { it.parentFolder.equals(selectedFolder, ignoreCase = true) }
        } else base
        val q = searchQuery.trim().lowercase()
        val bySearch = if (q.isBlank()) byFolder else byFolder.filter {
            it.displayName.lowercase().contains(q) || it.parentFolder.lowercase().contains(q)
        }
        when (sortOrder) {
            FileSortOrder.DATE_DESC -> bySearch.sortedByDescending { it.modifiedAtMs }
            FileSortOrder.NAME_ASC -> bySearch.sortedBy { it.displayName.lowercase() }
            FileSortOrder.SIZE_DESC -> bySearch.sortedByDescending { it.sizeBytes }
        }
    }

    val dateFormatter = remember { SimpleDateFormat("MMM d, yyyy", Locale.getDefault()) }

    fun shareUris(uris: List<String>) {
        if (uris.isEmpty()) return
        runCatching {
            val parsed = ArrayList(uris.map { Uri.parse(it) })
            val intent = if (parsed.size == 1) {
                Intent(Intent.ACTION_SEND).apply {
                    type = "*/*"
                    putExtra(Intent.EXTRA_STREAM, parsed.first())
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            } else {
                Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                    type = "*/*"
                    putParcelableArrayListExtra(Intent.EXTRA_STREAM, parsed)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            }
            context.startActivity(Intent.createChooser(intent, "Share Document(s)"))
        }.onFailure {
            Toast.makeText(context, "Unable to share file(s)", Toast.LENGTH_SHORT).show()
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            if (category == DocCategory.DIRECTORIES && selectedFolder != null) {
                                selectedFolder = null
                            } else {
                                onBack()
                            }
                        },
                        modifier = Modifier.testTag("all_files_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (selectedFolder != null) selectedFolder!! else category.label,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (showingFoldersList) {
                                "${folderSummaries.size} local folders"
                            } else {
                                "${filteredDocs.size} local files • ${sortOrder.label}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (selectionMode) {
                        IconButton(onClick = {
                            selectionMode = false
                            selectedUris = emptySet()
                        }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Exit multi-select")
                        }
                    } else {
                        IconButton(onClick = onRefreshScan) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Refresh files")
                        }
                        Box {
                            IconButton(
                                onClick = { showSortMenu = true },
                                modifier = Modifier.testTag("all_files_sort_button")
                            ) {
                                Icon(Icons.Rounded.Sort, contentDescription = "Sort files")
                            }
                            DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }) {
                                FileSortOrder.entries.forEach { order ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                order.label,
                                                fontWeight = if (order == sortOrder) FontWeight.Bold else FontWeight.Normal
                                            )
                                        },
                                        onClick = {
                                            sortOrder = order
                                            showSortMenu = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("all_files_search_input"),
                    placeholder = { Text(if (showingFoldersList) "Filter folders…" else "Filter files…") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(22.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        unfocusedBorderColor = Color.Transparent
                    )
                )

                if (selectedFolder != null) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = true,
                            onClick = { selectedFolder = null },
                            label = { Text("Folder: $selectedFolder ✕") }
                        )
                    }
                }

                if (isRecycleBin) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
                    ) {
                        Text(
                            text = "Items in Recycle Bin are retained locally for 30 days before automatic cleanup.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        },
        bottomBar = {
            if (selectionMode && selectedUris.isNotEmpty()) {
                Surface(
                    tonalElevation = 6.dp,
                    shadowElevation = 8.dp,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${selectedUris.size} selected",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            modifier = Modifier.weight(1f)
                        )
                        if (isRecycleBin) {
                            OutlinedButton(onClick = {
                                onRestoreFromTrash(selectedUris.toList())
                                selectedUris = emptySet()
                                selectionMode = false
                            }) {
                                Icon(Icons.Rounded.RestoreFromTrash, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(6.dp))
                                Text("Restore")
                            }
                            Button(
                                onClick = {
                                    onDeletePermanently(selectedUris.toList())
                                    selectedUris = emptySet()
                                    selectionMode = false
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                            ) {
                                Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(6.dp))
                                Text("Delete")
                            }
                        } else {
                            OutlinedButton(onClick = { shareUris(selectedUris.toList()) }) {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(6.dp))
                                Text("Share")
                            }
                            Button(
                                onClick = {
                                    onMoveToTrash(selectedUris.toList())
                                    selectedUris = emptySet()
                                    selectionMode = false
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(6.dp))
                                Text("Trash")
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        if (showingFoldersList) {
            if (folderSummaries.isEmpty()) {
                EmptyFilesState(
                    message = "No local document folders found yet. Create or scan a document to populate your library.",
                    modifier = Modifier.padding(innerPadding)
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(folderSummaries, key = { it.folderName }) { folder ->
                        Surface(
                            onClick = { selectedFolder = folder.folderName },
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("folder_row_${folder.folderName}")
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xFFD97706).copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Folder, contentDescription = null, tint = Color(0xFFD97706))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = folder.folderName,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        text = "${folder.fileCount} files • ${formatDocFileSize(folder.totalSizeBytes)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else if (filteredDocs.isEmpty()) {
            EmptyFilesState(
                message = if (isRecycleBin) "Recycle Bin is empty." else "No local documents in ${category.label}.",
                modifier = Modifier.padding(innerPadding)
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filteredDocs, key = { it.uriString }) { doc ->
                    val isSelected = doc.uriString in selectedUris
                    var showOverflow by remember(doc.uriString) { mutableStateOf(false) }
                    val badgeColor = docBadgeColor(doc.category)

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                        else MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .combinedClickable(
                                onClick = {
                                    if (selectionMode) {
                                        selectedUris = if (isSelected) selectedUris - doc.uriString else selectedUris + doc.uriString
                                        if (selectedUris.isEmpty()) selectionMode = false
                                    } else if (!isRecycleBin) {
                                        onOpenDocument(doc)
                                    }
                                },
                                onLongClick = {
                                    selectionMode = true
                                    selectedUris = selectedUris + doc.uriString
                                }
                            )
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                if (selectionMode) {
                                    Icon(
                                        imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                        contentDescription = "Select",
                                        tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(badgeColor.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = docBadgeLabel(doc.category, doc.extension),
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = badgeColor
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = doc.displayName,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${dateFormatter.format(Date(doc.modifiedAtMs))} • ${formatDocFileSize(doc.sizeBytes)} • ${doc.parentFolder}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (!isRecycleBin) {
                                    IconButton(onClick = { onToggleFavorite(doc) }) {
                                        Icon(
                                            imageVector = if (doc.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                            contentDescription = "Favorite",
                                            tint = if (doc.isFavorite) Color(0xFFEAB308) else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Box {
                                        IconButton(onClick = { showOverflow = true }) {
                                            Icon(Icons.Rounded.MoreVert, contentDescription = "More actions")
                                        }
                                        DropdownMenu(expanded = showOverflow, onDismissRequest = { showOverflow = false }) {
                                            DropdownMenuItem(
                                                text = { Text("Open") },
                                                onClick = {
                                                    showOverflow = false
                                                    onOpenDocument(doc)
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text(if (doc.isFavorite) "Remove Favorite" else "Add to Favorites") },
                                                onClick = {
                                                    showOverflow = false
                                                    onToggleFavorite(doc)
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text("Share") },
                                                onClick = {
                                                    showOverflow = false
                                                    shareUris(listOf(doc.uriString))
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text("Move to Recycle Bin", color = MaterialTheme.colorScheme.error) },
                                                onClick = {
                                                    showOverflow = false
                                                    onMoveToTrash(listOf(doc.uriString))
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                            if (isRecycleBin) {
                                Spacer(Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { onRestoreFromTrash(listOf(doc.uriString)) },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.RestoreFromTrash, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.size(4.dp))
                                        Text("Restore")
                                    }
                                    Button(
                                        onClick = { onDeletePermanently(listOf(doc.uriString)) },
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.size(4.dp))
                                        Text("Delete Forever")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyFilesState(message: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
