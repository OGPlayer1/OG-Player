package com.teja.ogplayer.ui.screens.equalizer

import android.content.Intent
import android.media.AudioManager
import android.widget.Toast
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SurroundSound
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.zIndex
import com.teja.ogplayer.data.audio.DspEngine
import com.teja.ogplayer.data.audio.DspMath
import com.teja.ogplayer.data.audio.DspMeters
import com.teja.ogplayer.data.audio.DspParams
import com.teja.ogplayer.data.audio.EqPreset
import com.teja.ogplayer.data.music.MusicPlayerManager
import com.teja.ogplayer.ui.components.OGBottomNavItem
import com.teja.ogplayer.ui.components.OGBottomPlayer
import com.teja.ogplayer.ui.components.neoInset
import com.teja.ogplayer.ui.components.neoShadow
import com.teja.ogplayer.ui.screens.songs.MoreMenuItem
import com.teja.ogplayer.ui.screens.songs.NeomorphicIconButton
import com.teja.ogplayer.ui.theme.HeadingFont
import com.teja.ogplayer.ui.theme.SongFont
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.atan2
import com.teja.ogplayer.data.audio.DspSpectrum
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import com.teja.ogplayer.data.settings.AppSettings

private val OGBackground get() = com.teja.ogplayer.ui.theme.OGColors.background
private val OGShadowDark get() = com.teja.ogplayer.ui.theme.OGColors.shadowDark
private val OGShadowLight get() = com.teja.ogplayer.ui.theme.OGColors.shadowLight
private val OGRed = Color(0xFFFF0000)
private val PrimaryText get() = com.teja.ogplayer.ui.theme.OGColors.primaryText
private val SecondaryText get() = com.teja.ogplayer.ui.theme.OGColors.secondaryText

object EqUiState { var page by mutableIntStateOf(0) }

private fun edit(block: (DspParams) -> DspParams) {
    if (!DspEngine.params.locked) {
        DspEngine.update(block = block)
    }
}

@Composable
fun EqualizerScreen(
    modifier: Modifier = Modifier,
    musicPlayerManager: MusicPlayerManager,
    onHomeClick: () -> Unit = {}
) {
    val pager = rememberPagerState(initialPage = EqUiState.page) { 4 }
    val scope = rememberCoroutineScope()
    val tempo = DspEngine.params.tempo
    val playing by musicPlayerManager.isPlaying

    LaunchedEffect(pager.currentPage) { EqUiState.page = pager.currentPage }
    LaunchedEffect(tempo) { musicPlayerManager.setTempo(tempo) }

    Box(modifier = modifier.fillMaxSize().background(OGBackground)) {
        Column(modifier = Modifier.fillMaxSize().padding(bottom = 196.dp)) {
            TabBar(pager.currentPage) { i -> scope.launch { pager.animateScrollToPage(i) } }

            HorizontalPager(state = pager, modifier = Modifier.weight(1f)) { page ->
                when (page) {
                    0 -> EqPage(playing)
                    1 -> SoundPage()
                    2 -> ReverbPage()
                    else -> LimiterPage()
                }
            }
        }

        OGBottomPlayer(
            modifier = Modifier.align(Alignment.BottomCenter).zIndex(5f),
            selectedItem = OGBottomNavItem.Equalizer,
            musicPlayerManager = musicPlayerManager,
            onHomeClick = onHomeClick,
            onEqualizerClick = {}
        )
    }
}

@Composable
private fun TabBar(selected: Int, onSelect: (Int) -> Unit) {
    val icons = listOf(Icons.Default.Equalizer, Icons.Default.Tune, Icons.Default.SurroundSound, Icons.Default.Shield)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .height(54.dp)
            .neoShadow(OGShadowDark, OGShadowLight, 4.dp, 12.dp, 27.dp)
            .background(OGBackground, RoundedCornerShape(27.dp)),
        verticalAlignment = Alignment.CenterVertically
    ) {
        icons.forEachIndexed { i, icon ->
            Box(
                modifier = Modifier.weight(1f).fillMaxSize().clickable { onSelect(i) },
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = if (i == selected) OGRed else SecondaryText, modifier = Modifier.size(28.dp))
            }
        }
    }
}

// ───────────────── Shared widgets ─────────────────

