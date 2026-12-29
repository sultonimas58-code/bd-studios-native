// SPDX-License-Identifier: AGPL-3.0-or-later
// SPDX-FileCopyrightText: 2026 BD Studios Blitar

package app.bdstudios.editor.ui.editor

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.Paint
import android.graphics.Rect
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.bdstudios.editor.api.ClipKind
import app.bdstudios.editor.concat
import app.bdstudios.editor.ui.components.ChoiceChip
import app.bdstudios.editor.ui.components.ConcatIcon
import app.bdstudios.editor.ui.components.GhostButton
import app.bdstudios.editor.ui.components.PanelLabel
import app.bdstudios.editor.ui.icons.ConcatIcons
import app.bdstudios.editor.ui.theme.ConcatColors
import app.bdstudios.editor.ui.theme.ConcatType
import app.bdstudios.editor.ui.theme.Radii
import app.bdstudios.editor.ui.theme.Spacing
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/*
 * BD Studios' own panels, on top of the engine's: a sheet header in the
 * BD way (Tutup, the name, Undo and Redo), filters drawn on the project's
 * own frame, the local-AI grid and the watermark presets of BD Apps v4.
 */

/** A BD sheet: the grabber, "Tutup", the name, Undo and Redo, and the body. */
@Composable
internal fun BdPanel(title: String, editor: EditorViewModel, onClose: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val ui by editor.ui.collectAsStateWithLifecycle()
    val view = ui.view
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = Radii.xl, topEnd = Radii.xl)).background(ConcatColors.launchPanel)
            .clickable(enabled = false) {},
    ) {
        Box(Modifier.fillMaxWidth().padding(top = 6.dp), contentAlignment = Alignment.Center) {
            Box(Modifier.width(36.dp).height(4.dp).clip(CircleShape).background(ConcatColors.lineStrong))
        }
        Row(
            Modifier.fillMaxWidth().height(48.dp).padding(horizontal = Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.clip(RoundedCornerShape(50)).clickable(onClick = onClose).padding(horizontal = Spacing.sm, vertical = 4.dp),
            ) { Text("Tutup", style = ConcatType.label.copy(fontSize = 14.sp), color = ConcatColors.fgMuted) }
            Text(
                title, style = ConcatType.title.copy(fontSize = 16.sp, fontWeight = FontWeight.Bold), color = ConcatColors.fg,
                modifier = Modifier.weight(1f).padding(horizontal = Spacing.sm), maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            BdUndoRedo(view?.canUndo == true, view?.canRedo == true, editor::undo, editor::redo)
        }
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = Spacing.lg, vertical = Spacing.xs),
            verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
            content()
            Spacer(Modifier.height(Spacing.md))
        }
    }
}

@Composable
internal fun BdUndoRedo(canUndo: Boolean, canRedo: Boolean, onUndo: () -> Unit, onRedo: () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        BdRoundButton(ConcatIcons.Undo, enabled = canUndo, onClick = onUndo)
        BdRoundButton(ConcatIcons.Redo, enabled = canRedo, onClick = onRedo)
    }
}

@Composable
private fun BdRoundButton(icon: ImageVector, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.size(34.dp).clip(CircleShape).background(ConcatColors.raised)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { ConcatIcon(icon, size = 18.dp, tint = if (enabled) ConcatColors.fg else ConcatColors.fgDim) }
}

/* ---------- the project's own frame, for thumbnails ---------- */

/**
 * The first picture of the main track, drawn by the engine once per file,
 * cut square: what filter and effect tiles show. Null until it is drawn.
 */
