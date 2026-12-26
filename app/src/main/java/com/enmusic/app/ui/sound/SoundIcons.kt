package com.enmusic.app.ui.sound

import com.enmusic.app.ui.library.Category
import com.enmusic.app.ui.library.Shape

val SoundIcons = listOf(
    Category("eq", "Эквалайзер", shapes = listOf(
        Shape("M6 4v16M12 4v16M18 4v16", stroke = 0xFF3E804F, width = 2f, alpha = 0.38f),
        Shape("M3.3 9a2.7 2.7 0 1 0 5.4 0a2.7 2.7 0 1 0 -5.4 0Z", fill = 0xFF62B875),
        Shape("M9.3 15.5a2.7 2.7 0 1 0 5.4 0a2.7 2.7 0 1 0 -5.4 0Z", fill = 0xFF62B875),
        Shape("M15.3 7.5a2.7 2.7 0 1 0 5.4 0a2.7 2.7 0 1 0 -5.4 0Z", fill = 0xFF62B875)
    )),
    Category("spatial", "Пространственное аудио", shapes = listOf(
        Shape("M5 13v-1a7 7 0 0 1 14 0v1", stroke = 0xFF8D7DD9, width = 1.8f, alpha = 0.88f),
        Shape("M5.1 12.2h0a1.9 1.9 0 0 1 1.9 1.9v3a1.9 1.9 0 0 1 -1.9 1.9h-0a1.9 1.9 0 0 1 -1.9 -1.9v-3a1.9 1.9 0 0 1 1.9 -1.9Z", fill = 0xFF8D7DD9),
        Shape("M18.9 12.2h0a1.9 1.9 0 0 1 1.9 1.9v3a1.9 1.9 0 0 1 -1.9 1.9h-0a1.9 1.9 0 0 1 -1.9 -1.9v-3a1.9 1.9 0 0 1 1.9 -1.9Z", fill = 0xFF8D7DD9),
        Shape("M1.2 13.6a11 11 0 0 0 0 4M22.8 13.6a11 11 0 0 1 0 4", stroke = 0xFF5A4E96, width = 1.4f, alpha = 0.42f),
        Shape("M10.5 15.2a1.5 1.5 0 1 0 3 0a1.5 1.5 0 1 0 -3 0Z", fill = 0xFF5A4E96, alpha = 0.55f)
    )),
    Category("direct", "Direct Sound", shapes = listOf(
        Shape("M3 12h15", stroke = 0xFF65A4DE, width = 2f, alpha = 0.95f),
        Shape("M14 7.5L18.5 12 14 16.5", stroke = 0xFF65A4DE, width = 2f, alpha = 0.95f),
        Shape("M5.5 6.5h4.5M5.5 17.5h4.5", stroke = 0xFF3D6F9E, width = 1.7f, alpha = 0.4f),
        Shape("M21 6.5v11", stroke = 0xFF3D6F9E, width = 1.8f, alpha = 0.62f)
    )),
    Category("loud", "Коррекция громкости", shapes = listOf(
        Shape("M3 12h2.5M8 12h2.5M13 12h2.5M18 12h2.5", stroke = 0xFF387D6D, width = 1.7f, alpha = 0.4f),
        Shape("M5.5 8h0a1.5 1.5 0 0 1 1.5 1.5v5a1.5 1.5 0 0 1 -1.5 1.5h-0a1.5 1.5 0 0 1 -1.5 -1.5v-5a1.5 1.5 0 0 1 1.5 -1.5Z", fill = 0xFF5AB5A0, alpha = 0.88f),
        Shape("M12 5h0a1.5 1.5 0 0 1 1.5 1.5v11a1.5 1.5 0 0 1 -1.5 1.5h-0a1.5 1.5 0 0 1 -1.5 -1.5v-11a1.5 1.5 0 0 1 1.5 -1.5Z", fill = 0xFF5AB5A0),
        Shape("M18.5 8h0a1.5 1.5 0 0 1 1.5 1.5v5a1.5 1.5 0 0 1 -1.5 1.5h-0a1.5 1.5 0 0 1 -1.5 -1.5v-5a1.5 1.5 0 0 1 1.5 -1.5Z", fill = 0xFF5AB5A0, alpha = 0.88f)
    )),
    Category("crossfade", "Кроссфейд", shapes = listOf(
        Shape("M3 7c5 0 7.5 10 18 10", stroke = 0xFFC470B5, width = 1.9f, alpha = 0.92f),
        Shape("M3 17c5 0 7.5-10 18-10", stroke = 0xFF824678, width = 1.9f, alpha = 0.42f)
    )),
    Category("resampler", "Ресемплер", shapes = listOf(
        Shape("M3 12c2-6 4-6 6 0s4 6 6 0 4-6 6 0", stroke = 0xFF8C6134, width = 1.8f, alpha = 0.45f),
        Shape("M4.5 7.5a1.5 1.5 0 1 0 3 0a1.5 1.5 0 1 0 -3 0Z", fill = 0xFFD4995A),
        Shape("M10.5 12a1.5 1.5 0 1 0 3 0a1.5 1.5 0 1 0 -3 0Z", fill = 0xFFD4995A),
        Shape("M16.5 16.5a1.5 1.5 0 1 0 3 0a1.5 1.5 0 1 0 -3 0Z", fill = 0xFFD4995A)
    )),
    Category("replaygain", "ReplayGain", shapes = listOf(
        Shape("M4 17V9M9 17V6M14 17v-5M19 17V8", stroke = 0xFFC9B859, width = 2f, alpha = 0.88f),
        Shape("M3 10.5h2.5M8 10.5h2.5M13 10.5h2.5M18 10.5h2.5", stroke = 0xFF857834, width = 1.5f, alpha = 0.42f)
    ))
)

