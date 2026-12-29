// SPDX-License-Identifier: AGPL-3.0-or-later
// SPDX-FileCopyrightText: 2026 BD Studios Blitar

package app.bdstudios.editor.ui.editor

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.bdstudios.editor.R
import app.bdstudios.editor.api.Clip
import app.bdstudios.editor.api.ClipKind
import app.bdstudios.editor.ui.icons.ConcatIcons
import app.bdstudios.editor.concat
import app.bdstudios.editor.ui.components.ChoiceChip
import app.bdstudios.editor.ui.components.GhostButton
import app.bdstudios.editor.ui.components.PanelLabel
import app.bdstudios.editor.ui.components.ValueSlider
import app.bdstudios.editor.ui.theme.ConcatColors
import app.bdstudios.editor.ui.theme.ConcatType
import app.bdstudios.editor.ui.theme.Spacing
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/*
 * BD v5.0.4 panels, each one the menu of a working local feature:
 * the watermark of BD v4 (models, fonts, styles, position, transparency,
 * a logo of one's own), Remove background (RVM and IS-Net), Stabilizer,
 * Smooth motion, Beats and Dubbing. Every word is an R.string.bd_ key, so
 * the 27 languages of the app really show them translated.
 */

@Composable
private fun sp(id: Int): String = stringResource(id)

/* ---------- watermark, as BD v4 had it ---------- */

/** One of BD v4's six watermark models: its words and the title style it is written in. */
internal data class WmModel(val name: Int, val note: Int, val content: String, val style: JSONObject)

private fun wm(font: String, size: Double, weight: Double, colour: String, extra: (JSONObject) -> Unit = {}): JSONObject =
    JSONObject().put("content", "").put("fontFamily", font).put("fontSize", size).put("fontWeight", weight).put("color", colour)
        .apply(extra)

internal fun wmModels(): List<WmModel> = listOf(
    WmModel(R.string.bd_wmBdStudios, R.string.bd_wmBdStudiosNote, "BD Studios",
        wm("Montserrat", 0.032, 700.0, "#ffffff") { it.put("shadow", true).put("tracking", 0.02) }),
    WmModel(R.string.bd_wmBangDjack, R.string.bd_wmBangDjackNote, "Bang D'Jack  ·  @bangdjack.real",
        wm("Montserrat", 0.028, 600.0, "#ffffff") { it.put("italic", true) }),
    WmModel(R.string.bd_wmCinematic, R.string.bd_wmCinematicNote, "EDIT BY BD STUDIOS APP",
        wm("Space Grotesk", 0.02, 500.0, "#f2f2f2") { it.put("tracking", 0.35) }),
    WmModel(R.string.bd_wmModern, R.string.bd_wmModernNote, "BD STUDIOS",
        wm("Archivo Black", 0.04, 400.0, "#a78bfa") { it.put("strokeWidth", 0.002).put("strokeColor", "#000000") }),
    WmModel(R.string.bd_wmBadge, R.string.bd_wmBadgeNote, "BD Studios",
        wm("Inter", 0.026, 700.0, "#ffffff") {
            it.put("background", "#7c3aed").put("backgroundRadius", 1.0).put("backgroundPaddingX", 0.018).put("backgroundPaddingY", 0.009)
        }),
    WmModel(R.string.bd_wmSignature, R.string.bd_wmSignatureNote, "Bang D'Jack",
        wm("Permanent Marker", 0.045, 400.0, "#ffffff")),
)

/** The fonts a watermark can be written in: what the engine carries. */
internal val WM_FONTS = listOf(
    "Inter" to R.string.bd_fInter, "Montserrat" to R.string.bd_fMontserrat, "Space Grotesk" to R.string.bd_fSpaceGrotesk,
    "Archivo Black" to R.string.bd_fArchivo, "Bebas Neue" to R.string.bd_fBebasNeue, "Anton" to R.string.bd_fAnton,
    "DM Serif Display" to R.string.bd_fDmSerif, "Abril Fatface" to R.string.bd_fAbril, "Bangers" to R.string.bd_fBangers,
    "Permanent Marker" to R.string.bd_fMarker, "Pacifico" to R.string.bd_fPacifico, "Lobster" to R.string.bd_fLobster,
    "Staatliches" to R.string.bd_fStaatliches, "Black Ops One" to R.string.bd_fBlackOps,
)

