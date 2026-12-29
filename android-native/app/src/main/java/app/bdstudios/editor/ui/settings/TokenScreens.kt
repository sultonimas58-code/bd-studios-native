// SPDX-License-Identifier: AGPL-3.0-or-later
// SPDX-FileCopyrightText: 2026 Jareer Abdullah

package app.bdstudios.editor.ui.settings

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.bdstudios.editor.BuildConfig
import app.bdstudios.editor.R
import app.bdstudios.editor.token.ActivateResult
import app.bdstudios.editor.token.LicenseManager
import app.bdstudios.editor.token.LicenseStatus
import app.bdstudios.editor.token.Phase
import app.bdstudios.editor.ui.components.ConcatIcon
import app.bdstudios.editor.ui.icons.ConcatIcons
import app.bdstudios.editor.ui.theme.ConcatColors
import app.bdstudios.editor.ui.theme.ConcatType
import app.bdstudios.editor.ui.theme.Spacing
import java.text.DateFormat
import java.util.Date
import kotlinx.coroutines.delay

/** BD Studios' help contact, as the user asked for it in Settings. */
object BdContact {
    const val TELEGRAM = "https://t.me/bangdjack"
    const val TELEGRAM_HANDLE = "@bangdjack"
}

fun openTelegram(context: Context) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(BdContact.TELEGRAM)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: Exception) {
    }
}

/** "2 hari 05:03:12", or "05:03:12" under a day. */
@Composable
fun formatRemaining(seconds: Long): String {
    val d = seconds / 86400
    val h = (seconds % 86400) / 3600
    val m = (seconds % 3600) / 60
    val s = seconds % 60
    val clock = "%02d:%02d:%02d".format(h, m, s)
    return if (d > 0) stringResource(R.string.bd_licCountdownDays, d.toString(), clock)
    else stringResource(R.string.bd_licCountdown, clock)
}

fun formatDate(epoch: Long): String = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(epoch * 1000))

@Composable
fun phaseLabel(phase: Phase): String = when (phase) {
    Phase.NONE -> stringResource(R.string.bd_licNoToken)
    Phase.NOT_STARTED -> stringResource(R.string.bd_licNotStarted)
    Phase.ACTIVE -> stringResource(R.string.bd_licActive)
    Phase.WARNING -> stringResource(R.string.bd_licSoon)
    Phase.EXPIRED -> stringResource(R.string.bd_licExpired)
}

@Composable
fun phaseColour(phase: Phase) = when (phase) {
    Phase.ACTIVE -> ConcatColors.accent
    Phase.NONE -> ConcatColors.fgMuted
    else -> ConcatColors.warn
}

/** One second passes, the app counts again. */
@Composable
fun LicenseTicker(manager: LicenseManager) {
    LaunchedEffect(manager) {
        while (true) {
            delay(1000)
            manager.tick()
        }
    }
}

