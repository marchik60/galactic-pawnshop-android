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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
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

private data class BenchSpark(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val radius: Float,
    val color: Color,
    val life: Float = 1f
)

@Composable
private fun ServiceTaskBanner(
    icon: String,
    accent: Color,
    text: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(accent.copy(alpha = 0.14f))
            .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(accent.copy(alpha = 0.24f))
        ) {
            Text(text = icon, fontSize = 15.sp)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "ЗАДАЧА РЕМОНТА:",
                color = accent,
                fontSize = 9.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.6.sp
            )
            Text(
                text = text,
                color = Color.White,
                fontSize = 13.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun AmbientLocationOverlay(
    locationId: LocationId,
    isAnimatedBg: Boolean
) {
    val inf = rememberInfiniteTransition(label = "ambient_fx")
    val phase by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(5200, easing = LinearEasing)),
        label = "phase"
    )
    val glowAlpha by inf.animateFloat(
        initialValue = 0.08f,
        targetValue = 0.22f,
        animationSpec = infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "glow"
    )
    val sweepX by inf.animateFloat(
        initialValue = 0.2f,
        targetValue = 0.8f,
        animationSpec = infiniteRepeatable(tween(6400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "sweep"
    )

    val particles = remember(locationId) {
        List(42) {
            Triple(Random.nextFloat(), Random.nextFloat(), Random.nextFloat() * 3.8f + 1.4f)
        }
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        val rayColor = when (locationId) {
            LocationId.SEA -> Color(0xFF00E5FF)
            LocationId.WINTER -> Color(0xFF81D4FA)
            else -> Color(0xFF7C4DFF)
        }
        val secondaryRay = when (locationId) {
            LocationId.SEA -> Color(0xFF69F0AE)
            LocationId.WINTER -> Color(0xFFFFD54F)
            else -> Color(0xFF00E5FF)
        }

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    rayColor.copy(alpha = if (isAnimatedBg) glowAlpha else glowAlpha * 0.65f),
                    secondaryRay.copy(alpha = glowAlpha * 0.35f),
                    Color.Transparent
                ),
                center = Offset(w * sweepX, h * 0.18f),
                radius = w * 0.75f
            ),
            radius = w * 0.75f,
            center = Offset(w * sweepX, h * 0.18f)
        )

        particles.forEachIndexed { idx, (px, py, rad) ->
            when (locationId) {
                LocationId.WINTER -> {
                    val speedMul = 0.8f + (idx % 4) * 0.22f
                    val y = ((py + phase * speedMul + idx * 0.03f) % 1f) * h
                    val x = ((px + sin((phase * 6.28f + idx).toDouble()).toFloat() * 0.03f + 1f) % 1f) * w
                    drawCircle(Color(0xFFE1F5FE).copy(alpha = 0.22f), radius = rad * 2.2f, center = Offset(x, y))
                    drawCircle(Color.White.copy(alpha = 0.62f), radius = rad, center = Offset(x, y))
                }
                LocationId.SEA -> {
                    val speedMul = 0.75f + (idx % 3) * 0.28f
                    val y = ((1f - ((py + phase * speedMul + idx * 0.04f) % 1f))) * h
                    val x = ((px + cos((phase * 6.28f + idx).toDouble()).toFloat() * 0.022f + 1f) % 1f) * w
                    drawCircle(Color(0xFF00E5FF).copy(alpha = 0.18f), radius = rad * 2.3f, center = Offset(x, y))
                    drawCircle(Color(0xFF80DEEA).copy(alpha = 0.52f), radius = rad, center = Offset(x, y))
                    if (idx % 3 == 0) {
                        drawCircle(Color.White.copy(alpha = 0.65f), radius = rad * 0.35f, center = Offset(x - rad * 0.3f, y - rad * 0.3f))
                    }
                }
                else -> {
                    val twinkle = abs(sin((phase * 6.28f + idx * 0.7f).toDouble())).toFloat()
                    val alpha = 0.14f + 0.55f * twinkle
                    val starColor = if (idx % 4 == 0) Color(0xFFFFD54F) else Color(0xFF80D8FF)
                    drawCircle(starColor.copy(alpha = alpha * 0.35f), radius = rad * 2.4f, center = Offset(px * w, py * h))
                    drawCircle(starColor.copy(alpha = alpha), radius = rad * 0.85f, center = Offset(px * w, py * h))
                }
            }
        }
    }
}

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