/** Nine places on the frame, as fractions from its centre (x, y; y down). */
internal val WM_SPOTS = listOf(
    Triple(-0.42, -0.44, R.string.bd_posTopLeft), Triple(0.0, -0.44, R.string.bd_posTop), Triple(0.42, -0.44, R.string.bd_posTopRight),
    Triple(-0.44, 0.0, R.string.bd_posLeft), Triple(0.0, 0.0, R.string.bd_posCentre), Triple(0.44, 0.0, R.string.bd_posRight),
    Triple(-0.42, 0.44, R.string.bd_posBottomLeft), Triple(0.0, 0.44, R.string.bd_posBottom), Triple(0.42, 0.44, R.string.bd_posBottomRight),
)

@Composable
internal fun BdWatermarkPanel(editor: EditorViewModel, onClose: () -> Unit) {
    val ui by editor.ui.collectAsStateWithLifecycle()
    val text = ui.view?.clip(ui.selected)?.takeIf { it.kind == ClipKind.Text }
    val style = text?.text
    var words by remember(text?.id) { mutableStateOf(style?.optString("content") ?: "") }
    var opacity by remember(text?.id) { mutableFloatStateOf((text?.opacity ?: 0.85).toFloat()) }
    val pickLogo = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) editor.importOverlay(listOf(uri))
    }
    val pickWmImage = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val image = ui.view?.clip(ui.selected)?.takeIf { it.kind == ClipKind.Image }
        if (image != null && image.trackId != ui.view?.tracks?.getOrNull(mainTrackIndex(ui.view!!))?.id) editor.replace(uri) else editor.importOverlay(listOf(uri))
    }
    // A picture over the main track: a watermark image. Its place is the menu's, like a title's.
    val image = ui.view?.let { v -> v.clip(ui.selected)?.takeIf { it.kind == ClipKind.Image && it.trackId != v.tracks.getOrNull(mainTrackIndex(v))?.id } }
    fun put(key: String, value: Any?) {
        val clip = text ?: return
        editor.restyleTitle(clip.id) { if (value == null) it.remove(key) else it.put(key, value) }
    }

    BdPanel(sp(R.string.bd_watermark), editor, onClose) {
        PanelLabel(sp(R.string.bd_wmHint))
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            for ((index, model) in wmModels().withIndex()) {
                ChoiceChip("WM ${index + 1}", selected = text != null && style?.optString("content") == model.content, onClick = {
                    val s = JSONObject(model.style.toString()).put("content", model.content)
                    editor.addTitle(s, 0.34, -0.42)
                })
            }
        }
        if (text == null && image != null) {
            GhostButton(sp(R.string.bd_wmImagePick), { pickWmImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, height = 32.dp)
            PanelLabel(sp(R.string.bd_wmImageSize))
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                for ((scale, label) in listOf(0.12 to "XS", 0.2 to "S", 0.3 to "M", 0.45 to "L", 0.7 to "XL")) {
                    ChoiceChip(label, selected = kotlin.math.abs(image.scale - scale) < 1e-3,
                        onClick = { editor.setClipLook(image.id, scale, image.offsetX, image.offsetY) })
                }
            }
            var imageOpacity by remember(image.id) { mutableFloatStateOf(image.opacity.toFloat()) }
            ValueSlider(sp(R.string.bd_transparency), imageOpacity, 0f..1f, { "${(it * 100).toInt()}%" }, onChange = { imageOpacity = it },
                onDone = { editor.setClipOpacity(image.id, imageOpacity.toDouble()) })
            PanelLabel(sp(R.string.bd_position))
            WM_SPOTS.chunked(3).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    row.forEach { (x, y, label) ->
                        val here = image.offsetX == x && image.offsetY == y
                        Box(
                            Modifier.weight(1f).aspectRatio(1.6f).clip(RoundedCornerShape(10.dp))
                                .border(if (here) 2.dp else 1.dp, if (here) ConcatColors.accent else ConcatColors.line, RoundedCornerShape(10.dp))
                                .background(ConcatColors.launchRaised).clickable { editor.setClipLook(image.id, image.scale, x, y) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(sp(label), style = ConcatType.caption.copy(fontSize = 11.sp), maxLines = 1, overflow = TextOverflow.Ellipsis,
                                color = if (here) ConcatColors.accent else ConcatColors.fg)
                        }
                    }
                }
            }
        } else if (text == null) {
            PanelLabel(sp(R.string.bd_noWatermark))
            GhostButton(sp(R.string.bd_wmImageUpload), { pickWmImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, icon = ConcatIcons.Import, height = 36.dp)
            PanelLabel(sp(R.string.bd_wmImageNote))
        } else {
            OutlinedTextField(
                value = words, onValueChange = { words = it }, singleLine = true, label = { Text(sp(R.string.bd_wmWords)) },
                modifier = Modifier.fillMaxWidth(),
            )
            GhostButton(sp(R.string.phoneEditor_saveAndClose), {
                val clip = text
                editor.restyleTitle(clip.id) { it.put("content", words.trim()) }
            }, height = 32.dp)

            PanelLabel(sp(R.string.bd_colour))
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                for (hex in TEXT_COLOURS) {
                    val picked = hex.equals(style?.optString("color"), ignoreCase = true)
                    Box(
                        Modifier.size(32.dp).clip(CircleShape)
                            .border(if (picked) 2.dp else 1.dp, if (picked) ConcatColors.accent else ConcatColors.lineStrong, CircleShape)
                            .padding(if (picked) 4.dp else 0.dp).clip(CircleShape).background(colourOf(hex))
                            .clickable { put("color", hex) },
                    )
                }
            }

            ValueSlider(sp(R.string.bd_transparency), opacity, 0f..1f, { "${(it * 100).toInt()}%" }, onChange = { opacity = it }, onDone = { editor.setClipOpacity(text.id, opacity.toDouble()) })

            PanelLabel(sp(R.string.bd_style))
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                ChoiceChip(sp(R.string.bd_styleNone), selected = false, onClick = { val c = text; editor.restyleTitle(c.id) { it.remove("fontWeight"); it.remove("italic"); it.remove("underline"); it.remove("shadow"); it.remove("strokeWidth"); it.remove("background") } })
                ChoiceChip(sp(R.string.bd_styleBold), selected = (style?.optDouble("fontWeight") ?: 700.0) >= 800, onClick = { put("fontWeight", 900.0) })
                ChoiceChip(sp(R.string.bd_styleItalic), selected = style?.optBoolean("italic") == true, onClick = { put("italic", !(style?.optBoolean("italic") == true)) })
                ChoiceChip(sp(R.string.bd_styleUnderline), selected = style?.optBoolean("underline") == true, onClick = { put("underline", !(style?.optBoolean("underline") == true)) })
                ChoiceChip(sp(R.string.bd_styleShadow), selected = style?.optBoolean("shadow") == true, onClick = { put("shadow", !(style?.optBoolean("shadow") == true)) })
                ChoiceChip(sp(R.string.bd_styleOutline), selected = style != null && style.has("strokeWidth"), onClick = {
                    if (style?.has("strokeWidth") == true) put("strokeWidth", null) else { put("strokeWidth", 0.004); put("strokeColor", "#000000") }
                })
                ChoiceChip(sp(R.string.bd_styleBox), selected = style?.has("background") == true, onClick = {
                    if (style?.has("background") == true) put("background", null)
                    else { put("background", "#000000"); put("backgroundRadius", 0.6); put("backgroundPaddingX", 0.015); put("backgroundPaddingY", 0.008) }
                })
            }

            PanelLabel(sp(R.string.bd_font))
            FontPicker(style?.optString("fontFamily") ?: "", editor, onPick = { family -> put("fontFamily", if (family.isEmpty()) null else family) })

            PanelLabel(sp(R.string.common_size))
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                for ((fraction, label) in listOf(0.018 to "XS", 0.024 to "S", 0.03 to "M", 0.04 to "L", 0.055 to "XL")) {
                    ChoiceChip(label, selected = kotlin.math.abs((style?.optDouble("fontSize") ?: 0.03) - fraction) < 1e-3,
                        onClick = { put("fontSize", fraction) })
                }
            }

            PanelLabel(sp(R.string.bd_position))
            WM_SPOTS.chunked(3).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    row.forEach { (x, y, label) ->
                        val here = text.offsetX == x && text.offsetY == y
                        Box(
                            Modifier.weight(1f).aspectRatio(1.6f).clip(RoundedCornerShape(10.dp))
                                .border(if (here) 2.dp else 1.dp, if (here) ConcatColors.accent else ConcatColors.line, RoundedCornerShape(10.dp))
                                .background(ConcatColors.launchRaised).clickable { editor.setClipLook(text.id, text.scale, x, y) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(sp(label), style = ConcatType.caption.copy(fontSize = 11.sp), maxLines = 1, overflow = TextOverflow.Ellipsis,
                                color = if (here) ConcatColors.accent else ConcatColors.fg)
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                GhostButton(sp(R.string.bd_uploadLogo), { pickLogo.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, height = 32.dp)
                GhostButton(sp(R.string.common_delete), {
                    editor.select(text.id)
                    editor.delete()
                }, height = 32.dp)
            }
        }
    }
}

