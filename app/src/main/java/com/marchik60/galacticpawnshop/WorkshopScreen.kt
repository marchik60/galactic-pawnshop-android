package com.marchik60.galacticpawnshop

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun WorkshopTab(
    state: GameState,
    location: LocationSpec,
    selectedItem: RepairItemInstance?,
    selectedToolId: String,
    revisionKey: Int,
    onSelectItem: (String) -> Unit,
    onSelectTool: (DamageType, String) -> Unit,
    onProgressStep: (String, Float) -> Unit,
    onStageComplete: (String) -> Unit,
    onOpenToolRepair: (OwnedToolState) -> Unit,
    onGoToToolsTab: () -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0B1328).copy(alpha = 0.88f)),
                border = BorderStroke(1.dp, Color(0xFF00E5FF).copy(alpha = 0.35f)),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(
                        text = "🛠️ ОЧЕРЕДЬ РЕСТАВРАЦИИ (${state.inventory.size})",
                        color = Color(0xFF00E5FF),
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    if (state.inventory.isEmpty()) {
                        Text(
                            text = "Нет артефактов для ремонта. Купите у посетителей или найдите на свалке!",
                            color = Color(0xFF90A4AE),
                            fontSize = 11.sp
                        )
                    } else {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(state.inventory, key = { it.uid }) { item ->
                                val isSelected = selectedItem?.uid == item.uid
                                Card(
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isSelected) Color(0xFF173163) else Color(0xFF0E1833)
                                    ),
                                    border = BorderStroke(
                                        width = if (isSelected) 2.dp else 1.dp,
                                        color = if (item.isCompleted) Color(0xFF69F0AE) else if (isSelected) Color(0xFF00E5FF) else Color.White.copy(alpha = 0.2f)
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .width(126.dp)
                                        .clickable { onSelectItem(item.uid) }
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.padding(8.dp)
                                    ) {
                                        ArtifactThumbnail(drawableName = item.artifact.drawableName, size = 48)
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = item.artifact.name,
                                            color = Color.White,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (item.isCompleted) "Готов 100%" else "${item.conditionPercent}%",
                                            color = if (item.isCompleted) Color(0xFF69F0AE) else Color(0xFFFFAB40),
                                            fontSize = 10.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (selectedItem != null) {
            val reqDamage = selectedItem.activeDamage
            val hackTool = GameCatalog.getHackToolFor(reqDamage, state.currentLocationId)
            val ownedMatching = state.ownedTools.filter { it.spec.damageType == reqDamage }
            val activeOwned = ownedMatching.firstOrNull { it.spec.id == selectedToolId }
            val activeSpec = activeOwned?.spec ?: hackTool
            val isToolBroken = activeOwned != null && !activeSpec.isInfinite && activeOwned.durability <= 0

            val availableToolsForDamage: List<Pair<ToolSpec, OwnedToolState?>> = buildList {
                add(hackTool to null)
                ownedMatching.forEach { owned -> add(owned.spec to owned) }
            }

            item {
                RealisticWorkbenchStage(
                    item = selectedItem,
                    locationId = state.currentLocationId,
                    activeTool = activeSpec,
                    toolBroken = isToolBroken,
                    availableTools = availableToolsForDamage,
                    selectedToolId = activeSpec.id,
                    onSelectTool = { chosenId -> onSelectTool(reqDamage, chosenId) },
                    onRepairCurrentTool = if (isToolBroken && activeOwned != null) {
                        { onOpenToolRepair(activeOwned) }
                    } else null,
                    revisionKey = revisionKey,
                    onProgressStep = { speedMult -> onProgressStep(selectedItem.uid, speedMult) },
                    onStageComplete = { onStageComplete(selectedItem.uid) }
                )
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF0B1328).copy(alpha = 0.9f)),
                    border = BorderStroke(1.dp, Color(0xFFFFD54F).copy(alpha = 0.4f)),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "ИНСТРУМЕНТЫ: ${reqDamage.categoryTitle.uppercase()}",
                                color = Color(0xFFFFD54F),
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 11.sp
                            )
                            Spacer(modifier = Modifier.weight(1f))
                            Text(
                                text = "+ Купить в магазине",
                                color = Color(0xFF00E5FF),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.clickable { onGoToToolsTab() }
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        ToolOptionRow(
                            spec = hackTool,
                            durabilityText = "Бесконечно (Кустарный режим: -28% цены, риск полиции)",
                            isSelected = activeSpec.id == hackTool.id,
                            isBroken = false,
                            onSelect = { onSelectTool(reqDamage, hackTool.id) },
                            onRepairTool = null
                        )

                        ownedMatching.forEach { owned ->
                            Spacer(modifier = Modifier.height(6.dp))
                            val broken = !owned.spec.isInfinite && owned.durability <= 0
                            ToolOptionRow(
                                spec = owned.spec,
                                durabilityText = if (owned.spec.isInfinite) "Прочность: ∞ (Идеально)" else "Прочность: ${owned.durability}/${owned.spec.maxDurability}",
                                isSelected = activeSpec.id == owned.spec.id,
                                isBroken = broken,
                                onSelect = { onSelectTool(reqDamage, owned.spec.id) },
                                onRepairTool = if (broken) { { onOpenToolRepair(owned) } } else null
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ToolOptionRow(
    spec: ToolSpec,
    durabilityText: String,
    isSelected: Boolean,
    isBroken: Boolean,
    onSelect: () -> Unit,
    onRepairTool: (() -> Unit)?
) {
    val resId = rememberDrawableRes(spec.drawableName)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (isSelected) Color(0xFF162C58) else Color(0xFF0F1933))
            .border(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = if (isBroken) Color(0xFFFF5252) else if (isSelected) Color(0xFF00E5FF) else Color.White.copy(alpha = 0.15f),
                shape = RoundedCornerShape(10.dp)
            )
            .clickable { onSelect() }
            .padding(8.dp)
    ) {
        if (resId != 0) {
            Image(
                painter = painterResource(id = resId),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(36.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "${spec.name} (x${spec.speedMultiplier})",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            )
            Text(
                text = durabilityText,
                color = if (isBroken) Color(0xFFFF5252) else Color(0xFF80D8FF),
                fontSize = 10.sp
            )
        }
        if (onRepairTool != null) {
            Button(
                onClick = onRepairTool,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF5252)),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                modifier = Modifier.height(30.dp)
            ) {
                Text("ПОЧИНИТЬ", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 10.sp)
            }
        } else if (isSelected) {
            Text("ВЫБРАН", color = Color(0xFF69F0AE), fontWeight = FontWeight.ExtraBold, fontSize = 10.sp)
        }
    }
}

@Composable
fun ToolsCatalogTab(
    state: GameState,
    onBuyTool: (ToolSpec) -> Unit,
    onOpenToolRepair: (OwnedToolState) -> Unit
) {
    val sectorTools = GameCatalog.getToolsForLocation(state.currentLocationId)

    LazyColumn(
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Text(
                text = "🛠️ ОБОРУДОВАНИЕ СЕКТОРА",
                color = Color(0xFFFFD54F),
                fontWeight = FontWeight.Black,
                fontSize = 14.sp
            )
            Text(
                text = "Качественные инструменты дают высокую скорость работы и чистую репутацию без внимания полиции.",
                color = Color(0xFFB0BEC5),
                fontSize = 11.sp
            )
        }

        items(sectorTools, key = { it.id }) { spec ->
            val owned = state.ownedTools.firstOrNull { it.spec.id == spec.id }
            val resId = rememberDrawableRes(spec.drawableName)
            val isBroken = owned != null && !spec.isInfinite && owned.durability <= 0

            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0D162E).copy(alpha = 0.9f)),
                border = BorderStroke(
                    1.dp,
                    if (isBroken) Color(0xFFFF5252) else if (owned != null) Color(0xFF69F0AE) else Color(0xFF00E5FF).copy(alpha = 0.35f)
                ),
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(10.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF142244))
                    ) {
                        if (resId != 0) {
                            Image(
                                painter = painterResource(id = resId),
                                contentDescription = null,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(6.dp)
                            )
                        } else {
                            Text("🔧", fontSize = 26.sp)
                        }
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(spec.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text(
                            text = "Тип: ${spec.damageType.categoryTitle} • Скорость x${spec.speedMultiplier}",
                            color = Color(0xFF80D8FF),
                            fontSize = 11.sp
                        )
                        val durLabel = when {
                            owned == null -> if (spec.isInfinite) "Ресурс: Бесконечный" else "Ресурс: ${spec.maxDurability} ед."
                            spec.isInfinite -> "В наличии (∞)"
                            else -> "Прочность: ${owned.durability}/${spec.maxDurability}"
                        }
                        Text(
                            text = durLabel,
                            color = if (isBroken) Color(0xFFFF5252) else Color(0xFF69F0AE),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    if (owned == null) {
                        val canBuy = if (spec.costCrystals > 0) state.crystals >= spec.costCrystals else state.credits >= spec.costCredits
                        val priceLabel = if (spec.costCrystals > 0) "${spec.costCrystals} 💎" else "${spec.costCredits} Cr"
                        Tactile3DButton(
                            text = priceLabel,
                            topColor = if (spec.costCrystals > 0) Color(0xFFE040FB) else Color(0xFF00E5FF),
                            bottomColor = if (spec.costCrystals > 0) Color(0xFF8E24AA) else Color(0xFF00838F),
                            rimColor = if (spec.costCrystals > 0) Color(0xFF4A148C) else Color(0xFF004D40),
                            textColor = if (spec.costCrystals > 0) Color.White else Color(0xFF04101C),
                            enabled = canBuy,
                            height = 36.dp,
                            fontSize = 11.sp,
                            modifier = Modifier.width(96.dp),
                            onClick = { onBuyTool(spec) }
                        )
                    } else if (isBroken) {
                        Tactile3DButton(
                            text = "ПОЧИНИТЬ",
                            topColor = Color(0xFFFF5252),
                            bottomColor = Color(0xFFC62828),
                            rimColor = Color(0xFF8E0000),
                            textColor = Color.White,
                            height = 36.dp,
                            fontSize = 10.sp,
                            modifier = Modifier.width(96.dp),
                            onClick = { onOpenToolRepair(owned) }
                        )
                    } else {
                        Text("КУПЛЕНО", color = Color(0xFF69F0AE), fontWeight = FontWeight.ExtraBold, fontSize = 11.sp)
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(14.dp)) }
    }
}
