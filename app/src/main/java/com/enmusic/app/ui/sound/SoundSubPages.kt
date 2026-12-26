package com.enmusic.app.ui.sound

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

private val TextPrimary = Color(0xFFECEAE4)
private val TextSecondary = Color(0xFF9C9B95)

object SoundSettingsStore {
    var spatialMode by mutableStateOf("off")
    var realBassMode by mutableStateOf("off")
    var dynBass by mutableIntStateOf(0)

    var resampType by mutableStateOf("sw")
    var resampCutoff by mutableFloatStateOf(95f)
    var resampDith by mutableStateOf("none")

    var rgMode by mutableStateOf("off")
    var rgPreamp by mutableFloatStateOf(0f)
    var rgNoTagPreamp by mutableFloatStateOf(0f)

    var directSound by mutableStateOf(false)
    var loudnessNorm by mutableStateOf(false)
    var crossfade by mutableStateOf(false)
    var crossfadeSec by mutableFloatStateOf(4f)

    private var loaded = false

    val isBassActive: Boolean
        get() = realBassMode != "off" || dynBass != 0

    fun load(context: Context) {
        if (loaded) return
        loaded = true
        val p = context.getSharedPreferences("enmusic_sound_cfg", Context.MODE_PRIVATE)
        spatialMode = p.getString("spatial", "off") ?: "off"
        realBassMode = p.getString("rb", "off") ?: "off"
        dynBass = p.getInt("dbass", 0).coerceIn(-5, 5)
        resampType = p.getString("rs_type", "sw") ?: "sw"
        resampCutoff = p.getFloat("rs_cut", 95f).coerceIn(80f, 99f)
        resampDith = p.getString("rs_dith", "none") ?: "none"
        rgMode = p.getString("rg_mode", "off") ?: "off"
        rgPreamp = p.getFloat("rg_pre", 0f).coerceIn(-16f, 16f)
        rgNoTagPreamp = p.getFloat("rg_nopre", 0f).coerceIn(-16f, 16f)
        directSound = p.getBoolean("ds", false)
        loudnessNorm = p.getBoolean("ln", false)
        crossfade = p.getBoolean("cf", false)
        crossfadeSec = p.getFloat("cf_sec", 4f).coerceIn(1f, 12f)
    }

    fun save(context: Context) {
        context.getSharedPreferences("enmusic_sound_cfg", Context.MODE_PRIVATE).edit()
            .putString("spatial", spatialMode)
            .putString("rb", realBassMode)
            .putInt("dbass", dynBass)
            .putString("rs_type", resampType)
            .putFloat("rs_cut", resampCutoff)
            .putString("rs_dith", resampDith)
            .putString("rg_mode", rgMode)
            .putFloat("rg_pre", rgPreamp)
            .putFloat("rg_nopre", rgNoTagPreamp)
            .putBoolean("ds", directSound)
            .putBoolean("ln", loudnessNorm)
            .putBoolean("cf", crossfade)
            .putFloat("cf_sec", crossfadeSec)
            .apply()
    }

    fun spatialSummary(): String = when (spatialMode) {
        "3d" -> "3D"
        "8d" -> "8D"
        "imax" -> "IMAX"
        else -> if (realBassMode != "off") "Real Bass" else "Выкл"
    }

    fun rgSummary(): String = when (rgMode) {
        "gain" -> "Усиление"
        "peak" -> "Пик"
        else -> "Выкл"
    }
}

private val RealBassOptions = listOf(
    "off" to ("Выкл" to "Обычное звучание без усиления баса"),
    "infra" to ("Инфра бас" to "Глубокий суббас и мягкий удар"),
    "clean" to ("Чистый бас" to "Плотный низ без гула и перегрузки"),
    "deep" to ("Глубокий бас" to "Широкий объёмный низ для наушников"),
    "hard" to ("Хард бас" to "Максимальный панч и плотность удара")
)

private val DitheringOptions = listOf(
    Triple("none", "Нет (быстро)", null),
    Triple("rpdf", "RPDF", "Прямоугольный (низкий шум)"),
    Triple("tpdf", "TPDF", "Треугольный (стандарт Hi-Fi)"),
    Triple("tpdf_hp", "TPDF (High-Pass)", "Сдвиг шума вверх"),
    Triple("gauss", "Gaussian", "Мягкий аналоговый шум"),
    Triple("fweight", "Shaped (F-weighted)", "Психоакустическая форма"),
    Triple("lipshitz", "Shaped (Lipshitz)", "Минимальный слышимый шум"),
    Triple("wannamaker", "Shaped (Wannamaker)", "Для 16-бит FLAC/CD"),
    Triple("sox_vhq", "Shaped (SoX VHQ)", "Максимальная точность")
)