/** A slider that writes only when let go, for the size of a watermark. */
@Composable
internal fun DoneSlider(label: String, value: Float, range: ClosedFloatingPointRange<Float>, describe: (Float) -> String, onDone: (Float) -> Unit) {
    var v by remember(value) { mutableFloatStateOf(value) }
    ValueSlider(label, v, range, describe, onChange = { v = it }, onDone = { onDone(v) })
}

/* ---------- the project's frame, drawn with one filter, for tiles ---------- */

/* ---------- Remove background (RVM, IS-Net) ---------- */

@Composable
internal fun BdCutoutPanel(editor: EditorViewModel, onClose: () -> Unit) {
    val ui by editor.ui.collectAsStateWithLifecycle()
    val clip = ui.view?.clip(ui.selected)?.takeIf { it.kind == ClipKind.Video || it.kind == ClipKind.Image }
    val subject = clip?.cutout?.optString("subject")
    var feather by remember(clip?.id, subject) { mutableFloatStateOf((clip?.cutout?.optDouble("feather") ?: 0.01).toFloat()) }
    BdPanel(sp(R.string.bd_cutout), editor, onClose) {
        PanelLabel(sp(R.string.bd_cutoutHint))
        if (clip == null) {
            PanelLabel(sp(R.string.bd_noVideo))
            return@BdPanel
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            ChoiceChip(sp(R.string.bd_cutoutOff), selected = subject == null, onClick = { editor.setCutout(clip.id, null) })
            ChoiceChip(sp(R.string.bd_subjectPerson), selected = subject == "person", onClick = { editor.setCutout(clip.id, "person") })
            ChoiceChip(sp(R.string.bd_subjectObject), selected = subject == "object", onClick = { editor.setCutout(clip.id, "object") })
        }
        if (subject != null) {
            PanelLabel(sp(R.string.bd_feather))
            DoneSlider(sp(R.string.bd_feather), feather, 0f..0.1f, { "%.2f".format(it) }) { editor.setCutoutFeather(clip.id, it.toDouble()) }
        }
        PanelLabel(sp(R.string.bd_cutoutModels))
    }
}

