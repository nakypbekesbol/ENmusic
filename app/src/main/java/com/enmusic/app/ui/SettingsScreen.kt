package com.enmusic.app.ui.settings

import android.content.Context
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.enmusic.app.ui.library.Category
import com.enmusic.app.ui.library.Shape
import com.enmusic.app.ui.sound.Card
import com.enmusic.app.ui.sound.SoundRow
import kotlin.math.roundToInt

private val TextPrimary = Color(0xFFECEAE4)
private val TextSecondary = Color(0xFF9C9B95)

object EqBandsStore {
    var customEnabled by mutableStateOf(false)
    var bandCount by mutableIntStateOf(32)
    var startFreq by mutableIntStateOf(20)
    var endFreq by mutableIntStateOf(20000)

    private var loaded = false

    fun load(context: Context) {
        if (loaded) return
        loaded = true
        val p = context.getSharedPreferences("enmusic_eq_bands", Context.MODE_PRIVATE)
        customEnabled = p.getBoolean("custom", false)
        bandCount = p.getInt("count", 32).coerceIn(5, 32)
        startFreq = p.getInt("start", 20).coerceIn(5, 200)
        endFreq = p.getInt("end", 20000).coerceIn(14000, 20000)
    }

    fun save(context: Context) {
        context.getSharedPreferences("enmusic_eq_bands", Context.MODE_PRIVATE).edit()
            .putBoolean("custom", customEnabled)
            .putInt("count", bandCount)
            .putInt("start", startFreq)
            .putInt("end", endFreq)
            .apply()
    }

    fun reset(context: Context) {
        customEnabled = false
        bandCount = 32
        startFreq = 20
        endFreq = 20000
        save(context)
    }
}

private val EqIcon = Category(
    "settingsEq", "Эквалайзер", shapes = listOf(
        Shape("M6 4v16M12 4v16M18 4v16", stroke = 0xFF3E804F, width = 2f, alpha = 0.38f),
        Shape("M3.3 9a2.7 2.7 0 1 0 5.4 0a2.7 2.7 0 1 0 -5.4 0Z", fill = 0xFF62B875),
        Shape("M9.3 15.5a2.7 2.7 0 1 0 5.4 0a2.7 2.7 0 1 0 -5.4 0Z", fill = 0xFF62B875),
        Shape("M15.3 7.5a2.7 2.7 0 1 0 5.4 0a2.7 2.7 0 1 0 -5.4 0Z", fill = 0xFF62B875)
    )
)

private val PresetChips = listOf(
    5 to "5",
    10 to "10 (ISO)",
    12 to "12",
    15 to "15 (ISO)",
    16 to "16",
    24 to "24",
    31 to "31 (ISO)",
    32 to "32"
)

private enum class SettingsSub { MAIN, EQ_SETTINGS, EQ_BANDS }

