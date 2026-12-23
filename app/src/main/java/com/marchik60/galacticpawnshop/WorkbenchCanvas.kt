package com.marchik60.galacticpawnshop

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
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
                    val x = ((px + sin((phase * 6.28f + idx).toDouble()).toFloat() * 0.02f + 1f) % 1f) * w
                    drawCircle(Color.White.copy(alpha = 0.45f), radius = rad, center = Offset(x, y))
                }
                LocationId.SEA -> {
                    val y = ((1f - ((py + phase + idx * 0.04f) % 1f))) * h
                    val x = px * w
                    drawCircle(Color(0xFF80DEEA).copy(alpha = 0.35f), radius = rad, center = Offset(x, y))
                }
                else -> {
                    val alpha = 0.15f + 0.35f * abs(sin((phase * 6.28f + idx).toDouble())).toFloat()
                    drawCircle(Color(0xFF80D8FF).copy(alpha = alpha), radius = rad * 0.8f, center = Offset(px * w, py * h))
                }
            }
        }
    }
}

/**
 * Единая цветовая палитра локаций для согласованности UI и мини-игр
 */
internal data class LocationThemePalette(
    val primary: Color,
    val secondary: Color,
    val bgTop: Color,
    val bgBottom: Color,
    val cardSurface: Color
)

internal fun getLocationPalette(locationId: LocationId): LocationThemePalette = when (locationId) {
    LocationId.SEA -> LocationThemePalette(
        primary = Color(0xFF00E5FF),
        secondary = Color(0xFF69F0AE),
        bgTop = Color(0xFF0A2E46),
        bgBottom = Color(0xFF030D18),
        cardSurface = Color(0xFF071D30)
    )
    LocationId.WINTER -> LocationThemePalette(
        primary = Color(0xFFFFD54F),
        secondary = Color(0xFF81D4FA),
        bgTop = Color(0xFF173558),
        bgBottom = Color(0xFF07101E),
        cardSurface = Color(0xFF0D2038)
    )
    else -> LocationThemePalette(
        primary = Color(0xFF00E5FF),
        secondary = Color(0xFFE040FB),
        bgTop = Color(0xFF172242),
        bgBottom = Color(0xFF060913),
        cardSurface = Color(0xFF0D1428)
    )
}

/**
 * Компактная карточка верстака на главном экране + запуск полноэкранной мини-игры
 */
