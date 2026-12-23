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
    onCloseFullScreen: (() -> Unit)? = null,
    onProgressStep: (Float) -> Unit,
    onStageComplete: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        when (item.activeDamage) {
            DamageType.DUST -> WinterFrostSweepGame(item, activeTool, toolBroken, artRes, toolRes, onCloseFullScreen, onProgressStep, onStageComplete)
            DamageType.RUST -> WinterThermalMeltGame(item, activeTool, toolBroken, artRes, toolRes, onCloseFullScreen, onProgressStep, onStageComplete)
            DamageType.WIRING -> WinterRelayBalanceGame(item, activeTool, toolBroken, artRes, toolRes, onCloseFullScreen, onProgressStep, onStageComplete)
            DamageType.CRACK -> WinterCryoBondGame(item, activeTool, toolBroken, artRes, toolRes, onCloseFullScreen, onProgressStep, onStageComplete)
            DamageType.CALIB -> WinterClockworkSyncGame(item, activeTool, toolBroken, artRes, toolRes, onCloseFullScreen, onProgressStep, onStageComplete)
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

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ModernMiniGameHud(
            title = "Тёплый обдув",
            subtitle = "Снимите иней и снежную изморозь (${totalSpots - frostSpots.size}/$totalSpots)",
            progress = progress,
            accent = Color(0xFF81D4FA),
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
                .background(Color(0xFF0A172B))
                .border(1.5.dp, Color(0xFF81D4FA).copy(alpha = 0.4f), RoundedCornerShape(22.dp))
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
                            repeat(6) {
                                val ang = Random.nextFloat() * 6.28f
                                flakes.add(FxParticle(pos.x, pos.y, cos(ang) * 4f, sin(ang) * 4f, 6f, Color(0xFFE1F5FE)))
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
                            colors = listOf(Color(0xFFFFB300).copy(alpha = 0.65f), Color.Transparent),
                            center = pos,
                            radius = 90f
                        ),
                        radius = 90f,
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
    onClose: (() -> Unit)?,
    onProgressStep: (Float) -> Unit,
    onStageComplete: () -> Unit
) {
    var melt by remember(item.uid, item.activeDamage) { mutableFloatStateOf(0f) }
    var heatPos by remember { mutableStateOf<Offset?>(null) }
    var done by remember(item.uid, item.activeDamage) { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ModernMiniGameHud(
            title = "Термо-оттаивание",
            subtitle = "Прогревайте корку льда плавными движениями (${(melt * 100).roundToInt()}%)",
            progress = melt,
            accent = Color(0xFFFFB300),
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
                .background(Color(0xFF0A172B))
                .border(1.5.dp, Color(0xFFFFB300).copy(alpha = 0.4f), RoundedCornerShape(22.dp))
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
                            listOf(Color(0xFFFFB300).copy(alpha = 0.6f), Color.Transparent),
                            center = p,
                            radius = 85f
                        ),
                        radius = 85f,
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
    onClose: (() -> Unit)?,
    onProgressStep: (Float) -> Unit,
    onStageComplete: () -> Unit
) {
    val phases = remember(item.uid, item.activeDamage) { mutableStateListOf(0.18f, 0.86f, 0.25f) }
    var done by remember(item.uid, item.activeDamage) { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    val okCount = phases.count { abs(it - 0.5f) <= 0.11f }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ModernMiniGameHud(
            title = "Релейный щиток",
            subtitle = "Выведите все 3 фазы в центральный резонанс ($okCount/3)",
            progress = okCount / 3f,
            accent = Color(0xFFFFD54F),
            artRes = artRes,
            toolRes = toolRes,
            broken = toolBroken,
            onClose = onClose
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(Color(0xFF0A172B))
                .border(1.5.dp, Color(0xFFFFD54F).copy(alpha = 0.35f), RoundedCornerShape(22.dp))
                .padding(18.dp),
            verticalArrangement = Arrangement.SpaceEvenly
        ) {
            phases.forEachIndexed { idx, value ->
                val ok = abs(value - 0.5f) <= 0.11f
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.05f))
                        .border(1.dp, if (ok) Color(0xFF69F0AE).copy(alpha = 0.5f) else Color.White.copy(alpha = 0.1f), RoundedCornerShape(1
