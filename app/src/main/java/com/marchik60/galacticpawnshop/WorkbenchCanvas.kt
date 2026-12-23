package com.marchik60.galacticpawnshop

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.random.Random

@Composable
fun AmbientLocationOverlay(
    locationId: LocationId,
    isAnimatedBg: Boolean
) {
    val inf = rememberInfiniteTransition(label = "ambient_fx")
    val phase by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing)),
        label = "phase"
    )
    val glowAlpha by inf.animateFloat(
        initialValue = 0.06f,
        targetValue = 0.16f,
        animationSpec = infiniteRepeatable(tween(2400), RepeatMode.Reverse),
        label = "glow"
    )

    val particles = remember(locationId) {
        List(24) {
            Triple(Random.nextFloat(), Random.nextFloat(), Random.nextFloat() * 3f + 1.5f)
        }
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        if (isAnimatedBg) {
            val rayColor = when (locationId) {
                LocationId.SEA -> Color(0xFF00E5FF)
                LocationId.WINTER -> Color(0xFFFFD54F)
                else -> Color(0xFF7C4DFF)
            }
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(rayColor.copy(alpha = glowAlpha), Color.Transparent)
                )
            )
        }

        particles.forEachIndexed { idx, (px, py, rad) ->
            when (locationId) {
                LocationId.WINTER -> {
                    val y = ((py + phase + idx * 0.03f) % 1f) * h
                    val x = ((px + kotlin.math.sin((phase * 6.28f + idx).toDouble()).toFloat() * 0.02f + 1f) % 1f) * w
                    drawCircle(Color.White.copy(alpha = 0.45f), radius = rad, center = Offset(x, y))
                }
                LocationId.SEA -> {
                    val y = ((1f - ((py + phase + idx * 0.04f) % 1f))) * h
                    val x = px * w
                    drawCircle(Color(0xFF80DEEA).copy(alpha = 0.35f), radius = rad, center = Offset(x, y))
                }
                else -> {
                    val alpha = 0.15f + 0.35f * abs(kotlin.math.sin((phase * 6.28f + idx).toDouble())).toFloat()
                    drawCircle(Color(0xFF80D8FF).copy(alpha = alpha), radius = rad * 0.8f, center = Offset(px * w, py * h))
                }
            }
        }
    }
}

@Composable
fun RealisticWorkbenchStage(
    item: RepairItemInstance,
    locationId: LocationId,
    activeTool: ToolSpec,
    toolBroken: Boolean,
    onProgressStep: (Float) -> Unit,
    onStageComplete: () -> Unit
) {
    val artRes = rememberDrawableRes(item.artifact.drawableName)
    val toolRes = rememberDrawableRes(activeTool.drawableName)

    var stageProgress by remember(item.uid, item.activeDamage) { mutableFloatStateOf(0f) }
    var stageFired by remember(item.uid, item.activeDamage) { mutableStateOf(false) }
    var fingerPos by remember { mutableStateOf<Offset?>(null) }
    val sparks = remember { mutableStateListOf<Offset>() }

    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0E1525).copy(alpha = 0.90f)),
        border = BorderStroke(1.5.dp, if (item.isCompleted) Color(0xFF69F0AE) else Color(0xFF00E5FF)),
        modifier = Modifier
            .fillMaxWidth()
            .height(215.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.artifact.name,
                    color = Color(0xFFFFD54F),
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
                Text(
                    text = "${item.conditionPercent}%",
                    color = Color(0xFF69F0AE),
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 12.sp
                )
            }

            if (!item.isCompleted) {
                Text(
                    text = if (toolBroken) "⚠️ Инструмент сломан! Нажмите на него ниже для починки"
                    else "Водите пальцем по предмету: ${item.activeDamage.getLocalizedDamageTitle(locationId)}",
                    color = if (toolBroken) Color(0xFFFF5252) else Color(0xFF80DEEA),
                    fontSize = 10.sp,
                    textAlign = TextAlign.Center
                )
            } else {
                Text(
                    text = "✨ Реставрация завершена!",
                    color = Color(0xFF69F0AE),
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp
                )
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF141E33))
                    .pointerInput(item.uid, item.activeDamage, item.isCompleted, toolBroken, activeTool.id) {
                        if (item.isCompleted || toolBroken) return@pointerInput
                        var accDist = 0f
                        detectDragGestures(
                            onDragStart = { pos -> fingerPos = pos },
                            onDragEnd = {
                                fingerPos = null
                                sparks.clear()
                            },
                            onDragCancel = {
                                fingerPos = null
                                sparks.clear()
                            }
                        ) { change, dragAmount ->
                            change.consume()
                            fingerPos = change.position
                            sparks.add(change.position)
                            if (sparks.size > 14) sparks.removeAt(0)

                            accDist += dragAmount.getDistance()
                            if (accDist >= 38f) {
                                accDist = 0f
                                onProgressStep(activeTool.speedMultiplier)
                                stageProgress = (stageProgress + 0.055f * activeTool.speedMultiplier).coerceIn(0f, 1f)
                                if (stageProgress >= 1f && !stageFired) {
                                    stageFired = true
                                    sparks.clear()
                                    onStageComplete()
                                }
                            }
                        }
                    }
            ) {
                if (artRes != 0) {
                    Image(
                        painter = painterResource(id = artRes),
                        contentDescription = null,
                        modifier = Modifier.size(118.dp)
                    )
                }

                // Визуальный слой загрязнения/дефекта, исчезающий по мере очистки
                val dirtAlpha = if (item.isCompleted) 0f else (1f - stageProgress) * 0.65f
                if (dirtAlpha > 0.02f) {
                    val overlayColor = when (item.activeDamage) {
                        DamageType.DUST -> Color(0xFF90A4AE)
                        DamageType.RUST -> Color(0xFF8D4004)
                        DamageType.WIRING -> Color(0xFF263238)
                        DamageType.CRACK -> Color(0xFF455A64)
                        DamageType.CALIB -> Color(0xFF311B92)
                    }
                    Box(
                        modifier = Modifier
                            .size(112.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(overlayColor.copy(alpha = dirtAlpha))
                    )
                }

                // Искры/следы работы инструмента
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val sparkColor = when (item.activeDamage) {
                        DamageType.DUST -> Color(0xFFE0F7FA)
                        DamageType.RUST -> Color(0xFFFFAB40)
                        DamageType.WIRING -> Color(0xFF00E5FF)
                        DamageType.CRACK -> Color(0xFFFF5252)
                        DamageType.CALIB -> Color(0xFFE040FB)
                    }
                    sparks.forEachIndexed { i, pt ->
                        val r = (i + 1) * 0.6f
                        drawCircle(sparkColor.copy(alpha = 0.7f), radius = r, center = pt)
                    }
                }

                // Иконка активного инструмента рядом с пальцем
                fingerPos?.let { pos ->
                    if (toolRes != 0) {
                        Image(
                            painter = painterResource(id = toolRes),
                            contentDescription = null,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .offset(
                                    x = (pos.x / 2.6f).dp.coerceIn(4.dp, 180.dp),
                                    y = (pos.y / 2.6f).dp.coerceIn(4.dp, 95.dp)
                                )
                                .size(38.dp)
                        )
                    }
                }
            }

            LinearProgressIndicator(
                progress = if (item.isCompleted) 1f else stageProgress,
                color = if (item.isCompleted) Color(0xFF69F0AE) else Color(0xFF00E5FF),
                trackColor = Color(0xFF26324D),
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp))
            )
        }
    }
}

