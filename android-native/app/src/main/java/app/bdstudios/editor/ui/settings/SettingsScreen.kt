// SPDX-License-Identifier: AGPL-3.0-or-later
// SPDX-FileCopyrightText: 2026 BD Studios Blitar

package app.bdstudios.editor.ui.settings

import android.app.Activity
import android.app.Application
import android.content.ClipData
import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.bdstudios.editor.token.LicenseStatus
import app.bdstudios.editor.token.Phase
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.annotation.StringRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import app.bdstudios.editor.BuildConfig
import app.bdstudios.editor.R
import app.bdstudios.editor.api.ModelInfo
import app.bdstudios.editor.api.VersionInfo
import app.bdstudios.editor.concat
import app.bdstudios.editor.models.sizeLabel
import app.bdstudios.editor.ui.components.ConcatIcon
import app.bdstudios.editor.ui.editor.ModelFacts
import app.bdstudios.editor.ui.icons.ConcatIcons
import app.bdstudios.editor.ui.theme.BdTheme
import app.bdstudios.editor.ui.theme.ConcatColors
import app.bdstudios.editor.ui.theme.ConcatType
import app.bdstudios.editor.ui.theme.Spacing
import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class SettingsViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application.concat
    val models = app.models
    val fake get() = app.api.engine.isFake
    private val _version = MutableStateFlow<VersionInfo?>(null)
    val version: StateFlow<VersionInfo?> = _version

    fun load() {
        models.refresh()
        viewModelScope.launch {
            _version.value = try {
                app.api.version()
            } catch (_: Exception) {
                null
            }
        }
    }
}

/** BD Studios' own details, as BD Apps v4 shows them. */
object BdAbout {
    const val INSTAGRAM = "https://www.instagram.com/bangdjack.real/"
    const val INSTAGRAM_HANDLE = "@bangdjack.real"
    const val CREATOR = "Bang D'Jack"
    const val CREATOR_FULL = "Muhammad Zakaria Sultoni"
    const val STUDIO = "BD Studios Blitar"
    const val YEAR = "2026"
}

/** One local BD AI feature: where in the editor it is used. */
private data class BdAi(@param:StringRes val name: Int, @param:StringRes val note: Int, @param:StringRes val where: Int)

private val BD_AI = listOf(
    BdAi(R.string.bd_aiCaptions, R.string.bd_aiCaptionsNote, R.string.bd_captions),
    BdAi(R.string.bd_aiSpeech, R.string.bd_aiSpeechNote, R.string.bd_dubbing),
    BdAi(R.string.bd_cutout, R.string.bd_aiCutoutNote, R.string.bd_cutout),
    BdAi(R.string.bd_enhance, R.string.bd_aiEnhanceNote, R.string.common_export),
    BdAi(R.string.bd_aiBrush, R.string.bd_aiBrushNote, R.string.mask_title),
    BdAi(R.string.bd_smooth, R.string.bd_aiSmoothNote, R.string.bd_speed),
    BdAi(R.string.bd_beats, R.string.bd_aiBeatsNote, R.string.bd_music),
)

@Composable
fun SettingsScreen(onBack: () -> Unit, model: SettingsViewModel = viewModel()) {
    val models by model.models.state.collectAsStateWithLifecycle()
    val version by model.version.collectAsStateWithLifecycle()
    var deleting by remember { mutableStateOf<ModelInfo?>(null) }
    LaunchedEffect(Unit) { model.load() }
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val license = remember { app.bdstudios.editor.token.LicenseManager.get(context.applicationContext) }
    val licenseStatus by license.status.collectAsStateWithLifecycle()
    var showUser by remember { mutableStateOf(false) }
    if (showUser) {
        BackHandler(onBack = { showUser = false })
        UserScreen(license, licenseStatus, onBack = { showUser = false })
        return
    }

    Column(Modifier.fillMaxSize().background(ConcatColors.page).safeDrawingPadding()) {
        BdSettingsHeader(onBack)
        LazyColumn(
            Modifier.fillMaxSize().padding(horizontal = Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            item { BrandCard(version, fake = model.fake) }
            item { BdSection(stringResource(R.string.bd_setAccount)) { UserCard(licenseStatus, onClick = { showUser = true }) } }
            item { BdSection(stringResource(R.string.common_settings)) { AppearanceCard(); Spacer(Modifier.height(Spacing.sm)); LanguagePicker() } }
            item { BdSection(stringResource(R.string.settings_about)) { AboutCard(version, fake = model.fake) } }
            item {
                BdSection(stringResource(R.string.bd_setAI)) {
                    AiCard(
                        models.info.transcribers, models.info.speech, models.info.vision, models.downloads, models.loaded,
                        onCheck = { model.models.refresh() },
                        onDownload = { model.models.download(it) },
                        onDelete = { deleting = it },
                    )
                }
            }
            item { BdSection(stringResource(R.string.bd_setContact)) { ContactCard() } }
            item { Spacer(Modifier.height(Spacing.xl)) }
        }
    }

    deleting?.let { info ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            confirmButton = {
                TextButton(onClick = {
                    model.models.delete(info)
                    deleting = null
                }) { Text(stringResource(R.string.common_delete)) }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text(stringResource(R.string.phoneSettings_keep)) } },
            text = { Text(stringResource(R.string.phoneSettings_deleteModel, info.label, sizeLabel(info.sizeBytes))) },
        )
    }
    models.error?.let { message ->
        AlertDialog(
            onDismissRequest = model.models::dismissError,
            confirmButton = { TextButton(onClick = model.models::dismissError) { Text(stringResource(R.string.phoneCommon_ok)) } },
            text = { Text(message) },
        )
    }
}

