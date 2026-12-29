// SPDX-License-Identifier: AGPL-3.0-or-later
// SPDX-FileCopyrightText: 2026 BD Studios Blitar

package app.bdstudios.editor.ui.editor

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.bdstudios.editor.R
import app.bdstudios.editor.api.ClipKind
import app.bdstudios.editor.export.EXPORT_RATES
import app.bdstudios.editor.export.ExportChoice
import app.bdstudios.editor.export.ExportQuality
import app.bdstudios.editor.export.ExportState
import app.bdstudios.editor.models.sizeLabel
import app.bdstudios.editor.ui.components.ConcatIcon
import app.bdstudios.editor.ui.icons.ConcatIcons
import app.bdstudios.editor.ui.theme.ConcatColors
import app.bdstudios.editor.ui.theme.ConcatType
import app.bdstudios.editor.ui.theme.Spacing

/** BD Apps v4's export sheet: the size, the rate, the quality, Real-ESRGAN ×2, and the red Ekspor. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportSheet(model: EditorViewModel, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val state by model.exports.state.collectAsStateWithLifecycle()
    val editor by model.ui.collectAsStateWithLifecycle()
    var choice by remember { mutableStateOf(model.exports.lastChoice) }
    var ai by remember { mutableStateOf(if (editor.enhancing != null) BdAi.Esrgan else BdAi.Off) }
    var note by remember { mutableStateOf<String?>(null) }
    // The progress notification needs the permission from API 33; the
    // export runs either way.
    val askNotifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        model.export(choice)
    }
    fun start() {
        val needs = Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        if (needs) askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS) else model.export(choice)
    }
    val close = {
        model.exports.dismiss()
        onDismiss()
    }

    ModalBottomSheet(
        onDismissRequest = { if (state !is ExportState.Running) close() else onDismiss() },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = ConcatColors.launchPanel,
    ) {
        // Scrolls: a phone on its side is shorter than the choices.
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp).padding(bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (val now = state) {
                ExportState.Idle -> {
                    BdSheetHeader(stringResource(R.string.common_export), stringResource(R.string.bd_exportPick), close)
                    val view = editor.view
                    BdLabel(stringResource(R.string.bd_resolution))
                    BDRESOLUTIONS.chunked(5).forEach { row ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            row.forEach { (side, name, note) ->
                                ResolutionCard(name, stringResource(note), choice.shortSide == side, Modifier.weight(1f)) { choice = choice.copy(shortSide = side) }
                            }
                        }
                    }
                    Text(stringResource(R.string.bd_aspectPicked), style = ConcatType.caption, color = ConcatColors.fgMuted)
                    BdLabel(stringResource(R.string.common_frameRate))
                    val asTimeline = stringResource(R.string.export_asTheTimeline)
                    BdChips(listOf<Int?>(null) + EXPORT_RATES, choice.fps, { it?.toString() ?: asTimeline }) {
                        choice = choice.copy(fps = it)
                    }
                    BdLabel(stringResource(R.string.bd_quality))
                    BdSegment(ExportQuality.entries, choice.quality, { stringResource(it.label) }) { choice = choice.copy(quality = it) }

                    // BD v4's Real-ESRGAN card: Sharpen or Real-ESRGAN ×4, one of the two.
                    BdLabel(stringResource(R.string.bd_aiQuality))
                    val enhancing = editor.enhancing
                    BdSegment(BdAi.entries, ai, { stringResource(it.label) }) { pick ->
                        when (pick) {
                            BdAi.Off -> {
                                if (enhancing != null) model.cancelEnhance(false)
                                note = null
                            }
                            BdAi.Sharpen -> {
                                if (enhancing != null) model.cancelEnhance(false)
                                model.sharpenAll()
                            }
                            BdAi.Esrgan -> model.enhanceAll()
                        }
                        ai = pick
                    }
                    BdEnhanceCard(
                        name = when (ai) {
                            BdAi.Off -> stringResource(R.string.bd_aiOff)
                            BdAi.Sharpen -> stringResource(R.string.bd_sharpen)
                            BdAi.Esrgan -> stringResource(R.string.bd_enhance)
                        },
                        note = stringResource(
                            when (ai) {
                                BdAi.Off -> R.string.bd_aiOffNote
                                BdAi.Sharpen -> R.string.bd_sharpenNote
                                BdAi.Esrgan -> R.string.bd_enhanceNote
                            },
                        ),
                        on = ai != BdAi.Off,
                        onToggle = { on ->
                            if (!on) {
                                if (enhancing != null) model.cancelEnhance(false)
                                ai = BdAi.Off
                            } else {
                                ai = BdAi.Esrgan
                                model.enhanceAll()
                            }
                        },
                    )
                    if (enhancing != null) {
                        val done = 1.0 - (enhancing.second * enhancing.second)
                        LinearProgressIndicator(progress = { done.toFloat().coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(50)))
                        Text(stringResource(R.string.bd_enhanceRunning, (done * 100).toInt(), editor.enhanceLeft), style = ConcatType.caption, color = ConcatColors.fgMuted)
                        if (editor.enhanceStalled) {
                            Text(stringResource(R.string.bd_stalled), style = ConcatType.caption, color = ConcatColors.warn)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { model.cancelEnhance(true); ai = BdAi.Sharpen }) { Text(stringResource(R.string.bd_switchToSharpen)) }
                                OutlinedButton(onClick = { model.cancelEnhance(false); ai = BdAi.Off }) { Text(stringResource(R.string.common_cancel)) }
                            }
                        } else {
                            OutlinedButton(onClick = { model.cancelEnhance(false); ai = BdAi.Off }) { Text(stringResource(R.string.common_cancel)) }
                        }
                    }

                    // The Stabilizer, written into the project so the export carries it.
                    val mainTrack = editor.view?.tracks?.lastOrNull()?.id
                    val videos = editor.view?.clips?.filter { it.kind == ClipKind.Video && it.trackId == mainTrack } ?: emptyList()
                    val stabilized = videos.isNotEmpty() && videos.all { it.stabilize != null }
                    BdLabel(stringResource(R.string.bd_stabilize))
                    BdToggleRow(
                        name = stringResource(R.string.bd_stabilizeExport),
                        note = stringResource(R.string.bd_stabHint),
                        on = stabilized,
                        enabled = videos.isNotEmpty(),
                        onToggle = { model.stabilizeAll(it) },
                    )
                    note?.let { Text(it, style = ConcatType.caption, color = ConcatColors.accent) }
                    if (view != null && view.duration > 0) {
                        val bytes = choice.estimate(view.width, view.height, view.fps, view.duration)
                        val side = BDRESOLUTIONS.first { it.first == choice.shortSide }.second
                        BdInfoRow(
                            "$side · ${choice.fps?.let { "$it fps" } ?: stringResource(R.string.bd_fpsTimeline)} · ${stringResource(choice.quality.label)}",
                            "± ${sizeLabel(bytes)}",
                        )
                    }
                    BdRedButton(stringResource(R.string.common_export), enabled = enhancing == null, onClick = ::start)
                }
                is ExportState.Running -> {
                    BdSheetHeader(stringResource(R.string.phoneSheets_exporting, now.title), now.stage, null)
                    LinearProgressIndicator(progress = { now.fraction }, modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(50)))
                    Text("${(now.fraction * 100).toInt()}% · " + stringResource(R.string.phoneSheets_carriesOn), color = ConcatColors.fgMuted, fontSize = 12.sp)
                    OutlinedButton(onClick = model.exports::cancel, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.common_cancel)) }
                }
                is ExportState.Done -> {
                    BdSheetHeader(stringResource(R.string.phoneSheets_exported), null, close)
                    Text(now.note ?: stringResource(R.string.phoneExport_savedToMovies), color = ConcatColors.fgMuted, fontSize = 13.sp)
                    BdRedButton(stringResource(R.string.phoneSheets_share), enabled = true) { context.startActivity(model.exports.shareIntent(now)) }
                    OutlinedButton(onClick = close, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.phoneCommon_done)) }
                }
                is ExportState.Failed -> {
                    BdSheetHeader(stringResource(if (now.cancelled) R.string.phoneSheets_cancelled else R.string.phoneSheets_failed), null, null)
                    if (!now.cancelled) Text(now.message, color = ConcatColors.fgMuted, fontSize = 12.sp)
                    OutlinedButton(onClick = { model.exports.dismiss() }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.phoneCommon_back)) }
                }
            }
            Spacer(Modifier.height(8.dp).navigationBarsPadding())
        }
    }
}

/** What the AI quality card is set to: off, the engine's Sharpen, or Real-ESRGAN ×4. */
private enum class BdAi(val label: Int) { Off(R.string.bd_aiOff), Sharpen(R.string.bd_sharpen), Esrgan(R.string.bd_enhance) }

