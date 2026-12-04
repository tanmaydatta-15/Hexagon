/*
 * OneCraft — NoteCraft (Offline Microsoft OneNote Alternative)
 * Notebooks → Color-Coded Sections → Pages • Sticky Notes • Ink Canvas • Voice Memos • Biometric/PIN Lock • Math Solver
 * Copyright (C) 2025-2026 Tanmay Datta
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui.studio

import android.Manifest
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Help
import androidx.compose.material.icons.rounded.Highlight
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StickyNote2
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.tanmaydatta.onecraft.data.local.NoteNotebookEntity
import com.tanmaydatta.onecraft.data.local.NotePageEntity
import com.tanmaydatta.onecraft.data.local.NoteSectionEntity
import com.tanmaydatta.onecraft.data.local.NoteStickyEntity
import com.tanmaydatta.onecraft.docs.MathExpressionSolver
import com.tanmaydatta.onecraft.docs.MathSolutionResult
import com.tanmaydatta.onecraft.docs.OfficeDocumentEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest

private enum class NoteCraftViewMode(val label: String) {
    NOTEBOOKS("Notebooks"),
    STICKIES("Sticky Notes"),
    TAGS("Tag Filter")
}

private enum class NoteInkTool(val label: String) {
    PEN("Pen"),
    HIGHLIGHTER("Highlighter"),
    ERASER("Eraser")
}

private data class NoteStrokeData(
    val colorArgb: Int,
    val widthPx: Float,
    val points: List<Pair<Float, Float>>
)

private val SectionColors = listOf(
    0xFF7C3AEDL, 0xFF2563EBL, 0xFF10B981L, 0xFFD97706L, 0xFFDC2626L, 0xFF0891B2L
)

private val StickyColors = listOf(
    0xFFFFF3C4L, 0xFFDCFCE7L, 0xFFDBEAFEL, 0xFFFCE7F3L, 0xFFEDE9FEL
)

private val OneNoteTags = listOf(
    "TODO" to "To-Do [ ]",
    "IMPORTANT" to "Important ★",
    "QUESTION" to "Question ?",
    "DEFINITION" to "Definition"
)

@Composable
fun NoteCraftScreen(
    notebooks: List<NoteNotebookEntity>,
    sections: List<NoteSectionEntity>,
    pages: List<NotePageEntity>,
    stickies: List<NoteStickyEntity>,
    onEnsureDefaults: () -> Unit,
    onCreateNotebook: (String, Long) -> Unit,
    onCreateSection: (Long, String, Long) -> Unit,
    onSetSectionLock: (Long, Boolean, String) -> Unit,
    onSavePage: (NotePageEntity) -> Unit,
    onDeletePage: (Long) -> Unit,
    onSaveSticky: (NoteStickyEntity) -> Unit,
    onDeleteSticky: (Long) -> Unit,
    onDocumentSaved: (Uri, String) -> Unit = { _, _ -> },
    onBack: () -> Unit
) {
    LaunchedEffect(Unit) { onEnsureDefaults() }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var viewMode by remember { mutableStateOf(NoteCraftViewMode.NOTEBOOKS) }
    var selectedNotebookId by remember { mutableStateOf<Long?>(null) }
    var selectedSectionId by remember { mutableStateOf<Long?>(null) }
    var editingPage by remember { mutableStateOf<NotePageEntity?>(null) }
    var unlockedSectionIds by remember { mutableStateOf<Set<Long>>(emptySet()) }

    // Tag filter state
    var selectedTagFilter by remember { mutableStateOf("TODO") }

    // Dialog states
    var showNewNotebookDialog by remember { mutableStateOf(false) }
    var showNewSectionDialog by remember { mutableStateOf(false) }
    var showNewStickyDialog by remember { mutableStateOf(false) }
    var lockPromptSection by remember { mutableStateOf<NoteSectionEntity?>(null) }
    var setLockSection by remember { mutableStateOf<NoteSectionEntity?>(null) }
    var pinInput by remember { mutableStateOf("") }
    var newTitleDraft by remember { mutableStateOf("") }
    var newBodyDraft by remember { mutableStateOf("") }
    var pickedColorHex by remember { mutableStateOf(SectionColors.first()) }

    // Auto-select first notebook & section when loaded
    LaunchedEffect(notebooks, sections) {
        if (selectedNotebookId == null && notebooks.isNotEmpty()) {
            selectedNotebookId = notebooks.first().id
        }
        val nbSections = sections.filter { it.notebookId == selectedNotebookId }
        if (selectedSectionId == null && nbSections.isNotEmpty()) {
            selectedSectionId = nbSections.first().id
        }
    }

    BackHandler {
        if (editingPage != null) {
            editingPage = null
        } else {
            onBack()
        }
    }

    // Full-screen Rich Note Page Editor (with Ink Canvas, Voice Memos, Math Solver, Tags & PDF Export)
    val pageToEdit = editingPage
    if (pageToEdit != null) {
        NotePageEditorScreen(
            page = pageToEdit,
            onSave = { updated ->
                onSavePage(updated)
                editingPage = updated
                Toast.makeText(context, "Note saved offline", Toast.LENGTH_SHORT).show()
            },
            onDelete = {
                onDeletePage(pageToEdit.id)
                editingPage = null
            },
            onDocumentSaved = onDocumentSaved,
            onBack = { editingPage = null }
        )
        return
    }

    val activeSections = remember(sections, selectedNotebookId) {
        sections.filter { it.notebookId == selectedNotebookId }
    }
    val activeSection = activeSections.firstOrNull { it.id == selectedSectionId } ?: activeSections.firstOrNull()
    val isSectionLockedAndHidden = activeSection != null && activeSection.isLocked && activeSection.id !in unlockedSectionIds
    val sectionPages = remember(pages, activeSection) {
        if (activeSection == null) emptyList() else pages.filter { it.sectionId == activeSection.id }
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
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("note_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("NoteCraft", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold))
                        Text(
                            "Offline Notebooks • Ink • Voice Memos • Math Solver",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NoteCraftViewMode.entries.forEach { mode ->
                        FilterChip(
                            selected = viewMode == mode,
                            onClick = { viewMode = mode },
                            label = { Text(mode.label) },
                            modifier = Modifier.testTag("note_mode_${mode.name.lowercase()}")
                        )
                    }
                }
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    when (viewMode) {
                        NoteCraftViewMode.STICKIES -> {
                            newTitleDraft = ""
                            newBodyDraft = ""
                            pickedColorHex = StickyColors.first()
                            showNewStickyDialog = true
                        }
                        else -> {
                            val sec = activeSection
                            if (sec != null && (!sec.isLocked || sec.id in unlockedSectionIds)) {
                                editingPage = NotePageEntity(
                                    sectionId = sec.id,
                                    title = "Untitled Note",
                                    contentMarkdown = ""
                                )
                            } else {
                                Toast.makeText(context, "Unlock or select a section first", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                },
                modifier = Modifier.testTag("note_fab_add")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Create note")
            }
        }
    ) { innerPadding ->
        when (viewMode) {
            NoteCraftViewMode.NOTEBOOKS -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(horizontal = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Notebooks Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Notebooks", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                        TextButton(onClick = {
                            newTitleDraft = ""
                            pickedColorHex = SectionColors.first()
                            showNewNotebookDialog = true
                        }) { Text("+ Notebook") }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(notebooks, key = { it.id }) { nb ->
                            val selected = nb.id == selectedNotebookId
                            Surface(
                                onClick = {
                                    selectedNotebookId = nb.id
                                    selectedSectionId = sections.firstOrNull { it.notebookId == nb.id }?.id
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) Color(nb.colorHex).copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(
                                    if (selected) 1.5.dp else 1.dp,
                                    if (selected) Color(nb.colorHex) else MaterialTheme.colorScheme.outlineVariant
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Rounded.Book, contentDescription = null, tint = Color(nb.colorHex), modifier = Modifier.size(18.dp))
                                    Text(nb.title, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold))
                                }
                            }
                        }
                    }

                    // Color-Coded Sections Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Sections", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                        Row {
                            if (activeSection != null) {
                                TextButton(onClick = {
                                    pinInput = ""
                                    setLockSection = activeSection
                                }) {
                                    Text(if (activeSection.isLocked) "Unlock/PIN" else "Lock Section")
                                }
                            }
                            TextButton(onClick = {
                                newTitleDraft = ""
                                pickedColorHex = SectionColors[1]
                                showNewSectionDialog = true
                            }) { Text("+ Section") }
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(activeSections, key = { it.id }) { sec ->
                            val selected = sec.id == activeSection?.id
                            Surface(
                                onClick = { selectedSectionId = sec.id },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) Color(sec.colorHex) else Color(sec.colorHex).copy(alpha = 0.14f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    if (sec.isLocked) {
                                        Icon(
                                            if (sec.id in unlockedSectionIds) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                                            contentDescription = null,
                                            tint = if (selected) Color.White else Color(sec.colorHex),
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                    Text(
                                        sec.title,
                                        color = if (selected) Color.White else Color(sec.colorHex),
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider()

                    // Pages List or Locked Gate
                    if (isSectionLockedAndHidden && activeSection != null) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(36.dp))
                                Text("Protected Section", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                Text("Enter your section PIN to view and edit notes.", style = MaterialTheme.typography.bodySmall)
                                Button(onClick = {
                                    pinInput = ""
                                    lockPromptSection = activeSection
                                }) { Text("Unlock Section") }
                            }
                        }
                    } else if (sectionPages.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("No pages in this section yet. Tap + to create a note.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(bottom = 84.dp)
                        ) {
                            items(sectionPages, key = { it.id }) { pg ->
                                NotePageListCard(page = pg, onClick = { editingPage = pg })
                            }
                        }
                    }
                }
            }

            NoteCraftViewMode.STICKIES -> {
                if (stickies.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                        Text("Tap + to pin a Quick Sticky Note.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 84.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(stickies, key = { it.id }) { st ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = Color(st.colorHex),
                                shadowElevation = 2.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            st.title,
                                            color = Color(0xFF0F172A),
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(
                                            onClick = { onDeleteSticky(st.id) },
                                            modifier = Modifier.size(24.dp)
                                        ) {
                                            Icon(Icons.Rounded.Close, contentDescription = "Delete sticky", tint = Color(0xFF475569), modifier = Modifier.size(16.dp))
                                        }
                                    }
                                    Text(
                                        st.body,
                                        color = Color(0xFF334155),
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 6,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            NoteCraftViewMode.TAGS -> {
                val lockedIds = sections.filter { it.isLocked && it.id !in unlockedSectionIds }.map { it.id }.toSet()
                val taggedPages = pages.filter { p ->
                    p.sectionId !in lockedIds &&
                        p.tagsCsv.split(',').any { it.trim().equals(selectedTagFilter, ignoreCase = true) }
                }
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(horizontal = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(OneNoteTags) { (key, label) ->
                            FilterChip(
                                selected = selectedTagFilter == key,
                                onClick = { selectedTagFilter = key },
                                label = { Text(label) }
                            )
                        }
                    }
                    if (taggedPages.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("No notes tagged with $selectedTagFilter yet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(bottom = 84.dp)
                        ) {
                            items(taggedPages, key = { it.id }) { pg ->
                                NotePageListCard(page = pg, onClick = { editingPage = pg })
                            }
                        }
                    }
                }
            }
        }
    }

    // Dialogs
    if (showNewNotebookDialog) {
        AlertDialog(
            onDismissRequest = { showNewNotebookDialog = false },
            title = { Text("New Notebook") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = newTitleDraft,
                        onValueChange = { newTitleDraft = it },
                        label = { Text("Notebook name") },
                        singleLine = true
                    )
                    ColorSwatchPicker(SectionColors, pickedColorHex) { pickedColorHex = it }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onCreateNotebook(newTitleDraft.ifBlank { "My Notebook" }, pickedColorHex)
                    showNewNotebookDialog = false
                }) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showNewNotebookDialog = false }) { Text("Cancel") } }
        )
    }

    if (showNewSectionDialog && selectedNotebookId != null) {
        AlertDialog(
            onDismissRequest = { showNewSectionDialog = false },
            title = { Text("New Section") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = newTitleDraft,
                        onValueChange = { newTitleDraft = it },
                        label = { Text("Section name") },
                        singleLine = true
                    )
                    ColorSwatchPicker(SectionColors, pickedColorHex) { pickedColorHex = it }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onCreateSection(selectedNotebookId!!, newTitleDraft.ifBlank { "New Section" }, pickedColorHex)
                    showNewSectionDialog = false
                }) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showNewSectionDialog = false }) { Text("Cancel") } }
        )
    }

    if (showNewStickyDialog) {
        AlertDialog(
            onDismissRequest = { showNewStickyDialog = false },
            title = { Text("Quick Sticky Note") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newTitleDraft,
                        onValueChange = { newTitleDraft = it },
                        label = { Text("Title") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = newBodyDraft,
                        onValueChange = { newBodyDraft = it },
                        label = { Text("Note") },
                        minLines = 3
                    )
                    ColorSwatchPicker(StickyColors, pickedColorHex) { pickedColorHex = it }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSaveSticky(
                        NoteStickyEntity(
                            title = newTitleDraft.ifBlank { "Sticky" },
                            body = newBodyDraft,
                            colorHex = pickedColorHex
                        )
                    )
                    showNewStickyDialog = false
                }) { Text("Pin") }
            },
            dismissButton = { TextButton(onClick = { showNewStickyDialog = false }) { Text("Cancel") } }
        )
    }

    // Unlock Section PIN prompt
    lockPromptSection?.let { sec ->
        AlertDialog(
            onDismissRequest = { lockPromptSection = null },
            title = { Text("Unlock '${sec.title}'") },
            text = {
                OutlinedTextField(
                    value = pinInput,
                    onValueChange = { pinInput = it },
                    label = { Text("Enter Section PIN") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (sha256Hex(pinInput) == sec.pinHash || sec.pinHash.isBlank()) {
                        unlockedSectionIds = unlockedSectionIds + sec.id
                        lockPromptSection = null
                    } else {
                        Toast.makeText(context, "Incorrect PIN", Toast.LENGTH_SHORT).show()
                    }
                }) { Text("Unlock") }
            },
            dismissButton = { TextButton(onClick = { lockPromptSection = null }) { Text("Cancel") } }
        )
    }

    // Configure Section Lock PIN
    setLockSection?.let { sec ->
        AlertDialog(
            onDismissRequest = { setLockSection = null },
            title = { Text(if (sec.isLocked) "Remove Section Lock" else "Lock Section with PIN") },
            text = {
                if (sec.isLocked) {
                    Text("Remove password protection from '${sec.title}'?")
                } else {
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { pinInput = it },
                        label = { Text("Create 4+ char PIN") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = sec.isLocked || pinInput.length >= 4,
                    onClick = {
                        if (sec.isLocked) {
                            onSetSectionLock(sec.id, false, "")
                            unlockedSectionIds = unlockedSectionIds + sec.id
                        } else {
                            onSetSectionLock(sec.id, true, sha256Hex(pinInput))
                            unlockedSectionIds = unlockedSectionIds - sec.id
                        }
                        setLockSection = null
                    }
                ) { Text(if (sec.isLocked) "Remove Lock" else "Lock") }
            },
            dismissButton = { TextButton(onClick = { setLockSection = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun NotePageEditorScreen(
    page: NotePageEntity,
    onSave: (NotePageEntity) -> Unit,
    onDelete: () -> Unit,
    onDocumentSaved: (Uri, String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var title by remember(page.id) { mutableStateOf(page.title) }
    var body by remember(page.id) { mutableStateOf(page.contentMarkdown) }
    var activeTags by remember(page.id) {
        mutableStateOf(page.tagsCsv.split(',').map { it.trim() }.filter { it.isNotBlank() }.toSet())
    }
    val attachedImages = remember(page.id) {
        mutableStateListOf<String>().apply {
            addAll(page.imageUrisJson.split('|').filter { it.isNotBlank() })
        }
    }
    val voiceMemos = remember(page.id) {
        mutableStateListOf<String>().apply {
            addAll(page.voiceMemoPathsJson.split('|').filter { it.isNotBlank() })
        }
    }
    val inkStrokes = remember(page.id) { mutableStateListOf<NoteStrokeData>() }
    var activeDragStroke by remember { mutableStateOf<List<Pair<Float, Float>>>(emptyList()) }
    var showInkCanvas by remember { mutableStateOf(false) }
    var inkTool by remember { mutableStateOf(NoteInkTool.PEN) }
    var inkColor by remember { mutableStateOf(Color(0xFF2563EB)) }

    // Math Solver Dialog
    var showMathDialog by remember { mutableStateOf(false) }
    var mathQuery by remember { mutableStateOf("2x + 6 = 14") }
    var mathResult by remember { mutableStateOf<MathSolutionResult?>(null) }

    // Voice Recorder & Player
    var isRecording by remember { mutableStateOf(false) }
    var recorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var currentRecordingPath by remember { mutableStateOf<String?>(null) }
    var mediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var playingMemoPath by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { recorder?.stop(); recorder?.release() }
            runCatching { mediaPlayer?.stop(); mediaPlayer?.release() }
        }
    }

    fun startRecordingAudio() {
        runCatching {
            val dir = File(context.filesDir, "voice_memos").apply { mkdirs() }
            val outFile = File(dir, "memo_${System.currentTimeMillis()}.m4a")
            val r = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            r.setAudioSource(MediaRecorder.AudioSource.MIC)
            r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            r.setOutputFile(outFile.absolutePath)
            r.prepare()
            r.start()
            recorder = r
            currentRecordingPath = outFile.absolutePath
            isRecording = true
            Toast.makeText(context, "Recording voice memo…", Toast.LENGTH_SHORT).show()
        }.onFailure {
            Toast.makeText(context, "Voice recording failed: ${it.message}", Toast.LENGTH_SHORT).show()
        }
    }

    fun stopRecordingAudio() {
        runCatching {
            recorder?.stop()
            recorder?.release()
            recorder = null
            isRecording = false
            currentRecordingPath?.let { path ->
                if (File(path).exists()) {
                    voiceMemos.add(path)
                    Toast.makeText(context, "Voice memo attached", Toast.LENGTH_SHORT).show()
                }
            }
            currentRecordingPath = null
        }
    }

    val recordAudioPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startRecordingAudio()
        else Toast.makeText(context, "Microphone permission denied", Toast.LENGTH_SHORT).show()
    }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) attachedImages.add(uri.toString())
    }

    fun buildCurrentEntity(): NotePageEntity = page.copy(
        title = title.ifBlank { "Untitled Note" },
        contentMarkdown = body,
        tagsCsv = activeTags.joinToString(","),
        imageUrisJson = attachedImages.joinToString("|"),
        voiceMemoPathsJson = voiceMemos.joinToString("|")
    )

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { onSave(buildCurrentEntity()); onBack() }) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Save & Back")
                }
                Text(
                    "Note Editor",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { onSave(buildCurrentEntity()) }) {
                    Icon(Icons.Rounded.Save, contentDescription = "Save note")
                }
                IconButton(onClick = {
                    scope.launch {
                        val safe = title.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "NoteCraft" }
                        val fileName = "$safe.pdf"
                        val res = withContext(Dispatchers.IO) {
                            val bytes = OfficeDocumentEngine.renderMarkdownToPdfBytes(title, body)
                            OneCraftStorageExporter.saveBytesToDocuments(context, fileName, "application/pdf", bytes)
                        }
                        res.onSuccess { uri ->
                            onDocumentSaved(uri, fileName)
                            Toast.makeText(context, "Exported $fileName", Toast.LENGTH_SHORT).show()
                        }
                    }
                }) {
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = "Export PDF")
                }
                if (page.id > 0L) {
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete note", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Page Title") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            // OneNote Action Ribbon: Draw, Voice Memo, Photo, Math Solver, Checklist
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = showInkCanvas,
                    onClick = { showInkCanvas = !showInkCanvas },
                    label = { Text("Ink Canvas") },
                    leadingIcon = { Icon(Icons.Rounded.Draw, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
                FilterChip(
                    selected = isRecording,
                    onClick = {
                        if (isRecording) {
                            stopRecordingAudio()
                        } else if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                            startRecordingAudio()
                        } else {
                            recordAudioPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    label = { Text(if (isRecording) "Stop Rec" else "Voice Memo") },
                    leadingIcon = { Icon(if (isRecording) Icons.Rounded.Stop else Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
                OutlinedButton(onClick = {
                    imagePickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }) {
                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Photo")
                }
                OutlinedButton(
                    onClick = {
                        mathResult = MathExpressionSolver.solve(mathQuery)
                        showMathDialog = true
                    },
                    modifier = Modifier.testTag("note_math_solver_btn")
                ) {
                    Icon(Icons.Rounded.Calculate, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Math")
                }
                OutlinedButton(onClick = { body = body + "\n- [ ] " }) {
                    Icon(Icons.Rounded.CheckBox, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("To-Do")
                }
            }

            // OneNote Tags Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OneNoteTags.forEach { (key, label) ->
                    val selected = key in activeTags
                    FilterChip(
                        selected = selected,
                        onClick = {
                            activeTags = if (selected) activeTags - key else activeTags + key
                        },
                        label = { Text(label) }
                    )
                }
            }

            // Toggleable Freehand Ink & Highlighter Canvas
            if (showInkCanvas) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    color = Color(0xFFFFFDF7),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            NoteInkTool.entries.forEach { t ->
                                FilterChip(
                                    selected = inkTool == t,
                                    onClick = { inkTool = t },
                                    label = { Text(t.label) }
                                )
                            }
                            Spacer(Modifier.weight(1f))
                            IconButton(
                                enabled = inkStrokes.isNotEmpty(),
                                onClick = { inkStrokes.removeAt(inkStrokes.lastIndex) }
                            ) { Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo stroke") }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(Color(0xFF0F172A), Color(0xFF2563EB), Color(0xFFDC2626), Color(0xFF16A34A), Color(0xFFEAB308)).forEach { c ->
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(c)
                                        .border(if (inkColor == c) 2.dp else 0.dp, Color.Gray, CircleShape)
                                        .clickable { inkColor = c }
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White)
                                .pointerInput(inkTool, inkColor) {
                                    detectDragGestures(
                                        onDragStart = { pos ->
                                            if (inkTool == NoteInkTool.ERASER) {
                                                if (inkStrokes.isNotEmpty()) inkStrokes.removeAt(inkStrokes.lastIndex)
                                            } else {
                                                activeDragStroke = listOf(pos.x to pos.y)
                                            }
                                        },
                                        onDrag = { change, _ ->
                                            if (inkTool != NoteInkTool.ERASER) {
                                                activeDragStroke = activeDragStroke + (change.position.x to change.position.y)
                                            }
                                        },
                                        onDragEnd = {
                                            if (inkTool != NoteInkTool.ERASER && activeDragStroke.size >= 2) {
                                                val isHl = inkTool == NoteInkTool.HIGHLIGHTER
                                                val argb = if (isHl) Color(0x66FFEB3B).toArgb() else inkColor.toArgb()
                                                inkStrokes.add(NoteStrokeData(argb, if (isHl) 24f else 5f, activeDragStroke))
                                            }
                                            activeDragStroke = emptyList()
                                        }
                                    )
                                }
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                inkStrokes.forEach { st ->
                                    if (st.points.size >= 2) {
                                        val p = Path().apply {
                                            moveTo(st.points.first().first, st.points.first().second)
                                            st.points.drop(1).forEach { (x, y) -> lineTo(x, y) }
                                        }
                                        drawPath(p, Color(st.colorArgb), style = Stroke(st.widthPx, cap = StrokeCap.Round, join = StrokeJoin.Round))
                                    }
                                }
                                if (activeDragStroke.size >= 2) {
                                    val p = Path().apply {
                                        moveTo(activeDragStroke.first().first, activeDragStroke.first().second)
                                        activeDragStroke.drop(1).forEach { (x, y) -> lineTo(x, y) }
                                    }
                                    val isHl = inkTool == NoteInkTool.HIGHLIGHTER
                                    drawPath(
                                        p,
                                        if (isHl) Color(0x66FFEB3B) else inkColor,
                                        style = Stroke(if (isHl) 24f else 5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Rich Note Body Editor
            OutlinedTextField(
                value = body,
                onValueChange = { body = it },
                label = { Text("Notes, Checklists & Equations") },
                minLines = 8,
                modifier = Modifier.fillMaxWidth()
            )

            // Attached Voice Memos
            if (voiceMemos.isNotEmpty()) {
                Text("Voice Memos (${voiceMemos.size})", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                voiceMemos.forEachIndexed { idx, path ->
                    val isPlayingThis = playingMemoPath == path
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            IconButton(onClick = {
                                if (isPlayingThis) {
                                    runCatching { mediaPlayer?.stop(); mediaPlayer?.release() }
                                    mediaPlayer = null
                                    playingMemoPath = null
                                } else {
                                    runCatching {
                                        mediaPlayer?.stop(); mediaPlayer?.release()
                                        val mp = MediaPlayer().apply {
                                            setDataSource(path)
                                            prepare()
                                            start()
                                            setOnCompletionListener { playingMemoPath = null }
                                        }
                                        mediaPlayer = mp
                                        playingMemoPath = path
                                    }.onFailure {
                                        Toast.makeText(context, "Unable to play audio memo", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }) {
                                Icon(if (isPlayingThis) Icons.Rounded.Stop else Icons.Rounded.PlayArrow, contentDescription = "Play voice memo")
                            }
                            Text("Voice Memo #${idx + 1}", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            IconButton(onClick = { voiceMemos.removeAt(idx) }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Remove memo", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            // Attached Photos / Scans
            if (attachedImages.isNotEmpty()) {
                Text("Embedded Images (${attachedImages.size})", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(attachedImages) { uriStr ->
                        AsyncImage(
                            model = Uri.parse(uriStr),
                            contentDescription = "Note attachment",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(110.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    // Offline Math Expression & Algebra Solver Dialog
    if (showMathDialog) {
        AlertDialog(
            onDismissRequest = { showMathDialog = false },
            title = { Text("Offline Math Solver", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = mathQuery,
                        onValueChange = {
                            mathQuery = it
                            mathResult = MathExpressionSolver.solve(it)
                        },
                        label = { Text("Expression or Equation (e.g. x^2 - 5x + 6 = 0)") },
                        singleLine = true
                    )
                    mathResult?.let { res ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = res.answer.ifBlank { "—" },
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = if (res.isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                )
                                res.steps.forEach { step ->
                                    Text("• $step", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = mathResult != null && !mathResult!!.isError,
                    onClick = {
                        val res = mathResult!!
                        val block = buildString {
                            append("\n\n### Math: `${res.input}`\n")
                            append("**Answer:** ${res.answer}\n")
                            res.steps.forEach { append("- $it\n") }
                        }
                        body += block
                        showMathDialog = false
                    }
                ) { Text("Insert in Note") }
            },
            dismissButton = { TextButton(onClick = { showMathDialog = false }) { Text("Close") } }
        )
    }
}

@Composable
private fun NotePageListCard(page: NotePageEntity, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                page.title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (page.contentMarkdown.isNotBlank()) {
                Text(
                    page.contentMarkdown.replace("\n", " "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            val tags = page.tagsCsv.split(',').filter { it.isNotBlank() }
            if (tags.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    tags.forEach { t ->
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                        ) {
                            Text(
                                "#$t",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ColorSwatchPicker(colors: List<Long>, selected: Long, onSelect: (Long) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        colors.forEach { hex ->
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Color(hex))
                    .border(if (selected == hex) 2.5.dp else 1.dp, Color.Gray, CircleShape)
                    .clickable { onSelect(hex) }
            )
        }
    }
}

private fun sha256Hex(input: String): String {
    val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
    return digest.joinToString("") { "%02x".format(it) }
}