@Composable
private fun PillButton(
    text: String,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(36.dp)
            .neoShadow(OGShadowDark, OGShadowLight, 3.dp, 8.dp, 18.dp)
            .background(OGBackground, RoundedCornerShape(18.dp))
            .border(if (selected) 1.5.dp else 0.dp, if (selected) OGRed else Color.Transparent, RoundedCornerShape(18.dp))
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text, fontFamily = SongFont, fontSize = 13.sp,
            color = if (selected) OGRed else PrimaryText, maxLines = 1, overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun KnobBody(
    value: Float,
    onChange: (Float) -> Unit,
    knobSize: Dp,
    enabled: Boolean,
    bipolar: Boolean
) {
    val cb = rememberUpdatedState(onChange)
    val cur = rememberUpdatedState(value)

    Box(
        modifier = Modifier
            .size(knobSize)
            .alpha(if (enabled) 1f else 0.45f)
            .drawBehind {
                val r = size.minDimension / 2f
                val o = 4.dp.toPx()
                val c = Offset(size.width / 2f, size.height / 2f)
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(OGShadowDark, Color.Transparent), c + Offset(o, o), r + 11.dp.toPx()
                    ),
                    radius = r + 11.dp.toPx(), center = c + Offset(o, o)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(OGShadowLight, Color.Transparent), c - Offset(o, o), r + 11.dp.toPx()
                    ),
                    radius = r + 11.dp.toPx(), center = c - Offset(o, o)
                )
            }
            .background(OGBackground, CircleShape)
            .pointerInput(enabled) {
                if (enabled) {
                    var last = 0f
                    var acc = 0f
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val pi = PI.toFloat()
                    detectDragGestures(
                        onDragStart = { o ->
                            last = atan2(o.y - cy, o.x - cx)
                            acc = cur.value
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            val a = atan2(change.position.y - cy, change.position.x - cx)
                            var d = a - last
                            if (d > pi) d -= 2f * pi else if (d < -pi) d += 2f * pi
                            last = a
                            acc = (acc + d / (1.5f * pi)).coerceIn(0f, 1f)
                            cb.value(acc)
                        }
                    )
                }
            }
    ) {
        Canvas(Modifier.fillMaxSize().padding(5.dp)) {
            val s = size.minDimension
            val stroke = 4.dp.toPx()
            val tl = Offset(stroke / 2, stroke / 2)
            val sz = Size(s - stroke, s - stroke)
            drawArc(com.teja.ogplayer.ui.theme.OGColors.border, 135f, 270f, false, tl, sz, style = Stroke(stroke, cap = StrokeCap.Round))
            val start = if (bipolar) 270f else 135f
            val sweep = if (bipolar) (value - 0.5f) * 270f else value * 270f
            if (abs(sweep) > 0.5f)
                drawArc(OGRed, start, sweep, false, tl, sz, style = Stroke(stroke, cap = StrokeCap.Round))
            val a = Math.toRadians((135f + value * 270f).toDouble())
            val c = s / 2f
            drawLine(
                PrimaryText,
                Offset(c + cos(a).toFloat() * c * 0.35f, c + sin(a).toFloat() * c * 0.35f),
                Offset(c + cos(a).toFloat() * c * 0.62f, c + sin(a).toFloat() * c * 0.62f),
                3.dp.toPx(), StrokeCap.Round
            )
        }
    }
}

@Composable
private fun NeoKnob(
    value: Float,
    onChange: (Float) -> Unit,
    label: String,
    valueText: String,
    modifier: Modifier = Modifier,
    knobSize: Dp = 88.dp,
    enabled: Boolean = true,
    bipolar: Boolean = false,
    labelBeside: Boolean = false
) {


    if (labelBeside) {
        Row(
            modifier = modifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
        ) {
            Column(
                modifier = Modifier.width(46.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    label,
                    fontFamily = SongFont,
                    fontSize = 11.sp,
                    color = PrimaryText,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Clip
                )
                Text(
                    valueText,
                    fontFamily = HeadingFont,
                    fontSize = 11.sp,
                    color = OGRed,
                    maxLines = 1
                )
            }

            KnobBody(
                value = value,
                onChange = onChange,
                knobSize = knobSize,
                enabled = enabled,
                bipolar = bipolar
            )
        }
    } else {
        Column(
            modifier = modifier,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            KnobBody(value, onChange, knobSize, enabled, bipolar)
            Spacer(Modifier.height(4.dp))
            Text(
                label,
                fontFamily = SongFont,
                fontSize = 12.sp,
                color = PrimaryText,
                textAlign = TextAlign.Center
            )
            Text(
                valueText,
                fontFamily = HeadingFont,
                fontSize = 11.sp,
                color = OGRed
            )
        }
    }


}

