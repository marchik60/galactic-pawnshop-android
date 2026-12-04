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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.hypot

@Composable
fun DustCleaningWorkbench(
    artifact: Artifact,
    brushRadius: Float,
    onCleanlinessChanged: (Float) -> Unit
) {
    val gridCols = 18
    val gridRows = 18
    val totalCells = gridCols * gridRows
    val haptic = LocalHapticFeedback.current

    val dustGrid = remember(artifact) {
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
            .background(Color(0xFF141926))
            .pointerInput(artifact, brushRadius) {
                detectDragGestures { change, _ ->
                    change.consume()
                    val touchPos = change.position
                    val cellW = size.width.toFloat() / gridCols
                    val cellH = size.height.toFloat() / gridRows
                    var erasedAny = false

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
                                    erasedAny = true
                                }
                            }
                        }
                    }
                    if (erasedAny) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        // Слой 1: Сам 2D-артефакт
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            ArtifactVisual(type = artifact.type, modifier = Modifier.size(170.dp))
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = artifact.name, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }

        // Слой 2: Космическая пыль и сажа
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cellW = size.width / gridCols
            val cellH = size.height / gridRows

            for (row in 0 until gridRows) {
                for (col in 0 until gridCols) {
                    if (dustGrid[row * gridCols + col]) {
                        val shade = if ((row + col) % 2 == 0) Color(0xFF4E4039) else Color(0xFF5D4C43)
                        drawRect(
                            color = shade.copy(alpha = 0.94f),
                            topLeft = Offset(col * cellW, row * cellH),
                            size = Size(cellW + 1.5f, cellH + 1.5f)
                        )
                    }
                }
            }
        }
    }
}

data class WirePair(
    val id: Int,
    val color: Color,
    val startNorm: Offset,
    val endNorm: Offset
)

@Composable
fun SolderingWorkbench(
    onAllConnected: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val pairs = remember {
        listOf(
            WirePair(0, Color(0xFFFF5252), Offset(0.18f, 0.22f), Offset(0.82f, 0.78f)),
            WirePair(1, Color(0xFF00E5FF), Offset(0.18f, 0.50f), Offset(0.82f, 0.22f)),
            WirePair(2, Color(0xFF69F0AE), Offset(0.18f, 0.78f), Offset(0.82f, 0.50f))
        )
    }

    val connectedIds = remember { mutableStateListOf<Int>() }
    val activePaths = remember { mutableStateMapOf<Int, List<Offset>>() }
    var draggingPairId by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(connectedIds.size) {
        if (connectedIds.size == pairs.size) {
            onAllConnected()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(280.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF0D2818)) // Цвет текстолита микросхемы
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { startOffset ->
                        val w = size.width.toFloat()
                        val h = size.height.toFloat()
                        for (pair in pairs) {
                            if (pair.id !in connectedIds) {
                                val p1 = Offset(pair.startNorm.x * w, pair.startNorm.y * h)
                                if (hypot(startOffset.x - p1.x, startOffset.y - p1.y) <= 65f) {
                                    draggingPairId = pair.id
                                    activePaths[pair.id] = listOf(p1)
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    break
                                }
                            }
                        }
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        val id = draggingPairId ?: return@detectDragGestures
                        val pair = pairs.first { it.id == id }
                        val w = size.width.toFloat()
                        val h = size.height.toFloat()
                        val pos = change.position

                        val currentList = activePaths[id].orEmpty()
                        activePaths[id] = currentList + pos

                        val target = Offset(pair.endNorm.x * w, pair.endNorm.y * h)
                        if (hypot(pos.x - target.x, pos.y - target.y) <= 55f) {
                            activePaths[id] = currentList + target
                            connectedIds.add(id)
                            draggingPairId = null
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                    },
                    onDragEnd = {
                        val id = draggingPairId
                        if (id != null && id !in connectedIds) {
                            activePaths.remove(id)
                        }
                        draggingPairId = null
                    }
                )
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Декоративная сетка печатной платы
            for (i in 1..6) {
                drawLine(Color(0xFF1B4332), Offset(w * i / 7f, 0f), Offset(w * i / 7f, h), strokeWidth = 2f)
                drawLine(Color(0xFF1B4332), Offset(0f, h * i / 7f), Offset(w, h * i / 7f), strokeWidth = 2f)
            }

            // Нарисованные игроком дорожки припоя
            activePaths.forEach { (id, points) ->
                val color = pairs.first { it.id == id }.color
                if (points.size > 1) {
                    val path = Path().apply {
                        moveTo(points.first().x, points.first().y)
                        points.drop(1).forEach { lineTo(it.x, it.y) }
                    }
                    drawPath(path, color = color, style = Stroke(width = 12f, cap = StrokeCap.Round))
                }
            }

            // Контактные площадки
            pairs.forEach { pair ->
                val p1 = Offset(pair.startNorm.x * w, pair.startNorm.y * h)
                val p2 = Offset(pair.endNorm.x * w, pair.endNorm.y * h)

                drawCircle(Color(0xFFB0BEC5), radius = 26f, center = p1)
                drawCircle(pair.color, radius = 18f, center = p1)

                drawCircle(Color(0xFFB0BEC5), radius = 26f, center = p2)
                drawCircle(pair.color, radius = 18f, center = p2)
            }
        }
    }
}