@Composable
private fun SpIconTile(selected: Boolean = false, content: DrawScope.() -> Unit) {
    val shape = RoundedCornerShape(11.dp)
    Box(
        Modifier.size(34.dp)
            .clip(shape)
            .background(if (selected) Color(0xFFECEAE4).copy(0.16f) else Color.White.copy(0.06f))
            .border(
                1.dp,
                if (selected) Color(0xFFECEAE4).copy(0.45f) else Color.White.copy(0.08f),
                shape
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.size(22.dp)) {
            scale(size.width / 24f, pivot = Offset.Zero) {
                content()
            }
        }
    }
}

private fun DrawScope.drawSp3d() {
    val p = PathParser().parsePathString("M7.4 19.6c0-2.6 2.1-4.3 4.6-4.3s4.6 1.7 4.6 4.3").toPath()
    drawCircle(Color(0xFF867FD9), 2.7f, Offset(12f, 11.2f))
    drawPath(p, Color(0xFF867FD9).copy(0.9f), style = Stroke(1.9f, cap = StrokeCap.Round))
    drawCircle(Color(0xFF867FD9).copy(0.88f), 1.9f, Offset(12f, 4.4f))
    drawCircle(Color(0xFF544F96).copy(0.62f), 1.9f, Offset(5.2f, 9.2f))
    drawCircle(Color(0xFF544F96).copy(0.62f), 1.9f, Offset(18.8f, 9.2f))
}

