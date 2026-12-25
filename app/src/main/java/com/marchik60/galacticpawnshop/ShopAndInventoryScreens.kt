package com.marchik60.galacticpawnshop

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
fun TopHudBar(
    state: GameState,
    location: LocationSpec,
    floatingEvents: List<FloatingRewardEvent>,
    onDismissFloating: (Long) -> Unit,
    onOpenBank: () -> Unit,
    onOpenSectors: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val expNeed = EconomyBalance.expNeededForLevel(state.level)
    val expFrac = (state.exp.toFloat() / expNeed).coerceIn(0f, 1f)

    Box(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF040814).copy(alpha = 0.94f), Color(0xFF081124).copy(alpha = 0.86f))
                    )
                )
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF102042),
                    border = BorderStroke(1.dp, if (state.isVip) Color(0xFFFFD54F) else Color(0xFF00E5FF)),
                    modifier = Modifier.clickable { onOpenBank() }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (state.isVip) "👑Ур.${state.level}" else "Ур.${state.level}",
                            color = if (state.isVip) Color(0xFFFFD54F) else Color(0xFF00E5FF),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 11.sp
                        )
                    }
                }

                ResourcePill(
                    icon = "🪙",
                    targetValue = state.credits,
                    color = Color(0xFFFFD54F),
                    onClick = onOpenBank
                )

                ResourcePill(
                    icon = "💎",
                    targetValue = state.crystals,
                    color = Color(0xFFE040FB),
                    onClick = onOpenBank
                )

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF111C35),
                    border = BorderStroke(1.dp, Color(0xFF40C4FF).copy(alpha = 0.5f)),
                    modifier = Modifier.clickable { onOpenBank() }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                    ) {
                        Text("⚡", fontSize = 11.sp)
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(
                            text = "${state.energy}/${state.maxEnergy}",
                            color = Color(0xFF80D8FF),
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF15284C),
                    border = BorderStroke(1.dp, Color(0xFF00E5FF).copy(alpha = 0.5f)),
                    modifier = Modifier.clickable { onOpenSectors() }
                ) {
                    Text(
                        text = "🌌",
                        fontSize = 14.sp,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF11192E),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                    modifier = Modifier.clickable { onOpenSettings() }
                ) {
                    Text(
                        text = "⚙️",
                        fontSize = 14.sp,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(5.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = location.name,
                    color = Color(0xFFB3E5FC),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF162447))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(expFrac)
                            .background(Brush.horizontalGradient(listOf(Color(0xFF00E5FF), Color(0xFF69F0AE))))
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text("${state.exp}/$expNeed XP", color = Color(0xFF90CAF9), fontSize = 9.sp)
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .offset(y = 26.dp)
        ) {
            floatingEvents.takeLast(2).forEach { ev ->
                FloatingRewardChip(event = ev, onDone = { onDismissFloating(ev.id) })
            }
        }
    }
}

