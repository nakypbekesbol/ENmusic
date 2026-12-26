package com.enmusic.app.ui.sound

import android.content.Context
import androidx.activity.compose.BackHandler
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

private val TextPrimary = Color(0xFFECEAE4)
private val TextSecondary = Color(0xFF9C9B95)

object SoundSettingsStore {
    // Пространственное аудио: off, 3d, 8d, imax
    var spatialMode by mutableStateOf("off")
    // Real Bass: off, infra, clean, deep, hard
    var realBassMode by mutableStateOf("off")
    // Динамический бас: -5..+5
    var dynBass by mutableIntStateOf(0)

    // Ресемплер: sw, sox
    var resampType by mutableStateOf("sw")
    var resampCutoff by mutableFloatStateOf(95f)
    var resampDith by mutableStateOf("none")

    // ReplayGain: off, gain, peak
    var rgMode by mutableStateOf("off")
    var rgPreamp by mutableFloatStateOf(0f)
    var rgNoTagPreamp by mutableFloatStateOf(0f)

    // Переключатели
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
    "none" to "Нет (быстро)",
    "rpdf" to "RPDF",
    "tpdf" to "TPDF",
    "tpdf_hp" to "TPDF (High-Pass)",
    "gauss" to "Gaussian",
    "fweight" to "Shaped (F-weighted)",
    "lipshitz" to "Shaped (Lipshitz)",
    "wannamaker" to "Shaped (Wannamaker)",
    "sox_vhq" to "Shaped (SoX VHQ)"
)

@Composable
fun SpatialAudioPage(onClose: () -> Unit) {
    val context = LocalContext.current
    var bassPageOpen by androidx.compose.runtime.remember { mutableStateOf(false) }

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
        Text(
            "Пространственное аудио",
            Modifier.padding(start = 2.dp, top = 4.dp, bottom = 14.dp),
            color = TextPrimary,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold
        )

        if (bassLocked) {
            Text(
                "Отключите бас для 8D/IMAX и эквалайзера",
                color = Color(0xFFD6AB5A),
                fontSize = 12.sp,
                modifier = Modifier.padding(start = 4.dp, bottom = 10.dp)
            )
        }

        RadioCard(
            title = "Выкл",
            desc = "Обычное стерео",
            selected = SoundSettingsStore.spatialMode == "off",
            enabled = true
        ) {
            SoundSettingsStore.spatialMode = "off"
            SoundSettingsStore.save(context)
        }
        RadioCard(
            title = "3D",
            desc = "Виртуальная сцена 7.1.2 (работает вместе с басом)",
            selected = SoundSettingsStore.spatialMode == "3d",
            enabled = true
        ) {
            SoundSettingsStore.spatialMode = "3d"
            SoundSettingsStore.save(context)
        }
        RadioCard(
            title = "8D",
            desc = "Вращение звука на 360° (HRTF)",
            selected = SoundSettingsStore.spatialMode == "8d",
            enabled = !bassLocked
        ) {
            SoundSettingsStore.spatialMode = "8d"
            SoundSettingsStore.save(context)
        }
        RadioCard(
            title = "IMAX Surround",
            desc = "Кинотеатр 5.1.2 с тёплой реверберацией",
            selected = SoundSettingsStore.spatialMode == "imax",
            enabled = !bassLocked
        ) {
            SoundSettingsStore.spatialMode = "imax"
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
                    .padding(horizontal = 16.dp, vertical = 15.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Real Bass", color = TextPrimary, fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        "При включении 8D и IMAX отключаются",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                }
                val rbLabel = RealBassOptions.firstOrNull { it.first == SoundSettingsStore.realBassMode }?.second?.first ?: "Выкл"
                Text(rbLabel, color = TextSecondary, fontSize = 13.5.sp)
            }
        }

        Card {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                Row(
                    Modifier.fillMaxWidth(),
                    Arrangement.SpaceBetween,
                    Alignment.CenterVertically
                ) {
                    Text("Динамический бас", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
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
        Text(
            "Real Bass",
            Modifier.padding(start = 2.dp, top = 4.dp, bottom = 16.dp),
            color = TextPrimary,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold
        )
        RealBassOptions.forEach { (id, info) ->
            RadioCard(
                title = info.first,
                desc = info.second,
                selected = SoundSettingsStore.realBassMode == id,
                enabled = true
            ) {
                SoundSettingsStore.realBassMode = id
                if (id != "off" && (SoundSettingsStore.spatialMode == "8d" || SoundSettingsStore.spatialMode == "imax")) {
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
        DitheringOptions.forEach { (id, label) ->
            RadioCard(
                title = label,
                desc = null,
                selected = SoundSettingsStore.resampDith == id,
                enabled = true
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

@Composable
private fun RadioCard(
    title: String,
    desc: String?,
    selected: Boolean,
    enabled: Boolean,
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
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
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