/**
 * Мини-игра починки инструментов 1 и 2 уровней:
 * Поймайте бегунок в зелёной зоне 3 раза, чтобы восстановить прочность инструмента.
 */
@Composable
fun ToolRepairMiniGameModal(
    tool: OwnedToolState,
    onFixed: () -> Unit,
    onDiscardTool: () -> Unit,
    onClose: () -> Unit
) {
    val toolRes = rememberDrawableRes(tool.spec.drawableName)
    var cursorPos by remember { mutableFloatStateOf(0f) }
    var movingRight by remember { mutableStateOf(true) }
    var hits by remember { mutableIntStateOf(0) }
    var feedbackText by remember { mutableStateOf("Нажмите «УДАР / НАСТРОЙКА», когда бегунок в зелёной зоне!") }

    val targetStart = 0.36f
    val targetEnd = 0.64f

    LaunchedEffect(Unit) {
        while (true) {
            delay(16L)
            val speed = 0.022f + hits * 0.004f
            if (movingRight) {
                cursorPos += speed
                if (cursorPos >= 1f) {
                    cursorPos = 1f
                    movingRight = false
                }
            } else {
                cursorPos -= speed
                if (cursorPos <= 0f) {
                    cursorPos = 0f
                    movingRight = true
                }
            }
        }
    }

    Box(
        modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.84f)),
        contentAlignment = Alignment.Center
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF121A2E)),
            border = BorderStroke(2.dp, Color(0xFF00E5FF)),
            modifier = Modifier.fillMaxWidth(0.86f)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (toolRes != 0) {
                    Image(painter = painterResource(id = toolRes), contentDescription = null, modifier = Modifier.size(64.dp))
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text("🔧 Починка: ${tool.spec.name}", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                Text("Этапы починки: $hits / 3", color = Color(0xFF69F0AE), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Spacer(modifier = Modifier.height(8.dp))
                Text(feedbackText, color = Color(0xFFFFD54F), fontSize = 11.sp, textAlign = TextAlign.Center)
                Spacer(modifier = Modifier.height(14.dp))

                // Шкала с зелёной зоной и бегунком
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF26324D))
                        .border(1.dp, Color.Gray, RoundedCornerShape(8.dp))
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        drawRect(
                            color = Color(0xFF00C853).copy(alpha = 0.55f),
                            topLeft = Offset(w * targetStart, 0f),
                            size = androidx.compose.ui.geometry.Size(w * (targetEnd - targetStart), h)
                        )
                        val cx = w * cursorPos
                        drawRect(
                            color = Color(0xFFFFEE58),
                            topLeft = Offset((cx - 5f).coerceIn(0f, w - 10f), 0f),
                            size = androidx.compose.ui.geometry.Size(10f, h)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = {
                        if (cursorPos in targetStart..targetEnd) {
                            hits += 1
                            if (hits >= 3) {
                                onFixed()
                            } else {
                                feedbackText = "✅ Точно! Осталось ещё ${3 - hits} попадания!"
                            }
                        } else {
                            feedbackText = "❌ Мимо зелёной зоны! Попробуйте поймать центр."
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00C853)),
                    modifier = Modifier.fillMaxWidth().height(42.dp)
                ) {
                    Text(tool.spec.fixActionLabel.uppercase(), fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                }

                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onDiscardTool, modifier = Modifier.weight(1f)) {
                        Text("Выбросить", color = Color(0xFFFF5252), fontSize = 11.sp)
                    }
                    OutlinedButton(onClick = onClose, modifier = Modifier.weight(1f)) {
                        Text("Закрыть", color = Color.LightGray, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}
