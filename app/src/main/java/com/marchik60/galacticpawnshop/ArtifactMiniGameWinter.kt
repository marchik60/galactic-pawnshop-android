package com.marchik60.galacticpawnshop

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.*
import kotlin.random.Random

@Composable
fun WinterArtifactMiniGame(
    item: RepairItemInstance,
    activeTool: ToolSpec,
    toolBroken: Boolean,
    artRes: Int,
    toolRes: Int,
    availableTools: List<Pair<ToolSpec, OwnedToolState?>> = emptyList(),
    selectedToolId: String = activeTool.id,
    onSelectTool: (String) -> Unit = {},
    onRepairCurrentTool: (() -> Unit)? = null,
    onCloseFullScreen: (() -> Unit)? = null,
    onProgressStep: (Float) -> Unit,
    onStageComplete: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        when (item.activeDamage) {
            DamageType.DUST -> WinterFrostSweepGame(item, activeTool, toolBroken, artRes, toolRes, availableTools, selectedToolId, onSelectTool, onRepairCurrentTool, onCloseFullScreen, onProgressStep, onStageComplete)
            DamageType.RUST -> WinterThermalMeltGame(item, activeTool, toolBroken, artRes, toolRes, availableTools, selectedToolId, onSelectTool, onRepairCurrentTool, onCloseFullScreen, onProgressStep, onStageComplete)
            DamageType.WIRING -> WinterRelayBalanceGame(item, activeTool, toolBroken, artRes, toolRes, availableTools, selectedToolId, onSelectTool, onRepairCurrentTool, onCloseFullScreen, onProgressStep, onStageComplete)
            DamageType.CRACK -> WinterCryoBondGame(item, activeTool, toolBroken, artRes, toolRes, availableTools, selectedToolId, onSelectTool, onRepairCurrentTool, onCloseFullScreen, onProgressStep, onStageComplete)
            DamageType.CALIB -> WinterClockworkSyncGame(item, activeTool, toolBroken, artRes, toolRes, availableTools, selectedToolId, onSelectTool, onRepairCurrentTool, onCloseFullScreen, onProgressStep, onStageComplete)
        }
    }
}

