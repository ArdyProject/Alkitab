package com.alkitab.ardy.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun AlkitabLogo(
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        drawRoundRect(
            color = Color(0xFF171412),
            cornerRadius = CornerRadius(w * 0.24f, w * 0.24f)
        )

        // Bookmark ribbon
        val ribbon = Path().apply {
            moveTo(w * 0.59f, h * 0.72f)
            lineTo(w * 0.59f, h * 0.88f)
            lineTo(w * 0.65f, h * 0.82f)
            lineTo(w * 0.71f, h * 0.88f)
            lineTo(w * 0.71f, h * 0.72f)
            close()
        }
        drawPath(ribbon, color = Color(0xFFD97706))

        // Hardcover Bible
        drawRoundRect(
            color = Color(0xFFF4EFE6),
            topLeft = Offset(w * 0.24f, h * 0.17f),
            size = Size(w * 0.52f, h * 0.63f),
            cornerRadius = CornerRadius(w * 0.07f, w * 0.07f)
        )

        // Book Spine
        drawRoundRect(
            color = Color(0xFFD97706),
            topLeft = Offset(w * 0.24f, h * 0.17f),
            size = Size(w * 0.095f, h * 0.63f),
            cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
        )

        // Cross (Salib) outline & amber core
        drawRoundRect(
            color = Color(0xFF171412),
            topLeft = Offset(w * 0.505f, h * 0.27f),
            size = Size(w * 0.065f, h * 0.34f),
            cornerRadius = CornerRadius(w * 0.02f, w * 0.02f)
        )
        drawRoundRect(
            color = Color(0xFF171412),
            topLeft = Offset(w * 0.405f, h * 0.365f),
            size = Size(w * 0.265f, h * 0.065f),
            cornerRadius = CornerRadius(w * 0.02f, w * 0.02f)
        )
        drawRoundRect(
            color = Color(0xFFD97706),
            topLeft = Offset(w * 0.52f, h * 0.285f),
            size = Size(w * 0.035f, h * 0.31f),
            cornerRadius = CornerRadius(w * 0.01f, w * 0.01f)
        )
        drawRoundRect(
            color = Color(0xFFD97706),
            topLeft = Offset(w * 0.42f, h * 0.38f),
            size = Size(w * 0.235f, h * 0.035f),
            cornerRadius = CornerRadius(w * 0.01f, w * 0.01f)
        )
    }
}
