package com.marchik60.galacticpawnshop

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
import kotlin.math.roundToInt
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
 * 5 уникальных мини-игр для восстановления инструментов (по типу DamageType)
 * + кнопка «Пропустить мини-игру (Реклама)» внизу каждого окна.
 */
@Composable
fun ToolRepairMiniGameModal(
    tool: OwnedToolState,
    onFixed: () -> Unit,
    onDiscardTool: () -> Unit,
    onClose: () -> Unit
) {
    val toolRes = rememberDrawableRes(tool.spec.drawableName)

    Box(
        modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.85f)),
        contentAlignment = Alignment.Center
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF121A2E)),
            border = BorderStroke(2.dp, Color(0xFF00E5FF)),
            modifier = Modifier.fillMaxWidth(0.88f)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("🔧 Починка: ${tool.spec.name}", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                Text(tool.spec.damageType.categoryTitle, color = Color(0xFF80DEEA), fontSize = 11.sp)
                Spacer(modifier = Modifier.height(10.dp))

                when (tool.spec.damageType) {
                    DamageType.DUST -> DustWashMiniGame(tool = tool, toolRes = toolRes, onFixed = onFixed)
                    DamageType.RUST -> RustSharpenMiniGame(tool = tool, toolRes = toolRes, onFixed = onFixed)
                    DamageType.WIRING -> WiringVoltageMiniGame(tool = tool, toolRes = toolRes, onFixed = onFixed)
                    DamageType.CRACK -> CrackPressureMiniGame(tool = tool, toolRes = toolRes, onFixed = onFixed)
                    DamageType.CALIB -> CalibFocusMiniGame(tool = tool, toolRes = toolRes, onFixed = onFixed)
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Кнопка пропуска мини-игры за рекламу
                Button(
                    onClick = onFixed,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFB300)),
                    modifier = Modifier.fillMaxWidth().height(40.dp)
                ) {
                    Text(
                        text = "📺 Пропустить мини-игру (Реклама)",
                        color = Color.Black,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.sp
                    )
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

// 1. Очистка и пыль: водить пальцем вправо-влево по инструменту
@Composable
private fun DustWashMiniGame(tool: OwnedToolState, toolRes: Int, onFixed: () -> Unit) {
    var cleanProgress by remember { mutableFloatStateOf(0f) }
    var completed by remember { mutableStateOf(false) }

    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "Интенсивно трите инструмент пальцем вправо-влево!",
            color = Color(0xFFFFD54F),
            fontSize = 11.sp,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(10.dp))

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF1A253D))
                .border(1.dp, Color(0xFF00E5FF), RoundedCornerShape(12.dp))
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        if (!completed) {
                            cleanProgress = (cleanProgress + abs(dragAmount.x) / 2600f).coerceIn(0f, 1f)
                            if (cleanProgress >= 1f) {
                                completed = true
                                onFixed()
                            }
                        }
                    }
                }
        ) {
            if (toolRes != 0) {
                Image(painter = painterResource(id = toolRes), contentDescription = null, modifier = Modifier.size(82.dp))
            }
            Box(
                modifier = Modifier
                    .size(88.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF78909C).copy(alpha = (1f - cleanProgress) * 0.72f))
            )
            Text(
                text = "↔️ ${(cleanProgress * 100).roundToInt()}%",
                color = Color.White,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 14.sp,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp)
                    .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
        LinearProgressIndicator(
            progress = cleanProgress,
            color = Color(0xFF00E5FF),
            trackColor = Color(0xFF26324D),
            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
        )
    }
}

// 2. Ржавчина и налёт: сбить 5 зазубрин нажатиями
@Composable
private fun RustSharpenMiniGame(tool: OwnedToolState, toolRes: Int, onFixed: () -> Unit) {
    val notches = remember {
        mutableStateListOf(
            Offset(0.22f, 0.28f),
            Offset(0.75f, 0.25f),
            Offset(0.48f, 0.50f),
            Offset(0.26f, 0.74f),
            Offset(0.74f, 0.72f)
        )
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "Нажмите на все зазубрины и наросты (${5 - notches.size}/5)!",
            color = Color(0xFFFFAB40),
            fontSize = 11.sp,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(10.dp))

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(130.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF1A253D))
                .border(1.dp, Color(0xFFFF9100), RoundedCornerShape(12.dp))
        ) {
            val boxW = maxWidth
            val boxH = maxHeight

            if (toolRes != 0) {
                Image(
                    painter = painterResource(id = toolRes),
                    contentDescription = null,
                    modifier = Modifier.size(86.dp).align(Alignment.Center)
                )
            }

            notches.forEach { pos ->
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .offset(x = boxW * pos.x - 16.dp, y = boxH * pos.y - 16.dp)
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFD84315))
                        .border(2.dp, Color(0xFFFFD54F), CircleShape)
                        .clickable {
                            notches.remove(pos)
                            if (notches.isEmpty()) {
                                onFixed()
                            }
                        }
                ) {
                    Text("💥", fontSize = 14.sp)
                }
            }
        }
    }
}

