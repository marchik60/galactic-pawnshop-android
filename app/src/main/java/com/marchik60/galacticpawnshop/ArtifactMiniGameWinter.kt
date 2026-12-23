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
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.random.Random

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
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(14.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF1A3A5F), Color(0xFF0E1D33))))
            .border(1.dp, Color(0xFFFFD54F).copy(alpha = 0.6f), RoundedCornerShape(14.dp))
            .padding(6.dp)
    ) {
        when (damage) {
            DamageType.DUST -> WinterSnowSearchGame(item, activeTool, toolBroken, artRes, toolRes, onProgressStep, onStageComplete)
            DamageType.RUST -> WinterMeltSwipeGame(item, activeTool, toolBroken, artRes, toolRes, onProgressStep, onStageComplete)
            DamageType.WIRING -> WinterGarlandOrderGame(item, activeTool, toolBroken, artRes, toolRes, onProgressStep, onStageComplete)
            DamageType.CRACK -> WinterFragileGlueGame(item, activeTool, toolBroken, artRes, toolRes, onProgressStep, onStageComplete)
            DamageType.CALIB -> WinterChimeRhythmGame(item, activeTool, toolBroken, artRes, toolRes, onProgressStep, onStageComplete)
        }
    }
}

@Composable
private fun WinterHeader(title: String, artRes: Int, toolRes: Int, broken: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        if (artRes != 0) Image(painterResource(artRes), null, modifier = Modifier.size(24.dp))
        if (toolRes != 0) Image(painterResource(toolRes), null, modifier = Modifier.size(20.dp))
        Text(
            text = if (broken) "⚠️ Инструмент сломан" else title,
            color = if (broken) Color(0xFFFF8A80) else Color(0xFFFFF8E1),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun WinterSnowSearchGame(
    item: RepairItemInstance,
    activeTool: ToolSpec,
    toolBroken: Boolean,
    artRes: Int,
    toolRes: Int,
    onProgressStep: (Float) -> Unit,
    onStageComplete: () -> Unit
) {
    val hidden = remember(item.uid, item.activeDamage) {
        (0..8).shuffled(Random(item.uid.hashCode())).take(5).toSet()
    }
    val opened = remember(item.uid, item.activeDamage) { mutableStateListOf<Int>() }
    var hint by remember(item.uid, item.activeDamage) { mutableStateOf("Радар: найдите 5 подарков") }
    var done by remember(item.uid, item.activeDamage) { mutableStateOf(false) }
    val found = opened.count { it in hidden }

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
        WinterHeader("Поиск в сугробе • $found/5", artRes, toolRes, toolBroken)
        Column(Modifier.weight(1f).padding(vertical = 3.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            for (r in 0..2) {
                Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (c in 0..2) {
                        val idx = r * 3 + c
                        val isOpen = idx in opened
                        val isHit = isOpen && idx in hidden
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f).fillMaxHeight()
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isHit) Color(0xFF1B5E20) else if (isOpen) Color(0xFF263238) else Color(0xFF4FC3F7).copy(0.28f))
                                .clickable(enabled = !done && !toolBroken && !isOpen) {
                                    opened.add(idx)
                                    if (idx in hidden) {
                                        onProgressStep(activeTool.speedMultiplier)
                                        val now = opened.count { it in hidden }
                                        hint = "🎁 Находка! ($now/5)"
                                        if (now >= 5) { done = true; onStageComplete() }
                                    } else {
                                        val dist = (0..8).filter { it in hidden && it !in opened }.minOfOrNull { abs(it / 3 - r) + abs(it % 3 - c) } ?: 0
                                        hint = if (dist == 1) "🔥 Горячо!" else "❄️ Холодно ($dist)"
                                    }
                                }
                        ) { Text(if (isHit) "🎁" else if (isOpen) "·" else "❄️", fontSize = 14.sp) }
                    }
                }
            }
        }
        Text(hint, color = Color(0xFFFFD54F), fontSize = 9.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun WinterMeltSwipeGame(
    item: RepairItemInstance,
    activeTool: ToolSpec,
    toolBroken: Boolean,
    artRes: Int,
    toolRes: Int,
    onProgressStep: (Float) -> Unit,
    onStageComplete: () -> Unit
) {
    var melt by remember(item.uid, item.activeDamage) { mutableFloatStateOf(0f) }
    var done by remember(item.uid, item.activeDamage) { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(item.uid, done, toolBroken) {
                if (done || toolBroken) return@pointerInput
                var acc = 0f
                detectDragGestures { change, amt ->
                    change.consume()
                    acc += amt.getDistance()
                    if (acc >= 26f) {
                        acc = 0f
                        melt = (melt + 0.08f * activeTool.speedMultiplier).coerceIn(0f, 1f)
                        onProgressStep(activeTool.speedMultiplier)
                        if (melt >= 1f) { done = true; onStageComplete() }
                    }
                }
            }
    ) {
        WinterHeader("Растопка наледи • ${(melt * 100).roundToInt()}%", artRes, toolRes, toolBroken)
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .align(Alignment.Center)
                .size(110.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFFB3E5FC).copy(alpha = (1f - melt).coerceIn(0.08f, 0.9f)))
        ) { Text("🧊", fontSize = 42.sp) }
    }
}

