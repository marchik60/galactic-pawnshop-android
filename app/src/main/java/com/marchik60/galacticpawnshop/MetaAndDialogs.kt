package com.marchik60.galacticpawnshop

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlin.math.roundToInt

/**
 * Диалог торга: показывает среднюю рыночную цену и предупреждает о риске полиции при спекуляции.
 */
@Composable
fun BargainDialog(
    visitor: ActiveVisitor,
    credits: Int,
    scannerLevel: Int,
    onDismiss: () -> Unit,
    onAcceptCurrentOffer: () -> Unit,
    onSubmitCounterOffer: (Int) -> Unit,
    onRejectVisitor: () -> Unit
) {
    val custRes = rememberDrawableRes(visitor.customer.drawableName)
    val itemRes = rememberDrawableRes(visitor.artifact.drawableName)

    val isBuyingFromClient = visitor.mode == TradeMode.BUY_FROM_CUSTOMER
    val minSlider = if (isBuyingFromClient) (visitor.fairPrice * 0.50f).roundToInt().coerceAtLeast(10)
    else (visitor.fairPrice * 0.70f).roundToInt().coerceAtLeast(15)
    val maxSlider = if (isBuyingFromClient) (visitor.fairPrice * 1.35f).roundToInt().coerceAtLeast(minSlider + 20)
    else (visitor.fairPrice * 1.65f).roundToInt().coerceAtLeast(minSlider + 25)

    var sliderPrice by remember(visitor.uid, visitor.counterOffer) {
        mutableFloatStateOf(
            if (isBuyingFromClient) (visitor.counterOffer * 0.88f).coerceIn(minSlider.toFloat(), maxSlider.toFloat())
            else (visitor.fairPrice * 1.08f).coerceIn(minSlider.toFloat(), maxSlider.toFloat())
        )
    }

    val proposedInt = sliderPrice.roundToInt()
    val diffPercent = (((proposedInt - visitor.fairPrice).toFloat() / visitor.fairPrice.coerceAtLeast(1)) * 100).roundToInt()
    val isPoliceRisk = !isBuyingFromClient && proposedInt >= (visitor.fairPrice * 1.38f).roundToInt()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0A1226)),
            border = BorderStroke(
                width = 1.8.dp,
                color = if (isPoliceRisk) Color(0xFFFF5252) else Color(visitor.mood.colorHex)
            ),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .verticalScroll(rememberScrollState())
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (custRes != 0) {
                        Image(
                            painter = painterResource(custRes),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(62.dp)
                                .clip(CircleShape)
                                .border(2.dp, Color(visitor.mood.colorHex), CircleShape)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when (visitor.mode) {
                                TradeMode.BUY_FROM_CUSTOMER -> "СКУПКА У ПОСЕТИТЕЛЯ"
                                TradeMode.SELL_TO_CUSTOMER -> "ПРОДАЖА С ВИТРИНЫ"
                                TradeMode.CLIENT_REPAIR_ORDER -> "СДАЧА ЗАКАЗА ПОСЛЕ РЕМОНТА"
                            },
                            color = Color(0xFF00E5FF),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            text = visitor.customer.name,
                            color = Color.White,
                            fontWeight = FontWeight.Black,
                            fontSize = 16.sp
                        )
                        Text(
                            text = "${visitor.mood.icon} ${visitor.mood.title} • Попыток торга: ${visitor.roundsLeft}",
                            color = Color(visitor.mood.colorHex),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.12f))
                            .clickable { onDismiss() }
                    ) {
                        Text("✕", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(Modifier.height(10.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF121E3A))
                        .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(14.dp))
                        .padding(10.dp)
                ) {
                    Text(
                        text = "«${visitor.dialogueLine.ifBlank { visitor.customer.greeting }}»",
                        color = Color(0xFFE0F7FA),
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                Spacer(Modifier.height(10.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF0E1830))
                        .padding(10.dp)
                ) {
                    if (itemRes != 0) {
                        Image(
                            painter = painterResource(itemRes),
                            contentDescription = null,
                            modifier = Modifier.size(54.dp)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = visitor.artifact.name,
                            color = Color.White,
                            fontWeight = FontWeight.Black,
                            fontSize = 14.sp
                        )
                        Text(
                            text = "${visitor.artifact.rarity.title} • Состояние: ${(visitor.artifactCondition * 100).roundToInt()}%",
                            color = Color(visitor.artifact.rarity.colorHex),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "📊 Средняя рыночная цена: ${visitor.fairPrice} 🪙",
                            color = Color(0xFF69F0AE),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                Text(
                    text = if (isBuyingFromClient) {
                        "Клиент просит: ${visitor.counterOffer} 🪙"
                    } else {
                        "Клиент предлагает: ${visitor.counterOffer} 🪙"
                    },
                    color = Color(0xFFFFD54F),
                    fontWeight = FontWeight.Black,
                    fontSize = 15.sp
                )

                Spacer(Modifier.height(6.dp))

                Button(
                    onClick = onAcceptCurrentOffer,
                    enabled = !isBuyingFromClient || credits >= visitor.counterOffer,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00C853)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                ) {
                    Text(
                        text = if (isBuyingFromClient) {
                            "🤝 Купить сразу за ${visitor.counterOffer} 🪙"
                        } else {
                            "🤝 Продать / сдать сразу за ${visitor.counterOffer} 🪙"
                        },
                        color = Color.White,
                        fontWeight = FontWeight.Black,
                        fontSize = 13.sp
                    )
                }

                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = Color.White.copy(alpha = 0.14f))
                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Ваша цена в торге:", color = Color(0xFFB0BEC5), fontSize = 12.sp)
                    Text(
                        text = "$proposedInt 🪙 (${if (diffPercent >= 0) "+$diffPercent%" else "$diffPercent%"} к рынку)",
                        color = if (isPoliceRisk) Color(0xFFFF5252) else Color(0xFF00E5FF),
                        fontWeight = FontWeight.Black,
                        fontSize = 13.sp
                    )
                }

                Slider(
                    value = sliderPrice,
                    onValueChange = { sliderPrice = it },
                    valueRange = minSlider.toFloat()..maxSlider.toFloat(),
                    colors = SliderDefaults.colors(
                        thumbColor = if (isPoliceRisk) Color(0xFFFF5252) else Color(0xFF00E5FF),
                        activeTrackColor = if (isPoliceRisk) Color(0xFFFF5252) else Color(0xFF00E5FF)
                    )
                )

                if (isPoliceRisk) {
                    Text(
                        text = "🚨 ВНИМАНИЕ: Цена сильно выше средней рыночной (${visitor.fairPrice} 🪙)! Клиент может вызвать полицию!",
                        color = Color(0xFFFF5252),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Button(
                        onClick = { onSubmitCounterOffer(proposedInt) },
                        enabled = visitor.roundsLeft > 0 && (!isBuyingFromClient || credits >= proposedInt),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isPoliceRisk) Color(0xFFD50000) else Color(0xFF0288D1)
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1.4f)
                            .height(46.dp)
                    ) {
                        Text(
                            text = "💬 Предложить $proposedInt 🪙",
                            color = Color.White,
                            fontWeight = FontWeight.Black,
                            fontSize = 12.sp
                        )
                    }

                    OutlinedButton(
                        onClick = onRejectVisitor,
                        border = BorderStroke(1.dp, Color(0xFFFF5252).copy(alpha = 0.7f)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(0.7f)
                            .height(46.dp)
                    ) {
                        Text("Отказ", color = Color(0xFFFF8A80), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun PoliceRaidDialog(
    raid: PoliceRaidEvent,
    credits: Int,
    onPayFine: () -> Unit,
    onWatchAdBribePolice: () -> Unit
) {
    val context = LocalContext.current
    val officerRes = rememberDrawableRes("npc_police_inspector")

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF140914)),
            border = BorderStroke(2.dp, Color(0xFFFF1744)),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (officerRes != 0) {
                    Image(
                        painter = painterResource(officerRes),
                        contentDescription = null,
                        modifier = Modifier
                            .size(84.dp)
                            .clip(CircleShape)
                            .border(2.dp, Color(0xFFFF1744), CircleShape)
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "🚨 ГАЛАКТИЧЕСКИЙ ПАТРУЛЬ!",
                    color = Color(0xFFFF5252),
                    fontWeight = FontWeight.Black,
                    fontSize = 17.sp
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = raid.reason,
                    color = Color.White,
                    fontSize = 12.5.sp,
                    textAlign = TextAlign.Center
                )
                if (raid.confiscateItemName != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Конфискация лота: «${raid.confiscateItemName}»",
                        color = Color(0xFFFFD54F),
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
                Spacer(Modifier.height(14.dp))

                Button(
                    onClick = onPayFine,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD50000)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text(
                        text = "🪙 Оплатить штраф (${raid.fineAmount} 🪙) и закрыть протокол",
                        color = Color.White,
                        fontWeight = FontWeight.Black,
                        fontSize = 12.sp
                    )
                }

                Spacer(Modifier.height(8.dp))

                Button(
                    onClick = {
                        AdMediationStub.showRewardedAd(context, "police_dismiss_fine") {
                            onWatchAdBribePolice()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00C853)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text(
                        text = "📺 Предъявить лицензию (Реклама) — без штрафа!",
                        color = Color.White,
                        fontWeight = FontWeight.Black,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

@Composable
fun UpgradesAndQuestsDialog(
    credits: Int,
    crystals: Int,
    upgrades: UpgradeState,
    quests: List<DailyQuest>,
    onDismiss: () -> Unit,
    onUpgradeWorkshop: () -> Unit,
    onUpgradeShowcase: () -> Unit,
    onUpgradeScanner: () -> Unit,
    onUpgradeCharisma: () -> Unit,
    onClaimQuest: (String) -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0A1328)),
            border = BorderStroke(1.6.dp, Color(0xFF00E5FF)),
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("⚡ УЛУЧШЕНИЯ И КОНТРАКТЫ", color = Color.White, fontWeight = FontWeight.Black, fontSize = 15.sp)
                    Text("✕", color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { onDismiss() }.padding(6.dp))
                }

                Spacer(Modifier.height(10.dp))

                val items = listOf(
                    Triple("Верстак ур.${upgrades.workshopLevel}", "Скидка на реставрацию", upgrades.workshopLevel * 320) to onUpgradeWorkshop,
                    Triple("Витрина (${upgrades.showcaseSlots} слотов)", "+1 слот под готовые лоты", upgrades.showcaseSlots * 380) to onUpgradeShowcase,
                    Triple("Сканер ур.${upgrades.scannerLevel}", "+4% к рыночной оценке", upgrades.scannerLevel * 350) to onUpgradeScanner,
                    Triple("Харизма ур.${upgrades.charismaLevel}", "Уступчивость в торге", upgrades.charismaLevel * 340) to onUpgradeCharisma
                )

                items.forEach { (info, action) ->
                    val (title, sub, cost) = info
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF12203E))
                            .padding(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text(sub, color = Color(0xFFB0BEC5), fontSize = 11.sp)
                        }
                        Button(
                            onClick = action,
                            enabled = credits >= cost,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00B0FF)),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("$cost 🪙", color = Color.Black, fontWeight = FontWeight.Black, fontSize = 11.5.sp)
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                Text("📋 ЕЖЕДНЕВНЫЕ КОНТРАКТЫ", color = Color(0xFFFFD54F), fontWeight = FontWeight.Black, fontSize = 13.sp)
                Spacer(Modifier.height(6.dp))

                quests.forEach { q ->
                    val done = q.progress >= q.target
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF12203E))
                            .padding(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(q.title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Text("Прогресс: ${q.progress}/${q.target} • Награда: ${q.rewardCredits} 🪙 + ${q.rewardCrystals} 💎", color = Color(0xFF69F0AE), fontSize = 10.5.sp)
                        }
                        Button(
                            onClick = { onClaimQuest(q.id) },
                            enabled = done && !q.claimed,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E676)),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(if (q.claimed) "Получено" else "Забрать", color = Color.Black, fontWeight = FontWeight.Black, fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CreateCustomLocationDialog(
    onDismiss: () -> Unit,
    onCreate: (LocationSpec) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var subtitle by remember { mutableStateOf("") }
    var junkyardTitle by remember { mutableStateOf("Орбитальный отвал") }
    var selectedTheme by remember { mutableIntStateOf(0) }

    val themes = listOf(
        Triple("Космос (Неон)", "bg_space_pawnshop" to "bg_space_workshop", 0xFF00E5FFL),
        Triple("Атлантида (Глубины)", "bg_sea_pawnshop" to "bg_sea_workshop", 0xFF18FFFFL),
        Triple("Северный полюс (Лёд)", "bg_winter_pawnshop" to "bg_winter_workshop", 0xFF80D8FFL)
    )

    Dialog(onDismissRequest = onDismiss) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0A1328)),
            border = BorderStroke(1.6.dp, Color(0xFF00E5FF)),
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("🌌 НОВЫЙ ФИЛИАЛ ЛОМБАРДА", color = Color.White, fontWeight = FontWeight.Black, fontSize = 15.sp)
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Название сектора") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = subtitle,
                    onValueChange = { subtitle = it },
                    label = { Text("Описание филиала") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = junkyardTitle,
                    onValueChange = { junkyardTitle = it },
                    label = { Text("Название свалки") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                themes.forEachIndexed { idx, (label, _, col) ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selectedTheme == idx) Color(col).copy(alpha = 0.25f) else Color(0xFF12203E))
                            .clickable { selectedTheme = idx }
                            .padding(10.dp)
                    ) {
                        Text(label, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = {
                        val (_, bgs, accent) = themes[selectedTheme]
                        val resolvedTitle = title.ifBlank { "Новый Сектор" }
                        onCreate(
                            LocationSpec(
                                id = LocationId.CUSTOM,
                                name = resolvedTitle,
                                title = resolvedTitle,
                                subtitle = subtitle.ifBlank { "Частный филиал" },
                                unlockCost = 0,
                                shopBg = bgs.first,
                                workshopBg = bgs.second,
                                junkyardBg = "bg_space_junkyard",
                                junkyardTitle = junkyardTitle.ifBlank { "Секторный отвал" },
                                guardTitle = "Патрульный дрон",
                                guardDrawable = "guard_space_drone",
                                accentColorHex = accent,
                                secondaryColorHex = 0xFFFFB300,
                                isBuiltIn = false
                            )
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E676)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(46.dp)
                ) {
                    Text("Создать филиал", color = Color.Black, fontWeight = FontWeight.Black)
                }
            }
        }
    }
}
