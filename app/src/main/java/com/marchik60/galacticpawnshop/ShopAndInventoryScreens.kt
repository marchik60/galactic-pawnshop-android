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
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlin.math.roundToInt
import kotlin.random.Random

@Composable
fun ShopHallScreen(
    gameState: GameState,
    location: LocationSpec,
    maxSlots: Int,
    maxListings: Int,
    onBuyFromVisitor: (VisitorOffer, Int) -> Unit,
    onSellToVisitor: (VisitorOffer, OwnedArtifact, Int) -> Unit,
    onVisitorRageQuit: (VisitorOffer) -> Unit,
    onDismissVisitor: (VisitorOffer) -> Unit,
    onCallNewVisitor: () -> Unit,
    onListToShowcase: (OwnedArtifact, Int) -> Unit,
    onRemoveListing: (ShopListing) -> Unit,
    onOpenWarehouse: () -> Unit,
    onOpenJunkyard: () -> Unit,
    onSendToWorkshop: (OwnedArtifact) -> Unit
) {
    var activeVisitorForDeal by remember { mutableStateOf<VisitorOffer?>(null) }
    var itemToListOnShowcase by remember { mutableStateOf<OwnedArtifact?>(null) }

    val inf = rememberInfiniteTransition(label = "visitor_bob")
    val bobOffset by inf.animateFloat(
        initialValue = -3.5f,
        targetValue = 3.5f,
        animationSpec = infiniteRepeatable(tween(1500, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "bob"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Верхняя полоса быстрых действий зала с пружинной физикой нажатия
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            QuickHallActionChip(
                icon = "📦",
                title = "Склад",
                subtitle = "${gameState.inventory.size}/$maxSlots",
                accent = Color(0xFF00E5FF),
                modifier = Modifier.weight(1f),
                onClick = onOpenWarehouse
            )
            QuickHallActionChip(
                icon = "🛸",
                title = "Свалка",
                subtitle = "Поиск лома",
                accent = Color(0xFFFFB74D),
                modifier = Modifier.weight(1f),
                onClick = onOpenJunkyard
            )
            QuickHallActionChip(
                icon = "🔔",
                title = "Зазвать",
                subtitle = "${gameState.visitors.size}/${EconomyBalance.getMaxVisitors(gameState.isVip)}",
                accent = Color(0xFF69F0AE),
                modifier = Modifier.weight(1f),
                onClick = onCallNewVisitor
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Голографическая витрина автоматических продаж
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF0D1A36).copy(alpha = 0.9f), Color(0xFF070E20).copy(alpha = 0.94f))
                    )
                )
                .shimmerBorderCard(
                    borderColor = Color(0xFFFFD54F),
                    cornerRadius = 16.dp,
                    borderWidth = 1.2.dp,
                    active = gameState.shopListings.isNotEmpty()
                )
                .padding(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "✨ ГОЛОВИТРИНА (${gameState.shopListings.size}/$maxListings)",
                    color = Color(0xFFFFD54F),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black
                )
                val readyItems = gameState.inventory.filter { !it.needsRepair }
                if (readyItems.isNotEmpty() && gameState.shopListings.size < maxListings) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Brush.horizontalGradient(listOf(Color(0xFF00E676), Color(0xFF00BFA5))))
                            .springPressScale { itemToListOnShowcase = readyItems.first() }
                            .padding(horizontal = 9.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "+ Выставить товар",
                            color = Color(0xFF040A14),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            if (gameState.shopListings.isEmpty()) {
                Text(
                    text = "Голографические капсулы пусты. Отреставрируйте артефакт на 100% и выставьте сюда для автопродаж и оффлайн-дохода!",
                    color = Color(0xFF90A4AE),
                    fontSize = 10.sp,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            } else {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    gameState.shopListings.forEach { listing ->
                        HoloShowcaseCapsule(
                            listing = listing,
                            onRemove = { onRemoveListing(listing) }
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Очередь клиентов у стойки приёма и торга
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF081024).copy(alpha = 0.82f), Color(0xFF050A17).copy(alpha = 0.9f))
                    )
                )
                .border(1.dp, Color(0xFF00E5FF).copy(alpha = 0.38f), RoundedCornerShape(18.dp))
                .padding(10.dp)
        ) {
            if (gameState.visitors.isEmpty()) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Text("🛸", fontSize = 40.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "У СТОЙКИ ПОКА НИКОГО НЕТ",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = "Нажмите «Зазвать» сверху или подождите пару секунд — корабли уже заходят на посадку.",
                        color = Color(0xFFB0BEC5),
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                    )
                }
            } else {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                ) {
                    gameState.visitors.forEach { visitor ->
                        VisitorCounterCard(
                            visitor = visitor,
                            bobOffset = bobOffset,
                            onStartNegotiation = { activeVisitorForDeal = visitor },
                            onDismiss = { onDismissVisitor(visitor) }
                        )
                    }
                }
            }
        }
    }

    // Диалог торга с выбранным посетителем
    activeVisitorForDeal?.let { currentVis ->
        val freshVisitor = gameState.visitors.firstOrNull { it.id == currentVis.id }
        if (freshVisitor == null) {
            activeVisitorForDeal = null
        } else {
            NegotiationDialog(
                visitor = freshVisitor,
                inventory = gameState.inventory,
                isVip = gameState.isVip,
                onDismiss = { activeVisitorForDeal = null },
                onAcceptBuy = { price ->
                    onBuyFromVisitor(freshVisitor, price)
                    activeVisitorForDeal = null
                },
                onAcceptSell = { item, price ->
                    onSellToVisitor(freshVisitor, item, price)
                    activeVisitorForDeal = null
                },
                onRageQuit = {
                    onVisitorRageQuit(freshVisitor)
                    activeVisitorForDeal = null
                }
            )
        }
    }

    // Диалог выставления товара на витрину
    itemToListOnShowcase?.let { targetItem ->
        ListShowcaseDialog(
            item = targetItem,
            allReadyItems = gameState.inventory.filter { !it.needsRepair },
            onSelectAnotherItem = { itemToListOnShowcase = it },
            onDismiss = { itemToListOnShowcase = null },
            onConfirm = { chosenItem, price ->
                onListToShowcase(chosenItem, price)
                itemToListOnShowcase = null
            }
        )
    }
}