@Composable
private fun BdSettingsHeader(onBack: () -> Unit) {
    Row(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = Spacing.sm), verticalAlignment = Alignment.CenterVertically) {
        Row(
            Modifier.clip(RoundedCornerShape(50)).clickable(onClickLabel = stringResource(R.string.phoneCommon_back), onClick = onBack)
                .padding(horizontal = Spacing.sm, vertical = Spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ConcatIcon(ConcatIcons.ChevronLeft, size = 22.dp, tint = ConcatColors.fg)
            Text(stringResource(R.string.phoneCommon_back), style = ConcatType.label.copy(fontSize = 14.sp), color = ConcatColors.fg)
        }
        Spacer(Modifier.weight(1f))
        Text(stringResource(R.string.common_settings), style = ConcatType.title.copy(fontSize = 18.sp), color = ConcatColors.fg)
        Spacer(Modifier.weight(1f))
        Spacer(Modifier.width(72.dp))
    }
}

/* ---------- BD building blocks ---------- */

@Composable
fun BdCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(
        modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(ConcatColors.launchPanel)
            .border(1.dp, ConcatColors.line, RoundedCornerShape(18.dp)).padding(Spacing.lg),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) { content() }
}

@Composable
internal fun BdSection(title: String, content: @Composable () -> Unit) {
    Column {
        Text(title.uppercase(), style = ConcatType.badge.copy(letterSpacing = 1.2.sp), color = ConcatColors.fgMuted,
            modifier = Modifier.padding(start = 4.dp, bottom = Spacing.sm))
        content()
    }
}

/** A card row: icon, title and note, and whatever is at the end. */
@Composable
internal fun BdRow(icon: ImageVector, title: String, note: String? = null, tint: Color = ConcatColors.fg,
                  onClick: (() -> Unit)? = null, trailing: @Composable () -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().then(if (onClick != null) Modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick) else Modifier)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(ConcatColors.raised), contentAlignment = Alignment.Center) {
            ConcatIcon(icon, size = 18.dp, tint = tint)
        }
        Spacer(Modifier.width(Spacing.md))
        Column(Modifier.weight(1f)) {
            Text(title, style = ConcatType.heading.copy(fontSize = 14.sp), color = ConcatColors.fg)
            if (note != null) Text(note, style = ConcatType.caption, color = ConcatColors.fgMuted)
        }
        Spacer(Modifier.width(Spacing.sm))
        trailing()
    }
}

@Composable
private fun Segment(light: Boolean) {
    val ctx = LocalContext.current
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(ConcatColors.well).padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        listOf(false to stringResource(R.string.bd_dark), true to stringResource(R.string.bd_light)).forEach { (isLight, label) ->
            val on = isLight == light
            Row(
                Modifier.weight(1f).clip(RoundedCornerShape(11.dp))
                    .background(if (on) ConcatColors.accent else Color.Transparent)
                    .clickable { BdTheme.set(ctx, isLight) }.padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
            ) {
                ConcatIcon(if (isLight) ConcatIcons.Eye else ConcatIcons.EyeOff,
                    size = 16.dp, tint = if (on) ConcatColors.onAccent else ConcatColors.fgMuted)
                Spacer(Modifier.width(6.dp))
                Text(label, style = ConcatType.label.copy(fontSize = 14.sp), color = if (on) ConcatColors.onAccent else ConcatColors.fg)
            }
        }
    }
}

