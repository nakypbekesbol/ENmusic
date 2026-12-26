package com.enmusic.app.ui.sound

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.enmusic.app.playback.Equalizer
import com.enmusic.app.ui.library.Category
import com.enmusic.app.ui.settings.EqBandsStore
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val TextPrimary = Color(0xFFECEAE4)
private val TextSecondary = Color(0xFF9C9B95)

private enum class SoundSub { MAIN, EQ, SPATIAL, RESAMPLER, REPLAYGAIN }

@Composable
fun SoundScreen() {
    val context = LocalContext.current
    remember {
        EqBandsStore.load(context)
        Equalizer.load(context)
        SoundSettingsStore.load(context)
    }

    // Синхронизация количества и диапазона полос из Настроек -> Эквалайзер
    LaunchedEffect(EqBandsStore.bandCount, EqBandsStore.startFreq, EqBandsStore.endFreq) {
        Equalizer.updateBandLayout(
            count = EqBandsStore.bandCount,
            start = EqBandsStore.startFreq,
            end = EqBandsStore.endFreq,
            context = context
        )
    }

    // Изменения на экране «Звук» сразу передаются в аудиопоток
    LaunchedEffect(
        SoundSettingsStore.directSound,
        SoundSettingsStore.realBassMode,
        SoundSettingsStore.dynBass,
        SoundSettingsStore.rgMode,
        SoundSettingsStore.rgNoTagPreamp,
        SoundSettingsStore.spatialMode,
        SoundSettingsStore.resampType,
        SoundSettingsStore.resampCutoff
    ) {
        Equalizer.syncDsp(
            direct = SoundSettingsStore.directSound,
            rbMode = SoundSettingsStore.realBassMode,
            dynamicBass = SoundSettingsStore.dynBass,
            replayMode = SoundSettingsStore.rgMode,
            replayNoTagDb = SoundSettingsStore.rgNoTagPreamp,
            spatialMode = SoundSettingsStore.spatialMode,
            resamplerType = SoundSettingsStore.resampType,
            resamplerCutoff = SoundSettingsStore.resampCutoff
        )
    }

    var sub by rememberSaveable { mutableStateOf(SoundSub.MAIN) }

    when (sub) {
        SoundSub.EQ -> {
            EqualizerPageFull { sub = SoundSub.MAIN }
            return
        }
        SoundSub.SPATIAL -> {
            SpatialAudioPage { sub = SoundSub.MAIN }
            return
        }
        SoundSub.RESAMPLER -> {
            ResamplerPage { sub = SoundSub.MAIN }
            return
        }
        SoundSub.REPLAYGAIN -> {
            ReplayGainPage { sub = SoundSub.MAIN }
            return
        }
        SoundSub.MAIN -> Unit
    }

    Column(
        Modifier.fillMaxSize().background(Color.Black).statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 170.dp)
    ) {
        Text(
            "Звук",
            Modifier.padding(start = 2.dp, top = 4.dp, bottom = 18.dp),
            color = TextPrimary,
            fontSize = 30.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.03).em
        )
        Card {
            SoundRow(SoundIcons[0], value = if (Equalizer.enabled) "Вкл" else "Выкл") {
                sub = SoundSub.EQ
            }
        }
        Card {
            SoundRow(SoundIcons[1], value = SoundSettingsStore.spatialSummary()) {
                sub = SoundSub.SPATIAL
            }
        }
        Card {
            SoundRow(SoundIcons[2], checked = SoundSettingsStore.directSound) {
                SoundSettingsStore.directSound = !SoundSettingsStore.directSound
                SoundSettingsStore.save(context)
            }
        }
        Card {
            SoundRow(SoundIcons[3], checked = SoundSettingsStore.loudnessNorm) {
                SoundSettingsStore.loudnessNorm = !SoundSettingsStore.loudnessNorm
                SoundSettingsStore.save(context)
            }
        }
        Card {
            SoundRow(
                SoundIcons[4],
                value = if (SoundSettingsStore.crossfade) "${SoundSettingsStore.crossfadeSec.roundToInt()} с" else null,
                checked = SoundSettingsStore.crossfade
            ) {
                SoundSettingsStore.crossfade = !SoundSettingsStore.crossfade
                SoundSettingsStore.save(context)
            }
            if (SoundSettingsStore.crossfade) {
                Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 14.dp)) {
                    ThinSlider(
                        value = SoundSettingsStore.crossfadeSec,
                        onValueChange = { SoundSettingsStore.crossfadeSec = it },
                        onValueChangeFinished = { SoundSettingsStore.save(context) },
                        valueRange = 1f..12f,
                        step = 1f
                    )
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                        listOf("1 с", "6 с", "12 с").forEach {
                            Text(it, color = TextSecondary, fontSize = 11.sp)
                        }
                    }
                }
            }
        }
        Card {
            SoundRow(SoundIcons[5], value = if (SoundSettingsStore.resampType == "sox") "SoX" else "SW") {
                sub = SoundSub.RESAMPLER
            }
        }
        Card {
            SoundRow(SoundIcons[6], value = SoundSettingsStore.rgSummary()) {
                sub = SoundSub.REPLAYGAIN
            }
        }
    }
}