@Composable
fun rememberBaseFrame(editor: EditorViewModel): ImageBitmap? {
    val ui by editor.ui.collectAsStateWithLifecycle()
    val view = ui.view
    val context = LocalContext.current
    val media = view?.let { v ->
        val main = v.tracks.lastOrNull()?.id
        (v.clips.firstOrNull { it.kind == ClipKind.Video && it.trackId == main } ?: v.clips.firstOrNull { it.kind == ClipKind.Video || it.kind == ClipKind.Image })
            ?.let { clip -> v.mediaOf(clip)?.let { Triple(it.id, it.path, clip) } }
    }
    var frame by remember { mutableStateOf<Pair<String, ImageBitmap?>?>(null) }
    LaunchedEffect(editor.path, media?.first) {
        val (id, _, clip) = media ?: return@LaunchedEffect
        if (frame?.first == id) return@LaunchedEffect
        val image = withContext(Dispatchers.IO) {
            val folder = File(context.cacheDir, "bd-frames").apply { mkdirs() }
            val out = File(folder, "base-${id.hashCode()}.png")
            if (!out.exists()) {
                try {
                    context.concat.api.previewFrameTo(editor.path, clip.start + (clip.duration / 2).coerceAtMost(1.0), out.absolutePath, 200, 200)
                } catch (_: Exception) {
                    return@withContext null
                }
            }
            BitmapFactory.decodeFile(out.absolutePath)?.let { square(it) }?.asImageBitmap()
        }
        frame = id to image
    }
    return frame?.second
}

/** The middle square of [bitmap], at most 160 pixels a side. */
fun square(bitmap: Bitmap, side: Int = 160): Bitmap {
    val small = if (bitmap.width > side || bitmap.height > side) {
        val s = side.toFloat() / minOf(bitmap.width, bitmap.height)
        Bitmap.createScaledBitmap(bitmap, (bitmap.width * s).toInt().coerceAtLeast(side), (bitmap.height * s).toInt().coerceAtLeast(side), true)
    } else bitmap
    val edge = minOf(small.width, small.height)
    val x = (small.width - edge) / 2
    val y = (small.height - edge) / 2
    return Bitmap.createBitmap(small, x, y, edge, edge).let {
        val out = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888)
        Canvas(out).drawBitmap(it, Rect(0, 0, it.width, it.height), Rect(0, 0, side, side), Paint(Paint.FILTER_BITMAP_FLAG))
        out
    }
}

/* ---------- BD filters, drawn on the project's frame ---------- */

/** A BD filter: its name, the engine's package behind it, and the preview's look. */
data class BdFilter(val name: String, val packageId: String?, val look: FilterLook)

/** How a filter reads in the tile: saturation, contrast, gain and brightness. */
data class FilterLook(val saturation: Float = 1f, val contrast: Float = 1f, val r: Float = 1f, val g: Float = 1f, val b: Float = 1f, val brightness: Float = 0f)

val BD_FILTERS = listOf(
    BdFilter("Normal", null, FilterLook()),
    BdFilter("Vivid", "concat.vivid", FilterLook(saturation = 1.5f, contrast = 1.06f)),
    BdFilter("Hangat", "concat.warm", FilterLook(saturation = 1.12f, r = 1.08f, b = 0.9f, brightness = 0.02f)),
    BdFilter("Sejuk", "concat.cool", FilterLook(saturation = 1.05f, r = 0.92f, b = 1.1f)),
    BdFilter("Sinematik", "concat.teal-orange", FilterLook(saturation = 1.08f, contrast = 1.15f, r = 1.06f, b = 1.04f)),
    BdFilter("Vintage", "concat.vintage", FilterLook(saturation = 0.72f, contrast = 0.95f, r = 1.1f, g = 1.0f, b = 0.86f, brightness = 0.04f)),
    BdFilter("Hitam putih", "concat.mono", FilterLook(saturation = 0f, contrast = 1.08f)),
    BdFilter("Pudar", "concat.whitewash", FilterLook(saturation = 0.6f, contrast = 0.8f, brightness = 0.08f)),
    BdFilter("Senja", "concat.golden-hour", FilterLook(saturation = 1.25f, r = 1.12f, g = 1.02f, b = 0.82f)),
    BdFilter("Hutan", "concat.tropical", FilterLook(saturation = 1.15f, r = 0.94f, g = 1.1f, b = 0.95f)),
    BdFilter("Dramatis", "concat.noir", FilterLook(saturation = 0.8f, contrast = 1.32f)),
    BdFilter("Lembut", "concat.dreamy", FilterLook(saturation = 0.88f, contrast = 0.88f, brightness = 0.05f)),
    BdFilter("Retro", "concat.retro-70s", FilterLook(saturation = 0.7f, contrast = 0.96f, r = 1.14f, b = 0.84f, brightness = 0.03f)),
    BdFilter("Malam", "concat.night", FilterLook(saturation = 0.9f, contrast = 1.1f, r = 0.9f, b = 1.12f, brightness = -0.06f)),
)