@Composable
internal fun BdDetail(label: String, value: String) {
    Row(Modifier.fillMaxWidth()) {
        Text(label, style = ConcatType.caption.copy(fontSize = 12.sp), color = ConcatColors.fgMuted, modifier = Modifier.width(110.dp))
        Text(value, style = ConcatType.label.copy(fontSize = 12.sp), color = ConcatColors.fg, modifier = Modifier.weight(1f))
    }
}

/* ---------- cards ---------- */

@Composable
private fun BrandCard(version: VersionInfo?, fake: Boolean) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
            .background(Brush.linearGradient(listOf(ConcatColors.accentSoft, ConcatColors.launchPanel)))
            .border(1.dp, ConcatColors.line, RoundedCornerShape(18.dp)).padding(Spacing.lg),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(56.dp).clip(RoundedCornerShape(14.dp)).background(ConcatColors.launchRaised).padding(3.dp)) {
            Image(painterResource(R.drawable.bd_logo), contentDescription = null, modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp)))
        }
        Spacer(Modifier.width(Spacing.md))
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.bd_brandName), style = ConcatType.title.copy(fontSize = 17.sp, letterSpacing = 0.6.sp), color = ConcatColors.fg)
            Text(
                "v${BuildConfig.VERSION_NAME} · " + stringResource(R.string.bd_engineShort, version?.concat ?: "?") + if (fake) stringResource(R.string.bd_test) else "",
                style = ConcatType.caption.copy(fontSize = 12.sp), color = ConcatColors.fgMuted,
            )
        }
        Text(
            BdAbout.STUDIO,
            style = ConcatType.badge, color = ConcatColors.accent,
            modifier = Modifier.clip(RoundedCornerShape(50)).background(ConcatColors.accentSoft).padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun AppearanceCard() {
    BdCard {
        BdRow(ConcatIcons.Eye, stringResource(R.string.bd_setAppearance), stringResource(R.string.bd_setAppearanceNote)) {}
        Segment(BdTheme.light)
    }
}

/** The app's language: the phone's own, or one of the 27 the app speaks. */
@Composable
private fun LanguagePicker() {
    val context = LocalContext.current
    val activity = context as? Activity ?: return
    val tags = stringArrayResource(R.array.concat_language_tags)
    val names = stringArrayResource(R.array.concat_language_names)
    val phone = stringResource(R.string.settings_phoneLanguage)
    var open by remember { mutableStateOf(false) }
    val picked = AppLanguage.picked(context)
    val shown = picked?.let { tag -> tags.indexOfFirst { it.equals(tag, ignoreCase = true) }.takeIf { it >= 0 }?.let { names[it] } } ?: phone
    BdCard {
        Box {
            BdRow(
                ConcatIcons.Rows, stringResource(R.string.bd_setLanguage), stringResource(R.string.bd_setLanguageNote), onClick = { open = true },
            ) { Row(verticalAlignment = Alignment.CenterVertically) {
                Text(shown, style = ConcatType.label, color = ConcatColors.accent)
                ConcatIcon(ConcatIcons.ChevronDown, size = 18.dp, tint = ConcatColors.fgMuted)
            } }
            DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                val choose: @Composable (String, Boolean, () -> Unit) -> Unit = { name, on, action ->
                    DropdownMenuItem(
                        text = { Text(name, color = if (on) ConcatColors.accent else ConcatColors.fg, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal) },
                        trailingIcon = if (on) ({ ConcatIcon(ConcatIcons.Check, size = 18.dp, tint = ConcatColors.accent) }) else null,
                        onClick = { open = false; action() },
                    )
                }
                choose(phone, picked == null) { AppLanguage.pick(activity, null) }
                tags.indices.forEach { i -> choose(names[i], picked.equals(tags[i], ignoreCase = true)) { AppLanguage.pick(activity, tags[i]) } }
            }
        }
    }
}

