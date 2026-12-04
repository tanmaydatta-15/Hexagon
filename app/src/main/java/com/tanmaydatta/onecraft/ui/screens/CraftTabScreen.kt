package com.tanmaydatta.onecraft.ui.screens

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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.DeveloperBoard
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.MovieFilter
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tanmaydatta.onecraft.R
import com.tanmaydatta.onecraft.ui.components.OneCraftBrandEmblem
import com.tanmaydatta.onecraft.ui.components.OneCraftGlassIconPill
import com.tanmaydatta.onecraft.ui.glass.GlassFeel
import com.tanmaydatta.onecraft.ui.glass.LocalOneCraftHaptics
import com.tanmaydatta.onecraft.ui.glass.glassPressScale
import com.tanmaydatta.onecraft.ui.studio.CraftStudioTool
import com.tanmaydatta.onecraft.ui.theme.glassBorderColor

private data class CraftLaunchItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val badge: String,
    val icon: ImageVector,
    val accentStart: Color,
    val accentEnd: Color,
    val onClick: () -> Unit
)

/**
 * Dedicated Craft Tab (Tab #2 in the 5-Tab Glass Bar).
 * Houses organized launch cards for all 11 offline creative, document, audio & video tools.
 */
@Composable
fun CraftTabScreen(
    onOpenCraftStudio: (CraftStudioTool) -> Unit,
    onOpenVideoCompressor: () -> Unit,
    onOpenCodecDiagnostics: () -> Unit,
    onOpenCustomizeDock: () -> Unit,
    onOpenSettings: () -> Unit,
    onLogoClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val videoTools = listOf(
        CraftLaunchItem(
            id = "filmcraft",
            title = "FilmCraft",
            subtitle = "Multi-clip trim, aspect crop & Media3 export",
            badge = "VIDEO NLE",
            icon = Icons.Rounded.MovieFilter,
            accentStart = Color(0xFFE11D48),
            accentEnd = Color(0xFF9F1239),
            onClick = { onOpenCraftStudio(CraftStudioTool.FILM_CAP_CRAFT) }
        ),
        CraftLaunchItem(
            id = "capcraft",
            title = "CapCraft",
            subtitle = "Timed captions, speed ramp & reels export",
            badge = "CAPTIONS",
            icon = Icons.Rounded.ClosedCaption,
            accentStart = Color(0xFFF97316),
            accentEnd = Color(0xFFC2410C),
            onClick = { onOpenCraftStudio(CraftStudioTool.FILM_CAP_CRAFT) }
        ),
        CraftLaunchItem(
            id = "video_compressor",
            title = "Video Compressor",
            subtitle = "Media3 H.264 / HEVC shrinker (480p–1080p)",
            badge = "MEDIA3",
            icon = Icons.Rounded.Compress,
            accentStart = Color(0xFF0EA5E9),
            accentEnd = Color(0xFF0369A1),
            onClick = onOpenVideoCompressor
        )
    )

    val photoPaintTools = listOf(
        CraftLaunchItem(
            id = "lightcraft",
            title = "LightCraft",
            subtitle = "8 ColorMatrix sliders, batch AVIF/WebP & EXIF scrub",
            badge = "PHOTO",
            icon = Icons.Rounded.AutoFixHigh,
            accentStart = Color(0xFF2563EB),
            accentEnd = Color(0xFF1D4ED8),
            onClick = { onOpenCraftStudio(CraftStudioTool.LIGHT_CRAFT) }
        ),
        CraftLaunchItem(
            id = "procraft",
            title = "ProCraft",
            subtitle = "Multi-layer paint canvas, HSV wheel & brush engine",
            badge = "PAINT",
            icon = Icons.Rounded.Brush,
            accentStart = Color(0xFF7C3AED),
            accentEnd = Color(0xFF5B21B6),
            onClick = { onOpenCraftStudio(CraftStudioTool.PRO_TOON_CRAFT) }
        ),
        CraftLaunchItem(
            id = "tooncraft",
            title = "ToonCraft",
            subtitle = "Onion-skin frame timeline, FPS loop & MP4 export",
            badge = "2D ANIM",
            icon = Icons.Rounded.Animation,
            accentStart = Color(0xFFEC4899),
            accentEnd = Color(0xFFBE185D),
            onClick = { onOpenCraftStudio(CraftStudioTool.PRO_TOON_CRAFT) }
        )
    )

    val documentTools = listOf(
        CraftLaunchItem(
            id = "pdfcraft",
            title = "PdfCraft",
            subtitle = "PDFBox merge/split, reflow, Read Aloud & sign",
            badge = "PDF",
            icon = Icons.Rounded.PictureAsPdf,
            accentStart = Color(0xFFDC2626),
            accentEnd = Color(0xFF991B1B),
            onClick = { onOpenCraftStudio(CraftStudioTool.PDF_CRAFT) }
        ),
        CraftLaunchItem(
            id = "wordcraft",
            title = "WordCraft",
            subtitle = "Markdown & .lrc synced lyrics with live preview",
            badge = "WRITER",
            icon = Icons.Rounded.EditNote,
            accentStart = Color(0xFF059669),
            accentEnd = Color(0xFF047857),
            onClick = { onOpenCraftStudio(CraftStudioTool.WORD_CRAFT) }
        ),
        CraftLaunchItem(
            id = "gridcraft",
            title = "GridCraft",
            subtitle = "Formulas, CSV/TSV & auto Bar/Line/Pie charts",
            badge = "SHEETS",
            icon = Icons.Rounded.GridOn,
            accentStart = Color(0xFF10B981),
            accentEnd = Color(0xFF0F766E),
            onClick = { onOpenCraftStudio(CraftStudioTool.GRID_CRAFT) }
        )
    )

    val audioDiagTools = listOf(
        CraftLaunchItem(
            id = "audio_forge",
            title = "Audio Forge",
            subtitle = "Live mic waveform recorder & Media3 M4A extractor",
            badge = "AUDIO",
            icon = Icons.Rounded.GraphicEq,
            accentStart = Color(0xFF6366F1),
            accentEnd = Color(0xFF4338CA),
            onClick = { onOpenCraftStudio(CraftStudioTool.VOICE_FORGE) }
        ),
        CraftLaunchItem(
            id = "codec_radar",
            title = "Codec Radar",
            subtitle = "Hardware AV1, HEVC, VP9 & audio decoder inspector",
            badge = "DIAG",
            icon = Icons.Rounded.DeveloperBoard,
            accentStart = Color(0xFF334155),
            accentEnd = Color(0xFF0F172A),
            onClick = onOpenCodecDiagnostics
        )
    )

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("craft_tab_screen"),
        contentPadding = PaddingValues(bottom = 164.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "craft_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 14.dp, top = 12.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onLogoClick)
                        .padding(end = 8.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OneCraftBrandEmblem(size = 32.dp)
                    Column {
                        Text(
                            text = stringResource(R.string.craft_title),
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.5).sp
                            ),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "100% Offline Creative & Document Suite",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
                OneCraftGlassIconPill(
                    icon = Icons.Rounded.Tune,
                    contentDescription = "Customize Studio Dock",
                    onClick = onOpenCustomizeDock,
                    modifier = Modifier.testTag("craft_customize_dock_btn")
                )
                OneCraftGlassIconPill(
                    icon = Icons.Rounded.Settings,
                    contentDescription = stringResource(R.string.action_settings),
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("craft_settings_btn")
                )
            }
        }

        item(key = "section_video") {
            CraftSectionGrid(
                title = "Video & Motion",
                items = videoTools
            )
        }

        item(key = "section_photo_paint") {
            CraftSectionGrid(
                title = "Photo & Illustration",
                items = photoPaintTools
            )
        }

        item(key = "section_documents") {
            CraftSectionGrid(
                title = "Documents & Office",
                items = documentTools
            )
        }

        item(key = "section_audio_diag") {
            CraftSectionGrid(
                title = "Audio & Diagnostics",
                items = audioDiagTools
            )
        }
    }
}

@Composable
private fun CraftSectionGrid(
    title: String,
    items: List<CraftLaunchItem>
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        items.chunked(2).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowItems.forEach { item ->
                    CraftToolLaunchCard(
                        item = item,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (rowItems.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun CraftToolLaunchCard(
    item: CraftLaunchItem,
    modifier: Modifier = Modifier
) {
    val haptics = LocalOneCraftHaptics.current
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.glassBorderColor()),
        modifier = modifier
            .height(144.dp)
            .glassPressScale(pressedScale = 0.96f, feelOnPress = null)
            .clip(RoundedCornerShape(20.dp))
            .clickable {
                haptics.play(GlassFeel.Tap)
                item.onClick()
            }
            .testTag("craft_card_${item.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(Brush.linearGradient(listOf(item.accentStart, item.accentEnd))),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.title,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = item.accentStart.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = item.badge,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        fontWeight = FontWeight.ExtraBold,
                        color = item.accentStart,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp, lineHeight = 14.5.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