@Composable
private fun EqSlider(
    valueDb: Float,
    rangeDb: Float,
    enabled: Boolean,
    onChange: (Float) -> Unit,
    modifier: Modifier
) {
    val cb = rememberUpdatedState(onChange)
    val rng = rememberUpdatedState(rangeDb)

    fun toDb(y: Float, h: Float, pad: Float): Float {
        val f = ((h - pad - y) / (h - 2 * pad)).coerceIn(0f, 1f)
        var db = ((f * 2f - 1f) * rng.value * 2f).roundToInt() / 2f
        if (abs(db) < 0.5f) db = 0f
        return db
    }

    Canvas(
        modifier = modifier
            .alpha(if (enabled) 1f else 0.4f)
            .pointerInput(enabled) {
                if (enabled) detectTapGestures { cb.value(toDb(it.y, this.size.height.toFloat(), 22.dp.toPx())) }
            }
            .pointerInput(enabled) {
                if (enabled) detectVerticalDragGestures { c, _ ->
                    c.consume()
                    cb.value(toDb(c.position.y, this.size.height.toFloat(), 22.dp.toPx()))
                }
            }
    ) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val pad = 22.dp.toPx()
        val f = (valueDb / rangeDb + 1f) / 2f
        val ty = h - pad - f * (h - 2 * pad)

        drawLine(com.teja.ogplayer.ui.theme.OGColors.border, Offset(cx, 6.dp.toPx()), Offset(cx, h - 6.dp.toPx()), 2.dp.toPx())
        for (k in 0..4) {
            val y = pad + k * (h - 2 * pad) / 4f
            drawLine(Color(0xFF50545E), Offset(cx - 13.dp.toPx(), y), Offset(cx - 8.dp.toPx(), y), 1.5.dp.toPx())
            drawLine(Color(0xFF50545E), Offset(cx + 8.dp.toPx(), y), Offset(cx + 13.dp.toPx(), y), 1.5.dp.toPx())
        }
        drawLine(OGRed.copy(alpha = 0.25f), Offset(cx, h / 2f), Offset(cx, ty), 9.dp.toPx(), StrokeCap.Round)
        drawLine(OGRed, Offset(cx, h / 2f), Offset(cx, ty), 3.dp.toPx(), StrokeCap.Round)

        val tw = 26.dp.toPx()
        val th = 40.dp.toPx()
        val tlf = Offset(cx - tw / 2f, ty - th / 2f)
        drawRoundRect(OGShadowDark, tlf + Offset(2.dp.toPx(), 2.dp.toPx()), Size(tw, th), CornerRadius(9.dp.toPx()))
        drawRoundRect(OGBackground, tlf, Size(tw, th), CornerRadius(9.dp.toPx()))
        drawRoundRect(Color(0xFF4A4D55), tlf, Size(tw, th), CornerRadius(9.dp.toPx()), style = Stroke(1.5.dp.toPx()))
        drawLine(PrimaryText, Offset(cx - 6.dp.toPx(), ty), Offset(cx + 6.dp.toPx(), ty), 2.dp.toPx(), StrokeCap.Round)
    }
}

private data class Meter(val gr: Float, val peak: Float, val clip: Boolean)

@Composable
private fun rememberMeter(): State<Meter> = produceState(Meter(0f, -90f, false)) {
    while (true) {
        delay(60)
        value = Meter(
            DspMeters.grDb, DspMeters.peakDb,
            System.currentTimeMillis() - DspMeters.clipAtMs < 400
        )
    }
}

@Composable
private fun blinkAlpha(active: Boolean): Float {
    val t = rememberInfiniteTransition(label = "blink")
    val a by t.animateFloat(0.2f, 1f, infiniteRepeatable(tween(260), RepeatMode.Reverse), label = "a")
    return if (active) a else 0.2f
}

// ───────────────── Page 1: EQ ─────────────────

