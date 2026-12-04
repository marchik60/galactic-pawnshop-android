package com.marchik60.galacticpawnshop

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.hypot

@Composable
fun DustCleaningWorkbench(
    artifactName: String,
    brushRadius: Float = 55f,
    onCleanlinessChanged: (Float) -> Unit
) {
    val gridCols = 16
    val gridRows = 16
    val totalCells = gridCols * gridRows

    // true = клетка покрыта космической пылью
    val dustGrid = remember {
        mutableStateListOf<Boolean>().apply {
            repeat(totalCells) { add(true) }
        }
    }

    val cleanedCount = dustGrid.count { !it }
    val cleanliness = (cleanedCount.toFloat() / totalCells).coerceIn(0f, 1f)

    LaunchedEffect(cleanliness) {
        onCleanlinessChanged(cleanliness)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(280.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF1A1F2E))
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    change.consume()
                    val touchPos = change.position
                    val cellW = size.width.toFloat() / gridCols
                    val cellH = size.height.toFloat() / gridRows

                    for (row in 0 until gridRows) {
                        for (col in 0 until gridCols) {
                            val idx = row * gridCols + col
                            if (dustGrid[idx]) {
                                val cellCenter = Offset(
                                    x = (col + 0.5f) * cellW,
                                    y = (row + 0.5f) * cellH
                                )
                                if (hypot(touchPos.x - cellCenter.x, touchPos.y - cellCenter.y) <= brushRadius) {
                                    dustGrid[idx] = false
                                }
                            }
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        // Базовый слой: сам очищенный артефакт (заглушка до отрисовки спрайтов)
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(130.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color(0xFF00E5FF).copy(alpha = 0.25f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "АРТЕФАКТ",
                    color = Color(0xFF00E5FF),
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = artifactName, color = Color.White, fontSize = 16.sp)
        }

        // Верхний слой: космическая пыль и грязь
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cellW = size.width / gridCols
            val cellH = size.height / gridRows

            for (row in 0 until gridRows) {
                for (col in 0 until gridCols) {
                    if (dustGrid[row * gridCols + col]) {
                        drawRect(
                            color = Color(0xFF5D4E46).copy(alpha = 0.92f),
                            topLeft = Offset(col * cellW, row * cellH),
                            size = androidx.compose.ui.geometry.Size(cellW + 1f, cellH + 1f)
                        )
                    }
                }
            }
        }
    }
}
