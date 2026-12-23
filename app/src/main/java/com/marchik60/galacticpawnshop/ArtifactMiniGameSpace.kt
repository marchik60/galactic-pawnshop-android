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
import androidx.compose.material3.Button
import androidx.compose.material3.Slider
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
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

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
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(14.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF131D3A), Color(0xFF070B16))))
            .border(1.dp, Color(0xFF00E5FF).copy(alpha = 0.5f), RoundedCornerShape(14.dp))
            .padding(6.dp)
    ) {
        when (damage) {
            DamageType.DUST -> SpaceSimonGame(item, activeTool, toolBroken, artRes, toolRes, onProgressStep, onStageComplete)
            DamageType.RUST -> SpaceTurretTargetsGame(item, activeTool, toolBroken, artRes, toolRes, onProgressStep, onStageComplete)
            DamageType.WIRING -> SpacePatchCableGame(item, activeTool, toolBroken, artRes, toolRes, onProgressStep, onStageComplete)
            DamageType.CRACK -> SpaceLaserWeldGame(item, activeTool, toolBroken, artRes, toolRes, onProgressStep, onStageComplete)
            DamageType.CALIB -> SpaceOrbitCalibGame(item, activeTool, toolBroken, artRes, toolRes, onProgressStep, onStageComplete)
        }
    }
}

@Composable
private fun SpaceProgressBar(
    progress: Float,
    color: Color,
    trackColor: Color,
    modifier: Modifier = Modifier
) {
    val clamped = progress.coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(trackColor)
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(clamped)
                .background(color)
        )
    }
}