/** The resolutions BD v4 offers, 4K last. */
val BDRESOLUTIONS = listOf(
    Triple(480, "480p", R.string.bd_saver), Triple(720, "720p", R.string.bd_hd), Triple(1080, "1080p", R.string.bd_fullHd),
    Triple(1440, "2K", R.string.bd_qhd), Triple(2160, "4K", R.string.bd_ultraHd),
)

@Composable
private fun BdSheetHeader(title: String, subtitle: String?, onClose: (() -> Unit)?) {
    Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = ConcatType.title.copy(fontSize = 20.sp, fontWeight = FontWeight.Bold), color = ConcatColors.fg)
            if (subtitle != null) Text(subtitle, style = ConcatType.caption, color = ConcatColors.fgMuted)
        }
        if (onClose != null) {
            Box(
                Modifier.size(34.dp).clip(CircleShape).background(ConcatColors.raised).clickable(onClick = onClose),
                contentAlignment = Alignment.Center,
            ) { ConcatIcon(ConcatIcons.Close, size = 18.dp, tint = ConcatColors.fg) }
        }
    }
}

@Composable
private fun BdLabel(text: String) =
    Text(text.uppercase(), style = ConcatType.badge.copy(letterSpacing = 1.1.sp), color = ConcatColors.fgMuted)

