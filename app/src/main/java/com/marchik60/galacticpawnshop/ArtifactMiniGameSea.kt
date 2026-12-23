package com.marchik60.galacticpawnshop

import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.random.Random

@Composable
fun SeaArtifactMiniGame(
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
            .background(Brush.verticalGradient(listOf(Color(0xFF0A2E47), Color(0xFF041422))))
            .border(1.dp, Color(0xFF26C6DA).copy(alpha = 0.55f), RoundedCornerShape(14.dp))
            .padding(6.dp)
    ) {
        when (damage) {
            DamageType.DUST -> SeaSnakeGame(item, activeTool, toolBroken, artRes, toolRes, onProgressStep, onStageComplete)
            DamageType.RUST -> SeaRingTimingGame(item, activeTool, toolBroken, artRes, toolRes, onProgressStep, onStageComplete)
            DamageType.WIRING -> SeaPhaseBarGame(item, activeTool, toolBroken, artRes, toolRes, onProgressStep, onStageComplete)
            DamageType.CRACK -> SeaCoralPuzzleGame(item, activeTool, toolBroken, artRes, toolRes, onProgressStep, onStageComplete)
            DamageType.CALIB -> SeaCompassAlignGame(item, activeTool, toolBroken, artRes, toolRes, onProgressStep, onStageComplete)
        }
    }
}