@Composable
private fun EqPage(playing: Boolean) {
    val p = DspEngine.params
    val context = LocalContext.current
    val meter by rememberMeter()
    val spec = rememberSpectrum(playing)
    val warn = p.limiterOn && (meter.gr > 0.2f || meter.clip)

    var showPresets by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    var dialog by remember { mutableStateOf<String?>(null) }

    val range = p.eqRangeDb
    val sliderEnabled = p.eqOn && !p.locked
    val labels = listOf("31", "62", "125", "250", "500", "1K", "2K", "4K", "8K", "16K")

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp)) {

        Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                EqSlider(p.preampDb, range, sliderEnabled, { v -> edit { it.copy(preampDb = v) } },
                    Modifier.weight(1f).fillMaxWidth())
                Text("Pre", fontFamily = SongFont, fontSize = 10.sp, color = PrimaryText)
                Text("%.1f".format(p.preampDb), fontFamily = HeadingFont, fontSize = 9.sp, color = OGRed)
            }
            p.bands.forEachIndexed { i, db ->
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    EqSlider(db, range, sliderEnabled, { v ->
                        edit { x -> x.copy(bands = x.bands.toMutableList().also { it[i] = v }) }
                    }, Modifier.weight(1f).fillMaxWidth())
                    Text(labels[i], fontFamily = SongFont, fontSize = 10.sp, color = PrimaryText)
                    Text("%.1f".format(db), fontFamily = HeadingFont, fontSize = 9.sp, color = OGRed)
                }
            }
        }

        Spacer(Modifier.height(6.dp))
        ResponseCurve(p, spec, Modifier.fillMaxWidth().height(96.dp))

        Text(
            text = listOfNotNull(if (p.eqOn) "EQ 10" else null, if (p.toneOn) "TON" else null, if (p.limiterOn) "LMT" else "NO LMT").joinToString(" · "),
            fontFamily = HeadingFont, fontSize = 10.sp, color = SecondaryText,
            modifier = Modifier.align(Alignment.CenterHorizontally).padding(vertical = 4.dp)
        )

        Row(verticalAlignment = Alignment.CenterVertically) {
            PillButton(if (!p.eqOn && p.toneOn) "Bass & Treble" else p.presetName, Modifier.weight(1f)) { showPresets = true }
            Spacer(Modifier.width(12.dp))
            Box {
                NeomorphicIconButton(Icons.Default.MoreVert, "Menu") { menu = true }
                DropdownMenu(
                    expanded = menu, onDismissRequest = { menu = false },
                    modifier = Modifier.background(Color.Transparent),
                    offset = DpOffset((-225).dp, 6.dp),
                    containerColor = Color.Transparent, tonalElevation = 0.dp, shadowElevation = 0.dp,
                    properties = PopupProperties(focusable = true)
                ) {
                    Column(Modifier.width(245.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        MoreMenuItem(Icons.Default.Tune, "Auto Save ${if (p.autoSave) "✓" else ""}") {
                            DspEngine.update { it.copy(autoSave = !it.autoSave) }; menu = false
                        }
                        MoreMenuItem(Icons.Default.Tune, "Lock ${if (p.locked) "✓" else ""}") {
                            DspEngine.update { it.copy(locked = !it.locked) }; menu = false
                        }
                        MoreMenuItem(Icons.Default.Tune, "Save / Assign") { menu = false; dialog = "save" }
                        MoreMenuItem(Icons.Default.Tune, "Rename") {
                            menu = false
                            if (DspEngine.userPresets.any { it.name == p.presetName }) dialog = "rename"
                            else Toast.makeText(context, "Save the preset first", Toast.LENGTH_SHORT).show()
                        }
                        MoreMenuItem(Icons.Default.Tune, "Share") {
                            menu = false
                            context.startActivity(
                                Intent.createChooser(
                                    Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, DspEngine.exportText())
                                    }, "Share preset"
                                )
                            )
                        }
                        MoreMenuItem(Icons.Default.Tune, "Import") { menu = false; dialog = "import" }

                        MoreMenuItem(Icons.Default.Tune, "Range ±${p.eqRangeDb.toInt()} dB") {
                            val next = if (p.eqRangeDb.toInt() == 24) 12f else 24f
                            DspEngine.update { s ->
                                s.copy(eqRangeDb = next, preampDb = s.preampDb.coerceIn(-next, next),
                                    bands = s.bands.map { it.coerceIn(-next, next) })
                            }
                        }

                        MoreMenuItem(Icons.Default.Tune, "Auto Headroom ${if (p.autoHeadroom) "✓" else ""}") {
                            DspEngine.update { it.copy(autoHeadroom = !it.autoHeadroom) }; menu = false
                        }
                        MoreMenuItem(Icons.Default.Tune, "Restore Defaults") {
                            menu = false
                            if (p.locked) Toast.makeText(context, "Unlock first", Toast.LENGTH_SHORT).show()
                            else dialog = "restore"
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(20.dp))

        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val knob = ((maxWidth - 72.dp) / 2 - 46.dp - 6.dp - 4.dp).coerceIn(56.dp, 88.dp)

            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.width(72.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PillButton("Equ", Modifier.fillMaxWidth(), selected = p.eqOn) {
                        DspEngine.update { it.copy(eqOn = !it.eqOn) }
                    }
                    PillButton("Tone", Modifier.fillMaxWidth(), selected = p.toneOn) {
                        DspEngine.update { it.copy(toneOn = !it.toneOn) }
                    }
                    Box(Modifier.fillMaxWidth()) {
                        PillButton("Limit", Modifier.fillMaxWidth(), selected = p.limiterOn) {
                            DspEngine.update { it.copy(limiterOn = !it.limiterOn) }
                        }
                        Box(
                            Modifier.align(Alignment.TopEnd).size(10.dp)
                                .alpha(blinkAlpha(warn)).background(OGRed, CircleShape)
                        )
                    }
                }

                NeoKnob(
                    value = p.bass, onChange = { v -> edit { it.copy(bass = v) } },
                    label = "Bass", valueText = "${(p.bass * 100).roundToInt()}%",
                    modifier = Modifier.weight(1f), knobSize = knob,
                    enabled = p.toneOn && !p.locked, labelBeside = true
                )
                NeoKnob(
                    value = p.treble, onChange = { v -> edit { it.copy(treble = v) } },
                    label = "Treble", valueText = "${(p.treble * 100).roundToInt()}%",
                    modifier = Modifier.weight(1f), knobSize = knob,
                    enabled = p.toneOn && !p.locked, labelBeside = true
                )
            }
        }
    }

    if (showPresets) {
        PresetDialog(p.presetName, DspEngine.userPresets,
            onPick = { DspEngine.applyPreset(it); showPresets = false },
            onDelete = { DspEngine.deletePreset(it.name) },
            onDismiss = { showPresets = false })
    }

    when (dialog) {
        "save" -> TextDialog("Save preset", "Preset name", "", "Save", { dialog = null }) {
            if (it.isNotBlank()) DspEngine.savePreset(it.trim()); dialog = null
        }
        "rename" -> TextDialog("Rename preset", "New name", p.presetName, "Rename", { dialog = null }) {
            if (it.isNotBlank()) DspEngine.renameCurrent(it.trim()); dialog = null
        }
        "import" -> TextDialog("Import preset", "Paste shared text", "", "Import", { dialog = null }) {
            val ok = DspEngine.importText(it)
            Toast.makeText(context, if (ok) "Preset imported" else "Invalid preset text", Toast.LENGTH_SHORT).show()
            dialog = null
        }

        "restore" -> ConfirmDialog(
            "Restore defaults",
            "EQ, Tone, Balance, Stereo, Reverb and Limiter settings reset to default values. Saved presets remains same.",
            "Restore",
            { dialog = null }
        ) {
            DspEngine.restoreDefaults()
            dialog = null
            Toast.makeText(context, "Defaults restored", Toast.LENGTH_SHORT).show()
        }
    }
}