fun FilterLook.toFilter(): ColorFilter {
    val m = ColorMatrix().apply { setSaturation(saturation) }
    val c = contrast
    val t = (1f - c) * 127.5f + brightness * 255f
    m.postConcat(
        ColorMatrix(floatArrayOf(
            c * r, 0f, 0f, 0f, t,
            0f, c * g, 0f, 0f, t,
            0f, 0f, c * b, 0f, t,
            0f, 0f, 0f, 1f, 0f,
        )),
    )
    return ColorFilter.colorMatrix(androidx.compose.ui.graphics.ColorMatrix(m.array))
}

/** BD's "Filter siap pakai": the project's frame under each filter, four to a row. */
@Composable
internal fun BdFilterPanel(editor: EditorViewModel, catalogue: CatalogueViewModel, onMore: () -> Unit, onClose: () -> Unit) {
    val ui by editor.ui.collectAsStateWithLifecycle()
    val catalogueUi by catalogue.ui.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { catalogue.load() }
    val base = rememberBaseFrame(editor)
    val filterIds = remember(catalogueUi.packages) {
        catalogueUi.packages.filter { it.kind == "filter" }.map { it.id }.toSet()
    }
    val clip = ui.view?.clip(ui.selected)?.takeIf { it.kind != ClipKind.Audio && it.kind != ClipKind.Transition }
    val applied = clip?.videoEffects?.map { it.id }?.firstOrNull { it in filterIds }
    BdPanel("Filter siap pakai", editor, onClose) {
        if (clip == null) PanelLabel("Ketuk klip di timeline dulu, lalu pilih filter.")
        if (!catalogueUi.loaded) PanelLabel("Memuat filter…", Modifier.padding(vertical = Spacing.sm))
        else if (catalogueUi.error != null) PanelLabel(catalogueUi.error ?: "", Modifier.padding(vertical = Spacing.sm))
        BD_FILTERS.chunked(4).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                row.forEach { filter ->
                    val selected = if (filter.packageId == null) applied == null else filter.packageId == applied
                    FilterTile(
                        filter, base, selected, enabled = clip != null,
                        modifier = Modifier.weight(1f),
                    ) {
                        // A tap applies; a second tap on the filter in use lets it go.
                        clip?.let { c -> editor.applyFilter(filterIds, c.id, if (selected) null else filter.packageId, filter.name) }
                    }
                }
                repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        PanelLabel("Filter berlaku untuk klip yang dipilih. \"Semua\" membuka katalog lengkap dengan pengaturan warna.", Modifier.padding(vertical = Spacing.xs))
        GhostButton("Semua filter", onMore, icon = ConcatIcons.Search, height = 32.dp)
    }
}