@Composable
private fun SpaceHeader(title: String, artRes: Int, toolRes: Int, broken: Boolean) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (artRes != 0) Image(painterResource(artRes), null, modifier = Modifier.size(26.dp))
        if (toolRes != 0) Image(painterResource(toolRes), null, modifier = Modifier.size(22.dp))
        Text(
            text = if (broken) "⚠️ Инструмент сломан" else title,
            color = if (broken) Color(0xFFFF8A80) else Color(0xFFE0F7FA),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

private data class SimonPad(val id: Int, val label: String, val base: Color, val glow: Color)

@Composable
private fun SpaceSimonGame(
    item: RepairItemInstance,
    activeTool: ToolSpec,
    toolBroken: Boolean,
    artRes: Int,
    toolRes: Int,
    onProgressStep: (Float) -> Unit,
    onStageComplete: () -> Unit
) {
    val pads = remember {
        listOf(
            SimonPad(0, "CYAN", Color(0xFF006064), Color(0xFF00E5FF)),
            SimonPad(1, "GOLD", Color(0xFF5D4037), Color(0xFFFFD54F)),
            SimonPad(2, "NEON", Color(0xFF4A148C), Color(0xFFE040FB)),
            SimonPad(3, "MINT", Color(0xFF1B5E20), Color(0xFF69F0AE))
        )
    }
    var round by remember(item.uid, item.activeDamage) { mutableIntStateOf(1) }
    var seq by remember(item.uid, item.activeDamage) { mutableStateOf(List(3) { Random.nextInt(4) }) }
    var litId by remember(item.uid, item.activeDamage) { mutableStateOf<Int?>(null) }
    var showing by remember(item.uid, item.activeDamage) { mutableStateOf(true) }
    var idx by remember(item.uid, item.activeDamage) { mutableIntStateOf(0) }
    var done by remember(item.uid, item.activeDamage) { mutableStateOf(false) }

    LaunchedEffect(item.uid, round, seq, done) {
        if (done) return@LaunchedEffect
        showing = true
        idx = 0
        delay(350L)
        for (p in seq) {
            litId = p
            delay(380L)
            litId = null
            delay(150L)
        }
        showing = false
    }

    LaunchedEffect(litId, showing) {
        if (!showing && litId != null) {
            delay(160L)
            litId = null
        }
    }

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
        SpaceHeader("Саймон • Раунд $round/3 (${idx}/${seq.size})", artRes, toolRes, toolBroken)
        Column(Modifier.weight(1f).padding(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            for (r in 0..1) {
                Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    for (c in 0..1) {
                        val pad = pads[r * 2 + c]
                        val lit = litId == pad.id
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f).fillMaxHeight()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (lit) pad.glow else pad.base)
                                .border(1.5.dp, if (lit) Color.White else pad.glow.copy(0.5f), RoundedCornerShape(10.dp))
                                .clickable(enabled = !done && !toolBroken && !showing) {
                                    litId = pad.id
                                    if (pad.id == seq[idx]) {
                                        idx += 1
                                        onProgressStep(activeTool.speedMultiplier * 0.5f)
                                        if (idx >= seq.size) {
                                            if (round >= 3) {
                                                done = true
                                                onStageComplete()
                                            } else {
                                                round += 1
                                                seq = seq + Random.nextInt(4)
                                            }
                                        }
                                    } else {
                                        idx = 0
                                        showing = true
                                    }
                                }
                        ) {
                            Text(pad.label, color = if (lit) Color.Black else Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SpaceTurretTargetsGame(
    item: RepairItemInstance,
    activeTool: ToolSpec,
    toolBroken: Boolean,
    artRes: Int,
    toolRes: Int,
    onProgressStep: (Float) -> Unit,
    onStageComplete: () -> Unit
) {
    val total = 5
    val alive = remember(item.uid, item.activeDamage) { mutableStateListOf(0, 1, 2, 3, 4) }
    var phase by remember(item.uid, item.activeDamage) { mutableFloatStateOf(0f) }
    var done by remember(item.uid, item.activeDamage) { mutableStateOf(false) }

    LaunchedEffect(item.uid, done, toolBroken) {
        if (done || toolBroken) return@LaunchedEffect
        while (!done) {
            delay(40L)
            phase += 0.055f
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val w = maxWidth
        val h = maxHeight
        SpaceHeader("Орбитальный тир • ${total - alive.size}/$total", artRes, toolRes, toolBroken)
        alive.forEach { id ->
            val xFrac = (0.18f + id * 0.16f + sin(phase + id) * 0.08f).coerceIn(0.1f, 0.86f)
            val yFrac = (0.36f + cos(phase * 0.8f + id * 1.4f) * 0.22f).coerceIn(0.24f, 0.78f)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .offset(x = w * xFrac - 18.dp, y = h * yFrac - 18.dp)
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFFF6D00))
                    .border(1.5.dp, Color(0xFFFFD54F), CircleShape)
                    .clickable(enabled = !done && !toolBroken) {
                        alive.remove(id)
                        onProgressStep(activeTool.speedMultiplier)
                        if (alive.isEmpty()) {
                            done = true
                            onStageComplete()
                        }
                    }
            ) {
                Text("🎯", fontSize = 15.sp)
            }
        }
    }
}

@Composable
private fun SpacePatchCableGame(
    item: RepairItemInstance,
    activeTool: ToolSpec,
    toolBroken: Boolean,
    artRes: Int,
    toolRes: Int,
    onProgressStep: (Float) -> Unit,
    onStageComplete: () -> Unit
) {
    val pairColors = listOf(Color(0xFF00E5FF), Color(0xFFFFD54F), Color(0xFFE040FB), Color(0xFF69F0AE))
    val rightTargets = remember(item.uid, item.activeDamage) {
        (0..3).shuffled(Random(item.uid.hashCode()))
    }
    var selectedLeft by remember(item.uid, item.activeDamage) { mutableStateOf<Int?>(null) }
    val connected = remember(item.uid, item.activeDamage) { mutableStateListOf<Int>() }
    var done by remember(item.uid, item.activeDamage) { mutableStateOf(false) }

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
        SpaceHeader("Патч-кабель • ${connected.size}/4", artRes, toolRes, toolBroken)
        Row(
            modifier = Modifier.weight(1f).fillMaxWidth().padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (i in 0..3) {
                    val isDone = i in connected
                    val isSel = selectedLeft == i
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(width = 76.dp, height = 34.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isDone) pairColors[i] else pairColors[i].copy(0.28f))
                            .border(if (isSel) 2.dp else 1.dp, Color.White, RoundedCornerShape(8.dp))
                            .clickable(enabled = !done && !toolBroken && !isDone) { selectedLeft = i }
                    ) {
                        Text(if (isDone) "✓ L${i + 1}" else "L${i + 1}", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                rightTargets.forEachIndexed { rowIdx, colorIdx ->
                    val isDone = colorIdx in connected
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(width = 76.dp, height = 34.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isDone) pairColors[colorIdx] else pairColors[colorIdx].copy(0.28f))
                            .border(1.dp, Color.White.copy(0.7f), RoundedCornerShape(8.dp))
                            .clickable(enabled = !done && !toolBroken && !isDone && selectedLeft != null) {
                                if (selectedLeft == colorIdx) {
                                    connected.add(colorIdx)
                                    selectedLeft = null
                                    onProgressStep(activeTool.speedMultiplier)
                                    if (connected.size >= 4) {
                                        done = true
                                        onStageComplete()
                                    }
                                } else {
                                    selectedLeft = null
                                }
                            }
                    ) {
                        Text(if (isDone) "✓ R${rowIdx + 1}" else "R${rowIdx + 1}", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun SpaceLaserWeldGame(
    item: RepairItemInstance,
    activeTool: ToolSpec,
    toolBroken: Boolean,
    artRes: Int,
    toolRes: Int,
    onProgressStep: (Float) -> Unit,
    onStageComplete: () -> Unit
) {
    var progress by remember(item.uid, item.activeDamage) { mutableFloatStateOf(0f) }
    var done by remember(item.uid, item.activeDamage) { mutableStateOf(false) }
    val trail = remember { mutableStateListOf<Offset>() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(item.uid, done, toolBroken) {
                if (done || toolBroken) return@pointerInput
                var acc = 0f
                detectDragGestures(
                    onDragEnd = { trail.clear() },
                    onDragCancel = { trail.clear() }
                ) { change, amt ->
                    change.consume()
                    trail.add(change.position)
                    if (trail.size > 16) trail.removeAt(0)
                    acc += amt.getDistance()
                    if (acc >= 28f) {
                        acc = 0f
                        onProgressStep(activeTool.speedMultiplier)
                        progress = (progress + 0.08f * activeTool.speedMultiplier).coerceIn(0f, 1f)
                        if (progress >= 1f) {
                            done = true
                            onStageComplete()
                        }
                    }
                }
            }
    ) {
        SpaceHeader("Лазерный шов • ${(progress * 100).roundToInt()}%", artRes, toolRes, toolBroken)
        Canvas(Modifier.fillMaxSize()) {
            val zig = Path().apply {
                moveTo(size.width * 0.12f, size.height * 0.65f)
                lineTo(size.width * 0.36f, size.height * 0.32f)
                lineTo(size.width * 0.62f, size.height * 0.72f)
                lineTo(size.width * 0.88f, size.height * 0.38f)
            }
            drawPath(zig, Color(0xFFFF5252).copy(0.6f), style = Stroke(6f, cap = StrokeCap.Round))
            if (trail.size > 1) {
                val p = Path().apply {
                    moveTo(trail.first().x, trail.first().y)
                    for (i in 1 until trail.size) lineTo(trail[i].x, trail[i].y)
                }
                drawPath(p, Color(0xFF00E5FF), style = Stroke(8f, cap = StrokeCap.Round))
            }
        }
    }
}

@Composable
private fun SpaceOrbitCalibGame(
    item: RepairItemInstance,
    activeTool: ToolSpec,
    toolBroken: Boolean,
    artRes: Int,
    toolRes: Int,
    onProgressStep: (Float) -> Unit,
    onStageComplete: () -> Unit
) {
    var cursor by remember(item.uid, item.activeDamage) { mutableFloatStateOf(0.15f) }
    var hold by remember(item.uid, item.activeDamage) { mutableFloatStateOf(0f) }
    var done by remember(item.uid, item.activeDamage) { mutableStateOf(false) }

    LaunchedEffect(item.uid, done, toolBroken) {
        if (done || toolBroken) return@LaunchedEffect
        while (!done) {
            delay(50L)
            if (abs(cursor - 0.5f) <= 0.12f) {
                hold = (hold + 0.045f * activeTool.speedMultiplier).coerceIn(0f, 1f)
                if (hold >= 1f) {
                    done = true
                    onProgressStep(activeTool.speedMultiplier)
                    onStageComplete()
                }
            } else {
                hold = (hold - 0.02f).coerceAtLeast(0f)
            }
        }
    }

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
        SpaceHeader("Резонанс-радар • ${(hold * 100).roundToInt()}%", artRes, toolRes, toolBroken)
        SpaceProgressBar(
            progress = hold,
            color = Color(0xFF69F0AE),
            trackColor = Color(0xFF1E2A44),
            modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(6.dp))
        )
        Text("Наведите ползунок в центр (0.50)", color = Color(0xFFFFD54F), fontSize = 10.sp)
        Slider(
            value = cursor,
            onValueChange = { if (!done && !toolBroken) cursor = it },
            valueRange = 0f..1f
        )
    }
}
