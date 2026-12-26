package com.enmusic.app.ui.sound

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.enmusic.app.playback.Equalizer
import com.enmusic.app.ui.library.Category
import kotlin.math.roundToInt

private val TextPrimary = Color(0xFFECEAE4)
private val TextSecondary = Color(0xFF9C9B95)

private enum class SoundSub { MAIN, EQ, SPATIAL, RESAMPLER, REPLAYGAIN }

@Composable
fun SoundScreen() {
    val context = LocalContext.current
    remember {
        Equalizer.load(context)
        SoundSettingsStore.load(context)
    }
    var sub by rememberSaveable { mutableStateOf(SoundSub.MAIN) }

    when (sub) {
        SoundSub.EQ -> {
            EqualizerPage { sub = SoundSub.MAIN }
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

    val bassLocked = SoundSettingsStore.isBassActive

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
            Box(Modifier.alpha(if (bassLocked) 0.38f else 1f)) {
                SoundRow(
                    SoundIcons[0],
                    value = if (bassLocked) "Бас" else if (Equalizer.enabled) "Вкл" else "Выкл"
                ) {
                    if (!bassLocked) sub = SoundSub.EQ
                }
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
                    Slider(
                        value = SoundSettingsStore.crossfadeSec,
                        onValueChange = { SoundSettingsStore.crossfadeSec = it },
                        onValueChangeFinished = { SoundSettingsStore.save(context) },
                        valueRange = 1f..12f,
                        steps = 10,
                        colors = SliderDefaults.colors(
                            thumbColor = TextPrimary,
                            activeTrackColor = TextPrimary
                        )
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

@Composable
fun BottomNav(
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    miniPlayer: @Composable () -> Unit = {}
) {
    val dock = RoundedCornerShape(26.dp)
    Column(
        modifier.navigationBarsPadding()
            .padding(start = 14.dp, end = 14.dp, bottom = 16.dp)
            .fillMaxWidth().clip(dock)
            .background(Color(0xF2101214))
            .border(1.dp, Color.White.copy(alpha = 0.14f), dock)
            .padding(start = 4.dp, end = 4.dp, top = 9.dp, bottom = 9.dp)
    ) {
        Box(Modifier.padding(horizontal = 6.dp)) { miniPlayer() }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            NavIcons.forEachIndexed { index, icon ->
                val shape = RoundedCornerShape(16.dp)
                val active = index == selected
                Box(
                    Modifier.weight(1f).height(48.dp).clip(shape)
                        .then(
                            if (active) Modifier
                                .background(
                                    Brush.linearGradient(
                                        listOf(Color.White.copy(0.12f), Color.White.copy(0.045f))
                                    )
                                )
                                .border(1.dp, Color.White.copy(0.16f), shape)
                            else Modifier
                        )
                        .clickable { onSelect(index) },
                    contentAlignment = Alignment.Center
                ) {
                    VectorIcon(icon, if (active) 28.6.dp else 27.dp)
                }
            }
        }
    }
}

@Composable
private fun EqualizerPage(onClose: () -> Unit) {
    val context = LocalContext.current
    BackHandler(onBack = onClose)

    LazyColumn(
        Modifier.fillMaxSize().background(Color.Black).statusBarsPadding()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 20.dp, bottom = 170.dp)
    ) {
        item {
            Text("Эквалайзер", color = TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            if (!Equalizer.supported) {
                Text("Не поддерживается на этом устройстве", color = TextSecondary)
            }
            Row(Modifier.padding(vertical = 16.dp), Arrangement.spacedBy(20.dp)) {
                Text(
                    if (Equalizer.enabled) "Включён" else "Выключен",
                    Modifier.clickable {
                        Equalizer.switch(!Equalizer.enabled)
                        Equalizer.save(context)
                    },
                    color = TextPrimary, fontWeight = FontWeight.Bold
                )
                Text(
                    "Сбросить",
                    Modifier.clickable {
                        Equalizer.reset()
                        Equalizer.save(context)
                    },
                    color = TextSecondary
                )
            }
        }
        items(Equalizer.BANDS) { i ->
            val f = Equalizer.frequencies[i]
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (f < 1000) "${f.roundToInt()} Гц" else "%.1f кГц".format(f / 1000),
                    Modifier.width(68.dp), color = TextSecondary, fontSize = 11.sp
                )
                Slider(
                    value = Equalizer.gains[i],
                    onValueChange = { Equalizer.setGain(i, it) },
                    onValueChangeFinished = { Equalizer.save(context) },
                    valueRange = -12f..12f,
                    modifier = Modifier.weight(1f),
                    colors = SliderDefaults.colors(
                        thumbColor = TextPrimary, activeTrackColor = TextPrimary
                    )
                )
                Text(
                    "%+d".format(Equalizer.gains[i].roundToInt()),
                    Modifier.width(30.dp), color = TextPrimary, fontSize = 11.sp
                )
            }
        }
    }
}
