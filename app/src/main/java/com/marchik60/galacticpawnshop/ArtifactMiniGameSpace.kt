package com.marchik60.galacticpawnshop

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.*
import kotlin.random.Random

internal data class FxParticle(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val radius: Float,
    val color: Color,
    val life: Float = 1f
)

@Composable
internal fun ModernMiniGameHud(
    title: String,
    subtitle: String,
    progress: Float,
    accent: Color,
    artRes: Int,
    toolRes: Int,
    broken: Boolean,
    combo: Int = 1,
    availableTools: List<Pair<ToolSpec, OwnedToolState?>> = emptyList(),
    selectedToolId: String = "",
    onSelectTool: (String) -> Unit = {},
    onRepairCurrentTool: (() -> Unit)? = null,
    onClose: (() -> Unit)? = null
) {
    val shadowStyle = Shadow(
        color = Color.Black.copy(alpha = 0.9f),
        offset = Offset(0f, 2f),
        blurRadius = 6f
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(12.dp, RoundedCornerShape(18.dp))
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFF070D19).copy(alpha = 0.92f))
            .border(
                width = 1.5.dp,
                color = if (broken) Color(0xFFFF5252) else accent.copy(alpha = 0.65f),
                shape = RoundedCornerShape(18.dp)
            )
            .padding(11.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                if (artRes != 0) {
                    Image(
                        painter = painterResource(artRes),
                        contentDescription = null,
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF10192E))
                            .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                            .padding(4.dp)
                    )
                }
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (broken) "ИНСТРУМЕНТ СЛОМАН!" else title.uppercase(),
                            color = if (broken) Color(0xFFFF5252) else Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.5.sp,
                            style = TextStyle(shadow = shadowStyle)
                        )
                        if (combo > 1 && !broken) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(accent)
                                    .padding(horizontal = 6.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = "x$combo",
                                    color = Color(0xFF04101C),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }
                    }
                    Text(
                        text = if (broken) "Почините инструмент ниже или выберите другой" else subtitle,
                        color = if (broken) Color(0xFFFFCDD2) else Color(0xFFE0F7FA),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        style = TextStyle(shadow = shadowStyle)
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (broken && onRepairCurrentTool != null) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(Brush.horizontalGradient(listOf(Color(0xFFFFAB00), Color(0xFFFF6D00))))
                            .border(1.dp, Color.White.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                            .clickable { onRepairCurrentTool() }
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = "🔧 Починить",
                            color = Color.Black,
                            fontWeight = FontWeight.Black,
                            fontSize = 11.sp
                        )
                    }
                } else if (toolRes != 0) {
                    Image(
                        painter = painterResource(toolRes),
                        contentDescription = null,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(accent.copy(alpha = 0.18f))
                            .border(1.dp, accent.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                            .padding(4.dp)
                    )
                }
                if (onClose != null) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.12f))
                            .border(1.dp, Color.White.copy(alpha = 0.3f), CircleShape)
                            .clickable { onClose() }
                    ) {
                        Text("✕", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                }
            }
        }

        // Панель переключения инструментов нужной категории прямо в мини-игре
        if (availableTools.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                availableTools.forEach { (spec, ownedState) ->
                    val isSelected = spec.id == selectedToolId
                    val isToolBroken = ownedState != null && !spec.isInfinite && ownedState.durability <= 0
                    val tRes = rememberDrawableRes(spec.drawableName)
                    val chipBorder = when {
                        isToolBroken -> Color(0xFFFF5252)
                        isSelected -> accent
                        else -> Color.White.copy(alpha = 0.22f)
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (isSelected) accent.copy(alpha = 0.26f)
                                else Color(0xFF10192E).copy(alpha = 0.9f)
                            )
                            .border(if (isSelected) 1.5.dp else 1.dp, chipBorder, RoundedCornerShape(10.dp))
                            .clickable { onSelectTool(spec.id) }
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                    ) {
                        if (tRes != 0) {
                            Image(
                                painter = painterResource(tRes),
                                contentDescription = null,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                        }
                        Column {
                            Text(
                                text = spec.name,
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                            val durText = when {
                                ownedState == null -> "Халтура • x${spec.speedMultiplier}"
                                spec.isInfinite -> "∞ • x${spec.speedMultiplier}"
                                isToolBroken -> "СЛОМАН (0/${spec.maxDurability})"
                                else -> "${ownedState.durability}/${spec.maxDurability} • x${spec.speedMultiplier}"
                            }
                            Text(
                                text = durText,
                                color = when {
                                    isToolBroken -> Color(0xFFFF8A80)
                                    ownedState == null -> Color(0xFFFFD54F)
                                    else -> Color(0xFF69F0AE)
                                },
                                fontSize = 9.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(Color(0xFF141E33))
                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(5.dp))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(progress.coerceIn(0f, 1f))
                    .background(Brush.horizontalGradient(listOf(accent.copy(alpha = 0.7f), Color.White, accent)))
            )
        }
    }
}

@Composable
fun SpaceArtifactMiniGame(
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
            DamageType.DUST -> SpacePlasmaCleanGame(item, activeTool, toolBroken, artRes, toolRes, availableTools, selectedToolId, onSelectTool, onRepairCurrentTool, onCloseFullScreen, onProgressStep, onStageComplete)
            DamageType.RUST -> SpaceIonPolishGame(item, activeTool, toolBroken, artRes, toolRes, availableTools, selectedToolId, onSelectTool, onRepairCurrentTool, onCloseFullScreen, onProgressStep, onStageComplete)
            DamageType.WIRING -> SpaceLaserPrismGame(item, activeTool, toolBroken, artRes, toolRes, availableTools, selectedToolId, onSelectTool, onRepairCurrentTool, onCloseFullScreen, onProgressStep, onStageComplete)
            DamageType.CRACK -> SpaceLaserWeldGame(item, activeTool, toolBroken, artRes, toolRes, availableTools, selectedToolId, onSelectTool, onRepairCurrentTool, onCloseFullScreen, onProgressStep, onStageComplete)
            DamageType.CALIB -> SpaceGyroSyncGame(item, activeTool, toolBroken, artRes, toolRes, availableTools, selectedToolId, onSelectTool, onRepairCurrentTool, onCloseFullScreen, onProgressStep, onStageComplete)
        }
    }
}

