package com.enmusic.app.playback

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh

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
    var limiterEnabled by mutableStateOf(false)
        private set
    var presetName by mutableStateOf("Плоский")
        private set
    var supported by mutableStateOf(true)
        private set

    private var directSound = false
    private var realBassMode = "off"
    private var dynBass = 0
    private var rgMode = "off"
    private var rgNoTagPreamp = 0f
    private var spatial = "off"
    private var resampType = "sw"
    private var resampCutoff = 95f
    private var vocal = 5
    private var loaded = false

    @Volatile
    private var params = DspParams()

    @UnstableApi
    fun createProcessor(): AudioProcessor = DspProcessor { params }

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
        // Звук не прерывается: фильтры пересчитываются прямо в аудиопотоке
        rebuildFrequencies(count, start.toFloat(), end.toFloat(), keepGains = true)
        save(context)
        apply()
    }

    fun syncDsp(
        direct: Boolean,
        rbMode: String,
        dynamicBass: Int,
        replayMode: String,
        replayNoTagDb: Float,
        spatialMode: String,
        resamplerType: String,
        resamplerCutoff: Float
    ) {
        directSound = direct
        realBassMode = rbMode
        dynBass = dynamicBass.coerceIn(-5, 5)
        rgMode = replayMode
        rgNoTagPreamp = replayNoTagDb.coerceIn(-16f, 16f)
        spatial = spatialMode
        resampType = resamplerType
        resampCutoff = resamplerCutoff.coerceIn(80f, 99f)
        apply()
    }

    fun load(context: Context) {
        if (loaded) return
        loaded = true
        val p = prefs(context)
        enabled = p.getBoolean("enabled", false)
        // Преамп и все полосы при запуске всегда 0, поэтому они не восстанавливаются
        bassDb = p.getFloat("bass", 0f).coerceIn(0f, 12f)
        trebleDb = p.getFloat("treble", 0f).coerceIn(0f, 12f)
        // Новый ключ: старое сохранённое значение было включено по умолчанию
        limiterEnabled = p.getBoolean("limiter_on", false)

        val bp = context.applicationContext.getSharedPreferences("enmusic_eq_bands", Context.MODE_PRIVATE)
        val c = bp.getInt("count", 32).coerceIn(5, 32)
        val s = bp.getInt("start", 20).toFloat()
        val e = bp.getInt("end", 20000).toFloat()
        rebuildFrequencies(c, s, e, keepGains = false)
    }

    fun save(context: Context) {
        prefs(context).edit()
            .putBoolean("enabled", enabled)
            .putFloat("bass", bassDb)
            .putFloat("treble", trebleDb)
            .putBoolean("limiter_on", limiterEnabled)
            .apply()
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences("equalizer", Context.MODE_PRIVATE)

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
        limiterEnabled = false
        presetName = "Плоский"
        apply()
    }

    // Уровень вокала 0..5 с экрана «Текст»
    fun setVocal(level: Int) {
        vocal = level.coerceIn(0, 5)
        apply()
    }

    private fun apply() {
        val bass = realBassMode != "off" || dynBass != 0
        // Как в HTML: при активном басе 8D и IMAX выключаются
        val sp = if (bass && (spatial == "8d" || spatial == "imax")) "off" else spatial
        params = DspParams(
            freqs = frequencies.toFloatArray(),
            gains = if (enabled) gains.toFloatArray() else FloatArray(0),
            preampDb = if (enabled) preampDb else 0f,
            bassDb = bassDb,
            trebleDb = trebleDb,
            realBass = realBassMode,
            dynBass = dynBass,
            direct = directSound,
            rgDb = if (rgMode != "off") rgNoTagPreamp else 0f,
            limiter = limiterEnabled || rgMode == "peak",
            spatial = sp,
            resampType = resampType,
            resampCutoff = resampCutoff,
            vocal = vocal
        )
    }
}