@Composable
fun SettingsScreen() {
    val context = LocalContext.current
    remember { EqBandsStore.load(context) }
    var sub by rememberSaveable { mutableStateOf(SettingsSub.MAIN) }

    BackHandler(enabled = sub != SettingsSub.MAIN) {
        sub = when (sub) {
            SettingsSub.EQ_BANDS -> SettingsSub.EQ_SETTINGS
            SettingsSub.EQ_SETTINGS -> SettingsSub.MAIN
            SettingsSub.MAIN -> SettingsSub.MAIN
        }
    }

    when (sub) {
        SettingsSub.MAIN -> {
            Column(
                Modifier.fillMaxSize().background(Color.Black).statusBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 210.dp)
            ) {
                Text(
                    "Настройки",
                    Modifier.padding(start = 2.dp, top = 4.dp, bottom = 18.dp),
                    color = TextPrimary,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.03).em
                )
                Card {
                    SoundRow(EqIcon, value = "${EqBandsStore.bandCount}") {
                        sub = SettingsSub.EQ_SETTINGS
                    }
                }
            }
        }

        SettingsSub.EQ_SETTINGS -> {
            Column(
                Modifier.fillMaxSize().background(Color.Black).statusBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 210.dp)
            ) {
                Text(
                    "Эквалайзер",
                    Modifier.padding(start = 2.dp, top = 4.dp, bottom = 18.dp),
                    color = TextPrimary,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold
                )
                Card {
                    // .snd-val: название пресета, а при своих полосах — их число
                    val summary = if (EqBandsStore.customEnabled) {
                        "${EqBandsStore.bandCount}"
                    } else {
                        PresetChips.firstOrNull { it.first == EqBandsStore.bandCount }?.second
                            ?: "${EqBandsStore.bandCount}"
                    }
                    SoundRow(
                        EqIcon.copy(label = "Полосы графического эквалайзера"),
                        value = summary
                    ) {
                        sub = SettingsSub.EQ_BANDS
                    }
                }
            }
        }

        SettingsSub.EQ_BANDS -> EqBandsPage(context)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EqBandsPage(context: Context) {
    Column(
        Modifier.fillMaxSize().background(Color.Black).statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 210.dp)
    ) {
        Text(
            "Полосы графического эквалайзера",
            Modifier.padding(start = 2.dp, top = 4.dp, bottom = 16.dp),
            color = TextPrimary,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )

        // .eqs-sec-title и .eqs-sec-desc
        Text(
            "Количество полос",
            color = TextPrimary,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 2.dp, bottom = 4.dp)
        )
        Text(
            "Преднастроенное кол-во полос, включая рекомендованные ISO распределения частот",
            color = TextSecondary,
            fontSize = 12.5.sp,
            lineHeight = 17.5.sp,
            modifier = Modifier.padding(bottom = 14.dp)
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp)
        ) {
            PresetChips.forEach { (count, label) ->
                val active = EqBandsStore.bandCount == count && !EqBandsStore.customEnabled
                val shape = RoundedCornerShape(99.dp)
                Box(
                    Modifier.clip(shape)
                        .background(if (active) Color(0xFFECEAE4) else Color.White.copy(0.06f))
                        .border(
                            1.dp,
                            if (active) Color(0xFFECEAE4) else Color.White.copy(0.12f),
                            shape
                        )
                        .clickable {
                            EqBandsStore.customEnabled = false
                            EqBandsStore.bandCount = count
                            EqBandsStore.save(context)
                        }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(
                        label,
                        color = if (active) Color.Black else TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        Card {
            Row(
                Modifier.fillMaxWidth()
                    .clickable {
                        EqBandsStore.customEnabled = !EqBandsStore.customEnabled
                        EqBandsStore.save(context)
                    }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "Включить пользовательские полосы",
                    color = TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f).padding(end = 12.dp)
                )
                SettingsToggle(EqBandsStore.customEnabled)
            }
        }

        val sliderAlpha = if (EqBandsStore.customEnabled) 1f else 0.38f
        Card {
            Column(
                Modifier.fillMaxWidth()
                    .alpha(sliderAlpha)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                SliderHeader("Количество полос", "${EqBandsStore.bandCount}")
                Spacer(Modifier.height(6.dp))
                RoundSettingsSlider(
                    value = EqBandsStore.bandCount.toFloat(),
                    min = 5f,
                    max = 32f,
                    enabled = EqBandsStore.customEnabled,
                    onChange = { EqBandsStore.bandCount = it.roundToInt() },
                    onFinish = { EqBandsStore.save(context) }
                )
                RangeLabels("5", "32")
            }
        }

        Card {
            Column(
                Modifier.fillMaxWidth()
                    .alpha(sliderAlpha)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                SliderHeader("Начальная частота", "${EqBandsStore.startFreq} Гц")
                Spacer(Modifier.height(6.dp))
                RoundSettingsSlider(
                    value = EqBandsStore.startFreq.toFloat(),
                    min = 5f,
                    max = 200f,
                    enabled = EqBandsStore.customEnabled,
                    onChange = { EqBandsStore.startFreq = it.roundToInt() },
                    onFinish = { EqBandsStore.save(context) }
                )
                RangeLabels("5 Гц", "200 Гц")
            }
        }

        Card {
            Column(
                Modifier.fillMaxWidth()
                    .alpha(sliderAlpha)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                val endLabel = if (EqBandsStore.endFreq >= 1000) {
                    "${(EqBandsStore.endFreq / 1000f).roundToInt()}К"
                } else {
                    "${EqBandsStore.endFreq} Гц"
                }
                SliderHeader("Последняя частота", endLabel)
                Spacer(Modifier.height(6.dp))
                RoundSettingsSlider(
                    value = EqBandsStore.endFreq.toFloat(),
                    min = 14000f,
                    max = 20000f,
                    enabled = EqBandsStore.customEnabled,
                    onChange = { EqBandsStore.endFreq = (it / 500f).roundToInt() * 500 },
                    onFinish = { EqBandsStore.save(context) }
                )
                RangeLabels("14К", "20К")
            }
        }

        Spacer(Modifier.height(6.dp))
        Box(
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color.White.copy(0.06f))
                .border(1.dp, Color.White.copy(0.11f), RoundedCornerShape(16.dp))
                .clickable { EqBandsStore.reset(context) }
                .padding(vertical = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                "Сбросить",
                color = TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun RoundSettingsSlider(
    value: Float,
    min: Float,
    max: Float,
    enabled: Boolean,
    onChange: (Float) -> Unit,
    onFinish: () -> Unit
) {
    val span = (max - min).coerceAtLeast(0.0001f)
    Box(
        Modifier.fillMaxWidth()
            .height(28.dp)
            .pointerInput(enabled, min, max) {
                if (!enabled) return@pointerInput
                detectTapGestures { pos ->
                    val frac = (pos.x / size.width).coerceIn(0f, 1f)
                    onChange(min + frac * span)
                    onFinish()
                }
            }
            .pointerInput(enabled, min, max) {
                if (!enabled) return@pointerInput
                detectHorizontalDragGestures(
                    onDragEnd = { onFinish() },
                    onDragCancel = { onFinish() }
                ) { change, _ ->
                    change.consume()
                    val frac = (change.position.x / size.width).coerceIn(0f, 1f)
                    onChange(min + frac * span)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val pad = 9.dp.toPx()
            val cy = size.height / 2f
            val w = (size.width - pad * 2f).coerceAtLeast(1f)
            val norm = ((value - min) / span).coerceIn(0f, 1f)
            val kx = pad + norm * w

            drawLine(
                color = Color.White.copy(0.18f),
                start = Offset(pad, cy),
                end = Offset(pad + w, cy),
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawLine(
                color = TextPrimary,
                start = Offset(pad, cy),
                end = Offset(kx, cy),
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawCircle(
                color = TextPrimary,
                radius = 7.dp.toPx(),
                center = Offset(kx, cy)
            )
        }
    }
}

@Composable
private fun SliderHeader(title: String, value: String) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, color = TextPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.Medium)
        Text(value, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun RangeLabels(left: String, right: String) {
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
        Text(left, color = TextSecondary, fontSize = 11.sp)
        Text(right, color = TextSecondary, fontSize = 11.sp)
    }
}

@Composable
private fun SettingsToggle(checked: Boolean) {
    val thumb by animateDpAsState(if (checked) 20.dp else 2.dp, label = "sw")
    Box(
        Modifier.size(44.dp, 26.dp)
            .clip(CircleShape)
            .background(if (checked) Color(0xFFECEAE4) else Color.White.copy(0.14f))
    ) {
        Box(
            Modifier.align(Alignment.CenterStart)
                .offset(x = thumb)
                .size(22.dp)
                .clip(CircleShape)
                .background(if (checked) Color.Black else Color.White.copy(0.85f))
        )
    }
}