/** The first screen: sign in with a token from the generator. */
@Composable
fun LockScreen(manager: LicenseManager, status: LicenseStatus) {
    val context = LocalContext.current
    var text by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }
    var messageOk by remember { mutableStateOf(false) }
    val welcome = stringResource(R.string.bd_licSignedIn)
    val badFormat = stringResource(R.string.bd_licBadFormat)
    val badSignature = stringResource(R.string.bd_licBadSignature)
    val badFields = stringResource(R.string.bd_licBadFields)
    val badDuration = stringResource(R.string.bd_licBadDuration)
    val otherUser = stringResource(R.string.bd_licOtherUser)
    val notLonger = stringResource(R.string.bd_licNotLonger)
    fun explain(r: ActivateResult.Refused) = when (r.reason) {
        ActivateResult.Reason.BAD_FORMAT -> badFormat
        ActivateResult.Reason.BAD_SIGNATURE -> badSignature
        ActivateResult.Reason.BAD_FIELDS -> badFields
        ActivateResult.Reason.BAD_DURATION -> badDuration
        ActivateResult.Reason.OTHER_USER -> otherUser
        ActivateResult.Reason.NOT_LONGER -> notLonger
    }
    val lockedTitle = stringResource(R.string.bd_licLockedTitle)
    val telegram = stringResource(R.string.bd_licTelegram)
    val subtitle = stringResource(if (status.phase == Phase.EXPIRED) R.string.bd_licLockedText else R.string.bd_licLoginText)

    Column(
        Modifier.fillMaxSize().background(ConcatColors.page).safeDrawingPadding().verticalScroll(rememberScrollState()).padding(Spacing.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(48.dp))
        Box(
            Modifier.size(84.dp).clip(RoundedCornerShape(22.dp))
                .background(Brush.linearGradient(listOf(ConcatColors.accentSoft, ConcatColors.accent.copy(alpha = 0.35f)))).padding(4.dp),
        ) {
            Image(painterResource(R.drawable.bd_logo), contentDescription = null, modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(18.dp)))
        }
        Spacer(Modifier.height(Spacing.md))
        Text(stringResource(R.string.bd_brandNameShort), style = ConcatType.display.copy(fontSize = 30.sp, letterSpacing = 0.5.sp), color = ConcatColors.fg)
        Text(
            stringResource(R.string.bd_apps) + "  ·  v" + BuildConfig.VERSION_NAME,
            style = ConcatType.badge.copy(fontSize = 12.sp, letterSpacing = 1.sp), color = ConcatColors.fgMuted,
        )
        Spacer(Modifier.height(Spacing.xl))
        Row(verticalAlignment = Alignment.CenterVertically) {
            ConcatIcon(if (status.phase == Phase.EXPIRED) ConcatIcons.Lock else ConcatIcons.Key, size = 18.dp, tint = ConcatColors.warn)
            Spacer(Modifier.width(8.dp))
            Text(lockedTitle, style = ConcatType.title.copy(fontSize = 18.sp), color = ConcatColors.fg)
        }
        Spacer(Modifier.height(Spacing.sm))
        Text(subtitle, style = ConcatType.body.copy(fontSize = 14.sp), color = ConcatColors.fgMuted, textAlign = TextAlign.Center)
        status.license?.takeIf { status.phase == Phase.EXPIRED }?.let { lic ->
            Spacer(Modifier.height(Spacing.sm))
            Text(
                stringResource(R.string.bd_licWasUser, lic.userName, lic.userNo) + " · " + stringResource(R.string.bd_licExpiredAt, formatDate(lic.expiresAt)),
                style = ConcatType.caption, color = ConcatColors.fgMuted, textAlign = TextAlign.Center,
            )
        }
        Spacer(Modifier.height(Spacing.lg))
        BdCard {
            OutlinedTextField(
                value = text, onValueChange = { text = it },
                modifier = Modifier.fillMaxWidth().height(130.dp),
                label = { Text(stringResource(R.string.bd_licField)) },
                placeholder = { Text("User 1 / Paijo / BD5-...", style = ConcatType.caption) },
                textStyle = ConcatType.caption.copy(fontSize = 12.sp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ConcatColors.accent, unfocusedBorderColor = ConcatColors.lineStrong,
                    focusedTextColor = ConcatColors.fg, unfocusedTextColor = ConcatColors.fg, cursorColor = ConcatColors.accent,
                ),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                BdPillButton(stringResource(R.string.bd_licPaste), ConcatIcons.Copy, primary = false, Modifier.weight(1f)) {
                    val clip = context.getSystemService(ClipboardManager::class.java)?.primaryClip
                    val pasted = clip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                    text = pasted.trim()
                    if (pasted.isBlank()) {
                        message = context.getString(R.string.bd_licClipEmpty)
                        messageOk = false
                    }
                }
                BdPillButton(stringResource(R.string.bd_licEnter), ConcatIcons.Unlock, primary = true, Modifier.weight(1f)) {
                    when (val r = manager.activate(text)) {
                        is ActivateResult.Ok -> {
                            text = ""
                            message = welcome
                            messageOk = true
                        }
                        is ActivateResult.Refused -> {
                            message = explain(r)
                            messageOk = false
                        }
                    }
                }
            }
            message?.let {
                Text(it, style = ConcatType.caption, color = if (messageOk) ConcatColors.accent else ConcatColors.warn, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth())
            }
        }
        Spacer(Modifier.height(Spacing.lg))
        Text(telegram, style = ConcatType.body.copy(fontSize = 14.sp), color = ConcatColors.fg, textAlign = TextAlign.Center)
        Spacer(Modifier.height(Spacing.sm))
        BdPillButton(BdContact.TELEGRAM_HANDLE, ConcatIcons.ArrowUpRight, primary = false, Modifier.fillMaxWidth()) { openTelegram(context) }
        Spacer(Modifier.height(Spacing.xl))
    }
}