@Composable
private fun WinterGarlandOrderGame(
    item: RepairItemInstance,
    activeTool: ToolSpec,
    toolBroken: Boolean,
    artRes: Int,
    toolRes: Int,
    onProgressStep: (Float) -> Unit,
    onStageComplete: () -> Unit
) {
    var nextNum by remember(item.uid, item.activeDamage) { mutableIntStateOf(1) }
    val lit = remember(item.uid, item.activeDamage) { mutableStateListOf<Int>() }
    var done by remember(item.uid, item.activeDamage) { mutableStateOf(false) }

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
        WinterHeader("Гирлянда • жмите 1 → 5", artRes, toolRes, toolBroken)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(3, 1, 5, 2, 4).forEach { n ->
                val isLit = n in lit
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f).height(58.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isLit) Color(0xFFFFD54F) else Color(0xFF263859))
                        .clickable(enabled = !done && !toolBroken && !isLit) {
                            if (n == nextNum) {
                                lit.add(n)
                                nextNum += 1
                                onProgressStep(activeTool.speedMultiplier * 0.6f)
                                if (lit.size >= 5) { done = true; onStageComplete() }
                            } else {
                                lit.clear()
                                nextNum = 1
                            }
                        }
                ) { Text("💡$n", fontSize = 12.sp, color = if (isLit) Color.Black else Color.White, fontWeight = FontWeight.Bold) }
            }
        }
    }
}

@Composable
private fun WinterFragileGlueGame(
    item: RepairItemInstance,
    activeTool: ToolSpec,
    toolBroken: Boolean,
    artRes: Int,
    toolRes: Int,
    onProgressStep: (Float) -> Unit,
    onStageComplete: () -> Unit
) {
    val cracks = remember(item.uid, item.activeDamage) { mutableStateListOf(0, 1, 2, 3, 4) }
    var done by remember(item.uid, item.activeDamage) { mutableStateOf(false) }

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
        WinterHeader("Склейка морозца • ${5 - cracks.size}/5", artRes, toolRes, toolBroken)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            cracks.toList().forEach { c ->
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f).height(56.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF4FC3F7).copy(0.35f))
                        .border(1.dp, Color(0xFFFFD54F), RoundedCornerShape(10.dp))
                        .clickable(enabled = !done && !toolBroken) {
                            cracks.remove(c)
                            onProgressStep(activeTool.speedMultiplier)
                            if (cracks.isEmpty()) { done = true; onStageComplete() }
                        }
                ) { Text("✨#$c", fontSize = 11.sp, color = Color.White) }
            }
        }
    }
}

@Composable
private fun WinterChimeRhythmGame(
    item: RepairItemInstance,
    activeTool: ToolSpec,
    toolBroken: Boolean,
    artRes: Int,
    toolRes: Int,
    onProgressStep: (Float) -> Unit,
    onStageComplete: () -> Unit
) {
    var chimes by remember(item.uid, item.activeDamage) { mutableIntStateOf(0) }
    var done by remember(item.uid, item.activeDamage) { mutableStateOf(false) }
    val swing by rememberInfiniteTransition(label = "chime").animateFloat(
        initialValue = -28f,
        targetValue = 28f,
        animationSpec = infiniteRepeatable(tween(650), RepeatMode.Reverse),
        label = "swing"
    )

    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceBetween) {
        WinterHeader("Куранты полуночи • $chimes/5", artRes, toolRes, toolBroken)
        Text("🔔", fontSize = 34.sp, modifier = Modifier.graphicsLayer { rotationZ = swing })
        Button(
            onClick = {
                chimes += 1
                onProgressStep(if (abs(swing) < 14f) activeTool.speedMultiplier * 1.2f else activeTool.speedMultiplier * 0.6f)
                if (chimes >= 5) { done = true; onStageComplete() }
            },
            enabled = !done && !toolBroken,
            modifier = Modifier.fillMaxWidth().height(34.dp)
        ) { Text("Удар в такт", fontSize = 11.sp) }
    }
}
