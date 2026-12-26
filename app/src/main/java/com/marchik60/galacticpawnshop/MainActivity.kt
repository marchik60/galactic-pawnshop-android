package com.marchik60.galacticpawnshop

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlin.math.roundToInt
import kotlin.random.Random

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                GalacticPawnshopGameScreen()
            }
        }
    }
}

private enum class GameTab(val title: String, val icon: String) {
    PAWNSHOP("Витрина", "🏪"),
    WORKSHOP("Верстак", "🛠️"),
    TOOLS("Арсенал", "🧰")
}

private fun clientsForLocation(locationId: LocationId): List<ClientSpec> = when (locationId) {
    LocationId.SPACE -> GameCatalog.spaceClients
    LocationId.SEA -> GameCatalog.seaClients
    LocationId.WINTER -> GameCatalog.winterClients
    else -> GameCatalog.allClients
}

private fun ArtifactSpec.toRepairInstance(
    uid: String,
    condition: Float,
    isCompleted: Boolean = condition >= 0.999f,
    clientName: String = "Посетитель",
    clientDrawable: String = "char_mechanic"
): RepairItemInstance = RepairItemInstance(
    uid = uid,
    artifact = this,
    conditionPercent = (condition * 100f).roundToInt().coerceIn(0, 100),
    activeDamage = primaryDamage,
    secondaryPending = secondaryDamage,
    isCompleted = isCompleted,
    clientName = clientName,
    clientDrawable = clientDrawable
)