private val ZERO_SPEC = FloatArray(DspSpectrum.BANDS)

@Composable
private fun rememberSpectrum(playing: Boolean): State<FloatArray> =
    produceState(ZERO_SPEC, playing) {
        val cur = FloatArray(DspSpectrum.BANDS)
        while (true) {
            delay(if (AppSettings.lowPower) 100 else 16)
            val live = playing && !AppSettings.lowPower && System.currentTimeMillis() - DspSpectrum.updatedMs < 250
            val src = if (live) DspSpectrum.bands else ZERO_SPEC
            val out = FloatArray(cur.size)
            for (i in cur.indices) {
                val t = src[i]
                cur[i] += (t - cur[i]) * (if (t > cur[i]) 0.45f else 0.12f)
                out[i] = cur[i]
            }
            value = out
        }
    }

@Composable
private fun ResponseCurve(p: DspParams, spec: State<FloatArray>, modifier: Modifier) {
    val fs = DspMeters.sampleRate.toDouble()
    val pts = remember(p.eqOn, p.bands, p.preampDb, fs) {
        val nyq = fs * 0.45
        val filters = if (p.eqOn) List(10) {
            if (DspMath.centers[it] < nyq)
                DspMath.peaking(fs, DspMath.centers[it], p.bands[it].toDouble(), DspMath.EQ_Q)
            else DspMath.peaking(fs, 1000.0, 0.0, 1.0)
        } else emptyList()
        FloatArray(96) { k ->
            val f = minOf(20.0 * 1000.0.pow(k / 95.0), fs * 0.499)
            if (!p.eqOn) 0f
            else (filters.sumOf { DspMath.magDb(it, fs, f) } + p.preampDb).toFloat()
        }
    }
    val range = p.eqRangeDb

    Canvas(modifier.neoInset(14.dp)) {
        val w = size.width
        val h = size.height

        // live spectrum (real output)
        val s = spec.value
        val bw = w / s.size
        val grad = Brush.linearGradient(
            colors = listOf(Color(0xFFD000F7), Color(0xFF24BAE3)),
            start = Offset(0f, h),
            end = Offset(w, 0f)
        )
        for (i in s.indices) {
            val bh = s[i] * h * 0.45f
            if (bh > 0.5f) drawRoundRect(
                brush = grad,
                topLeft = Offset(i * bw + bw * 0.2f, h / 2 - bh),
                size = Size(bw * 0.6f, bh * 2),
                cornerRadius = CornerRadius(bw * 0.3f),
                alpha = 0.9f
            )
        }


// Bass / Treble response curves
// Curve appear only when the corresponding control is increased.

        if (p.toneOn && p.bass > 0.001f) {
            val bassHeight = h * 0.85f * p.bass.coerceIn(0f, 1f)

            val bassPath = Path().apply {
                moveTo(0f, h)
                lineTo(0f, h - bassHeight)
                quadraticBezierTo(
                    w * 0.16f,
                    h - bassHeight,
                    w * 0.34f,
                    h
                )
                close()
            }

            drawPath(
                bassPath,
                OGRed.copy(alpha = 0.5f)
            )
        }

        if (p.toneOn && p.treble > 0.001f) {
            val trebleHeight = h * 0.85f * p.treble.coerceIn(0f, 1f)

            val treblePath = Path().apply {
                moveTo(w, h)
                lineTo(w, h - trebleHeight)
                quadraticBezierTo(
                    w * 0.84f,
                    h - trebleHeight,
                    w * 0.66f,
                    h
                )
                close()
            }

            drawPath(
                treblePath,
                OGRed.copy(alpha = 0.5f)
            )
        }


        // EQ response (green)
        drawLine(com.teja.ogplayer.ui.theme.OGColors.border, Offset(0f, h / 2), Offset(w, h / 2), 1.dp.toPx())
        val path = Path()
        pts.forEachIndexed { i, db ->
            val x = i / 95f * w
            val y = (h / 2 - (db / range) * (h / 2) * 0.9f).coerceIn(2f, h - 2f)
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, if (p.eqOn) Color(0xFF39E639) else com.teja.ogplayer.ui.theme.OGColors.border,
            style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
    }
}

// ───────────────── Page 2: Sound ─────────────────

@Composable
private fun SoundPage() {
    val p = DspEngine.params
    val context = LocalContext.current
    val audio = remember { context.getSystemService(AudioManager::class.java) }
    val maxVol = remember { audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }
    var vol by remember { mutableStateOf(audio.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVol) }
    var touched by remember { mutableStateOf(0L) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(600)
            if (System.currentTimeMillis() - touched > 900) {
                vol = audio.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVol
            }
        }
    }

    val en = !p.locked
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.SpaceEvenly,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            NeoKnob((p.balance + 1f) / 2f, { v -> edit { it.copy(balance = (v * 2f - 1f).let { b -> if (abs(b) < 0.03f) 0f else b }) } },
                "Balance", "%.2f".format(p.balance), knobSize = 116.dp, enabled = en, bipolar = true)
            NeoKnob(p.stereo, { v -> edit { it.copy(stereo = v) } },
                "Stereo Expand", "${(p.stereo * 100).roundToInt()}%", knobSize = 116.dp, enabled = en)
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            NeoKnob((p.tempo - 0.5f) / 1.5f, { v -> edit { it.copy(tempo = ((0.5f + v * 1.5f) * 20).roundToInt() / 20f) } },
                "Tempo", "%.2fx".format(p.tempo), knobSize = 116.dp, enabled = en)
            Spacer(Modifier.width(16.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PillButton("+") { edit { it.copy(tempo = (it.tempo + 0.05f).coerceAtMost(2f)) } }
                PillButton("-") { edit { it.copy(tempo = (it.tempo - 0.05f).coerceAtLeast(0.5f)) } }
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            PillButton("Mono", selected = p.mono) { edit { it.copy(mono = !it.mono) } }
            PillButton("Loudness", selected = p.loudness) { edit { it.copy(loudness = !it.loudness) } }
            PillButton("Reset") { edit { it.copy(balance = 0f, stereo = 0f, mono = false, tempo = 1f, boostDb = 0f, loudness = false) } }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            NeoKnob(vol, { v ->
                vol = v
                touched = System.currentTimeMillis()
                audio.setStreamVolume(AudioManager.STREAM_MUSIC, (v * maxVol).roundToInt(), 0)
            }, "Volume", "${(vol * 100).roundToInt()}%", knobSize = 112.dp)
            NeoKnob(p.boostDb / 15f, { v -> edit { it.copy(boostDb = (v * 15f * 2).roundToInt() / 2f) } },
                "Volume Boost", "+%.1f dB".format(p.boostDb), knobSize = 112.dp, enabled = en)

            if (p.loudness) {
                NeoKnob(
                    p.loudAmt, { v -> edit { it.copy(loudAmt = v) } },
                    "Loudness Amount", "${(p.loudAmt * 100).roundToInt()}%",
                    knobSize = 96.dp, enabled = en
                )
            }
        }
    }
}