@Composable
private fun FilterTile(filter: BdFilter, base: ImageBitmap?, selected: Boolean, enabled: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val filterLook = remember(filter) { filter.look.toFilter() }
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        val shape = RoundedCornerShape(14.dp)
        Box(
            Modifier.fillMaxWidth().aspectRatio(1f).clip(shape)
                .border(if (selected) 2.dp else 1.dp, if (selected) ConcatColors.accent else ConcatColors.line, shape)
                .background(Brush.linearGradient(listOf(ConcatColors.raised, ConcatColors.launchRaised)))
                .clickable(enabled = enabled, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            if (base != null) {
                Image(base, contentDescription = filter.name, contentScale = ContentScale.Crop, colorFilter = filterLook, modifier = Modifier.fillMaxSize())
            } else {
                ConcatIcon(ConcatIcons.Image, tint = ConcatColors.fgDim, size = 22.dp)
            }
            if (selected) {
                Box(Modifier.align(Alignment.TopEnd).padding(4.dp).size(20.dp).clip(CircleShape).background(ConcatColors.accent),
                    contentAlignment = Alignment.Center) { ConcatIcon(ConcatIcons.Check, tint = ConcatColors.onAccent, size = 13.dp) }
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            filter.name, style = ConcatType.caption, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
            color = if (selected) ConcatColors.accent else if (enabled) ConcatColors.fg else ConcatColors.fgDim,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
        )
    }
}

/* ---------- AI lokal (BD grid) ---------- */

/** One card of BD's AI Lokal grid: what opens, or why it cannot yet. */
internal data class BdAiCard(val name: String, val note: String, val icon: ImageVector, val panel: Panel?, val unavailable: String? = null)

internal fun bdAiCards(): List<BdAiCard> = listOf(
        BdAiCard("Subtitle AI", "Suara jadi teks otomatis", ConcatIcons.Rows, Panel.Captions),
        BdAiCard("Bacakan Teks", "Suara AI untuk teks", ConcatIcons.Waveform, Panel.Speech),
        BdAiCard("Hapus Latar", "MODNet: subjek tanpa latar", ConcatIcons.MaskCircle, null, "Pakai Katalog › Efek untuk efek latar; mesin MODNet penuh menyusul."),
        BdAiCard("RIFE", "Gerak lambat mulus", ConcatIcons.SpeedConstant, null, "Menyusul: interpolasi frame RIFE di mesin."),
        BdAiCard("YOLO", "Deteksi objek", ConcatIcons.Search, null, "Menyusul: deteksi YOLO di mesin."),
        BdAiCard("YOLO Pose", "Deteksi gerakan tubuh", ConcatIcons.Sticker, null, "Menyusul: deteksi pose di mesin."),
        BdAiCard("Real-ESRGAN", "Pertajam hingga ×2", ConcatIcons.Sparkle, null, "Ada di menu Ekspor."),
        BdAiCard("Face Tracking", "Ikuti wajah", ConcatIcons.Eye, null, "Menyusul: pelacak wajah di mesin."),
    )

@Composable
internal fun BdAiPanel(onPick: (Panel) -> Unit, onClose: () -> Unit) {
    var note by remember { mutableStateOf<String?>(null) }
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = Radii.xl, topEnd = Radii.xl)).background(ConcatColors.launchPanel),
    ) {
        Box(Modifier.fillMaxWidth().padding(top = 6.dp), contentAlignment = Alignment.Center) {
            Box(Modifier.width(36.dp).height(4.dp).clip(CircleShape).background(ConcatColors.lineStrong))
        }
        Row(Modifier.fillMaxWidth().height(48.dp).padding(horizontal = Spacing.sm), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.clip(RoundedCornerShape(50)).clickable(onClick = onClose).padding(horizontal = Spacing.sm, vertical = 4.dp)) {
                Text("Tutup", style = ConcatType.label.copy(fontSize = 14.sp), color = ConcatColors.fgMuted)
            }
            Text("AI Lokal", style = ConcatType.title.copy(fontSize = 16.sp, fontWeight = FontWeight.Bold), color = ConcatColors.fg, modifier = Modifier.weight(1f).padding(horizontal = Spacing.sm))
            Text("100% di perangkat", style = ConcatType.badge, color = ConcatColors.accent,
                modifier = Modifier.clip(RoundedCornerShape(50)).background(ConcatColors.accentSoft).padding(horizontal = 8.dp, vertical = 3.dp))
        }
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = Spacing.lg, vertical = Spacing.xs),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            PanelLabel("Tanpa login, tanpa unggah. Model berjalan di HP Anda; unduh modelnya di Pengaturan › AI dan pemrosesan.")
            bdAiCards().chunked(2).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    row.forEach { card -> AiTile(card, Modifier.weight(1f)) {
                        if (card.panel != null) onPick(card.panel) else note = card.unavailable
                    } }
                }
            }
            note?.let { Text(it, style = ConcatType.caption.copy(fontSize = 12.sp), color = ConcatColors.warn) }
            Spacer(Modifier.height(Spacing.sm))
        }
    }
}