@Composable
fun GalacticPawnshopGameScreen() {
    val context = LocalContext.current
    val prefs = remember { GamePrefsStorage(context) }

    var credits by remember { mutableIntStateOf(prefs.credits) }
    var crystals by remember { mutableIntStateOf(prefs.crystals) }
    var reputation by remember { mutableIntStateOf(prefs.reputation) }
    var xp by remember { mutableIntStateOf(prefs.xp) }
    val level = (xp / 250) + 1

    var activeLocId by remember { mutableStateOf(prefs.activeLocationId) }
    var unlockedLocs by remember { mutableStateOf(prefs.unlockedLocations) }
    var customLocations by remember { mutableStateOf(prefs.loadCustomLocations()) }
    var upgrades by remember { mutableStateOf(prefs.loadUpgrades()) }
    var activeTab by remember { mutableStateOf(GameTab.PAWNSHOP) }

    val builtInLocations = remember { GameCatalog.locations.filterNot { it.isLocked } }
    val allLocations = remember(customLocations, builtInLocations) { builtInLocations + customLocations }
    val currentLocation = remember(activeLocId, allLocations) {
        allLocations.firstOrNull { it.id == activeLocId } ?: builtInLocations.first()
    }

    val toolsState = remember {
        mutableStateListOf<ToolSpec>().apply { addAll(GameCatalog.allTools) }
    }

    val showcaseUids = remember { mutableStateListOf<String>() }
    val showcasePrices = remember { mutableStateMapOf<String, Int>() }

    // Склад и витрина (позиции с uid в showcaseUids считаются выставленными на витрину)
    val inventory = remember {
        mutableStateListOf<InventoryArtifact>().apply {
            val starter1 = GameCatalog.spaceArtifacts[0]
            val starter2 = GameCatalog.spaceArtifacts[1]
            add(InventoryArtifact("init_1", starter1, 0.42f, 65))
            val price2 = EconomyBalance.calculateMarketPrice(starter2, 1.0f, 1)
            add(InventoryArtifact("init_2", starter2, 1.0f, 95, isRestored = true))
            showcaseUids.add("init_2")
            showcasePrices["init_2"] = price2
        }
    }

    var activeRepair by remember { mutableStateOf<ActiveRepairTask?>(null) }
    var activeVisitor by remember { mutableStateOf<ActiveVisitor?>(null) }
    var activeVisitorShowcaseUid by remember { mutableStateOf<String?>(null) }
    var showBargainDialog by remember { mutableStateOf(false) }

    // Починка/калибровка инструмента в мини-игре за 01:00
    var calibratingTool by remember { mutableStateOf<ToolSpec?>(null) }
    var toolCalibrationProgress by remember { mutableFloatStateOf(0f) }

    var showJunkyardDialog by remember { mutableStateOf(false) }
    var showUpgradesDialog by remember { mutableStateOf(false) }
    var showCreateLocDialog by remember { mutableStateOf(false) }
    var policeRaid by remember { mutableStateOf<PoliceRaidEvent?>(null) }
    var statusBanner by remember { mutableStateOf<String?>(null) }

    val quests = remember {
        mutableStateListOf(
            DailyQuest("q_rep", "Отреставрировать 2 артефакта", 0, 2, 260, 3, false),
            DailyQuest("q_deal", "Закрыть 2 сделки на витрине", 0, 2, 300, 4, false),
            DailyQuest("q_junk", "Сделать 1 вылазку на свалку", 0, 1, 220, 2, false)
        )
    }

    fun addCredits(delta: Int) {
        credits = (credits + delta).coerceAtLeast(0)
        prefs.credits = credits
    }

    fun addCrystals(delta: Int) {
        crystals = (crystals + delta).coerceAtLeast(0)
        prefs.crystals = crystals
    }

    fun addXp(delta: Int) {
        xp += delta
        prefs.xp = xp
    }

    fun advanceQuest(id: String, inc: Int = 1) {
        val idx = quests.indexOfFirst { it.id == id }
        if (idx >= 0) {
            val q = quests[idx]
            quests[idx] = q.copy(progress = (q.progress + inc).coerceAtMost(q.target))
        }
    }

    fun spawnNextVisitor() {
        val locCustomers = clientsForLocation(currentLocation.id)
        val customer = locCustomers.random()
        val showcaseItems = inventory.filter { it.uid in showcaseUids && it.isRestored }

        val roll = Random.nextFloat()
        if (showcaseItems.isNotEmpty() && roll < 0.52f) {
            val targetItem = showcaseItems.random()
            val fair = EconomyBalance.calculateMarketPrice(targetItem.spec, targetItem.condition, upgrades.scannerLevel)
            val initOffer = EconomyBalance.calculateInitialOffer(TradeMode.SELL_TO_CUSTOMER, fair, customer, upgrades.charismaLevel)
            activeVisitorShowcaseUid = targetItem.uid
            activeVisitor = ActiveVisitor(
                uid = "vis_${System.nanoTime()}",
                customer = customer,
                mode = TradeMode.SELL_TO_CUSTOMER,
                item = targetItem.spec.toRepairInstance(
                    uid = targetItem.uid,
                    condition = targetItem.condition,
                    isCompleted = true,
                    clientName = customer.name,
                    clientDrawable = customer.drawableName
                ),
                fairPrice = fair,
                counterOffer = initOffer,
                roundsLeft = EconomyBalance.MAX_BARGAIN_ROUNDS,
                mood = DealMood.FRIENDLY,
                lastMessage = "Присмотрел на вашей витрине «${targetItem.spec.name}»! Готов забрать за $initOffer 🪙."
            )
        } else if (roll < 0.78f) {
            val locArts = GameCatalog.allArtifacts.filter { it.locationId == currentLocation.id && !it.junkyardOnly }
                .ifEmpty { GameCatalog.spaceArtifacts }
            val art = locArts.random()
            val cond = (0.25f + Random.nextFloat() * 0.45f)
            val fair = EconomyBalance.calculateMarketPrice(art, cond, upgrades.scannerLevel)
            val initOffer = EconomyBalance.calculateInitialOffer(TradeMode.BUY_FROM_CUSTOMER, fair, customer, upgrades.charismaLevel)
            activeVisitorShowcaseUid = null
            activeVisitor = ActiveVisitor(
                uid = "vis_${System.nanoTime()}",
                customer = customer,
                mode = TradeMode.BUY_FROM_CUSTOMER,
                item = art.toRepairInstance(
                    uid = "vis_item_${System.nanoTime()}",
                    condition = cond,
                    isCompleted = false,
                    clientName = customer.name,
                    clientDrawable = customer.drawableName
                ),
                fairPrice = fair,
                counterOffer = initOffer,
                roundsLeft = EconomyBalance.MAX_BARGAIN_ROUNDS,
                mood = DealMood.NEUTRAL,
                lastMessage = "${customer.greeting} Продам «${art.name}» за $initOffer 🪙."
            )
        } else {
            val locArts = GameCatalog.allArtifacts.filter { it.locationId == currentLocation.id }
                .ifEmpty { GameCatalog.spaceArtifacts }
            val art = locArts.random()
            val cond = (0.20f + Random.nextFloat() * 0.35f)
            val fairRestored = EconomyBalance.calculateMarketPrice(art, 1.0f, upgrades.scannerLevel)
            val initOffer = EconomyBalance.calculateInitialOffer(TradeMode.CLIENT_REPAIR_ORDER, fairRestored, customer, upgrades.charismaLevel)
            activeVisitorShowcaseUid = null
            activeVisitor = ActiveVisitor(
                uid = "vis_${System.nanoTime()}",
                customer = customer,
                mode = TradeMode.CLIENT_REPAIR_ORDER,
                item = art.toRepairInstance(
                    uid = "ord_item_${System.nanoTime()}",
                    condition = cond,
                    isCompleted = false,
                    clientName = customer.name,
                    clientDrawable = customer.drawableName
                ),
                fairPrice = fairRestored,
                counterOffer = initOffer,
                roundsLeft = EconomyBalance.MAX_BARGAIN_ROUNDS,
                mood = DealMood.FRIENDLY,
                lastMessage = "Отреставрируйте мой «${art.name}»! О цене договоримся сразу после ремонта."
            )
        }
    }

    LaunchedEffect(currentLocation.id) {
        if (activeVisitor == null) spawnNextVisitor()
    }

    fun finishArtifactRepair(task: ActiveRepairTask, timedOut: Boolean) {
        activeRepair = null
        advanceQuest("q_rep", 1)
        addXp(45)

        for (i in toolsState.indices) {
            val t = toolsState[i]
            if (t.locationId == currentLocation.id && t.unlocked && t.durability > 0) {
                toolsState[i] = t.copy(durability = (t.durability - 12).coerceAtLeast(0))
            }
        }

        if (timedOut) {
            val callPolice = Random.nextFloat() < 0.50f
            if (callPolice) {
                policeRaid = PoliceRaidEvent(
                    reason = "Аварийный выброс плазмы на верстаке (таймер 01:00 истёк)! Соседи вызвали патруль.",
                    fineAmount = 160,
                    confiscateItemUid = null,
                    confiscateItemName = null
                )
            }
            statusBanner = if (callPolice) {
                "⏱ Время вышло! Ремонт завершён бесплатно, но сработала тревога — приехала полиция!"
            } else {
                "⏱ Время вышло! Аварийный сброс завершил ремонт бесплатно (патруль не заметил)."
            }
        } else {
            statusBanner = "✅ «${task.spec.name}» отреставрирован на 100%!"
        }

        if (task.isClientOrder && task.clientCustomer != null) {
            val fair = EconomyBalance.calculateMarketPrice(task.spec, 1.0f, upgrades.scannerLevel)
            val offer = EconomyBalance.calculateInitialOffer(
                TradeMode.CLIENT_REPAIR_ORDER,
                fair,
                task.clientCustomer,
                upgrades.charismaLevel
            )
            activeVisitorShowcaseUid = null
            activeVisitor = ActiveVisitor(
                uid = "ord_done_${System.nanoTime()}",
                customer = task.clientCustomer,
                mode = TradeMode.CLIENT_REPAIR_ORDER,
                item = task.spec.toRepairInstance(
                    uid = "ord_done_item_${System.nanoTime()}",
                    condition = 1.0f,
                    isCompleted = true,
                    clientName = task.clientCustomer.name,
                    clientDrawable = task.clientCustomer.drawableName
                ),
                fairPrice = fair,
                counterOffer = offer,
                roundsLeft = EconomyBalance.MAX_BARGAIN_ROUNDS,
                mood = DealMood.DELIGHTED,
                lastMessage = "Невероятно! «${task.spec.name}» как новый! Предлагаю $offer 🪙 за работу."
            )
            activeTab = GameTab.PAWNSHOP
            showBargainDialog = true
        } else {
            val marketPrice = EconomyBalance.calculateMarketPrice(task.spec, 1.0f, upgrades.scannerLevel)
            val onShowcaseCount = inventory.count { it.uid in showcaseUids }
            val putOnShowcase = onShowcaseCount < upgrades.showcaseSlots
            val newUid = "restored_${System.nanoTime()}"
            inventory.add(
                InventoryArtifact(
                    uid = newUid,
                    spec = task.spec,
                    condition = 1.0f,
                    purchasePrice = task.purchasePrice + task.repairCostPaid,
                    isRestored = true
                )
            )
            if (putOnShowcase) {
                showcaseUids.add(newUid)
                showcasePrices[newUid] = marketPrice
            }
            activeTab = GameTab.PAWNSHOP
            if (putOnShowcase) {
                statusBanner = "✨ «${task.spec.name}» выставлен на витрину по рыночной цене $marketPrice 🪙!"
            }
        }
    }

    val bgDrawableName = when (activeTab) {
        GameTab.PAWNSHOP -> currentLocation.shopBg
        GameTab.WORKSHOP -> currentLocation.workshopBg
        GameTab.TOOLS -> currentLocation.workshopBg
    }
    val bgRes = rememberDrawableRes(bgDrawableName)
    val accentColor = Color(currentLocation.accentColorHex)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF050A16))
    ) {
        if (bgRes != 0) {
            Image(
                painter = painterResource(bgRes),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = 0.34f,
                modifier = Modifier.fillMaxSize()
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF0A142B).copy(alpha = 0.92f))
                    .border(1.dp, accentColor.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Column {
                    Text(
                        text = currentLocation.title,
                        color = Color.White,
                        fontWeight = FontWeight.Black,
                        fontSize = 14.sp
                    )
                    Text(
                        text = "Ур.$level • Репутация $reputation%",
                        color = accentColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF1A2847))
                            .padding(horizontal = 9.dp, vertical = 5.dp)
                    ) {
                        Text("🪙 $credits", color = Color(0xFFFFD54F), fontWeight = FontWeight.Black, fontSize = 12.5.sp)
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF1A2847))
                            .padding(horizontal = 9.dp, vertical = 5.dp)
                    ) {
                        Text("💎 $crystals", color = Color(0xFF80D8FF), fontWeight = FontWeight.Black, fontSize = 12.5.sp)
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(accentColor.copy(alpha = 0.22f))
                            .border(1.dp, accentColor, RoundedCornerShape(10.dp))
                            .clickable { showUpgradesDialog = true }
                    ) {
                        Text("⚡", fontSize = 16.sp)
                    }
                }
            }

            Spacer(Modifier.height(6.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                allLocations.forEach { loc ->
                    val unlocked = !loc.isBuiltIn || loc.id in unlockedLocs
                    val selected = loc.title == currentLocation.title
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (selected) Color(loc.accentColorHex).copy(alpha = 0.28f)
                                else Color(0xFF0E1830).copy(alpha = 0.9f)
                            )
                            .border(
                                1.2.dp,
                                if (selected) Color(loc.accentColorHex) else Color.White.copy(alpha = 0.16f),
                                RoundedCornerShape(12.dp)
                            )
                            .clickable {
                                if (unlocked) {
                                    activeLocId = loc.id
                                    prefs.activeLocationId = loc.id
                                    spawnNextVisitor()
                                } else if (credits >= loc.unlockCost) {
                                    addCredits(-loc.unlockCost)
                                    unlockedLocs = unlockedLocs + loc.id
                                    prefs.unlockedLocations = unlockedLocs
                                    activeLocId = loc.id
                                    prefs.activeLocationId = loc.id
                                    statusBanner = "🚀 Открыт филиал: ${loc.title}!"
                                } else {
                                    statusBanner = "Нужно ${loc.unlockCost} 🪙 для открытия «${loc.title}»"
                                }
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = if (unlocked) loc.title else "🔒 ${loc.title} (${loc.unlockCost} 🪙)",
                            color = if (selected) Color.White else Color(0xFFB0BEC5),
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF13264A))
                        .border(1.dp, Color(0xFF00E5FF), RoundedCornerShape(12.dp))
                        .clickable { showCreateLocDialog = true }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text("+ Сектор", color = Color(0xFF00E5FF), fontWeight = FontWeight.Black, fontSize = 11.sp)
                }
            }

            statusBanner?.let { msg ->
                Spacer(Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF112344))
                        .border(1.dp, accentColor.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = msg,
                        color = Color.White,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "✕",
                        color = Color(0xFFB0BEC5),
                        fontSize = 12.sp,
                        modifier = Modifier.clickable { statusBanner = null }.padding(4.dp)
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            ) {
                when (activeTab) {
                    GameTab.PAWNSHOP -> {
                        activeVisitor?.let { vis ->
                            val custRes = rememberDrawableRes(vis.customer.drawableName)
                            val artRes = rememberDrawableRes(vis.artifact.drawableName)

                            Card(
                                colors = CardDefaults.cardColors(containerColor = Color(0xFF0B152D).copy(alpha = 0.96f)),
                                border = BorderStroke(1.5.dp, accentColor),
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (custRes != 0) {
                                            Image(
                                                painter = painterResource(custRes),
                                                contentDescription = null,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .size(58.dp)
                                                    .clip(CircleShape)
                                                    .border(2.dp, accentColor, CircleShape)
                                            )
                                        }
                                        Spacer(Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = when (vis.mode) {
                                                    TradeMode.BUY_FROM_CUSTOMER -> "ПОСЕТИТЕЛЬ ПРОДАЁТ АРТЕФАКТ"
                                                    TradeMode.SELL_TO_CUSTOMER -> "ПОКУПАТЕЛЬ НА ТОВАР С ВИТРИНЫ"
                                                    TradeMode.CLIENT_REPAIR_ORDER -> "КЛИЕНТСКИЙ ЗАКАЗ НА РЕМОНТ"
                                                },
                                                color = accentColor,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Black
                                            )
                                            Text(
                                                text = "${vis.customer.name} (${vis.customer.role})",
                                                color = Color.White,
                                                fontWeight = FontWeight.Black,
                                                fontSize = 14.sp
                                            )
                                            Text(
                                                text = "«${vis.dialogueLine}»",
                                                color = Color(0xFFCFD8DC),
                                                fontSize = 11.5.sp,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    Spacer(Modifier.height(10.dp))

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(Color(0xFF122142))
                                            .padding(10.dp)
                                    ) {
                                        if (artRes != 0) {
                                            Image(
                                                painter = painterResource(artRes),
                                                contentDescription = null,
                                                modifier = Modifier.size(48.dp)
                                            )
                                        }
                                        Spacer(Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(vis.artifact.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                            Text(
                                                text = "Состояние: ${(vis.artifactCondition * 100).roundToInt()}% • Рынок: ${vis.fairPrice} 🪙",
                                                color = Color(0xFF69F0AE),
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }

                                    Spacer(Modifier.height(10.dp))

                                    if (vis.mode == TradeMode.CLIENT_REPAIR_ORDER && vis.artifactCondition < 0.999f) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                            Button(
                                                onClick = {
                                                    if (activeRepair != null) {
                                                        statusBanner = "Сначала завершите текущий ремонт на верстаке!"
                                                    } else {
                                                        activeRepair = ActiveRepairTask(
                                                            uid = "client_rep_${System.nanoTime()}",
                                                            spec = vis.artifact,
                                                            condition = vis.artifactCondition,
                                                            currentProgress = 0f,
                                                            purchasePrice = 0,
                                                            repairCostPaid = 0,
                                                            isClientOrder = true,
                                                            clientCustomer = vis.customer
                                                        )
                                                        activeVisitor = null
                                                        activeVisitorShowcaseUid = null
                                                        activeTab = GameTab.WORKSHOP
                                                        statusBanner = "🛠️ Заказ клиента принят! Отреставрируйте за 01:00 для торга."
                                                    }
                                                },
                                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E676)),
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier.weight(1.4f).height(44.dp)
                                            ) {
                                                Text("🛠️ Принять в ремонт", color = Color.Black, fontWeight = FontWeight.Black, fontSize = 12.sp)
                                            }
                                            OutlinedButton(
                                                onClick = { spawnNextVisitor() },
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier.weight(0.7f).height(44.dp)
                                            ) {
                                                Text("Следующий", color = Color.White, fontSize = 11.sp)
                                            }
                                        }
                                    } else {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                            Button(
                                                onClick = { showBargainDialog = true },
                                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00B0FF)),
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier.weight(1.4f).height(44.dp)
                                            ) {
                                                Text("💬 Торговаться (${vis.counterOffer} 🪙)", color = Color.Black, fontWeight = FontWeight.Black, fontSize = 12.5.sp)
                                            }
                                            OutlinedButton(
                                                onClick = { spawnNextVisitor() },
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier.weight(0.7f).height(44.dp)
                                            ) {
                                                Text("Пропустить", color = Color.White, fontSize = 11.sp)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        Button(
                            onClick = { showJunkyardDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF9100)),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text(
                                text = "🛸 Вылазка на ${currentLocation.junkyardTitle} (Таймер 01:00)",
                                color = Color.Black,
                                fontWeight = FontWeight.Black,
                                fontSize = 13.sp
                            )
                        }

                        Spacer(Modifier.height(12.dp))

                        val showcaseList = inventory.filter { it.uid in showcaseUids }
                        Text(
                            text = "🏪 ВИТРИНА ЛОМБАРДА (${showcaseList.size}/${upgrades.showcaseSlots}) — нажмите для торга",
                            color = Color.White,
                            fontWeight = FontWeight.Black,
                            fontSize = 12.sp
                        )
                        Spacer(Modifier.height(6.dp))

                        if (showcaseList.isEmpty()) {
                            Text(
                                text = "Витрина пуста. Отреставрируйте артефакты на верстаке — они автоматически встанут сюда по рыночной цене!",
                                color = Color(0xFFB0BEC5),
                                fontSize = 11.5.sp,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        } else {
                            showcaseList.forEach { item ->
                                val itemRes = rememberDrawableRes(item.spec.drawableName)
                                val fair = EconomyBalance.calculateMarketPrice(item.spec, item.condition, upgrades.scannerLevel)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color(0xFF0E1A35).copy(alpha = 0.95f))
                                        .border(1.2.dp, Color(0xFF69F0AE).copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                                        .clickable {
                                            val buyer = clientsForLocation(currentLocation.id).random()
                                            val initBid = EconomyBalance.calculateInitialOffer(TradeMode.SELL_TO_CUSTOMER, fair, buyer, upgrades.charismaLevel)
                                            activeVisitorShowcaseUid = item.uid
                                            activeVisitor = ActiveVisitor(
                                                uid = "sell_${item.uid}_${System.nanoTime()}",
                                                customer = buyer,
                                                mode = TradeMode.SELL_TO_CUSTOMER,
                                                item = item.spec.toRepairInstance(
                                                    uid = item.uid,
                                                    condition = item.condition,
                                                    isCompleted = true,
                                                    clientName = buyer.name,
                                                    clientDrawable = buyer.drawableName
                                                ),
                                                fairPrice = fair,
                                                counterOffer = initBid,
                                                roundsLeft = EconomyBalance.MAX_BARGAIN_ROUNDS,
                                                mood = DealMood.FRIENDLY,
                                                lastMessage = "Отличный экземпляр «${item.spec.name}»! Готов взять за $initBid 🪙."
                                            )
                                            showBargainDialog = true
                                        }
                                        .padding(10.dp)
                                ) {
                                    if (itemRes != 0) {
                                        Image(painter = painterResource(itemRes), contentDescription = null, modifier = Modifier.size(48.dp))
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.spec.name, color = Color.White, fontWeight = FontWeight.Black, fontSize = 13.sp)
                                        Text(
                                            text = "Рыночная цена: $fair 🪙 • Нажмите для торга",
                                            color = Color(0xFF69F0AE),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color(0xFF00C853))
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Text("💬 Торг", color = Color.White, fontWeight = FontWeight.Black, fontSize = 11.5.sp)
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(12.dp))

                        val warehouseList = inventory.filter { it.uid !in showcaseUids }
                        Text(
                            text = "📦 СКЛАД НАХОДОК (${warehouseList.size})",
                            color = Color(0xFFFFD54F),
                            fontWeight = FontWeight.Black,
                            fontSize = 12.sp
                        )
                        Spacer(Modifier.height(6.dp))

                        warehouseList.forEach { item ->
                            val itemRes = rememberDrawableRes(item.spec.drawableName)
                            val repCost = EconomyBalance.calculateRepairCost(item.spec, item.condition, upgrades.workshopLevel)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0xFF0C162C))
                                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(14.dp))
                                    .padding(10.dp)
                            ) {
                                if (itemRes != 0) {
                                    Image(painter = painterResource(itemRes), contentDescription = null, modifier = Modifier.size(44.dp))
                                }
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.spec.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                                    Text(
                                        text = "Состояние: ${(item.condition * 100).roundToInt()}% • После ремонта: ~${EconomyBalance.calculateMarketPrice(item.spec, 1f, upgrades.scannerLevel)} 🪙",
                                        color = Color(0xFFB0BEC5),
                                        fontSize = 10.5.sp
                                    )
                                }
                                if (item.isRestored) {
                                    Button(
                                        onClick = {
                                            if (inventory.count { it.uid in showcaseUids } < upgrades.showcaseSlots) {
                                                val fair = EconomyBalance.calculateMarketPrice(item.spec, 1f, upgrades.scannerLevel)
                                                showcaseUids.add(item.uid)
                                                showcasePrices[item.uid] = fair
                                            } else {
                                                statusBanner = "Нет свободных мест на витрине! Улучшите витрину (⚡)."
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E676)),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text("На витрину", color = Color.Black, fontWeight = FontWeight.Black, fontSize = 11.sp)
                                    }
                                } else {
                                    Button(
                                        onClick = {
                                            if (activeRepair != null) {
                                                statusBanner = "Верстак уже занят!"
                                            } else if (credits >= repCost) {
                                                addCredits(-repCost)
                                                inventory.removeAll { it.uid == item.uid }
                                                showcaseUids.remove(item.uid)
                                                showcasePrices.remove(item.uid)
                                                activeRepair = ActiveRepairTask(
                                                    uid = "rep_${System.nanoTime()}",
                                                    spec = item.spec,
                                                    condition = item.condition,
                                                    currentProgress = 0f,
                                                    purchasePrice = item.purchasePrice,
                                                    repairCostPaid = repCost
                                                )
                                                activeTab = GameTab.WORKSHOP
                                            } else {
                                                statusBanner = "Недостаточно кредитов для ремонта ($repCost 🪙)"
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00B0FF)),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text("Чинить ($repCost 🪙)", color = Color.Black, fontWeight = FontWeight.Black, fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }

                    GameTab.WORKSHOP -> {
                        val task = activeRepair
                        if (task == null) {
                            GlassBevelPanel(accentColor = accentColor) {
                                Text(
                                    text = "🛠️ ВЕРСТАК СВОБОДЕН",
                                    color = Color.White,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 15.sp
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "Выберите повреждённый артефакт со склада или примите клиентский заказ во вкладке «Витрина». На каждую реставрацию даётся 01:00!",
                                    color = Color(0xFFCFD8DC),
                                    fontSize = 12.sp
                                )
                                Spacer(Modifier.height(10.dp))
                                Button(
                                    onClick = { activeTab = GameTab.PAWNSHOP },
                                    colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Перейти к витрине и складу", color = Color.Black, fontWeight = FontWeight.Black)
                                }
                            }
                        } else {
                            val mgSpec = remember(task.uid) {
                                MinigameRegistry.forArtifact(task.spec, task.spec.primaryDamage, prefs)
                            }
                            val locTools = toolsState.filter { it.locationId == currentLocation.id && it.unlocked }
                            val speedMult = if (locTools.isEmpty()) 1.0f else locTools.map { it.speedMultiplier }.average().toFloat()

                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("ПРОГРЕСС РЕСТАВРАЦИИ", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                    Text("${(task.currentProgress * 100).roundToInt()}%", color = accentColor, fontWeight = FontWeight.Black, fontSize = 12.sp)
                                }
                                Spacer(Modifier.height(4.dp))
                                LinearProgressIndicator(
                                    progress = { task.currentProgress.coerceIn(0f, 1f) },
                                    color = accentColor,
                                    trackColor = Color(0xFF18243E),
                                    modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp))
                                )
                                Spacer(Modifier.height(10.dp))

                                ArtifactMinigameStage(
                                    spec = mgSpec,
                                    speedMultiplier = speedMult,
                                    timeLimitSec = 60,
                                    onTimeExpired = {
                                        finishArtifactRepair(task, timedOut = true)
                                    },
                                    onSkipWithAd = {
                                        finishArtifactRepair(task, timedOut = false)
                                    },
                                    onProgressDelta = { delta ->
                                        val cur = activeRepair ?: return@ArtifactMinigameStage
                                        val next = (cur.currentProgress + delta).coerceIn(0f, 1f)
                                        if (next >= 1f) {
                                            finishArtifactRepair(cur, timedOut = false)
                                        } else {
                                            activeRepair = cur.copy(currentProgress = next)
                                        }
                                    }
                                )
                            }
                        }
                    }

                    GameTab.TOOLS -> {
                        Text(
                            text = "🧰 ИНСТРУМЕНТЫ СЕКТОРА (${currentLocation.title})",
                            color = Color.White,
                            fontWeight = FontWeight.Black,
                            fontSize = 13.sp
                        )
                        Text(
                            text = "Калибровка инструмента проходит в логической мини-игре за 01:00. При провале таймера инструмент ломается безвозвратно!",
                            color = Color(0xFFFFAB40),
                            fontSize = 11.sp
                        )
                        Spacer(Modifier.height(8.dp))

                        val locTools = toolsState.filter { it.locationId == currentLocation.id }
                        locTools.forEach { tool ->
                            val toolRes = rememberDrawableRes(tool.drawableName)
                            Card(
                                colors = CardDefaults.cardColors(containerColor = Color(0xFF0C162E)),
                                border = BorderStroke(1.dp, if (tool.unlocked) accentColor.copy(alpha = 0.5f) else Color.White.copy(alpha = 0.15f)),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(12.dp)
                                ) {
                                    if (toolRes != 0) {
                                        Image(painter = painterResource(toolRes), contentDescription = null, modifier = Modifier.size(50.dp))
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${tool.name} (Ур.${tool.level})", color = Color.White, fontWeight = FontWeight.Black, fontSize = 13.sp)
                                        Text(tool.description, color = Color(0xFFB0BEC5), fontSize = 11.sp)
                                        if (tool.unlocked) {
                                            Text(
                                                text = "Ресурс: ${tool.durability}/${tool.maxDurability} • Скорость: x${String.format("%.2f", tool.speedMultiplier)}",
                                                color = if (tool.durability < 35) Color(0xFFFF5252) else Color(0xFF69F0AE),
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }

                                    if (!tool.unlocked) {
                                        Button(
                                            onClick = {
                                                if (credits >= tool.unlockCost) {
                                                    addCredits(-tool.unlockCost)
                                                    val idx = toolsState.indexOfFirst { it.id == tool.id }
                                                    if (idx >= 0) toolsState[idx] = tool.copy(unlocked = true)
                                                } else {
                                                    statusBanner = "Недостаточно кредитов (${tool.unlockCost} 🪙)"
                                                }
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E676)),
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Text("${tool.unlockCost} 🪙", color = Color.Black, fontWeight = FontWeight.Black, fontSize = 11.sp)
                                        }
                                    } else {
                                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Button(
                                                onClick = {
                                                    if (credits >= tool.upgradeCost) {
                                                        addCredits(-tool.upgradeCost)
                                                        val idx = toolsState.indexOfFirst { it.id == tool.id }
                                                        if (idx >= 0) toolsState[idx] = tool.copy(level = tool.level + 1, durability = tool.maxDurability)
                                                    }
                                                },
                                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00B0FF)),
                                                shape = RoundedCornerShape(8.dp),
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                            ) {
                                                Text("Апгрейд ${tool.upgradeCost} 🪙", color = Color.Black, fontWeight = FontWeight.Black, fontSize = 10.sp)
                                            }

                                            if (tool.durability < tool.maxDurability) {
                                                Button(
                                                    onClick = {
                                                        calibratingTool = tool
                                                        toolCalibrationProgress = 0f
                                                    },
                                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF9100)),
                                                    shape = RoundedCornerShape(8.dp),
                                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                                ) {
                                                    Text("Починить (01:00)", color = Color.Black, fontWeight = FontWeight.Black, fontSize = 10.sp)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(6.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                GameTab.entries.forEach { tab ->
                    val selected = activeTab == tab
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) accentColor.copy(alpha = 0.28f) else Color(0xFF0B1429))
                            .border(1.4.dp, if (selected) accentColor else Color.White.copy(alpha = 0.16f), RoundedCornerShape(14.dp))
                            .clickable { activeTab = tab }
                    ) {
                        Text(
                            text = "${tab.icon} ${tab.title}",
                            color = if (selected) Color.White else Color(0xFFB0BEC5),
                            fontWeight = FontWeight.Black,
                            fontSize = 12.5.sp
                        )
                    }
                }
            }
        }

        calibratingTool?.let { tool ->
            val calSpec = remember(tool.id) { MinigameRegistry.forToolCalibration(tool) }
            Dialog(
                onDismissRequest = {},
                properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false, usePlatformDefaultWidth = false)
            ) {
                Box(modifier = Modifier.fillMaxWidth(0.94f)) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        LinearProgressIndicator(
                            progress = { toolCalibrationProgress.coerceIn(0f, 1f) },
                            color = Color(0xFFFFB300),
                            trackColor = Color(0xFF18243E),
                            modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp))
                        )
                        Spacer(Modifier.height(8.dp))
                        ArtifactMinigameStage(
                            spec = calSpec,
                            speedMultiplier = 1.15f,
                            timeLimitSec = 60,
                            onTimeExpired = {
                                toolsState.removeAll { it.id == tool.id }
                                calibratingTool = null
                                statusBanner = "💥 ПРОВАЛ КАЛИБРОВКИ! «${tool.name}» сгорел полностью — только на выброс!"
                            },
                            onSkipWithAd = {
                                val idx = toolsState.indexOfFirst { it.id == tool.id }
                                if (idx >= 0) toolsState[idx] = tool.copy(durability = tool.maxDurability)
                                calibratingTool = null
                                statusBanner = "📺 «${tool.name}» откалиброван на 100%!"
                            },
                            onProgressDelta = { delta ->
                                val next = (toolCalibrationProgress + delta).coerceIn(0f, 1f)
                                if (next >= 1f) {
                                    val idx = toolsState.indexOfFirst { it.id == tool.id }
                                    if (idx >= 0) toolsState[idx] = tool.copy(durability = tool.maxDurability)
                                    calibratingTool = null
                                    statusBanner = "✅ «${tool.name}» полностью восстановлен!"
                                } else {
                                    toolCalibrationProgress = next
                                }
                            }
                        )
                    }
                }
            }
        }

        if (showBargainDialog && activeVisitor != null) {
            val vis = activeVisitor!!
            val showcaseUid = activeVisitorShowcaseUid
            BargainDialog(
                visitor = vis,
                credits = credits,
                scannerLevel = upgrades.scannerLevel,
                onDismiss = { showBargainDialog = false },
                onAcceptCurrentOffer = {
                    val price = vis.counterOffer
                    when (vis.mode) {
                        TradeMode.BUY_FROM_CUSTOMER -> {
                            if (credits >= price) {
                                addCredits(-price)
                                inventory.add(
                                    InventoryArtifact(
                                        uid = "buy_${System.nanoTime()}",
                                        spec = vis.artifact,
                                        condition = vis.artifactCondition,
                                        purchasePrice = price,
                                        isRestored = false
                                    )
                                )
                                statusBanner = "🤝 Куплен «${vis.artifact.name}» за $price 🪙! Отправьте на верстак."
                            }
                        }
                        TradeMode.SELL_TO_CUSTOMER -> {
                            addCredits(price)
                            showcaseUid?.let { uid ->
                                inventory.removeAll { it.uid == uid }
                                showcaseUids.remove(uid)
                                showcasePrices.remove(uid)
                            }
                            advanceQuest("q_deal", 1)
                            addXp(40)
                            statusBanner = "💰 Продано «${vis.artifact.name}» за $price 🪙!"
                        }
                        TradeMode.CLIENT_REPAIR_ORDER -> {
                            addCredits(price)
                            advanceQuest("q_deal", 1)
                            addXp(55)
                            statusBanner = "🏆 Заказ сдан клиенту за $price 🪙!"
                        }
                    }
                    showBargainDialog = false
                    activeVisitorShowcaseUid = null
                    spawnNextVisitor()
                },
                onSubmitCounterOffer = { proposed ->
                    val res = EconomyBalance.evaluateCounterOffer(vis, proposed, upgrades.charismaLevel)
                    if (res.accepted) {
                        when (vis.mode) {
                            TradeMode.BUY_FROM_CUSTOMER -> {
                                addCredits(-res.finalPrice)
                                inventory.add(
                                    InventoryArtifact(
                                        uid = "buy_${System.nanoTime()}",
                                        spec = vis.artifact,
                                        condition = vis.artifactCondition,
                                        purchasePrice = res.finalPrice,
                                        isRestored = false
                                    )
                                )
                                statusBanner = "🤝 Сторговались! Куплено за ${res.finalPrice} 🪙."
                            }
                            TradeMode.SELL_TO_CUSTOMER -> {
                                addCredits(res.finalPrice)
                                showcaseUid?.let { uid ->
                                    inventory.removeAll { it.uid == uid }
                                    showcaseUids.remove(uid)
                                    showcasePrices.remove(uid)
                                }
                                advanceQuest("q_deal", 1)
                                addXp(45)
                                statusBanner = "💰 Сторговались! Продано за ${res.finalPrice} 🪙!"
                            }
                            TradeMode.CLIENT_REPAIR_ORDER -> {
                                addCredits(res.finalPrice)
                                advanceQuest("q_deal", 1)
                                addXp(60)
                                statusBanner = "🏆 Клиент принял цену ${res.finalPrice} 🪙!"
                            }
                        }
                        showBargainDialog = false
                        activeVisitorShowcaseUid = null
                        spawnNextVisitor()
                    } else if (res.triggerPolice) {
                        showBargainDialog = false
                        policeRaid = PoliceRaidEvent(
                            reason = "Покупатель пожаловался на спекуляцию! Цена значительно выше средней рыночной (${vis.fairPrice} 🪙).",
                            fineAmount = (vis.fairPrice * 0.45f).roundToInt().coerceAtLeast(140),
                            confiscateItemUid = showcaseUid,
                            confiscateItemName = vis.artifact.name
                        )
                        activeVisitorShowcaseUid = null
                        spawnNextVisitor()
                    } else if (res.walkedAway) {
                        statusBanner = "😒 ${vis.customer.name}: «${res.reply}»"
                        showBargainDialog = false
                        activeVisitorShowcaseUid = null
                        spawnNextVisitor()
                    } else {
                        activeVisitor = vis.copy(
                            counterOffer = res.finalPrice,
                            roundsLeft = (vis.roundsLeft - 1).coerceAtLeast(0),
                            mood = res.newMood,
                            lastMessage = res.reply
                        )
                    }
                },
                onRejectVisitor = {
                    showBargainDialog = false
                    activeVisitorShowcaseUid = null
                    spawnNextVisitor()
                }
            )
        }

        if (showJunkyardDialog) {
            JunkyardTimedMinigameDialog(
                location = currentLocation,
                credits = credits,
                level = level,
                prefs = prefs,
                onDismiss = { showJunkyardDialog = false },
                onLootClaimed = { art, bonus ->
                    addCredits(bonus)
                    inventory.add(
                        InventoryArtifact(
                            uid = "junk_${System.nanoTime()}",
                            spec = art,
                            condition = 0.32f,
                            purchasePrice = 0,
                            isRestored = false
                        )
                    )
                    advanceQuest("q_junk", 1)
                    addXp(35)
                    showJunkyardDialog = false
                    statusBanner = "🛸 С добычей! «${art.name}» отправлен на склад."
                },
                onGuardBribedWithCash = { cost ->
                    addCredits(-cost)
                },
                onWatchAdEscapeGuard = {
                    AdMediationStub.showRewardedAd(context, "junkyard_guard_escape") {}
                }
            )
        }

        policeRaid?.let { raid ->
            PoliceRaidDialog(
                raid = raid,
                credits = credits,
                onPayFine = {
                    addCredits(-raid.fineAmount)
                    reputation = (reputation - raid.reputationPenalty).coerceAtLeast(0)
                    prefs.reputation = reputation
                    raid.confiscateItemUid?.let { uid ->
                        inventory.removeAll { it.uid == uid }
                        showcaseUids.remove(uid)
                        showcasePrices.remove(uid)
                    }
                    policeRaid = null
                    statusBanner = "🚨 Штраф ${raid.fineAmount} 🪙 оплачен. Репутация снижена."
                },
                onWatchAdBribePolice = {
                    policeRaid = null
                    statusBanner = "📺 Лицензия подтверждена! Полиция закрыла дело без штрафа."
                }
            )
        }

        if (showUpgradesDialog) {
            UpgradesAndQuestsDialog(
                credits = credits,
                crystals = crystals,
                upgrades = upgrades,
                quests = quests,
                onDismiss = { showUpgradesDialog = false },
                onUpgradeWorkshop = {
                    val cost = upgrades.workshopLevel * 320
                    if (credits >= cost) {
                        addCredits(-cost)
                        upgrades = upgrades.copy(workshopLevel = upgrades.workshopLevel + 1)
                        prefs.saveUpgrades(upgrades)
                    }
                },
                onUpgradeShowcase = {
                    val cost = upgrades.showcaseSlots * 380
                    if (credits >= cost) {
                        addCredits(-cost)
                        upgrades = upgrades.copy(showcaseSlots = upgrades.showcaseSlots + 1)
                        prefs.saveUpgrades(upgrades)
                    }
                },
                onUpgradeScanner = {
                    val cost = upgrades.scannerLevel * 350
                    if (credits >= cost) {
                        addCredits(-cost)
                        upgrades = upgrades.copy(scannerLevel = upgrades.scannerLevel + 1)
                        prefs.saveUpgrades(upgrades)
                    }
                },
                onUpgradeCharisma = {
                    val cost = upgrades.charismaLevel * 340
                    if (credits >= cost) {
                        addCredits(-cost)
                        upgrades = upgrades.copy(charismaLevel = upgrades.charismaLevel + 1)
                        prefs.saveUpgrades(upgrades)
                    }
                },
                onClaimQuest = { qId ->
                    val idx = quests.indexOfFirst { it.id == qId }
                    if (idx >= 0 && !quests[idx].claimed && quests[idx].progress >= quests[idx].target) {
                        val q = quests[idx]
                        addCredits(q.rewardCredits)
                        addCrystals(q.rewardCrystals)
                        quests[idx] = q.copy(claimed = true)
                    }
                }
            )
        }

        if (showCreateLocDialog) {
            CreateCustomLocationDialog(
                onDismiss = { showCreateLocDialog = false },
                onCreate = { newLoc ->
                    customLocations = customLocations + newLoc
                    prefs.saveCustomLocations(customLocations)
                    showCreateLocDialog = false
                    statusBanner = "🌌 Создан новый сектор: ${newLoc.title}!"
                }
            )
        }
    }
}
```[cite: 54, 55, 56]