// .dbass-slider из HTML: дорожка 4px, круглый ползунок 18px, без заливки
@Composable
fun ThinSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    step: Float,
    enabled: Boolean = true,
    onValueChangeFinished: () -> Unit
) {
    val change by rememberUpdatedState(onValueChange)
    val finish by rememberUpdatedState(onValueChangeFinished)
    val start = valueRange.start
    val end = valueRange.endInclusive

    fun snap(v: Float) = (start + ((v - start) / step).roundToInt() * step).coerceIn(start, end)

    Canvas(
        Modifier.fillMaxWidth().height(26.dp)
            .semantics {
                progressBarRangeInfo = ProgressBarRangeInfo(value, valueRange)
                if (!enabled) disabled()
                setProgress { target ->
                    if (enabled) {
                        change(snap(target))
                        finish()
                    }
                    enabled
                }
            }
            .pointerInput(enabled, start, end, step) {
                if (!enabled) return@pointerInput
                detectTapGestures { point ->
                    val r = 9.dp.toPx()
                    change(snap(start + (point.x - r) / (size.width - 2 * r) * (end - start)))
                    finish()
                }
            }
            .pointerInput(enabled, start, end, step) {
                if (!enabled) return@pointerInput
                fun move(x: Float) {
                    val r = 9.dp.toPx()
                    change(snap(start + (x - r) / (size.width - 2 * r) * (end - start)))
                }
                detectHorizontalDragGestures(
                    onDragStart = { move(it.x) },
                    onDragEnd = { finish() },
                    onDragCancel = { finish() }
                ) { pointer, _ ->
                    pointer.consume()
                    move(pointer.position.x)
                }
            }
    ) {
        val r = 9.dp.toPx()
        val track = 4.dp.toPx()
        drawRoundRect(
            Color.White.copy(alpha = 0.16f),
            topLeft = Offset(0f, center.y - track / 2f),
            size = androidx.compose.ui.geometry.Size(size.width, track),
            cornerRadius = CornerRadius(track / 2f, track / 2f)
        )
        val fraction = ((value - start) / (end - start)).coerceIn(0f, 1f)
        val x = r + fraction * (size.width - 2 * r)
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        paint.color = 0xFFECEAE4.toInt()
        // box-shadow: 0 2px 6px rgba(0,0,0,.7)
        paint.setShadowLayer(3.dp.toPx(), 0f, 2.dp.toPx(), Color.Black.copy(alpha = 0.7f).toArgb())
        drawIntoCanvas { it.nativeCanvas.drawCircle(x, center.y, r, paint) }
    }
}