// ───────────────── Page 3: Reverb ─────────────────

@Composable
private fun ReverbPage() {
    val p = DspEngine.params
    val en = p.reverbOn && !p.locked
    var presetMenu by remember { mutableStateOf(false) }

    fun pct(v: Float) = "${(v * 100).roundToInt()}%"

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.SpaceEvenly
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            NeoKnob(p.rvDamp, { v -> edit { it.copy(rvDamp = v) } }, "Damp", pct(p.rvDamp), knobSize = 100.dp, enabled = en)
            NeoKnob(p.rvFilter, { v -> edit { it.copy(rvFilter = v) } }, "Filter", pct(p.rvFilter), knobSize = 100.dp, enabled = en)
            NeoKnob(p.rvFade, { v -> edit { it.copy(rvFade = v) } }, "Fade", pct(p.rvFade), knobSize = 100.dp, enabled = en)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            NeoKnob(p.rvPreDelay, { v -> edit { it.copy(rvPreDelay = v) } }, "Pre-Delay", "${(p.rvPreDelay * 100).roundToInt()} ms", knobSize = 100.dp, enabled = en)
            NeoKnob(p.rvPreMix, { v -> edit { it.copy(rvPreMix = v) } }, "Pre-Delay Mix", pct(p.rvPreMix), knobSize = 100.dp, enabled = en)
            NeoKnob(p.rvSize, { v -> edit { it.copy(rvSize = v) } }, "Room Size", pct(p.rvSize), knobSize = 100.dp, enabled = en)
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            PillButton("Reverb", selected = p.reverbOn) { edit { it.copy(reverbOn = !it.reverbOn) } }
            Spacer(Modifier.weight(1f))
            Box {
                PillButton("Preset") { presetMenu = true }
                DropdownMenu(
                    expanded = presetMenu, onDismissRequest = { presetMenu = false },
                    modifier = Modifier.background(Color.Transparent),
                    containerColor = Color.Transparent, tonalElevation = 0.dp, shadowElevation = 0.dp
                ) {
                    Column(Modifier.width(200.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            "Room" to floatArrayOf(0.3f, 0.5f, 0.3f, 0.1f, 0f, 0f, 0.2f),
                            "Hall" to floatArrayOf(0.65f, 0.4f, 0.1f, 0.2f, 0f, 0f, 0.3f),
                            "Plate" to floatArrayOf(0.5f, 0.2f, 0.2f, 0.05f, 0f, 0.1f, 0.28f),
                            "Cathedral" to floatArrayOf(0.95f, 0.35f, 0f, 0.35f, 0.1f, 0f, 0.4f)
                        ).forEach { (name, v) ->
                            MoreMenuItem(Icons.Default.SurroundSound, name) {
                                presetMenu = false
                                edit { it.copy(reverbOn = true, rvSize = v[0], rvDamp = v[1], rvFade = v[2],
                                    rvPreDelay = v[3], rvPreMix = v[4], rvFilter = v[5], rvMix = v[6]) }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.width(10.dp))
            PillButton("Reset") {
                val d = DspParams()
                edit { it.copy(reverbOn = false, rvDamp = d.rvDamp, rvFilter = d.rvFilter, rvFade = d.rvFade,
                    rvPreDelay = d.rvPreDelay, rvPreMix = d.rvPreMix, rvSize = d.rvSize, rvMix = d.rvMix) }
            }
        }
        NeoKnob(p.rvMix, { v -> edit { it.copy(rvMix = v) } }, "Mix", pct(p.rvMix),
            Modifier.align(Alignment.CenterHorizontally), 116.dp, enabled = en)
    }
}

// ───────────────── Page 4: Limiter ─────────────────

@Composable
private fun LimiterPage() {
    val p = DspEngine.params
    val meter by rememberMeter()
    val warn = p.limiterOn && (meter.gr > 0.2f || meter.clip)
    val a = blinkAlpha(warn)
    val en = p.limiterOn && !p.locked

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.SpaceEvenly
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            PillButton("Limiter", selected = p.limiterOn) { edit { it.copy(limiterOn = !it.limiterOn) } }
            Spacer(Modifier.weight(1f))
            PillButton("Reset") {
                val d = DspParams()
                edit { it.copy(limiterOn = true, limThresholdDb = d.limThresholdDb, limAttackMs = d.limAttackMs,
                    limReleaseMs = d.limReleaseMs, limCeilingDb = d.limCeilingDb) }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(30.dp).alpha(a)
                    .background(if (warn) OGRed else Color(0xFF4A1414), CircleShape)
            )
            Spacer(Modifier.width(14.dp))
            Column {
                Text(if (warn) "LIMITING / CLIPPING PROTECTION ACTIVE" else "Signal safe",
                    fontFamily = HeadingFont, fontSize = 12.sp, color = if (warn) OGRed else SecondaryText)
                Text("Gain reduction  %.1f dB".format(if (p.limiterOn) meter.gr else 0f),
                    fontFamily = SongFont, fontSize = 12.sp, color = PrimaryText)
                Text("Output peak  %.1f dBFS".format(meter.peak),
                    fontFamily = SongFont, fontSize = 12.sp, color = SecondaryText)
            }
        }

        Canvas(Modifier.fillMaxWidth().height(16.dp).neoInset(8.dp)) {
            val frac = ((if (p.limiterOn) meter.gr else 0f) / 12f).coerceIn(0f, 1f)
            drawRoundRect(OGRed, Offset.Zero, Size(size.width * frac, size.height), CornerRadius(8.dp.toPx()))
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            NeoKnob((p.limThresholdDb + 12f) / 12f, { v -> edit { it.copy(limThresholdDb = (-12f + v * 12f)) } },
                "Threshold", "%.1f dB".format(p.limThresholdDb), knobSize = 112.dp, enabled = en)
            NeoKnob((p.limCeilingDb + 6f) / 6f, { v -> edit { it.copy(limCeilingDb = (-6f + v * 6f).coerceAtMost(-0.1f)) } },
                "Ceiling", "%.1f dB".format(p.limCeilingDb), knobSize = 112.dp, enabled = en)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            NeoKnob((p.limAttackMs - 1f) / 19f, { v -> edit { it.copy(limAttackMs = 1f + v * 19f) } },
                "Attack", "%.1f ms".format(p.limAttackMs), knobSize = 112.dp, enabled = en)
            NeoKnob((p.limReleaseMs - 20f) / 480f, { v -> edit { it.copy(limReleaseMs = 20f + v * 480f) } },
                "Release", "${p.limReleaseMs.roundToInt()} ms", knobSize = 112.dp, enabled = en)
        }
    }
}