private data class DspParams(
    val freqs: FloatArray = FloatArray(0),
    val gains: FloatArray = FloatArray(0),
    val preampDb: Float = 0f,
    val bassDb: Float = 0f,
    val trebleDb: Float = 0f,
    val realBass: String = "off",
    val dynBass: Int = 0,
    val direct: Boolean = false,
    val rgDb: Float = 0f,
    val limiter: Boolean = false,
    val spatial: String = "off",
    val resampType: String = "sw",
    val resampCutoff: Float = 95f,
    val vocal: Int = 5
) {
    // Всё выключено: сигнал проходит без изменений
    val bypass: Boolean
        get() = gains.all { it == 0f } && preampDb == 0f && bassDb == 0f && trebleDb == 0f &&
            realBass == "off" && dynBass == 0 && !direct && rgDb == 0f && !limiter &&
            spatial == "off" && resampType == "sw" && resampCutoff == 95f && vocal == 5
}

private enum class Shape { PEAK, LOW_SHELF, HIGH_SHELF, LOW_PASS, HIGH_PASS }

// Те же формулы, что у BiquadFilterNode в Web Audio
private class Biquad {
    private var on = false
    private var b0 = 1.0
    private var b1 = 0.0
    private var b2 = 0.0
    private var a1 = 0.0
    private var a2 = 0.0
    private val x1 = DoubleArray(2)
    private val x2 = DoubleArray(2)
    private val y1 = DoubleArray(2)
    private val y2 = DoubleArray(2)

    fun off() {
        on = false
        clear()
    }

    fun clear() {
        x1.fill(0.0)
        x2.fill(0.0)
        y1.fill(0.0)
        y2.fill(0.0)
    }

    fun set(shape: Shape, rate: Int, freq: Float, gainDb: Float = 0f, q: Float = 1f) {
        val flat = gainDb == 0f && (shape == Shape.PEAK || shape == Shape.LOW_SHELF || shape == Shape.HIGH_SHELF)
        if (flat || freq <= 0f || freq >= rate * 0.49f) {
            off()
            return
        }
        val w = 2.0 * PI * freq / rate
        val c = cos(w)
        val s = sin(w)
        val a = 10.0.pow(gainDb / 40.0)
        val n0: Double
        val n1: Double
        val n2: Double
        val d0: Double
        val d1: Double
        val d2: Double
        when (shape) {
            Shape.PEAK -> {
                val al = s / (2.0 * q)
                n0 = 1 + al * a
                n1 = -2 * c
                n2 = 1 - al * a
                d0 = 1 + al / a
                d1 = -2 * c
                d2 = 1 - al / a
            }
            Shape.LOW_SHELF -> {
                val k = 2 * sqrt(a) * s / 2 * sqrt(2.0)
                n0 = a * ((a + 1) - (a - 1) * c + k)
                n1 = 2 * a * ((a - 1) - (a + 1) * c)
                n2 = a * ((a + 1) - (a - 1) * c - k)
                d0 = (a + 1) + (a - 1) * c + k
                d1 = -2 * ((a - 1) + (a + 1) * c)
                d2 = (a + 1) + (a - 1) * c - k
            }
            Shape.HIGH_SHELF -> {
                val k = 2 * sqrt(a) * s / 2 * sqrt(2.0)
                n0 = a * ((a + 1) + (a - 1) * c + k)
                n1 = -2 * a * ((a - 1) + (a + 1) * c)
                n2 = a * ((a + 1) + (a - 1) * c - k)
                d0 = (a + 1) - (a - 1) * c + k
                d1 = 2 * ((a - 1) - (a + 1) * c)
                d2 = (a + 1) - (a - 1) * c - k
            }
            Shape.LOW_PASS, Shape.HIGH_PASS -> {
                // Для ФНЧ и ФВЧ Web Audio задаёт Q в децибелах
                val al = s / (2.0 * 10.0.pow(q / 20.0))
                val low = shape == Shape.LOW_PASS
                n0 = if (low) (1 - c) / 2 else (1 + c) / 2
                n1 = if (low) 1 - c else -(1 + c)
                n2 = n0
                d0 = 1 + al
                d1 = -2 * c
                d2 = 1 - al
            }
        }
        b0 = n0 / d0
        b1 = n1 / d0
        b2 = n2 / d0
        a1 = d1 / d0
        a2 = d2 / d0
        on = true
    }

