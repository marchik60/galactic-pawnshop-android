package com.marchik60.galacticpawnshop

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

data class DebrisParticle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var alpha: Float,
    val color: Color,
    val radius: Float
)

@Composable
fun RealisticWorkbenchStage(
    item: RepairItemInstance,
    locationId: LocationId,
    activeTool: ToolSpec,
    toolBroken: Boolean,
    onProgressStep: (Float) -> Unit,
    onStageComplete: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val artResId = remember(item.artifact.drawableName) {
        context.resources.getIdentifier(item.artifact.drawableName, "drawable", context.packageName)
    }

    val gridSize = 14
    val totalCells = gridSize * gridSize
    val dirtMask = remember(item.uid, item.activeDamage) {
        mutableStateListOf<Boolean>().apply { repeat(totalCells) { add(true) } }
    }

    val particles = remember { mutableStateListOf<DebrisParticle>() }
    var tick by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        while (true) {
            withFrameNanos {
                if (particles.isNotEmpty()) {
                    val iter = particles.listIterator()
                    while (iter.hasNext()) {
                        val p = iter.next()
                        p.x += p.vx
                        p.y += p.vy
                        p.vy += 0.35f
                        p.alpha -= 0.04f
                        if (p.alpha <= 0f) iter.remove()
                    }
                    tick++
                }
            }
        }
    }

    val clearedRatio = dirtMask.count { !it }.toFloat() / totalCells

    LaunchedEffect(clearedRatio) {
        if (clearedRatio >= 0.88f && !item.isCompleted) {
            onStageComplete()
        }
    }

    val brushRadius = when {
        toolBroken -> 0f
        activeTool.level == 0 -> 38f
        activeTool.level == 1 -> 52f
        activeTool.level == 2 -> 72f
        else -> 95f
    }

    val particleColor = when (item.activeDamage) {
        DamageType.DUST -> when (locationId) {
            LocationId.SEA -> Color(0xFF2E7D32)
            LocationId.WINTER -> Color(0xFFE0F7FA)
            else -> Color(0xFF8D6E63)
        }
        DamageType.RUST -> if (locationId == LocationId.WINTER) Color(0xFF80DEEA) else Color(0xFFD84315)
        DamageType.WIRING -> Color(0xFFFFAB00)
        DamageType.CRACK -> Color(0xFF00E5FF)
        DamageType.CALIB -> Color(0xFFE040FB)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(255.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFF0E131F).copy(alpha = 0.88f))
            .border(1.5.dp, Color(0xFF26324D), RoundedCornerShape(18.dp))
            .pointerInput(item.uid, item.activeDamage, activeTool.id, toolBroken) {
                detectDragGestures { change, _ ->
                    change.consume()
                    if (toolBroken) return@detectDragGestures
                    val pos = change.position
                    val cellW = size.width.toFloat() / gridSize
                    val cellH = size.height.toFloat() / gridSize
                    var hit = false

                    for (r in 0 until gridSize) {
                        for (c in 0 until gridSize) {
                            val idx = r * gridSize + c
                            if (dirtMask[idx]) {
                                val cx = (c + 0.5f) * cellW
                                val cy = (r + 0.5f) * cellH
                                if (hypot(pos.x - cx, pos.y - cy) <= brushRadius) {
                                    dirtMask[idx] = false
                                    hit = true
                                }
                            }
                        }
                    }

                    if (hit) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onProgressStep(activeTool.speedMultiplier)
                        repeat(4) {
                            particles.add(
                                DebrisParticle(
                                    x = pos.x + Random.nextFloat() * 20f - 10f,
                                    y = pos.y + Random.nextFloat() * 20f - 10f,
                                    vx = Random.nextFloat() * 8f - 4f,
                                    vy = Random.nextFloat() * -6f - 1f,
                                    alpha = 1f,
                                    color = particleColor,
                                    radius = Random.nextFloat() * 4f + 2.5f
                                )
                            )
                        }
                    }
                }
            }
            .pointerInput(item.uid, item.activeDamage, activeTool.id, toolBroken) {
                detectTapGestures { pos ->
                    if (toolBroken) return@detectTapGestures
                    val cellW = size.width.toFloat() / gridSize
                    val cellH = size.height.toFloat() / gridSize
                    for (r in 0 until gridSize) {
                        for (c in 0 until gridSize) {
                            val idx = r * gridSize + c
                            if (dirtMask[idx]) {
                                val cx = (c + 0.5f) * cellW
                                val cy = (r + 0.5f) * cellH
                                if (hypot(pos.x - cx, pos.y - cy) <= brushRadius * 1.25f) {
                                    dirtMask[idx] = false
                                }
                            }
                        }
                    }
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onProgressStep(activeTool.speedMultiplier)
                    repeat(6) {
                        particles.add(
                            DebrisParticle(
                                x = pos.x,
                                y = pos.y,
                                vx = Random.nextFloat() * 10f - 5f,
                                vy = Random.nextFloat() * -8f - 2f,
                                alpha = 1f,
                                color = particleColor,
                                radius = Random.nextFloat() * 4.5f + 2f
                            )
                        )
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        if (artResId != 0) {
            Image(
                painter = painterResource(id = artResId),
                contentDescription = item.artifact.name,
                modifier = Modifier.size(195.dp),
                contentScale = ContentScale.Fit
            )
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            val cellW = size.width / gridSize
            val cellH = size.height / gridSize
            val cx = size.width / 2f
            val cy = size.height / 2f

            for (r in 0 until gridSize) {
                for (c in 0 until gridSize) {
                    if (dirtMask[r * gridSize + c]) {
                        val left = c * cellW
                        val top = r * cellH
                        val distFromCenter = hypot(left + cellW / 2f - cx, top + cellH / 2f - cy)
                        if (distFromCenter < size.minDimension * 0.43f) {
                            when (item.activeDamage) {
                                DamageType.DUST -> {
                                    val baseColor = when (locationId) {
                                        LocationId.SEA -> if ((r + c) % 2 == 0) Color(0xCC1B4332) else Color(0xBB2D6A4F)
                                        LocationId.WINTER -> if ((r + c) % 2 == 0) Color(0xDCE0F7FA) else Color(0xCCB2EBF2)
                                        else -> if ((r + c) % 2 == 0) Color(0xCC4E342E) else Color(0xBB6D4C41)
                                    }
                                    drawRoundRect(
                                        color = baseColor,
                                        topLeft = Offset(left, top),
                                        size = Size(cellW + 2f, cellH + 2f)
                                    )
                                }
                                DamageType.RUST -> {
                                    val rustColor = if (locationId == LocationId.WINTER) Color(0xCC4DD0E1) else Color(0xCCBF360C)
                                    drawCircle(
                                        color = rustColor,
                                        radius = cellW * 0.62f,
                                        center = Offset(left + cellW / 2f, top + cellH / 2f)
                                    )
                                }
                                DamageType.WIRING -> {
                                    drawCircle(
                                        color = Color(0xDD121212),
                                        radius = cellW * 0.65f,
                                        center = Offset(left + cellW / 2f, top + cellH / 2f)
                                    )
                                    if ((r + c) % 3 == 0) {
                                        drawLine(
                                            color = if (r % 2 == 0) Color(0xFFFF5252) else Color(0xFFFFB300),
                                            start = Offset(left + 4f, top + 4f),
                                            end = Offset(left + cellW - 2f, top + cellH - 4f),
                                            strokeWidth = 3.5f,
                                            cap = StrokeCap.Round
                                        )
                                    }
                                }
                                DamageType.CRACK -> {
                                    drawLine(
                                        color = Color(0xEE1A1A1A),
                                        start = Offset(left, top),
                                        end = Offset(left + cellW, top + cellH),
                                        strokeWidth = 5f
                                    )
                                    drawLine(
                                        color = Color(0x9900E5FF),
                                        start = Offset(left + 2f, top),
                                        end = Offset(left + cellW, top + cellH - 2f),
                                        strokeWidth = 2f
                                    )
                                }
                                DamageType.CALIB -> {
                                    drawCircle(
                                        color = Color(0x99AA00FF),
                                        radius = cellW * 0.45f,
                                        center = Offset(left + cellW / 2f, top + cellH / 2f),
                                        style = Stroke(width = 3f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (item.usedHackJob && item.activeDamage == DamageType.WIRING && clearedRatio > 0.45f) {
                drawRect(color = Color(0xFF1565C0), topLeft = Offset(cx - 26f, cy - 10f), size = Size(52f, 20f))
                drawRect(color = Color(0xFF42A5F5), topLeft = Offset(cx - 26f, cy - 4f), size = Size(52f, 5f))
            }

            @Suppress("UNUSED_EXPRESSION")
            tick
            particles.forEach { p ->
                drawCircle(
                    color = p.color.copy(alpha = p.alpha.coerceIn(0f, 1f)),
                    radius = p.radius,
                    center = Offset(p.x, p.y)
                )
            }
        }

        // Верхняя плашка этапа
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(8.dp)
                .background(Color.Black.copy(alpha = 0.72f), RoundedCornerShape(8.dp))
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            val pct = (clearedRatio * 100 / 0.88f).toInt().coerceIn(0, 100)
            Text(
                text = if (toolBroken) "⚠️ Инструмент вышел из строя! Почините или выберите другой"
                else "${item.activeDamage.title}: $pct%",
                color = if (toolBroken) Color(0xFFFF5252) else Color(0xFF69F0AE),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

/**
 * Мини-игра починки самого инструмента (штопка дырки на тряпке, заточка щётки, замена жала паяльника и т.д.)
 */
@Composable
fun ToolRepairMiniGameModal(
    tool: OwnedToolState,
    onFixed: () -> Unit,
    onDiscardTool: () -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val toolRes = remember(tool.spec.drawableName) {
        context.resources.getIdentifier(tool.spec.drawableName, "drawable", context.packageName)
    }

    // 6 точек стежков / заточки / калибровки, которые нужно прошить или провести пальцем
    val stitchedPoints = remember { mutableStateListOf<Int>() }
    val totalPoints = 6

    LaunchedEffect(stitchedPoints.size) {
        if (stitchedPoints.size >= totalPoints) {
            onFixed()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.84f)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFF131B2E))
                .border(1.5.dp, Color(0xFF00E5FF), RoundedCornerShape(18.dp))
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "🧵 ${tool.spec.fixActionLabel}: ${tool.spec.name}",
                color = Color(0xFFFFD54F),
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
            Text(
                text = "Проведите или нажмите по всем 6 точкам разрыва/износа, чтобы восстановить инструмент!",
                color = Color.LightGray,
                fontSize = 11.sp,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(12.dp))

            Box(
                modifier = Modifier
                    .size(220.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF0B101C))
                    .pointerInput(Unit) {
                        detectDragGestures { change, _ ->
                            change.consume()
                            val w = size.width.toFloat()
                            val h = size.height.toFloat()
                            for (i in 0 until totalPoints) {
                                if (i !in stitchedPoints) {
                                    val px = w * (0.25f + (i % 2) * 0.5f)
                                    val py = h * (0.22f + (i / 2) * 0.28f)
                                    if (hypot(change.position.x - px, change.position.y - py) <= 45f) {
                                        stitchedPoints.add(i)
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    }
                                }
                            }
                        }
                    }
                    .pointerInput(Unit) {
                        detectTapGestures { pos ->
                            val w = size.width.toFloat()
                            val h = size.height.toFloat()
                            for (i in 0 until totalPoints) {
                                if (i !in stitchedPoints) {
                                    val px = w * (0.25f + (i % 2) * 0.5f)
                                    val py = h * (0.22f + (i / 2) * 0.28f)
                                    if (hypot(pos.x - px, pos.y - py) <= 55f) {
                                        stitchedPoints.add(i)
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    }
                                }
                            }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                if (toolRes != 0) {
                    Image(
                        painter = painterResource(id = toolRes),
                        contentDescription = null,
                        modifier = Modifier.size(140.dp),
                        alpha = 0.85f
                    )
                }

                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    // Линия разрыва / дефекта посередине
                    drawLine(
                        color = Color(0xFFFF5252),
                        start = Offset(w * 0.5f, h * 0.16f),
                        end = Offset(w * 0.5f, h * 0.84f),
                        strokeWidth = 5f,
                        cap = StrokeCap.Round
                    )

                    // Стежки / точки ремонта
                    for (i in 0 until totalPoints) {
                        val px = w * (0.25f + (i % 2) * 0.5f)
                        val py = h * (0.22f + (i / 2) * 0.28f)
                        val done = i in stitchedPoints
                        drawCircle(
                            color = if (done) Color(0xFF00E676) else Color(0xFFFFAB00),
                            radius = 16f,
                            center = Offset(px, py)
                        )
                        if (done) {
                            drawLine(
                                color = Color(0xFF00E5FF),
                                start = Offset(w * 0.25f, py),
                                end = Offset(w * 0.75f, py),
                                strokeWidth = 5f,
                                cap = StrokeCap.Round
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text("Прогресс: ${stitchedPoints.size} / $totalPoints", color = Color(0xFF69F0AE), fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = onDiscardTool,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD50000)),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Выкинуть", fontSize = 11.sp)
                }
                TextButton(onClick = onClose, modifier = Modifier.weight(1f)) {
                    Text("Отмена", color = Color.LightGray)
                }
            }
        }
    }
}

@Composable
fun AmbientLocationOverlay(locationId: LocationId, isAnimatedBg: Boolean) {
    val infiniteTransition = rememberInfiniteTransition(label = "weather")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )

    val particleCount = if (isAnimatedBg) 34 else 14

    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        for (i in 0 until particleCount) {
            val seedX = ((i * 73) % 100) / 100f
            val seedSpeed = 0.6f + ((i * 19) % 10) / 10f
            val progress = (phase * seedSpeed + (i * 0.13f)) % 1f

            when (locationId) {
                LocationId.WINTER -> {
                    val x = w * seedX + sin(progress * 6.28f + i) * 24f
                    val y = h * progress
                    drawCircle(
                        color = Color.White.copy(alpha = if (isAnimatedBg) 0.75f else 0.4f),
                        radius = (i % 3 + 2).toFloat(),
                        center = Offset(x, y)
                    )
                }
                LocationId.SEA -> {
                    val x = w * seedX + cos(progress * 6.28f + i) * 18f
                    val y = h * (1f - progress)
                    drawCircle(
                        color = Color(0xFF80DEEA).copy(alpha = if (isAnimatedBg) 0.55f else 0.25f),
                        radius = (i % 4 + 2).toFloat(),
                        center = Offset(x, y),
                        style = Stroke(width = 1.5f)
                    )
                }
                LocationId.SPACE -> {
                    val x = w * seedX
                    val y = h * progress
                    drawCircle(
                        color = (if (i % 2 == 0) Color(0xFF00E5FF) else Color(0xFFE040FB))
                            .copy(alpha = if (isAnimatedBg) 0.65f else 0.3f),
                        radius = (i % 2 + 1.5f),
                        center = Offset(x, y)
                    )
                }
                else -> {}
            }
        }
    }
}
