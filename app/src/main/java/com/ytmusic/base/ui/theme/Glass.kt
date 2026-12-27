package com.ytmusic.base.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

/** Panel kaca: isi putih tembus pandang dengan garis pantulan di tepi atas-kiri. */
fun Modifier.glass(shape: Shape): Modifier = this
    .clip(shape)
    .background(Brush.linearGradient(listOf(Color(0x2EFFFFFF), Color(0x0FFFFFFF))))
    .border(1.dp, Brush.linearGradient(listOf(Color(0x80FFFFFF), Color(0x14FFFFFF), Color(0x33FFFFFF))), shape)

/** Cahaya warna di belakang panel, supaya efek kacanya terlihat. */
fun Modifier.aurora(base: Boolean = true): Modifier = drawBehind {
    if (base) drawRect(BgDark)
    fun glow(color: Color, x: Float, y: Float, r: Float) {
        val center = Offset(size.width * x, size.height * y)
        val radius = size.width * r
        drawCircle(Brush.radialGradient(listOf(color, Color.Transparent), center, radius), radius, center)
    }
    glow(Color(0xAA7B5CFF), 0.05f, 0.10f, 0.95f)
    glow(Color(0x8819C6D1), 1.00f, 0.45f, 0.85f)
    glow(Color(0x77FF3B8D), 0.15f, 0.90f, 0.90f)
}