// ───────────────── Dialogs ─────────────────

@Composable
private fun PresetDialog(
    current: String,
    user: List<EqPreset>,
    onPick: (EqPreset) -> Unit,
    onDelete: (EqPreset) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .heightIn(max = 520.dp)
                .background(OGBackground, RoundedCornerShape(24.dp))
                .border(1.dp, com.teja.ogplayer.ui.theme.OGColors.border, RoundedCornerShape(24.dp))
                .padding(18.dp)
        ) {
            Text("Presets", fontFamily = HeadingFont, fontSize = 20.sp, color = OGRed)
            Spacer(Modifier.height(10.dp))
            LazyColumn(Modifier.weight(1f, fill = false)) {
                items(DspEngine.BUILT_IN) { PresetRow(it, it.name == current, false, onPick, onDelete) }
                if (user.isNotEmpty()) {
                    item { Text("Yours", fontFamily = HeadingFont, fontSize = 13.sp, color = SecondaryText,
                        modifier = Modifier.padding(vertical = 8.dp)) }
                    items(user) { PresetRow(it, it.name == current, true, onPick, onDelete) }
                }
            }
        }
    }
}

@Composable
private fun PresetRow(
    p: EqPreset, selected: Boolean, deletable: Boolean,
    onPick: (EqPreset) -> Unit, onDelete: (EqPreset) -> Unit
) {
    Row(
        Modifier.fillMaxWidth().clickable { onPick(p) }.padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(p.name, fontFamily = SongFont, fontSize = 15.sp,
            color = if (selected) OGRed else PrimaryText, modifier = Modifier.weight(1f))
        if (deletable) Icon(Icons.Default.Close, "Delete", tint = OGRed,
            modifier = Modifier.size(22.dp).clickable { onDelete(p) })
    }
}