@Composable
private fun QuickHallActionChip(
    icon: String,
    title: String,
    subtitle: String,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .shadow(6.dp, RoundedCornerShape(13.dp))
            .clip(RoundedCornerShape(13.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF142447), Color(0xFF0A1329))))
            .border(1.dp, accent.copy(alpha = 0.65f), RoundedCornerShape(13.dp))
            .springPressScale { onClick() }
            .padding(horizontal = 8.dp, vertical = 7.dp)
    ) {
        Text(icon, fontSize = 16.sp)
        Spacer(modifier = Modifier.width(6.dp))
        Column {
            Text(
                text = title,
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1
            )
            Text(
                text = subtitle,
                color = accent,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun VisitorCounterCard(
    visitor: VisitorOffer,
    bobOffset: Float,
    onStartNegotiation: () -> Unit,
    onDismiss: () -> Unit
) {
    val isSeller = visitor.isSellingToPlayer
    val accent = if (isSeller) Color(0xFF00E5FF) else Color(0xFF69F0AE)
    val avatarRes = rememberDrawableRes(visitor.avatarDrawable)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .shadow(8.dp, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(Color(0xFF142447).copy(alpha = 0.96f), Color(0xFF0C162E).copy(alpha = 0.96f))
                )
            )
            .shimmerBorderCard(
                borderColor = accent,
                cornerRadius = 16.dp,
                borderWidth = 1.2.dp,
                active = true
            )
            .springPressScale(pressedScale = 0.97f) { onStartNegotiation() }
            .padding(10.dp)
    ) {
        // Портрет посетителя с неоновой подсветкой снизу
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(62.dp)
                .graphicsLayer { translationY = bobOffset }
                .clip(RoundedCornerShape(14.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF1E3769), Color(0xFF0F1D3B))))
                .border(1.2.dp, accent.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
        ) {
            if (avatarRes != 0) {
                Image(
                    painter = painterResource(id = avatarRes),
                    contentDescription = visitor.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Text("👽", fontSize = 30.sp)
            }
        }

        Spacer(modifier = Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = visitor.name,
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = visitor.trait,
                    color = Color(0xFFFFD54F),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFFFFD54F).copy(alpha = 0.18f))
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                )
            }

            Spacer(modifier = Modifier.height(2.dp))

            // Короткая живая фраза посетителя прямо в карточке
            Text(
                text = "«${visitor.greeting}»",
                color = Color(0xFFB0BEC5),
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(3.dp))

            if (isSeller && visitor.offeredItem != null) {
                Text(
                    text = "Сдаёт: ${visitor.offeredItem.spec.name} (${visitor.offeredItem.conditionPercent}%)",
                    color = Color(0xFF80D8FF),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Просит: ${visitor.initialPrice} Cr",
                    color = Color(0xFFFFD54F),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black
                )
            } else {
                Text(
                    text = "Ищет: ${visitor.wantedCategoryLabel}",
                    color = Color(0xFF69F0AE),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Бюджет до ~${visitor.initialPrice} Cr",
                    color = Color(0xFFFFD54F),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }

        Spacer(modifier = Modifier.width(6.dp))

        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Box(
                modifier = Modifier
                    .shadow(4.dp, RoundedCornerShape(9.dp))
                    .clip(RoundedCornerShape(9.dp))
                    .background(Brush.verticalGradient(listOf(accent, accent.copy(alpha = 0.78f))))
                    .padding(horizontal = 11.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "ТОРГ",
                    color = Color(0xFF040A14),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black
                )
            }
            Text(
                text = "Прогнать",
                color = Color(0xFFFF8A80),
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clickable { onDismiss() }
                    .padding(horizontal = 4.dp, vertical = 2.dp)
            )
        }
    }
}

