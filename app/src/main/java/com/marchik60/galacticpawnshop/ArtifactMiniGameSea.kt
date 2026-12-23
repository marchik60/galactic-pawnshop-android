package com.marchik60.galacticpawnshop

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
fun SeaArtifactMiniGame(
    item: RepairItemInstance,
    activeTool: ToolSpec,
    toolBroken: Boolean,
    artRes: Int,
    toolRes: Int,
    onCloseFullScreen: (() -> Unit)? = null,
    onProgressStep: (Float) -> Unit,
    onStageComplete: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        when (item.activeDamage) {
            DamageType.DUST -> SeaHydroWashGame(item, activeTool, toolBroken, artRes, toolRes, onCloseFullScreen, onProgressStep, onStageComplete)
            DamageType.RUST -> SeaSonarScrapGame(item, activeTool, toolBroken, artRes, toolRes, onCloseFullScreen, onProgressStep, onStageComplete)
            DamageType.WIRING -> SeaBioCapillaryGame(item, activeTool, toolBroken, artRes, toolRes, onCloseFullScreen, onProgressStep, onStageComplete)
            DamageType.CRACK -> SeaPearlSealGame(item, activeTool, toolBroken, artRes, toolRes, onCloseFullScreen, onProgressStep, onStageComplete)
            DamageType.CALIB -> SeaEchoWaveGame(item, activeTool, toolBroken, artRes, toolRes, onCloseFullScreen, onProgressStep, onStageComplete)
        }
    }
}