@Composable
private fun ResourcePill(icon: String, targetValue: Int, color: Color, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color(0xFF111C35),
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f)),
        modifier = Modifier.clickable { onClick() }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
        ) {
            Text(icon, fontSize = 11.sp)
            Spacer(modifier = Modifier.width(3.dp))
            AnimatedCounterText(
                targetValue = targetValue,
                color = color,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

@Composable
private fun FloatingRewardChip(event: FloatingRewardEvent, onDone: () -> Unit) {
    LaunchedEffect(event.id) {
        delay(1500L)
        onDone()
    }
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color(0xFF0A1428).copy(alpha = 0.96f),
        border = BorderStroke(1.5.dp, event.color),
        modifier = Modifier.padding(vertical = 2.dp)
    ) {
        Text(
            text = event.text,
            color = event.color,
            fontWeight = FontWeight.Black,
            fontSize = 11.sp,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun ShopHallTab(
    state: GameState,
    location: LocationSpec,
    maxSlots: Int,
    maxListings: Int,
    onVisitorDeal: (HallVisitor, Int) -> Unit,
    onVisitorLeave: (HallVisitor, Boolean) -> Unit,
    onRemoveListing: (ShopListing) -> Unit,
    onSelectForWorkshop: (RepairItemInstance) -> Unit,
    onOpenListDialog: (RepairItemInstance) -> Unit,
    onQuickScrap: (RepairItemInstance) -> Unit,
    onOpenScavenge: () -> Unit,
    onBuyEnergyWithCredits: () -> Unit,
    onWatchEnergyAd: () -> Unit
) {
    val maxVis = EconomyBalance.getMaxVisitors(state.isVip)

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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp)
                ) {
                    Tactile3DButton(
                        text = "СВАЛКА (-2⚡)",
                        icon = "🛸",
                        topColor = Color(0xFF00E5FF),
                        bottomColor = Color(0xFF00838F),
                        rimColor = Color(0xFF004D40),
                        textColor = Color(0xFF04101C),
                        enabled = state.energy >= 2,
                        height = 38.dp,
                        fontSize = 11.sp,
                        modifier = Modifier.weight(1.25f),
                        onClick = onOpenScavenge
                    )
                    Tactile3DButton(
                        text = "+3⚡ (${EconomyBalance.ENERGY_COST_PER_CR}Cr)",
                        topColor = Color(0xFF1E3A6D),
                        bottomColor = Color(0xFF112347),
                        rimColor = Color(0xFF081229),
                        textColor = Color(0xFF80D8FF),
                        enabled = state.credits >= EconomyBalance.ENERGY_COST_PER_CR && state.energy < state.maxEnergy,
                        height = 38.dp,
                        fontSize = 10.sp,
                        modifier = Modifier.weight(1f),
                        onClick = onBuyEnergyWithCredits
                    )
                    Tactile3DButton(
                        text = "+5⚡",
                        icon = "📺",
                        topColor = Color(0xFFFFD54F),
                        bottomColor = Color(0xFFFF8F00),
                        rimColor = Color(0xFFE65100),
                        textColor = Color(0xFF1A0F00),
                        height = 38.dp,
                        fontSize = 11.sp,
                        modifier = Modifier.weight(0.75f),
                        onClick = onWatchEnergyAd
                    )
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0B1328).copy(alpha = 0.88f)),
                border = BorderStroke(1.dp, Color(0xFFFFD54F).copy(alpha = 0.4f)),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "✨ ВИТРИНА ЛАВКИ (${state.listings.size}/$maxListings)",
                            color = Color(0xFFFFD54F),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.sp
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        Text("Авто-продажа активна", color = Color(0xFF69F0AE), fontSize = 10.sp)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    if (state.listings.isEmpty()) {
                        Text(
                            text = "Витрина пуста. Отремонтируйте артефакт в мастерской и выставьте на продажу!",
                            color = Color(0xFF90A4AE),
                            fontSize = 11.sp
                        )
                    } else {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(state.listings, key = { it.uid }) { listing ->
                                HoloShowcaseCapsule(
                                    listing = listing,
                                    onRemove = { onRemoveListing(listing) }
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 2.dp)) {
                Text(
                    text = "👽 ПОСЕТИТЕЛИ В ЗАЛЕ (${state.visitors.size}/$maxVis)",
                    color = Color(0xFF00E5FF),
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 12.sp
                )
            }
        }

        if (state.visitors.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF0B1328).copy(alpha = 0.8f)),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f)),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        text = "Ожидаем новых клиентов у стойки... Проверьте витрину или сходите на свалку!",
                        color = Color(0xFFB0BEC5),
                        fontSize = 12.sp,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        } else {
            items(state.visitors, key = { it.uid }) { visitor ->
                VisitorCard(
                    visitor = visitor,
                    isVip = state.isVip,
                    listings = state.listings,
                    onDeal = { finalPrice -> onVisitorDeal(visitor, finalPrice) },
                    onReject = { angry -> onVisitorLeave(visitor, angry) }
                )
            }
        }

        item {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                Text(
                    text = "📦 СКЛАД АРТЕФАКТОВ (${state.inventory.size}/$maxSlots)",
                    color = Color(0xFF80D8FF),
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 12.sp
                )
            }
        }

        if (state.inventory.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF0B1328).copy(alpha = 0.78f)),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f)),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        text = "На складе пока пусто. Выкупите товар у посетителей или найдите на свалке.",
                        color = Color(0xFF90A4AE),
                        fontSize = 12.sp,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        } else {
            items(state.inventory, key = { it.uid }) { item ->
                InventoryItemCard(
                    item = item,
                    locationId = state.currentLocationId,
                    canList = state.listings.size < maxListings,
                    onRepair = { onSelectForWorkshop(item) },
                    onList = { onOpenListDialog(item) },
                    onScrap = { onQuickScrap(item) }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(14.dp)) }
    }
}