@Composable
private fun SpacePlasmaCleanGame(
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
    val dustSpots = remember(item.uid, item.activeDamage) {
        mutableStateListOf<Offset>().apply {
            val rnd = Random(item.uid.hashCode())
            repeat(totalSpots) {
                add(Offset(0.18f + rnd.nextFloat() * 0.64f, 0.20f + rnd.nextFloat() * 0.60f))
            }
        }
    }
    val particles = remember { mutableStateListOf<FxParticle>() }
    var beamPos by remember { mutableStateOf<Offset?>(null) }
    var combo by remember { mutableIntStateOf(1) }
    var lastHitTime by remember { mutableLongStateOf(0L) }
    var done by remember(item.uid, item.activeDamage) { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    val progress = 1f - (dustSpots.size / totalSpots.toFloat())

    LaunchedEffect(Unit) {
        while (!done) {
            delay(16L)
            for (i in particles.indices.reversed()) {
                val p = particles[i]
                if (p.life <= 0.05f) particles.removeAt(i)
                else particles[i] = p.copy(x = p.x + p.vx, y = p.y + p.vy, life = p.life - 0.05f)
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ModernMiniGameHud(
            title = "Плазменная продувка",
            subtitle = "Сдуйте космическую пыль потоком ионов (${totalSpots - dustSpots.size}/$totalSpots)",
            progress = progress,
            accent = Color(0xFF00E5FF),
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
                .background(Color(0xFF080E20))
                .border(1.5.dp, Color(0xFF00E5FF).copy(alpha = 0.45f), RoundedCornerShape(22.dp))
                .pointerInput(item.uid, done, toolBroken) {
                    if (done || toolBroken) return@pointerInput
                    detectDragGestures(
                        onDragEnd = { beamPos = null },
                        onDragCancel = { beamPos = null }
                    ) { change, _ ->
                        change.consume()
                        val pos = change.position
                        beamPos = pos
                        val nx = pos.x / size.width
                        val ny = pos.y / size.height
                        val hit = dustSpots.firstOrNull { hypot(it.x - nx, it.y - ny) < 0.14f }
                        if (hit != null) {
                            dustSpots.remove(hit)
                            val now = System.currentTimeMillis()
                            combo = if (now - lastHitTime < 450L) (combo + 1).coerceAtMost(5) else 1
                            lastHitTime = now
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            repeat(8) {
                                val ang = Random.nextFloat() * 6.28f
                                val spd = 3f + Random.nextFloat() * 7f
                                particles.add(FxParticle(pos.x, pos.y, cos(ang) * spd, sin(ang) * spd, 6f, Color(0xFF00E5FF)))
                            }
                            onProgressStep(activeTool.speedMultiplier * (1f + (combo - 1) * 0.08f))
                            if (dustSpots.isEmpty() && !done) {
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
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0xFF00E5FF).copy(alpha = 0.18f + progress * 0.2f), Color.Transparent),
                        center = center,
                        radius = size.minDimension * 0.45f
                    ),
                    radius = size.minDimension * 0.45f,
                    center = center
                )
                dustSpots.forEach { pt ->
                    val c = Offset(pt.x * size.width, pt.y * size.height)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFFB0BEC5).copy(alpha = 0.94f), Color(0xFF37474F).copy(alpha = 0f)),
                            center = c,
                            radius = 64f
                        ),
                        radius = 64f,
                        center = c
                    )
                }
                particles.forEach { p ->
                    drawCircle(p.color.copy(alpha = p.life), radius = p.radius * p.life, center = Offset(p.x, p.y))
                }
                beamPos?.let { pos ->
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFF00E5FF).copy(alpha = 0.75f), Color.Transparent),
                            center = pos,
                            radius = 96f
                        ),
                        radius = 96f,
                        center = pos
                    )
                    drawCircle(Color.White, radius = 14f, center = pos)
                }
            }
        }
    }
}

