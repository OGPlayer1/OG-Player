package com.teja.ogplayer.ui.screens.settings

import android.content.Intent
import android.graphics.Typeface
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.zIndex
import com.teja.ogplayer.data.audio.DspEngine
import com.teja.ogplayer.data.music.LyricsLoader
import com.teja.ogplayer.data.music.MusicPlayerManager
import com.teja.ogplayer.data.music.SongMetadataLoader
import com.teja.ogplayer.data.settings.AppSettings
import com.teja.ogplayer.ui.components.OGBottomNavItem
import com.teja.ogplayer.ui.components.OGBottomPlayer
import com.teja.ogplayer.ui.components.PlayerNav
import com.teja.ogplayer.ui.components.neoShadow
import com.teja.ogplayer.ui.theme.HeadingFont
import com.teja.ogplayer.ui.theme.OGColors
import com.teja.ogplayer.ui.theme.SongFont
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import com.teja.ogplayer.data.update.UpdateManager

import androidx.compose.foundation.Canvas
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke

private val Red = Color(0xFFFF0000)

private data class Sizes(val art: Long, val lib: Long, val lyrics: Long, val fonts: Long, val temp: Long)

private fun dirSize(f: File): Long =
    if (!f.exists()) 0L else if (f.isFile) f.length() else f.listFiles()?.sumOf { dirSize(it) } ?: 0L

private fun fmt(b: Long) = if (b < 1024 * 1024) "${b / 1024} KB" else "%.1f MB".format(b / 1048576.0)

private val changelog = listOf(
    "1.0" to "Library, Albums, Artists, Folders, Search, Now Playing (CD + katana seek), Lyrics, " +
            "Equalizer (10-band, Tone, Reverb, Limiter), Settings, Light theme"
)