val NavIcons = listOf(
    Category("nav0", "Библиотека", shapes = listOf(
        Shape("M6.5 5h5a4 4 0 0 1 4 4v6a4 4 0 0 1 -4 4h-5a4 4 0 0 1 -4 -4v-6a4 4 0 0 1 4 -4Z", fill = 0xFF614E91, alpha = 0.4f),
        Shape("M12 3h5.5a4 4 0 0 1 4 4v10a4 4 0 0 1 -4 4h-5.5a4 4 0 0 1 -4 -4v-10a4 4 0 0 1 4 -4Z", fill = 0xFF614E91, alpha = 0.4f),
        Shape("M10.8 16a2.2 2.2 0 1 0 4.4 0a2.2 2.2 0 1 0 -4.4 0Z", fill = 0xFF9B82D6),
        Shape("M14.3 16v-7l2.7 1.2", stroke = 0xFF9B82D6, width = 1.7f)
    )),
    Category("nav1", "Звук", shapes = listOf(
        Shape("M4.5 9.2h3.4l4.8-3.8a.9.9 0 0 1 1.4.7v11.8a.9.9 0 0 1-1.4.7L7.9 14.8H4.5A1.5 1.5 0 0 1 3 13.3v-2.6a1.5 1.5 0 0 1 1.5-1.5Z", fill = 0xFF6899DE),
        Shape("M17.2 9.1a4.2 4.2 0 0 1 0 5.8", stroke = 0xFF6899DE, width = 2f, alpha = 0.88f),
        Shape("M19.9 6.6a7.6 7.6 0 0 1 0 10.8", stroke = 0xFF3F6599, width = 2f, alpha = 0.42f)
    )),
    Category("nav2", "Настройки", shapes = listOf(
        Shape("M3.500 7h17M3.500 17h17", stroke = 0xFF8C6E35, width = 2f, alpha = 0.4f),
        Shape("M5.8 7a3.2 3.2 0 1 0 6.4 0a3.2 3.2 0 1 0 -6.4 0Z", fill = 0xFFD4AB5C),
        Shape("M11.8 17a3.2 3.2 0 1 0 6.4 0a3.2 3.2 0 1 0 -6.4 0Z", fill = 0xFFD4AB5C)
    )),
    Category("nav3", "Поиск", shapes = listOf(
        Shape("M4 10.8a6.8 6.8 0 1 0 13.6 0a6.8 6.8 0 1 0 -13.6 0Z", fill = 0xFF3A7A78, stroke = 0xFF3A7A78, width = 2.1f, alpha = 0.18f),
        Shape("M16 16l4.4 4.4", stroke = 0xFF5FB5B2, width = 2.3f)
    ))
)