@Composable
fun Card(content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        Modifier.padding(bottom = 10.dp).fillMaxWidth().clip(shape)
            .background(Color.White.copy(alpha = 0.035f))
            .border(1.dp, Color.White.copy(alpha = 0.09f), shape),
        content = content
    )
}

@Composable
fun SoundRow(
    icon: Category,
    value: String? = null,
    checked: Boolean? = null,
    onClick: () -> Unit = {}
) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(34.dp), Alignment.Center) { VectorIcon(icon, 26.dp) }
        Spacer(Modifier.width(14.dp))
        Text(
            icon.label,
            Modifier.weight(1f),
            color = TextPrimary,
            fontSize = 16.sp,
            fontWeight = FontWeight(580),
            letterSpacing = (-0.01).em
        )
        if (value != null) {
            Text(value, color = TextSecondary, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
        }
        if (checked != null) {
            Spacer(Modifier.width(8.dp))
            val x by animateDpAsState(if (checked) 23.dp else 3.dp, label = "switch")
            Box(
                Modifier.size(46.dp, 26.dp).clip(CircleShape)
                    .background(if (checked) TextPrimary else Color(0xFF3A3A3D))
            ) {
                Box(
                    Modifier.offset(x = x, y = 3.dp).size(20.dp).clip(CircleShape)
                        .background(if (checked) Color.Black else Color.White)
                )
            }
        }
    }
}