private fun DrawScope.drawSp8d() {
    val body = PathParser().parsePathString("M7.8 17.5c0-2.4 1.9-3.9 4.2-3.9s4.2 1.5 4.2 3.9").toPath()
    val arcL = PathParser().parsePathString("M6.8 6.4A7.6 7.6 0 0 0 6.8 15").toPath()
    val arrL = PathParser().parsePathString("M5.1 13.8l1.8 1.5 1.1-2.1").toPath()
    val arcR = PathParser().parsePathString("M17.2 15A7.6 7.6 0 0 0 17.2 6.4").toPath()
    val arrR = PathParser().parsePathString("M18.9 7.6l-1.8-1.5-1.1 2.1").toPath()
    drawCircle(Color(0xFF5AB5C4), 2.6f, Offset(12f, 9.5f))
    drawPath(body, Color(0xFF5AB5C4).copy(0.9f), style = Stroke(1.8f, cap = StrokeCap.Round))
    drawPath(arcL, Color(0xFF387B87).copy(0.65f), style = Stroke(1.65f, cap = StrokeCap.Round))
    drawPath(arrL, Color(0xFF5AB5C4).copy(0.88f), style = Stroke(1.5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawPath(arcR, Color(0xFF387B87).copy(0.65f), style = Stroke(1.65f, cap = StrokeCap.Round))
    drawPath(arrR, Color(0xFF5AB5C4).copy(0.88f), style = Stroke(1.5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

private fun DrawScope.drawSpImax() {
    val scr = PathParser().parsePathString("M2.6 7.4c5.8 1.5 13 1.5 18.8 0v8.2c-5.8-1.4-13-1.4-18.8 0V7.4z").toPath()
    val tri = PathParser().parsePathString("M10.2 9.4l4.4 2.1-4.4 2.1V9.4z").toPath()
    drawRoundRect(Color(0xFF6B9ED9).copy(0.82f), Offset(8.8f, 1.8f), Size(6.4f, 3.2f), CornerRadius(1.2f, 1.2f))
    drawCircle(Color.Black, 0.8f, Offset(12f, 3.4f))
    drawPath(scr, Color(0xFF426B99).copy(0.2f))
    drawPath(scr, Color(0xFF426B99), style = Stroke(1.65f, join = StrokeJoin.Round))
    drawPath(tri, Color(0xFF6B9ED9).copy(0.96f))
    drawRoundRect(Color(0xFF6B9ED9).copy(0.85f), Offset(3.6f, 17.8f), Size(6.8f, 3.8f), CornerRadius(1.3f, 1.3f))
    drawCircle(Color.Black, 0.95f, Offset(7f, 19.7f))
    drawRoundRect(Color(0xFF6B9ED9).copy(0.85f), Offset(13.6f, 17.8f), Size(6.8f, 3.8f), CornerRadius(1.3f, 1.3f))
    drawCircle(Color.Black, 0.95f, Offset(17f, 19.7f))
}

private fun DrawScope.drawRbTower() {
    drawRoundRect(Color(0xFF8C3943).copy(0.16f), Offset(6.5f, 2.2f), Size(11f, 19.6f), CornerRadius(2.8f, 2.8f))
    drawRoundRect(Color(0xFF8C3943), Offset(6.5f, 2.2f), Size(11f, 19.6f), CornerRadius(2.8f, 2.8f), style = Stroke(1.7f))
    drawCircle(Color(0xFFD45D6A).copy(0.92f), 3.1f, Offset(12f, 8.2f), style = Stroke(1.65f))
    drawCircle(Color(0xFFD45D6A), 1.2f, Offset(12f, 8.2f))
    drawCircle(Color(0xFFD45D6A).copy(0.92f), 3.1f, Offset(12f, 15.8f), style = Stroke(1.65f))
    drawCircle(Color(0xFFD45D6A), 1.2f, Offset(12f, 15.8f))
    drawLine(Color(0xFF8C3943).copy(0.5f), Offset(9.6f, 4.1f), Offset(14.4f, 4.1f), 1.4f, cap = StrokeCap.Round)
}

private fun DrawScope.drawDynBass() {
    val note = PathParser().parsePathString("M10.9 14.5V8.6l4.7-1.1v5.8").toPath()
    drawRoundRect(Color(0xFF8C443A).copy(0.18f), Offset(2.6f, 2.4f), Size(18.8f, 19.2f), CornerRadius(3.8f, 3.8f))
    drawRoundRect(Color(0xFF8C443A).copy(0.68f), Offset(2.6f, 2.4f), Size(18.8f, 19.2f), CornerRadius(3.8f, 3.8f), style = Stroke(1.6f))
    drawCircle(Color(0xFF8C443A).copy(0.14f), 6.8f, Offset(12f, 12f))
    drawCircle(Color(0xFF8C443A).copy(0.62f), 6.8f, Offset(12f, 12f), style = Stroke(1.6f))
    drawCircle(Color(0xFF8C443A).copy(0.48f), 2.6f, Offset(12f, 12f))
    drawPath(note, Color(0xFFD46D5E), style = Stroke(1.75f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawCircle(Color(0xFFD46D5E), 1.6f, Offset(9.6f, 14.8f))
    drawCircle(Color(0xFFD46D5E), 1.6f, Offset(14.3f, 13.7f))
}

private fun DrawScope.drawRbInfra() {
    drawRoundRect(Color(0xFF82343E).copy(0.16f), Offset(3.5f, 3.5f), Size(17f, 17f), CornerRadius(3.4f, 3.4f))
    drawRoundRect(Color(0xFF82343E), Offset(3.5f, 3.5f), Size(17f, 17f), CornerRadius(3.4f, 3.4f), style = Stroke(1.75f))
    drawCircle(Color(0xFFCC5866).copy(0.92f), 5.2f, Offset(12f, 12f), style = Stroke(1.75f))
    drawCircle(Color(0xFFCC5866), 2.2f, Offset(12f, 12f))
}

private fun DrawScope.drawRbClean() {
    drawRoundRect(Color(0xFF447096).copy(0.16f), Offset(5.5f, 2.6f), Size(13f, 18.8f), CornerRadius(3f, 3f))
    drawRoundRect(Color(0xFF447096), Offset(5.5f, 2.6f), Size(13f, 18.8f), CornerRadius(3f, 3f), style = Stroke(1.7f))
    drawCircle(Color(0xFF6FA8D9).copy(0.95f), 1.8f, Offset(12f, 7.4f))
    drawCircle(Color(0xFF6FA8D9).copy(0.92f), 3.8f, Offset(12f, 14.8f), style = Stroke(1.7f))
    drawCircle(Color(0xFF6FA8D9), 1.4f, Offset(12f, 14.8f))
}

private fun DrawScope.drawRbDeep() {
    drawRoundRect(Color(0xFF8C5331).copy(0.16f), Offset(2.2f, 6.2f), Size(19.6f, 11.6f), CornerRadius(3f, 3f))
    drawRoundRect(Color(0xFF8C5331), Offset(2.2f, 6.2f), Size(19.6f, 11.6f), CornerRadius(3f, 3f), style = Stroke(1.75f))
    drawCircle(Color(0xFFD48554).copy(0.92f), 3.2f, Offset(7.8f, 12f), style = Stroke(1.65f))
    drawCircle(Color(0xFFD48554), 1.2f, Offset(7.8f, 12f))
    drawCircle(Color(0xFFD48554).copy(0.92f), 3.2f, Offset(16.2f, 12f), style = Stroke(1.65f))
    drawCircle(Color(0xFFD48554), 1.2f, Offset(16.2f, 12f))
}

private fun DrawScope.drawRbHard() {
    drawRoundRect(Color(0xFF823550).copy(0.16f), Offset(3f, 3f), Size(18f, 18f), CornerRadius(3.2f, 3.2f))
    drawRoundRect(Color(0xFF823550), Offset(3f, 3f), Size(18f, 18f), CornerRadius(3.2f, 3.2f), style = Stroke(1.7f))
    listOf(Offset(8.2f, 8.2f), Offset(15.8f, 8.2f), Offset(8.2f, 15.8f), Offset(15.8f, 15.8f)).forEach { c ->
        drawCircle(Color(0xFFC9577F).copy(0.92f), 2.7f, c, style = Stroke(1.5f))
        drawCircle(Color(0xFFC9577F), 1f, c)
    }
}

@Composable
fun SpatialAudioPage(onClose: () -> Unit) {
    val context = LocalContext.current
    var bassPageOpen by remember { mutableStateOf(false) }

    BackHandler {
        if (bassPageOpen) bassPageOpen = false else onClose()
    }

    if (bassPageOpen) {
        RealBassPage { bassPageOpen = false }
        return
    }

    val bassLocked = SoundSettingsStore.isBassActive

    Column(
        Modifier.fillMaxSize().background(Color.Black).statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 170.dp)
    ) {
        PageHead("Пространственное") {
            SoundSettingsStore.spatialMode = "off"
            SoundSettingsStore.save(context)
        }

        if (bassLocked) {
            Text(
                "Отключите бас для 8D/IMAX и эквалайзера",
                color = Color(0xFFD6AB5A),
                fontSize = 12.sp,
                modifier = Modifier.padding(start = 4.dp, bottom = 10.dp)
            )
        }

        RadioCard(
            title = "3D",
            desc = "Виртуальная сцена 7.1.2 (работает вместе с басом)",
            selected = SoundSettingsStore.spatialMode == "3d",
            enabled = true,
            leadingIcon = { SpIconTile(SoundSettingsStore.spatialMode == "3d") { drawSp3d() } }
        ) {
            // Повторное нажатие выключает режим, как в HTML
            SoundSettingsStore.spatialMode =
                if (SoundSettingsStore.spatialMode == "3d") "off" else "3d"
            SoundSettingsStore.save(context)
        }
        RadioCard(
            title = "8D",
            desc = "Вращение звука на 360° (HRTF)",
            selected = SoundSettingsStore.spatialMode == "8d",
            enabled = !bassLocked,
            leadingIcon = { SpIconTile(SoundSettingsStore.spatialMode == "8d") { drawSp8d() } }
        ) {
            // Повторное нажатие выключает режим, как в HTML
            SoundSettingsStore.spatialMode =
                if (SoundSettingsStore.spatialMode == "8d") "off" else "8d"
            SoundSettingsStore.save(context)
        }
        RadioCard(
            title = "IMAX Surround",
            desc = "Кинотеатр 5.1.2 с тёплой реверберацией",
            selected = SoundSettingsStore.spatialMode == "imax",
            enabled = !bassLocked,
            leadingIcon = { SpIconTile(SoundSettingsStore.spatialMode == "imax") { drawSpImax() } }
        ) {
            // Повторное нажатие выключает режим, как в HTML
            SoundSettingsStore.spatialMode =
                if (SoundSettingsStore.spatialMode == "imax") "off" else "imax"
            SoundSettingsStore.save(context)
        }

        Spacer(Modifier.height(10.dp))
        Text(
            "БАС",
            color = TextSecondary,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
        )

        Card {
            Row(
                Modifier.fillMaxWidth()
                    .clickable { bassPageOpen = true }
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SpIconTile(SoundSettingsStore.realBassMode != "off") { drawRbTower() }
                Text(
                    "Real Bass",
                    color = TextPrimary,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                val rbLabel = RealBassOptions.firstOrNull { it.first == SoundSettingsStore.realBassMode }?.second?.first ?: "Выкл"
                Text(rbLabel, color = TextSecondary, fontSize = 13.sp)
            }
        }

        Card {
            Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp)) {
                Row(
                    Modifier.fillMaxWidth(),
                    Arrangement.SpaceBetween,
                    Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SpIconTile(SoundSettingsStore.dynBass != 0) { drawDynBass() }
                        Text("Динамический бас", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    }
                    Text(
                        if (SoundSettingsStore.dynBass > 0) "+${SoundSettingsStore.dynBass}" else "${SoundSettingsStore.dynBass}",
                        color = TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Slider(
                    value = SoundSettingsStore.dynBass.toFloat(),
                    onValueChange = {
                        val v = it.roundToInt().coerceIn(-5, 5)
                        SoundSettingsStore.dynBass = v
                        if (v != 0 && (SoundSettingsStore.spatialMode == "8d" || SoundSettingsStore.spatialMode == "imax")) {
                            SoundSettingsStore.spatialMode = "off"
                        }
                    },
                    onValueChangeFinished = { SoundSettingsStore.save(context) },
                    valueRange = -5f..5f,
                    steps = 9,
                    colors = SliderDefaults.colors(
                        thumbColor = TextPrimary,
                        activeTrackColor = TextPrimary
                    )
                )
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                    Text("-5", color = TextSecondary, fontSize = 11.sp)
                    Text("0", color = TextSecondary, fontSize = 11.sp)
                    Text("+5", color = TextSecondary, fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
private fun RealBassPage(onClose: () -> Unit) {
    val context = LocalContext.current
    BackHandler(onBack = onClose)

    Column(
        Modifier.fillMaxSize().background(Color.Black).statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 170.dp)
    ) {
        PageHead("Real Bass") {
            SoundSettingsStore.realBassMode = "off"
            SoundSettingsStore.save(context)
        }
        RealBassOptions.filter { it.first != "off" }.forEach { (id, info) ->
            val selected = SoundSettingsStore.realBassMode == id
            RadioCard(
                title = info.first,
                desc = info.second,
                selected = selected,
                enabled = true,
                leadingIcon = {
                    SpIconTile(selected) {
                        when (id) {
                            "infra" -> drawRbInfra()
                            "clean" -> drawRbClean()
                            "deep" -> drawRbDeep()
                            "hard" -> drawRbHard()
                        }
                    }
                }
            ) {
                // Повторное нажатие выключает режим, как в HTML
                val next = if (selected) "off" else id
                SoundSettingsStore.realBassMode = next
                if (next != "off" && (SoundSettingsStore.spatialMode == "8d" || SoundSettingsStore.spatialMode == "imax")) {
                    SoundSettingsStore.spatialMode = "off"
                }
                SoundSettingsStore.save(context)
            }
        }
    }
}

@Composable
fun ResamplerPage(onClose: () -> Unit) {
    val context = LocalContext.current
    BackHandler(onBack = onClose)

    Column(
        Modifier.fillMaxSize().background(Color.Black).statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 170.dp)
    ) {
        Text(
            "Ресемплер",
            Modifier.padding(start = 2.dp, top = 4.dp, bottom = 16.dp),
            color = TextPrimary,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold
        )

        RadioCard(
            title = "SW — высокое качество",
            desc = "Стандартный программный ресемплер",
            selected = SoundSettingsStore.resampType == "sw",
            enabled = true
        ) {
            SoundSettingsStore.resampType = "sw"
            SoundSettingsStore.save(context)
        }
        RadioCard(
            title = "SoX — очень высокое качество",
            desc = "Максимальная точность, высокое энергопотребление",
            selected = SoundSettingsStore.resampType == "sox",
            enabled = true
        ) {
            SoundSettingsStore.resampType = "sox"
            SoundSettingsStore.save(context)
        }

        Card {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                Row(
                    Modifier.fillMaxWidth(),
                    Arrangement.SpaceBetween,
                    Alignment.CenterVertically
                ) {
                    Text("Частотный срез", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    Text(
                        "%.1f%%".format(SoundSettingsStore.resampCutoff).replace('.', ','),
                        color = TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Slider(
                    value = SoundSettingsStore.resampCutoff,
                    onValueChange = { SoundSettingsStore.resampCutoff = (it * 2f).roundToInt() / 2f },
                    onValueChangeFinished = { SoundSettingsStore.save(context) },
                    valueRange = 80f..99f,
                    colors = SliderDefaults.colors(
                        thumbColor = TextPrimary,
                        activeTrackColor = TextPrimary
                    )
                )
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                    Text("80,0%", color = TextSecondary, fontSize = 11.sp)
                    Text("99,0%", color = TextSecondary, fontSize = 11.sp)
                }
            }
        }

        Text(
            "Дизеринг",
            color = TextSecondary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 8.dp)
        )
        DitheringOptions.forEach { (id, label, desc) ->
            DitherOption(
                title = label,
                desc = desc,
                selected = SoundSettingsStore.resampDith == id
            ) {
                SoundSettingsStore.resampDith = id
                SoundSettingsStore.save(context)
            }
        }

        Spacer(Modifier.height(6.dp))
        Box(
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color.White.copy(0.06f))
                .border(1.dp, Color.White.copy(0.11f), RoundedCornerShape(16.dp))
                .clickable {
                    SoundSettingsStore.resampType = "sw"
                    SoundSettingsStore.resampCutoff = 95f
                    SoundSettingsStore.resampDith = "none"
                    SoundSettingsStore.save(context)
                }
                .padding(vertical = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Text("Сбросить", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun ReplayGainPage(onClose: () -> Unit) {
    val context = LocalContext.current
    BackHandler(onBack = onClose)
    val slidersEnabled = SoundSettingsStore.rgMode != "off"

    Column(
        Modifier.fillMaxSize().background(Color.Black).statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 170.dp)
    ) {
        Text(
            "ReplayGain",
            Modifier.padding(start = 2.dp, top = 4.dp, bottom = 16.dp),
            color = TextPrimary,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            "Режим",
            color = TextSecondary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
        )

        RadioCard(
            title = "Не применять",
            desc = "Усиление ReplayGain отключено",
            selected = SoundSettingsStore.rgMode == "off",
            enabled = true
        ) {
            SoundSettingsStore.rgMode = "off"
            SoundSettingsStore.save(context)
        }
        RadioCard(
            title = "Применить усиление",
            desc = "Выравнивание громкости по тегам RG",
            selected = SoundSettingsStore.rgMode == "gain",
            enabled = true
        ) {
            SoundSettingsStore.rgMode = "gain"
            SoundSettingsStore.save(context)
        }
        RadioCard(
            title = "Применить, без перегрузки (пик)",
            desc = "С защитой от клиппинга по пиковому уровню",
            selected = SoundSettingsStore.rgMode == "peak",
            enabled = true
        ) {
            SoundSettingsStore.rgMode = "peak"
            SoundSettingsStore.save(context)
        }

        Card {
            Column(
                Modifier.fillMaxWidth()
                    .alpha(if (slidersEnabled) 1f else 0.38f)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    Arrangement.SpaceBetween,
                    Alignment.CenterVertically
                ) {
                    Text(
                        "RG Преамп",
                        color = TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    )
                    Text(
                        formatDb(SoundSettingsStore.rgPreamp),
                        color = TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        textAlign = TextAlign.End
                    )
                }
                Slider(
                    value = SoundSettingsStore.rgPreamp,
                    onValueChange = { if (slidersEnabled) SoundSettingsStore.rgPreamp = (it * 2f).roundToInt() / 2f },
                    onValueChangeFinished = { SoundSettingsStore.save(context) },
                    valueRange = -16f..16f,
                    enabled = slidersEnabled,
                    colors = SliderDefaults.colors(
                        thumbColor = TextPrimary,
                        activeTrackColor = TextPrimary
                    )
                )
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                    Text("-16 дБ", color = TextSecondary, fontSize = 11.sp)
                    Text("0", color = TextSecondary, fontSize = 11.sp)
                    Text("+16 дБ", color = TextSecondary, fontSize = 11.sp)
                }
            }
        }

        Card {
            Column(
                Modifier.fillMaxWidth()
                    .alpha(if (slidersEnabled) 1f else 0.38f)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    Arrangement.SpaceBetween,
                    Alignment.CenterVertically
                ) {
                    Text(
                        "Преамп для треков без тегов RG",
                        color = TextPrimary,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    )
                    Text(
                        formatDb(SoundSettingsStore.rgNoTagPreamp),
                        color = TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        textAlign = TextAlign.End
                    )
                }
                Slider(
                    value = SoundSettingsStore.rgNoTagPreamp,
                    onValueChange = { if (slidersEnabled) SoundSettingsStore.rgNoTagPreamp = (it * 2f).roundToInt() / 2f },
                    onValueChangeFinished = { SoundSettingsStore.save(context) },
                    valueRange = -16f..16f,
                    enabled = slidersEnabled,
                    colors = SliderDefaults.colors(
                        thumbColor = TextPrimary,
                        activeTrackColor = TextPrimary
                    )
                )
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                    Text("-16 дБ", color = TextSecondary, fontSize = 11.sp)
                    Text("0", color = TextSecondary, fontSize = 11.sp)
                    Text("+16 дБ", color = TextSecondary, fontSize = 11.sp)
                }
            }
        }

        Spacer(Modifier.height(6.dp))
        Box(
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color.White.copy(0.06f))
                .border(1.dp, Color.White.copy(0.11f), RoundedCornerShape(16.dp))
                .clickable {
                    SoundSettingsStore.rgMode = "off"
                    SoundSettingsStore.rgPreamp = 0f
                    SoundSettingsStore.rgNoTagPreamp = 0f
                    SoundSettingsStore.save(context)
                }
                .padding(vertical = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Text("Сбросить", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

private fun formatDb(v: Float): String {
    val sign = if (v > 0f) "+" else ""
    return "$sign%.1f дБ".format(v).replace('.', ',')
}

// .eq-page-head: заголовок и пилюля «Выкл»
@Composable
private fun PageHead(title: String, onOff: () -> Unit) {
    val pill = RoundedCornerShape(99.dp)
    Row(
        Modifier.fillMaxWidth().padding(bottom = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            title,
            modifier = Modifier.weight(1f),
            color = Color.White,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.02).em
        )
        Box(
            Modifier.clip(pill)
                .background(Color.White.copy(0.06f))
                .border(1.dp, Color.White.copy(0.16f), pill)
                .clickable(onClick = onOff)
                .padding(horizontal = 12.dp, vertical = 5.dp),
            contentAlignment = Alignment.Center
        ) {
            Text("Выкл", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight(620))
        }
    }
}

// .rs-dith-opt
@Composable
private fun DitherOption(title: String, desc: String?, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        Modifier.fillMaxWidth()
            .padding(bottom = 8.dp)
            .clip(shape)
            .background(
                if (selected) TextPrimary.copy(alpha = 0.11f) else Color.White.copy(0.035f)
            )
            .border(
                1.dp,
                if (selected) TextPrimary.copy(alpha = 0.62f) else Color.White.copy(0.09f),
                shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = TextPrimary, fontSize = 14.5.sp, fontWeight = FontWeight(650))
            if (desc != null) {
                Text(
                    desc,
                    color = TextSecondary,
                    fontSize = 11.5.sp,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
        Box(
            Modifier.size(18.dp)
                .border(1.8.dp, if (selected) TextPrimary else Color.White.copy(0.35f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(TextPrimary))
            }
        }
    }
}

@Composable
private fun RadioCard(
    title: String,
    desc: String?,
    selected: Boolean,
    enabled: Boolean,
    leadingIcon: (@Composable () -> Unit)? = null,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(18.dp)
    Row(
        Modifier.fillMaxWidth()
            .padding(bottom = 8.dp)
            .alpha(if (enabled) 1f else 0.36f)
            .clip(shape)
            .background(if (selected) Color.White.copy(0.09f) else Color.White.copy(0.035f))
            .border(
                1.dp,
                if (selected) Color(0xFFECEAE4).copy(0.55f) else Color.White.copy(0.09f),
                shape
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (leadingIcon != null) leadingIcon()
        Column(Modifier.weight(1f)) {
            Text(title, color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            if (!desc.isNullOrBlank()) {
                Text(desc, color = TextSecondary, fontSize = 12.sp, modifier = Modifier.padding(top = 2.dp))
            }
        }
        Box(
            Modifier.size(20.dp)
                .border(
                    2.dp,
                    if (selected) TextPrimary else Color.White.copy(0.35f),
                    CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                Box(Modifier.size(9.dp).clip(CircleShape).background(TextPrimary))
            }
        }
    }
}