@Composable
private fun WinterFrostSweepGame(
    item: RepairItemInstance,
    activeTool: ToolSpec,
    toolBroken: Boolean,
    artRes: Int,
    toolRes: Int,
    availableTools: List<Pair<ToolSpec, OwnedToolState?>>,
    selectedToolId: String,
    onSelectTool: (String) -> Unit,
    onRepairCurrentTool: (() -> Unit)?,
    onClose: (() -> Unit)?,
    onProgressStep: (Float) -> Unit,
    onStageComplete: () -> Unit
) {
    val totalSpots = 22
    val frostSpots = remember(item.uid, item.activeDamage) {
        mutableStateListOf<Offset>().apply {
            val rnd = Random(item.uid.hashCode() + 19)
            repeat(totalSpots) {
                add(Offset(0.18f + rnd.nextFloat() * 0.64f, 0.20f + rnd.nextFloat() * 0.60f))
            }
        }
    }
    val flakes = remember { mutableStateListOf<FxParticle>() }
    var warmPos by remember { mutableStateOf<Offset?>(null) }
    var combo by remember { mutableIntStateOf(1) }
    var lastHitTime by remember { mutableLongStateOf(0L) }
    var done by remember(item.uid, item.activeDamage) { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    val progress = 1f - (frostSpots.size / totalSpots.toFloat())

    LaunchedEffect(Unit) {
        while (!done) {
            delay(16L)
            for (i in flakes.indices.reversed()) {
                val p = flakes[i]
                if (p.life <= 0.05f) flakes.removeAt(i)
                else flakes[i] = p.copy(x = p.x + p.vx, y = p.y + p.vy + 0.8f, life = p.life - 0.045f)
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ModernMiniGameHud(
            title = "Тёплый обдув",
            subtitle = "Снимите иней и снежную изморозь (${totalSpots - frostSpots.size}/$totalSpots)",
            progress = progress,
            accent = Color(0xFF81D4FA),
            artRes = artRes,
            toolRes = toolRes,
            broken = toolBroken,
            combo = combo,
            availableTools = availableTools,
            selectedToolId = selectedToolId,
            onSelectTool = onSelectTool,
            onRepairCurrentTool = onRepairCurrentTool,
            onClose = onClose
        )

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(Color(0xFF0A172B))
                .border(1.5.dp, Color(0xFF81D4FA).copy(alpha = 0.45f), RoundedCornerShape(22.dp))
                .pointerInput(item.uid, done, toolBroken) {
                    if (done || toolBroken) return@pointerInput
                    detectDragGestures(
                        onDragEnd = { warmPos = null },
                        onDragCancel = { warmPos = null }
                    ) { change, _ ->
                        change.consume()
                        val pos = change.position
                        warmPos = pos
                        val nx = pos.x / size.width
                        val ny = pos.y / size.height
                        val hit = frostSpots.firstOrNull { hypot(it.x - nx, it.y - ny) < 0.14f }
                        if (hit != null) {
                            frostSpots.remove(hit)
                            val now = System.currentTimeMillis()
                            combo = if (now - lastHitTime < 450L) (combo + 1).coerceAtMost(5) else 1
                            lastHitTime = now
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            repeat(7) {
                                val ang = Random.nextFloat() * 6.28f
                                flakes.add(FxParticle(pos.x, pos.y, cos(ang) * 4.5f, sin(ang) * 4.5f, 6.5f, Color(0xFFE1F5FE)))
                            }
                            onProgressStep(activeTool.speedMultiplier * (1f + (combo - 1) * 0.08f))
                            if (frostSpots.isEmpty() && !done) {
                                done = true
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onStageComplete()
                            }
                        }
                    }
                }
        ) {
            if (artRes != 0) {
                Image(
                    painter = painterResource(artRes),
                    contentDescription = null,
                    modifier = Modifier.size(250.dp),
                    alpha = 0.35f + progress * 0.65f
                )
            }
            Canvas(modifier = Modifier.fillMaxSize()) {
                frostSpots.forEach { pt ->
                    val c = Offset(pt.x * size.width, pt.y * size.height)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFFE1F5FE).copy(alpha = 0.94f), Color.Transparent),
                            center = c,
                            radius = 64f
                        ),
                        radius = 64f,
                        center = c
                    )
                }
                flakes.forEach { p ->
                    drawCircle(p.color.copy(alpha = p.life), radius = p.radius, center = Offset(p.x, p.y))
                }
                warmPos?.let { pos ->
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFFFFB300).copy(alpha = 0.7f), Color.Transparent),
                            center = pos,
                            radius = 96f
                        ),
                        radius = 96f,
                        center = pos
                    )
                }
            }
        }
    }
}

@Composable
private fun WinterThermalMeltGame(
    item: RepairItemInstance,
    activeTool: ToolSpec,
    toolBroken: Boolean,
    artRes: Int,
    toolRes: Int,
    availableTools: List<Pair<ToolSpec, OwnedToolState?>>,
    selectedToolId: String,
    onSelectTool: (String) -> Unit,
    onRepairCurrentTool: (() -> Unit)?,
    onClose: (() -> Unit)?,
    onProgressStep: (Float) -> Unit,
    onStageComplete: () -> Unit
) {
    var melt by remember(item.uid, item.activeDamage) { mutableFloatStateOf(0f) }
    var heatPos by remember { mutableStateOf<Offset?>(null) }
    var done by remember(item.uid, item.activeDamage) { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ModernMiniGameHud(
            title = "Термо-оттаивание",
            subtitle = "Прогревайте корку льда плавными движениями (${(melt * 100).roundToInt()}%)",
            progress = melt,
            accent = Color(0xFFFFB300),
            artRes = artRes,
            toolRes = toolRes,
            broken = toolBroken,
            availableTools = availableTools,
            selectedToolId = selectedToolId,
            onSelectTool = onSelectTool,
            onRepairCurrentTool = onRepairCurrentTool,
            onClose = onClose
        )

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(Color(0xFF0A172B))
                .border(1.5.dp, Color(0xFFFFB300).copy(alpha = 0.45f), RoundedCornerShape(22.dp))
                .pointerInput(item.uid, done, toolBroken) {
                    if (done || toolBroken) return@pointerInput
                    var acc = 0f
                    detectDragGestures(
                        onDragEnd = { heatPos = null },
                        onDragCancel = { heatPos = null }
                    ) { change, amt ->
                        change.consume()
                        heatPos = change.position
                        acc += amt.getDistance()
                        if (acc >= 32f) {
                            acc = 0f
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            melt = (melt + 0.055f * activeTool.speedMultiplier).coerceIn(0f, 1f)
                            onProgressStep(activeTool.speedMultiplier)
                            if (melt >= 1f && !done) {
                                done = true
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onStageComplete()
                            }
                        }
                    }
                }
        ) {
            if (artRes != 0) {
                Image(painter = painterResource(artRes), contentDescription = null, modifier = Modifier.size(245.dp))
            }
            Canvas(modifier = Modifier.fillMaxSize()) {
                val r = size.minDimension * 0.38f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF81D4FA).copy(alpha = (1f - melt) * 0.80f),
                            Color(0xFF0288D1).copy(alpha = (1f - melt) * 0.45f)
                        ),
                        center = center,
                        radius = r
                    ),
                    radius = r,
                    center = center
                )
                heatPos?.let { p ->
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(Color(0xFFFFB300).copy(alpha = 0.65f), Color.Transparent),
                            center = p,
                            radius = 90f
                        ),
                        radius = 90f,
                        center = p
                    )
                }
            }
        }
    }
}

