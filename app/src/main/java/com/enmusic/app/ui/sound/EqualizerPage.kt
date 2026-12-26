package com.enmusic.app.ui.sound

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.enmusic.app.playback.Equalizer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val EqPrimary = Color(0xFFECEAE4)
private val EqMuted = Color(0xFF9C9B95)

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
                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 170.dp)
        ) {
            // Заголовок и переключатель
            Row(
                Modifier.fillMaxWidth().padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Эквалайзер",
                    color = EqPrimary,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold
                )
                EqPillSwitch(Equalizer.enabled) {
                    Equalizer.switch(!Equalizer.enabled)
                    Equalizer.save(context)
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

            // Кнопки Пресеты / Сбросить
            Row(
                Modifier.fillMaxWidth().padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    Modifier.weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(0.06f))
                        .border(1.dp, Color.White.copy(0.11f), RoundedCornerShape(14.dp))
                        .clickable { presetsOpen = true }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "Пресеты: ${Equalizer.presetName}",
                        color = EqPrimary,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
                Box(
                    Modifier.clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(0.06f))
                        .border(1.dp, Color.White.copy(0.11f), RoundedCornerShape(14.dp))
                        .clickable {
                            Equalizer.reset()
                            Equalizer.save(context)
                        }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Сбросить", color = EqMuted, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
                }
            }

            // Mini LED монитор (12 вверх / 12 вниз)
            Card {
                EqLedMonitor(
                    gains = Equalizer.gains,
                    enabled = Equalizer.enabled,
                    modifier = Modifier.fillMaxWidth().height(126.dp).padding(6.dp)
                )
            }

            // Преамп (-24..+24 дБ)
            Card {
                Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                        Text("Преамп", color = EqPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        val sign = if (Equalizer.preampDb > 0f) "+" else ""
                        Text(
                            "$sign%.1f дБ".format(Equalizer.preampDb).replace('.', ','),
                            color = EqPrimary,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Slider(
                        value = Equalizer.preampDb,
                        onValueChange = { Equalizer.setPreamp((it * 2f).roundToInt() / 2f) },
                        onValueChangeFinished = { Equalizer.save(context) },
                        valueRange = -24f..24f,
                        colors = SliderDefaults.colors(
                            thumbColor = EqPrimary,
                            activeTrackColor = EqPrimary,
                            inactiveTrackColor = Color.White.copy(0.18f)
                        )
                    )
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                        Text("-24 дБ", color = EqMuted, fontSize = 10.5.sp)
                        Text("0", color = EqMuted, fontSize = 10.5.sp)
                        Text("+24 дБ", color = EqMuted, fontSize = 10.5.sp)
                    }
                }
            }

            // Вертикальные полосы эквалайзера
            Card {
                Row(
                    Modifier.fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 10.dp, vertical = 14.dp)
                        .alpha(if (Equalizer.enabled) 1f else 0.45f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val count = Equalizer.bandCount
                    for (i in 0 until count) {
                        val freq = Equalizer.frequencies.getOrElse(i) { 1000f }
                        val gain = Equalizer.gains.getOrElse(i) { 0f }
                        val fLabel = if (freq < 1000f) {
                            "${freq.roundToInt()}"
                        } else {
                            val k = freq / 1000f
                            if (k >= 10f) "${k.roundToInt()}K" else "%.1fK".format(k).replace('.', ',')
                        }
                        VerticalBandSlider(
                            label = fLabel,
                            gain = gain,
                            onChange = { Equalizer.setGain(i, it) },
                            onFinish = { Equalizer.save(context) }
                        )
                    }
                }
            }

            // Низкие / Высокие (круговые регуляторы) + Лимитер
            Card {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RotaryKnob(
                        label = "Низкие",
                        value = Equalizer.bassDb,
                        onChange = { Equalizer.setBass(it) },
                        onFinish = { Equalizer.save(context) }
                    )
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        val limOn = Equalizer.limiterEnabled
                        Box(
                            Modifier.clip(RoundedCornerShape(99.dp))
                                .background(if (limOn) EqPrimary else Color.White.copy(0.08f))
                                .border(
                                    1.dp,
                                    if (limOn) EqPrimary else Color.White.copy(0.16f),
                                    RoundedCornerShape(99.dp)
                                )
                                .clickable {
                                    Equalizer.setLimiter(!limOn)
                                    Equalizer.save(context)
                                }
                                .padding(horizontal = 16.dp, vertical = 9.dp)
                        ) {
                            Text(
                                "Лимитер",
                                color = if (limOn) Color.Black else EqPrimary,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            if (limOn) "Вкл" else "Выкл",
                            color = EqMuted,
                            fontSize = 11.sp
                        )
                    }
                    RotaryKnob(
                        label = "Высокие",
                        value = Equalizer.trebleDb,
                        onChange = { Equalizer.setTreble(it) },
                        onFinish = { Equalizer.save(context) }
                    )
                }
            }
        }

        // Окно выбора пресетов (13 штук)
        if (presetsOpen) {
            Box(
                Modifier.fillMaxSize()
                    .background(Color(0xAA000000))
                    .pointerInput(Unit) { detectTapGestures { presetsOpen = false } }
                    .padding(16.dp),
                contentAlignment = Alignment.BottomCenter
            ) {
                Column(
                    Modifier.fillMaxWidth()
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

        // Центральная линия 0 дБ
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

@Composable
private fun VerticalBandSlider(
    label: String,
    gain: Float,
    onChange: (Float) -> Unit,
    onFinish: () -> Unit
) {
    Column(
        Modifier.width(34.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            "%+d".format(gain.roundToInt()),
            color = if (gain != 0f) EqPrimary else EqMuted,
            fontSize = 10.sp,
            textAlign = TextAlign.Center
        )
        Box(
            Modifier.width(30.dp)
                .height(176.dp)
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragEnd = { onFinish() },
                        onDragCancel = { onFinish() }
                    ) { change, _ ->
                        change.consume()
                        val frac = 1f - (change.position.y / size.height).coerceIn(0f, 1f)
                        onChange(((frac * 24f - 12f) * 2f).roundToInt() / 2f)
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures { pos ->
                        val frac = 1f - (pos.y / size.height).coerceIn(0f, 1f)
                        onChange(((frac * 24f - 12f) * 2f).roundToInt() / 2f)
                        onFinish()
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val pad = 10f
                val top = pad
                val bottom = size.height - pad
                val mid = (top + bottom) / 2f
                val norm = ((gain + 12f) / 24f).coerceIn(0f, 1f)
                val ky = bottom - norm * (bottom - top)

                drawLine(
                    color = Color.White.copy(0.16f),
                    start = Offset(cx, top),
                    end = Offset(cx, bottom),
                    strokeWidth = 5f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = EqPrimary,
                    start = Offset(cx, mid),
                    end = Offset(cx, ky),
                    strokeWidth = 5f,
                    cap = StrokeCap.Round
                )
                drawCircle(
                    color = EqPrimary,
                    radius = 12f,
                    center = Offset(cx, ky)
                )
            }
        }
        Text(label, color = EqMuted, fontSize = 9.5.sp, maxLines = 1, textAlign = TextAlign.Center)
    }
}

@Composable
private fun RotaryKnob(
    label: String,
    value: Float,
    onChange: (Float) -> Unit,
    onFinish: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.size(68.dp)
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragEnd = { onFinish() },
                        onDragCancel = { onFinish() }
                    ) { change, dragAmount ->
                        change.consume()
                        val next = (value - dragAmount.y * 0.12f).coerceIn(-12f, 12f)
                        onChange((next * 2f).roundToInt() / 2f)
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val r = size.minDimension / 2f - 6f
                val center = Offset(size.width / 2f, size.height / 2f)
                drawCircle(
                    color = Color.White.copy(0.06f),
                    radius = r,
                    center = center
                )
                drawCircle(
                    color = Color.White.copy(0.18f),
                    radius = r,
                    center = center,
                    style = Stroke(2.5f)
                )
                val norm = ((value + 12f) / 24f).coerceIn(0f, 1f)
                val angleDeg = 135f + norm * 270f
                val rad = angleDeg * (PI / 180.0)
                val end = Offset(
                    x = center.x + (cos(rad) * (r - 12f)).toFloat(),
                    y = center.y + (sin(rad) * (r - 12f)).toFloat()
                )
                val start = Offset(
                    x = center.x + (cos(rad) * (r * 0.35f)).toFloat(),
                    y = center.y + (sin(rad) * (r * 0.35f)).toFloat()
                )
                drawLine(
                    color = EqPrimary,
                    start = start,
                    end = end,
                    strokeWidth = 5f,
                    cap = StrokeCap.Round
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(label, color = EqPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        val sign = if (value > 0f) "+" else ""
        Text(
            "$sign%.1f дБ".format(value).replace('.', ','),
            color = EqMuted,
            fontSize = 11.sp
        )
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
