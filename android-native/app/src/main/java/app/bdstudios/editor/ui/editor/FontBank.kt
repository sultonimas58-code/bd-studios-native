package app.bdstudios.editor.ui.editor

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.bdstudios.editor.R
import app.bdstudios.editor.ui.components.PanelLabel
import app.bdstudios.editor.ui.components.ConcatIcon
import app.bdstudios.editor.ui.icons.ConcatIcons
import app.bdstudios.editor.ui.theme.ConcatColors
import app.bdstudios.editor.ui.theme.ConcatType
import app.bdstudios.editor.ui.theme.Radii
import app.bdstudios.editor.ui.theme.Spacing
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** A bank face: the family titles name, and the file in bd-studios-fonts/files with its SHA-256. */
data class BankFont(val family: String, val file: String, val sha256: String)

/**
 * The font library behind every title, caption and watermark. The app carries
 * five faces for new titles ([FIVE_DEFAULT]) and the engine ships display faces
 * ([BUNDLED]); everything else comes from BD Studios' GitHub font bank
 * (github.com/sultonimas58-code/bd-studios-fonts) the first time it is picked,
 * and lives in the engine's own font folder afterwards - offline from then on.
 */
object FontBank {
    val FIVE_DEFAULT = listOf("Inter", "Montserrat", "Bebas Neue", "Pacifico", "Anton")

    val BUNDLED = listOf(
        "Archivo Black", "Space Grotesk", "DM Serif Display", "Abril Fatface", "Bangers", "Permanent Marker",
        "Lobster", "Staatliches", "Black Ops One", "Caveat Brush", "Shadows Into Light Two", "Londrina Solid",
        "Rubik Scribble", "Frijole", "Emilys Candy", "Hammersmith One", "Germania One", "Kosugi Maru", "Secular One",
        "Zen Tokyo Zoo", "Mystery Quest", "Atomic Age", "Bungee Hairline", "Pixelify Sans", "Google Sans Code",
    )