/* ---------- Stabilizer ---------- */

@Composable
internal fun BdStabilizePanel(editor: EditorViewModel, onClose: () -> Unit) {
    val ui by editor.ui.collectAsStateWithLifecycle()
    val clip = ui.view?.clip(ui.selected)?.takeIf { it.kind == ClipKind.Video }
    val on = clip?.stabilize != null
    var smoothness by remember(clip?.id, on) { mutableFloatStateOf((clip?.stabilize?.optDouble("smoothness") ?: 0.6).toFloat()) }
    var keep by remember(clip?.id, on) { mutableStateOf(clip?.stabilize?.optBoolean("keepRotation", true) ?: true) }
    BdPanel(sp(R.string.bd_stabilize), editor, onClose) {
        PanelLabel(sp(R.string.bd_stabHint))
        if (clip == null) {
            PanelLabel(sp(R.string.bd_noVideo))
            return@BdPanel
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            ChoiceChip(sp(R.string.bd_stabOff), selected = !on, onClick = { editor.setStabilize(clip.id, false) })
            ChoiceChip(sp(R.string.bd_stabOn), selected = on, onClick = { editor.setStabilize(clip.id, true, smoothness.toDouble(), keep) })
        }
        DoneSlider(sp(R.string.bd_smoothness), smoothness, 0f..1f, { "${(it * 100).toInt()}%" }) {
            if (on) editor.setStabilize(clip.id, true, it.toDouble(), keep) else smoothness = it
        }
        ChoiceChip(sp(R.string.bd_keepRotation), selected = keep, onClick = {
            keep = !keep
            if (on) editor.setStabilize(clip.id, true, smoothness.toDouble(), keep)
        })
    }
}