@Composable
fun RealisticWorkbenchStage(
    item: RepairItemInstance,
    locationId: LocationId,
    activeTool: ToolSpec,
    toolBroken: Boolean,
    revisionKey: Int = 0,
    onProgressStep: (Float) -> Unit,
    onStageComplete: () -> Unit
) {
    val artRes = rememberDrawableRes(item.artifact.drawableName)
    val toolRes = rememberDrawableRes(activeTool.drawableName)
    val palette = remember(locationId) { getLocationPalette(locationId) }

    var isFullScreenOpen by remember(item.uid) { mutableStateOf(false) }
    var stageFired by remember(item.uid, item.activeDamage, revisionKey) { mutableStateOf(false) }

    val guardedComplete = {
        if (!stageFired && !item.isCompleted) {
            stageFired = true
            onStageComplete()
        }
    }

    // Авто-открытие полноэкранного режима при начале нового этапа, если игрок уже в процессе реставрации
    LaunchedEffect(item.isCompleted) {
        if (item.isCompleted) {
            delay(450L)
            isFullScreenOpen = false
        }
    }

    val pulseScale by rememberInfiniteTransition(label = "cta_pulse").animateFloat(
        initialValue = 1f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(tween(850, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "scale"
    )

    Card(
        colors = CardDefaults.cardColors(containerColor = palette.cardSurface.copy(alpha = 0.92f)),
        border = BorderStroke(
            width = 1.5.dp,
            brush = Brush.horizontalGradient(
                if (item.isCompleted) listOf(Color(0xFF69F0AE), Color(0xFF00E676))
                else listOf(palette.primary, palette.secondary)
            )
        ),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(215.dp)
            .clickable(enabled = !item.isCompleted && !toolBroken) {
                isFullScreenOpen = true
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Верхняя шапка артефакта
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.artifact.name.uppercase(),
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.sp,
                        letterSpacing = 0.5.sp,
                        maxLines = 1
                    )
                    Text(
                        text = when {
                            item.isCompleted -> "✨ Готов к продаже в лавке!"
                            toolBroken -> "⚠️ Инструмент сломан — почините ниже"
                            else -> "Этап: ${item.activeDamage.getLocalizedDamageTitle(locationId)}"
                        },
                        color = when {
                            item.isCompleted -> Color(0xFF69F0AE)
                            toolBroken -> Color(0xFFFF5252)
                            else -> palette.primary
                        },
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(1.dp, palette.primary.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "${item.conditionPercent}%",
                        color = if (item.isCompleted) Color(0xFF69F0AE) else palette.primary,
                        fontWeight = FontWeight.Black,
                        fontSize = 13.sp
                    )
                }
            }

            // Центральная витрина артефакта + Кнопка запуска в полный экран
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 6.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.radialGradient(
                            listOf(palette.primary.copy(alpha = 0.16f), Color.Black.copy(alpha = 0.35f))
                        )
                    )
                    .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(96.dp)) {
                    if (artRes != 0) {
                        Image(
                            painter = painterResource(id = artRes),
                            contentDescription = null,
                            modifier = Modifier.size(88.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.End
                ) {
                    if (item.isCompleted) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF00C853).copy(alpha = 0.22f))
                                .border(1.dp, Color(0xFF69F0AE), RoundedCornerShape(12.dp))
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "РЕСТАВРАЦИЯ ЗАВЕРШЕНА",
                                color = Color(0xFF69F0AE),
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 11.sp
                            )
                        }
                    } else {
                        Button(
                            onClick = { isFullScreenOpen = true },
                            enabled = !toolBroken,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.primary,
                                disabledContainerColor = Color(0xFF37474F)
                            ),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .scale(if (!toolBroken) pulseScale else 1f)
                        ) {
                            Text(
                                text = if (toolBroken) "НУЖЕН РЕМОНТ" else "▶ РАБОТАТЬ",
                                color = if (toolBroken) Color.LightGray else Color(0xFF04101C),
                                fontWeight = FontWeight.Black,
                                fontSize = 12.sp,
                                letterSpacing = 0.6.sp
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Открыть верстак на весь экран",
                            color = Color.White.copy(alpha = 0.65f),
                            fontSize = 9.sp
                        )
                    }
                }
            }

            // Общий прогресс состояния артефакта
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color.White.copy(alpha = 0.1f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(if (item.isCompleted) 1f else (item.conditionPercent / 100f).coerceIn(0f, 1f))
                        .background(
                            Brush.horizontalGradient(
                                if (item.isCompleted) listOf(Color(0xFF00E676), Color(0xFF69F0AE))
                                else listOf(palette.primary, palette.secondary)
                            )
                        )
                )
            }
        }
    }

    // ПОЛНОЭКРАННЫЙ РЕЖИМ МИНИ-ИГР РЕСТАВРАЦИИ
    if (isFullScreenOpen && !item.isCompleted) {
        Dialog(
            onDismissRequest = { isFullScreenOpen = false },
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false
            )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(listOf(palette.bgTop, palette.bgBottom))
                    )
                    .systemBarsPadding()
                    .padding(14.dp)
            ) {
                key(item.uid, item.activeDamage, item.isCompleted, revisionKey) {
                    when (locationId) {
                        LocationId.SEA -> SeaArtifactMiniGame(
                            item = item,
                            activeTool = activeTool,
                            toolBroken = toolBroken,
                            artRes = artRes,
                            toolRes = toolRes,
                            onCloseFullScreen = { isFullScreenOpen = false },
                            onProgressStep = onProgressStep,
                            onStageComplete = guardedComplete
                        )
                        LocationId.WINTER -> WinterArtifactMiniGame(
                            item = item,
                            activeTool = activeTool,
                            toolBroken = toolBroken,
                            artRes = artRes,
                            toolRes = toolRes,
                            onCloseFullScreen = { isFullScreenOpen = false },
                            onProgressStep = onProgressStep,
                            onStageComplete = guardedComplete
                        )
                        else -> SpaceArtifactMiniGame(
                            item = item,
                            activeTool = activeTool,
                            toolBroken = toolBroken,
                            artRes = artRes,
                            toolRes = toolRes,
                            onCloseFullScreen = { isFullScreenOpen = false },
                            onProgressStep = onProgressStep,
                            onStageComplete = guardedComplete
                        )
                    }
                }
            }
        }
    }
}