@Composable
private fun TextDialog(
    title: String, hint: String, initial: String, okText: String,
    onDismiss: () -> Unit, onOk: (String) -> Unit
) {
    var text by remember { mutableStateOf(initial) }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .background(OGBackground, RoundedCornerShape(24.dp))
                .border(1.dp, com.teja.ogplayer.ui.theme.OGColors.border, RoundedCornerShape(24.dp))
                .padding(22.dp)
        ) {
            Text(title, fontFamily = HeadingFont, fontSize = 20.sp, color = OGRed)
            Spacer(Modifier.height(16.dp))
            Box(Modifier.fillMaxWidth().height(52.dp).neoInset(14.dp).padding(horizontal = 14.dp),
                contentAlignment = Alignment.CenterStart) {
                BasicTextField(
                    value = text, onValueChange = { text = it }, singleLine = true,
                    textStyle = TextStyle(fontFamily = SongFont, fontSize = 14.sp, color = PrimaryText),
                    cursorBrush = SolidColor(OGRed),
                    modifier = Modifier.fillMaxWidth(),
                    decorationBox = { inner ->
                        if (text.isEmpty()) Text(hint, fontFamily = SongFont, fontSize = 14.sp, color = SecondaryText)
                        inner()
                    }
                )
            }
            Spacer(Modifier.height(18.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Text("Cancel", fontFamily = HeadingFont, fontSize = 14.sp, color = SecondaryText,
                    modifier = Modifier.clickable { onDismiss() }.padding(10.dp))
                Spacer(Modifier.width(10.dp))
                Text(okText, fontFamily = HeadingFont, fontSize = 14.sp, color = OGRed,
                    modifier = Modifier.clickable { onOk(text) }.padding(10.dp))
            }
        }
    }
}

@Composable
private fun ConfirmDialog(
    title: String, message: String, okText: String,
    onDismiss: () -> Unit, onOk: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .background(OGBackground, RoundedCornerShape(24.dp))
                .border(1.dp, com.teja.ogplayer.ui.theme.OGColors.border, RoundedCornerShape(24.dp))
                .padding(22.dp)
        ) {
            Text(title, fontFamily = HeadingFont, fontSize = 20.sp, color = OGRed)
            Spacer(Modifier.height(12.dp))
            Text(message, fontFamily = SongFont, fontSize = 13.sp, color = SecondaryText)
            Spacer(Modifier.height(18.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Text("Cancel", fontFamily = HeadingFont, fontSize = 14.sp, color = SecondaryText,
                    modifier = Modifier.clickable { onDismiss() }.padding(10.dp))
                Spacer(Modifier.width(10.dp))
                Text(okText, fontFamily = HeadingFont, fontSize = 14.sp, color = OGRed,
                    modifier = Modifier.clickable { onOk() }.padding(10.dp))
            }
        }
    }
}