    val BANK: List<BankFont> = listOf(
        BankFont("Alfa Slab One", "AlfaSlabOne-Regular.ttf", "28664afa698a3393bd5a29eec750230a0645c5301d62200e5f2d3a027fb2299d"),
        BankFont("Antonio", "Antonio-wght.ttf", "9e95a2258ecdf3e45c72c5bbea1c4cd350e8f7bebc87c9dba53b29b1890b8903"),
        BankFont("Barlow", "Barlow-Regular.ttf", "95aa02c7c43096e0dd44d787ba6216864a67157e402adab59b35572e0c1577ea"),
        BankFont("Bungee", "Bungee-Regular.ttf", "c4f5361ce120af3e6b9156d0bf379fa19cda2ea0cd18ac01fd99596c6bf66e3f"),
        BankFont("Bungee Inline", "BungeeInline-Regular.ttf", "5a07361627376971fa195e8500ec0fc5e0daf7df2f94ba8eb30d1b10ed7e0375"),
        BankFont("Caveat", "Caveat-wght.ttf", "0bdb6b660482d31531b3945849fba5916b3ef8695da7024a9e6b9ee3c4157988"),
        BankFont("Cinzel", "Cinzel-wght.ttf", "f4d83d34d1f6c741193e4acf4b3dff9531e5a67b6aa65228d00a7db72a4e0f34"),
        BankFont("Comfortaa", "Comfortaa-wght.ttf", "0fc3f45dc48b614db9c39181502544b37217ecbf8bee2fb35886992bc96c5bd3"),
        BankFont("Dancing Script", "DancingScript-wght.ttf", "21808625578fe8d8cd10cb684be546dca077b27cd03a53a2f1ec11dc743c924c"),
        BankFont("Fira Sans", "FiraSans-Regular.ttf", "c29556a2719bf613ef3d5e070e40d903a8965d9c081beca1375dc1e6e0f93c23"),
        BankFont("Fredoka", "Fredoka-wdth,wght.ttf", "2ba02e68b152868aef9ba28e24b3648c7d457fe6f25c761f2c2c53fb61a73fc8"),
        BankFont("Great Vibes", "GreatVibes-Regular.ttf", "8d509802186f1b51572531ecf313e8098f9a5bfdfaca93f0c9b34467f9982d15"),
        BankFont("Josefin Sans", "JosefinSans-wght.ttf", "9255abdb5f393bc51e101abbd07a716a977fd3e15472b1b84b260f426a342bfd"),
        BankFont("Kanit", "Kanit-Regular.ttf", "27170c049660b2f962d3ed28441fd20f4c743503ca031fec9c2b4542d6c52736"),
        BankFont("Kaushan Script", "KaushanScript-Regular.ttf", "6d8d379d9bba98178bee476d68114c8f83812c18005ecccf679e70f60e03d8f6"),
        BankFont("Lora", "Lora-wght.ttf", "822a6621ccbe8d97d20ac88c1c41f5615c9c2c202eaa75f272cd452aac6475a7"),
        BankFont("Merriweather", "Merriweather-opsz,wdth,wght.ttf", "d0ed0e359e396af7ad05e73dffd11a3a4c326ea0d0283c56bd9361cb2cc86a96"),
        BankFont("Monoton", "Monoton-Regular.ttf", "951c4cea65ffede784a7c9672feec5d329a7e1e12216c42d53ecf36c90d04dea"),
        BankFont("Nunito", "Nunito-wght.ttf", "bb55a5ca5c2042335b3991af27c4d0705d0ef41cac6164ac737fd8f2a1e85207"),
        BankFont("Orbitron", "Orbitron-wght.ttf", "f42db2dd16e642258e35782916eceb1dcdbea06fb958d77ad71dc5963587e8fd"),
        BankFont("Oswald", "Oswald-wght.ttf", "5b38c246e255a12f5712d640d56bcced0472466fc68983d2d0410ec0457c2817"),
        BankFont("Patrick Hand", "PatrickHand-Regular.ttf", "0f173b3e6cb6d1af25babf7f0057c5ac4ee11f9992b0469bb817e967ef4ad0fc"),
        BankFont("Paytone One", "PaytoneOne-Regular.ttf", "1c07073b0b578199b54c7866d55e2b631d285e8aa4bb4fbc08809d980cd49b14"),
        BankFont("Playfair Display", "PlayfairDisplay-wght.ttf", "c40f2293766a503bc70cce9e512ef844a4ccb7cbcde792fe2ea31d191917d8d6"),
        BankFont("Poppins", "Poppins-Regular.ttf", "7e65201e9b79159e2300267cc885e16c8dcef2424cdfa09a29bfb0980a94a7ba"),
        BankFont("Press Start 2P", "PressStart2P-Regular.ttf", "034c77f1f05ec89421e4a63f0e3a4ca1ecf852cc6d2bf611f126f275728e017d"),
        BankFont("Quicksand", "Quicksand-wght.ttf", "39c9b64223561f56aaff6062a6f04063c4fc86809ad6768722c06614d977e1cc"),
        BankFont("Raleway", "Raleway-wght.ttf", "8bbcc3eb8275c388f4bcd998832f8a4b943eadbaf6a595205312774b5951aefb"),
        BankFont("Righteous", "Righteous-Regular.ttf", "2ffb3fe5c27d7e6571210b800448c4e234e651b46c6b4426c1bb567e5341348a"),
        BankFont("Roboto", "Roboto-wdth,wght.ttf", "d7598e12c5dbef095ff8272cfc55da0250bd07fbdecbac8a530b9b277872a134"),
        BankFont("Russo One", "RussoOne-Regular.ttf", "bc0abcc660bd8b7ad3000ecb2898a27c58a29a50f7ec81652fa12e75148d09df"),
        BankFont("Shrikhand", "Shrikhand-Regular.ttf", "8ba32f6d6a96fb8dbc92fc1acfbc4d2123d5348063d89b2c3dd784e7afcb81af"),
        BankFont("Sigmar One", "SigmarOne-Regular.ttf", "0817eb698a5c4aac2c07bb84be1ead806494c489da468db23f5ffd9bcf3f0970"),
        BankFont("Squada One", "SquadaOne-Regular.ttf", "5b34a1633dbc48db3835d8a847bc475e6e0267121d3435854729ba4b407a05df"),
        BankFont("Teko", "Teko-wght.ttf", "d1321889f262bbbff632e7976349853399cd097b6f382d4b19790c915c13c1ae"),
        BankFont("Titan One", "TitanOne-Regular.ttf", "563ff6de179bbd44bcd7d2a6c448d6dc3bf935834237cf1250e506e65cd86ff1"),
        BankFont("VT323", "VT323-Regular.ttf", "cf4de751ada78ceac033dbe16a687742939995b77bc2a052ae17a4957958594d"),
    )

    private const val RAW = "https://raw.githubusercontent.com/sultonimas58-code/bd-studios-fonts/main/files/"

    enum class Phase { MISSING, DOWNLOADING, READY, FAILED }

    private val _phases = MutableStateFlow<Map<String, Phase>>(emptyMap())
    val phases: StateFlow<Map<String, Phase>> = _phases.asStateFlow()

    fun isBundled(family: String) = family in FIVE_DEFAULT || family in BUNDLED

    fun bank(family: String) = BANK.firstOrNull { it.family == family }

    /** Where the engine looks for fonts a person brought (concat-host's fonts_dir on Android). */
    fun folder(context: Context): File = File(context.filesDir, "app.bdstudios.editor/fonts").apply { mkdirs() }

    fun fileFor(context: Context, family: String): File? = bank(family)?.let { File(folder(context), it.file) }

    fun phase(context: Context, family: String): Phase = when {
        isBundled(family) -> Phase.READY
        fileFor(context, family)?.isFile == true -> Phase.READY
        else -> _phases.value[family] ?: Phase.MISSING
    }

    /**
     * Picks a face: bundled ones at once, bank ones from the phone or, when
     * missing, downloaded first. [done] runs with the family once the engine
     * has it registered for the project.
     */
    fun pick(context: Context, editor: EditorViewModel, family: String, scope: CoroutineScope, done: (String) -> Unit) {
        if (isBundled(family)) return done(family)
        val file = fileFor(context, family)
        if (file?.isFile == true) return editor.useFont(family, file) { done(family) }
        scope.launch { editor.downloadFont(context, family) { done(family) } }
    }