@Composable
private fun SeaProgressBar(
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
private fun SeaHeader(title: String, artRes: Int, toolRes: Int, broken: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        if (artRes != 0) Image(painterResource(artRes), null, modifier = Modifier.size(24.dp))
        if (toolRes != 0) Image(painterResource(toolRes), null, modifier = Modifier.size(20.dp))
        Text(
            text = if (broken) "⚠️ Инструмент сломан" else title,
            color = if (broken) Color(0xFFFF8A80) else Color(0xFFE0F7FA),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

private data class SeaCell(val x: Int, val y: Int)

@Composable
private fun SeaSnakeGame(
    item: RepairItemInstance,
    activeTool: ToolSpec,
    toolBroken: Boolean,
    artRes: Int,
    toolRes: Int,
    onProgressStep: (Float) -> Unit,
    onStageComplete: () -> Unit
) {
    val grid = 5
    val target = 5
    var snake by remember(item.uid, item.activeDamage) { mutableStateOf(listOf(SeaCell(2, 2), SeaCell(1, 2))) }
    var dir by remember(item.uid, item.activeDamage) { mutableStateOf(SeaCell(1, 0)) }
    var pearl by remember(item.uid, item.activeDamage) { mutableStateOf(SeaCell(4, 2)) }
    var found by remember(item.uid, item.activeDamage) { mutableIntStateOf(0) }
    var done by remember(item.uid, item.activeDamage) { mutableStateOf(false) }

    fun setDir(next: SeaCell) {
        if (next.x == -dir.x && next.y == -dir.y) return
        dir = next
    }

    LaunchedEffect(item.uid, done, toolBroken) {
        if (done || toolBroken) return@LaunchedEffect
        val ms = (340f / activeTool.speedMultiplier).toLong().coerceIn(180L, 420L)
        while (!done) {
            delay(ms)
            val head = snake.first()
            val nextHead = SeaCell((head.x + dir.x + grid) % grid, (head.y + dir.y + grid) % grid)
            val eat = nextHead == pearl
            val body = if (eat) snake else snake.dropLast(1)
            snake = listOf(nextHead) + body
            if (eat) {
                found += 1
                onProgressStep(activeTool.speedMultiplier)
                if (found >= target) {
                    done = true
                    onStageComplete()
                } else {
                    pearl = SeaCell(Random.nextInt(grid), Random.nextInt(grid))
                }
            }
        }
    }

    var dragAcc by remember { mutableStateOf(SeaCell(0, 0)) }
    Row(
        modifier = Modifier.fillMaxSize().pointerInput(item.uid, done, toolBroken) {
            if (done || toolBroken) return@pointerInput
            detectDragGestures(onDragEnd = { dragAcc = SeaCell(0, 0) }) { change, amt ->
                change.consume()
                val nx = dragAcc.x + amt.x.toInt()
                val ny = dragAcc.y + amt.y.toInt()
                if (abs(nx) > 24 || abs(ny) > 24) {
                    if (abs(nx) > abs(ny)) setDir(SeaCell(if (nx > 0) 1 else -1, 0))
                    else setDir(SeaCell(0, if (ny > 0) 1 else -1))
                    dragAcc = SeaCell(0, 0)
                } else dragAcc = SeaCell(nx, ny)
            }
        },
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f).fillMaxHeight()) {
            SeaHeader("Змейка • $found/$target", artRes, toolRes, toolBroken)
            Column(Modifier.weight(1f).padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                for (y in 0 until grid) {
                    Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        for (x in 0 until grid) {
                            val c = SeaCell(x, y)
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f).fillMaxHeight()
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(
                                        when {
                                            snake.firstOrNull() == c -> Color(0xFF00E5FF)
                                            c in snake -> Color(0xFF00838F)
                                            c == pearl -> Color(0xFF1B5E20)
                                            else -> Color(0xFF082032)
                                        }
                                    )
                            ) {
                                when {
                                    snake.firstOrNull() == c -> Text("🚤", fontSize = 11.sp)
                                    c == pearl -> Text("🫧", fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
            SeaDirBtn("▲") { setDir(SeaCell(0, -1)) }
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                SeaDirBtn("◀") { setDir(SeaCell(-1, 0)) }
                SeaDirBtn("▶") { setDir(SeaCell(1, 0)) }
            }
            SeaDirBtn("▼") { setDir(SeaCell(0, 1)) }
        }
    }
}

@Composable
private fun SeaDirBtn(label: String, onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(32.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF123B59))
            .clickable { onClick() }
    ) { Text(label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
}

@Composable
private fun SeaRingTimingGame(
    item: RepairItemInstance,
    activeTool: ToolSpec,
    toolBroken: Boolean,
    artRes: Int,
    toolRes: Int,
    onProgressStep: (Float) -> Unit,
    onStageComplete: () -> Unit
) {
    var hits by remember(item.uid, item.activeDamage) { mutableIntStateOf(0) }
    var done by remember(item.uid, item.activeDamage) { mutableStateOf(false) }
    val ring by rememberInfiniteTransition(label = "ring").animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(950), RepeatMode.Reverse),
        label = "r"
    )
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceBetween) {
        SeaHeader("Гидро-таймер • $hits/5", artRes, toolRes, toolBroken)
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(92.dp)
                .clip(RoundedCornerShape(46.dp))
                .background(Color(0xFF0B3C5D))
                .border((ring * 8f).dp, if (ring in 0.55f..0.82f) Color(0xFF69F0AE) else Color(0xFF4DD0E1), RoundedCornerShape(46.dp))
                .clickable(enabled = !done && !toolBroken) {
                    val mult = if (ring in 0.55f..0.82f) activeTool.speedMultiplier * 1.25f else activeTool.speedMultiplier * 0.5f
                    hits += 1
                    onProgressStep(mult)
                    if (hits >= 5) {
                        done = true
                        onStageComplete()
                    }
                }
        ) { Text("🐚", fontSize = 28.sp) }
        Text("Жмите, когда кольцо зелёное", color = Color(0xFF80DEEA), fontSize = 10.sp)
    }
}

