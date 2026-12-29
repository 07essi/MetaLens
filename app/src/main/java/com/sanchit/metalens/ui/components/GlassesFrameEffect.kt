package com.sanchit.metalens.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp

@Composable
fun GlassesFrameEffect(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val strokeWidth = 14.dp.toPx()
        val cornerRadius = 32.dp.toPx()

        // Draw soft vignette border around screen to mimic glasses frame edge
        drawRoundRect(
            color = Color.Black.copy(alpha = 0.35f),
            topLeft = Offset(0f, 0f),
            size = size,
            cornerRadius = CornerRadius(cornerRadius, cornerRadius)
        )
    }
}
