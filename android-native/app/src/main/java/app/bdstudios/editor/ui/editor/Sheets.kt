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
    var enhance by remember { mutableStateOf(false) }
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
                    BdSheetHeader(stringResource(R.string.common_export), "Pilih ukuran dan kualitas video.", close)
                    val view = editor.view
                    BdLabel("Resolusi")
                    BDRESOLUTIONS.chunked(5).forEach { row ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            row.forEach { (side, name, note) ->
                                ResolutionCard(name, note, choice.shortSide == side, Modifier.weight(1f)) { choice = choice.copy(shortSide = side) }
                            }
                        }
                    }
                    Text("Rasio video sudah dipilih; ukuran keluaran mengikuti bentuk timeline.", style = ConcatType.caption, color = ConcatColors.fgMuted)
                    BdLabel(stringResource(R.string.common_frameRate))
                    val asTimeline = stringResource(R.string.export_asTheTimeline)
                    BdChips(listOf<Int?>(null) + EXPORT_RATES, choice.fps, { it?.toString() ?: asTimeline }) {
                        choice = choice.copy(fps = it)
                    }
                    BdLabel("Kualitas")
                    BdSegment(ExportQuality.entries, choice.quality, { stringResource(it.label) }) { choice = choice.copy(quality = it) }
                    BdLabel("Pertajam AI")
                    BdEnhanceCard(on = enhance, onToggle = {
                        enhance = it
                        if (it) {
                            val done = model.enhanceAll()
                            note = if (done == 0) "Semua klip sudah dipertajam." else "Efek Sharpen ditambahkan ke $done klip."
                        }
                    })
                    note?.let { Text(it, style = ConcatType.caption, color = ConcatColors.accent) }
                    if (view != null && view.duration > 0) {
                        val bytes = choice.estimate(view.width, view.height, view.fps, view.duration)
                        val side = BDRESOLUTIONS.first { it.first == choice.shortSide }.second
                        BdInfoRow(
                            "$side · ${choice.fps?.let { "$it fps" } ?: "fps timeline"} · ${stringResource(choice.quality.label)}",
                            "± ${sizeLabel(bytes)}",
                        )
                    }
                    BdRedButton(stringResource(R.string.common_export), enabled = true, onClick = ::start)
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

/** The resolutions BD v4 offers, 4K last. */
val BDRESOLUTIONS = listOf(
    Triple(480, "480p", "Hemat"), Triple(720, "720p", "HD"), Triple(1080, "1080p", "Full HD"),
    Triple(1440, "2K", "QHD"), Triple(2160, "4K", "Ultra HD"),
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
private fun BdEnhanceCard(on: Boolean, onToggle: (Boolean) -> Unit) {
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
            Text("Real-ESRGAN ×2", style = ConcatType.heading.copy(fontSize = 14.sp), color = ConcatColors.fg)
            Text(
                "Pertajam dan perbesar video. Di HP memakai Sharpen mesin; ESRGAN penuh ada di Windows/Linux.",
                style = ConcatType.caption.copy(fontSize = 11.sp), color = ConcatColors.fgMuted,
            )
        }
        Spacer(Modifier.width(Spacing.sm))
        Switch(checked = on, onCheckedChange = onToggle,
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
