package com.marchik60.galacticpawnshop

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

@Composable
fun WinterArtifactMiniGame(
    item: RepairItemInstance,
    activeTool: ToolSpec,
    toolBroken: Boolean,
    artRes: Int,
    toolRes: Int,
    onProgressStep: (Float) -> Unit,
    onStageComplete: () -> Unit
) {
    val damage = item.activeDamage
    var progress by remember(item.uid, damage) { mutableFloatStateOf(0f) }
    var completed by remember(item.uid, damage) { mutableStateOf(false) }

    val iceShards = remember(item.uid, damage) {
        mutableStateListOf(
            Offset(0.24f, 0.28f),
            Offset(0.75f, 0.28f),
            Offset(0.50f, 0.50f),
            Offset(0.26f, 0.75f),
            Offset(0.74f, 0.75f)
        )
    }

    val warmthTrail = remember { mutableStateListOf<Offset>() }
    var activePointer by remember { mutableStateOf<Offset?>(null) }

    BoxWithConstraints(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF1A3A5F), Color(0xFF0E1D33))
                )
            )
            .border(1.dp, Color(0xFFFFD54F).copy(alpha = 0.6f), RoundedCornerShape(14.dp))
            .pointerInput(item.uid, damage, toolBroken, completed, activeTool.id) {
                if (completed || toolBroken) return@pointerInput
                var acc = 0f
                detectDragGestures(
                    onDragStart = { pos -> activePointer = pos },
                    onDragEnd = {
                        activePointer = null
                        warmthTrail.clear()
                    },
                    onDragCancel = {
                        activePointer = null
                        warmthTrail.clear()
                    }
                ) { change, dragAmount ->
                    change.consume()
                    val pos = change.position
                    activePointer = pos
                    warmthTrail.add(pos)
                    if (warmthTrail.size > 18) warmthTrail.removeAt(0)

                    if (damage == DamageType.DUST || damage == DamageType.WIRING || damage == DamageType.CALIB) {
                        acc += dragAmount.getDistance()
                        if (acc >= 30f) {
                            acc = 0f
                            onProgressStep(activeTool.speedMultiplier)
                            progress = (progress + 0.068f * activeTool.speedMultiplier).coerceIn(0f, 1f)
                            if (progress >= 1f) {
                                completed = true
                                warmthTrail.clear()
                                onStageComplete()
                            }
                        }
                    }
                }
            }
    ) {
        val w = maxWidth
        val h = maxHeight

        Canvas(modifier = Modifier.fillMaxSize()) {
            if (warmthTrail.size > 1) {
                val path = Path().apply {
                    moveTo(warmthTrail.first().x, warmthTrail.first().y)
                    for (i in 1 until warmthTrail.size) lineTo(warmthTrail[i].x, warmthTrail[i].y)
                }
                drawPath(path, Color(0xFFFFD54F).copy(alpha = 0.72f), style = Stroke(width = 14f, cap = StrokeCap.Round))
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
                    .background(Color(0xFFE1F5FE).copy(alpha = (1f - progress) * 0.65f))
            )
        }

        if (!completed && (damage == DamageType.RUST || damage == DamageType.CRACK)) {
            iceShards.forEach { pt ->
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .offset(x = w * pt.x - 16.dp, y = h * pt.y - 16.dp)
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF4FC3F7).copy(alpha = 0.9f))
                        .border(1.5.dp, Color(0xFFFFD54F), CircleShape)
                        .clickable(enabled = !toolBroken) {
                            iceShards.remove(pt)
                            onProgressStep(activeTool.speedMultiplier)
                            progress = ((5 - iceShards.size) / 5f).coerceIn(0f, 1f)
                            if (iceShards.isEmpty()) {
                                completed = true
                                onStageComplete()
                            }
                        }
                ) {
                    Text("❄️", fontSize = 13.sp)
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

        Text(
            text = if (completed) "✨ Готово"
            else if (damage == DamageType.RUST || damage == DamageType.CRACK) "Лёд: ${5 - iceShards.size}/5"
            else "Растопка ${(progress * 100).roundToInt()}%",
            color = Color(0xFFFFF8E1),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 5.dp)
                .background(Color(0xFF0E1D33).copy(alpha = 0.8f), RoundedCornerShape(8.dp))
                .padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}