@Composable
private fun ResolutionCard(name: String, note: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier.clip(shape).background(if (selected) ConcatColors.accentSoft else ConcatColors.raised)
            .border(if (selected) 2.dp else 1.dp, if (selected) ConcatColors.accent else ConcatColors.line, shape)
            .clickable(onClick = onClick).padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(name, style = ConcatType.heading.copy(fontSize = 15.sp), color = if (selected) ConcatColors.accent else ConcatColors.fg, maxLines = 1)
        Text(note, style = ConcatType.caption.copy(fontSize = 10.sp), color = ConcatColors.fgMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun <T> BdChips(options: List<T>, chosen: T, label: @Composable (T) -> String, onChoose: (T) -> Unit) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (option in options) {
            val on = option == chosen
            val shape = RoundedCornerShape(50)
            Text(
                label(option), style = ConcatType.label.copy(fontSize = 13.sp),
                color = if (on) ConcatColors.onAccent else ConcatColors.fg,
                modifier = Modifier.clip(shape).background(if (on) ConcatColors.accent else ConcatColors.raised)
                    .border(1.dp, if (on) ConcatColors.accent else ConcatColors.line, shape)
                    .clickable { onChoose(option) }.padding(horizontal = 14.dp, vertical = 8.dp),
            )
        }
    }
}

@Composable
private fun <T> BdSegment(options: List<T>, chosen: T, label: @Composable (T) -> String, onChoose: (T) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(ConcatColors.well).padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        for (option in options) {
            val on = option == chosen
            Box(
                Modifier.weight(1f).clip(RoundedCornerShape(11.dp)).background(if (on) ConcatColors.accent else Color.Transparent)
                    .clickable { onChoose(option) }.padding(vertical = 9.dp),
                contentAlignment = Alignment.Center,
            ) { Text(label(option), style = ConcatType.label, color = if (on) ConcatColors.onAccent else ConcatColors.fg, maxLines = 1) }
        }
    }
}

@Composable
private fun BdEnhanceCard(name: String, note: String, on: Boolean, onToggle: (Boolean) -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        Modifier.fillMaxWidth().clip(shape)
            .background(Brush.linearGradient(listOf(ConcatColors.accentSoft, ConcatColors.launchRaised)))
            .border(1.dp, if (on) ConcatColors.accent else ConcatColors.line, shape).padding(Spacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(ConcatColors.accent), contentAlignment = Alignment.Center) {
            ConcatIcon(ConcatIcons.Sparkle, tint = ConcatColors.onAccent, size = 20.dp)
        }
        Spacer(Modifier.width(Spacing.md))
        Column(Modifier.weight(1f)) {
            Text(name, style = ConcatType.heading.copy(fontSize = 14.sp), color = ConcatColors.fg)
            Text(note, style = ConcatType.caption.copy(fontSize = 11.sp), color = ConcatColors.fgMuted)
        }
        Spacer(Modifier.width(Spacing.sm))
        Switch(checked = on, onCheckedChange = onToggle,
            colors = SwitchDefaults.colors(checkedThumbColor = ConcatColors.onAccent, checkedTrackColor = ConcatColors.accent))
    }
}

@Composable
private fun BdToggleRow(name: String, note: String, on: Boolean, enabled: Boolean, onToggle: (Boolean) -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        Modifier.fillMaxWidth().clip(shape).background(ConcatColors.launchRaised).border(1.dp, if (on) ConcatColors.accent else ConcatColors.line, shape).padding(Spacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(ConcatColors.accent), contentAlignment = Alignment.Center) {
            ConcatIcon(ConcatIcons.BendSmooth, tint = ConcatColors.onAccent, size = 20.dp)
        }
        Spacer(Modifier.width(Spacing.md))
        Column(Modifier.weight(1f)) {
            Text(name, style = ConcatType.heading.copy(fontSize = 14.sp), color = ConcatColors.fg)
            Text(note, style = ConcatType.caption.copy(fontSize = 11.sp), color = ConcatColors.fgMuted, maxLines = 3)
        }
        Spacer(Modifier.width(Spacing.sm))
        Switch(checked = on, enabled = enabled, onCheckedChange = onToggle,
            colors = SwitchDefaults.colors(checkedThumbColor = ConcatColors.onAccent, checkedTrackColor = ConcatColors.accent))
    }
}

@Composable
private fun BdInfoRow(left: String, right: String) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(ConcatColors.well).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(left, style = ConcatType.label, color = ConcatColors.fg, modifier = Modifier.weight(1f))
        Text(right, style = ConcatType.label, color = ConcatColors.fgMuted)
    }
}

@Composable
private fun BdRedButton(text: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.fillMaxWidth().height(52.dp).clip(RoundedCornerShape(50))
            .background(if (enabled) ConcatColors.exportRed else ConcatColors.exportRed.copy(alpha = 0.4f))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = ConcatType.label.copy(fontSize = 16.sp, fontWeight = FontWeight.Bold), color = Color.White, textAlign = TextAlign.Center)
    }
}