@Composable
fun BdPillButton(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, primary: Boolean, modifier: Modifier = Modifier,
                 onClick: () -> Unit) {
    val bg = if (primary) ConcatColors.accent else ConcatColors.raised
    val fg = if (primary) ConcatColors.onAccent else ConcatColors.fg
    Row(
        modifier.clip(RoundedCornerShape(14.dp)).background(bg)
            .then(if (primary) Modifier else Modifier.border(1.dp, ConcatColors.lineStrong, RoundedCornerShape(14.dp)))
            .clickable(onClick = onClick).padding(vertical = 13.dp),
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
    ) {
        ConcatIcon(icon, size = 18.dp, tint = fg)
        Spacer(Modifier.width(8.dp))
        Text(label, style = ConcatType.label.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold), color = fg)
    }
}

/** Settings -> User: who is signed in, how long the token has left, renewal and the history. */
@Composable
fun UserScreen(manager: LicenseManager, status: LicenseStatus, onBack: () -> Unit) {
    val context = LocalContext.current
    var text by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }
    var messageOk by remember { mutableStateOf(false) }
    var confirmSignOut by remember { mutableStateOf(false) }
    val badFormat = stringResource(R.string.bd_licBadFormat)
    val badSignature = stringResource(R.string.bd_licBadSignature)
    val badFields = stringResource(R.string.bd_licBadFields)
    val badDuration = stringResource(R.string.bd_licBadDuration)
    val otherUser = stringResource(R.string.bd_licOtherUser)
    val notLonger = stringResource(R.string.bd_licNotLonger)
    val renewedText = stringResource(R.string.bd_licRenewed)
    val history = remember(status.license?.id, message) { manager.store.history() }

    Column(Modifier.fillMaxSize().background(ConcatColors.page).safeDrawingPadding()) {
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
            Text(stringResource(R.string.bd_setUser), style = ConcatType.title.copy(fontSize = 18.sp), color = ConcatColors.fg)
            Spacer(Modifier.weight(1f))
            Spacer(Modifier.width(72.dp))
        }
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = Spacing.lg).padding(bottom = Spacing.xl),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            val lic = status.license
            if (lic == null) {
                BdCard { Text(stringResource(R.string.bd_licNoToken), style = ConcatType.body, color = ConcatColors.fgMuted) }
            } else {
                BdCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(52.dp).clip(CircleShape).background(ConcatColors.accentSoft), contentAlignment = Alignment.Center) {
                            ConcatIcon(ConcatIcons.Unlock, size = 24.dp, tint = ConcatColors.accent)
                        }
                        Spacer(Modifier.width(Spacing.md))
                        Column(Modifier.weight(1f)) {
                            Text(lic.userName, style = ConcatType.title.copy(fontSize = 20.sp), color = ConcatColors.fg)
                            Text(stringResource(R.string.bd_licUserNo, lic.userNo), style = ConcatType.caption, color = ConcatColors.fgMuted)
                        }
                        Text(
                            phaseLabel(status.phase), style = ConcatType.badge, color = phaseColour(status.phase),
                            modifier = Modifier.clip(RoundedCornerShape(50)).background(ConcatColors.raised).padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                    Spacer(Modifier.height(Spacing.sm))
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            if (status.phase == Phase.NOT_STARTED) stringResource(R.string.bd_licStartsIn) else stringResource(R.string.bd_licRemaining),
                            style = ConcatType.badge.copy(letterSpacing = 1.sp), color = ConcatColors.fgMuted,
                        )
                        Text(
                            formatRemaining(if (status.phase == Phase.NOT_STARTED) lic.activeAt - status.now else status.remaining),
                            style = ConcatType.display.copy(fontSize = 30.sp, fontWeight = FontWeight.Bold), color = phaseColour(status.phase),
                        )
                    }
                    if (status.phase == Phase.WARNING) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ConcatIcon(ConcatIcons.Clock, size = 18.dp, tint = ConcatColors.warn)
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.bd_licBuyAgain), style = ConcatType.caption.copy(fontSize = 13.sp), color = ConcatColors.warn)
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    BdDetail(stringResource(R.string.bd_licActiveFrom), formatDate(lic.activeAt))
                    BdDetail(stringResource(R.string.bd_licExpiresAt), formatDate(lic.expiresAt))
                    BdDetail(stringResource(R.string.bd_licDuration), stringResource(R.string.bd_licDurationValue, (lic.durationHours / 24).toString()))
                    BdDetail(stringResource(R.string.bd_licTokenId), lic.id)
                }
            }

            BdCard {
                Text(stringResource(R.string.bd_licRenewTitle), style = ConcatType.heading.copy(fontSize = 15.sp), color = ConcatColors.fg)
                Text(stringResource(R.string.bd_licRenewNote), style = ConcatType.caption, color = ConcatColors.fgMuted)
                OutlinedTextField(
                    value = text, onValueChange = { text = it }, modifier = Modifier.fillMaxWidth().height(110.dp),
                    label = { Text(stringResource(R.string.bd_licField)) }, textStyle = ConcatType.caption.copy(fontSize = 12.sp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ConcatColors.accent, unfocusedBorderColor = ConcatColors.lineStrong,
                        focusedTextColor = ConcatColors.fg, unfocusedTextColor = ConcatColors.fg, cursorColor = ConcatColors.accent,
                    ),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    BdPillButton(stringResource(R.string.bd_licPaste), ConcatIcons.Copy, primary = false, Modifier.weight(1f)) {
                        val clip = context.getSystemService(ClipboardManager::class.java)?.primaryClip
                        val pasted = clip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                        text = pasted.trim()
                        if (pasted.isBlank()) {
                            message = context.getString(R.string.bd_licClipEmpty)
                            messageOk = false
                        }
                    }
                    BdPillButton(stringResource(R.string.bd_licRenew), ConcatIcons.Reset, primary = true, Modifier.weight(1f)) {
                        when (val r = manager.activate(text)) {
                            is ActivateResult.Ok -> {
                                text = ""
                                message = renewedText
                                messageOk = true
                            }
                            is ActivateResult.Refused -> {
                                message = when (r.reason) {
                                    ActivateResult.Reason.BAD_FORMAT -> badFormat
                                    ActivateResult.Reason.BAD_SIGNATURE -> badSignature
                                    ActivateResult.Reason.BAD_FIELDS -> badFields
                                    ActivateResult.Reason.BAD_DURATION -> badDuration
                                    ActivateResult.Reason.OTHER_USER -> otherUser
                                    ActivateResult.Reason.NOT_LONGER -> notLonger
                                }
                                messageOk = false
                            }
                        }
                    }
                }
                message?.let { Text(it, style = ConcatType.caption, color = if (messageOk) ConcatColors.accent else ConcatColors.warn) }
            }

            if (history.isNotEmpty()) {
                BdSection(stringResource(R.string.bd_licHistory)) {
                    BdCard {
                        history.take(20).forEach { record ->
                            Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    ConcatIcon(if (record.renews != null) ConcatIcons.Reset else ConcatIcons.Key, size = 16.dp, tint = ConcatColors.accent)
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        stringResource(R.string.bd_licUserNo, record.license.userNo) + " · " + record.license.userName,
                                        style = ConcatType.label.copy(fontSize = 13.sp), color = ConcatColors.fg, modifier = Modifier.weight(1f),
                                    )
                                    if (record.license.id == status.license?.id) {
                                        Text(stringResource(R.string.bd_licCurrent), style = ConcatType.badge, color = ConcatColors.accent)
                                    }
                                }
                                Text(
                                    formatDate(record.license.activeAt) + " → " + formatDate(record.license.expiresAt),
                                    style = ConcatType.caption.copy(fontSize = 11.sp), color = ConcatColors.fgMuted,
                                )
                            }
                        }
                    }
                }
            }

            BdCard {
                BdRow(ConcatIcons.ArrowUpRight, BdContact.TELEGRAM_HANDLE, stringResource(R.string.bd_licTelegramShort), tint = ConcatColors.accent,
                    onClick = { openTelegram(context) }) {
                    Text(stringResource(R.string.bd_open), style = ConcatType.label, color = ConcatColors.accent)
                }
                if (!confirmSignOut) {
                    BdRow(ConcatIcons.Lock, stringResource(R.string.bd_licSignOut), stringResource(R.string.bd_licSignOutNote), tint = ConcatColors.warn,
                        onClick = { confirmSignOut = true })
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        BdPillButton(stringResource(R.string.phoneSettings_keep), ConcatIcons.Close, primary = false, Modifier.weight(1f)) { confirmSignOut = false }
                        BdPillButton(stringResource(R.string.bd_licSignOut), ConcatIcons.Lock, primary = true, Modifier.weight(1f)) {
                            confirmSignOut = false
                            manager.signOut()
                            onBack()
                        }
                    }
                }
            }
        }
    }
}