@Composable
fun RealisticWorkbenchStage(
    item: RepairItemInstance,
    locationId: LocationId,
    activeTool: ToolSpec,
    toolBroken: Boolean,
    availableTools: List<Pair<ToolSpec, OwnedToolState?>> = emptyList(),
    selectedToolId: String = activeTool.id,
    onSelectTool: (String) -> Unit = {},
    onRepairCurrentTool: (() -> Unit)? = null,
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

    LaunchedEffect(item.isCompleted) {
        if (item.isCompleted) {
            delay(450L)
            isFullScreenOpen = false
        }
    }

    val inf = rememberInfiniteTransition(label = "bench_vfx")
    val pulseScale by inf.animateFloat(
        initialValue = 1f,
        targetValue = 1.045f,
        animationSpec = infiniteRepeatable(tween(850, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "scale"
    )
    val holoAngle by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing)),
        label = "holo"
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

            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 6.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.radialGradient(
                            listOf(palette.primary.copy(alpha = 0.22f), Color.Black.copy(alpha = 0.38f))
                        )
                    )
                    .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(98.dp)) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        rotate(holoAngle) {
                            drawCircle(
                                color = (if (item.isCompleted) Color(0xFF69F0AE) else palette.primary).copy(alpha = 0.45f),
                                radius = size.minDimension * 0.46f,
                                style = Stroke(
                                    width = 3f,
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 12f), 0f)
                                )
                            )
                        }
                    }
                    if (artRes != 0) {
                        Image(
                            painter = painterResource(id = artRes),
                            contentDescription = null,
                            modifier = Modifier.size(84.dp)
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
                            availableTools = availableTools,
                            selectedToolId = selectedToolId,
                            onSelectTool = onSelectTool,
                            onRepairCurrentTool = onRepairCurrentTool,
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
                            availableTools = availableTools,
                            selectedToolId = selectedToolId,
                            onSelectTool = onSelectTool,
                            onRepairCurrentTool = onRepairCurrentTool,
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
                            availableTools = availableTools,
                            selectedToolId = selectedToolId,
                            onSelectTool = onSelectTool,
                            onRepairCurrentTool = onRepairCurrentTool,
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
 * Модальное окно починки инструмента (8 категорий: 5 базовых + 3 новых для Космоса и Глубин)
 */
@Composable
fun ToolRepairMiniGameModal(
    tool: OwnedToolState,
    locationId: LocationId = LocationId.SPACE,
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
            .background(Color(0xFF040812).copy(alpha = 0.86f)),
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
                .fillMaxWidth(0.92f)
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
                    Column(modifier = Modifier.weight(1f)) {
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

                Spacer(modifier = Modifier.height(12.dp))

                when (tool.spec.damageType) {
                    DamageType.DUST -> DustWashMiniGame(toolRes = toolRes, onFixed = onFixedWithHaptic)
                    DamageType.RUST -> RustSharpenMiniGame(toolRes = toolRes, onFixed = onFixedWithHaptic)
                    DamageType.WIRING -> WiringVoltageMiniGame(toolRes = toolRes, onFixed = onFixedWithHaptic)
                    DamageType.CRACK -> CrackPressureMiniGame(tool = tool, toolRes = toolRes, onFixed = onFixedWithHaptic)
                    DamageType.CALIB -> CalibFocusMiniGame(toolRes = toolRes, onFixed = onFixedWithHaptic)
                    DamageType.THERMAL -> ThermalValveMiniGame(toolRes = toolRes, locationId = locationId, onFixed = onFixedWithHaptic)
                    DamageType.MAGNETIC -> MagneticPolarityMiniGame(toolRes = toolRes, locationId = locationId, onFixed = onFixedWithHaptic)
                    DamageType.ULTRASONIC -> UltrasonicWaveMiniGame(toolRes = toolRes, locationId = locationId, onFixed = onFixedWithHaptic)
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
    val sparks = remember { mutableStateListOf<BenchSpark>() }
    val haptic = LocalHapticFeedback.current

    LaunchedEffect(completed) {
        while (!completed) {
            delay(16L)
            for (i in sparks.indices.reversed()) {
                val p = sparks[i]
                if (p.life <= 0.05f) sparks.removeAt(i)
                else sparks[i] = p.copy(x = p.x + p.vx, y = p.y + p.vy, life = p.life - 0.06f)
            }
        }
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        ServiceTaskBanner(
            icon = "✨",
            accent = Color(0xFF00E5FF),
            text = "Водите пальцем по полю ниже, чтобы отполировать корпус до 100%"
        )
        Spacer(modifier = Modifier.height(10.dp))

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(142.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF142038))
                .border(1.5.dp, Color(0xFF00E5FF).copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                .pointerInput(completed) {
                    detectDragGestures(
                        onDragEnd = { swipePos = null },
                        onDragCancel = { swipePos = null }
                    ) { change, dragAmount ->
                        change.consume()
                        val pos = change.position
                        swipePos = pos
                        if (!completed) {
                            repeat(2) {
                                val ang = Random.nextFloat() * 6.28f
                                val spd = 2f + Random.nextFloat() * 5f
                                sparks.add(BenchSpark(pos.x, pos.y, cos(ang) * spd, sin(ang) * spd, 4.5f, Color(0xFF00E5FF)))
                            }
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
                Image(painter = painterResource(id = toolRes), contentDescription = null, modifier = Modifier.size(90.dp))
            }
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(Color(0xFF607D8B).copy(alpha = (1f - cleanProgress) * 0.68f))
                sparks.forEach { p ->
                    drawCircle(p.color.copy(alpha = p.life), radius = p.radius * p.life, center = Offset(p.x, p.y))
                }
                swipePos?.let { p ->
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(Color(0xFF00E5FF).copy(alpha = 0.72f), Color.Transparent),
                            center = p,
                            radius = 72f
                        ),
                        radius = 72f,
                        center = p
                    )
                    drawCircle(Color.White, radius = 10f, center = p)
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
    val sparks = remember { mutableStateListOf<BenchSpark>() }
    var canvasPxSize by remember { mutableStateOf(IntSize(600, 300)) }
    val haptic = LocalHapticFeedback.current

    LaunchedEffect(notches.size) {
        while (notches.isNotEmpty() || sparks.isNotEmpty()) {
            delay(16L)
            for (i in sparks.indices.reversed()) {
                val p = sparks[i]
                if (p.life <= 0.05f) sparks.removeAt(i)
                else sparks[i] = p.copy(x = p.x + p.vx, y = p.y + p.vy + 0.25f, life = p.life - 0.055f)
            }
        }
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        ServiceTaskBanner(
            icon = "⚡",
            accent = Color(0xFFFFAB40),
            text = "Нажимайте на оранжевые очаги ржавчины (${5 - notches.size}/5)"
        )
        Spacer(modifier = Modifier.height(10.dp))

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(142.dp)
                .onSizeChanged { canvasPxSize = it }
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF142038))
                .border(1.5.dp, Color(0xFFFF9100).copy(alpha = 0.55f), RoundedCornerShape(16.dp))
        ) {
            val boxW = maxWidth
            val boxH = maxHeight

            if (toolRes != 0) {
                Image(
                    painter = painterResource(id = toolRes),
                    contentDescription = null,
                    modifier = Modifier.size(92.dp).align(Alignment.Center)
                )
            }

            Canvas(modifier = Modifier.fillMaxSize()) {
                sparks.forEach { p ->
                    drawCircle(p.color.copy(alpha = p.life), radius = p.radius * p.life, center = Offset(p.x, p.y))
                }
            }

            notches.forEach { pos ->
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .offset(x = boxW * pos.x - 19.dp, y = boxH * pos.y - 19.dp)
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(listOf(Color(0xFFFF6D00), Color(0xFFBF360C)))
                        )
                        .border(2.dp, Color(0xFFFFD54F), CircleShape)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            repeat(14) {
                                val ang = Random.nextFloat() * 6.28f
                                val spd = 3f + Random.nextFloat() * 7f
                                sparks.add(
                                    BenchSpark(
                                        x = pos.x * canvasPxSize.width,
                                        y = pos.y * canvasPxSize.height,
                                        vx = cos(ang) * spd,
                                        vy = sin(ang) * spd,
                                        radius = 5.5f,
                                        color = if (it % 2 == 0) Color(0xFFFFD54F) else Color(0xFFFF6D00)
                                    )
                                )
                            }
                            notches.remove(pos)
                            if (notches.isEmpty()) onFixed()
                        }
                ) {
                    Text("⚡", fontSize = 15.sp)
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
    var enteredZoneHaptic by remember { mutableStateOf(false) }
    var statusMsg by remember { mutableStateOf("Зажмите кнопку заряда и отпустите в зелёной зоне") }
    val haptic = LocalHapticFeedback.current

    val targetMin = 0.62f
    val targetMax = 0.82f

    LaunchedEffect(isPressed) {
        if (isPressed) {
            wasPressed = true
            enteredZoneHaptic = false
            while (isPressed) {
                delay(16L)
                voltage += 0.015f
                if (voltage in targetMin..targetMax && !enteredZoneHaptic) {
                    enteredZoneHaptic = true
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                if (voltage > 1f) {
                    voltage = 0f
                    wasPressed = false
                    statusMsg = "Перегрузка! Отпускайте раньше, в зелёной зоне"
                    break
                }
            }
        } else if (wasPressed) {
            wasPressed = false
            if (voltage in targetMin..targetMax) {
                onFixed()
            } else {
                statusMsg = if (voltage < targetMin) "Недобор (${(voltage * 100).roundToInt()}%) — держите дольше"
                else "Перебор (${(voltage * 100).roundToInt()}%) — отпускайте раньше"
                voltage = 0f
            }
        }
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        ServiceTaskBanner(
            icon = "🔋",
            accent = Color(0xFFFFD54F),
            text = statusMsg
        )
        Spacer(modifier = Modifier.height(10.dp))

        if (toolRes != 0) {
            Image(painter = painterResource(id = toolRes), contentDescription = null, modifier = Modifier.size(62.dp))
            Spacer(modifier = Modifier.height(8.dp))
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(32.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF1B2842))
                .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(10.dp))
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                drawRect(
                    color = Color(0xFF00E676).copy(alpha = 0.38f),
                    topLeft = Offset(w * targetMin, 0f),
                    size = Size(w * (targetMax - targetMin), h)
                )
                drawRect(
                    brush = Brush.horizontalGradient(
                        if (voltage in targetMin..targetMax) listOf(Color(0xFF00E676), Color(0xFF69F0AE), Color.White)
                        else listOf(Color(0xFF0091EA), Color(0xFF00E5FF))
                    ),
                    topLeft = Offset.Zero,
                    size = Size(w * voltage, h)
                )
                if (voltage > 0.05f) {
                    val tipX = w * voltage
                    drawCircle(Color.White, radius = h * 0.42f, center = Offset(tipX, h * 0.5f))
                }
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
                .height(46.dp)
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
    val sparks = remember { mutableStateListOf<BenchSpark>() }
    val haptic = LocalHapticFeedback.current

    LaunchedEffect(done) {
        while (!done) {
            delay(32L)
            pressure = (pressure - 0.009f).coerceAtLeast(0f)
            for (i in sparks.indices.reversed()) {
                val p = sparks[i]
                if (p.life <= 0.05f) sparks.removeAt(i)
                else sparks[i] = p.copy(x = p.x + p.vx, y = p.y + p.vy, life = p.life - 0.07f)
            }
        }
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        ServiceTaskBanner(
            icon = "🔥",
            accent = Color(0xFFFF5252),
            text = "Быстро нажимайте на красную кнопку, чтобы заполнить шкалу до 100%"
        )
        Spacer(modifier = Modifier.height(10.dp))

        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(68.dp)) {
            if (toolRes != 0) {
                Image(painter = painterResource(id = toolRes), contentDescription = null, modifier = Modifier.size(58.dp))
            }
            Canvas(modifier = Modifier.fillMaxSize()) {
                sparks.forEach { p ->
                    drawCircle(p.color.copy(alpha = p.life), radius = p.radius, center = Offset(p.x, p.y))
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(20.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF1B2842))
                .border(1.dp, Color(0xFFFF5252).copy(alpha = 0.4f), RoundedCornerShape(10.dp))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(pressure)
                    .background(Brush.horizontalGradient(listOf(Color(0xFFFF5252), Color(0xFFFFD54F), Color.White)))
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text("${(pressure * 100).roundToInt()}%", color = Color.White, fontWeight = FontWeight.Black, fontSize = 12.sp)

        Spacer(modifier = Modifier.height(10.dp))
        Button(
            onClick = {
                if (!done) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    repeat(8) {
                        val ang = Random.nextFloat() * 6.28f
                        val spd = 2.5f + Random.nextFloat() * 5f
                        sparks.add(BenchSpark(95f, 95f, cos(ang) * spd, sin(ang) * spd, 4.5f, Color(0xFFFFAB40)))
                    }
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
                .height(46.dp)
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
        ServiceTaskBanner(
            icon = "🔭",
            accent = Color(0xFFE040FB),
            text = "Двигайте ползунок, чтобы иконка стала чёткой, и нажмите кнопку"
        )
        Spacer(modifier = Modifier.height(10.dp))

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(102.dp)
                .clip(CircleShape)
                .background(Color(0xFF142038))
                .border(2.dp, if (isInFocus) Color(0xFF69F0AE) else Color(0xFFE040FB), CircleShape)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val ringColor = if (isInFocus) Color(0xFF69F0AE) else Color(0xFFE040FB)
                drawCircle(
                    color = ringColor.copy(alpha = 0.25f),
                    radius = size.minDimension * 0.44f,
                    style = Stroke(width = 6f)
                )
                drawLine(ringColor.copy(alpha = 0.45f), Offset(center.x, 8f), Offset(center.x, 24f), strokeWidth = 3f)
                drawLine(ringColor.copy(alpha = 0.45f), Offset(center.x, size.height - 24f), Offset(center.x, size.height - 8f), strokeWidth = 3f)
                drawLine(ringColor.copy(alpha = 0.45f), Offset(8f, center.y), Offset(24f, center.y), strokeWidth = 3f)
                drawLine(ringColor.copy(alpha = 0.45f), Offset(size.width - 24f, center.y), Offset(size.width - 8f, center.y), strokeWidth = 3f)
            }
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
                .height(44.dp)
        ) {
            Text("🔭 ЗАФИКСИРОВАТЬ ОПТИКУ", fontWeight = FontWeight.Black, fontSize = 12.sp)
        }
    }
}

/**
 * Новая мини-игра починки 1 (Космос / Глубины): Сброс перегрева / давления пара
 */
@Composable
private fun ThermalValveMiniGame(
    toolRes: Int,
    locationId: LocationId,
    onFixed: () -> Unit
) {
    val isSea = locationId == LocationId.SEA
    var temp by remember { mutableFloatStateOf(0.84f) }
    var holdProgress by remember { mutableFloatStateOf(0f) }
    var completed by remember { mutableStateOf(false) }
    val inZone = temp in 0.40f..0.65f
    val haptic = LocalHapticFeedback.current

    LaunchedEffect(completed) {
        while (!completed) {
            delay(32L)
            temp = (temp + 0.0085f).coerceIn(0f, 1f)
            if (temp in 0.40f..0.65f) {
                holdProgress = (holdProgress + 0.015f).coerceAtMost(1f)
                if (holdProgress >= 1f) {
                    completed = true
                    onFixed()
                }
            }
        }
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        ServiceTaskBanner(
            icon = if (isSea) "♨️" else "❄️",
            accent = if (isSea) Color(0xFFFF8A65) else Color(0xFF40C4FF),
            text = if (isSea)
                "Стравливайте пар кнопкой, удерживая давление в зелёной зоне (${(holdProgress * 100).roundToInt()}%)"
            else
                "Подавайте хладагент кнопкой, удерживая нагрев в зелёной зоне (${(holdProgress * 100).roundToInt()}%)"
        )
        Spacer(modifier = Modifier.height(10.dp))

        if (toolRes != 0) {
            Image(painter = painterResource(id = toolRes), contentDescription = null, modifier = Modifier.size(62.dp))
            Spacer(modifier = Modifier.height(8.dp))
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(30.dp)
                .clip(RoundedCornerShape(10.dp))
        ) {
            drawRect(Color(0xFF1B2842))
            drawRect(
                color = Color(0xFF00E676).copy(alpha = 0.36f),
                topLeft = Offset(size.width * 0.40f, 0f),
                size = Size(size.width * 0.25f, size.height)
            )
            val barColor = when {
                temp > 0.65f -> Color(0xFFFF5252)
                temp < 0.40f -> Color(0xFF40C4FF)
                else -> Color(0xFF00E676)
            }
            drawRect(color = barColor, topLeft = Offset.Zero, size = Size(size.width * temp, size.height))
        }

        Spacer(modifier = Modifier.height(12.dp))
        Button(
            onClick = {
                if (!completed) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    temp = (temp - 0.14f).coerceAtLeast(0.05f)
                }
            },
            colors = ButtonDefaults.buttonColors(
                containerColor = if (inZone) Color(0xFF00C853) else Color(0xFF0288D1)
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().height(46.dp)
        ) {
            Text(
                text = if (isSea) "💨 СТРАВИТЬ ПАР ИЗ КЛАПАНА" else "❄️ ВПРЫСК ЖИДКОГО АЗОТА",
                fontWeight = FontWeight.Black,
                fontSize = 12.sp
            )
        }
    }
}

/**
 * Новая мини-игра починки 2 (Космос / Глубины): Синхронизация магнитных полюсов N/S
 */
@Composable
private fun MagneticPolarityMiniGame(
    toolRes: Int,
    locationId: LocationId,
    onFixed: () -> Unit
) {
    val isSea = locationId == LocationId.SEA
    val states = remember { mutableStateListOf(true, false, true, false) }
    var completed by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current

    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        ServiceTaskBanner(
            icon = "🧲",
            accent = if (isSea) Color(0xFF18FFFF) else Color(0xFF7C4DFF),
            text = "Переведите все 4 катушки в зелёный режим «N» (нажатие меняет катушку и соседнюю)"
        )
        Spacer(modifier = Modifier.height(10.dp))

        if (toolRes != 0) {
            Image(painter = painterResource(id = toolRes), contentDescription = null, modifier = Modifier.size(62.dp))
            Spacer(modifier = Modifier.height(10.dp))
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            states.forEachIndexed { idx, isNorth ->
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(64.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isNorth) Color(0xFF00BFA5).copy(alpha = 0.25f) else Color(0xFFD500F9).copy(alpha = 0.22f))
                        .border(2.dp, if (isNorth) Color(0xFF69F0AE) else Color(0xFFE040FB), RoundedCornerShape(14.dp))
                        .clickable(enabled = !completed) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            states[idx] = !states[idx]
                            if (idx + 1 < states.size) states[idx + 1] = !states[idx + 1]
                            if (states.all { it }) {
                                completed = true
                                onFixed()
                            }
                        }
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (isNorth) "N" else "S",
                            color = if (isNorth) Color(0xFF69F0AE) else Color(0xFFFF80AB),
                            fontWeight = FontWeight.Black,
                            fontSize = 20.sp
                        )
                        Text(
                            text = if (isNorth) "НОРМА" else "СБОЙ",
                            color = Color.White.copy(alpha = 0.75f),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

/**
 * Новая мини-игра починки 3 (Космос / Глубины): Настройка акустической синусоиды
 */
@Composable
private fun UltrasonicWaveMiniGame(
    toolRes: Int,
    locationId: LocationId,
    onFixed: () -> Unit
) {
    val isSea = locationId == LocationId.SEA
    val targetFreq = remember { 0.35f + Random.nextFloat() * 0.4f }
    var freq by remember { mutableFloatStateOf(0.15f) }
    val synced = abs(freq - targetFreq) <= 0.05f
    val haptic = LocalHapticFeedback.current

    LaunchedEffect(synced) {
        if (synced) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        ServiceTaskBanner(
            icon = "〰️",
            accent = if (isSea) Color(0xFF00E5FF) else Color(0xFF1DE9B6),
            text = if (isSea)
                "Совместите белую волну сонара с зелёной эталонной кривой"
            else
                "Совместите белую ультразвуковую волну с зелёной кривой"
        )
        Spacer(modifier = Modifier.height(8.dp))

        if (toolRes != 0) {
            Image(painter = painterResource(id = toolRes), contentDescription = null, modifier = Modifier.size(54.dp))
            Spacer(modifier = Modifier.height(6.dp))
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(80.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF0C162B))
                .border(1.dp, if (synced) Color(0xFF69F0AE) else Color(0xFF1DE9B6).copy(alpha = 0.4f), RoundedCornerShape(14.dp))
        ) {
            val midY = size.height / 2f
            val amp = size.height * 0.34f
            val steps = 60

            val targetPath = Path().apply {
                for (i in 0..steps) {
                    val x = (i.toFloat() / steps) * size.width
                    val y = midY + sin(i * targetFreq * 0.45f) * amp
                    if (i == 0) moveTo(x, y) else lineTo(x, y)
                }
            }
            drawPath(targetPath, color = Color(0xFF00E676).copy(alpha = 0.5f), style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round))

            val userPath = Path().apply {
                for (i in 0..steps) {
                    val x = (i.toFloat() / steps) * size.width
                    val y = midY + sin(i * freq * 0.45f) * amp
                    if (i == 0) moveTo(x, y) else lineTo(x, y)
                }
            }
            drawPath(userPath, color = if (synced) Color(0xFF69F0AE) else Color.White, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
        }

        Slider(
            value = freq,
            onValueChange = { freq = it },
            valueRange = 0.1f..0.9f,
            colors = SliderDefaults.colors(
                thumbColor = if (synced) Color(0xFF69F0AE) else Color(0xFF1DE9B6),
                activeTrackColor = if (synced) Color(0xFF69F0AE) else Color(0xFF1DE9B6)
            )
        )

        Button(
            onClick = onFixed,
            enabled = synced,
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00C853)),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().height(44.dp)
        ) {
            Text("〰️ ЗАФИКСИРОВАТЬ ЧАСТОТУ", fontWeight = FontWeight.Black, fontSize = 12.sp)
        }
    }
}