@Composable
private fun VisitorCard(
    visitor: HallVisitor,
    isVip: Boolean,
    listings: List<ShopListing>,
    onDeal: (Int) -> Unit,
    onReject: (Boolean) -> Unit
) {
    val isSeller = visitor.type == VisitorType.REPAIR_ORDER
    val charRes = rememberDrawableRes(visitor.client.drawableName)
    val wantedListing = if (!isSeller) {
        listings.firstOrNull { it.uid == visitor.targetListingUid }
    } else null

    val initialPrice = if (isSeller) {
        ((visitor.minBudget + visitor.maxBudget) / 2).coerceAtLeast(20)
    } else {
        visitor.buyerOfferPrice.coerceAtLeast(20)
    }
    val minPrice = if (isSeller) (visitor.minBudget * 0.85f).toInt().coerceAtLeast(15)
    else (initialPrice * 0.85f).toInt().coerceAtLeast(15)
    val maxPrice = if (isSeller) (visitor.maxBudget * 1.15f).toInt().coerceAtLeast(minPrice + 10)
    else (initialPrice * 1.48f).toInt().coerceAtLeast(minPrice + 10)

    var proposedPrice by remember(visitor.uid) { mutableIntStateOf(initialPrice) }
    var haggleTries by remember(visitor.uid) { mutableIntStateOf(0) }
    var feedbackMsg by remember(visitor.uid) { mutableStateOf<String?>(null) }

    val dealSuccessRate = remember(proposedPrice, visitor.uid, isVip) {
        if (isSeller) {
            val ratio = proposedPrice.toFloat() / initialPrice.coerceAtLeast(1)
            when {
                ratio >= 0.96f -> 100
                ratio >= 0.86f -> if (isVip) 88 else 72
                ratio >= 0.76f -> if (isVip) 65 else 45
                else -> if (isVip) 35 else 20
            }
        } else {
            val ratio = proposedPrice.toFloat() / initialPrice.coerceAtLeast(1)
            val maxTol = EconomyBalance.getBuyerAskTolerance(visitor.client.trait, isVip)
            when {
                ratio <= 1.03f -> 100
                ratio <= maxTol * 0.92f -> 78
                ratio <= maxTol -> 48
                else -> 15
            }
        }
    }

    val accentColor = if (isSeller) Color(0xFF00E5FF) else Color(0xFF69F0AE)

    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0D162E).copy(alpha = 0.92f)),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .shimmerBorderCard(borderColor = accentColor, cornerRadius = 16.dp, borderWidth = 1.4.dp)
    ) {
        Column(modifier = Modifier.padding(11.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            Brush.radialGradient(
                                listOf(accentColor.copy(alpha = 0.28f), Color(0xFF060B17))
                            )
                        )
                        .border(1.5.dp, accentColor.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
                ) {
                    if (charRes != 0) {
                        Image(
                            painter = painterResource(id = charRes),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Text("👽", fontSize = 28.sp)
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(visitor.client.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("• ${visitor.client.trait}", color = Color(0xFFB0BEC5), fontSize = 10.sp)
                    }
                    Text(
                        text = if (isSeller) "Предлагает продать вам:" else "Хочет купить с витрины:",
                        color = accentColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    val itemTitle = if (isSeller) {
                        "${visitor.repairItem?.artifact?.name} (${visitor.repairItem?.conditionPercent}%)"
                    } else {
                        wantedListing?.customTitle ?: visitor.targetItemName ?: "Товар снят с витрины"
                    }
                    Text(itemTitle, color = Color(0xFFFFD54F), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }

                Column(horizontalAlignment = Alignment.End) {
                    val targetArt = visitor.repairItem?.artifact ?: wantedListing?.item?.artifact
                    if (targetArt != null) {
                        ArtifactThumbnail(drawableName = targetArt.drawableName, size = 42)
                    }
                }
            }

            if (isSeller && visitor.repairItem != null) {
                val estClean = visitor.repairItem.artifact.baseValue
                val dmgList = listOfNotNull(visitor.repairItem.activeDamage, visitor.repairItem.secondaryPending)
                val dmgText = dmgList.joinToString(", ") { it.categoryTitle }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF070D1D))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text("Поломки: $dmgText", color = Color(0xFFFF8A80), fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    Text("После ремонта: ~$estClean Cr", color = Color(0xFF69F0AE), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (isSeller) "Вы платите: $proposedPrice Cr" else "Вы просите: $proposedPrice Cr",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.weight(1f))
                val rateColor = when {
                    dealSuccessRate >= 75 -> Color(0xFF69F0AE)
                    dealSuccessRate >= 45 -> Color(0xFFFFD54F)
                    else -> Color(0xFFFF5252)
                }
                Text("Шанс сделки: $dealSuccessRate%", color = rateColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }

            Slider(
                value = proposedPrice.toFloat(),
                onValueChange = { proposedPrice = it.roundToInt() },
                valueRange = minPrice.toFloat()..maxPrice.toFloat(),
                colors = SliderDefaults.colors(
                    thumbColor = Color(0xFFFFD54F),
                    activeTrackColor = accentColor
                ),
                modifier = Modifier.height(28.dp)
            )

            feedbackMsg?.let { msg ->
                Text(msg, color = Color(0xFFFFAB40), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(4.dp))
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Tactile3DButton(
                    text = if (isSeller) "КУПИТЬ ($proposedPrice)" else "ПРОДАТЬ ($proposedPrice)",
                    topColor = if (isSeller) Color(0xFF00E5FF) else Color(0xFF69F0AE),
                    bottomColor = if (isSeller) Color(0xFF00838F) else Color(0xFF00A152),
                    rimColor = if (isSeller) Color(0xFF004D40) else Color(0xFF004D26),
                    textColor = Color(0xFF04101C),
                    enabled = isSeller || wantedListing != null,
                    height = 36.dp,
                    fontSize = 11.sp,
                    modifier = Modifier.weight(1.3f),
                    onClick = {
                        val roll = (1..100).random()
                        if (roll <= dealSuccessRate) {
                            onDeal(proposedPrice)
                        } else {
                            haggleTries++
                            if (haggleTries >= 2) {
                                onReject(true)
                            } else {
                                feedbackMsg = if (isSeller) "Слишком дёшево! Поднимите цену." else "Дороговато! Сделайте скидку."
                            }
                        }
                    }
                )
                Tactile3DButton(
                    text = "ОТКАЗ",
                    topColor = Color(0xFF455A64),
                    bottomColor = Color(0xFF263238),
                    rimColor = Color(0xFF102027),
                    textColor = Color(0xFFCFD8DC),
                    height = 36.dp,
                    fontSize = 11.sp,
                    modifier = Modifier.weight(0.7f),
                    onClick = { onReject(false) }
                )
            }
        }
    }
}

@Composable
private fun InventoryItemCard(
    item: RepairItemInstance,
    locationId: LocationId,
    canList: Boolean,
    onRepair: () -> Unit,
    onList: () -> Unit,
    onScrap: () -> Unit
) {
    val estValue = EconomyBalance.estimateArtifactValue(item)
    val cardAccent = if (item.isCompleted) Color(0xFF69F0AE) else Color(0xFF00E5FF)

    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0D162E).copy(alpha = 0.9f)),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .shimmerBorderCard(
                borderColor = cardAccent,
                cornerRadius = 14.dp,
                borderWidth = 1.2.dp,
                active = item.isCompleted
            )
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(10.dp)
        ) {
            ArtifactThumbnail(drawableName = item.artifact.drawableName, size = 56)
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(item.artifact.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                val statusText = if (item.isCompleted) {
                    if (item.usedHackJob) "Готов (кустарный ремонт)" else "Идеально отреставрирован!"
                } else {
                    "Этап: ${item.activeDamage.getLocalizedDamageTitle(locationId)} (${item.conditionPercent}%)"
                }
                Text(
                    text = statusText,
                    color = if (item.isCompleted) Color(0xFF69F0AE) else Color(0xFFFFAB40),
                    fontSize = 11.sp
                )
                Text("Оценка: ~$estValue Cr", color = Color(0xFFFFD54F), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }

            Column(verticalArrangement = Arrangement.spacedBy(5.dp), horizontalAlignment = Alignment.End) {
                if (!item.isCompleted) {
                    Tactile3DButton(
                        text = "ЧИНИТЬ",
                        icon = "🔧",
                        topColor = Color(0xFF00E5FF),
                        bottomColor = Color(0xFF00838F),
                        rimColor = Color(0xFF004D40),
                        textColor = Color(0xFF04101C),
                        height = 32.dp,
                        fontSize = 10.sp,
                        modifier = Modifier.width(114.dp),
                        onClick = onRepair
                    )
                } else {
                    Tactile3DButton(
                        text = "НА ВИТРИНУ",
                        icon = "✨",
                        topColor = Color(0xFFFFD54F),
                        bottomColor = Color(0xFFFF8F00),
                        rimColor = Color(0xFFE65100),
                        textColor = Color(0xFF1A0F00),
                        enabled = canList,
                        height = 32.dp,
                        fontSize = 10.sp,
                        modifier = Modifier.width(114.dp),
                        onClick = onList
                    )
                }
                Tactile3DButton(
                    text = "В утиль",
                    topColor = Color(0xFF37474F),
                    bottomColor = Color(0xFF263238),
                    rimColor = Color(0xFF102027),
                    textColor = Color(0xFFFF8A80),
                    height = 26.dp,
                    fontSize = 9.sp,
                    modifier = Modifier.width(114.dp),
                    onClick = onScrap
                )
            }
        }
    }
}