    fun run(x: Double, ch: Int): Double {
        if (!on) return x
        var y = b0 * x + b1 * x1[ch] + b2 * x2[ch] - a1 * y1[ch] - a2 * y2[ch]
        if (abs(y) < 1e-18) y = 0.0
        x2[ch] = x1[ch]
        x1[ch] = x
        y2[ch] = y1[ch]
        y1[ch] = y
        return y
    }
}

// Гребенчатый фильтр с затуханием для реверберации
private class Comb(size: Int, private val feedback: Double) {
    private val buf = DoubleArray(size.coerceAtLeast(1))
    private var pos = 0
    private var low = 0.0

    fun run(x: Double): Double {
        val out = buf[pos]
        low = low * 0.28 + out * 0.72
        buf[pos] = x + low * feedback
        pos = (pos + 1) % buf.size
        return out
    }
}

@UnstableApi
private class DspProcessor(private val source: () -> DspParams) : BaseAudioProcessor() {

    private var applied: DspParams? = null
    private var rate = 44100

    private val eq = Array(32) { Biquad() }
    private val tone = Array(2) { Biquad() }
    private val bassBank = Array(4) { Biquad() }
    private val space = Array(2) { Biquad() }
    private val directBank = Array(3) { Biquad() }
    private val sideHp = Biquad()
    private val resample = Biquad()

    private var inputGain = 1.0
    private var outputGain = 1.0
    private var smoothIn = 1.0
    private var smoothOut = 1.0
    private var limiterGain = 1.0
    private var smoothMid = 1.0
    private var smoothSide = 1.0
    private var release = 0.0

