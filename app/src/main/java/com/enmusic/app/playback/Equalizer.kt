package com.enmusic.app.playback

import android.content.Context
import android.media.audiofx.DynamicsProcessing
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlin.math.pow

// 32 полосы от 20 Гц до 20 кГц, как в HTML
object Equalizer {
    const val BANDS = 32
    private val ratio = 1000f.pow(1f / (BANDS - 1))
    val frequencies = List(BANDS) { 20f * ratio.pow(it) }
    val gains = mutableStateListOf<Float>().apply { repeat(BANDS) { add(0f) } }
    var enabled by mutableStateOf(false)
        private set
    var supported by mutableStateOf(Build.VERSION.SDK_INT >= 28)
        private set

    private var effect: DynamicsProcessing? = null
    private var loaded = false

    fun load(context: Context) {
        if (loaded) return
        loaded = true
        val prefs = prefs(context)
        enabled = prefs.getBoolean("enabled", false)
        prefs.getString("gains", null)?.split(";")?.forEachIndexed { i, v ->
            if (i < BANDS) gains[i] = v.toFloatOrNull() ?: 0f
        }
    }

    fun save(context: Context) {
        prefs(context).edit()
            .putBoolean("enabled", enabled)
            .putString("gains", gains.joinToString(";"))
            .apply()
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences("equalizer", Context.MODE_PRIVATE)

    fun attach(sessionId: Int) {
        if (Build.VERSION.SDK_INT < 28) return
        release()
        runCatching {
            val config = DynamicsProcessing.Config.Builder(
                DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION,
                2, true, BANDS, false, 0, false, 0, false
            ).build()
            effect = DynamicsProcessing(0, sessionId, config)
            apply()
        }.onFailure { supported = false }
    }

    fun switch(value: Boolean) {
        enabled = value
        apply()
    }

    fun setGain(band: Int, value: Float) {
        gains[band] = value
        apply()
    }

    fun reset() {
        for (i in 0 until BANDS) gains[i] = 0f
        apply()
    }

    private fun apply() {
        if (Build.VERSION.SDK_INT < 28) return
        val eq = effect ?: return
        runCatching {
            frequencies.forEachIndexed { i, f ->
                eq.setPreEqBandAllChannelsTo(
                    i, DynamicsProcessing.EqBand(true, f * ratio.pow(0.5f), gains[i])
                )
            }
            // Запас по громкости, чтобы усиление не давало хрипа
            eq.setInputGainAllChannelsTo(-(gains.maxOrNull() ?: 0f).coerceAtLeast(0f))
            eq.enabled = enabled
        }
    }

    fun release() {
        effect?.release()
        effect = null
    }
}
