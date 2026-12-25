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
            DamageType.RUST, DamageType.CHEM -> WinterThermalMeltGame(item, activeTool, toolBroken, artRes, toolRes, availableTools, selectedToolId, onSelectTool, onRepairCurrentTool, onCloseFullScreen, onProgressStep, onStageComplete)
            DamageType.WIRING, DamageType.ENERGY -> WinterRelayBalanceGame(item, activeTool, toolBroken, artRes, toolRes, availableTools, selectedToolId, onSelectTool, onRepairCurrentTool, onCloseFullScreen, onProgressStep, onStageComplete)
            DamageType.CRACK, DamageType.MECH, DamageType.THERMAL -> WinterCryoBondGame(item, activeTool, toolBroken, artRes, toolRes, availableTools, selectedToolId, onSelectTool, onRepairCurrentTool, onCloseFullScreen, onProgressStep, onStageComplete)
            DamageType.CALIB, DamageType.MAGNETIC, DamageType.ULTRASONIC -> WinterClockworkSyncGame(item, activeTool, toolBroken, artRes, toolRes, availableTools, selectedToolId, onSelectTool, onRepairCurrentTool, onCloseFullScreen, onProgressStep, onStageComplete)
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
    val flakes = remember(item.uid, item.activeDamage) { mutableStateListOf<FxParticle>() }
    var warmPos by remember(item.uid, item.activeDamage) { mutableStateOf<Offset?>(null) }
    var combo by remember(item.uid, item.activeDamage) { mutableIntStateOf(1) }
    var lastHitTime by remember(item.uid, item.activeDamage) { mutableLongStateOf(0L) }
    var done by remember(item.uid, item.activeDamage) { mutableStateOf(false) }

    val currentTool by rememberUpdatedState(activeTool)
    val stepCallback by rememberUpdatedState(onProgressStep)
    val completeCallback by rememberUpdatedState(onStageComplete)
    val haptic = LocalHapticFeedback.current
    val cleaned = totalSpots - frostSpots.size
    val progress = cleaned / totalSpots.toFloat()

    LaunchedEffect(item.uid, item.activeDamage, done) {
        while (!done) {
            delay(16L)
            for (i in flakes.indices.reversed()) {
                val p = flakes[i]
                if (p.life <= 0.05f) flakes.removeAt(i)
                else flakes[i] = p.copy(x = p.x + p.vx, y = p.y + p.vy + 0.8f, life = p.life - 0.045f)
            }
        }
    }

    MiniGameArena(
        title = "Тёплый обдув",
        actionIcon = "❄️",
        instruction = "Проводите пальцем по снежным хлопьям, чтобы счистить иней с артефакта",
        counterBadge = "$cleaned/$totalSpots",
        progress = progress,
        accent = Color(0xFF80D8FF),
        arenaBg = Color(0xFF07152E),
        artRes = artRes,
        toolRes = toolRes,
        broken = toolBroken,
        biome = ArenaBiome.WINTER,
        combo = combo,
        availableTools = availableTools,
        selectedToolId = selectedToolId,
        onSelectTool = onSelectTool,
        onRepairCurrentTool = onRepairCurrentTool,
        onClose = onClose,
        arenaModifier = Modifier.pointerInput(item.uid, item.activeDamage, done, toolBroken) {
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
                    repeat(8) {
                        val ang = Random.nextFloat() * 6.28f
                        flakes.add(FxParticle(pos.x, pos.y, cos(ang) * 4.5f, sin(ang) * 4.5f, 7f, if (it % 2 == 0) Color(0xFFE1F5FE) else Color(0xFFFFD54F)))
                    }
                    stepCallback(currentTool.speedMultiplier * (1f + (combo - 1) * 0.08f))
                    if (frostSpots.isEmpty() && !done) {
                        done = true
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        completeCallback()
                    }
                }
            }
        }
    ) {
        if (artRes != 0) {
            Image(
                painter = painterResource(artRes),
                contentDescription = null,
                modifier = Modifier.size(255.dp),
                alpha = 0.38f + progress * 0.62f
            )
        }
        Canvas(modifier = Modifier.fillMaxSize()) {
            frostSpots.forEach { pt ->
                val c = Offset(pt.x * size.width, pt.y * size.height)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = 0.96f), Color(0xFF80D8FF).copy(alpha = 0.65f), Color.Transparent),
                        center = c,
                        radius = 66f
                    ),
                    radius = 66f,
                    center = c
                )
            }
            flakes.forEach { p ->
                drawCircle(p.color.copy(alpha = p.life), radius = p.radius, center = Offset(p.x, p.y))
            }
            warmPos?.let { pos ->
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFFD54F).copy(alpha = 0.75f), Color(0xFFFF6D00).copy(alpha = 0.25f), Color.Transparent),
                        center = pos,
                        radius = 100f
                    ),
                    radius = 100f,
                    center = pos
                )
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
    var heatPos by remember(item.uid, item.activeDamage) { mutableStateOf<Offset?>(null) }
    var done by remember(item.uid, item.activeDamage) { mutableStateOf(false) }

    val currentTool by rememberUpdatedState(activeTool)
    val stepCallback by rememberUpdatedState(onProgressStep)
    val completeCallback by rememberUpdatedState(onStageComplete)
    val haptic = LocalHapticFeedback.current

    MiniGameArena(
        title = "Термо-оттаивание",
        actionIcon = "🔥",
        instruction = "Интенсивно водите пальцем по ледяной корке, чтобы полностью растопить её",
        counterBadge = "${(melt * 100).roundToInt()}%",
        progress = melt,
        accent = Color(0xFFFFD54F),
        arenaBg = Color(0xFF07152E),
        artRes = artRes,
        toolRes = toolRes,
        broken = toolBroken,
        biome = ArenaBiome.WINTER,
        availableTools = availableTools,
        selectedToolId = selectedToolId,
        onSelectTool = onSelectTool,
        onRepairCurrentTool = onRepairCurrentTool,
        onClose = onClose,
        arenaModifier = Modifier.pointerInput(item.uid, item.activeDamage, done, toolBroken) {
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
                    melt = (melt + 0.055f * currentTool.speedMultiplier).coerceIn(0f, 1f)
                    stepCallback(currentTool.speedMultiplier)
                    if (melt >= 1f && !done) {
                        done = true
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        completeCallback()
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
                        Color(0xFFB3E5FC).copy(alpha = (1f - melt) * 0.85f),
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
                        listOf(Color(0xFFFFD54F).copy(alpha = 0.7f), Color.Transparent),
                        center = p,
                        radius = 96f
                    ),
                    radius = 96f,
                    center = p
                )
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

    MiniGameArena(
        title = "Релейный щиток",
        actionIcon = "🎚️",
        instruction = "Установите все 3 ползунка строго по центру шкалы (зелёный статус)",
        counterBadge = "$okCount/3",
        progress = okCount / 3f,
        accent = Color(0xFFFFD54F),
        arenaBg = Color(0xFF07152E),
        artRes = artRes,
        toolRes = toolRes,
        broken = toolBroken,
        biome = ArenaBiome.WINTER,
        availableTools = availableTools,
        selectedToolId = selectedToolId,
        onSelectTool = onSelectTool,
        onRepairCurrentTool = onRepairCurrentTool,
        onClose = onClose
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(18.dp),
            verticalArrangement = Arrangement.SpaceEvenly
        ) {
            phases.forEachIndexed { idx, value ->
                val ok = abs(value - 0.5f) <= 0.11f
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF0B1D3A).copy(alpha = 0.88f))
                        .border(1.5.dp, if (ok) Color(0xFF69F0AE).copy(alpha = 0.75f) else Color(0xFF80D8FF).copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                        .padding(12.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("КРИО-КАНАЛ #${idx + 1}", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Black)
                        Text(
                            text = if (ok) "● СТАБИЛЬНО" else "▲ СМЕЩЕНИЕ",
                            color = if (ok) Color(0xFF69F0AE) else Color(0xFFFFD54F),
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
                                if (!wasOk && nowOk) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onProgressStep(activeTool.speedMultiplier * 0.4f)
                                }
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
    var fingerPos by remember(item.uid, item.activeDamage) { mutableStateOf<Offset?>(null) }
    var done by remember(item.uid, item.activeDamage) { mutableStateOf(false) }

    val currentTool by rememberUpdatedState(activeTool)
    val stepCallback by rememberUpdatedState(onProgressStep)
    val completeCallback by rememberUpdatedState(onStageComplete)
    val haptic = LocalHapticFeedback.current
    val bond = bondedIndex / (nodes.size - 1).toFloat()

    MiniGameArena(
        title = "Крио-склейка",
        actionIcon = "💎",
        instruction = "Проведите пальцем по линии разлома через все белые контрольные точки",
        counterBadge = "${(bond * 100).roundToInt()}%",
        progress = bond,
        accent = Color(0xFF80D8FF),
        arenaBg = Color(0xFF07152E),
        artRes = artRes,
        toolRes = toolRes,
        broken = toolBroken,
        biome = ArenaBiome.WINTER,
        availableTools = availableTools,
        selectedToolId = selectedToolId,
        onSelectTool = onSelectTool,
        onRepairCurrentTool = onRepairCurrentTool,
        onClose = onClose,
        arenaModifier = Modifier.pointerInput(item.uid, item.activeDamage, done, toolBroken) {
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
                    stepCallback(currentTool.speedMultiplier * 1.15f)
                    if (bondedIndex >= nodes.size - 1 && !done) {
                        done = true
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        completeCallback()
                    }
                }
            }
        }
    ) {
        if (artRes != 0) {
            Image(painter = painterResource(artRes), contentDescription = null, modifier = Modifier.size(235.dp), alpha = 0.62f)
        }
        Canvas(modifier = Modifier.fillMaxSize()) {
            for (i in 0 until nodes.size - 1) {
                val p1 = Offset(nodes[i].x * size.width, nodes[i].y * size.height)
                val p2 = Offset(nodes[i + 1].x * size.width, nodes[i + 1].y * size.height)
                val ok = i < bondedIndex
                if (ok) {
                    drawLine(Color(0xFFFFD54F).copy(alpha = 0.35f), p1, p2, 32f, StrokeCap.Round)
                }
                drawLine(
                    color = if (ok) Color(0xFFFFD54F) else Color(0xFF80D8FF).copy(alpha = 0.5f),
                    start = p1,
                    end = p2,
                    strokeWidth = if (ok) 15f else 18f,
                    cap = StrokeCap.Round
                )
            }
            nodes.getOrNull(bondedIndex + 1)?.let { next ->
                val c = Offset(next.x * size.width, next.y * size.height)
                drawCircle(Color(0xFFFFD54F).copy(alpha = 0.42f), radius = 42f, center = c)
                drawCircle(Color.White, radius = 14f, center = c)
            }
            fingerPos?.let { p ->
                drawCircle(Color(0xFFFFD54F).copy(alpha = 0.55f), radius = 48f, center = p)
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
    var combo by remember(item.uid, item.activeDamage) { mutableIntStateOf(1) }
    var missFeedback by remember(item.uid, item.activeDamage) { mutableStateOf(false) }
    var done by remember(item.uid, item.activeDamage) { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current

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

    MiniGameArena(
        title = "Часовой маятник",
        actionIcon = "🕰️",
        instruction = if (missFeedback) "Мимо! Нажимайте кнопку строго в момент прохождения зелёной оси" else "Нажимайте кнопку снизу, когда маятник проходит через зелёный центр",
        counterBadge = "$ticks/5",
        progress = ticks / 5f,
        accent = Color(0xFFFFD54F),
        arenaBg = Color(0xFF07152E),
        artRes = artRes,
        toolRes = toolRes,
        broken = toolBroken,
        biome = ArenaBiome.WINTER,
        isWarning = missFeedback,
        combo = combo,
        availableTools = availableTools,
        selectedToolId = selectedToolId,
        onSelectTool = onSelectTool,
        onRepairCurrentTool = onRepairCurrentTool,
        onClose = onClose,
        bottomControls = {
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
}