// 3. Пайка и электроника: зажать кнопку нагрева и отпустить в зелёной зоне
@Composable
private fun WiringVoltageMiniGame(tool: OwnedToolState, toolRes: Int, onFixed: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    var voltage by remember { mutableFloatStateOf(0f) }
    var wasPressed by remember { mutableStateOf(false) }
    var statusMsg by remember { mutableStateOf("Зажмите «НАГРЕВ» и отпустите в зелёной зоне (62–82%)!") }

    val targetMin = 0.62f
    val targetMax = 0.82f

    LaunchedEffect(isPressed) {
        if (isPressed) {
            wasPressed = true
            while (isPressed) {
                delay(16L)
                voltage += 0.015f
                if (voltage > 1f) {
                    voltage = 0f
                    wasPressed = false
                    statusMsg = "🔥 Перегрев спирали! Попробуйте снова."
                    break
                }
            }
        } else if (wasPressed) {
            wasPressed = false
            if (voltage in targetMin..targetMax) {
                onFixed()
            } else {
                statusMsg = if (voltage < targetMin) "❄️ Недогрев (${(voltage * 100).roundToInt()}%)! Держите дольше."
                else "⚡ Перебор (${(voltage * 100).roundToInt()}%)! Отпускайте раньше."
                voltage = 0f
            }
        }
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        if (toolRes != 0) {
            Image(painter = painterResource(id = toolRes), contentDescription = null, modifier = Modifier.size(58.dp))
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(statusMsg, color = Color(0xFFFFD54F), fontSize = 11.sp, textAlign = TextAlign.Center)
        Spacer(modifier = Modifier.height(10.dp))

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
                    topLeft = Offset(w * targetMin, 0f),
                    size = Size(w * (targetMax - targetMin), h)
                )
                drawRect(
                    color = if (voltage in targetMin..targetMax) Color(0xFF69F0AE) else Color(0xFF00E5FF),
                    topLeft = Offset.Zero,
                    size = Size(w * voltage, h)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Button(
            onClick = {},
            interactionSource = interactionSource,
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0288D1)),
            modifier = Modifier.fillMaxWidth().height(42.dp)
        ) {
            Text("⚡ УДЕРЖИВАТЬ НАГРЕВ (${(voltage * 100).roundToInt()}%)", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
        }
    }
}

// 4. Сварка и трещины: быстрые тапы для накачки давления до 100%
@Composable
private fun CrackPressureMiniGame(tool: OwnedToolState, toolRes: Int, onFixed: () -> Unit) {
    var pressure by remember { mutableFloatStateOf(0.15f) }
    var done by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (!done) {
            delay(40L)
            pressure = (pressure - 0.011f).coerceAtLeast(0f)
        }
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        if (toolRes != 0) {
            Image(painter = painterResource(id = toolRes), contentDescription = null, modifier = Modifier.size(58.dp))
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Быстро нажимайте кнопку, чтобы пробить давление до 100%!",
            color = Color(0xFFFF8A80),
            fontSize = 11.sp,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(10.dp))

        LinearProgressIndicator(
            progress = pressure,
            color = Color(0xFFFF5252),
            trackColor = Color(0xFF26324D),
            modifier = Modifier.fillMaxWidth().height(16.dp).clip(RoundedCornerShape(8.dp))
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text("Давление: ${(pressure * 100).roundToInt()}%", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)

        Spacer(modifier = Modifier.height(10.dp))
        Button(
            onClick = {
                if (!done) {
                    pressure = (pressure + 0.16f).coerceIn(0f, 1f)
                    if (pressure >= 0.99f) {
                        done = true
                        onFixed()
                    }
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD50000)),
            modifier = Modifier.fillMaxWidth().height(42.dp)
        ) {
            Text("🔥 ${tool.spec.fixActionLabel.uppercase()}", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
        }
    }
}

// 5. Калибровка и оптика: навести резкость ползунком диоптрий
@Composable
private fun CalibFocusMiniGame(tool: OwnedToolState, toolRes: Int, onFixed: () -> Unit) {
    val targetFocus = remember { Random.nextFloat() * 0.6f + 0.2f }
    var sliderVal by remember { mutableFloatStateOf(if (targetFocus > 0.5f) 0.08f else 0.92f) }
    val diff = abs(sliderVal - targetFocus)
    val isInFocus = diff <= 0.06f

    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "Покрутите линзу ползунком, пока изображение не станет чётким!",
            color = Color(0xFFE040FB),
            fontSize = 11.sp,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(92.dp)
                .clip(CircleShape)
                .background(Color(0xFF1A253D))
                .border(2.dp, if (isInFocus) Color(0xFF69F0AE) else Color(0xFFE040FB), CircleShape)
        ) {
            if (toolRes != 0) {
                Image(
                    painter = painterResource(id = toolRes),
                    contentDescription = null,
                    modifier = Modifier
                        .size(64.dp)
                        .blur((diff * 24f).dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = if (isInFocus) "✨ Идеальный фокус пойман!" else "Резкость: ${((1f - diff).coerceIn(0f, 1f) * 100).roundToInt()}%",
            color = if (isInFocus) Color(0xFF69F0AE) else Color.LightGray,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp
        )

        Slider(
            value = sliderVal,
            onValueChange = { sliderVal = it },
            valueRange = 0f..1f
        )

        Button(
            onClick = onFixed,
            enabled = isInFocus,
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00C853)),
            modifier = Modifier.fillMaxWidth().height(40.dp)
        ) {
            Text("🔭 ЗАФИКСИРОВАТЬ ОПТИКУ", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
        }
    }
}
