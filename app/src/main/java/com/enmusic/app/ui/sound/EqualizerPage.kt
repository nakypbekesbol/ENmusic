package com.enmusic.app.ui.sound

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.enmusic.app.NavOverlay
import com.enmusic.app.playback.Equalizer
import kotlin.math.abs
import kotlin.math.roundToInt

private val EqPrimary = Color(0xFFECEAE4)
private val EqMuted = Color(0xFF9C9B95)
private val EqDim = Color(0xFF6E6D68)

@Composable
fun EqualizerPageFull(onClose: () -> Unit) {
    val context = LocalContext.current
    var presetsOpen by remember { mutableStateOf(false) }

    BackHandler {
        if (presetsOpen) presetsOpen = false else onClose()
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        Column(
            Modifier.fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 22.dp, bottom = 210.dp)
        ) {
            Row(
                Modifier.fillMaxWidth().padding(bottom = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Эквалайзер",
                    color = EqPrimary,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.02).em
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    EqPillButton("Пресеты", 12, 620, 12.dp, 5.dp, 0.16f, 0.06f) { presetsOpen = true }
                    EqPillSwitch(Equalizer.enabled) {
                        Equalizer.switch(!Equalizer.enabled)
                        Equalizer.save(context)
                    }
                }
            }

            if (!Equalizer.supported) {
                Text(
                    "Не поддерживается на этом устройстве",
                    color = Color(0xFFD95F76),
                    fontSize = 12.sp,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }

            Card {
                EqLedMonitor(
                    gains = Equalizer.gains,
                    enabled = Equalizer.enabled,
                    modifier = Modifier.fillMaxWidth().height(126.dp).padding(6.dp)
                )
            }

            // Полосы: первым слева идёт преамп (-24..+24 дБ)
            Row(
                Modifier.fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(start = 4.dp, end = 4.dp, top = 10.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(Modifier.padding(end = 4.dp).height(IntrinsicSize.Min)) {
                    Box(Modifier.width(49.dp).padding(end = 10.dp), Alignment.TopCenter) {
                        VerticalBandSlider(
                            label = "Преамп",
                            gain = Equalizer.preampDb,
                            range = 24f,
                            isPreamp = true,
                            onChange = {
                                if (!Equalizer.enabled) Equalizer.switch(true)
                                Equalizer.setPreamp(it)
                            },
                            onFinish = { Equalizer.save(context) }
                        )
                    }
                    Box(Modifier.width(1.dp).fillMaxHeight().background(Color.White.copy(0.12f)))
                }
                for (i in 0 until Equalizer.bandCount) {
                    val freq = Equalizer.frequencies.getOrElse(i) { 1000f }
                    val fLabel = if (freq < 1000f) {
                        "${freq.roundToInt()}"
                    } else {
                        val k = freq / 1000f
                        if (k >= 10f) "${k.roundToInt()}K" else "%.1fK".format(k).replace('.', ',')
                    }
                    Box(Modifier.width(44.dp), Alignment.TopCenter) {
                        VerticalBandSlider(
                            label = fLabel,
                            gain = Equalizer.gains.getOrElse(i) { 0f },
                            range = 12f,
                            isPreamp = false,
                            onChange = {
                                if (!Equalizer.enabled) Equalizer.switch(true)
                                Equalizer.setGain(i, it)
                            },
                            onFinish = { Equalizer.save(context) }
                        )
                    }
                }
            }

            Row(
                Modifier.fillMaxWidth().padding(top = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(bandsLabel(Equalizer.bandCount), color = EqDim, fontSize = 11.sp)
                EqPillButton("Сбросить", 12.5f, 600, 14.dp, 7.dp, 0.14f, 0.05f) {
                    Equalizer.reset()
                    Equalizer.save(context)
                }
            }

            Box(Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(0.08f)))
            Row(
                Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, top = 22.dp, bottom = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.weight(1f), Alignment.Center) {
                    RotaryKnob(
                        label = "Низкие",
                        db = Equalizer.bassDb,
                        onChange = { Equalizer.setBass(it) },
                        onFinish = { Equalizer.save(context) }
                    )
                }
                val limOn = Equalizer.limiterEnabled
                val pill = RoundedCornerShape(99.dp)
                Box(
                    Modifier.height(44.dp)
                        .shadow(
                            if (limOn) 16.dp else 0.dp,
                            pill,
                            ambientColor = EqPrimary,
                            spotColor = EqPrimary
                        )
                        .clip(pill)
                        .background(if (limOn) EqPrimary else Color(0xFF151618))
                        .border(1.dp, if (limOn) EqPrimary else Color.White.copy(0.20f), pill)
                        .clickable {
                            Equalizer.setLimiter(!limOn)
                            Equalizer.save(context)
                        }
                        .padding(horizontal = 18.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "Лимитер",
                        color = if (limOn) Color.Black else EqMuted,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.02.em
                    )
                }
                Box(Modifier.weight(1f), Alignment.Center) {
                    RotaryKnob(
                        label = "Высокие",
                        db = Equalizer.trebleDb,
                        onChange = { Equalizer.setTreble(it) },
                        onFinish = { Equalizer.save(context) }
                    )
                }
            }
        }

        if (presetsOpen) {
            DisposableEffect(Unit) {
                NavOverlay.modalOpenCount++
                onDispose { NavOverlay.modalOpenCount = (NavOverlay.modalOpenCount - 1).coerceAtLeast(0) }
            }
            Box(
                Modifier.fillMaxSize()
                    .background(Color(0xAA000000))
                    .pointerInput(Unit) { detectTapGestures { presetsOpen = false } }
                    .padding(16.dp),
                contentAlignment = Alignment.BottomCenter
            ) {
                Column(
                    Modifier.fillMaxWidth()
                        .navigationBarsPadding()
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color(0xFF121215))
                        .border(1.dp, Color.White.copy(0.12f), RoundedCornerShape(24.dp))
                        .pointerInput(Unit) { detectTapGestures { } }
                        .padding(16.dp)
                ) {
                    Text(
                        "Пресеты",
                        color = EqPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                    Column(
                        Modifier.fillMaxWidth()
                            .height(340.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Equalizer.Presets.forEach { preset ->
                            val active = Equalizer.presetName == preset.name
                            Row(
                                Modifier.fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (active) Color.White.copy(0.12f) else Color.White.copy(0.04f))
                                    .clickable {
                                        Equalizer.switch(true)
                                        Equalizer.applyPreset(preset)
                                        Equalizer.save(context)
                                        presetsOpen = false
                                    }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(preset.name, color = EqPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.Medium)
                                if (active) {
                                    Text("●", color = EqPrimary, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EqLedMonitor(gains: List<Float>, enabled: Boolean, modifier: Modifier) {
    Canvas(modifier) {
        val padX = 8f
        val padY = 8f
        val cw = size.width - padX * 2f
        val ch = size.height - padY * 2f
        val segs = 12
        val midGap = 6f
        val halfH = (ch - midGap) / 2f
        val segGap = 3f
        val segH = ((halfH - (segs - 1) * segGap) / segs).coerceAtLeast(1.5f)
        val midY = padY + halfH + midGap / 2f

        drawRect(
            color = Color.White.copy(0.20f),
            topLeft = Offset(padX, midY - 1f),
            size = Size(cw, 2f)
        )

        val cnt = gains.size.coerceAtLeast(1)
        val step = cw / cnt
        val bw = (step * 0.62f).coerceIn(3f, 22f)

        for (i in 0 until cnt) {
            val v = if (enabled) gains[i].roundToInt() else 0
            val x = padX + i * step + (step - bw) / 2f
            for (s in 1..segs) {
                val yUp = padY + halfH - (s * segH + (s - 1) * segGap)
                val litUp = enabled && v >= s
                drawRoundRect(
                    color = if (litUp) EqPrimary else Color.White.copy(0.08f),
                    topLeft = Offset(x, yUp),
                    size = Size(bw, segH),
                    cornerRadius = CornerRadius(1.5f, 1.5f)
                )
                val yDn = midY + midGap / 2f + (s - 1) * (segH + segGap)
                val litDn = enabled && v <= -s
                drawRoundRect(
                    color = if (litDn) EqPrimary else Color.White.copy(0.08f),
                    topLeft = Offset(x, yDn),
                    size = Size(bw, segH),
                    cornerRadius = CornerRadius(1.5f, 1.5f)
                )
            }
        }
    }
}

private fun bandsLabel(count: Int): String {
    val one = count % 10
    val two = count % 100
    return when {
        one == 1 && two != 11 -> "$count полоса"
        one in 2..4 && two !in 12..14 -> "$count полосы"
        else -> "$count полос"
    }
}

private fun dbLabel(value: Float): String {
    val tenths = (value * 10f).roundToInt()
    val number = if (tenths % 10 == 0) "${tenths / 10}" else "${tenths / 10f}"
    return if (tenths > 0) "+$number дБ" else "$number дБ"
}

@Composable
private fun EqPillButton(
    text: String,
    size: Number,
    weight: Int,
    horizontal: Dp,
    vertical: Dp,
    borderAlpha: Float,
    fillAlpha: Float,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(99.dp)
    Box(
        Modifier.clip(shape)
            .background(Color.White.copy(fillAlpha))
            .border(1.dp, Color.White.copy(borderAlpha), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = horizontal, vertical = vertical),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = EqPrimary, fontSize = size.toFloat().sp, fontWeight = FontWeight(weight), maxLines = 1)
    }
}

/* Фейдер двигается только за круглую ручку: нажатие на дорожку значение не меняет */
@Composable
private fun VerticalBandSlider(
    label: String,
    gain: Float,
    range: Float,
    isPreamp: Boolean,
    onChange: (Float) -> Unit,
    onFinish: () -> Unit
) {
    val currentGain by rememberUpdatedState(gain)
    val change by rememberUpdatedState(onChange)
    val finish by rememberUpdatedState(onFinish)
    var pressed by remember { mutableStateOf(false) }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(dbLabel(gain), color = EqMuted, fontSize = 9.5.sp, lineHeight = 9.5.sp, maxLines = 1, softWrap = false)
        // 180 dp дорожки и по 8 dp сверху и снизу под зону захвата ручки
        Canvas(
            Modifier.size(36.dp, 196.dp)
                .pointerInput(range) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        val travel = 180.dp.toPx()
                        val knobY = 8.dp.toPx() + (range - currentGain) / (range * 2f) * travel
                        val hit = 15.dp.toPx()
                        if (abs(down.position.y - knobY) > hit || abs(down.position.x - size.width / 2f) > hit) {
                            return@awaitEachGesture
                        }
                        down.consume()
                        pressed = true
                        val startValue = currentGain
                        var last = startValue
                        drag(down.id) { pointer ->
                            pointer.consume()
                            val delta = (down.position.y - pointer.position.y) / travel * range * 2f
                            val next = (startValue + delta).roundToInt().toFloat().coerceIn(-range, range)
                            if (next != last) {
                                last = next
                                change(next)
                            }
                        }
                        pressed = false
                        finish()
                    }
                }
        ) {
            val cx = size.width / 2f
            val top = 8.dp.toPx()
            val travel = 180.dp.toPx()
            val trackWidth = 3.5.dp.toPx()
            drawRoundRect(
                color = Color.White.copy(0.16f),
                topLeft = Offset(cx - trackWidth / 2f, top),
                size = Size(trackWidth, travel),
                cornerRadius = CornerRadius(4.dp.toPx())
            )
            drawRect(
                color = Color.White.copy(0.22f),
                topLeft = Offset(cx - trackWidth / 2f - 3.dp.toPx(), top + travel / 2f),
                size = Size(trackWidth + 6.dp.toPx(), 1.dp.toPx())
            )
            val center = Offset(cx, top + (range - gain.coerceIn(-range, range)) / (range * 2f) * travel)
            val radius = 7.dp.toPx() * (if (pressed) 1.16f else 1f)
            drawCircle(Color.Black.copy(0.45f), radius + 1.5.dp.toPx(), center + Offset(0f, 2.dp.toPx()))
            drawCircle(EqPrimary, radius, center)
            drawCircle(Color.Black.copy(0.35f), radius - 0.5.dp.toPx(), center, style = Stroke(1.dp.toPx()))
        }
        Text(
            label,
            color = if (isPreamp) EqPrimary else EqDim,
            fontSize = 9.5.sp,
            fontWeight = if (isPreamp) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1,
            softWrap = false
        )
    }
}

/* Крутилка 0..100 %, что соответствует 0..+12 дБ */
@Composable
private fun RotaryKnob(
    label: String,
    db: Float,
    onChange: (Float) -> Unit,
    onFinish: () -> Unit
) {
    val percent = (db / 12f * 100f).roundToInt().coerceIn(0, 100)
    val currentPercent by rememberUpdatedState(percent)
    val change by rememberUpdatedState(onChange)
    val finish by rememberUpdatedState(onFinish)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Canvas(
            Modifier.size(72.dp)
                .shadow(11.dp, CircleShape, clip = false, ambientColor = Color.Black, spotColor = Color.Black)
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        down.consume()
                        val startValue = currentPercent
                        var last = startValue
                        drag(down.id) { pointer ->
                            pointer.consume()
                            val dy = (down.position.y - pointer.position.y) / 1.dp.toPx()
                            val next = (startValue + dy * 0.8f).roundToInt().coerceIn(0, 100)
                            if (next != last) {
                                last = next
                                change(next * 0.12f)
                            }
                        }
                        finish()
                    }
                }
        ) {
            val radius = size.minDimension / 2f
            drawCircle(
                brush = Brush.radialGradient(
                    0f to Color(0xFF2B2C30),
                    0.7f to Color(0xFF141517),
                    1f to Color(0xFF0B0B0C),
                    center = Offset(size.width * 0.3f, size.height * 0.25f),
                    radius = 74.dp.toPx()
                ),
                radius = radius
            )
            drawCircle(Color.White.copy(0.16f), radius - 0.5.dp.toPx(), style = Stroke(1.dp.toPx()))

            // Внешняя дуга 270 градусов вокруг ручки
            val arcRadius = 36.dp.toPx()
            val arcTopLeft = Offset(center.x - arcRadius, center.y - arcRadius)
            val arcSize = Size(arcRadius * 2f, arcRadius * 2f)
            val arcStroke = Stroke(3.dp.toPx(), cap = StrokeCap.Round)
            drawArc(Color.White.copy(0.10f), 135f, 270f, false, arcTopLeft, arcSize, style = arcStroke)
            if (percent > 0) {
                drawArc(EqPrimary, 135f, percent * 2.7f, false, arcTopLeft, arcSize, style = arcStroke)
            }

            rotate(-135f + percent * 2.7f) {
                drawRoundRect(
                    color = EqPrimary.copy(0.22f),
                    topLeft = Offset(center.x - 4.dp.toPx(), center.y - 28.dp.toPx()),
                    size = Size(8.dp.toPx(), 18.dp.toPx()),
                    cornerRadius = CornerRadius(5.dp.toPx())
                )
                drawRoundRect(
                    color = EqPrimary,
                    topLeft = Offset(center.x - 2.dp.toPx(), center.y - 26.dp.toPx()),
                    size = Size(4.dp.toPx(), 14.dp.toPx()),
                    cornerRadius = CornerRadius(3.dp.toPx())
                )
            }
        }
        Text(label, color = EqMuted, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
        Text("$percent%", color = EqPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun EqPillSwitch(checked: Boolean, onToggle: () -> Unit) {
    val x by animateDpAsState(if (checked) 23.dp else 3.dp, label = "eqsw")
    Box(
        Modifier.size(46.dp, 26.dp)
            .clip(CircleShape)
            .background(if (checked) EqPrimary else Color(0xFF3A3A3D))
            .clickable(onClick = onToggle)
    ) {
        Box(
            Modifier.offset(x = x, y = 3.dp)
                .size(20.dp)
                .clip(CircleShape)
                .background(if (checked) Color.Black else Color.White)
        )
    }
}