/**
 * Компактное современное модальное окно починки инструмента (НЕ в полный экран, в едином Glass-стиле)
 */
@Composable
fun ToolRepairMiniGameModal(
    tool: OwnedToolState,
    onFixed: () -> Unit,
    onDiscardTool: () -> Unit,
    onClose: () -> Unit
) {
    val toolRes = rememberDrawableRes(tool.spec.drawableName)
    val haptic = LocalHapticFeedback.current

    val onFixedWithHaptic = {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        onFixed()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF040812).copy(alpha = 0.84f)),
        contentAlignment = Alignment.Center
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0E172A)),
            border = BorderStroke(
                1.5.dp,
                Brush.linearGradient(listOf(Color(0xFF00E5FF), Color(0xFFE040FB)))
            ),
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier
                .fillMaxWidth(0.90f)
                .wrapContentHeight()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "СЕРВИСНЫЙ МОДУЛЬ",
                            color = Color(0xFF00E5FF),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = tool.spec.name,
                            color = Color.White,
                            fontWeight = FontWeight.Black,
                            fontSize = 16.sp
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFFFF5252).copy(alpha = 0.18f))
                            .border(1.dp, Color(0xFFFF5252).copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = tool.spec.damageType.categoryTitle,
                            color = Color(0xFFFF8A80),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                when (tool.spec.damageType) {
                    DamageType.DUST -> DustWashMiniGame(toolRes = toolRes, onFixed = onFixedWithHaptic)
                    DamageType.RUST -> RustSharpenMiniGame(toolRes = toolRes, onFixed = onFixedWithHaptic)
                    DamageType.WIRING -> WiringVoltageMiniGame(toolRes = toolRes, onFixed = onFixedWithHaptic)
                    DamageType.CRACK -> CrackPressureMiniGame(tool = tool, toolRes = toolRes, onFixed = onFixedWithHaptic)
                    DamageType.CALIB -> CalibFocusMiniGame(toolRes = toolRes, onFixed = onFixedWithHaptic)
                }

                Spacer(modifier = Modifier.height(14.dp))

                Button(
                    onClick = onFixedWithHaptic,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFB300)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                ) {
                    Text(
                        text = "⚡ МГНОВЕННЫЙ РЕМОНТ (РЕКЛАМА)",
                        color = Color(0xFF0A0E17),
                        fontWeight = FontWeight.Black,
                        fontSize = 12.sp,
                        letterSpacing = 0.4.sp
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = onDiscardTool,
                        border = BorderStroke(1.dp, Color(0xFFFF5252).copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Утилизировать", color = Color(0xFFFF5252), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onClose,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Свернуть", color = Color.LightGray, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun DustWashMiniGame(toolRes: Int, onFixed: () -> Unit) {
    var cleanProgress by remember { mutableFloatStateOf(0f) }
    var completed by remember { mutableStateOf(false) }
    var swipePos by remember { mutableStateOf<Offset?>(null) }
    val haptic = LocalHapticFeedback.current

    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "Отполируйте корпус быстрыми движениями пальца",
            color = Color(0xFF80DEEA),
            fontSize = 11.sp,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(10.dp))

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(132.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF142038))
                .border(1.dp, Color(0xFF00E5FF).copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragEnd = { swipePos = null },
                        onDragCancel = { swipePos = null }
                    ) { change, dragAmount ->
                        change.consume()
                        swipePos = change.position
                        if (!completed) {
                            val prevStep = (cleanProgress * 10).toInt()
                            cleanProgress = (cleanProgress + dragAmount.getDistance() / 2400f).coerceIn(0f, 1f)
                            if ((cleanProgress * 10).toInt() > prevStep) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            if (cleanProgress >= 1f) {
                                completed = true
                                onFixed()
                            }
                        }
                    }
                }
        ) {
            if (toolRes != 0) {
                Image(painter = painterResource(id = toolRes), contentDescription = null, modifier = Modifier.size(88.dp))
            }
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(Color(0xFF607D8B).copy(alpha = (1f - cleanProgress) * 0.68f))
                swipePos?.let { p ->
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(Color(0xFF00E5FF).copy(alpha = 0.6f), Color.Transparent),
                            center = p,
                            radius = 65f
                        ),
                        radius = 65f,
                        center = p
                    )
                }
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.Black.copy(alpha = 0.65f))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = "${(cleanProgress * 100).roundToInt()}%",
                    color = Color(0xFF00E5FF),
                    fontWeight = FontWeight.Black,
                    fontSize = 12.sp
                )
            }
        }
    }
}

