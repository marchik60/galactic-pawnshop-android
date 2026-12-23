package com.marchik60.galacticpawnshop

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

private data class SeaBarnacleNode(
    val id: Int,
    val pos: Offset
)

@Composable
fun SeaArtifactMiniGame(
    item: RepairItemInstance,
    activeTool: ToolSpec,
    toolBroken: Boolean,
    artRes: Int,
    toolRes: Int,
    onProgressStep: (Float) -> Unit,
    onStageComplete: () -> Unit
) {
    val damage = item.activeDamage
    val totalBarnacles = 5
    var progress by remember(item.uid, damage) { mutableFloatStateOf(0f) }
    var completed by remember(item.uid, damage) { mutableStateOf(false) }

    val barnacles = remember(item.uid, damage) {
        mutableStateListOf(
            SeaBarnacleNode(0, Offset(0.24f, 0.28f)),
            SeaBarnacleNode(1, Offset(0.76f, 0.28f)),
            SeaBarnacleNode(2, Offset(0.50f, 0.46f)),
            SeaBarnacleNode(3, Offset(0.26f, 0.64f)),
            SeaBarnacleNode(4, Offset(0.74f, 0.64f))
        )
    }

    val sonarPhase by rememberInfiniteTransition(label = "sonar").animateFloat(
        initialValue = 0.15f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1700, easing = LinearEasing)),
        label = "sonar_r"
    )

    val bubbles = remember { mutableStateListOf<Offset>() }
    var activePointer by remember { mutableStateOf<Offset?>(null) }

    BoxWithConstraints(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0A2E47), Color(0xFF041422))
                )
            )
            .border(1.dp, Color(0xFF26C6DA).copy(alpha = 0.55f), RoundedCornerShape(14.dp))
            .pointerInput(item.uid, damage, toolBroken, completed, activeTool.id) {
                if (completed || toolBroken) return@pointerInput
                var acc = 0f
                detectDragGestures(
                    onDragStart = { pos -> activePointer = pos },
                    onDragEnd = {
                        activePointer = null
                        bubbles.clear()
                    },
                    onDragCancel = {
                        activePointer = null
                        bubbles.clear()
                    }
                ) { change, dragAmount ->
                    change.consume()
                    val pos = change.position
                    activePointer = pos
                    bubbles.add(pos)
                    if (bubbles.size > 20) bubbles.removeAt(0)

                    if (damage == DamageType.DUST || damage == DamageType.WIRING || damage == DamageType.CALIB) {
                        acc += dragAmount.getDistance()
                        if (acc >= 32f) {
                            acc = 0f
                            onProgressStep(activeTool.speedMultiplier)
                            progress = (progress + 0.068f * activeTool.speedMultiplier).coerceIn(0f, 1f)
                            if (progress >= 1f) {
                                completed = true
                                bubbles.clear()
                                onStageComplete()
                            }
                        }
                    }
                }
            }
    ) {
        val w = maxWidth
        val h = maxHeight
        val nodeSize = 36.dp
        val maxX = (w - nodeSize - 8.dp).coerceAtLeast(8.dp)
        val maxY = (h - nodeSize - 34.dp).coerceAtLeast(8.dp)

        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width * 0.5f, size.height * 0.5f)
            val maxR = size.minDimension * 0.48f
            drawCircle(
                color = Color(0xFF00E5FF).copy(alpha = (1f - sonarPhase) * 0.28f),
                radius = maxR * sonarPhase,
                center = center,
                style = Stroke(width = 3f)
            )

            bubbles.forEachIndexed { idx, pt ->
                val r = 5f + (idx % 5) * 2.5f
                drawCircle(Color(0xFFB2EBF2).copy(alpha = 0.5f), radius = r, center = pt, style = Stroke(width = 1.8f))
            }

            if (bubbles.size > 2) {
                val path = Path().apply {
                    moveTo(bubbles.first().x, bubbles.first().y)
                    for (i in 1 until bubbles.size) lineTo(bubbles[i].x, bubbles[i].y)
                }
                drawPath(path, Color(0xFF4DD0E1).copy(alpha = 0.45f), style = Stroke(width = 12f, cap = StrokeCap.Round))
            }
        }

        if (artRes != 0) {
            Image(
                painter = painterResource(id = artRes),
                contentDescription = null,
                modifier = Modifier.size(116.dp)
            )
        }

        if (!completed && damage == DamageType.DUST) {
            Box(
                modifier = Modifier
                    .size(112.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFF2E5A44).copy(alpha = (1f - progress) * 0.68f))
            )
        }

        if (!completed && (damage == DamageType.RUST || damage == DamageType.CRACK)) {
            barnacles.forEach { node ->
                val left = (w * node.pos.x - nodeSize / 2).coerceIn(8.dp, maxX)
                val top = (h * node.pos.y - nodeSize / 2).coerceIn(8.dp, maxY)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .offset(x = left, y = top)
                        .size(nodeSize)
                        .clip(CircleShape)
                        .background(Color(0xFF8D6E63))
                        .border(1.5.dp, Color(0xFF80DEEA), CircleShape)
                        .clickable(enabled = !toolBroken) {
                            if (barnacles.remove(node)) {
                                onProgressStep(activeTool.speedMultiplier)
                                progress = ((totalBarnacles - barnacles.size).toFloat() / totalBarnacles).coerceIn(0f, 1f)
                                if (barnacles.isEmpty()) {
                                    completed = true
                                    onStageComplete()
                                }
                            }
                        }
                ) {
                    Text("🐚", fontSize = 15.sp)
                }
            }
        }

        activePointer?.let { pos ->
            if (toolRes != 0) {
                Image(
                    painter = painterResource(id = toolRes),
                    contentDescription = null,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .offset(
                            x = (pos.x / 2.6f).dp.coerceIn(4.dp, (w - 42.dp).coerceAtLeast(4.dp)),
                            y = (pos.y / 2.6f).dp.coerceIn(4.dp, (h - 42.dp).coerceAtLeast(4.dp))
                        )
                        .size(36.dp)
                )
            }
        }

        val clearedCount = (totalBarnacles - barnacles.size).coerceIn(0, totalBarnacles)
        Text(
            text = if (completed) "✨ Очищено"
            else if (damage == DamageType.RUST || damage == DamageType.CRACK) "Наросты: $clearedCount/$totalBarnacles"
            else "Гидро-мойка ${(progress * 100).roundToInt()}%",
            color = Color(0xFFE0F7FA),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 5.dp)
                .background(Color(0xFF041422).copy(alpha = 0.78f), RoundedCornerShape(8.dp))
                .padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}