    /**
     * Fetches a bank face into the engine's folder, checked against the
     * bank's SHA-256 so a cut connection never leaves half a font behind.
     */
    suspend fun download(context: Context, font: BankFont): File? {
        val target = File(folder(context), font.file)
        if (target.isFile && target.length() > 0) return target
        _phases.update { it + (font.family to Phase.DOWNLOADING) }
        val got = withContext(Dispatchers.IO) {
            val part = File(target.parentFile, "${font.file}.part")
            try {
                val connection = (URL(RAW + font.file.replace(",", "%2C")).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 15_000
                    readTimeout = 60_000
                    instanceFollowRedirects = true
                }
                connection.connect()
                if (connection.responseCode != HttpURLConnection.HTTP_OK) throw IOException("HTTP ${connection.responseCode}")
                val digest = MessageDigest.getInstance("SHA-256")
                connection.inputStream.use { input ->
                    part.outputStream().use { out ->
                        val buffer = ByteArray(1 shl 16)
                        while (true) {
                            val read = input.read(buffer)
                            if (read < 0) break
                            digest.update(buffer, 0, read)
                            out.write(buffer, 0, read)
                        }
                    }
                }
                connection.disconnect()
                val hash = digest.digest().joinToString("") { "%02x".format(it) }
                if (hash != font.sha256) throw IOException("checksum")
                if (target.exists()) target.delete()
                if (!part.renameTo(target)) throw IOException("could not keep ${font.file}")
                target
            } catch (error: Exception) {
                part.delete()
                android.util.Log.w("BDStudios", "font ${font.family}: $error")
                null
            }
        }
        _phases.update { it + (font.family to if (got != null) Phase.READY else Phase.FAILED) }
        return got
    }
}

/** One face on the picker: its name, and how it gets here. */
@Composable
private fun FaceRow(family: String, label: String, phase: FontBank.Phase, picked: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.widthIn(min = 150.dp, max = 230.dp).clip(RoundedCornerShape(Radii.md))
            .background(if (picked) ConcatColors.accentSoft else ConcatColors.launchField)
            .border(if (picked) 1.5.dp else 1.dp, if (picked) ConcatColors.accent else ConcatColors.line, RoundedCornerShape(Radii.md))
            .clickable(enabled = phase != FontBank.Phase.DOWNLOADING, onClick = onClick)
            .padding(horizontal = Spacing.md, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(family, style = ConcatType.title.copy(fontSize = 15.sp), color = ConcatColors.fg, maxLines = 1,
            overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(6.dp))
        when (phase) {
            FontBank.Phase.READY -> if (picked) ConcatIcon(ConcatIcons.Check, size = 16.dp, tint = ConcatColors.accent) else Text(label, style = ConcatType.badge, color = ConcatColors.fgDim)
            FontBank.Phase.MISSING -> ConcatIcon(ConcatIcons.Download, size = 18.dp, tint = ConcatColors.accent)
            FontBank.Phase.DOWNLOADING -> CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = ConcatColors.accent)
            FontBank.Phase.FAILED -> ConcatIcon(ConcatIcons.Refresh, size = 18.dp, tint = ConcatColors.warn)
        }
    }
}

/**
 * Every face a title can be set in: the five default, the engine's display
 * faces, and the bank - a bank face shows a download arrow until it is on
 * the phone. "Default" (the engine's own face) is [onPick] with "".
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FontPicker(selected: String, editor: EditorViewModel, onPick: (String) -> Unit) {
    val context = LocalContext.current
    val phases by FontBank.phases.collectAsState()
    val scope = rememberCoroutineScope()
    val bundled = stringResource(R.string.bd_fontIncluded)
    val onPhone = stringResource(R.string.bd_fontOnPhone)

    fun phaseOf(family: String) = if (FontBank.isBundled(family)) FontBank.Phase.READY else phases[family] ?: FontBank.phase(context, family)
    fun pick(family: String) = FontBank.pick(context, editor, family, scope, onPick)

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        PanelLabel(stringResource(R.string.bd_fontDefault))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            FaceRow(stringResource(R.string.bd_fontEngine), bundled, FontBank.Phase.READY, selected.isEmpty()) { pick("") }
            for (family in FontBank.FIVE_DEFAULT) FaceRow(family, bundled, FontBank.Phase.READY, selected == family) { pick(family) }
        }
        PanelLabel(stringResource(R.string.bd_fontIncluded))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            for (family in FontBank.BUNDLED) FaceRow(family, bundled, FontBank.Phase.READY, selected == family) { pick(family) }
        }
        PanelLabel(stringResource(R.string.bd_fontBank))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            for (font in FontBank.BANK) FaceRow(font.family, onPhone, phaseOf(font.family), selected == font.family) { pick(font.family) }
        }
        Text(stringResource(R.string.bd_fontBankNote), style = ConcatType.badge, color = ConcatColors.fgDim)
    }
}