@Composable
private fun RustSharpenMiniGame(toolRes: Int, onFixed: () -> Unit) {
    val notches = remember {
        mutableStateListOf(
            Offset(0.22f, 0.28f),
            Offset(0.76f, 0.26f),
            Offset(0.50f, 0.50f),
            Offset(0.25f, 0.74f),
            Offset(0.75f, 0.72f)
        )
    }
    val haptic = LocalHapticFeedback.current

    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "Сбейте очаги коррозии (${5 - notches.size}/5)",
            color = Color(0xFFFFAB40),
            fontSize = 11.sp,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(10.dp))

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(136.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF142038))
                .border(1.dp, Color(0xFFFF9100).copy(alpha = 0.5f), RoundedCornerShape(16.dp))
        ) {
            val boxW = maxWidth
            val boxH = maxHeight

            if (toolRes != 0) {
                Image(
                    painter = painterResource(id = toolRes),
                    contentDescription = null,
                    modifier = Modifier.size(90.dp).align(Alignment.Center)
                )
            }

            notches.forEach { pos ->
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .offset(x = boxW * pos.x - 18.dp, y = boxH * pos.y - 18.dp)
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(listOf(Color(0xFFFF6D00), Color(0xFFBF360C)))
                        )
                        .border(2.dp, Color(0xFFFFD54F), CircleShape)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            notches.remove(pos)
                            if (notches.isEmpty()) onFixed()
                        }
                ) {
                    Text("⚡", fontSize = 14.sp)
                }
            }
        }
    }
}

