package com.enmusic.app.playback

import android.content.Context
import android.media.audiofx.DynamicsProcessing
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlin.math.pow

data class EqPreset(val name: String, val curve: List<Float>)

object Equalizer {
    val Presets = listOf(
        EqPreset("Плоский", listOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f)),
        EqPreset("Бас буст", listOf(6f, 5f, 4f, 2f, 0f, 0f, 0f, 0f, 0f, 0f)),
        EqPreset("Бас + Высокие", listOf(5.5f, 4f, 2f, 0f, -1f, 0f, 1.5f, 3f, 4.5f, 5f)),
        EqPreset("Вокал", listOf(-2f, -1f, 0f, 2f, 4f, 4f, 3f, 1f, 0f, -1f)),
        EqPreset("Поп", listOf(-1f, 1.5f, 3.5f, 4f, 2f, 0f, -1f, 1f, 2.5f, 3f)),
        EqPreset("Рок", listOf(4.5f, 3.5f, 2f, 0f, -1.5f, 0f, 2.5f, 4f, 4.5f, 5f)),
        EqPreset("Джаз", listOf(3f, 2f, 1f, 2f, -1f, -1f, 0f, 1.5f, 2.5f, 3f)),
        EqPreset("Классика", listOf(4f, 3f, 2f, 1f, -1f, -1f, 0f, 2f, 3f, 4f)),
        EqPreset("Хип-Хоп", listOf(6f, 5f, 3f, 1f, -1f, -1f, 1f, 2f, 3f, 4f)),
        EqPreset("Электро", listOf(5f, 4f, 2f, 0f, -2f, 1f, 2.5f, 4f, 5f, 5f)),
        EqPreset("Метал", listOf(5f, 3.5f, 1f, -2f, -2.5f, 0f, 2f, 3.5f, 4.5f, 5f)),
        EqPreset("Наушники", listOf(3.5f, 2.5f, 1f, -0.5f, 0f, 1f, 2f, 3f, 3.5f, 2.5f)),
        EqPreset("Кинотеатр", listOf(5f, 4f, 2.5f, 1f, 0f, 1f, 2f, 3f, 2.5f, 1.5f))
    )

    var bandCount by mutableIntStateOf(32)
        private set
    var startFreq by mutableFloatStateOf(20f)
        private set
    var endFreq by mutableFloatStateOf(20000f)
        private set

    val frequencies = mutableStateListOf<Float>()
    val gains = mutableStateListOf<Float>()

    var enabled by mutableStateOf(false)
        private set
    var preampDb by mutableFloatStateOf(0f)
        private set
    var bassDb by mutableFloatStateOf(0f)
        private set
    var trebleDb by mutableFloatStateOf(0f)
        private set
    var limiterEnabled by mutableStateOf(true)
        private set
    var presetName by mutableStateOf("Плоский")
        private set
    var supported by mutableStateOf(Build.VERSION.SDK_INT >= 28)
        private set

    // Дополнительные DSP параметры из SoundSettingsStore
    private var directSound = false
    private var realBassMode = "off"
    private var dynBass = 0
    private var rgMode = "off"
    private var rgNoTagPreamp = 0f

    private var sessionId = 0
    private var effect: DynamicsProcessing? = null
    private var loaded = false

    init {
        rebuildFrequencies(32, 20f, 20000f, keepGains = false)
    }

    private fun rebuildFrequencies(count: Int, start: Float, end: Float, keepGains: Boolean) {
        val oldCount = frequencies.size
        val oldGains = gains.toList()
        val c = count.coerceIn(5, 32)
        val s = start.coerceIn(5f, 200f)
        val e = end.coerceIn(14000f, 20000f)
        val ratio = (e / s).pow(1f / (c - 1).coerceAtLeast(1))

        bandCount = c
        startFreq = s
        endFreq = e
        frequencies.clear()
        gains.clear()
        for (i in 0 until c) {
            frequencies.add(s * ratio.pow(i))
            if (keepGains && oldCount > 1) {
                val pos = i.toFloat() / (c - 1).coerceAtLeast(1) * (oldCount - 1)
                val lo = pos.toInt().coerceIn(0, oldCount - 1)
                val hi = (lo + 1).coerceIn(0, oldCount - 1)
                val frac = pos - lo
                gains.add(oldGains[lo] * (1f - frac) + oldGains[hi] * frac)
            } else {
                gains.add(0f)
            }
        }
    }

    fun updateBandLayout(count: Int, start: Int, end: Int, context: Context) {
        if (count == bandCount && start.toFloat() == startFreq && end.toFloat() == endFreq) return
        rebuildFrequencies(count, start.toFloat(), end.toFloat(), keepGains = true)
        save(context)
        if (sessionId != 0) attach(sessionId)
    }

    fun syncDsp(
        direct: Boolean,
        rbMode: String,
        dynamicBass: Int,
        replayMode: String,
        replayNoTagDb: Float
    ) {
        directSound = direct
        realBassMode = rbMode
        dynBass = dynamicBass.coerceIn(-5, 5)
        rgMode = replayMode
        rgNoTagPreamp = replayNoTagDb.coerceIn(-16f, 16f)
        apply()
    }

    fun load(context: Context) {
        if (loaded) return
        loaded = true
        val p = prefs(context)
        enabled = p.getBoolean("enabled", false)
        preampDb = p.getFloat("preamp", 0f).coerceIn(-24f, 24f)
        bassDb = p.getFloat("bass", 0f).coerceIn(-12f, 12f)
        trebleDb = p.getFloat("treble", 0f).coerceIn(-12f, 12f)
        limiterEnabled = p.getBoolean("limiter", true)
        presetName = p.getString("preset", "Плоский") ?: "Плоский"

        val bp = context.applicationContext.getSharedPreferences("enmusic_eq_bands", Context.MODE_PRIVATE)
        val c = bp.getInt("count", 32).coerceIn(5, 32)
        val s = bp.getInt("start", 20).toFloat()
        val e = bp.getInt("end", 20000).toFloat()
        rebuildFrequencies(c, s, e, keepGains = false)

        p.getString("gains", null)?.split(";")?.forEachIndexed { i, v ->
            if (i < gains.size) gains[i] = (v.toFloatOrNull() ?: 0f).coerceIn(-12f, 12f)
        }
    }

    fun save(context: Context) {
        prefs(context).edit()
            .putBoolean("enabled", enabled)
            .putFloat("preamp", preampDb)
            .putFloat("bass", bassDb)
            .putFloat("treble", trebleDb)
            .putBoolean("limiter", limiterEnabled)
            .putString("preset", presetName)
            .putString("gains", gains.joinToString(";"))
            .apply()
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences("equalizer", Context.MODE_PRIVATE)

    fun attach(id: Int) {
        sessionId = id
        if (Build.VERSION.SDK_INT < 28) return
        release()
        runCatching {
            val config = DynamicsProcessing.Config.Builder(
                DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION,
                2,
                true, bandCount,
                false, 0,
                false, 0,
                true
            ).build()
            effect = DynamicsProcessing(0, id, config)
            apply()
        }.onFailure { supported = false }
    }

    fun switch(value: Boolean) {
        enabled = value
        apply()
    }

    fun setGain(band: Int, value: Float) {
        if (band in gains.indices) {
            gains[band] = value.coerceIn(-12f, 12f)
            presetName = "Свой"
            apply()
        }
    }

    fun setPreamp(db: Float) {
        preampDb = db.coerceIn(-24f, 24f)
        apply()
    }

    fun setBass(db: Float) {
        bassDb = db.coerceIn(-12f, 12f)
        apply()
    }

    fun setTreble(db: Float) {
        trebleDb = db.coerceIn(-12f, 12f)
        apply()
    }

    fun setLimiter(value: Boolean) {
        limiterEnabled = value
        apply()
    }

    fun applyPreset(preset: EqPreset) {
        val c = gains.size
        val src = preset.curve
        for (i in 0 until c) {
            val pos = i.toFloat() / (c - 1).coerceAtLeast(1) * (src.size - 1)
            val lo = pos.toInt().coerceIn(0, src.size - 1)
            val hi = (lo + 1).coerceIn(0, src.size - 1)
            val frac = pos - lo
            gains[i] = (src[lo] * (1f - frac) + src[hi] * frac).coerceIn(-12f, 12f)
        }
        presetName = preset.name
        apply()
    }

    fun reset() {
        for (i in gains.indices) gains[i] = 0f
        preampDb = 0f
        bassDb = 0f
        trebleDb = 0f
        limiterEnabled = true
        presetName = "Плоский"
        apply()
    }

    private fun apply() {
        if (Build.VERSION.SDK_INT < 28) return
        val eq = effect ?: return
        runCatching {
            val rbActive = realBassMode != "off" || dynBass != 0
            val anyActive = enabled || directSound || rbActive || rgMode != "off" || bassDb != 0f || trebleDb != 0f
            val ratio = (endFreq / startFreq).pow(1f / (bandCount - 1).coerceAtLeast(1))

            val rbBoost = when (realBassMode) {
                "infra" -> 6.5f
                "clean" -> 4.0f
                "deep" -> 5.5f
                "hard" -> 8.0f
                else -> 0f
            } + (dynBass * 1.1f)

            for (i in 0 until bandCount) {
                val f = frequencies[i]
                var g = if (enabled && !rbActive) gains[i] else 0f

                // Регуляторы Низкие / Высокие
                if (f <= 180f) g += bassDb * (1f - (f / 220f)).coerceIn(0f, 1f)
                if (f >= 4000f) g += trebleDb * ((f - 4000f) / 12000f).coerceIn(0f, 1f)

                // Real Bass + Динамический бас
                if (rbActive) {
                    if (f <= 90f) g += rbBoost
                    else if (f <= 180f) g += rbBoost * 0.45f
                }

                // Direct Sound: скрытый подъём глубины и уборка хрипа на 3.9 кГц (-6 дБ)
                if (directSound) {
                    if (f <= 75f) g += 3.6f
                    else if (f <= 140f) g += 2.0f
                    else if (f in 3200f..4800f) g -= 6.0f
                    else if (f >= 9000f) g += 2.2f
                }

                eq.setPreEqBandAllChannelsTo(
                    i,
                    DynamicsProcessing.EqBand(true, f * ratio.pow(0.5f), g.coerceIn(-16f, 16f))
                )
            }

            var inputGain = if (enabled) preampDb else 0f
            if (directSound) inputGain += 6.0f
            if (rbActive) inputGain -= 6.0f
            if (rgMode != "off") inputGain += rgNoTagPreamp
            val maxPeak = (gains.maxOrNull() ?: 0f).coerceAtLeast(0f)
            if (enabled && !rbActive) inputGain -= (maxPeak * 0.65f)
            eq.setInputGainAllChannelsTo(inputGain.coerceIn(-24f, 12f))

            val useLim = limiterEnabled || directSound || rgMode == "peak"
            eq.setLimiterAllChannelsTo(
                DynamicsProcessing.Limiter(
                    true,
                    useLim,
                    0,
                    0.5f,
                    90f,
                    if (useLim) 20f else 1f,
                    if (directSound) -1.0f else -0.6f,
                    0f
                )
            )
            eq.enabled = anyActive
        }
    }

    fun release() {
        effect?.release()
        effect = null
    }
}