@Composable
private fun WinterRelayBalanceGame(
    item: RepairItemInstance,
    activeTool: ToolSpec,
    toolBroken: Boolean,
    artRes: Int,
    toolRes: Int,
    availableTools: List<Pair<ToolSpec, OwnedToolState?>>,
    selectedToolId: String,
    onSelectTool: (String) -> Unit,
    onRepairCurrentTool: (() -> Unit)?,
    onClose: (() -> Unit)?,
    onProgressStep: (Float) -> Unit,
    onStageComplete: () -> Unit
) {
    val phases = remember(item.uid, item.activeDamage) { mutableStateListOf(0.18f, 0.86f, 0.25f) }
    var done by remember(item.uid, item.activeDamage) { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    val okCount = phases.count { abs(it - 0.5f) <= 0.11f }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ModernMiniGameHud(
            title = "Релейный щиток",
            subtitle = "Выведите все 3 фазы в центральный резонанс ($okCount/3)",
            progress = okCount / 3f,
            accent = Color(0xFFFFD54F),
            artRes = artRes,
            toolRes = toolRes,
            broken = toolBroken,
            availableTools = availableTools,
            selectedToolId = selectedToolId,
            onSelectTool = onSelectTool,
            onRepairCurrentTool = onRepairCurrentTool,
            onClose = onClose
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(Color(0xFF0A172B))
                .border(1.5.dp, Color(0xFFFFD54F).copy(alpha = 0.45f), RoundedCornerShape(22.dp))
                .padding(18.dp),
            verticalArrangement = Arrangement.SpaceEvenly
        ) {
            phases.forEachIndexed { idx, value ->
                val ok = abs(value - 0.5f) <= 0.11f
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.06f))
                        .border(1.dp, if (ok) Color(0xFF69F0AE).copy(alpha = 0.55f) else Color.White.copy(alpha = 0.12f), RoundedCornerShape(14.dp))
                        .padding(12.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("КАНАЛ #${idx + 1}", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Black)
                        Text(
                            text = if (ok) "● СТАБИЛЬНО" else "▲ СМЕЩЕНИЕ",
                            color = if (ok) Color(0xFF69F0AE) else Color(0xFFFFAB40),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Slider(
                        value = value,
                        onValueChange = { next ->
                            if (!done && !toolBroken) {
                                val wasOk = abs(phases[idx] - 0.5f) <= 0.11f
                                val nowOk = abs(next - 0.5f) <= 0.11f
                                if (!wasOk && nowOk) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                phases[idx] = next
                                if (phases.all { abs(it - 0.5f) <= 0.11f } && !done) {
                                    done = true
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onProgressStep(activeTool.speedMultiplier)
                                    onStageComplete()
                                }
                            }
                        },
                        colors = SliderDefaults.colors(
                            thumbColor = if (ok) Color(0xFF69F0AE) else Color(0xFFFFD54F),
                            activeTrackColor = if (ok) Color(0xFF69F0AE) else Color(0xFFFFD54F)
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun WinterCryoBondGame(
    item: RepairItemInstance,
    activeTool: ToolSpec,
    toolBroken: Boolean,
    artRes: Int,
    toolRes: Int,
    availableTools: List<Pair<ToolSpec, OwnedToolState?>>,
    selectedToolId: String,
    onSelectTool: (String) -> Unit,
    onRepairCurrentTool: (() -> Unit)?,
    onClose: (() -> Unit)?,
    onProgressStep: (Float) -> Unit,
    onStageComplete: () -> Unit
) {
    val nodes = remember(item.uid, item.activeDamage) {
        listOf(
            Offset(0.20f, 0.72f),
            Offset(0.35f, 0.52f),
            Offset(0.50f, 0.32f),
            Offset(0.65f, 0.50f),
            Offset(0.80f, 0.68f)
        )
    }
    var bondedIndex by remember(item.uid, item.activeDamage) { mutableIntStateOf(0) }
    var fingerPos by remember { mutableStateOf<Offset?>(null) }
    var done by remember(item.uid, item.activeDamage) { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    val bond = bondedIndex / (nodes.size - 1).toFloat()

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ModernMiniGameHud(
            title = "Крио-склейка",
            subtitle = "Запаяйте микротрещины хрусталя по точкам (${(bond * 100).roundToInt()}%)",
            progress = bond,
            accent = Color(0xFF80DEEA),
            artRes = artRes,
            toolRes = toolRes,
            broken = toolBroken,
            availableTools = availableTools,
            selectedToolId = selectedToolId,
            onSelectTool = onSelectTool,
            onRepairCurrentTool = onRepairCurrentTool,
            onClose = onClose
        )

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(Color(0xFF0A172B))
                .border(1.5.dp, Color(0xFF80DEEA).copy(alpha = 0.45f), RoundedCornerShape(22.dp))
                .pointerInput(item.uid, done, toolBroken) {
                    if (done || toolBroken) return@pointerInput
                    detectDragGestures(
                        onDragEnd = { fingerPos = null },
                        onDragCancel = { fingerPos = null }
                    ) { change, _ ->
                        change.consume()
                        val pos = change.position
                        fingerPos = pos
                        val nx = pos.x / size.width
                        val ny = pos.y / size.height
                        val nextNode = nodes.getOrNull(bondedIndex + 1)
                        if (nextNode != null && hypot(nextNode.x - nx, nextNode.y - ny) < 0.14f) {
                            bondedIndex += 1
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onProgressStep(activeTool.speedMultiplier * 1.15f)
                            if (bondedIndex >= nodes.size - 1 && !done) {
                                done = true
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onStageComplete()
                            }
                        }
                    }
                }
        ) {
            if (artRes != 0) {
                Image(painter = painterResource(artRes), contentDescription = null, modifier = Modifier.size(235.dp), alpha = 0.6f)
            }
            Canvas(modifier = Modifier.fillMaxSize()) {
                for (i in 0 until nodes.size - 1) {
                    val p1 = Offset(nodes[i].x * size.width, nodes[i].y * size.height)
                    val p2 = Offset(nodes[i + 1].x * size.width, nodes[i + 1].y * size.height)
                    val ok = i < bondedIndex
                    drawLine(
                        color = if (ok) Color(0xFFFFD54F) else Color(0xFF4FC3F7).copy(alpha = 0.45f),
                        start = p1,
                        end = p2,
                        strokeWidth = if (ok) 16f else 18f,
                        cap = StrokeCap.Round
                    )
                }
                nodes.getOrNull(bondedIndex + 1)?.let { next ->
                    val c = Offset(next.x * size.width, next.y * size.height)
                    drawCircle(Color(0xFFFFD54F).copy(alpha = 0.4f), radius = 40f, center = c)
                    drawCircle(Color.White, radius = 14f, center = c)
                }
                fingerPos?.let { p ->
                    drawCircle(Color(0xFFFFD54F).copy(alpha = 0.55f), radius = 48f, center = p)
                }
            }
        }
    }
}

@Composable
private fun WinterClockworkSyncGame(
    item: RepairItemInstance,
    activeTool: ToolSpec,
    toolBroken: Boolean,
    artRes: Int,
    toolRes: Int,
    availableTools: List<Pair<ToolSpec, OwnedToolState?>>,
    selectedToolId: String,
    onSelectTool: (String) -> Unit,
    onRepairCurrentTool: (() -> Unit)?,
    onClose: (() -> Unit)?,
    onProgressStep: (Float) -> Unit,
    onStageComplete: () -> Unit
) {
    var ticks by remember(item.uid, item.activeDamage) { mutableIntStateOf(0) }
    var combo by remember { mutableIntStateOf(1) }
    var missFeedback by remember { mutableStateOf(false) }
    var done by remember(item.uid, item.activeDamage) { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current

    // Плавный, читаемый ход маятника (1350 мс вместо 720 мс)
    val angle by rememberInfiniteTransition(label = "clock").animateFloat(
        initialValue = -38f,
        targetValue = 38f,
        animationSpec = infiniteRepeatable(tween(1350, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "a"
    )
    val inZone = abs(angle) <= 15f

    LaunchedEffect(missFeedback) {
        if (missFeedback) {
            delay(380L)
            missFeedback = false
        }
    }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ModernMiniGameHud(
            title = "Часовой маятник",
            subtitle = if (missFeedback) "⚠️ Мимо! Ловите маятник строго по зелёной оси ($ticks/5)" else "Поймайте вертикальную отметку курантов ($ticks/5)",
            progress = ticks / 5f,
            accent = if (missFeedback) Color(0xFFFF5252) else Color(0xFFFFD54F),
            artRes = artRes,
            toolRes = toolRes,
            broken = toolBroken,
            combo = combo,
            availableTools = availableTools,
            selectedToolId = selectedToolId,
            onSelectTool = onSelectTool,
            onRepairCurrentTool = onRepairCurrentTool,
            onClose = onClose
        )

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(Color(0xFF0A172B))
                .border(
                    width = 2.dp,
                    color = if (missFeedback) Color(0xFFFF5252) else Color(0xFFFFD54F).copy(alpha = 0.45f),
                    shape = RoundedCornerShape(22.dp)
                )
        ) {
            if (artRes != 0) {
                Image(painter = painterResource(artRes), contentDescription = null, modifier = Modifier.size(160.dp), alpha = 0.35f)
            }
            Canvas(modifier = Modifier.fillMaxSize()) {
                val pivot = Offset(center.x, size.height * 0.16f)
                val len = size.height * 0.68f
                drawLine(
                    color = Color(0xFF69F0AE).copy(alpha = if (inZone) 0.7f else 0.32f),
                    start = pivot,
                    end = Offset(center.x, pivot.y + len),
                    strokeWidth = 34f,
                    cap = StrokeCap.Round
                )
                rotate(angle, pivot = pivot) {
                    drawLine(
                        color = when {
                            missFeedback -> Color(0xFFFF5252)
                            inZone -> Color(0xFF69F0AE)
                            else -> Color(0xFFFFD54F)
                        },
                        start = pivot,
                        end = Offset(center.x, pivot.y + len),
                        strokeWidth = 11f,
                        cap = StrokeCap.Round
                    )
                    drawCircle(
                        color = when {
                            missFeedback -> Color(0xFFFF5252)
                            inZone -> Color(0xFF69F0AE)
                            else -> Color(0xFFFFB300)
                        },
                        radius = 30f,
                        center = Offset(center.x, pivot.y + len)
                    )
                }
            }
        }

        Button(
            onClick = {
                if (inZone) {
                    combo = (combo + 1).coerceAtMost(5)
                    missFeedback = false
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    ticks += 1
                    onProgressStep(activeTool.speedMultiplier * 1.3f)
                    if (ticks >= 5 && !done) {
                        done = true
                        onStageComplete()
                    }
                } else {
                    combo = 1
                    missFeedback = true
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
            },
            enabled = !done && !toolBroken,
            colors = ButtonDefaults.buttonColors(
                containerColor = when {
                    missFeedback -> Color(0xFFD50000)
                    inZone -> Color(0xFF00C853)
                    else -> Color(0xFFFFB300)
                }
            ),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
        ) {
            Text(
                text = when {
                    missFeedback -> "❌ МИМО! ЛОВИТЕ ПО ЦЕНТРУ"
                    inZone -> "⚡ ТОЧНЫЙ ХОД!"
                    else -> "ФИКСИРОВАТЬ МАЯТНИК"
                },
                color = if (inZone || missFeedback) Color.White else Color(0xFF0A0E17),
                fontWeight = FontWeight.Black,
                fontSize = 13.sp
            )
        }
    }
}