@Composable
private fun SpaceIonPolishGame(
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
    var polish by remember(item.uid, item.activeDamage) { mutableFloatStateOf(0f) }
    var touchPos by remember { mutableStateOf<Offset?>(null) }
    val sparks = remember { mutableStateListOf<FxParticle>() }
    var done by remember(item.uid, item.activeDamage) { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current

    LaunchedEffect(Unit) {
        while (!done) {
            delay(16L)
            for (i in sparks.indices.reversed()) {
                val p = sparks[i]
                if (p.life <= 0.05f) sparks.removeAt(i)
                else sparks[i] = p.copy(x = p.x + p.vx, y = p.y + p.vy, life = p.life - 0.06f)
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ModernMiniGameHud(
            title = "Ионная полировка",
            subtitle = "Полируйте корпус до зеркального блеска (${(polish * 100).roundToInt()}%)",
            progress = polish,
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

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(Color(0xFF080E20))
                .border(1.5.dp, Color(0xFFFFD54F).copy(alpha = 0.45f), RoundedCornerShape(22.dp))
                .pointerInput(item.uid, done, toolBroken) {
                    if (done || toolBroken) return@pointerInput
                    var acc = 0f
                    detectDragGestures(
                        onDragEnd = { touchPos = null },
                        onDragCancel = { touchPos = null }
                    ) { change, drag ->
                        change.consume()
                        val pos = change.position
                        touchPos = pos
                        acc += drag.getDistance()
                        if (Random.nextFloat() < 0.55f) {
                            val ang = Random.nextFloat() * 6.28f
                            sparks.add(FxParticle(pos.x, pos.y, cos(ang) * 6f, sin(ang) * 6f, 5.5f, Color(0xFFFFD54F)))
                        }
                        if (acc >= 34f) {
                            acc = 0f
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            polish = (polish + 0.05f * activeTool.speedMultiplier).coerceIn(0f, 1f)
                            onProgressStep(activeTool.speedMultiplier)
                            if (polish >= 1f && !done) {
                                done = true
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onStageComplete()
                            }
                        }
                    }
                }
        ) {
            if (artRes != 0) {
                Image(painter = painterResource(artRes), contentDescription = null, modifier = Modifier.size(240.dp))
            }
            Canvas(modifier = Modifier.fillMaxSize()) {
                val r = size.minDimension * 0.36f
                drawCircle(
                    color = Color(0xFFFF6D00).copy(alpha = (1f - polish) * 0.48f),
                    radius = r,
                    style = Stroke(width = 34f)
                )
                drawArc(
                    color = Color(0xFFFFD54F),
                    startAngle = -90f,
                    sweepAngle = 360f * polish,
                    useCenter = false,
                    topLeft = Offset(center.x - r, center.y - r),
                    size = Size(r * 2, r * 2),
                    style = Stroke(width = 16f, cap = StrokeCap.Round)
                )
                sparks.forEach { p ->
                    drawCircle(p.color.copy(alpha = p.life), radius = p.radius, center = Offset(p.x, p.y))
                }
                touchPos?.let { p ->
                    drawCircle(Color(0xFFFFD54F).copy(alpha = 0.5f), radius = 52f, center = p)
                }
            }
        }
    }
}

@Composable
private fun SpaceLaserPrismGame(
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
    val angles = remember(item.uid, item.activeDamage) { mutableStateListOf(90, 180, 270, 90) }
    var done by remember(item.uid, item.activeDamage) { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    val alignedCount = angles.count { it % 360 == 0 }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ModernMiniGameHud(
            title = "Оптическая матрица",
            subtitle = "Выстройте все 4 луча в единый канал ($alignedCount/4)",
            progress = alignedCount / 4f,
            accent = Color(0xFFE040FB),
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
                .background(Color(0xFF080E20))
                .border(1.5.dp, Color(0xFFE040FB).copy(alpha = 0.45f), RoundedCornerShape(22.dp))
                .padding(14.dp)
        ) {
            if (artRes != 0) {
                Image(
                    painter = painterResource(artRes),
                    contentDescription = null,
                    modifier = Modifier.size(210.dp),
                    alpha = 0.25f + (alignedCount / 4f) * 0.55f
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                angles.forEachIndexed { idx, deg ->
                    val ok = deg % 360 == 0
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(175.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (ok) Color(0xFF281245).copy(alpha = 0.88f) else Color(0xFF101935).copy(alpha = 0.88f))
                            .border(
                                width = 2.dp,
                                color = if (ok) Color(0xFF69F0AE) else Color(0xFFE040FB).copy(alpha = 0.65f),
                                shape = RoundedCornerShape(16.dp)
                            )
                            .clickable(enabled = !done && !toolBroken) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                angles[idx] = (deg + 90) % 360
                                onProgressStep(activeTool.speedMultiplier * 0.6f)
                                if (angles.all { it % 360 == 0 } && !done) {
                                    done = true
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onStageComplete()
                                }
                            }
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            rotate(deg.toFloat()) {
                                drawLine(
                                    color = (if (ok) Color(0xFF69F0AE) else Color(0xFFE040FB)).copy(alpha = 0.35f),
                                    start = Offset(0f, center.y),
                                    end = Offset(size.width, center.y),
                                    strokeWidth = 28f,
                                    cap = StrokeCap.Round
                                )
                                drawLine(
                                    color = if (ok) Color(0xFF69F0AE) else Color(0xFFE040FB),
                                    start = Offset(0f, center.y),
                                    end = Offset(size.width, center.y),
                                    strokeWidth = 12f,
                                    cap = StrokeCap.Round
                                )
                                drawCircle(color = Color.White, radius = 16f, center = center)
                            }
                        }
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
            Offset(0.16f, 0.72f),
            Offset(0.32f, 0.48f),
            Offset(0.45f, 0.28f),
            Offset(0.58f, 0.52f),
            Offset(0.70f, 0.74f),
            Offset(0.84f, 0.34f)
        )
    }
    var weldedIndex by remember(item.uid, item.activeDamage) { mutableIntStateOf(0) }
    var laserPos by remember { mutableStateOf<Offset?>(null) }
    val sparks = remember { mutableStateListOf<FxParticle>() }
    var done by remember(item.uid, item.activeDamage) { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    val progress = weldedIndex / (nodes.size - 1).toFloat()

    LaunchedEffect(Unit) {
        while (!done) {
            delay(16L)
            for (i in sparks.indices.reversed()) {
                val p = sparks[i]
                if (p.life <= 0.05f) sparks.removeAt(i)
                else sparks[i] = p.copy(x = p.x + p.vx, y = p.y + p.vy + 0.3f, life = p.life - 0.05f)
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ModernMiniGameHud(
            title = "Лазерная сварка",
            subtitle = "Ведите лазер по разлому от точки к точке (${(progress * 100).roundToInt()}%)",
            progress = progress,
            accent = Color(0xFF00E5FF),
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
                .background(Color(0xFF080E20))
                .border(1.5.dp, Color(0xFF00E5FF).copy(alpha = 0.45f), RoundedCornerShape(22.dp))
                .pointerInput(item.uid, done, toolBroken) {
                    if (done || toolBroken) return@pointerInput
                    detectDragGestures(
                        onDragEnd = { laserPos = null },
                        onDragCancel = { laserPos = null }
                    ) { change, _ ->
                        change.consume()
                        val pos = change.position
                        laserPos = pos
                        val nx = pos.x / size.width
                        val ny = pos.y / size.height
                        val targetNode = nodes.getOrNull(weldedIndex + 1)
                        if (targetNode != null && hypot(targetNode.x - nx, targetNode.y - ny) < 0.13f) {
                            weldedIndex += 1
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            repeat(12) {
                                val ang = Random.nextFloat() * 6.28f
                                val spd = 3f + Random.nextFloat() * 7f
                                sparks.add(FxParticle(pos.x, pos.y, cos(ang) * spd, sin(ang) * spd, 6f, Color(0xFF00E5FF)))
                            }
                            onProgressStep(activeTool.speedMultiplier * 1.15f)
                            if (weldedIndex >= nodes.size - 1 && !done) {
                                done = true
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onStageComplete()
                            }
                        }
                    }
                }
        ) {
            if (artRes != 0) {
                Image(painter = painterResource(artRes), contentDescription = null, modifier = Modifier.size(235.dp), alpha = 0.55f)
            }
            Canvas(Modifier.fillMaxSize()) {
                for (i in 0 until nodes.size - 1) {
                    val p1 = Offset(nodes[i].x * size.width, nodes[i].y * size.height)
                    val p2 = Offset(nodes[i + 1].x * size.width, nodes[i + 1].y * size.height)
                    val isWelded = i < weldedIndex
                    drawLine(
                        color = if (isWelded) Color(0xFF00E5FF) else Color(0xFFFF1744).copy(alpha = 0.85f),
                        start = p1,
                        end = p2,
                        strokeWidth = if (isWelded) 16f else 12f,
                        cap = StrokeCap.Round
                    )
                }
                nodes.getOrNull(weldedIndex + 1)?.let { next ->
                    val c = Offset(next.x * size.width, next.y * size.height)
                    drawCircle(Color(0xFF00E5FF).copy(alpha = 0.4f), radius = 40f, center = c)
                    drawCircle(Color.White, radius = 14f, center = c)
                }
                sparks.forEach { p ->
                    drawCircle(p.color.copy(alpha = p.life), radius = p.radius, center = Offset(p.x, p.y))
                }
                laserPos?.let { p ->
                    drawCircle(Color(0xFF00E5FF).copy(alpha = 0.6f), radius = 46f, center = p)
                    drawCircle(Color.White, radius = 12f, center = p)
                }
            }
        }
    }
}

@Composable
private fun SpaceGyroSyncGame(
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
    var cursor by remember(item.uid, item.activeDamage) { mutableFloatStateOf(0.15f) }
    var hold by remember(item.uid, item.activeDamage) { mutableFloatStateOf(0f) }
    var done by remember(item.uid, item.activeDamage) { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    val inZone = abs(cursor - 0.5f) <= 0.11f

    LaunchedEffect(item.uid, done, toolBroken) {
        if (done || toolBroken) return@LaunchedEffect
        while (!done) {
            delay(45L)
            if (abs(cursor - 0.5f) <= 0.11f) {
                hold = (hold + 0.045f * activeTool.speedMultiplier).coerceIn(0f, 1f)
                if (hold >= 1f && !done) {
                    done = true
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onProgressStep(activeTool.speedMultiplier)
                    onStageComplete()
                }
            } else {
                hold = (hold - 0.018f).coerceAtLeast(0f)
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ModernMiniGameHud(
            title = "Орбитальный гироскоп",
            subtitle = "Удерживайте контуры в резонансе (${(hold * 100).roundToInt()}%)",
            progress = hold,
            accent = Color(0xFF69F0AE),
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
                .background(Color(0xFF080E20))
                .border(1.5.dp, Color(0xFF69F0AE).copy(alpha = 0.45f), RoundedCornerShape(22.dp))
        ) {
            if (artRes != 0) {
                Image(painter = painterResource(artRes), contentDescription = null, modifier = Modifier.size(160.dp))
            }
            Canvas(modifier = Modifier.fillMaxSize()) {
                val baseR = size.minDimension * 0.36f
                val userR = baseR * (0.55f + cursor * 0.9f)
                drawCircle(
                    color = Color(0xFF69F0AE).copy(alpha = 0.35f),
                    radius = baseR,
                    style = Stroke(width = 22f)
                )
                drawCircle(
                    color = if (inZone) Color(0xFF69F0AE) else Color(0xFFFFD54F),
                    radius = userR,
                    style = Stroke(width = 12f)
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF0B1326))
                .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(16.dp))
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Slider(
                value = cursor,
                onValueChange = { if (!done && !toolBroken) cursor = it },
                colors = SliderDefaults.colors(
                    thumbColor = if (inZone) Color(0xFF69F0AE) else Color(0xFFFFD54F),
                    activeTrackColor = if (inZone) Color(0xFF69F0AE) else Color(0xFFFFD54F)
                )
            )
        }
    }
}