@Composable
private fun SeaPhaseBarGame(
    item: RepairItemInstance,
    activeTool: ToolSpec,
    toolBroken: Boolean,
    artRes: Int,
    toolRes: Int,
    onProgressStep: (Float) -> Unit,
    onStageComplete: () -> Unit
) {
    var pos by remember(item.uid, item.activeDamage) { mutableFloatStateOf(0f) }
    var progress by remember(item.uid, item.activeDamage) { mutableFloatStateOf(0f) }
    var done by remember(item.uid, item.activeDamage) { mutableStateOf(false) }

    LaunchedEffect(item.uid, done, toolBroken) {
        if (done || toolBroken) return@LaunchedEffect
        var dir = 1f
        while (!done) {
            delay(35L)
            pos += dir * 0.04f
            if (pos >= 1f) { pos = 1f; dir = -1f }
            if (pos <= 0f) { pos = 0f; dir = 1f }
        }
    }

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
        SeaHeader("Батискаф-фаза • ${(progress * 100).roundToInt()}%", artRes, toolRes, toolBroken)
        SeaProgressBar(
            progress = progress,
            color = Color(0xFF00E5FF),
            trackColor = Color(0xFF102A43),
            modifier = Modifier.fillMaxWidth().height(8.dp)
        )
        Box(Modifier.fillMaxWidth().height(26.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFF102A43))) {
            Box(Modifier.fillMaxHeight().fillMaxWidth(0.3f).align(Alignment.Center).background(Color(0xFF69F0AE).copy(0.35f)))
            Box(Modifier.fillMaxHeight().fillMaxWidth(0.08f).offset(x = (pos * 210f).dp).background(Color.White))
        }
        Button(
            onClick = {
                if (abs(pos - 0.5f) <= 0.18f) {
                    progress = (progress + 0.35f * activeTool.speedMultiplier).coerceIn(0f, 1f)
                    onProgressStep(activeTool.speedMultiplier)
                    if (progress >= 1f) { done = true; onStageComplete() }
                }
            },
            enabled = !done && !toolBroken,
            modifier = Modifier.fillMaxWidth().height(34.dp)
        ) { Text("Зафиксировать фазу", fontSize = 11.sp) }
    }
}

@Composable
private fun SeaCoralPuzzleGame(
    item: RepairItemInstance,
    activeTool: ToolSpec,
    toolBroken: Boolean,
    artRes: Int,
    toolRes: Int,
    onProgressStep: (Float) -> Unit,
    onStageComplete: () -> Unit
) {
    val angles = remember(item.uid, item.activeDamage) { mutableStateListOf(90f, 180f, 270f, 90f) }
    var done by remember(item.uid, item.activeDamage) { mutableStateOf(false) }

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
        SeaHeader("Коралловый пазл • поверните все в 0°", artRes, toolRes, toolBroken)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            angles.forEachIndexed { idx, deg ->
                val ok = (deg % 360f) == 0f
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f).height(64.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (ok) Color(0xFF1B5E20) else Color(0xFF134E6F))
                        .border(1.dp, if (ok) Color(0xFF69F0AE) else Color(0xFF4DD0E1), RoundedCornerShape(10.dp))
                        .clickable(enabled = !done && !toolBroken) {
                            angles[idx] = (deg + 90f) % 360f
                            onProgressStep(activeTool.speedMultiplier * 0.5f)
                            if (angles.all { (it % 360f) == 0f }) {
                                done = true
                                onStageComplete()
                            }
                        }
                ) {
                    Text("🪸", fontSize = 24.sp, modifier = Modifier.graphicsLayer { rotationZ = deg })
                }
            }
        }
    }
}

@Composable
private fun SeaCompassAlignGame(
    item: RepairItemInstance,
    activeTool: ToolSpec,
    toolBroken: Boolean,
    artRes: Int,
    toolRes: Int,
    onProgressStep: (Float) -> Unit,
    onStageComplete: () -> Unit
) {
    var angle by remember(item.uid, item.activeDamage) { mutableFloatStateOf(120f) }
    var locked by remember(item.uid, item.activeDamage) { mutableIntStateOf(0) }
    var done by remember(item.uid, item.activeDamage) { mutableStateOf(false) }

    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceBetween) {
        SeaHeader("Компас • целей: $locked/3", artRes, toolRes, toolBroken)
        Text("🧭", fontSize = 34.sp, modifier = Modifier.graphicsLayer { rotationZ = angle })
        Button(
            onClick = {
                angle = (angle + 45f) % 360f
                onProgressStep(activeTool.speedMultiplier * 0.5f)
                if (angle == 0f) {
                    locked += 1
                    angle = 135f
                    if (locked >= 3) { done = true; onStageComplete() }
                }
            },
            enabled = !done && !toolBroken
        ) { Text("Повернуть (+45°)", fontSize = 11.sp) }
    }
}
