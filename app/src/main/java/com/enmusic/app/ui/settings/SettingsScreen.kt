package com.enmusic.app.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.enmusic.app.ui.library.Category
import com.enmusic.app.ui.library.Shape
import com.enmusic.app.ui.sound.Card
import com.enmusic.app.ui.sound.SoundRow

// Значок перенесён из HTML
private val EqIcon = Category("settingsEq", "Эквалайзер", shapes = listOf(
        Shape("M6 4v16M12 4v16M18 4v16", stroke = 0xFF3E804F, width = 2f, alpha = 0.38f),
        Shape("M3.3 9a2.7 2.7 0 1 0 5.4 0a2.7 2.7 0 1 0 -5.4 0Z", fill = 0xFF62B875),
        Shape("M9.3 15.5a2.7 2.7 0 1 0 5.4 0a2.7 2.7 0 1 0 -5.4 0Z", fill = 0xFF62B875),
        Shape("M15.3 7.5a2.7 2.7 0 1 0 5.4 0a2.7 2.7 0 1 0 -5.4 0Z", fill = 0xFF62B875)
    ))

@Composable
fun SettingsScreen() {
    Column(
        Modifier.fillMaxSize().background(Color.Black).statusBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 20.dp)
    ) {
        Text(
            "Настройки", Modifier.padding(start = 2.dp, top = 4.dp, bottom = 18.dp),
            color = Color(0xFFECEAE4), fontSize = 30.sp,
            fontWeight = FontWeight.Bold, letterSpacing = (-0.03).em
        )
        Card { SoundRow(EqIcon, value = "32") }
    }
}
