/*
 * OneCraft — NoteCraft Offline Hierarchical Notebook, Stickies, Ink, Voice Memos & Math Solver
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
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.StickyNote2
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.tanmaydatta.onecraft.data.local.NoteNotebookEntity
import com.tanmaydatta.onecraft.data.local.NotePageEntity
import com.tanmaydatta.onecraft.data.local.NoteSectionEntity
import com.tanmaydatta.onecraft.data.local.NoteStickyEntity
import com.tanmaydatta.onecraft.docs.MathExpressionSolver
import com.tanmaydatta.onecraft.docs.OfficeDocumentEngine
import com.tanmaydatta.onecraft.nativecore.OneCraftCoreBridge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.File

private val NOTE_TAGS = listOf("IMPORTANT", "TODO", "QUESTION", "DEFINITION", "IDEA")
private val STICKY_COLORS = listOf(0xFFFFF3C4L, 0xFFD1FAE5L, 0xFFDBEAFEL, 0xFFFCE7F3L)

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
    onDocumentSaved: (Uri, String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) { onEnsureDefaults() }

    var activeMainTab by remember { mutableStateOf(0) } // 0 = Notebooks, 1 = Stickies
    var selectedNotebookId by remember { mutableLongStateOf(0L) }
    var selectedSectionId by remember { mutableLongStateOf(0L) }
    var selectedPageId by remember { mutableLongStateOf(0L) }
    var unlockedSectionIds by remember { mutableStateOf(setOf<Long>()) }
    var tagFilter by remember { mutableStateOf<String?>(null) }

    // Ensure valid selections as Room streams update
    LaunchedEffect(notebooks) {
        if (notebooks.isNotEmpty() && notebooks.none { it.id == selectedNotebookId }) {
            selectedNotebookId = notebooks.first().id
        }
    }
    val sectionsInNotebook = remember(sections, selectedNotebookId) {
        sections.filter { it.notebookId == selectedNotebookId }
    }
    LaunchedEffect(sectionsInNotebook) {
        if (sectionsInNotebook.isNotEmpty() && sectionsInNotebook.none { it.id == selectedSectionId }) {
            selectedSectionId = sectionsInNotebook.first().id
        }
    }
    val pagesInSection = remember(pages, selectedSectionId, tagFilter) {
        pages.filter { p ->
            p.sectionId == selectedSectionId &&
                (tagFilter == null || p.tagsCsv.split(",").map { it.trim() }.contains(tagFilter))
        }
    }
    LaunchedEffect(pagesInSection) {
        if (pagesInSection.isNotEmpty() && pagesInSection.none { it.id == selectedPageId }) {
            selectedPageId = pagesInSection.first().id
        }
    }

    val activeSection = sectionsInNotebook.firstOrNull { it.id == selectedSectionId }
    val activePage = pagesInSection.firstOrNull { it.id == selectedPageId }

    var draftTitle by remember(activePage?.id) { mutableStateOf(activePage?.title ?: "Untitled Page") }
    var draftBody by remember(activePage?.id) { mutableStateOf(activePage?.contentMarkdown ?: "") }
    var draftTags by remember(activePage?.id) {
        mutableStateOf(
            activePage?.tagsCsv?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() }?.toSet() ?: emptySet()
        )
    }
    val inkStrokes = remember(activePage?.id) {
        mutableStateListOf<List<Pair<Float, Float>>>().apply {
            addAll(decodeInkStrokes(activePage?.inkStrokesJson.orEmpty()))
        }
    }
    var currentInk by remember { mutableStateOf<List<Pair<Float, Float>>>(emptyList()) }
    var showInkPad by remember { mutableStateOf(false) }

    // Voice memo state
    val memoPaths = remember(activePage?.id) {
        mutableStateListOf<String>().apply {
            addAll(decodeStringList(activePage?.voiceMemoPathsJson.orEmpty()))
        }
    }
    var recorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var isRecording by remember { mutableStateOf(false) }
    var activeRecordingPath by remember { mutableStateOf<String?>(null) }
    var mediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { recorder?.release() }
            runCatching { mediaPlayer?.release() }
        }
    }

    fun startVoiceRecording() {
        val dir = File(context.filesDir, "notecraft_memos").apply { mkdirs() }
        val file = File(dir, "memo_${System.currentTimeMillis()}.m4a")
        runCatching {
            val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            mr.setAudioSource(MediaRecorder.AudioSource.MIC)
            mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            mr.setOutputFile(file.absolutePath)
            mr.prepare()
            mr.start()
            recorder = mr
            activeRecordingPath = file.absolutePath
            isRecording = true
        }.onFailure {
            Toast.makeText(context, "Mic error: ${it.message}", Toast.LENGTH_SHORT).show()
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startVoiceRecording()
        else Toast.makeText(context, "Microphone permission denied", Toast.LENGTH_SHORT).show()
    }

    // Dialogs
    var showNewNotebookDialog by remember { mutableStateOf(false) }
    var showNewSectionDialog by remember { mutableStateOf(false) }
    var showLockDialog by remember { mutableStateOf(false) }
    var showUnlockDialog by remember { mutableStateOf<NoteSectionEntity?>(null) }
    var dialogTextInput by remember { mutableStateOf("") }
    var showNewStickyDialog by remember { mutableStateOf(false) }
    var stickyTitleDraft by remember { mutableStateOf("") }
    var stickyBodyDraft by remember { mutableStateOf("") }
    var stickyColorDraft by remember { mutableLongStateOf(STICKY_COLORS.first()) }

    fun saveCurrentPage() {
        val target = activePage ?: NotePageEntity(sectionId = selectedSectionId, title = draftTitle)
        onSavePage(
            target.copy(
                title = draftTitle.ifBlank { "Untitled Page" },
                contentMarkdown = draftBody,
                tagsCsv = draftTags.joinToString(","),
                inkStrokesJson = encodeInkStrokes(inkStrokes),
                voiceMemoPathsJson = encodeStringList(memoPaths),
                updatedAtMs = System.currentTimeMillis()
            )
        )
        Toast.makeText(context, "Saved note offline", Toast.LENGTH_SHORT).show()
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("note_craft_screen"),
        topBar = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("note_back_btn")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("NoteCraft Studio", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        Text("Notebooks • Sticky Notes • Ink • Voice • Math", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (activeMainTab == 0 && activePage != null) {
                        IconButton(onClick = { saveCurrentPage() }) {
                            Icon(Icons.Rounded.Save, contentDescription = "Save Note")
                        }
                        IconButton(onClick = {
                            scope.launch {
                                val safe = OneCraftCoreBridge.sanitizeFilename(draftTitle).ifBlank { "Note" }
                                val fileName = "$safe.pdf"
                                val rich = OfficeDocumentEngine.parsePlainOrLegacyToRichDoc(draftTitle, draftBody)
                                val bytes = OfficeDocumentEngine.renderRichDocToPdfBytes(rich)
                                withContext(Dispatchers.IO) {
                                    OneCraftStorageExporter.saveBytesToDocuments(context, fileName, "application/pdf", bytes)
                                }.onSuccess { uri ->
                                    onDocumentSaved(uri, fileName)
                                    Toast.makeText(context, "Exported $fileName", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }) {
                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = "Export Note PDF")
                        }
                    }
                }
                PrimaryTabRow(selectedTabIndex = activeMainTab) {
                    Tab(selected = activeMainTab == 0, onClick = { activeMainTab = 0 }, text = { Text("Notebooks") })
                    Tab(selected = activeMainTab == 1, onClick = { activeMainTab = 1 }, text = { Text("Sticky Notes (${stickies.size})") })
                }
            }
        }
    ) { innerPadding ->
        if (activeMainTab == 1) {
            // Sticky Notes Wall
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        stickyTitleDraft = ""
                        stickyBodyDraft = ""
                        showNewStickyDialog = true
                    },
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.StickyNote2, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("New Quick Sticky Note")
                }

                stickies.forEach { st ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(st.colorHex),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    st.title.ifBlank { "Sticky" },
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color(0xFF0F172A),
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = { onDeleteSticky(st.id) }, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete Sticky", tint = Color(0xFF334155), modifier = Modifier.size(18.dp))
                                }
                            }
                            Text(st.body, style = MaterialTheme.typography.bodySmall, color = Color(0xFF1E293B))
                        }
                    }
                }
            }
        } else {
            // Notebooks + Sections + Rich Page Canvas
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Notebooks Strip
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(notebooks) { nb ->
                        FilterChip(
                            selected = nb.id == selectedNotebookId,
                            onClick = { selectedNotebookId = nb.id },
                            label = { Text(nb.title) }
                        )
                    }
                    item {
                        OutlinedButton(
                            onClick = { dialogTextInput = ""; showNewNotebookDialog = true },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text("Notebook")
                        }
                    }
                }

                // Color-Coded Sections Strip
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(sectionsInNotebook) { sec ->
                        val lockedOut = sec.isLocked && sec.id !in unlockedSectionIds
                        FilterChip(
                            selected = sec.id == selectedSectionId,
                            onClick = {
                                if (lockedOut) showUnlockDialog = sec else selectedSectionId = sec.id
                            },
                            leadingIcon = {
                                if (sec.isLocked) {
                                    Icon(
                                        if (lockedOut) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp)
                                    )
                                } else {
                                    Box(Modifier.size(10.dp).clip(CircleShape).background(Color(sec.colorHex)))
                                }
                            },
                            label = { Text(sec.title) }
                        )
                    }
                    item {
                        OutlinedButton(
                            onClick = { dialogTextInput = ""; showNewSectionDialog = true },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text("Section")
                        }
                    }
                    activeSection?.let { sec ->
                        item {
                            IconButton(onClick = {
                                if (sec.isLocked) onSetSectionLock(sec.id, false, "")
                                else { dialogTextInput = ""; showLockDialog = true }
                            }) {
                                Icon(
                                    if (sec.isLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                    contentDescription = "Lock/Unlock Section"
                                )
                            }
                        }
                    }
                }

                val isLockedOut = activeSection?.let { it.isLocked && it.id !in unlockedSectionIds } == true
                if (isLockedOut) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(40.dp))
                            Text("This section is PIN-protected.", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            Button(onClick = { showUnlockDialog = activeSection }) { Text("Enter PIN to Unlock") }
                        }
                    }
                } else {
                    // Tag Filter Strip
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item {
                            FilterChip(selected = tagFilter == null, onClick = { tagFilter = null }, label = { Text("All Pages") })
                        }
                        items(NOTE_TAGS) { tag ->
                            FilterChip(selected = tagFilter == tag, onClick = { tagFilter = if (tagFilter == tag) null else tag }, label = { Text(tag) })
                        }
                    }

                    // Pages Selector Row
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(pagesInSection) { p ->
                            FilterChip(
                                selected = p.id == selectedPageId,
                                onClick = { selectedPageId = p.id },
                                label = { Text(p.title.take(18), maxLines = 1, overflow = TextOverflow.Ellipsis) }
                            )
                        }
                        item {
                            OutlinedButton(
                                onClick = {
                                    onSavePage(
                                        NotePageEntity(
                                            sectionId = selectedSectionId,
                                            title = "Page ${pagesInSection.size + 1}",
                                            contentMarkdown = ""
                                        )
                                    )
                                },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Text("Page")
                            }
                        }
                    }

                    // Active Note Editor
                    OutlinedTextField(
                        value = draftTitle,
                        onValueChange = { draftTitle = it },
                        label = { Text("Page Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Note Tags on Active Page
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(NOTE_TAGS) { tag ->
                            val hasTag = tag in draftTags
                            FilterChip(
                                selected = hasTag,
                                onClick = { draftTags = if (hasTag) draftTags - tag else draftTags + tag },
                                label = { Text(tag) }
                            )
                        }
                    }

                    // Tools: Math Solver, Ink Pad, Voice Memo
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { draftBody = MathExpressionSolver.solveAllLines(draftBody) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Calculate, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Solve Math", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { showInkPad = !showInkPad },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Draw, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (showInkPad) "Hide Ink" else "Ink Pad", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                if (isRecording) {
                                    runCatching { recorder?.stop() }
                                    runCatching { recorder?.release() }
                                    recorder = null
                                    isRecording = false
                                    activeRecordingPath?.let { memoPaths.add(it) }
                                    activeRecordingPath = null
                                } else {
                                    val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                    if (granted) startVoiceRecording()
                                    else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(if (isRecording) Icons.Rounded.Stop else Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isRecording) "Stop" else "Voice", maxLines = 1)
                        }
                    }

                    OutlinedTextField(
                        value = draftBody,
                        onValueChange = { draftBody = it },
                        label = { Text("Notes & Equations (try 45 * 12 = then tap Solve Math)") },
                        minLines = 7,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (showInkPad) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Freehand Ink Sketch", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), modifier = Modifier.weight(1f))
                                TextButton(onClick = { inkStrokes.clear(); currentInk = emptyList() }) { Text("Clear Ink") }
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(180.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.White)
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                                    .pointerInput(Unit) {
                                        detectDragGestures(
                                            onDragStart = { offset ->
                                                currentInk = listOf((offset.x / size.width) to (offset.y / size.height))
                                            },
                                            onDrag = { change, _ ->
                                                currentInk = currentInk + ((change.position.x / size.width) to (change.position.y / size.height))
                                            },
                                            onDragEnd = {
                                                if (currentInk.size >= 2) inkStrokes.add(currentInk)
                                                currentInk = emptyList()
                                            }
                                        )
                                    }
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    (inkStrokes + listOf(currentInk)).forEach { pts ->
                                        if (pts.size >= 2) {
                                            val path = Path().apply {
                                                moveTo(pts.first().first * size.width, pts.first().second * size.height)
                                                pts.drop(1).forEach { (x, y) -> lineTo(x * size.width, y * size.height) }
                                            }
                                            drawPath(path, Color(0xFF1E293B), style = Stroke(5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (memoPaths.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Voice Memos (${memoPaths.size})", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                                memoPaths.forEachIndexed { idx, path ->
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(onClick = {
                                            runCatching {
                                                mediaPlayer?.release()
                                                mediaPlayer = MediaPlayer().apply {
                                                    setDataSource(path)
                                                    prepare()
                                                    start()
                                                }
                                            }.onFailure { Toast.makeText(context, "Unable to play memo", Toast.LENGTH_SHORT).show() }
                                        }) {
                                            Icon(Icons.Rounded.PlayArrow, contentDescription = "Play voice memo")
                                        }
                                        Text("Voice Memo ${idx + 1}", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                                        IconButton(onClick = { memoPaths.removeAt(idx) }) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete memo")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(onClick = { saveCurrentPage() }, shape = CircleShape, modifier = Modifier.weight(1f)) {
                            Text("Save Note Page")
                        }
                        if (activePage != null && pagesInSection.size > 1) {
                            OutlinedButton(
                                onClick = { onDeletePage(activePage.id) },
                                shape = CircleShape
                            ) { Text("Delete Page") }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
            }
        }
    }

    if (showNewNotebookDialog) {
        AlertDialog(
            onDismissRequest = { showNewNotebookDialog = false },
            title = { Text("New Notebook") },
            text = { OutlinedTextField(value = dialogTextInput, onValueChange = { dialogTextInput = it }, label = { Text("Notebook title") }) },
            confirmButton = {
                Button(onClick = {
                    onCreateNotebook(dialogTextInput.ifBlank { "Notebook" }, 0xFF7C3AED)
                    showNewNotebookDialog = false
                }) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showNewNotebookDialog = false }) { Text("Cancel") } }
        )
    }

    if (showNewSectionDialog) {
        AlertDialog(
            onDismissRequest = { showNewSectionDialog = false },
            title = { Text("New Section") },
            text = { OutlinedTextField(value = dialogTextInput, onValueChange = { dialogTextInput = it }, label = { Text("Section title") }) },
            confirmButton = {
                Button(onClick = {
                    onCreateSection(selectedNotebookId, dialogTextInput.ifBlank { "Section" }, 0xFF2563EB)
                    showNewSectionDialog = false
                }) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showNewSectionDialog = false }) { Text("Cancel") } }
        )
    }

    if (showLockDialog && activeSection != null) {
        AlertDialog(
            onDismissRequest = { showLockDialog = false },
            title = { Text("Lock Section with PIN") },
            text = {
                OutlinedTextField(
                    value = dialogTextInput,
                    onValueChange = { dialogTextInput = it },
                    label = { Text("4+ char PIN") },
                    visualTransformation = PasswordVisualTransformation()
                )
            },
            confirmButton = {
                Button(enabled = dialogTextInput.length >= 4, onClick = {
                    onSetSectionLock(activeSection.id, true, dialogTextInput.hashCode().toString())
                    showLockDialog = false
                }) { Text("Lock") }
            },
            dismissButton = { TextButton(onClick = { showLockDialog = false }) { Text("Cancel") } }
        )
    }

    showUnlockDialog?.let { sec ->
        var pinAttempt by remember(sec.id) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showUnlockDialog = null },
            title = { Text("Unlock \"${sec.title}\"") },
            text = {
                OutlinedTextField(
                    value = pinAttempt,
                    onValueChange = { pinAttempt = it },
                    label = { Text("Enter PIN") },
                    visualTransformation = PasswordVisualTransformation()
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (pinAttempt.hashCode().toString() == sec.pinHash || sec.pinHash.isBlank()) {
                        unlockedSectionIds = unlockedSectionIds + sec.id
                        selectedSectionId = sec.id
                        showUnlockDialog = null
                    } else {
                        Toast.makeText(context, "Incorrect PIN", Toast.LENGTH_SHORT).show()
                    }
                }) { Text("Unlock") }
            },
            dismissButton = { TextButton(onClick = { showUnlockDialog = null }) { Text("Cancel") } }
        )
    }

    if (showNewStickyDialog) {
        AlertDialog(
            onDismissRequest = { showNewStickyDialog = false },
            title = { Text("New Sticky Note") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = stickyTitleDraft, onValueChange = { stickyTitleDraft = it }, label = { Text("Title") })
                    OutlinedTextField(value = stickyBodyDraft, onValueChange = { stickyBodyDraft = it }, label = { Text("Note body") }, minLines = 3)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        STICKY_COLORS.forEach { hex ->
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(Color(hex))
                                    .border(if (stickyColorDraft == hex) 2.dp else 0.5.dp, Color(0xFF0F172A), CircleShape)
                                    .clickable { stickyColorDraft = hex }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSaveSticky(NoteStickyEntity(title = stickyTitleDraft, body = stickyBodyDraft, colorHex = stickyColorDraft))
                    showNewStickyDialog = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showNewStickyDialog = false }) { Text("Cancel") } }
        )
    }
}

private fun encodeInkStrokes(strokes: List<List<Pair<Float, Float>>>): String {
    val root = JSONArray()
    strokes.forEach { st ->
        val arr = JSONArray()
        st.forEach { (x, y) ->
            arr.put(JSONArray().put(x.toDouble()).put(y.toDouble()))
        }
        root.put(arr)
    }
    return root.toString()
}

private fun decodeInkStrokes(json: String): List<List<Pair<Float, Float>>> = runCatching {
    if (json.isBlank()) return emptyList()
    val root = JSONArray(json)
    buildList {
        for (i in 0 until root.length()) {
            val stArr = root.getJSONArray(i)
            val pts = buildList {
                for (j in 0 until stArr.length()) {
                    val p = stArr.getJSONArray(j)
                    add(p.getDouble(0).toFloat() to p.getDouble(1).toFloat())
                }
            }
            if (pts.isNotEmpty()) add(pts)
        }
    }
}.getOrDefault(emptyList())

private fun encodeStringList(items: List<String>): String = JSONArray().apply { items.forEach { put(it) } }.toString()

private fun decodeStringList(json: String): List<String> = runCatching {
    if (json.isBlank()) return emptyList()
    val arr = JSONArray(json)
    buildList { for (i in 0 until arr.length()) add(arr.getString(i)) }
}.getOrDefault(emptyList())