@Composable
private fun AboutCard(version: VersionInfo?, fake: Boolean) {
    val context = LocalContext.current
    var copied by remember { mutableStateOf(false) }
    BdCard {
        BdRow(ConcatIcons.Info, stringResource(R.string.bd_setAbout), stringResource(R.string.bd_setAboutNote))
        Text(stringResource(R.string.bd_aboutText, BdAbout.CREATOR, BdAbout.STUDIO), style = ConcatType.body.copy(fontSize = 13.sp), color = ConcatColors.fgMuted)
        Spacer(Modifier.height(4.dp))
        BdDetail(stringResource(R.string.bd_creator), BdAbout.CREATOR)
        BdDetail(stringResource(R.string.bd_fullName), BdAbout.CREATOR_FULL)
        BdDetail(stringResource(R.string.bd_studio), BdAbout.STUDIO)
        BdDetail(stringResource(R.string.bd_version), "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
        BdDetail(stringResource(R.string.bd_engine), "${version?.concat ?: "?"} · API ${version?.apiVersion ?: "?"}" + if (fake) stringResource(R.string.bd_test) else "")
        BdDetail(stringResource(R.string.bd_copyright), stringResource(R.string.bd_copyrightText, BdAbout.YEAR, BdAbout.STUDIO))
        val engineLine = stringResource(R.string.bd_engineLong, version?.concat ?: "?", version?.apiVersion ?: "?") + if (fake) stringResource(R.string.bd_inMemory) else ""
        TextButton(onClick = {
            val details = listOf(
                "BD Studios ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                engineLine,
                "${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}, Android ${android.os.Build.VERSION.RELEASE} (API ${android.os.Build.VERSION.SDK_INT})",
                "ABI ${android.os.Build.SUPPORTED_ABIS.firstOrNull() ?: "?"}",
            ).joinToString("\n")
            context.getSystemService(android.content.ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("BD Studios", details))
            copied = true
        }) { Text(stringResource(if (copied) R.string.phoneSettings_copied else R.string.phoneSettings_copyDetails)) }
        TextButton(onClick = { shareLatestLog(context) }) { Text(stringResource(R.string.phoneSettings_shareLog)) }
    }
}

@Composable
private fun AiCard(
    transcribers: List<ModelInfo>, speech: List<ModelInfo>, vision: List<ModelInfo>, downloads: Map<String, app.bdstudios.editor.models.ModelDownload>,
    loaded: Boolean, onCheck: () -> Unit, onDownload: (ModelInfo) -> Unit, onDelete: (ModelInfo) -> Unit,
) {
    val ready = transcribers.count { it.downloaded } + speech.count { it.downloaded } + vision.count { it.downloaded }
    BdCard {
        BdRow(
            ConcatIcons.Wand, stringResource(R.string.bd_setAI), stringResource(R.string.bd_setAINote), tint = ConcatColors.accent,
        ) {
            TextButton(onClick = onCheck) { Text(stringResource(R.string.bd_checkLocal)) }
        }
        Text(stringResource(R.string.bd_aiText), style = ConcatType.body.copy(fontSize = 13.sp), color = ConcatColors.fgMuted)
        Spacer(Modifier.height(4.dp))
        Text(stringResource(R.string.bd_aiWhere), style = ConcatType.badge.copy(letterSpacing = 1.sp), color = ConcatColors.fgMuted)
        BD_AI.forEach { ai -> BdAiRow(ai) }
        Spacer(Modifier.height(4.dp))
        Text(stringResource(R.string.phoneSettings_captionsModels), style = ConcatType.badge.copy(letterSpacing = 1.sp), color = ConcatColors.fgMuted)
        if (!loaded) Text(stringResource(R.string.phoneCommon_loading), style = ConcatType.caption, color = ConcatColors.fgMuted)
        transcribers.forEach { info ->
            ModelRow(info, downloads[info.id]?.fraction, onDownload = { onDownload(info) }, onDelete = { onDelete(info) })
        }
        Text(stringResource(R.string.phoneSettings_readAloudModels), style = ConcatType.badge.copy(letterSpacing = 1.sp), color = ConcatColors.fgMuted)
        speech.forEach { info ->
            ModelRow(info, downloads[info.id]?.fraction, onDownload = { onDownload(info) }, onDelete = { onDelete(info) })
        }
        Text(stringResource(R.string.bd_visionModels), style = ConcatType.badge.copy(letterSpacing = 1.sp), color = ConcatColors.fgMuted)
        vision.forEach { info ->
            ModelRow(info, downloads[info.id]?.fraction, onDownload = { onDownload(info) }, onDelete = { onDelete(info) })
        }
        if (loaded) Text(stringResource(R.string.bd_modelsReady, ready), style = ConcatType.caption, color = ConcatColors.fgMuted)
    }
}

@Composable
private fun BdAiRow(ai: BdAi) {
    BdRow(ConcatIcons.Sparkle, stringResource(ai.name), stringResource(ai.note), tint = ConcatColors.accent) {
        Text(
            stringResource(ai.where),
            style = ConcatType.badge, color = ConcatColors.fgMuted,
            modifier = Modifier.clip(RoundedCornerShape(50)).border(1.dp, ConcatColors.line, RoundedCornerShape(50)).padding(horizontal = 8.dp, vertical = 2.dp),
        )
    }
}

@Composable
private fun ModelRow(info: ModelInfo, progress: Float?, onDownload: () -> Unit, onDelete: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(info.label, style = ConcatType.heading.copy(fontSize = 14.sp), color = ConcatColors.fg)
                ModelFacts(info)
            }
            when {
                progress != null -> Text("${(progress * 100).toInt()}%", color = ConcatColors.accent, fontSize = 12.sp)
                info.downloaded && info.sizeBytes > 0 -> TextButton(onClick = onDelete) { Text(stringResource(R.string.common_delete)) }
                info.downloaded -> Text(stringResource(R.string.phoneSettings_ready), color = ConcatColors.accent, fontSize = 12.sp)
                else -> TextButton(onClick = onDownload) { Text(stringResource(R.string.settings_download)) }
            }
        }
        if (progress != null) {
            Spacer(Modifier.height(6.dp))
            LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun UserCard(status: LicenseStatus, onClick: () -> Unit) {
    BdCard {
        BdRow(
            if (status.phase == Phase.EXPIRED) ConcatIcons.Lock else ConcatIcons.Unlock,
            status.license?.userName ?: stringResource(R.string.bd_licNoToken),
            status.license?.let {
                stringResource(R.string.bd_licUserNo, it.userNo) + " · " +
                    if (status.phase == Phase.NOT_STARTED) stringResource(R.string.bd_licNotStarted) else stringResource(R.string.bd_licRemainingShort, formatRemaining(status.remaining))
            } ?: stringResource(R.string.bd_setUserNote),
            tint = phaseColour(status.phase),
            onClick = onClick,
        ) {
            ConcatIcon(ConcatIcons.ChevronRight, size = 18.dp, tint = ConcatColors.fgMuted)
        }
    }
}

@Composable
private fun ContactCard() {
    val context = LocalContext.current
    BdCard {
        BdRow(ConcatIcons.ArrowUpRight, BdContact.TELEGRAM_HANDLE, stringResource(R.string.bd_licTelegramShort), tint = ConcatColors.accent,
            onClick = { openTelegram(context) },
        ) {
            Text(stringResource(R.string.bd_open), style = ConcatType.label, color = ConcatColors.accent)
        }
        BdRow(ConcatIcons.ArrowUpRight, stringResource(R.string.bd_contactInstagram), BdAbout.INSTAGRAM_HANDLE, tint = ConcatColors.accent,
            onClick = {
                context.startActivity(
                    Intent(Intent.ACTION_VIEW, android.net.Uri.parse(BdAbout.INSTAGRAM)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            },
        ) {
            Text(stringResource(R.string.bd_open), style = ConcatType.label, color = ConcatColors.accent)
        }
        Text(stringResource(R.string.bd_contactText), style = ConcatType.body.copy(fontSize = 13.sp), color = ConcatColors.fgMuted)
    }
}

/**
 * Hands this run's log - the newest file in the engine's log folder - to
 * the share sheet, for a bug report. False when there is none.
 */
private fun shareLatestLog(context: Context): Boolean {
    val folder = File(context.filesDir, "app.bdstudios.editor/logs")
    val newest = folder.listFiles { file -> file.isFile && file.name.endsWith(".log") }
        ?.maxByOrNull { it.lastModified() }
        ?: return false
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", newest)
    val send = Intent(Intent.ACTION_SEND)
        .setType("text/plain")
        .putExtra(Intent.EXTRA_STREAM, uri)
        .putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.phoneSettings_logSubject, newest.name))
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    send.clipData = ClipData.newRawUri(newest.name, uri)
    context.startActivity(Intent.createChooser(send, context.getString(R.string.phoneSettings_shareLog)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    return true
}