@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
    musicPlayerManager: MusicPlayerManager,
    onHomeClick: () -> Unit = {}
) {
    val ctx = LocalContext.current
    val app = ctx.applicationContext
    val scope = rememberCoroutineScope()

    var sizes by remember { mutableStateOf<Sizes?>(null) }
    var fontRole by remember { mutableStateOf<Int?>(null) }
    var confirmReset by remember { mutableStateOf(false) }
    var checking by remember { mutableStateOf(false) }

    fun refresh() {
        scope.launch {
            sizes = withContext(Dispatchers.IO) {
                Sizes(
                    dirSize(File(app.filesDir, "artwork_cache")),
                    dirSize(File(app.filesDir, "songs_cache.json")),
                    dirSize(File(app.filesDir, "lyrics")),
                    dirSize(File(app.filesDir, "fonts")),
                    dirSize(app.cacheDir)
                )
            }
        }
    }
    LaunchedEffect(Unit) { refresh() }

    fun changed() {
        AppSettings.save()
        musicPlayerManager.applyPlaybackSettings()
    }

    val lrcPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val song = musicPlayerManager.currentSong.value
        if (uri == null) return@rememberLauncherForActivityResult
        if (song == null) {
            Toast.makeText(ctx, "Play a song first", Toast.LENGTH_SHORT).show()
            return@rememberLauncherForActivityResult
        }
        scope.launch(Dispatchers.IO) {
            val ok = runCatching {
                val dir = File(app.filesDir, "lyrics").apply { mkdirs() }
                app.contentResolver.openInputStream(uri)?.use { i ->
                    File(dir, "${song.id}.lrc").outputStream().use { o -> i.copyTo(o) }
                }
                LyricsLoader.invalidate(song.id)
            }.isSuccess
            withContext(Dispatchers.Main) {
                AppSettings.lyricsVersion++
                Toast.makeText(ctx, if (ok) "Lyrics added" else "Import failed", Toast.LENGTH_SHORT).show()
                refresh()
            }
        }
    }

    val fontPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch(Dispatchers.IO) {
            val name = "font_${System.currentTimeMillis()}.ttf"
            val label = app.contentResolver.query(uri, null, null, null, null)?.use { c ->
                val i = c.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                if (c.moveToFirst() && i >= 0) c.getString(i)?.substringBeforeLast('.') else null
            } ?: "Custom font"
            val f = File(File(app.filesDir, "fonts").apply { mkdirs() }, name)
            val ok = runCatching {
                app.contentResolver.openInputStream(uri)?.use { i -> f.outputStream().use { o -> i.copyTo(o) } }
                val typeface = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    Typeface.Builder(f).build()
                } else {
                    Typeface.createFromFile(f.absolutePath)
                }
            }.isSuccess
            withContext(Dispatchers.Main) {
                if (ok) {
                    AppSettings.rememberFontLabel(name, label)
                    fontRole?.let { role ->
                        when (role) {
                            0 -> AppSettings.fontSong = "file:$name"
                            1 -> AppSettings.fontHeading = "file:$name"
                            else -> AppSettings.fontPlayer = "file:$name"
                        }
                        AppSettings.applyFonts(app); AppSettings.save()
                    }
                } else {
                    f.delete()
                    Toast.makeText(ctx, "Invalid font file", Toast.LENGTH_SHORT).show()
                }
                fontRole = null
                refresh()
            }
        }
    }

    Box(modifier.fillMaxSize().background(OGColors.background)) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp).padding(top = 18.dp, bottom = 230.dp)
        ) {
            Text("Settings", fontFamily = HeadingFont, fontSize = 26.sp, color = Red)

            // Appearance settings
            Section("Appearance")
            Card {
                Label("Theme")
                Chips(listOf("Dark", "Light", "System"), AppSettings.themeMode) {
                    AppSettings.themeMode = it; AppSettings.save()
                }
                Spacer(Modifier.height(14.dp))
                ValueRow("Song / body font", fontName(ctx, AppSettings.fontSong)) { fontRole = 0 }
                ValueRow("Heading font", fontName(ctx, AppSettings.fontHeading)) { fontRole = 1 }
                ValueRow("Logo / player font", fontName(ctx, AppSettings.fontPlayer)) { fontRole = 2 }
            }

            // Playback settings
            Section("Playback")
            Card {
                Toggle("Pause for calls & other apps", "Pause during calls and resume when the call ends",
                    AppSettings.pauseOnInterruption) { AppSettings.pauseOnInterruption = it; changed() }
                Toggle("Resume after interruption", "Automatically resume playback after a temporary interruption",
                    AppSettings.resumeAfterInterruption) { AppSettings.resumeAfterInterruption = it; changed() }
                Label("On notification sounds")
                Chips(listOf("Lower volume", "Pause", "Ignore"), AppSettings.duckMode) {
                    AppSettings.duckMode = it; changed()
                }
                Spacer(Modifier.height(8.dp))
                Toggle("Pause when headphones unplugged", "Pause playback when earphones or IEMs are unplugged",
                    AppSettings.pauseOnUnplug) { AppSettings.pauseOnUnplug = it; changed() }
                Toggle("Headset buttons & media controls", "Play/pause, next, previous buttons",
                    AppSettings.mediaControls) { AppSettings.mediaControls = it; changed() }

            }

            // Audio settings
            Section("Audio")
            Card {
                ValueRow("Equalizer", "Open") { PlayerNav.openEqualizer() }
                ValueRow("Reset all audio effects", "Reset") { confirmReset = true }
                Toggle("Bit-perfect mode", "DSP bypass. EQ/Tone/Limiter off",
                    AppSettings.bitPerfect) { AppSettings.bitPerfect = it; changed() }

            }

            // Lyrics settings
            Section("Lyrics")
            Card {
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Sync offset", fontFamily = SongFont, fontSize = 15.sp, color = OGColors.primaryText)
                        Text("A positive offset makes lyrics appear earlier.", fontFamily = HeadingFont, fontSize = 11.sp,
                            color = OGColors.secondaryText)
                    }
                    Step("-") { AppSettings.lyricsOffsetMs -= 250; changed() }
                    Text("%+.2fs".format(AppSettings.lyricsOffsetMs / 1000f), fontFamily = HeadingFont,
                        fontSize = 13.sp, color = Red, modifier = Modifier.padding(horizontal = 10.dp))
                    Step("+") { AppSettings.lyricsOffsetMs += 250; changed() }
                }
                ValueRow("Add lyrics (.lrc) for current song", "Import") { lrcPicker.launch(arrayOf("*/*")) }
                ValueRow("Remove custom lyrics (current song)", "Remove") {
                    musicPlayerManager.currentSong.value?.let {
                        File(app.filesDir, "lyrics/${it.id}.lrc").delete()
                        LyricsLoader.invalidate(it.id)
                        AppSettings.lyricsVersion++
                        refresh()
                    }
                }
            }

            // Battery settings
            Section("Battery")
            Card {
                Toggle("Low power visuals", "Disables the spectrum visualizer and reduces UI updates.",
                    AppSettings.lowPower) { AppSettings.lowPower = it; changed() }
                ValueRow("Battery optimisation", "Open") {
                    ctx.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }
            }

            // Storage management
            Section("Storage")
            Card {
                val s = sizes
                InfoRow("Artwork cache", s?.let { fmt(it.art) } ?: "...")
                InfoRow("Library cache", s?.let { fmt(it.lib) } ?: "...")
                InfoRow("Custom lyrics", s?.let { fmt(it.lyrics) } ?: "...")
                InfoRow("Imported fonts", s?.let { fmt(it.fonts) } ?: "...")
                InfoRow("Temporary cache", s?.let { fmt(it.temp) } ?: "...")
                Spacer(Modifier.height(10.dp))
                Label("Artwork cache limit")
                val opts = listOf(50, 100, 200, 300)
                Chips(opts.map { "$it MB" }, opts.indexOf(AppSettings.cacheLimitMb).coerceAtLeast(0)) {
                    AppSettings.cacheLimitMb = opts[it]; AppSettings.save()
                    scope.launch(Dispatchers.IO) {
                        SongMetadataLoader.trimNow(app)
                        withContext(Dispatchers.Main) { refresh() }
                    }
                }
                Spacer(Modifier.height(8.dp))
                ValueRow("Clear artwork cache", "Clear") {
                    scope.launch(Dispatchers.IO) {
                        SongMetadataLoader.clearAll(app)
                        withContext(Dispatchers.Main) {
                            Toast.makeText(ctx, "Artwork cache cleared", Toast.LENGTH_SHORT).show(); refresh()
                        }
                    }
                }
                ValueRow("Clear temporary cache", "Clear") {
                    scope.launch(Dispatchers.IO) {
                        app.cacheDir.deleteRecursively()
                        withContext(Dispatchers.Main) { refresh() }
                    }
                }

            }

            Section("Updates")
            Card {
                InfoRow("Current version", "v${UpdateManager.currentVersion(ctx)}")
                UpdateManager.available?.let { InfoRow("Latest version", "v${it.version}") }
                Label("Auto download")
                Chips(listOf("Off", "Wi-Fi", "Wi-Fi + data"), AppSettings.updateMode) {
                    AppSettings.updateMode = it; AppSettings.save()
                }
                Spacer(Modifier.height(8.dp))
                ValueRow("Check for updates", if (checking) "Checking..." else "Check") {
                    if (!checking) scope.launch {
                        checking = true
                        val r = UpdateManager.check(app, manual = true)
                        checking = false
                        if (r == 0) Toast.makeText(ctx, "You're up to date", Toast.LENGTH_SHORT).show()
                        if (r == -1) {
                            Toast.makeText(ctx, "Unable to check for updates. Try again later.", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
                UpdateManager.readyFile?.let { f ->
                    ValueRow("Install downloaded update", "Install") { UpdateManager.install(ctx, f) }
                }

            }

            // App information and changelog
            Section("About")
            Card {
                val ver = remember {
                    runCatching { app.packageManager.getPackageInfo(app.packageName, 0).versionName }
                        .getOrNull() ?: "-"
                }
                InfoRow("OG Player", "v$ver")
                Spacer(Modifier.height(8.dp))
                Label("Changelog")
                changelog.forEach { (v, text) ->
                    Text("v$v", fontFamily = HeadingFont, fontSize = 13.sp, color = Red)
                    Text(text, fontFamily = SongFont, fontSize = 12.sp, color = OGColors.secondaryText)
                }
                Spacer(Modifier.height(10.dp))

                Label("Fonts")

                Text(
                    "Teko, Chakra Petch, Outfit: SIL Open Font License 1.1 (Google Fonts)",
                    fontFamily = SongFont,
                    fontSize = 12.sp,
                    color = OGColors.secondaryText
                )

                Spacer(Modifier.height(14.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Developed by ",
                        fontFamily = SongFont,
                        fontSize = 13.sp,
                        color = OGColors.secondaryText
                    )

                    Text(
                        text = "OG",
                        fontFamily = HeadingFont,
                        fontSize = 15.sp,
                        color = Red
                    )
                }

                FeelEveryBeat()

                Text(
                    "© ${java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)} OG Player. All rights reserved.",
                    fontFamily = SongFont,
                    fontSize = 11.sp,
                    color = OGColors.secondaryText,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }

        OGBottomPlayer(
            modifier = Modifier.align(Alignment.BottomCenter).zIndex(5f),
            selectedItem = OGBottomNavItem.Settings,
            musicPlayerManager = musicPlayerManager,
            onHomeClick = onHomeClick,
            onSettingsClick = {}
        )
    }

    // Font selection dialog
    fontRole?.let { role ->
        val files = remember(role) {
            File(app.filesDir, "fonts").listFiles()?.map { it.name }.orEmpty()
        }
        val options = listOf("Default" to "", "Sans" to "sans", "Serif" to "serif",
            "Mono" to "mono", "Cursive" to "cursive") + files.map { "${AppSettings.fontLabel(ctx, it)}" to "file:$it" }
        Dialog(onDismissRequest = { fontRole = null }) {
            Column(
                Modifier.background(OGColors.background, RoundedCornerShape(24.dp))
                    .border(1.dp, OGColors.border, RoundedCornerShape(24.dp)).padding(20.dp)
            ) {
                Text("Choose font", fontFamily = HeadingFont, fontSize = 20.sp, color = Red)
                Spacer(Modifier.height(10.dp))
                Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                    options.forEach { (label, spec) ->
                        val isFile = spec.startsWith("file:")
                        Row(
                            Modifier.fillMaxWidth().clickable {
                                when (role) {
                                    0 -> AppSettings.fontSong = spec
                                    1 -> AppSettings.fontHeading = spec
                                    else -> AppSettings.fontPlayer = spec
                                }
                                AppSettings.applyFonts(app); AppSettings.save(); fontRole = null
                            }.padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(label, fontFamily = SongFont, fontSize = 15.sp, color = OGColors.primaryText,
                                modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (isFile) {
                                Text("✕", fontSize = 18.sp, color = Red,
                                    modifier = Modifier.clickable {
                                        AppSettings.deleteFont(app, spec.removePrefix("file:"))
                                        fontRole = null
                                        refresh()
                                    }.padding(8.dp))
                            }
                        }
                    }
                }
                Text(
                    "Import font file (.ttf / .otf)", fontFamily = HeadingFont, fontSize = 14.sp, color = Red,
                    modifier = Modifier.clickable { fontPicker.launch(arrayOf("*/*")) }.padding(vertical = 12.dp)
                )
            }
        }
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            containerColor = OGColors.background,
            title = { Text("Reset audio effects", fontFamily = HeadingFont, color = Red) },
            text = { Text("EQ, Tone, Reverb, and Limiter will be reset to their default settings. Presets will remain unchanged.",
                fontFamily = SongFont, color = OGColors.secondaryText) },
            confirmButton = {
                Text("Reset", fontFamily = HeadingFont, color = Red,
                    modifier = Modifier.clickable { DspEngine.restoreDefaults(); confirmReset = false }.padding(10.dp))
            },
            dismissButton = {
                Text("Cancel", fontFamily = HeadingFont, color = OGColors.secondaryText,
                    modifier = Modifier.clickable { confirmReset = false }.padding(10.dp))
            }
        )
    }
}


@Composable
fun FeelEveryBeat() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(42.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val red = Color(0xFFFF3030)
            val muted = OGColors.secondaryText
            val cy = size.height / 2

            // Left IEM cable
            val leftCable = Path().apply {
                moveTo(12.dp.toPx(), cy - 5.dp.toPx())
                cubicTo(
                    20.dp.toPx(), cy - 20.dp.toPx(),
                    27.dp.toPx(), cy + 17.dp.toPx(),
                    43.dp.toPx(), cy + 4.dp.toPx()
                )
            }

            // Right IEM cable
            val rightCable = Path().apply {
                moveTo(size.width - 12.dp.toPx(), cy - 5.dp.toPx())
                cubicTo(
                    size.width - 20.dp.toPx(), cy - 20.dp.toPx(),
                    size.width - 27.dp.toPx(), cy + 17.dp.toPx(),
                    size.width - 43.dp.toPx(), cy + 4.dp.toPx()
                )
            }

            drawPath(
                leftCable,
                muted.copy(alpha = 0.8f),
                style = Stroke(1.5.dp.toPx(), cap = StrokeCap.Round)
            )

            drawPath(
                rightCable,
                muted.copy(alpha = 0.8f),
                style = Stroke(1.5.dp.toPx(), cap = StrokeCap.Round)
            )

            // IEM earpieces
            listOf(
                Offset(11.dp.toPx(), cy - 5.dp.toPx()),
                Offset(size.width - 11.dp.toPx(), cy - 5.dp.toPx())
            ).forEach { point ->
                drawCircle(
                    color = red,
                    radius = 4.dp.toPx(),
                    center = point
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.8f),
                    radius = 1.3.dp.toPx(),
                    center = point
                )
            }
        }

        Text(
            text = "FEEL EVERY BEAT",
            fontFamily = HeadingFont,
            fontSize = 13.sp,
            letterSpacing = 2.sp,
            fontWeight = FontWeight.Bold,
            color = Red
        )
    }
}