@Composable
fun ArtifactThumbnail(drawableName: String, size: Int) {
    val resId = rememberDrawableRes(drawableName)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(
                Brush.radialGradient(
                    listOf(Color(0xFF1C3568), Color(0xFF0B1328))
                )
            )
            .border(1.dp, Color(0xFF00E5FF).copy(alpha = 0.4f), RoundedCornerShape(10.dp))
    ) {
        if (resId != 0) {
            Image(
                painter = painterResource(id = resId),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(4.dp)
            )
        } else {
            Text("🔮", fontSize = (size / 2).sp)
        }
    }
}

@Composable
fun ListPriceDialog(
    item: RepairItemInstance,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val recommended = EconomyBalance.estimateArtifactValue(item)
    val minP = (recommended * 0.7f).toInt().coerceAtLeast(20)
    val maxP = (recommended * 1.6f).toInt().coerceAtLeast(minP + 20)
    var price by remember { mutableIntStateOf(recommended) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0E1730)),
            border = BorderStroke(1.5.dp, Color(0xFFFFD54F)),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("ВЫСТАВИТЬ НА ВИТРИНУ", color = Color(0xFFFFD54F), fontWeight = FontWeight.Black, fontSize = 14.sp)
                Spacer(modifier = Modifier.height(6.dp))
                Text(item.artifact.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text("Рекомендуемая цена: $recommended Cr", color = Color(0xFF80D8FF), fontSize = 12.sp)
                if (item.usedHackJob) {
                    Text("⚠️ Кустарный ремонт снижает цену и может привлечь полицию!", color = Color(0xFFFF8A80), fontSize = 11.sp)
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text("Ваша цена: $price Cr", color = Color(0xFF69F0AE), fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                Slider(
                    value = price.toFloat(),
                    onValueChange = { price = it.roundToInt() },
                    valueRange = minP.toFloat()..maxP.toFloat(),
                    colors = SliderDefaults.colors(thumbColor = Color(0xFFFFD54F), activeTrackColor = Color(0xFFFFD54F))
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                        Text("Отмена", color = Color.LightGray)
                    }
                    Button(
                        onClick = { onConfirm(price) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFD54F)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("ВЫСТАВИТЬ", color = Color.Black, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun IncomingVisitorPopupDialog(
    visitor: HallVisitor,
    isVip: Boolean,
    onDeal: (Int) -> Unit,
    onReject: (Boolean) -> Unit,
    onMinimize: () -> Unit
) {
    val isSeller = visitor.type == VisitorType.REPAIR_ORDER
    val charRes = rememberDrawableRes(visitor.client.drawableName)
    val accentColor = if (isSeller) Color(0xFF00E5FF) else Color(0xFF69F0AE)

    val initialPrice = if (isSeller) {
        ((visitor.minBudget + visitor.maxBudget) / 2).coerceAtLeast(20)
    } else {
        visitor.buyerOfferPrice.coerceAtLeast(20)
    }
    val minPrice = if (isSeller) (visitor.minBudget * 0.85f).toInt().coerceAtLeast(15)
    else (initialPrice * 0.85f).toInt().coerceAtLeast(15)
    val maxPrice = if (isSeller) (visitor.maxBudget * 1.15f).toInt().coerceAtLeast(minPrice + 10)
    else (initialPrice * 1.48f).toInt().coerceAtLeast(minPrice + 10)

    var proposedPrice by remember(visitor.uid) { mutableIntStateOf(initialPrice) }
    var haggleTries by remember(visitor.uid) { mutableIntStateOf(0) }
    var feedbackMsg by remember(visitor.uid) { mutableStateOf<String?>(null) }

    val dealSuccessRate = remember(proposedPrice, visitor.uid, isVip) {
        if (isSeller) {
            val ratio = proposedPrice.toFloat() / initialPrice.coerceAtLeast(1)
            when {
                ratio >= 0.96f -> 100
                ratio >= 0.86f -> if (isVip) 88 else 72
                ratio >= 0.76f -> if (isVip) 65 else 45
                else -> if (isVip) 35 else 20
            }
        } else {
            val ratio = proposedPrice.toFloat() / initialPrice.coerceAtLeast(1)
            val maxTol = EconomyBalance.getBuyerAskTolerance(visitor.client.trait, isVip)
            when {
                ratio <= 1.03f -> 100
                ratio <= maxTol * 0.92f -> 78
                ratio <= maxTol -> 48
                else -> 15
            }
        }
    }

    val inf = rememberInfiniteTransition(label = "visitor_popup_anim")
    val bounceY by inf.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(tween(1500, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "char_float"
    )

    Dialog(onDismissRequest = onMinimize) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0A1226)),
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier
                .fillMaxWidth()
                .shimmerBorderCard(borderColor = accentColor, cornerRadius = 22.dp, borderWidth = 2.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(accentColor.copy(alpha = 0.2f))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = if (isSeller) "🛸 ПОСТАВЩИК РЕЛИКВИЙ" else "💰 ПОКУПАТЕЛЬ У ВИТРИНЫ",
                            color = accentColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.1f))
                            .clickable { onMinimize() }
                    ) {
                        Text("✕", color = Color.LightGray, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(116.dp)
                        .graphicsLayer { translationY = bounceY }
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            Brush.radialGradient(
                                listOf(accentColor.copy(alpha = 0.35f), Color(0xFF060B17))
                            )
                        )
                        .border(2.dp, accentColor, RoundedCornerShape(18.dp))
                ) {
                    if (charRes != 0) {
                        Image(
                            painter = painterResource(id = charRes),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Text("👽", fontSize = 54.sp)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text(visitor.client.name, color = Color.White, fontWeight = FontWeight.Black, fontSize = 17.sp)
                Text("${visitor.client.title} • ${visitor.client.trait}", color = Color(0xFFB0BEC5), fontSize = 11.sp)

                Spacer(modifier = Modifier.height(10.dp))

                visitor.repairItem?.let { item ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF101D3B))
                            .border(1.dp, Color(0xFFFFD54F).copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                            .padding(8.dp)
                    ) {
                        ArtifactThumbnail(drawableName = item.artifact.drawableName, size = 46)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.artifact.name, color = Color(0xFFFFD54F), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text("Состояние: ${item.conditionPercent}% • Номинал: ${item.artifact.baseValue} Cr", color = Color(0xFF80D8FF), fontSize = 11.sp)
                        }
                    }
                }

                if (!isSeller && visitor.targetItemName != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF101D3B))
                            .border(1.dp, Color(0xFF69F0AE).copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                            .padding(10.dp)
                    ) {
                        Text("Хочет купить: ${visitor.targetItemName}", color = Color(0xFF69F0AE), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = if (isSeller) "Ваша цена: $proposedPrice Cr" else "Просим: $proposedPrice Cr",
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        text = "Шанс: $dealSuccessRate%",
                        color = if (dealSuccessRate >= 70) Color(0xFF69F0AE) else Color(0xFFFFD54F),
                        fontWeight = FontWeight.Black,
                        fontSize = 12.sp
                    )
                }

                Slider(
                    value = proposedPrice.toFloat(),
                    onValueChange = { proposedPrice = it.roundToInt() },
                    valueRange = minPrice.toFloat()..maxPrice.toFloat(),
                    colors = SliderDefaults.colors(thumbColor = Color(0xFFFFD54F), activeTrackColor = accentColor)
                )

                feedbackMsg?.let { msg ->
                    Text(msg, color = Color(0xFFFFAB40), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(4.dp))
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Tactile3DButton(
                        text = "ОТКАЗ",
                        topColor = Color(0xFF455A64),
                        bottomColor = Color(0xFF263238),
                        rimColor = Color(0xFF102027),
                        textColor = Color(0xFFCFD8DC),
                        height = 42.dp,
                        fontSize = 12.sp,
                        modifier = Modifier.weight(0.75f),
                        onClick = { onReject(false) }
                    )
                    Tactile3DButton(
                        text = if (isSeller) "КУПИТЬ ($proposedPrice)" else "ПРОДАТЬ ($proposedPrice)",
                        topColor = if (isSeller) Color(0xFF00E5FF) else Color(0xFF69F0AE),
                        bottomColor = if (isSeller) Color(0xFF00838F) else Color(0xFF00A152),
                        rimColor = if (isSeller) Color(0xFF004D40) else Color(0xFF004D26),
                        textColor = Color(0xFF04101C),
                        height = 42.dp,
                        fontSize = 12.sp,
                        modifier = Modifier.weight(1.25f),
                        onClick = {
                            val roll = (1..100).random()
                            if (roll <= dealSuccessRate) {
                                onDeal(proposedPrice)
                            } else {
                                haggleTries++
                                if (haggleTries >= 2) {
                                    onReject(true)
                                } else {
                                    feedbackMsg = if (isSeller) "Маловато! Поднимите цену." else "Слишком дорого! Скиньте чуть-чуть."
                                }
                            }
                        }
                    )
                }
            }
        }
    }
}
