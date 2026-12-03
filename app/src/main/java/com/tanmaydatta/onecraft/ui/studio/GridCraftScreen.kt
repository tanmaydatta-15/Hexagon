/*
 * OneCraft — Unified Offline-First Media & Creative Suite
 * Copyright (C) 2025-2026 Tanmay Datta
 * GridCraft Spreadsheet & Data Grid supporting CSV / XLSX import, Rust/Kotlin formula evaluation
 * (=SUM, =AVERAGE, =MIN, =MAX, =COUNT, =IF), column sort, cell search, and quick chart previews.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui.studio

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.SortByAlpha
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tanmaydatta.onecraft.nativecore.OneCraftCoreBridge
import com.tanmaydatta.onecraft.ui.components.OneCraftSubScreenHeader
import com.tanmaydatta.onecraft.ui.theme.TabularMonoTextStyle
import com.tanmaydatta.onecraft.ui.theme.glassBorderColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.zip.ZipInputStream

@Composable
fun GridCraftScreen(
    initialUri: Uri? = null,
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val rows = remember {
        mutableStateListOf(
            mutableListOf("Track / Asset", "Size MB", "Bitrate", "Status"),
            mutableListOf("Master Mix", "42.5", "1411", "FLAC"),
            mutableListOf("AV1 Clip", "18.2", "3200", "AV1"),
            mutableListOf("Photo Batch", "6.8", "85", "AVIF"),
            mutableListOf("Total", "=SUM(B2:B4)", "=AVERAGE(C2:C4)", "=IF(B5>50,1,0)")
        )
    }

    var selectedRow by remember { mutableIntStateOf(4) }
    var selectedCol by remember { mutableIntStateOf(1) }
    var formulaText by remember { mutableStateOf(rows[4][1]) }
    var searchQuery by remember { mutableStateOf("") }
    var showChart by remember { mutableStateOf(false) }

    fun loadUri(uri: Uri) {
        scope.launch {
            val parsed = withContext(Dispatchers.IO) {
                runCatching {
                    val mime = context.contentResolver.getType(uri).orEmpty()
                    val name = uri.lastPathSegment.orEmpty().lowercase()
                    if (name.endsWith(".xlsx") || mime.contains("spreadsheetml")) {
                        parseSimpleXlsx(context, uri)
                    } else {
                        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { br ->
                            br.readLines().filter { it.isNotBlank() }.map { line ->
                                line.split(',').map { it.trim().trim('"') }.toMutableList()
                            }
                        } ?: emptyList()
                    }
                }.getOrDefault(emptyList())
            }
            if (parsed.isNotEmpty()) {
                val maxCols = parsed.maxOf { it.size }.coerceAtLeast(4)
                rows.clear()
                parsed.forEach { r ->
                    while (r.size < maxCols) r.add("")
                    rows.add(r)
                }
                selectedRow = 0
                selectedCol = 0
                formulaText = rows.firstOrNull()?.firstOrNull().orEmpty()
                onShowMessage("Loaded ${rows.size} rows into GridCraft")
            }
        }
    }

    LaunchedEffect(initialUri) {
        initialUri?.let { loadUri(it) }
    }

    val openCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { loadUri(it) }
    }

    // Build numeric cell map for formula evaluation
    val numericMap = remember(rows.toList().map { it.toList() }) {
        val map = linkedMapOf<String, Double>()
        rows.forEachIndexed { rIdx, row ->
            row.forEachIndexed { cIdx, raw ->
                if (!raw.trim().startsWith("=")) {
                    raw.trim().toDoubleOrNull()?.let { num ->
                        map["${colLabel(cIdx)}${rIdx + 1}"] = num
                    }
                }
            }
        }
        // Second pass for simple dependent formulas
        rows.forEachIndexed { rIdx, row ->
            row.forEachIndexed { cIdx, raw ->
                if (raw.trim().startsWith("=")) {
                    OneCraftCoreBridge.evaluateSpreadsheetFormula(raw, map)?.let { v ->
                        map["${colLabel(cIdx)}${rIdx + 1}"] = v
                    }
                }
            }
        }
        map
    }

    fun displayValue(raw: String): String {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("=")) return raw
        val evaluated = OneCraftCoreBridge.evaluateSpreadsheetFormula(trimmed, numericMap)
        return if (evaluated != null) {
            if (evaluated == evaluated.toLong().toDouble()) evaluated.toLong().toString()
            else "%.2f".format(evaluated)
        } else {
            "#ERR"
        }
    }

    val colCount = rows.maxOfOrNull { it.size } ?: 4
    val hScroll = rememberScrollState()

    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("grid_craft_screen"),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            OneCraftSubScreenHeader(
                title = "GridCraft Sheet",
                subtitle = "CSV / XLSX Grid • Rust/Kotlin Formula Evaluator",
                onBack = onBack,
                backTestTag = "grid_craft_back_btn"
            )

            // Action Controls
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = { openCsvLauncher.launch(arrayOf("text/csv", "text/comma-separated-values", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", "*/*")) },
                    shape = CircleShape
                ) {
                    Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Open")
                }
                FilterChip(
                    selected = showChart,
                    onClick = { showChart = !showChart },
                    label = { Text("Chart") },
                    leadingIcon = { Icon(Icons.Rounded.BarChart, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
                OutlinedButton(
                    onClick = {
                        if (rows.size > 2) {
                            val header = rows.first()
                            val sortedBody = rows.drop(1).sortedBy { it.getOrNull(selectedCol).orEmpty().lowercase() }
                            rows.clear()
                            rows.add(header)
                            rows.addAll(sortedBody)
                            onShowMessage("Sorted by column ${colLabel(selectedCol)}")
                        }
                    },
                    shape = CircleShape
                ) {
                    Icon(Icons.Rounded.SortByAlpha, contentDescription = null, modifier = Modifier.size(16.dp))
                }
                OutlinedButton(
                    onClick = { rows.add(MutableList(colCount) { "" }) },
                    shape = CircleShape
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text("Row")
                }
            }

            // Formula Bar & Cell Search
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = formulaText,
                    onValueChange = { updated ->
                        formulaText = updated
                        if (selectedRow in rows.indices && selectedCol in rows[selectedRow].indices) {
                            val copy = rows[selectedRow].toMutableList()
                            copy[selectedCol] = updated
                            rows[selectedRow] = copy
                        }
                    },
                    label = { Text("Cell ${colLabel(selectedCol)}${selectedRow + 1} (fx)") },
                    singleLine = true,
                    modifier = Modifier.weight(1.4f)
                )
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text("Find") },
                    singleLine = true,
                    modifier = Modifier.weight(0.8f)
                )
            }

            // Optional Quick Chart Preview of Active Numeric Column
            if (showChart) {
                val values = rows.drop(1).mapNotNull { r ->
                    val v = displayValue(r.getOrNull(selectedCol).orEmpty()).toDoubleOrNull()
                    val label = r.firstOrNull().orEmpty()
                    if (v != null) label to v.toFloat() else null
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.glassBorderColor()),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp)
                        .padding(horizontal = 14.dp, vertical = 4.dp)
                ) {
                    if (values.isEmpty()) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("Select a numeric column to preview chart", style = MaterialTheme.typography.bodySmall)
                        }
                    } else {
                        val maxV = (values.maxOfOrNull { it.second } ?: 1f).coerceAtLeast(1f)
                        val barColor = MaterialTheme.colorScheme.primary
                        Canvas(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                            val barW = (size.width / (values.size * 1.6f)).coerceAtMost(48f)
                            val gap = (size.width - barW * values.size) / (values.size + 1)
                            values.forEachIndexed { idx, (_, v) ->
                                val bh = ((v / maxV).coerceIn(0.05f, 1f)) * size.height
                                val left = gap + idx * (barW + gap)
                                drawRect(
                                    color = barColor,
                                    topLeft = Offset(left, size.height - bh),
                                    size = Size(barW, bh)
                                )
                            }
                        }
                    }
                }
            }

            // 2D Spreadsheet Grid
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 14.dp, vertical = 6.dp)
                    .horizontalScroll(hScroll)
            ) {
                // Column Headers (A, B, C, D...)
                item {
                    Row {
                        Box(
                            modifier = Modifier
                                .width(42.dp)
                                .height(34.dp)
                                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                                .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                            contentAlignment = Alignment.Center
                        ) { Text("#", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold) }
                        for (c in 0 until colCount) {
                            Box(
                                modifier = Modifier
                                    .width(108.dp)
                                    .height(34.dp)
                                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                                    .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(colLabel(c), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                itemsIndexed(rows) { rIdx, row ->
                    Row {
                        Box(
                            modifier = Modifier
                                .width(42.dp)
                                .height(42.dp)
                                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                            contentAlignment = Alignment.Center
                        ) { Text("${rIdx + 1}", style = TabularMonoTextStyle) }

                        for (cIdx in 0 until colCount) {
                            val rawVal = row.getOrElse(cIdx) { "" }
                            val shown = displayValue(rawVal)
                            val isSelected = rIdx == selectedRow && cIdx == selectedCol
                            val isMatch = searchQuery.isNotBlank() && shown.contains(searchQuery, ignoreCase = true)
                            Box(
                                modifier = Modifier
                                    .width(108.dp)
                                    .height(42.dp)
                                    .background(
                                        when {
                                            isSelected -> MaterialTheme.colorScheme.primaryContainer
                                            isMatch -> Color(0x44F59E0B)
                                            rIdx == 0 -> MaterialTheme.colorScheme.surfaceContainerLow
                                            else -> MaterialTheme.colorScheme.surface
                                        }
                                    )
                                    .border(
                                        width = if (isSelected) 1.5.dp else 0.5.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                    )
                                    .clickable {
                                        selectedRow = rIdx
                                        selectedCol = cIdx
                                        formulaText = rawVal
                                    }
                                    .padding(horizontal = 8.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Text(
                                    text = shown,
                                    style = if (rIdx == 0) MaterialTheme.typography.labelMedium else MaterialTheme.typography.bodySmall,
                                    fontWeight = if (rIdx == 0 || rawVal.startsWith("=")) FontWeight.Bold else FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            Button(
                onClick = {
                    scope.launch {
                        val csv = rows.joinToString("\n") { r -> r.joinToString(",") { cell -> "\"${displayValue(cell).replace("\"", "\"\"")}\"" } }
                        val res = withContext(Dispatchers.IO) {
                            OneCraftStorageExporter.saveBytesToDocuments(
                                context,
                                "GridCraft_${System.currentTimeMillis()}.csv",
                                "text/csv",
                                csv.toByteArray(Charsets.UTF_8)
                            )
                        }
                        onShowMessage(if (res.isSuccess) "Exported CSV to Documents/OneCraft/" else "CSV export failed")
                    }
                },
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Icon(Icons.Rounded.SaveAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Export Spreadsheet (.csv) to Documents/OneCraft/")
            }
        }
    }
}

private fun colLabel(index: Int): String {
    var c = index + 1
    val sb = StringBuilder()
    while (c > 0) {
        val rem = (c - 1) % 26
        sb.append(('A'.code + rem).toChar())
        c = (c - 1) / 26
    }
    return sb.reverse().toString()
}

private fun parseSimpleXlsx(context: android.content.Context, uri: Uri): List<MutableList<String>> {
    val sharedStrings = mutableListOf<String>()
    var sheetXml = ""
    context.contentResolver.openInputStream(uri)?.use { stream ->
        ZipInputStream(stream).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                when (entry.name) {
                    "xl/sharedStrings.xml" -> {
                        val xml = zis.bufferedReader().readText()
                        Regex("<t[^>]*>(.*?)</t>").findAll(xml).forEach { m ->
                            sharedStrings.add(m.groupValues[1])
                        }
                    }
                    "xl/worksheets/sheet1.xml" -> {
                        sheetXml = zis.bufferedReader().readText()
                    }
                }
                entry = zis.nextEntry
            }
        }
    }
    if (sheetXml.isBlank()) return emptyList()
    val out = mutableListOf<MutableList<String>>()
    Regex("<row[^>]*>(.*?)</row>").findAll(sheetXml).forEach { rowMatch ->
        val rowCells = mutableListOf<String>()
        Regex("<c([^>]*)>(.*?)</c>").findAll(rowMatch.groupValues[1]).forEach { cellMatch ->
            val attrs = cellMatch.groupValues[1]
            val inner = cellMatch.groupValues[2]
            val v = Regex("<v>(.*?)</v>").find(inner)?.groupValues?.get(1).orEmpty()
            val text = if (attrs.contains("t=\"s\"")) {
                sharedStrings.getOrElse(v.toIntOrNull() ?: -1) { v }
            } else v
            rowCells.add(text)
        }
        if (rowCells.isNotEmpty()) out.add(rowCells)
    }
    return out
}