private fun fontName(ctx: android.content.Context, spec: String) = when {
    spec.isBlank() -> "Default"
    spec.startsWith("file:") -> AppSettings.fontLabel(ctx, spec.removePrefix("file:"))
    else -> spec.replaceFirstChar { it.uppercase() }
}

// Reusable settings UI components

@Composable
private fun Section(title: String) {
    Text(title, fontFamily = HeadingFont, fontSize = 16.sp, color = Red,
        modifier = Modifier.padding(top = 24.dp, bottom = 10.dp))
}

@Composable
private fun Card(content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxWidth()
            .neoShadow(OGColors.shadowDark, OGColors.shadowLight, 4.dp, 12.dp, 18.dp)
            .background(OGColors.background, RoundedCornerShape(18.dp))
            .padding(16.dp)
    ) { content() }
}

@Composable
private fun Label(text: String) {
    Text(text, fontFamily = SongFont, fontSize = 14.sp, color = OGColors.primaryText,
        modifier = Modifier.padding(vertical = 6.dp))
}

@Composable
private fun Hint(text: String) {
    Text(text, fontFamily = HeadingFont, fontSize = 11.sp, color = OGColors.secondaryText,
        modifier = Modifier.padding(top = 6.dp))
}

@Composable
private fun Toggle(title: String, sub: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, fontFamily = SongFont, fontSize = 15.sp, color = OGColors.primaryText)
            Text(sub, fontFamily = HeadingFont, fontSize = 11.sp, color = OGColors.secondaryText)
        }
        Switch(
            checked = checked, onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White, checkedTrackColor = Red,
                uncheckedThumbColor = OGColors.secondaryText, uncheckedTrackColor = OGColors.deep,
                uncheckedBorderColor = OGColors.border
            )
        )
    }
}