@Composable
fun NegotiationDialog(
    visitor: VisitorOffer,
    inventory: List<OwnedArtifact>,
    isVip: Boolean,
    onDismiss: () -> Unit,
    onAcceptBuy: (Int) -> Unit,
    onAcceptSell: (OwnedArtifact, Int) -> Unit,
    onRageQuit: () -> Unit
) {
    val isSeller = visitor.isSellingToPlayer
    var patience by remember(visitor.id) { mutableIntStateOf(3) }
    var visitorReply by remember(visitor.id) { mutableStateOf(visitor.greeting) }

    val compatibleItems = remember(inventory, visitor.wantedLocation) {
        val matching = inventory.filter { it.spec.locationId == visitor.wantedLocation }
        if (matching.isNotEmpty()) matching else inventory
    }
    var selectedSellItem by remember(visitor.id, compatibleItems) {
        mutableStateOf(compatibleItems.firstOrNull())
    }

    val baseReference = if (isSeller) {
        visitor.initialPrice
    } else {
        selectedSellItem?.let { GameCatalog.estimateSellValue(it) } ?: visitor.initialPrice
    }

    var currentPrice by remember(visitor.id, selectedSellItem?.uid) {
        mutableIntStateOf(
            if (isSeller) visitor.initialPrice
            else (baseReference * 1.12f).toInt().coerceAtLeast(40)
        )
    }

    val minSlider = (baseReference * 0.55f).toInt().coerceAtLeast(20)
    val maxSlider = (baseReference * 1.65f).toInt().coerceAtLeast(minSlider + 30)

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF101D3D), Color(0xFF080F21))))
                .shimmerBorderCard(Color(0xFF00E5FF), cornerRadius = 22.dp, borderWidth = 1.5.dp)
                .padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = visitor.name,
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = "Характер: ${visitor.trait} • Терпение: ${"❤️".repeat(patience)}${"🖤".repeat(3 - patience)}",
                        color = Color(0xFFFFD54F),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = "✕",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.08f))
                        .clickable { onDismiss() }
                        .padding(horizontal = 9.dp, vertical = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF162952))
                    .border(1.dp, Color(0xFF00E5FF).copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                    .padding(10.dp)
            ) {
                Text(
                    text = "«$visitorReply»",
                    color = Color(0xFFE0F7FA),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (isSeller && visitor.offeredItem != null) {
                val item = visitor.offeredItem
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF101D38))
                        .padding(10.dp)
                ) {
                    ArtifactThumbnail(drawableName = item.spec.drawableName, size = 50)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(item.spec.name, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Black)
                        Text(
                            text = "Состояние: ${item.conditionPercent}% • После реставрации: ~${item.spec.baseValue} Cr",
                            color = Color(0xFF80D8FF),
                            fontSize = 10.sp
                        )
                    }
                }
            } else {
                if (compatibleItems.isEmpty()) {
                    Text(
                        text = "У вас на складе нет ни одного артефакта для продажи!",
                        color = Color(0xFFFF8A80),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                } else {
                    Text(
                        text = "Выберите артефакт со склада:",
                        color = Color(0xFF90CAF9),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        compatibleItems.forEach { cand ->
                            val isSel = cand.uid == selectedSellItem?.uid
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .width(88.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(if (isSel) Color(0xFF1D3566) else Color(0xFF101C36))
                                    .border(
                                        if (isSel) 1.5.dp else 1.dp,
                                        if (isSel) Color(0xFF69F0AE) else Color.White.copy(alpha = 0.15f),
                                        RoundedCornerShape(11.dp)
                                    )
                                    .springPressScale { selectedSellItem = cand }
                                    .padding(6.dp)
                            ) {
                                ArtifactThumbnail(drawableName = cand.spec.drawableName, size = 34)
                                Text(
                                    text = cand.spec.name,
                                    color = Color.White,
                                    fontSize = 9.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${cand.conditionPercent}%",
                                    color = Color(0xFF69F0AE),
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (isSeller) "Ваша цена покупки:" else "Ваша цена продажи:",
                    color = Color(0xFFB0BEC5),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "$currentPrice Cr",
                    color = Color(0xFFFFD54F),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black
                )
            }

            Slider(
                value = currentPrice.toFloat().coerceIn(minSlider.toFloat(), maxSlider.toFloat()),
                onValueChange = { currentPrice = it.roundToInt() },
                valueRange = minSlider.toFloat()..maxSlider.toFloat(),
                colors = SliderDefaults.colors(
                    thumbColor = Color(0xFFFFD54F),
                    activeTrackColor = Color(0xFF00E5FF)
                )
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Tactile3DButton(
                    text = "Предложить",
                    icon = "🤝",
                    topColor = Color(0xFFFFD54F),
                    bottomColor = Color(0xFFFFA000),
                    rimColor = Color(0xFF7A4900),
                    textColor = Color(0xFF050A14),
                    fontSize = 12.sp,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        if (isSeller) {
                            val minAcceptable = (visitor.initialPrice * (if (isVip) 0.72f else 0.78f)).toInt()
                            if (currentPrice >= minAcceptable) {
                                onAcceptBuy(currentPrice)
                            } else {
                                patience -= 1
                                if (patience <= 0) {
                                    onRageQuit()
                                } else {
                                    val counter = ((currentPrice + visitor.initialPrice) / 2)
                                    currentPrice = counter
                                    visitorReply = "Слишком дёшево! Давай сойдёмся на $counter Cr, пока я не ушёл."
                                }
                            }
                        } else {
                            val targetItem = selectedSellItem ?: return@Tactile3DButton
                            val fair = GameCatalog.estimateSellValue(targetItem)
                            val maxAcceptable = (fair * EconomyBalance.getBuyerAskTolerance(visitor.trait, isVip)).toInt()
                            if (currentPrice <= maxAcceptable) {
                                onAcceptSell(targetItem, currentPrice)
                            } else {
                                patience -= 1
                                if (patience <= 0) {
                                    onRageQuit()
                                } else {
                                    val counter = ((currentPrice + maxAcceptable) / 2)
                                    currentPrice = counter
                                    visitorReply = "Грабительская наценка! Максимум готов отдать $counter Cr."
                                }
                            }
                        }
                    }
                )

                val quickSum = if (isSeller) visitor.initialPrice
                else selectedSellItem?.let { GameCatalog.estimateSellValue(it) } ?: 0

                Tactile3DButton(
                    text = "Сразу $quickSum Cr",
                    icon = "⚡",
                    topColor = Color(0xFF69F0AE),
                    bottomColor = Color(0xFF00C853),
                    rimColor = Color(0xFF004D25),
                    textColor = Color(0xFF040A14),
                    fontSize = 11.sp,
                    enabled = isSeller || selectedSellItem != null,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        if (isSeller) {
                            onAcceptBuy(visitor.initialPrice)
                        } else {
                            val targetItem = selectedSellItem ?: return@Tactile3DButton
                            val instantPrice = GameCatalog.estimateSellValue(targetItem)
                            onAcceptSell(targetItem, instantPrice)
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun ListShowcaseDialog(
    item: OwnedArtifact,
    allReadyItems: List<OwnedArtifact>,
    onSelectAnotherItem: (OwnedArtifact) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: (OwnedArtifact, Int) -> Unit
) {
    val recommended = remember(item.uid) { GameCatalog.estimateSellValue(item) }
    var askPrice by remember(item.uid) { mutableIntStateOf((recommended * 1.15f).toInt()) }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF101D3D), Color(0xFF080F21))))
                .shimmerBorderCard(Color(0xFFFFD54F), cornerRadius = 20.dp, borderWidth = 1.5.dp)
                .padding(16.dp)
        ) {
            Text(
                text = "ВЫСТАВИТЬ В ГОЛОВИТРИНУ",
                color = Color(0xFFFFD54F),
                fontSize = 15.sp,
                fontWeight = FontWeight.Black
            )
            Spacer(modifier = Modifier.height(8.dp))

            if (allReadyItems.size > 1) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    allReadyItems.forEach { cand ->
                        val sel = cand.uid == item.uid
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (sel) Color(0xFF1F386B) else Color(0xFF101C36))
                                .border(1.dp, if (sel) Color(0xFFFFD54F) else Color.White.copy(alpha = 0.15f), RoundedCornerShape(9.dp))
                                .springPressScale { onSelectAnotherItem(cand) }
                                .padding(horizontal = 8.dp, vertical = 5.dp)
                        ) {
                            Text(cand.spec.name, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                ArtifactThumbnail(drawableName = item.spec.drawableName, size = 48)
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(item.spec.name, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Black)
                    Text("Рекомендуемая цена: $recommended Cr", color = Color(0xFF80D8FF), fontSize = 11.sp)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text("Цена на ценнике: $askPrice Cr", color = Color(0xFFFFD54F), fontSize = 15.sp, fontWeight = FontWeight.Black)
            Slider(
                value = askPrice.toFloat(),
                onValueChange = { askPrice = it.roundToInt() },
                valueRange = (recommended * 0.7f)..(recommended * 1.6f)
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Tactile3DButton(
                    text = "Отмена",
                    topColor = Color(0xFF37474F),
                    bottomColor = Color(0xFF263238),
                    rimColor = Color(0xFF101619),
                    textColor = Color.White,
                    modifier = Modifier.weight(1f),
                    onClick = onDismiss
                )
                Tactile3DButton(
                    text = "Выставить",
                    icon = "✨",
                    topColor = Color(0xFFFFD54F),
                    bottomColor = Color(0xFFFFA000),
                    rimColor = Color(0xFF7A4900),
                    textColor = Color(0xFF050A14),
                    modifier = Modifier.weight(1f),
                    onClick = { onConfirm(item, askPrice) }
                )
            }
        }
    }
}

@Composable
fun WarehouseDrawerDialog(
    gameState: GameState,
    maxSlots: Int,
    onDismiss: () -> Unit,
    onSendToWorkshop: (OwnedArtifact) -> Unit,
    onQuickScrap: (OwnedArtifact) -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 520.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF0F1C3B), Color(0xFF080E20))))
                .border(1.5.dp, Color(0xFF00E5FF).copy(alpha = 0.7f), RoundedCornerShape(22.dp))
                .padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "📦 СКЛАД ЛОМБАРДА (${gameState.inventory.size}/$maxSlots)",
                    color = Color(0xFF00E5FF),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Black
                )
                Text(
                    text = "✕",
                    color = Color.White,
                    fontSize = 16.sp,
                    modifier = Modifier.clickable { onDismiss() }.padding(4.dp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (gameState.inventory.isEmpty()) {
                Text(
                    text = "Склад пуст. Скупайте редкие вещи у посетителей или отправляйтесь на свалку!",
                    color = Color(0xFFB0BEC5),
                    fontSize = 12.sp,
                    modifier = Modifier.padding(vertical = 24.dp)
                )
            } else {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    gameState.inventory.forEach { item ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(13.dp))
                                .background(Color(0xFF132244))
                                .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(13.dp))
                                .padding(8.dp)
                        ) {
                            ArtifactThumbnail(drawableName = item.spec.drawableName, size = 42)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.spec.name,
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Состояние: ${item.conditionPercent}% • ~${GameCatalog.estimateSellValue(item)} Cr",
                                    color = if (item.needsRepair) Color(0xFFFF8A80) else Color(0xFF69F0AE),
                                    fontSize = 10.sp
                                )
                            }
                            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Brush.horizontalGradient(listOf(Color(0xFF00E5FF), Color(0xFF00B0FF))))
                                        .springPressScale { onSendToWorkshop(item) }
                                        .padding(horizontal = 9.dp, vertical = 4.dp)
                                ) {
                                    Text("На стол", color = Color(0xFF040A14), fontSize = 10.sp, fontWeight = FontWeight.Black)
                                }
                                Text(
                                    text = "В утиль",
                                    color = Color(0xFFFFB74D),
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.clickable { onQuickScrap(item) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun JunkyardScavengeDialog(
    gameState: GameState,
    location: LocationSpec,
    maxSlots: Int,
    onDismiss: () -> Unit,
    onClaimLoot: (OwnedArtifact, Int, Boolean, Boolean) -> Unit
) {
    val junkBgRes = rememberDrawableRes("bg_junkyard")
    val guardRes = rememberDrawableRes("guard_robot_scare")

    var discoveredLoot by remember { mutableStateOf<OwnedArtifact?>(null) }
    var guardAlert by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(Color(0xFF091124))
                .shimmerBorderCard(Color(0xFFFFB74D), cornerRadius = 22.dp, borderWidth = 1.5.dp)
        ) {
            if (junkBgRes != 0) {
                Image(
                    painter = painterResource(id = junkBgRes),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(Color(0xFF060B18).copy(alpha = 0.76f))
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "🛸 ОРБИТАЛЬНАЯ СВАЛКА",
                        color = Color(0xFFFFB74D),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = "✕",
                        color = Color.White,
                        fontSize = 16.sp,
                        modifier = Modifier.clickable { onDismiss() }.padding(4.dp)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Разбирайте завалы сектора «${location.name}» за 15 ⚡, чтобы найти редкие сломанные артефакты. Остерегайтесь дроида-сторожа!",
                    color = Color(0xFFE0F7FA),
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(12.dp))

                if (guardAlert) {
                    if (guardRes != 0) {
                        Image(
                            painter = painterResource(id = guardRes),
                            contentDescription = "Дроид-сторож",
                            modifier = Modifier.size(116.dp)
                        )
                    } else {
                        Text("🚨🤖🚨", fontSize = 44.sp)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "ТРЕВОГА! ДРОИД-СТОРОЖ ЗАСЁК ВАС!",
                        color = Color(0xFFFF5252),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Вы нашли артефакт, но сторож вызывает патруль! Откупиться на месте за ${EconomyBalance.GUARD_BRIBE_CREDITS} Cr или прорываться?",
                        color = Color.White,
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    val loot = discoveredLoot
                    if (loot != null) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Tactile3DButton(
                                text = "Откуп ${EconomyBalance.GUARD_BRIBE_CREDITS} Cr",
                                topColor = Color(0xFFFFD54F),
                                bottomColor = Color(0xFFFFA000),
                                rimColor = Color(0xFF7A4900),
                                textColor = Color(0xFF050A14),
                                fontSize = 11.sp,
                                enabled = gameState.credits >= EconomyBalance.GUARD_BRIBE_CREDITS,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    onClaimLoot(loot, 15, true, true)
                                    guardAlert = false
                                    discoveredLoot = null
                                }
                            )
                            Tactile3DButton(
                                text = "Бежать с лутом!",
                                topColor = Color(0xFFFF5252),
                                bottomColor = Color(0xFFD50000),
                                rimColor = Color(0xFF6E0000),
                                textColor = Color.White,
                                fontSize = 11.sp,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    onClaimLoot(loot, 15, true, false)
                                    guardAlert = false
                                    discoveredLoot = null
                                }
                            )
                        }
                    }
                } else if (discoveredLoot != null) {
                    val loot = discoveredLoot!!
                    ArtifactThumbnail(drawableName = loot.spec.drawableName, size = 80)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Находка: ${loot.spec.name}",
                        color = Color(0xFF69F0AE),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = "Состояние: ${loot.conditionPercent}% • Требует реставрации",
                        color = Color(0xFFB0BEC5),
                        fontSize = 11.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Tactile3DButton(
                        text = "Забрать на склад",
                        icon = "📦",
                        topColor = Color(0xFF00E5FF),
                        bottomColor = Color(0xFF0091EA),
                        rimColor = Color(0xFF004C8C),
                        textColor = Color(0xFF040A14),
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            onClaimLoot(loot, 15, false, false)
                            discoveredLoot = null
                        }
                    )
                } else {
                    Tactile3DButton(
                        text = if (gameState.inventory.size >= maxSlots) "Склад переполнен"
                        else if (gameState.energy < 15) "Не хватает энергии (15 ⚡)"
                        else "Копаться в завалах (15 ⚡)",
                        icon = "🔍",
                        topColor = Color(0xFFFFD54F),
                        bottomColor = Color(0xFFFF8F00),
                        rimColor = Color(0xFF7A4100),
                        textColor = Color(0xFF050A14),
                        enabled = gameState.energy >= 15 && gameState.inventory.size < maxSlots,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            val found = GameCatalog.rollJunkyardArtifact(location)
                            discoveredLoot = found
                            if (Random.nextFloat() < 0.30f) {
                                guardAlert = true
                            }
                        }
                    )
                }
            }
        }
    }
}