/* ---------- Smooth motion (blended frames, no AI) ---------- */

@Composable
internal fun BdSmoothPanel(editor: EditorViewModel, onClose: () -> Unit) {
    val ui by editor.ui.collectAsStateWithLifecycle()
    val clip = ui.view?.clip(ui.selected)?.takeIf { it.kind == ClipKind.Video }
    val running = ui.smoothing?.takeIf { clip == null || it.first == clip.id }
    BdPanel(sp(R.string.bd_smooth), editor, onClose) {
        PanelLabel(sp(R.string.bd_smoothHint))
        when {
            running != null -> {
                PanelLabel(sp(R.string.bd_smoothRunning))
                LinearProgressIndicator(progress = { running.second }, modifier = Modifier.fillMaxWidth())
                GhostButton(sp(R.string.bd_cancel), { editor.cancelSmooth() }, height = 32.dp)
            }
            clip == null -> PanelLabel(sp(R.string.bd_noVideo))
            else -> Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                for (factor in listOf(2, 3, 4)) {
                    ChoiceChip("×$factor", selected = false, enabled = ui.smoothing == null, onClick = { editor.smoothClip(factor) })
                }
            }
        }
    }
}

/* ---------- Beats ---------- */

@Composable
internal fun BdBeatsPanel(editor: EditorViewModel, onClose: () -> Unit) {
    val ui by editor.ui.collectAsStateWithLifecycle()
    val clip = ui.view?.clip(ui.selected)?.takeIf { it.kind == ClipKind.Audio || it.kind == ClipKind.Video }
    val heard = ui.beatClip?.let { ui.view?.clip(it) }
    BdPanel(sp(R.string.bd_beats), editor, onClose) {
        PanelLabel(sp(R.string.bd_beatsHint))
        val listening = ui.listening
        when {
            listening != null -> {
                PanelLabel(sp(R.string.bd_listening))
                LinearProgressIndicator(progress = { listening.second }, modifier = Modifier.fillMaxWidth())
                GhostButton(sp(R.string.bd_cancel), { editor.cancelBeats() }, height = 32.dp)
            }
            heard != null && ui.beats.isNotEmpty() -> {
                PanelLabel(
                    stringResource(R.string.bd_beatsFound, ui.beats.size,
                        ui.beatTempo?.let { "%.0f".format(it) } ?: "?"),
                )
                PanelLabel(sp(R.string.bd_beatMarks))
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    ChoiceChip(sp(R.string.bd_marksOff), selected = false, onClick = { editor.setBeatMarks(null) })
                    ChoiceChip(sp(R.string.bd_marksZoom), selected = false, onClick = { editor.setBeatMarks("zoom") })
                    ChoiceChip(sp(R.string.bd_marksEvery), selected = false, onClick = { editor.setBeatMarks("every") })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    GhostButton(sp(R.string.bd_cutOnBeats), { editor.cutOnBeats() }, height = 32.dp)
                    GhostButton(sp(R.string.bd_flashOnBeats), { editor.flashOnBeats() }, height = 32.dp)
                }
            }
            clip == null -> PanelLabel(sp(R.string.bd_noSong))
            else -> ChoiceChip(sp(R.string.bd_listen), selected = false, onClick = { editor.listenBeats(clip.id) })
        }
    }
}