    // Линия задержки для объёмного звука, 8D и IMAX
    private var ringL = DoubleArray(1)
    private var ringR = DoubleArray(1)
    private var ringPos = 0
    private var combs = emptyList<Comb>()
    private var angle = 0.0
    private var rearLowL = 0.0
    private var rearLowR = 0.0

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT || inputAudioFormat.channelCount > 2) {
            return AudioProcessor.AudioFormat.NOT_SET
        }
        return inputAudioFormat
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val size = inputBuffer.remaining()
        if (size == 0) return
        val out = replaceOutputBuffer(size)
        val p = source()
        if (rate != inputAudioFormat.sampleRate || ringL.size == 1) {
            prepare(inputAudioFormat.sampleRate)
        }
        if (p !== applied) update(p)

        if (p.bypass) {
            out.put(inputBuffer)
            out.flip()
            return
        }

        val channels = inputAudioFormat.channelCount
        while (inputBuffer.remaining() >= channels * 2) {
            smoothIn += (inputGain - smoothIn) * 0.002
            smoothOut += (outputGain - smoothOut) * 0.002

            var l = inputBuffer.short / 32768.0 * smoothIn
            var r = if (channels == 2) inputBuffer.short / 32768.0 * smoothIn else l

            for (f in eq) {
                l = f.run(l, 0)
                r = f.run(r, 1)
            }
            for (f in tone) {
                l = f.run(l, 0)
                r = f.run(r, 1)
            }
            for (f in bassBank) {
                l = f.run(l, 0)
                r = f.run(r, 1)
            }
            for (f in space) {
                l = f.run(l, 0)
                r = f.run(r, 1)
            }

            // Вокал как в HTML: приглушается центр, бока чуть расширяются
            smoothMid += (VOCAL_MID[p.vocal] - smoothMid) * 0.002
            smoothSide += (VOCAL_SIDE[p.vocal] - smoothSide) * 0.002
            if (channels == 2) {
                val mid = (l + r) * 0.5 * smoothMid
                // В объёмных режимах ширину задаёт сам режим
                val side = (l - r) * 0.5 * (if (p.spatial == "off") smoothSide else 1.0)
                l = mid + side
                r = mid - side
            }

            if (p.spatial != "off") {
                val widen = when (p.spatial) {
                    "3d" -> 1.42
                    "8d" -> 1.32
                    else -> 1.52
                }
                val mid = (l + r) * 0.5
                val side = (l - r) * 0.5 * widen
                l = mid + side
                r = mid - side
                ringL[ringPos] = l
                ringR[ringPos] = r

                if (p.spatial == "8d") {
                    // Полный круг вокруг головы примерно за 9,5 с
                    angle = (angle + 0.66 / rate) % (2 * PI)
                    val pan = sin(angle)
                    val rear = max(0.0, -cos(angle)) * 0.45
                    var nl = delayed(ringL, max(0.0, pan) * 0.00065)
                    var nr = delayed(ringR, max(0.0, -pan) * 0.00065)
                    rearLowL += (nl - rearLowL) * 0.35
                    rearLowR += (nr - rearLowR) * 0.35
                    nl += (rearLowL - nl) * rear
                    nr += (rearLowR - nr) * rear
                    l = nl * sqrt(1.0 - 0.8 * max(0.0, pan))
                    r = nr * sqrt(1.0 - 0.8 * max(0.0, -pan))
                } else {
                    val surround = if (p.spatial == "imax") 0.24 else 0.18
                    l += delayed(ringL, 0.021) * surround
                    r += delayed(ringR, 0.026) * surround
                }
                ringPos = (ringPos + 1) % ringL.size

                val wet = when (p.spatial) {
                    "3d" -> 0.22
                    "8d" -> 0.28
                    else -> 0.46
                } * 0.22
                val dry = if (p.spatial == "imax") 0.84 else 0.92
                val wetL = combs[0].run(l) + combs[1].run(l)
                val wetR = combs[2].run(r) + combs[3].run(r)
                l = l * dry + wetL * wet
                r = r * dry + wetR * wet
            }

            if (p.direct) {
                val mid = (l + r) * 0.5
                val side = sideHp.run((l - r) * 0.5, 0) * 1.15
                l = mid + side
                r = mid - side
                for (f in directBank) {
                    l = f.run(l, 0)
                    r = f.run(r, 1)
                }
            }

            if (p.limiter) {
                val peak = max(abs(l), abs(r))
                val target = if (peak > LIMIT) LIMIT / peak else 1.0
                limiterGain = if (target < limiterGain) target
                else limiterGain + (target - limiterGain) * release
                l *= limiterGain
                r *= limiterGain
            }

            l = resample.run(l * smoothOut, 0)
            r = resample.run(r * smoothOut, 1)

            if (channels == 2) {
                out.putShort(toPcm(ceiling(l)))
                out.putShort(toPcm(ceiling(r)))
            } else {
                out.putShort(toPcm(ceiling((l + r) * 0.5)))
            }
        }
        out.flip()
    }

    override fun onReset() {
        applied = null
        ringL = DoubleArray(1)
        eq.forEach { it.clear() }
        tone.forEach { it.clear() }
        bassBank.forEach { it.clear() }
        space.forEach { it.clear() }
        directBank.forEach { it.clear() }
        sideHp.clear()
        resample.clear()
    }

    private fun prepare(sampleRate: Int) {
        rate = sampleRate
        applied = null
        ringL = DoubleArray((rate * 0.06).toInt())
        ringR = DoubleArray(ringL.size)
        ringPos = 0
        combs = listOf(0.0297, 0.0411, 0.0313, 0.0437).map { Comb((rate * it).toInt(), 0.78) }
        release = 1.0 - exp(-1.0 / (rate * 0.08))
    }

    private fun delayed(ring: DoubleArray, seconds: Double): Double {
        val n = (seconds * rate).toInt()
        return ring[(ringPos - n + ring.size) % ring.size]
    }

    private fun update(p: DspParams) {
        applied = p

        val count = p.gains.size.coerceAtMost(eq.size)
        val ratio = if (count > 1) p.freqs[1] / p.freqs[0] else 2f
        // Узкие полосы получают более высокий Q, чтобы соседние не складывались в перегрузку
        val q = max(1.1f, sqrt(ratio) / (ratio - 1f))
        for (i in eq.indices) {
            if (i >= count) {
                eq[i].off()
                continue
            }
            val shape = when (i) {
                0 -> Shape.LOW_SHELF
                count - 1 -> Shape.HIGH_SHELF
                else -> Shape.PEAK
            }
            eq[i].set(shape, rate, p.freqs[i], p.gains[i], q)
        }

        tone[0].set(Shape.LOW_SHELF, rate, 85f, p.bassDb)
        tone[1].set(Shape.HIGH_SHELF, rate, 9500f, p.trebleDb)

        when (p.realBass) {
            "infra" -> setRealBass(38f, 6.5f, 54f, 4.0f, 1.0f, -2.5f)
            "clean" -> setRealBass(48f, 2.8f, 68f, 3.5f, 1.3f, -1.8f)
            "deep" -> setRealBass(46f, 5.0f, 78f, 5.5f, 1.0f, -2.0f)
            "hard" -> setRealBass(42f, 6.0f, 62f, 6.0f, 0.85f, -2.8f)
            else -> for (i in 0..2) bassBank[i].off()
        }
        val dyn = if (p.dynBass > 0) p.dynBass * 0.7f else p.dynBass * 1.4f
        bassBank[3].set(Shape.PEAK, rate, 80f, dyn, 0.85f)

        space[0].set(
            Shape.LOW_SHELF, rate, 60f,
            when (p.spatial) {
                "3d", "8d" -> 1.5f
                "imax" -> 4.2f
                else -> 0f
            }
        )
        space[1].set(
            Shape.HIGH_SHELF, rate, 11000f,
            when (p.spatial) {
                "3d" -> 3.2f
                "8d" -> 1.8f
                "imax" -> 3.6f
                else -> 0f
            }
        )

        if (p.direct) {
            sideHp.set(Shape.HIGH_PASS, rate, 120f, q = 0.7f)
            directBank[0].set(Shape.LOW_SHELF, rate, 52f, 3.6f)
            directBank[1].set(Shape.PEAK, rate, 110f, 2.0f, 0.9f)
            directBank[2].set(Shape.HIGH_SHELF, rate, 10500f, 2.2f)
        } else {
            sideHp.off()
            directBank.forEach { it.off() }
        }

        // Ресемплер: срез ФНЧ как в HTML; при настройках по умолчанию не трогает звук
        if (p.resampType == "sw" && p.resampCutoff == 95f) {
            resample.off()
        } else {
            val nyquist = minOf(22050f, rate * 0.5f)
            val hz = (nyquist * (p.resampCutoff / 100f) * 0.96f).coerceAtMost(nyquist - 500f)
            resample.set(Shape.LOW_PASS, rate, max(14000f, hz), q = if (p.resampType == "sox") 0.707f else 0.65f)
        }

        val trim = when (p.spatial) {
            "3d", "8d" -> 0.76
            "imax" -> 0.64
            else -> 1.0
        }
        inputGain = 10.0.pow(p.preampDb / 20.0)
        outputGain = trim * 10.0.pow(p.rgDb / 20.0)
    }

    private fun setRealBass(
        lowHz: Float, lowDb: Float,
        peakHz: Float, peakDb: Float, peakQ: Float,
        midDb: Float
    ) {
        bassBank[0].set(Shape.LOW_SHELF, rate, lowHz, lowDb)
        bassBank[1].set(Shape.PEAK, rate, peakHz, peakDb, peakQ)
        bassBank[2].set(Shape.PEAK, rate, 220f, midDb, 1.1f)
    }

    // Мягкий потолок из HTML: до -1 дБ сигнал не меняется
    private fun ceiling(x: Double): Double {
        val ax = abs(x)
        if (ax <= 0.89) return x
        val y = 0.89 + 0.08 * tanh((ax - 0.89) / 0.08)
        return if (x < 0) -y else y
    }

    private fun toPcm(x: Double): Short = (x * 32768.0).toInt().coerceIn(-32768, 32767).toShort()

    private companion object {
        // -2 дБ, как порог лимитера в HTML
        const val LIMIT = 0.794

        val VOCAL_MID = doubleArrayOf(0.0, 0.16, 0.34, 0.56, 0.78, 1.0)
        val VOCAL_SIDE = doubleArrayOf(1.35, 1.25, 1.18, 1.12, 1.05, 1.0)
    }
}