@Composable
private fun SeaHydroWashGame(
    item: RepairItemInstance,
    activeTool: ToolSpec,
    toolBroken: Boolean,
    artRes: Int,
    toolRes: Int,
    onClose: (() -> Unit)?,
    onProgressStep: (Float) -> Unit,
    onStageComplete: () -> Unit
) {
    val totalSpots = 22
    val siltSpots = remember(item.uid, item.activeDamage) {
        mutableStateListOf<Offset>().apply {
            val rnd = Random(item.uid.hashCode() + 7)
            repeat(totalSpots) {
                add(Offset(0.18f + rnd.nextFloat() * 0.64f, 0.20f + rnd.nextFloat() * 0.60f))
            }
        }
    }
    val bubbles = remember { mutableStateListOf<FxParticle>() }
    var jetPos by remember { mutableStateOf<Offset?>(null) }
    var combo by remember { mutableIntStateOf(1) }
    var lastHitTime by remember { mutableLongStateOf(0L) }
    var done by remember(item.uid, item.activeDamage) { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    val progress = 1f - (siltSpots.size / totalSpots.toFloat())

    LaunchedEffect(Unit) {
        while (!done) {
            delay(16L)
            for (i in bubbles.indices.reversed()) {
                val p = bubbles[i]
                if (p.life <= 0.05f) bubbles.removeAt(i)
                else bubbles[i] = p.copy(x = p.x + p.vx, y = p.y + p.vy - 1.5f, life = p.life - 0.045f)
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ModernMiniGameHud(
            title = "Гидро-сопло",
            subtitle = "Смой донный ил струёй высокого давления (${totalSpots - siltSpots.size}/$totalSpots)",
            progress = progress,
            accent = Color(0xFF26C6DA),
            artRes = artRes,
            toolRes = toolRes,
            broken = toolBroken,
            combo = combo,
            onClose = onClose
        )

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(Color(0xFF041726))
                .border(1.5.dp, Color(0xFF26C6DA).copy(alpha = 0.4f), RoundedCornerShape(22.dp))
                .pointerInput(item.uid, done, toolBroken) {
                    if (done || toolBroken) return@pointerInput
                    detectDragGestures(
                        onDragEnd = { jetPos = null },
                        onDragCancel = { jetPos = null }
                    ) { change, _ ->
                        change.consume()
                        val pos = change.position
                        jetPos = pos
                        val nx = pos.x / size.width
                        val ny = pos.y / size.height
                        val hit = siltSpots.firstOrNull { hypot(it.x - nx, it.y - ny) < 0.14f }
                        if (hit != null) {
                            siltSpots.remove(hit)
                            val now = System.currentTimeMillis()
                            combo = if (now - lastHitTime < 450L) (combo + 1).coerceAtMost(5) else 1
                            lastHitTime = now
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            repeat(6) {
                                val ang = Random.nextFloat() * 6.28f
                                bubbles.add(FxParticle(pos.x, pos.y, cos(ang) * 4f, sin(ang) * 4f, 7f, Color(0xFF80DEEA)))
                            }
                            onProgressStep(activeTool.speedMultiplier * (1f + (combo - 1) * 0.08f))
                            if (siltSpots.isEmpty() && !done) {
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
                siltSpots.forEach { pt ->
                    val c = Offset(pt.x * size.width, pt.y * size.height)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFF2E7D32).copy(alpha = 0.92f), Color.Transparent),
                            center = c,
                            radius = 64f
                        ),
                        radius = 64f,
                        center = c
                    )
                }
                bubbles.forEach { p ->
                    drawCircle(p.color.copy(alpha = p.life), radius = p.radius, center = Offset(p.x, p.y))
                }
                jetPos?.let { pos ->
                    drawCircle(color = Color(0xFF80DEEA).copy(alpha = 0.45f), radius = 84f, center = pos)
                    drawCircle(color = Color.White, radius = 16f, center = pos)
                }
            }
        }
    }
}

@Composable
private fun SeaSonarScrapGame(
    item: RepairItemInstance,
    activeTool: ToolSpec,
    toolBroken: Boolean,
    artRes: Int,
    toolRes: Int,
    onClose: (() -> Unit)?,
    onProgressStep: (Float) -> Unit,
    onStageComplete: () -> Unit
) {
    var hits by remember(item.uid, item.activeDamage) { mutableIntStateOf(0) }
    var combo by remember { mutableIntStateOf(1) }
    var done by remember(item.uid, item.activeDamage) { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    val pulse by rememberInfiniteTransition(label = "sonar").animateFloat(
        initialValue = 0.2f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(880, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "p"
    )
    val inGreen = pulse in 0.56f..0.84f

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ModernMiniGameHud(
            title = "Ультразвуковой скребок",
            subtitle = "Подайте импульс в зелёной зоне ($hits/5)",
            progress = hits / 5f,
            accent = Color(0xFF69F0AE),
            artRes = artRes,
            toolRes = toolRes,
            broken = toolBroken,
            combo = combo,
            onClose = onClose
        )

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(Color(0xFF041726))
                .border(1.5.dp, Color(0xFF69F0AE).copy(alpha = 0.35f), RoundedCornerShape(22.dp))
        ) {
            if (artRes != 0) {
                Image(painter = painterResource(artRes), contentDescription = null, modifier = Modifier.size(185.dp))
            }
            Canvas(modifier = Modifier.fillMaxSize()) {
                val maxR = size.minDimension * 0.42f
                drawCircle(
                    color = Color(0xFF69F0AE).copy(alpha = 0.28f),
                    radius = maxR * 0.7f,
                    style = Stroke(width = maxR * 0.26f)
                )
                drawCircle(
                    color = if (inGreen) Color(0xFF69F0AE) else Color(0xFF26C6DA),
                    radius = maxR * pulse,
                    style = Stroke(width = 12f)
                )
            }
        }

        Button(
            onClick = {
                if (inGreen) {
                    combo = (combo + 1).coerceAtMost(5)
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                } else {
                    combo = 1
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                val mult = if (inGreen) activeTool.speedMultiplier * 1.35f else activeTool.speedMultiplier * 0.55f
                hits += 1
                onProgressStep(mult)
                if (hits >= 5 && !done) {
                    done = true
                    onStageComplete()
                }
            },
            enabled = !done && !toolBroken,
            colors = ButtonDefaults.buttonColors(
                containerColor = if (inGreen) Color(0xFF00C853) else Color(0xFF00838F)
            ),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
        ) {
            Text(
                text = if (inGreen) "⚡ ИДЕАЛЬНЫЙ РЕЗОНАНС!" else "УЛЬТРАЗВУКОВОЙ ИМПУЛЬС",
                fontWeight = FontWeight.Black,
                fontSize = 14.sp
            )
        }
    }
}

@Composable
private fun SeaBioCapillaryGame(
    item: RepairItemInstance,
    activeTool: ToolSpec,
    toolBroken: Boolean,
    artRes: Int,
    toolRes: Int,
    onClose: (() -> Unit)?,
    onProgressStep: (Float) -> Unit,
    onStageComplete: () -> Unit
) {
    val colors = listOf(Color(0xFF00E5FF), Color(0xFF69F0AE), Color(0xFFFFD54F), Color(0xFFFF4081))
    val rightOrder = remember(item.uid, item.activeDamage) { (0..3).shuffled(Random(item.uid.hashCode())) }
    var selectedLeft by remember(item.uid, item.activeDamage) { mutableStateOf<Int?>(null) }
    val linked = remember(item.uid, item.activeDamage) { mutableStateListOf<Int>() }
    var done by remember(item.uid, item.activeDamage) { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ModernMiniGameHud(
            title = "Био-контур глубин",
            subtitle = "Соедините люминесцентные каналы по цвету (${linked.size}/4)",
            progress = linked.size / 4f,
            accent = Color(0xFF00E5FF),
            artRes = artRes,
            toolRes = toolRes,
            broken = toolBroken,
            onClose = onClose
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(Color(0xFF041726))
                .border(1.5.dp, Color(0xFF00E5FF).copy(alpha = 0.35f), RoundedCornerShape(22.dp))
                .padding(16.dp)
        ) {
            if (artRes != 0) {
                Image(
                    painter = painterResource(artRes),
                    contentDescription = null,
                    modifier = Modifier.size(190.dp).align(Alignment.Center),
                    alpha = 0.25f + (linked.size / 4f) * 0.55f
                )
            }

            Canvas(modifier = Modifier.fillMaxSize()) {
                val stepY = size.height / 4f
                linked.forEach { colorIdx ->
                    val rIdx = rightOrder.indexOf(colorIdx)
                    val start = Offset(86.dp.toPx(), stepY * colorIdx + stepY / 2f)
                    val end = Offset(size.width - 86.dp.toPx(), stepY * rIdx + stepY / 2f)
                    drawLine(
                        color = colors[colorIdx],
                        start = start,
                        end = end,
                        strokeWidth = 12f,
                        cap = StrokeCap.Round
                    )
                }
            }

            Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column(modifier = Modifier.fillMaxHeight(), verticalArrangement = Arrangement.SpaceAround) {
                    for (i in 0..3) {
                        val isLinked = i in linked
                        val isSel = selectedLeft == i
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(82.dp, 52.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isLinked) colors[i] else colors[i].copy(alpha = 0.25f))
                                .border(if (isSel) 3.dp else 1.5.dp, Color.White, RoundedCornerShape(14.dp))
                                .clickable(enabled = !done && !toolBroken && !isLinked) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    selectedLeft = i
                                }
                        ) {
                            Text("IN-${i + 1}", color = if (isLinked) Color.Black else Color.White, fontWeight = FontWeight.Black, fontSize = 13.sp)
                        }
                    }
                }
                Column(modifier = Modifier.fillMaxHeight(), verticalArrangement = Arrangement.SpaceAround) {
                    rightOrder.forEachIndexed { idx, colorIdx ->
                        val isLinked = colorIdx in linked
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(82.dp, 52.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isLinked) colors[colorIdx] else colors[colorIdx].copy(alpha = 0.25f))
                                .border(1.5.dp, Color.White.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                                .clickable(enabled = !done && !toolBroken && !isLinked && selectedLeft != null) {
                                    if (selectedLeft == colorIdx) {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        linked.add(colorIdx)
                                        selectedLeft = null
                                        onProgressStep(activeTool.speedMultiplier)
                                        if (linked.size >= 4 && !done) {
                                            done = true
                                            onStageComplete()
                                        }
                                    } else {
                                        selectedLeft = null
                                    }
                                }
                        ) {
                            Text("OUT-${idx + 1}", color = if (isLinked) Color.Black else Color.White, fontWeight = FontWeight.Black, fontSize = 13.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SeaPearlSealGame(
    item: RepairItemInstance,
    activeTool: ToolSpec,
    toolBroken: Boolean,
    artRes: Int,
    toolRes: Int,
    onClose: (() -> Unit)?,
    onProgressStep: (Float) -> Unit,
    onStageComplete: () -> Unit
) {
    val nodes = remember(item.uid, item.activeDamage) {
        listOf(
            Offset(0.20f, 0.25f),
            Offset(0.48f, 0.42f),
            Offset(0.35f, 0.62f),
            Offset(0.65f, 0.72f),
            Offset(0.80f, 0.82f)
        )
    }
    var sealedIndex by remember(item.uid, item.activeDamage) { mutableIntStateOf(0) }
    var fingerPos by remember { mutableStateOf<Offset?>(null) }
    var done by remember(item.uid, item.activeDamage) { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    val seal = sealedIndex / (nodes.size - 1).toFloat()

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ModernMiniGameHud(
            title = "Перламутровая спайка",
            subtitle = "Заполните шов био-полимером по точкам (${(seal * 100).roundToInt()}%)",
            progress = seal,
            accent = Color(0xFF80DEEA),
            artRes = artRes,
            toolRes = toolRes,
            broken = toolBroken,
            onClose = onClose
        )

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(Color(0xFF041726))
                .border(1.5.dp, Color(0xFF80DEEA).copy(alpha = 0.35f), RoundedCornerShape(22.dp))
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
                        val nextNode = nodes.getOrNull(sealedIndex + 1)
                        if (nextNode != null && hypot(nextNode.x - nx, nextNode.y - ny) < 0.14f) {
                            sealedIndex += 1
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onProgressStep(activeTool.speedMultiplier * 1.15f)
                            if (sealedIndex >= nodes.size - 1 && !done) {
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
                    val ok = i < sealedIndex
                    drawLine(
                        color = if (ok) Color(0xFF80DEEA) else Color(0xFF004D40),
                        start = p1,
                        end = p2,
                        strokeWidth = if (ok) 18f else 22f,
                        cap = StrokeCap.Round
                    )
                }
                nodes.getOrNull(sealedIndex + 1)?.let { next ->
                    val c = Offset(next.x * size.width, next.y * size.height)
                    drawCircle(Color(0xFF80DEEA).copy(alpha = 0.35f), radius = 38f, center = c)
                    drawCircle(Color.White, radius = 14f, center = c)
                }
                fingerPos?.let { p ->
                    drawCircle(Color(0xFF80DEEA).copy(alpha = 0.5f), radius = 44f, center = p)
                }
            }
        }
    }
}

@Composable
private fun SeaEchoWaveGame(
    item: RepairItemInstance,
    activeTool: ToolSpec,
    toolBroken: Boolean,
    artRes: Int,
    toolRes: Int,
    onClose: (() -> Unit)?,
    onProgressStep: (Float) -> Unit,
    onStageComplete: () -> Unit
) {
    var freq by remember(item.uid, item.activeDamage) { mutableFloatStateOf(0.2f) }
    var sync by remember(item.uid, item.activeDamage) { mutableFloatStateOf(0f) }
    var done by remember(item.uid, item.activeDamage) { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    val inSync = abs(freq - 0.62f) <= 0.10f

    LaunchedEffect(item.uid, done, toolBroken) {
        if (done || toolBroken) return@LaunchedEffect
        while (!done) {
            delay(45L)
            if (abs(freq - 0.62f) <= 0.10f) {
                sync = (sync + 0.045f * activeTool.speedMultiplier).coerceIn(0f, 1f)
                if (sync >= 1f && !done) {
                    done = true
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onProgressStep(activeTool.speedMultiplier)
                    onStageComplete()
                }
            } else {
                sync = (sync - 0.015f).coerceAtLeast(0f)
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ModernMiniGameHud(
            title = "Батискаф-сонар",
            subtitle = "Совместите волну эхолота с эталоном (${(sync * 100).roundToInt()}%)",
            progress = sync,
            accent = Color(0xFF26C6DA),
            artRes = artRes,
            toolRes = toolRes,
            broken = toolBroken,
            onClose = onClose
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(Color(0xFF041726))
                .border(1.5.dp, Color(0xFF26C6DA).copy(alpha = 0.35f), RoundedCornerShape(22.dp))
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val targetPath = Path()
                val userPath = Path()
                val steps = 70
                for (i in 0..steps) {
                    val x = size.width * (i / steps.toFloat())
                    val yTarget = center.y + sin(i * 0.28f) * (size.height * 0.28f)
                    val yUser = center.y + sin(i * (0.10f + freq * 0.29f)) * (size.height * 0.28f)
                    if (i == 0) {
                        targetPath.moveTo(x, yTarget)
                        userPath.moveTo(x, yUser)
                    } else {
                        targetPath.lineTo(x, yTarget)
                        userPath.lineTo(x, yUser)
                    }
                }
                drawPath(targetPath, Color(0xFF69F0AE).copy(alpha = 0.45f), style = Stroke(width = 14f, cap = StrokeCap.Round))
                drawPath(userPath, if (inSync) Color(0xFF69F0AE) else Color(0xFF00E5FF), style = Stroke(width = 8f, cap = StrokeCap.Round))
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color.White.copy(alpha = 0.06f))
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Slider(
                value = freq,
                onValueChange = { if (!done && !toolBroken) freq = it },
                colors = SliderDefaults.colors(
                    thumbColor = if (inSync) Color(0xFF69F0AE) else Color(0xFF26C6DA),
                    activeTrackColor = if (inSync) Color(0xFF69F0AE) else Color(0xFF26C6DA)
                )
            )
        }
    }
}