@Composable
private fun ValueRow(title: String, value: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Text(title, fontFamily = SongFont, fontSize = 15.sp, color = OGColors.primaryText,
            modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(value, fontFamily = HeadingFont, fontSize = 13.sp, color = Red)
    }
}

@Composable
private fun InfoRow(title: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
        Text(title, fontFamily = SongFont, fontSize = 14.sp, color = OGColors.primaryText,
            modifier = Modifier.weight(1f))
        Text(value, fontFamily = HeadingFont, fontSize = 13.sp, color = Red)
    }
}

@Composable
private fun Chips(options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        options.forEachIndexed { i, text ->
            val on = i == selected
            Box(
                Modifier.weight(1f).height(38.dp)
                    .neoShadow(OGColors.shadowDark, OGColors.shadowLight, 3.dp, 8.dp, 19.dp)
                    .background(OGColors.background, RoundedCornerShape(19.dp))
                    .border(if (on) 1.5.dp else 0.dp, if (on) Red else Color.Transparent, RoundedCornerShape(19.dp))
                    .clip(RoundedCornerShape(19.dp))
                    .clickable { onSelect(i) },
                contentAlignment = Alignment.Center
            ) {
                Text(text, fontFamily = SongFont, fontSize = 12.sp,
                    color = if (on) Red else OGColors.primaryText, maxLines = 1)
            }
        }
    }
}

@Composable
private fun Step(text: String, onClick: () -> Unit) {
    Box(
        Modifier.width(38.dp).height(34.dp)
            .neoShadow(OGColors.shadowDark, OGColors.shadowLight, 3.dp, 8.dp, 17.dp)
            .background(OGColors.background, RoundedCornerShape(17.dp))
            .clip(RoundedCornerShape(17.dp)).clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) { Text(text, fontFamily = HeadingFont, fontSize = 16.sp, color = Red) }
}