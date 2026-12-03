/*
 * OneCraft — Unified Offline Creative, Document & Media Suite
 * Copyright (C) 2025-2026 Tanmay Datta
 * Interactive Liquid Glass "What's New" changelog sheet surfaced after updates and in About.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui.sheets

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tanmaydatta.onecraft.BuildConfig
import com.tanmaydatta.onecraft.R
import com.tanmaydatta.onecraft.ui.glass.oneCraftGlassSurface
import com.tanmaydatta.onecraft.ui.theme.OneCraftGreenDark

private data class WhatsNewHighlight(
    val icon: ImageVector,
    val accent: Color,
    val title: String,
    val detail: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WhatsNewSheet(
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val highlights = listOf(
        WhatsNewHighlight(
            icon = Icons.Rounded.AutoAwesome,
            accent = Color(0xFFA1101D),
            title = "Welcome to OneCraft v${BuildConfig.VERSION_NAME}",
            detail = "Complete rebrand with our original woodcut crimson falcon crest, cleaner drawer-free navigation, and high-contrast Liquid Glass menus."
        ),
        WhatsNewHighlight(
            icon = Icons.Rounded.Brush,
            accent = Color(0xFFEC4899),
            title = "Full Craft Studio Creative Workbench",
            detail = "FilmCraft & CapCraft Video NLE, LightCraft Photo Studio (8 sliders + AVIF/JXL), ProCraft & ToonCraft animation canvas, and Live-Waveform Voice Forge."
        ),
        WhatsNewHighlight(
            icon = Icons.Rounded.PictureAsPdf,
            accent = Color(0xFF0EA5E9),
            title = "Offline Office & Document Suite",
            detail = "PdfCraft reader, highlighter & signature stamper, WordCraft Markdown/LRC editor with PDF export, and GridCraft CSV/XLSX spreadsheet with formula engine."
        ),
        WhatsNewHighlight(
            icon = Icons.Rounded.Download,
            accent = Color(0xFFF59E0B),
            title = "Seal-Grade Format Selector & Link Resolvers",
            detail = "Granular yt-dlp stream picker with Subtitle picker, Clip Video ranges, dual-audio merge, account-free Spotify preview & IG Carousel downloads, and auto-updating yt-dlp."
        ),
        WhatsNewHighlight(
            icon = Icons.Rounded.Memory,
            accent = Color(0xFF10B981),
            title = "Rust Native Core & Privacy Lock",
            detail = "SIMD-ready Rust core crate (onecraft-core), Biometric + PIN App Lock, Home Screen Widgets, and floating Quick Preview for external files."
        )
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.98f),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .testTag("whats_new_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_onecraft_logo),
                    contentDescription = "OneCraft crest",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(16.dp))
                )
                Column {
                    Text(
                        text = "What's New in OneCraft",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Version ${BuildConfig.VERSION_NAME} • By Tanmay Datta",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            highlights.forEach { item ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .oneCraftGlassSurface(shape = RoundedCornerShape(18.dp), elevated = true)
                        .padding(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(item.accent.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = null,
                                tint = item.accent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = item.detail,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = onDismiss,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = OneCraftGreenDark,
                    contentColor = Color.Black
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("whats_new_continue_btn")
            ) {
                Text("Start Crafting", fontWeight = FontWeight.Bold)
            }
        }
    }
}
