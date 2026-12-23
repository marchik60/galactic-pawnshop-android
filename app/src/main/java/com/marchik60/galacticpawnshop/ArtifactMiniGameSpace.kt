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
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt

private data class SpaceRepairNode(
    val id: Int,
    val pos: Offset
)

@Composable
fun SpaceArtifactMiniGame(
    item: RepairItemInstance,
    activeTool: ToolSpec,
    toolBroken: Boolean,
    artRes: Int,
    toolRes: Int,
    onProgressStep: (Float) -> Unit,
    onStageComplete: () -> Unit
) {
    val damage = item.activeDamage
    val totalNodes = 5
    var progress by remember(item.uid, damage) { mutableFloatStateOf(0f) }
    var completed by remember(item.uid, damage) { mutableStateOf(false) }

    val nodes = remember(item.uid, damage) {
        mutableStateListOf(
            SpaceRepairNode(0, Offset(0.24f, 0.28f)),
            SpaceRepairNode(1, Offset(0.76f, 0.28f)),
            SpaceRepairNode(2, Offset(0.50f, 0.46f)),
            SpaceRepairNode(3, Offset(0.26f, 0.64f)),
            SpaceRepairNode(4, Offset(0.74f, 0.64f))
        )
    }

    var calibHold by remember(item.uid, damage) { mutableFloatStateOf(0f) }
    var cursorX by remember(item.uid, damage) { mutableFloatStateOf(0.5f) }
    val targetX = remember(item.uid, damage) { 0.5f }

    val pulse by rememberInfiniteTransition(label = "space_pulse").animateFloat(
        initialValue = 0.65f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse"
    )

    val trail = remember { mutableStateListOf<Offset>() }
    var activePointer by remember { mutableStateOf<Offset?>(null) }

    LaunchedEffect(item.uid, damage, toolBroken, completed) {
        if (completed || toolBroken || damage != DamageType.CALIB) return@LaunchedEffect
        while (!completed) {
            delay(45L)
            val inZone = abs(cursorX - targetX) <= 0.14f
            calibHold = if (inZone) (calibHold + 0.032f * activeTool.speedMultiplier).coerceIn(0f, 1f)
            else (calibHold - 0.014f).coerceAtLeast(0f)
            progress = calibHold
            if (calibHold >= 1f) {
                completed = true
                onStageComplete()
            }
        }
    }

    BoxWithConstraints(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF1D2B53), Color(0xFF0A0F1E))
                )
            )
            .border(1.dp, Color(0xFF00E5FF).copy(alpha = 0.45f), RoundedCornerShape(14.dp))
            .pointerInput(item.uid, damage, toolBroken, completed, activeTool.id) {
                if (completed || toolBroken) return@pointerInput
                var acc = 0f
                detectDragGestures(
                    onDragStart = { pos ->
                        activePointer = pos
                        trail.clear()
                        trail.add(pos)
                    },
                    onDragEnd = {
                        activePointer = null
                        trail.clear()
                    },
                    onDragCancel = {
                        activePointer = null
                        trail.clear()
                    }
                ) { change, dragAmount ->
                    change.consume()
                    val pos = change.position
                    activePointer = pos
                    trail.add(pos)
                    if (trail.size > 18) trail.removeAt(0)

                    when (damage) {
                        DamageType.DUST, DamageType.WIRING -> {
                            acc += dragAmount.getDistance()
                            if (acc >= 30f) {
                                acc = 0f
                                onProgressStep(activeTool.speedMultiplier)
                                progress = (progress + 0.065f * activeTool.speedMultiplier).coerceIn(0f, 1f)
                                if (progress >= 1f) {
                                    completed = true
                                    trail.clear()
                                    onStageComplete()
                                }
                            }
                        }
                        DamageType.CALIB -> {
                            cursorX = (cursorX + dragAmount.x / size.width.coerceAtLeast(1)).coerceIn(0.08f, 0.92f)
                        }
                        else -> Unit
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
            val step = 28.dp.toPx()
            val gridColor = Color(0xFF00E5FF).copy(alpha = 0.08f)
            var x = 0f
            while (x < size.width) {
                drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), 1f)
                x += step
            }
            var y = 0f
            while (y < size.height) {
                drawLine(gridColor, Offset(0f, y), Offset(size.width, y), 1f)
                y += step
            }

            if (trail.size > 1) {
                val path = Path().apply {
                    moveTo(trail.first().x, trail.first().y)
                    for (i in 1 until trail.size) lineTo(trail[i].x, trail[i].y)
                }
                val beamColor = if (damage == DamageType.WIRING) Color(0xFF7C4DFF) else Color(0xFF00E5FF)
                drawPath(path, beamColor.copy(alpha = 0.85f), style = Stroke(width = 7f, cap = StrokeCap.Round))
                drawPath(path, Color.White.copy(alpha = 0.9f), style = Stroke(width = 2.5f, cap = StrokeCap.Round))
            }

            if (damage == DamageType.CALIB && !completed) {
                val center = Offset(size.width * 0.5f, size.height * 0.5f)
                drawCircle(Color(0xFF69F0AE).copy(alpha = 0.25f * pulse), radius = size.minDimension * 0.34f, center = center)
                drawCircle(Color(0xFF69F0AE), radius = size.minDimension * 0.34f, center = center, style = Stroke(width = 3f))
                drawCircle(Color(0xFFE040FB), radius = 14f, center = Offset(size.width * cursorX, center.y))
            }
        }

        if (artRes != 0) {
            Image(
                painter = painterResource(id = artRes),
                contentDescription = null,
                modifier = Modifier.size(116.dp)
            )
        }

        if (!completed && (damage == DamageType.DUST || damage == DamageType.WIRING)) {
            val layerAlpha = (1f - progress) * 0.62f
            val tint = if (damage == DamageType.WIRING) Color(0xFF311B92) else Color(0xFF90A4AE)
            Box(
                modifier = Modifier
                    .size(112.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(tint.copy(alpha = layerAlpha))
            )
        }

        if (!completed && (damage == DamageType.RUST || damage == DamageType.CRACK)) {
            nodes.forEach { node ->
                val left = (w * node.pos.x - nodeSize / 2).coerceIn(8.dp, maxX)
                val top = (h * node.pos.y - nodeSize / 2).coerceIn(8.dp, maxY)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .offset(x = left, y = top)
                        .size(nodeSize)
                        .clip(CircleShape)
                        .background(
                            if (damage == DamageType.RUST) Color(0xFFFF6D00).copy(alpha = 0.9f)
                            else Color(0xFFD50000).copy(alpha = 0.9f)
                        )
                        .border(1.5.dp, Color(0xFFFFD54F), CircleShape)
                        .clickable(enabled = !toolBroken) {
                            if (nodes.remove(node)) {
                                onProgressStep(activeTool.speedMultiplier)
                                progress = ((totalNodes - nodes.size).toFloat() / totalNodes).coerceIn(0f, 1f)
                                if (nodes.isEmpty()) {
                                    completed = true
                                    onStageComplete()
                                }
                            }
                        }
                ) {
                    Text(if (damage == DamageType.RUST) "⚡" else "🛡", fontSize = 14.sp)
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

        val clearedCount = (totalNodes - nodes.size).coerceIn(0, totalNodes)
        Text(
            text = when {
                completed -> "✨ 100%"
                damage == DamageType.RUST || damage == DamageType.CRACK -> "Узлы: $clearedCount/$totalNodes"
                damage == DamageType.CALIB -> "Удерживайте центр • ${(progress * 100).roundToInt()}%"
                else -> "Лазер-очистка ${(progress * 100).roundToInt()}%"
            },
            color = Color.White,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 5.dp)
                .background(Color.Black.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                .padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}
