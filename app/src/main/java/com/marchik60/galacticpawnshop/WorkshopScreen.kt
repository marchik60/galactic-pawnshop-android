package com.marchik60.galacticpawnshop

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun WorkshopScreen(
    gameState: GameState,
    location: LocationSpec,
    selectedItem: OwnedArtifact?,
    onSelectItem: (OwnedArtifact) -> Unit,
    onOpenWarehouse: () -> Unit,
    onApplyToolStage: (OwnedArtifact, ToolSpec, Boolean) -> Unit,
    onCompleteStageResult: (OwnedArtifact, ArtifactMinigameStage, Boolean, Int) -> Unit,
    onRefillEnergyCredits: () -> Unit,
    onRefillEnergyAd: () -> Unit
) {
    var hackModeEnabled by remember { mutableStateOf(false) }

    val inf = rememberInfiniteTransition(label = "bench_idle")
    val itemFloat by inf.animateFloat(
        initialValue = -5.5f,
        targetValue = 5.5f,
        animationSpec = infiniteRepeatable(tween(1800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "float"
    )
    val scannerAngle by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(7500, easing = LinearEasing), RepeatMode.Restart),
        label = "scanner_ring"
    )

    val sectorTools = remember(location.id, gameState.toolLevels) {
        GameCatalog.getToolsForLocation(location.id, gameState.toolLevels)
    }
    val hackTools = remember { GameCatalog.getHackTools() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        // Лента предметов со склада для быстрого переключения на верстаке
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .clip(RoundedCornerShape(11.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFF1A3463), Color(0xFF0E1D3B))))
                    .border(1.dp, Color(0xFF00E5FF).copy(alpha = 0.7f), RoundedCornerShape(11.dp))
                    .springPressScale { onOpenWarehouse() }
                    .padding(horizontal = 10.dp, vertical = 7.dp)
            ) {
                Text(
                    text = "📦 Склад (${gameState.inventory.size})",
                    color = Color(0xFF80D8FF),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black
                )
            }

            gameState.inventory.forEach { item ->
                val isSel = item.uid == selectedItem?.uid
                val borderCol = when {
                    isSel -> Color(0xFFFFD54F)
                    item.needsRepair -> Color(0xFFFF7043)
                    else -> Color(0xFF69F0AE)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(11.dp))
                        .background(if (isSel) Color(0xFF1E325C) else Color(0xFF0D172E).copy(alpha = 0.92f))
                        .border(if (isSel) 1.5.dp else 1.dp, borderCol, RoundedCornerShape(11.dp))
                        .springPressScale { onSelectItem(item) }
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                ) {
                    ArtifactThumbnail(drawableName = item.spec.drawableName, size = 24)
                    Spacer(modifier = Modifier.width(6.dp))
                    Column {
                        Text(
                            text = item.spec.name,
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 96.dp)
                        )
                        Text(
                            text = "${item.conditionPercent}%",
                            color = borderCol,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        if (selectedItem == null) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFF0A1328).copy(alpha = 0.86f))
                    .border(1.dp, Color(0xFF00E5FF).copy(alpha = 0.35f), RoundedCornerShape(20.dp))
                    .padding(20.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("🔧", fontSize = 44.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "ВЕРСТАК СВОБОДЕН",
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Black
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Купите повреждённый артефакт у посетителя или найдите его на свалке, чтобы провести реставрацию.",
                        color = Color(0xFFB0BEC5),
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            val isPerfect = !selectedItem.needsRepair
            val benchAccent = when {
                isPerfect -> Color(0xFF69F0AE)
                hackModeEnabled -> Color(0xFFFF9100)
                else -> Color(0xFF00E5FF)
            }

            // Основной стол реставрации с голографическим подиумом и переливом рамки
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0xFF0D1833).copy(alpha = 0.86f),
                                Color(0xFF060C1C).copy(alpha = 0.94f)
                            )
                        )
                    )
                    .shimmerBorderCard(
                        borderColor = benchAccent,
                        cornerRadius = 20.dp,
                        borderWidth = 1.6.dp,
                        active = isPerfect
                    )
                    .padding(12.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = selectedItem.spec.name,
                                    color = Color.White,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Black,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (selectedItem.isHackRepaired) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "⚠️ ХАЛТУРА",
                                        color = Color(0xFFFF9100),
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Black,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(Color(0xFFFF9100).copy(alpha = 0.2f))
                                            .padding(horizontal = 5.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = "Оценка: ~${GameCatalog.estimateSellValue(selectedItem)} Cr • Состояние: ${selectedItem.conditionPercent}%",
                                color = Color(0xFF80D8FF),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        // Переключатель режима: Профи / Кустарный ремонт
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (hackModeEnabled) Color(0xFF3E1F0D) else Color(0xFF102847))
                                .border(
                                    1.dp,
                                    if (hackModeEnabled) Color(0xFFFF9100) else Color(0xFF00E5FF),
                                    RoundedCornerShape(10.dp)
                                )
                                .springPressScale { hackModeEnabled = !hackModeEnabled }
                                .padding(horizontal = 9.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = if (hackModeEnabled) "🔥 Халтура" else "🛡️ Профи",
                                color = if (hackModeEnabled) Color(0xFFFFB74D) else Color(0xFF00E5FF),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }

                    // Центральный 2D/3D-холст с голографическими кольцами сканера и слоями повреждений
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val cx = size.width / 2f
                            val cy = size.height * 0.78f
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(benchAccent.copy(alpha = 0.24f), Color.Transparent),
                                    center = Offset(cx, size.height * 0.5f),
                                    radius = size.minDimension * 0.48f
                                ),
                                radius = size.minDimension * 0.48f,
                                center = Offset(cx, size.height * 0.5f)
                            )
                            // Эллипс голографического стола
                            drawOval(
                                color = benchAccent.copy(alpha = 0.45f),
                                topLeft = Offset(cx - 105.dp.toPx(), cy - 18.dp.toPx()),
                                size = Size(210.dp.toPx(), 36.dp.toPx()),
                                style = Stroke(width = 2.dp.toPx())
                            )
                            drawArc(
                                color = Color(0xFFFFD54F).copy(alpha = 0.75f),
                                startAngle = scannerAngle,
                                sweepAngle = 80f,
                                useCenter = false,
                                topLeft = Offset(cx - 90.dp.toPx(), cy - 14.dp.toPx()),
                                size = Size(180.dp.toPx(), 28.dp.toPx()),
                                style = Stroke(width = 2.5.dp.toPx())
                            )
                        }

                        Box(
                            modifier = Modifier
                                .graphicsLayer { translationY = itemFloat }
                                .fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            ArtifactWorkbenchVisual(
                                item = selectedItem,
                                modifier = Modifier.size(185.dp)
                            )
                        }

                        if (isPerfect) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .clip(RoundedCornerShape(50))
                                    .background(Color(0xFF00C853).copy(alpha = 0.28f))
                                    .shimmerBorderCard(Color(0xFF69F0AE), cornerRadius = 50.dp, borderWidth = 1.2.dp)
                                    .padding(horizontal = 14.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = "✨ ИДЕАЛЬНОЕ СОСТОЯНИЕ (100%)",
                                    color = Color(0xFF69F0AE),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }
                    }

                    // Бейджи активных повреждений
                    if (selectedItem.damages.isNotEmpty()) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                        ) {
                            selectedItem.damages.forEach { dmg ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xFFFF5252).copy(alpha = 0.22f))
                                        .border(1.dp, Color(0xFFFF5252).copy(alpha = 0.7f), RoundedCornerShape(8.dp))
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = "❗ ${dmg.label}",
                                        color = Color(0xFFFF8A80),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Пополнение энергии тактильными 3D-кнопками
            if (gameState.energy < 16) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp)
                ) {
                    Tactile3DButton(
                        text = "Заряд (${EconomyBalance.ENERGY_COST_PER_CR} Cr)",
                        icon = "⚡",
                        topColor = Color(0xFF40C4FF),
                        bottomColor = Color(0xFF0288D1),
                        rimColor = Color(0xFF01476E),
                        textColor = Color(0xFF040A14),
                        height = 36.dp,
                        fontSize = 11.sp,
                        modifier = Modifier.weight(1f),
                        onClick = onRefillEnergyCredits
                    )
                    Tactile3DButton(
                        text = "100% Заряд (Реклама)",
                        icon = "🎬",
                        topColor = Color(0xFF69F0AE),
                        bottomColor = Color(0xFF00C853),
                        rimColor = Color(0xFF004D25),
                        textColor = Color(0xFF040A14),
                        height = 36.dp,
                        fontSize = 11.sp,
                        modifier = Modifier.weight(1f),
                        onClick = onRefillEnergyAd
                    )
                }
            }

            // Панель инструментов с подсветкой подходящего инструмента
            val displayedTools = if (hackModeEnabled) hackTools else sectorTools
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                displayedTools.forEach { tool ->
                    val matchesDamage = selectedItem.damages.any { it in tool.fixesDamages }
                    val canUse = selectedItem.needsRepair
                    val cardBorder = when {
                        !canUse -> Color.White.copy(alpha = 0.14f)
                        matchesDamage -> Color(0xFF69F0AE)
                        hackModeEnabled -> Color(0xFFFF9100)
                        else -> Color(0xFF00E5FF).copy(alpha = 0.45f)
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(88.dp)
                            .shadow(if (matchesDamage && canUse) 8.dp else 2.dp, RoundedCornerShape(13.dp))
                            .clip(RoundedCornerShape(13.dp))
                            .background(
                                Brush.verticalGradient(
                                    if (matchesDamage && canUse) listOf(Color(0xFF154236), Color(0xFF0B241E))
                                    else listOf(Color(0xFF132244), Color(0xFF0A1328))
                                )
                            )
                            .shimmerBorderCard(
                                borderColor = cardBorder,
                                cornerRadius = 13.dp,
                                borderWidth = if (matchesDamage && canUse) 1.5.dp else 1.dp,
                                active = matchesDamage && canUse
                            )
                            .springPressScale(enabled = canUse) {
                                onApplyToolStage(selectedItem, tool, hackModeEnabled)
                            }
                            .padding(horizontal = 6.dp, vertical = 7.dp)
                    ) {
                        val toolRes = rememberDrawableRes(tool.drawableName)
                        if (toolRes != 0) {
                            Image(
                                painter = painterResource(id = toolRes),
                                contentDescription = tool.name,
                                modifier = Modifier.size(34.dp)
                            )
                        } else {
                            Text(if (hackModeEnabled) "🔥" else "🛠️", fontSize = 24.sp)
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = tool.name,
                            color = Color.White,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = if (hackModeEnabled) "4 ⚡ • Риск" else "8 ⚡ • Ур.${tool.tier}",
                            color = if (matchesDamage && canUse) Color(0xFF69F0AE) else Color(0xFF90A4AE),
                            fontSize = 8.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ToolsArsenalScreen(
    gameState: GameState,
    location: LocationSpec,
    onUpgradeTool: (ToolCategory, Int, Int) -> Unit
) {
    val sectorTools = remember(location.id, gameState.toolLevels) {
        GameCatalog.getToolsForLocation(location.id, gameState.toolLevels)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Brush.horizontalGradient(listOf(Color(0xFF102447), Color(0xFF0A142B))))
                .shimmerBorderCard(Color(0xFF69F0AE), cornerRadius = 16.dp, borderWidth = 1.2.dp)
                .padding(12.dp)
        ) {
            Column {
                Text(
                    text = "АРСЕНАЛ СЕКТОРА: ${location.name.uppercase()}",
                    color = Color(0xFF69F0AE),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Black
                )
                Text(
                    text = "Улучшайте все 8 категорий инструментов до 4-го ранга, чтобы ускорять реставрацию и повышать стоимость артефактов.",
                    color = Color(0xFFB0BEC5),
                    fontSize = 11.sp
                )
            }
        }

        sectorTools.forEach { tool ->
            val currentTier = gameState.toolLevels[tool.category] ?: 1
            val isMax = currentTier >= 4
            val upgradeCost = currentTier * 320

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(6.dp, RoundedCornerShape(15.dp))
                    .clip(RoundedCornerShape(15.dp))
                    .background(Brush.horizontalGradient(listOf(Color(0xFF122142), Color(0xFF0A1328))))
                    .shimmerBorderCard(
                        borderColor = if (isMax) Color(0xFFFFD54F) else Color(0xFF00E5FF),
                        cornerRadius = 15.dp,
                        borderWidth = 1.1.dp,
                        active = isMax
                    )
                    .padding(10.dp)
            ) {
                val resId = rememberDrawableRes(tool.drawableName)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF182C54))
                        .border(1.dp, Color(0xFF00E5FF).copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                ) {
                    if (resId != 0) {
                        Image(
                            painter = painterResource(id = resId),
                            contentDescription = tool.name,
                            modifier = Modifier.size(42.dp)
                        )
                    } else {
                        Text("🛠️", fontSize = 24.sp)
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tool.name,
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = "Ранг $currentTier / 4 • ${tool.description}",
                        color = Color(0xFF90CAF9),
                        fontSize = 10.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                if (isMax) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFFFFD54F).copy(alpha = 0.22f))
                            .border(1.dp, Color(0xFFFFD54F), RoundedCornerShape(10.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text("MAX", color = Color(0xFFFFD54F), fontSize = 11.sp, fontWeight = FontWeight.Black)
                    }
                } else {
                    Tactile3DButton(
                        text = "▲ $upgradeCost Cr",
                        topColor = Color(0xFF00E5FF),
                        bottomColor = Color(0xFF0091EA),
                        rimColor = Color(0xFF004C8C),
                        textColor = Color(0xFF040A14),
                        height = 36.dp,
                        fontSize = 11.sp,
                        modifier = Modifier.width(104.dp),
                        onClick = { onUpgradeTool(tool.category, currentTier + 1, upgradeCost) }
                    )
                }
            }
        }
    }
}

@Composable
fun ArtifactThumbnail(
    drawableName: String,
    size: Int
) {
    val resId = rememberDrawableRes(drawableName)
    if (resId != 0) {
        Image(
            painter = painterResource(id = resId),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(size.dp)
        )
    } else {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(size.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF1A2D54))
        ) {
            Text("📦", fontSize = (size * 0.55f).sp)
        }
    }
}