/* ---------- Dubbing ---------- */

@Composable
internal fun BdDubbingPanel(editor: EditorViewModel, speech: SpeechViewModel, onClose: () -> Unit) {
    val ui by editor.ui.collectAsStateWithLifecycle()
    val speechUi by speech.ui.collectAsStateWithLifecycle()
    val store = editor.models
    val models by store.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { store.refresh() }
    val model = models.info.speech.firstOrNull { it.id == speechUi.model } ?: models.info.speech.firstOrNull { it.downloaded }
    LaunchedEffect(model?.id, speechUi.model) {
        if (speechUi.model == null && model != null) speech.chooseModel(model.id)
    }
    LaunchedEffect(model, models.info.voices) {
        val voices = models.info.voices.filter { model == null || it.family == model.family }
        if (speechUi.voice == null || voices.none { it.id == speechUi.voice }) voices.firstOrNull()?.let { speech.chooseVoice(it.id) }
    }
    val pickAudio = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (!uris.isNullOrEmpty()) editor.import(uris, audio = true)
    }
    val view = ui.view
    val captions = view?.let { v ->
        v.clips.filter { it.kind == ClipKind.Text && !it.text?.optString("content").isNullOrBlank() }.sortedBy { it.start }
    } ?: emptyList()
    // The lines still to read: one at a time, each landing under its caption.
    var queue by remember { mutableStateOf<List<Clip>>(emptyList()) }
    LaunchedEffect(speechUi.running, queue) {
        if (!speechUi.running && queue.isNotEmpty()) {
            val (line, rest) = queue.first() to queue.drop(1)
            queue = rest
            speech.speakAt(editor, line.text?.optString("content") ?: "", line.start, {})
        }
    }
    BdPanel(sp(R.string.bd_dubbing), editor, onClose) {
        PanelLabel(sp(R.string.bd_dubbingHint))
        GhostButton(sp(R.string.bd_dubUpload), { pickAudio.launch(arrayOf("audio/*")) }, height = 34.dp)
        val first = captions.firstOrNull()
        if (first == null) {
            PanelLabel(sp(R.string.bd_dubNoCaptions))
        } else {
            val lines = stringResource(R.string.bd_dubLines, captions.size)
            PanelLabel(lines)
            val running = speechUi.running || queue.isNotEmpty()
            when {
                running -> {
                    LinearProgressIndicator(progress = { speechUi.fraction }, modifier = Modifier.fillMaxWidth())
                    GhostButton(sp(R.string.bd_cancel), { queue = emptyList(); speech.cancel() }, height = 32.dp)
                }
                speechUi.model == null -> PanelLabel(sp(R.string.bd_dubNoVoice))
                else -> ChoiceChip(sp(R.string.bd_dubFromCaptions), selected = false, enabled = model?.downloaded == true,
                    onClick = { queue = captions })
            }
            if (model?.downloaded == false) PanelLabel(sp(R.string.bd_dubDownloadVoice))
        }
    }
}