@Composable
private fun WiringVoltageMiniGame(toolRes: Int, onFixed: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    var voltage by remember { mutableFloatStateOf(0f) }
    var wasPressed by remember { mutableStateOf(false) }
    var statusMsg by remember { mutableStateOf("Удерживайте импульс и отпустите в зелёной зоне") }
    val haptic = LocalHapticFeedback.current

    val targetMin = 0.62f
    val targetMax = 0.82f

    LaunchedEffect(isPressed) {
        if (isPressed) {
            wasPressed = true
            while (isPressed) {
                delay(16L)
                voltage += 0.015f
                if (voltage in targetMin..targetMax) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                if (voltage > 1f) {
                    voltage = 0f
                    wasPressed = false
                    statusMsg = "Перегрузка контура! Попробуйте снова"
                    break
                }
            }
        } else if (wasPressed) {
            wasPressed = false
            if (voltage in targetMin..targetMax) {
                onFixed()
            } else {
                statusMsg = if (voltage < targetMin) "Недостаточно заряда (${(voltage * 100).roundToInt()}%)"
                else "Превышен порог (${(voltage * 100).roundToInt()}%)"
                voltage = 0f
            }
        }
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        if (toolRes != 0) {
            Image(painter = painterResource(id = toolRes), contentDescription = null, modifier = Modifier.size(62.dp))
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(statusMsg, color = Color(0xFFFFD54F), fontSize = 11.sp, textAlign = TextAlign.Center)
        Spacer(modifier = Modifier.height(10.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(30.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF1B2842))
                .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(10.dp))
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                drawRect(
                    color = Color(0xFF00E676).copy(alpha = 0.35f),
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
            colors = ButtonDefaults.buttonColors(
                containerColor = if (voltage in targetMin..targetMax) Color(0xFF00C853) else Color(0xFF0288D1)
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
        ) {
            Text(
                text = "⚡ ЗАРЯД КОНДЕНСАТОРА (${(voltage * 100).roundToInt()}%)",
                fontWeight = FontWeight.Black,
                fontSize = 12.sp
            )
        }
    }
}

@Composable
private fun CrackPressureMiniGame(tool: OwnedToolState, toolRes: Int, onFixed: () -> Unit) {
    var pressure by remember { mutableFloatStateOf(0.18f) }
    var done by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current

    LaunchedEffect(Unit) {
        while (!done) {
            delay(40L)
            pressure = (pressure - 0.011f).coerceAtLeast(0f)
        }
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        if (toolRes != 0) {
            Image(painter = painterResource(id = toolRes), contentDescription = null, modifier = Modifier.size(62.dp))
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Нагнетайте давление серией быстрых нажатий!",
            color = Color(0xFFFF8A80),
            fontSize = 11.sp,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(10.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(18.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(Color(0xFF1B2842))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(pressure)
                    .background(Brush.horizontalGradient(listOf(Color(0xFFFF5252), Color(0xFFFFD54F))))
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text("${(pressure * 100).roundToInt()}%", color = Color.White, fontWeight = FontWeight.Black, fontSize = 12.sp)

        Spacer(modifier = Modifier.height(10.dp))
        Button(
            onClick = {
                if (!done) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    pressure = (pressure + 0.16f).coerceIn(0f, 1f)
                    if (pressure >= 0.99f) {
                        done = true
                        onFixed()
                    }
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD50000)),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
        ) {
            Text("🔥 ${tool.spec.fixActionLabel.uppercase()}", fontWeight = FontWeight.Black, fontSize = 13.sp)
        }
    }
}

@Composable
private fun CalibFocusMiniGame(toolRes: Int, onFixed: () -> Unit) {
    val targetFocus = remember { Random.nextFloat() * 0.6f + 0.2f }
    var sliderVal by remember { mutableFloatStateOf(if (targetFocus > 0.5f) 0.08f else 0.92f) }
    val diff = abs(sliderVal - targetFocus)
    val isInFocus = diff <= 0.06f
    val haptic = LocalHapticFeedback.current

    LaunchedEffect(isInFocus) {
        if (isInFocus) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "Сведите фокус линзы до идеальной чёткости",
            color = Color(0xFFE040FB),
            fontSize = 11.sp,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(96.dp)
                .clip(CircleShape)
                .background(Color(0xFF142038))
                .border(2.dp, if (isInFocus) Color(0xFF69F0AE) else Color(0xFFE040FB), CircleShape)
        ) {
            if (toolRes != 0) {
                Image(
                    painter = painterResource(id = toolRes),
                    contentDescription = null,
                    modifier = Modifier
                        .size(66.dp)
                        .blur((diff * 24f).dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = if (isInFocus) "✨ ФОКУС ПОЙМАН" else "Резкость: ${((1f - diff).coerceIn(0f, 1f) * 100).roundToInt()}%",
            color = if (isInFocus) Color(0xFF69F0AE) else Color.LightGray,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 11.sp
        )

        Slider(
            value = sliderVal,
            onValueChange = { sliderVal = it },
            valueRange = 0f..1f,
            colors = SliderDefaults.colors(
                thumbColor = if (isInFocus) Color(0xFF69F0AE) else Color(0xFFE040FB),
                activeTrackColor = if (isInFocus) Color(0xFF69F0AE) else Color(0xFFE040FB)
            )
        )

        Button(
            onClick = onFixed,
            enabled = isInFocus,
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00C853)),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
        ) {
            Text("🔭 ЗАФИКСИРОВАТЬ ОПТИКУ", fontWeight = FontWeight.Black, fontSize = 12.sp)
        }
    }
}