@Composable
private fun AiTile(card: BdAiCard, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier.clip(shape).background(Brush.linearGradient(listOf(ConcatColors.accentSoft, ConcatColors.launchRaised)))
            .border(1.dp, ConcatColors.line, shape).clickable(onClick = onClick).padding(Spacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(38.dp).clip(RoundedCornerShape(11.dp)).background(ConcatColors.accent), contentAlignment = Alignment.Center) {
            ConcatIcon(card.icon, tint = ConcatColors.onAccent, size = 19.dp)
        }
        Spacer(Modifier.width(Spacing.sm))
        Column(Modifier.weight(1f)) {
            Text(card.name, style = ConcatType.heading.copy(fontSize = 14.sp), color = ConcatColors.fg, maxLines = 1)
            Text(card.note, style = ConcatType.caption.copy(fontSize = 11.sp), color = ConcatColors.fgMuted, maxLines = 2)
        }
    }
}

/* ---------- watermark (BD v4) ---------- */

/** A watermark preset: the words, their size (of the frame's height), colour and weight. */
data class WatermarkPreset(val name: String, val note: String, val text: String, val size: Double, val color: String, val weight: Double)

val WATERMARKS = listOf(
    WatermarkPreset("Model 1 — Cinematic", "Putih, tipis, pojok kanan atas", "Edit by BD Studios App", 0.03, "#ffffff", 600.0),
    WatermarkPreset("Model 2 — Modern Graphic", "Tebal, ungu BD, pojok kanan atas", "BD STUDIOS", 0.045, "#a78bfa", 900.0),
    WatermarkPreset("Bang D'Jack", "@bangdjack.real", "@bangdjack.real", 0.03, "#ffffff", 700.0),
)

@Composable
internal fun BdWatermarkPanel(editor: EditorViewModel, onClose: () -> Unit) {
    var custom by remember { mutableStateOf("Edit by BD Studios App") }
    BdPanel("Watermark", editor, onClose) {
        PanelLabel("Ditambahkan sebagai teks di pojok kanan atas, di posisi playhead. Bisa dipindah dan diganti di timeline.")
        WATERMARKS.forEach { preset ->
            val shape = RoundedCornerShape(16.dp)
            Row(
                Modifier.fillMaxWidth().clip(shape).background(ConcatColors.launchRaised).border(1.dp, ConcatColors.line, shape)
                    .clickable { editor.addWatermark(preset.text, preset.size, preset.color, preset.weight); onClose() }.padding(Spacing.md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(width = 96.dp, height = 54.dp).clip(RoundedCornerShape(10.dp))
                        .background(Brush.linearGradient(listOf(Color(0xFF3A2A5A), Color(0xFF15121C)))),
                    contentAlignment = Alignment.TopEnd,
                ) {
                    Text(preset.text, color = colourOf(preset.color), fontSize = 8.sp, fontWeight = if (preset.weight >= 800) FontWeight.Black else FontWeight.SemiBold,
                        maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(5.dp))
                }
                Spacer(Modifier.width(Spacing.md))
                Column(Modifier.weight(1f)) {
                    Text(preset.name, style = ConcatType.heading.copy(fontSize = 14.sp), color = ConcatColors.fg)
                    Text(preset.note, style = ConcatType.caption, color = ConcatColors.fgMuted)
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            androidx.compose.material3.OutlinedTextField(
                value = custom, onValueChange = { custom = it }, singleLine = true,
                placeholder = { Text("Teks watermark sendiri") }, modifier = Modifier.weight(1f),
            )
            ChoiceChip("Tambah", selected = false, onClick = { editor.addWatermark(custom.trim().ifBlank { "BD Studios" }, 0.03, "#ffffff", 600.0); onClose() })
        }
    }
}