@Composable
fun VectorIcon(icon: Category, size: Dp) {
    val paths = remember(icon.id) {
        icon.shapes.map { it to PathParser().parsePathString(it.path).toPath() }
    }
    Canvas(Modifier.size(size)) {
        scale(this.size.width / 24f, pivot = Offset.Zero) {
            paths.forEach { (shape, path) ->
                shape.fill?.let { drawPath(path, Color(it), alpha = shape.alpha) }
                shape.stroke?.let {
                    drawPath(
                        path, Color(it), alpha = shape.alpha,
                        style = Stroke(shape.width, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }
            }
        }
    }
}

// linear-gradient(угол) из CSS
private fun DrawScope.cssBrush(angle: Float, vararg stops: Pair<Float, Color>): Brush {
    val rad = Math.toRadians(angle.toDouble())
    val dx = sin(rad).toFloat()
    val dy = -cos(rad).toFloat()
    val half = (abs(size.width * dx) + abs(size.height * dy)) / 2f
    val center = Offset(size.width / 2f, size.height / 2f)
    return Brush.linearGradient(
        colorStops = stops,
        start = Offset(center.x - dx * half, center.y - dy * half),
        end = Offset(center.x + dx * half, center.y + dy * half)
    )
}

// box-shadow: inset dx dy 0 color
private fun DrawScope.insetLine(radius: Float, dx: Float, dy: Float, color: Color) {
    val corner = CornerRadius(radius, radius)
    val outer = Path().apply { addRoundRect(RoundRect(0f, 0f, size.width, size.height, corner)) }
    val inner = Path().apply {
        addRoundRect(RoundRect(dx, dy, size.width + dx, size.height + dy, corner))
    }
    drawPath(Path.combine(PathOperation.Difference, outer, inner), color)
}

// Внешняя тень box-shadow
private fun DrawScope.dropShadow(radius: Float, offsetY: Float, blur: Float, color: Color) {
    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
    paint.color = android.graphics.Color.BLACK
    paint.setShadowLayer(blur / 2f, 0f, offsetY, color.toArgb())
    drawIntoCanvas {
        it.nativeCanvas.drawRoundRect(0f, 0f, size.width, size.height, radius, radius, paint)
    }
}

@Composable
fun BottomNav(
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    miniPlayer: @Composable () -> Unit = {}
) {
    // .dock-glass
    val dock = RoundedCornerShape(30.dp)
    var hasTrack by remember { mutableStateOf(false) }
    Column(
        modifier.navigationBarsPadding()
            .padding(start = 14.dp, end = 14.dp, bottom = 16.dp)
            .fillMaxWidth()
            .drawBehind {
                val r = 30.dp.toPx()
                dropShadow(r, 26.dp.toPx(), 56.dp.toPx(), Color.Black.copy(alpha = 0.80f))
                dropShadow(r, 6.dp.toPx(), 18.dp.toPx(), Color.Black.copy(alpha = 0.56f))
            }
            .clip(dock)
            .drawBehind {
                val r = 30.dp.toPx()
                drawRect(
                    cssBrush(
                        158f,
                        0f to Color.White.copy(alpha = 0.11f),
                        0.36f to Color(0xFF16181A).copy(alpha = 0.48f),
                        1f to Color(0xFF090A0B).copy(alpha = 0.68f)
                    )
                )
                // .dock-glass::before
                drawRect(
                    cssBrush(
                        118f,
                        0.18f to Color.Transparent,
                        0.42f to Color.White.copy(alpha = 0.07f),
                        0.58f to Color.Transparent
                    )
                )
                insetLine(r, 0f, 1.dp.toPx(), Color.White.copy(alpha = 0.34f))
                insetLine(r, 0f, -1.dp.toPx(), Color.White.copy(alpha = 0.06f))
                insetLine(r, 1.dp.toPx(), 0f, Color.White.copy(alpha = 0.08f))
            }
            .border(1.dp, Color.White.copy(alpha = 0.18f), dock)
            .padding(1.dp)
            .padding(
                start = 14.dp,
                end = 14.dp,
                top = if (hasTrack) 12.dp else 8.dp,
                bottom = if (hasTrack) 10.dp else 8.dp
            )
    ) {
        Box(Modifier.onSizeChanged { hasTrack = it.height > 0 }) { miniPlayer() }
        // .bottom-nav
        Row(
            Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, bottom = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            NavIcons.forEachIndexed { index, icon ->
                val shape = RoundedCornerShape(16.dp)
                val active = index == selected
                Box(
                    Modifier.weight(1f).height(48.dp)
                        .then(
                            if (active) Modifier
                                .drawBehind {
                                    dropShadow(
                                        16.dp.toPx(), 6.dp.toPx(), 16.dp.toPx(),
                                        Color.Black.copy(alpha = 0.34f)
                                    )
                                }
                                .clip(shape)
                                .drawBehind {
                                    drawRect(
                                        cssBrush(
                                            155f,
                                            0f to Color.White.copy(alpha = 0.12f),
                                            1f to Color.White.copy(alpha = 0.045f)
                                        )
                                    )
                                    insetLine(
                                        16.dp.toPx(), 0f, 1.dp.toPx(),
                                        Color.White.copy(alpha = 0.24f)
                                    )
                                }
                                .border(1.dp, Color.White.copy(alpha = 0.16f), shape)
                            else Modifier.clip(shape)
                        )
                        .clickable { onSelect(index) },
                    contentAlignment = Alignment.Center
                ) {
                    Box(Modifier.alpha(if (active) 0.95f else 0.75f)) {
                        VectorIcon(icon, if (active) 28.6.dp else 27.dp)
                    }
                    if (active) {
                        // .nav-btn.active::after — полоска 14x2
                        Box(
                            Modifier.align(Alignment.BottomCenter)
                                .padding(bottom = 6.dp)
                                .size(14.dp, 2.dp)
                                .drawBehind {
                                    val paint = android.graphics.Paint(
                                        android.graphics.Paint.ANTI_ALIAS_FLAG
                                    )
                                    paint.color = 0xFFD4CBB8.toInt()
                                    paint.setShadowLayer(
                                        4.dp.toPx(), 0f, 0f,
                                        Color(0xFFD4CBB8).copy(alpha = 0.55f).toArgb()
                                    )
                                    drawIntoCanvas {
                                        it.nativeCanvas.drawRoundRect(
                                            0f, 0f, size.width, size.height,
                                            2.dp.toPx(), 2.dp.toPx(), paint
                                        )
                                    }
                                }
                        )
                    }
                }
            }
        }
    }
}
