package com.marchik60.galacticpawnshop

import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.roundToInt
import kotlin.random.Random

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            GalacticPawnshopApp()
        }
    }
}

@Composable
fun rememberDrawableRes(name: String): Int {
    val context = LocalContext.current
    return remember(name) {
        if (name.isBlank()) 0
        else context.resources.getIdentifier(name, "drawable", context.packageName)
    }
}

class SoundFeedbackHelper(private val storage: GamePrefsStorage) {
    private val toneGen = try {
        ToneGenerator(AudioManager.STREAM_MUSIC, 45)
    } catch (_: Exception) {
        null
    }

    fun playCoin() {
        if (storage.soundEnabled) toneGen?.startTone(ToneGenerator.TONE_PROP_ACK, 90)
    }

    fun playToolTick() {
        if (storage.soundEnabled) toneGen?.startTone(ToneGenerator.TONE_PROP_BEEP, 25)
    }

    fun playPolice() {
        if (storage.soundEnabled) toneGen?.startTone(ToneGenerator.TONE_CDMA_EMERGENCY_RINGBACK, 280)
    }
}

@Composable
fun GalacticPawnshopApp() {
    val context = LocalContext.current
    val storage = remember { GamePrefsStorage(context) }
    val sound = remember { SoundFeedbackHelper(storage) }

    var credits by remember { mutableIntStateOf(storage.credits) }
    var crystals by remember { mutableIntStateOf(storage.crystals) }
    var level by remember { mutableIntStateOf(storage.level) }
    var exp by remember { mutableIntStateOf(storage.exp) }
    var energy by remember { mutableIntStateOf(storage.energy) }
    var maxEnergy by remember { mutableIntStateOf(storage.maxEnergy) }
    var isVip by remember { mutableStateOf(storage.isVip) }

    val energyRegenIntervalSec = if (isVip) 240 else 720
    var energyRegenCountdown by remember { mutableIntStateOf(energyRegenIntervalSec) }
    var showEnergyTimerDialog by remember { mutableStateOf(false) }

    var currentLocation by remember { mutableStateOf(GameCatalog.locations.first()) }
    var currentBg by remember { mutableStateOf(storage.selectedBg) }
    val purchasedBgs = remember { mutableStateListOf<String>().apply { addAll(storage.getUnlockedSet("purchased_bgs")) } }

    val unlockedArtifacts = remember { mutableStateListOf<String>().apply { addAll(storage.getUnlockedSet("codex_arts")) } }
    val unlockedClients = remember { mutableStateListOf<String>().apply { addAll(storage.getUnlockedSet("codex_clients")) } }

    val ownedTools = remember { mutableStateListOf<OwnedToolState>() }
    var selectedToolId by remember { mutableStateOf("hack_DUST") }
    var toolInRepairMiniGame by remember { mutableStateOf<OwnedToolState?>(null) }

    val warehouse = remember { mutableStateListOf<RepairItemInstance>() }
    val shopListings = remember { mutableStateListOf<ShopListing>() }

    val hallVisitors = remember { mutableStateListOf<HallVisitor>() }
    var selectedVisitorUid by remember { mutableStateOf<String?>(null) }
    var askPriceSlider by remember { mutableFloatStateOf(400f) }

    var activeScreen by remember { mutableStateOf("Верстак") }
    var showVipModal by remember { mutableStateOf(false) }
    var statusBanner by remember { mutableStateOf("Добро пожаловать в Галактический Ломбард!") }

    var buyerRageCount by remember { mutableIntStateOf(0) }
    var showBuyerRagePoliceModal by remember { mutableStateOf(false) }

    var showJunkyardGuardModal by remember { mutableStateOf(false) }

    var policePenalty by remember { mutableIntStateOf(0) }
    var showPoliceDialog by remember { mutableStateOf(false) }
    var visitorUidToRemoveAfterPolice by remember { mutableStateOf<String?>(null) }

    val stats = remember { mutableStateOf(GameStatistics()) }
    var adWatchCountToday by remember { mutableIntStateOf(0) }

    fun syncStorage() {
        storage.credits = credits
        storage.crystals = crystals
        storage.level = level
        storage.exp = exp
        storage.energy = energy
        storage.maxEnergy = maxEnergy
        storage.isVip = isVip
        storage.selectedBg = currentBg
        storage.saveUnlockedSet("purchased_bgs", purchasedBgs.toSet())
        storage.saveUnlockedSet("codex_arts", unlockedArtifacts.toSet())
        storage.saveUnlockedSet("codex_clients", unlockedClients.toSet())
    }

    fun grantExp(points: Int) {
        exp += points
        val need = level * 220
        if (exp >= need) {
            exp -= need
            level += 1
            statusBanner = "🎉 Новый уровень: $level! Открыты новые интерьеры и клиенты."
        }
        syncStorage()
    }

    fun trySpawnVisitor() {
        val regularQueueCount = hallVisitors.count { !it.isFromWarehouse }
        if (regularQueueCount >= 3) return
        val locClients = GameCatalog.allClients.filter { it.locationId == currentLocation.id }
        if (locClients.isEmpty()) return

        val freeListings = shopListings.filter { listing ->
            hallVisitors.none { it.targetListingUid == listing.uid }
        }
        val spawnBuyer = freeListings.isNotEmpty() && (hallVisitors.count { it.type == VisitorType.REPAIR_ORDER && !it.isFromWarehouse } >= 2 || Random.nextInt(100) < 55)

        val client = locClients.random()
        if (client.id !in unlockedClients) unlockedClients.add(client.id)

        if (spawnBuyer) {
            val listing = freeListings.random()
            val offer = (listing.askPrice * Random.nextDouble(0.85, 1.05)).roundToInt()
            val visitor = HallVisitor(
                uid = "vis_${System.currentTimeMillis()}_${Random.nextInt(999)}",
                type = VisitorType.SHOP_BUYER,
                client = client,
                targetListingUid = listing.uid,
                targetItemName = listing.customTitle,
                buyerOfferPrice = offer
            )
            hallVisitors.add(visitor)
            if (selectedVisitorUid == null) {
                selectedVisitorUid = visitor.uid
                buyerRageCount = 0
                askPriceSlider = listing.askPrice.toFloat()
            }
            statusBanner = "🌐 Покупатель ${client.name} пришёл за лотом «${listing.customTitle}»!"
        } else {
            val locArts = GameCatalog.allArtifacts.filter { it.locationId == currentLocation.id && !it.junkyardOnly }
            if (locArts.isEmpty()) return
            val art = locArts.random()
            if (art.id !in unlockedArtifacts) unlockedArtifacts.add(art.id)

            val minB = (art.baseValue * 1.15f).roundToInt()
            val maxB = (art.baseValue * 1.55f).roundToInt()
            val instance = RepairItemInstance(
                uid = "ord_${System.currentTimeMillis()}_${Random.nextInt(999)}",
                artifact = art,
                conditionPercent = Random.nextInt(15, 40),
                activeDamage = art.primaryDamage,
                secondaryPending = art.secondaryDamage
            )
            val visitor = HallVisitor(
                uid = "vis_${System.currentTimeMillis()}_${Random.nextInt(999)}",
                type = VisitorType.REPAIR_ORDER,
                client = client,
                repairItem = instance,
                minBudget = minB,
                maxBudget = maxB
            )
            hallVisitors.add(visitor)
            if (selectedVisitorUid == null) {
                selectedVisitorUid = visitor.uid
                askPriceSlider = ((minB + maxB) / 2f)
            }
        }
        syncStorage()
    }

    LaunchedEffect(Unit) {
        repeat(2) { trySpawnVisitor() }
        while (true) {
            delay(1000L)
            stats.value.secondsPlayed += 1L
            val regularCount = hallVisitors.count { !it.isFromWarehouse }
            if (stats.value.secondsPlayed % 14L == 0L && regularCount < 3) {
                trySpawnVisitor()
            }

            val interval = if (isVip) 240 else 720
            if (energy < maxEnergy) {
                if (energyRegenCountdown > 1) {
                    energyRegenCountdown -= 1
                } else {
                    energy += 1
                    energyRegenCountdown = interval
                    syncStorage()
                }
            } else {
                energyRegenCountdown = interval
            }
        }
    }

    val activeVisitor = hallVisitors.firstOrNull { it.uid == selectedVisitorUid } ?: hallVisitors.firstOrNull()

    LaunchedEffect(activeVisitor?.uid, activeVisitor?.repairItem?.activeDamage, currentLocation.id) {
        val dmg = activeVisitor?.repairItem?.activeDamage ?: return@LaunchedEffect
        val matching = ownedTools.filter { it.spec.locationId == currentLocation.id && it.spec.damageType == dmg }
        selectedToolId = matching.maxByOrNull { it.spec.level }?.spec?.id ?: "hack_${dmg.name}"
    }

    val isAnimatedBg = currentBg.contains("_anim_")
    val bgRes = rememberDrawableRes(currentBg)
    val isLaptopOpen = activeScreen == "Сайт"

    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF090D16))) {
        if (bgRes != 0) {
            Image(
                painter = painterResource(id = bgRes),
                contentDescription = null,
                modifier = Modifier
                    .fillMaxSize()
                    .blur(if (isLaptopOpen || showVipModal || toolInRepairMiniGame != null || showJunkyardGuardModal || showBuyerRagePoliceModal) 10.dp else 0.dp),
                contentScale = ContentScale.Crop
            )
        }

        Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.25f)))
        AmbientLocationOverlay(locationId = currentLocation.id, isAnimatedBg = isAnimatedBg)

        Column(modifier = Modifier.fillMaxSize()) {
            TopHudBar(
                level = level,
                exp = exp,
                credits = credits,
                crystals = crystals,
                energy = energy,
                maxEnergy = maxEnergy,
                isVip = isVip,
                locationName = currentLocation.name,
                onEnergyClick = { showEnergyTimerDialog = true },
                onOpenVip = { showVipModal = true }
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF101726).copy(alpha = 0.85f))
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Text(
                    text = statusBanner,
                    color = Color(0xFFE0F7FA),
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (activeScreen) {
                    "Верстак" -> WorkshopTabContent(
                        visitors = hallVisitors,
                        activeVisitor = activeVisitor,
                        locationId = currentLocation.id,
                        ownedTools = ownedTools,
                        selectedToolId = selectedToolId,
                        askPriceSlider = askPriceSlider,
                        buyerRageCount = buyerRageCount,
                        onSelectVisitor = { vis ->
                            selectedVisitorUid = vis.uid
                            buyerRageCount = 0
                            askPriceSlider = if (vis.type == VisitorType.SHOP_BUYER) {
                                vis.buyerOfferPrice.toFloat()
                            } else {
                                ((vis.minBudget + vis.maxBudget) / 2f)
                            }
                        },
                        onSelectTool = { selectedToolId = it },
                        onOpenToolRepair = { toolState -> toolInRepairMiniGame = toolState },
                        onAcceptOrder = {
                            val vis = activeVisitor ?: return@WorkshopTabContent
                            vis.orderAccepted = true
                            val item = vis.repairItem
                            if (item != null) {
                                val hasProperTool = ownedTools.any {
                                    it.spec.locationId == currentLocation.id &&
                                        it.spec.damageType == item.activeDamage &&
                                        (it.spec.isInfinite || it.durability > 0)
                                }
                                val dmgTitle = item.activeDamage.getLocalizedDamageTitle(currentLocation.id)
                                statusBanner = if (hasProperTool) {
                                    "Заказ принят! Отреставрируйте «${item.artifact.name}»."
                                } else {
                                    "⚠️ Нет инструмента для локации ($dmgTitle)! Доступна только халтура."
                                }
                            }
                        },
                        onDeclineVisitor = {
                            val vis = activeVisitor ?: return@WorkshopTabContent
                            buyerRageCount = 0
                            if (vis.isFromWarehouse && vis.repairItem != null) {
                                if (warehouse.size < 20) warehouse.add(vis.repairItem)
                                statusBanner = "Предмет «${vis.repairItem.artifact.name}» возвращён на Склад."
                            } else {
                                statusBanner = "Посетитель ${vis.client.name} ушёл."
                            }
                            hallVisitors.remove(vis)
                            selectedVisitorUid = hallVisitors.firstOrNull()?.uid
                            trySpawnVisitor()
                        },
                        onRepairTick = { mult ->
                            sound.playToolTick()
                            val tool = ownedTools.firstOrNull { it.spec.id == selectedToolId }
                            if (tool != null && !tool.spec.isInfinite && tool.durability > 0) {
                                tool.durability = (tool.durability - 1).coerceAtLeast(0)
                                if (tool.durability == 0) {
                                    statusBanner = "⚠️ Инструмент «${tool.spec.name}» (${tool.spec.brokenLabel})! Нажмите для починки."
                                }
                            } else if (selectedToolId.startsWith("hack_")) {
                                activeVisitor?.repairItem?.usedHackJob = true
                            }
                            activeVisitor?.repairItem?.let {
                                it.conditionPercent = (it.conditionPercent + (mult * 2).roundToInt()).coerceAtMost(100)
                            }
                        },
                        onRepairStageDone = {
                            val item = activeVisitor?.repairItem ?: return@WorkshopTabContent
                            if (item.secondaryPending != null) {
                                item.activeDamage = item.secondaryPending!!
                                item.secondaryPending = null
                                statusBanner = "Первый этап готов! Далее: ${item.activeDamage.getLocalizedDamageTitle(currentLocation.id)}"
                            } else {
                                item.isCompleted = true
                                item.conditionPercent = if (item.usedHackJob) Random.nextInt(68, 86) else 100
                                statusBanner = if (activeVisitor?.isFromWarehouse == true) {
                                    "✨ Артефакт со склада восстановлен на ${item.conditionPercent}%! Отправьте на Склад или Сайт."
                                } else {
                                    "✨ Реставрация завершена! Назначьте цену сдачи."
                                }
                            }
                        },
                        onPriceSliderChange = { askPriceSlider = it },
                        onFinishWarehouseItem = { sendToLaptop ->
                            val vis = activeVisitor ?: return@WorkshopTabContent
                            val ordItem = vis.repairItem ?: return@WorkshopTabContent
                            stats.value.totalRestored += 1
                            if (ordItem.conditionPercent >= 98) stats.value.idealRestorations += 1
                            grantExp(70)

                            if (sendToLaptop && shopListings.size < 6) {
                                shopListings.add(
                                    ShopListing(
                                        uid = ordItem.uid,
                                        item = ordItem,
                                        customTitle = ordItem.artifact.name,
                                        askPrice = (ordItem.artifact.baseValue * 1.45f).roundToInt()
                                    )
                                )
                                hallVisitors.remove(vis)
                                selectedVisitorUid = hallVisitors.firstOrNull()?.uid
                                activeScreen = "Сайт"
                                statusBanner = "💻 Восстановленный «${ordItem.artifact.name}» выставлен на сайт!"
                            } else {
                                if (warehouse.size < 20) warehouse.add(ordItem)
                                hallVisitors.remove(vis)
                                selectedVisitorUid = hallVisitors.firstOrNull()?.uid
                                statusBanner = "📦 Восстановленный «${ordItem.artifact.name}» убран на Склад!"
                            }
                            syncStorage()
                        },
                        onFinishRepairDeal = { honestHackAdmit ->
                            val vis = activeVisitor ?: return@WorkshopTabContent
                            val ordItem = vis.repairItem ?: return@WorkshopTabContent
                            val finalPrice = if (honestHackAdmit) (askPriceSlider * 0.75f).roundToInt() else askPriceSlider.roundToInt()
                            val profit = finalPrice - ordItem.artifact.baseValue

                            if (!honestHackAdmit && finalPrice > vis.maxBudget * 1.25f) {
                                sound.playPolice()
                                policePenalty = (finalPrice * 0.6f).roundToInt()
                                stats.value.policeVisits += 1
                                visitorUidToRemoveAfterPolice = vis.uid
                                showPoliceDialog = true
                                return@WorkshopTabContent
                            }

                            if (ordItem.usedHackJob && !honestHackAdmit && Random.nextBoolean()) {
                                sound.playPolice()
                                policePenalty = 350
                                stats.value.policeVisits += 1
                                visitorUidToRemoveAfterPolice = vis.uid
                                statusBanner = "😱 Клиент заметил халтуру и вызвал патруль!"
                                showPoliceDialog = true
                                return@WorkshopTabContent
                            }

                            credits += finalPrice
                            sound.playCoin()
                            stats.value.totalRestored += 1
                            stats.value.successfulDeals += 1
                            stats.value.totalEarned += finalPrice
                            if (profit > stats.value.bestProfit) stats.value.bestProfit = profit
                            if (ordItem.conditionPercent >= 98) stats.value.idealRestorations += 1

                            val bonusExp = if (finalPrice <= vis.minBudget || honestHackAdmit) 95 else 60
                            grantExp(bonusExp)

                            if ((finalPrice <= vis.minBudget || honestHackAdmit) && Random.nextInt(100) < 25 && warehouse.size < 20) {
                                val giftArt = GameCatalog.allArtifacts.filter { it.locationId == currentLocation.id }.random()
                                val giftReady = Random.nextBoolean()
                                warehouse.add(
                                    RepairItemInstance(
                                        uid = "gift_${System.currentTimeMillis()}",
                                        artifact = giftArt,
                                        conditionPercent = if (giftReady) 100 else 25,
                                        activeDamage = giftArt.primaryDamage,
                                        secondaryPending = null,
                                        isCompleted = giftReady,
                                        source = "Подарок"
                                    )
                                )
                                if (giftArt.id !in unlockedArtifacts) unlockedArtifacts.add(giftArt.id)
                                statusBanner = "🎁 ${vis.client.name} подарил «${giftArt.name}» на склад!"
                            } else {
                                statusBanner = "✅ Сделка закрыта: +$finalPrice 🪙 (+$bonusExp XP)"
                            }

                            hallVisitors.remove(vis)
                            selectedVisitorUid = hallVisitors.firstOrNull()?.uid
                            syncStorage()
                            trySpawnVisitor()
                        },
                        onFinishShopBuyerDeal = {
                            val vis = activeVisitor ?: return@WorkshopTabContent
                            val listing = shopListings.firstOrNull { it.uid == vis.targetListingUid }
                            val finalPrice = askPriceSlider.roundToInt()

                            if (listing == null) {
                                hallVisitors.remove(vis)
                                selectedVisitorUid = hallVisitors.firstOrNull()?.uid
                                statusBanner = "Этот товар уже продан с витрины!"
                                return@WorkshopTabContent
                            }

                            if (finalPrice > vis.buyerOfferPrice * 1.22f) {
                                sound.playPolice()
                                buyerRageCount = (buyerRageCount + 1).coerceAtMost(3)
                                if (buyerRageCount >= 3) {
                                    showBuyerRagePoliceModal = true
                                } else {
                                    statusBanner = "😡 ${vis.client.name} недоволен ценой ($buyerRageCount/3)! Снизьте её!"
                                }
                                return@WorkshopTabContent
                            }

                            buyerRageCount = 0
                            credits += finalPrice
                            sound.playCoin()
                            stats.value.successfulDeals += 1
                            stats.value.totalEarned += finalPrice
                            grantExp(80)
                            shopListings.remove(listing)
                            hallVisitors.remove(vis)
                            selectedVisitorUid = hallVisitors.firstOrNull()?.uid
                            statusBanner = "💻 Лот «${listing.customTitle}» продан покупателю ${vis.client.name} за $finalPrice 🪙!"
                            syncStorage()
                            trySpawnVisitor()
                        }
                    )

                    "Магазин" -> ToolsShopTab(
                        location = currentLocation,
                        credits = credits,
                        crystals = crystals,
                        ownedTools = ownedTools,
                        onBuyTool = { spec ->
                            if (credits >= spec.costCredits && crystals >= spec.costCrystals) {
                                credits -= spec.costCredits
                                crystals -= spec.costCrystals
                                ownedTools.add(OwnedToolState(spec, spec.maxDurability))
                                selectedToolId = spec.id
                                sound.playCoin()
                                statusBanner = "Куплен инструмент для локации: ${spec.name}!"
                                syncStorage()
                            }
                        },
                        onOpenToolRepair = { toolState -> toolInRepairMiniGame = toolState },
                        onDiscardTool = { toolState ->
                            ownedTools.remove(toolState)
                            statusBanner = "Инструмент «${toolState.spec.name}» выброшен."
                        }
                    )

                    "Свалка" -> JunkyardTabContent(
                        location = currentLocation,
                        energy = energy,
                        maxEnergy = maxEnergy,
                        isVip = isVip,
                        warehouseCount = warehouse.size,
                        adWatchCount = adWatchCountToday,
                        onScavenge = {
                            if (energy > 0) {
                                energy -= 1
                                stats.value.scavengeCount += 1

                                if (!isVip && Random.nextInt(100) < 30) {
                                    sound.playPolice()
                                    showJunkyardGuardModal = true
                                    syncStorage()
                                    return@JunkyardTabContent
                                }

                                val roll = Random.nextInt(100)
                                when {
                                    roll < 28 -> {
                                        val pool = GameCatalog.allArtifacts.filter { it.locationId == currentLocation.id }
                                        val found = pool.random()
                                        if (found.id !in unlockedArtifacts) unlockedArtifacts.add(found.id)
                                        if (warehouse.size < 20) {
                                            warehouse.add(
                                                RepairItemInstance(
                                                    uid = "junk_${System.currentTimeMillis()}",
                                                    artifact = found,
                                                    conditionPercent = Random.nextInt(10, 30),
                                                    activeDamage = found.primaryDamage,
                                                    secondaryPending = found.secondaryDamage,
                                                    source = "Свалка"
                                                )
                                            )
                                            statusBanner = "🎉 Найдено на свалке: «${found.name}» — отправлен на Склад!"
                                        } else {
                                            statusBanner = "⚠️ Склад полон (20/20)! Освободите место."
                                        }
                                    }
                                    roll < 48 -> {
                                        crystals += 1
                                        statusBanner = "💎 Удача! Вы откопали 1 Звёздный кристалл!"
                                    }
                                    else -> {
                                        val joke = GameCatalog.funnyTrashMessages.random()
                                        credits += 18
                                        statusBanner = joke
                                    }
                                }
                                sound.playCoin()
                                syncStorage()
                            }
                        },
                        onWatchAdEnergy = {
                            if (adWatchCountToday < 10 && energy < maxEnergy) {
                                adWatchCountToday += 1
                                energy += 1
                                statusBanner = "📺 Реклама просмотрена: +1 ⚡ энергии ($adWatchCountToday/10 за сегодня)"
                                syncStorage()
                            }
                        }
                    )

                    "Склад" -> WarehouseTabContent(
                        warehouse = warehouse,
                        hasFreeWarehouseBenchSlot = hallVisitors.none { it.isFromWarehouse },
                        onTakeToWorkbench = { item ->
                            if (hallVisitors.any { it.isFromWarehouse }) {
                                statusBanner = "На верстаке уже ремонтируется 1 предмет со Склада! Завершите его сначала."
                                return@WarehouseTabContent
                            }
                            val selfOrder = HallVisitor(
                                uid = "self_${System.currentTimeMillis()}",
                                type = VisitorType.REPAIR_ORDER,
                                client = GameCatalog.allClients.filter { it.locationId == currentLocation.id }.random(),
                                repairItem = item,
                                minBudget = (item.artifact.baseValue * 1.1f).roundToInt(),
                                maxBudget = (item.artifact.baseValue * 1.5f).roundToInt(),
                                orderAccepted = true,
                                isFromWarehouse = true
                            )
                            hallVisitors.add(selfOrder)
                            selectedVisitorUid = selfOrder.uid
                            warehouse.remove(item)
                            activeScreen = "Верстак"
                            statusBanner = "Взято со склада в отдельный слот ремонта: ${item.artifact.name}"
                        },
                        onSendToLaptop = { item ->
                            if (shopListings.size < 6) {
                                shopListings.add(
                                    ShopListing(
                                        uid = item.uid,
                                        item = item,
                                        customTitle = item.artifact.name,
                                        askPrice = (item.artifact.baseValue * (if (item.isCompleted) 1.45f else 0.85f)).roundToInt()
                                    )
                                )
                                warehouse.remove(item)
                                activeScreen = "Сайт"
                                statusBanner = "💻 Лот «${item.artifact.name}» выложен на сайт!"
                            } else {
                                statusBanner = "На витрине сайта максимум 6 лотов одновременно!"
                            }
                        },
                        onDiscard = { item ->
                            warehouse.remove(item)
                            statusBanner = "Предмет «${item.artifact.name}» утилизирован."
                        }
                    )

                    "Сайт" -> LaptopStoreScreen(
                        locationId = currentLocation.id,
                        laptopDrawable = currentLocation.laptopDrawable,
                        listings = shopListings,
                        onClose = { activeScreen = "Верстак" },
                        onUpdatePrice = { idx, delta ->
                            val cur = shopListings[idx]
                            shopListings[idx] = cur.copy(askPrice = (cur.askPrice + delta).coerceAtLeast(50))
                        },
                        onRemoveListing = { listing ->
                            if (warehouse.size < 20) {
                                warehouse.add(listing.item)
                                shopListings.remove(listing)
                                statusBanner = "Лот «${listing.customTitle}» снят с сайта и возвращён на склад."
                            }
                        }
                    )

                    "Локации" -> LocationAndBackgroundScreen(
                        currentLocation = currentLocation,
                        currentBg = currentBg,
                        playerLevel = level,
                        crystals = crystals,
                        purchasedBgs = purchasedBgs,
                        onSelectLocation = { loc ->
                            if (!loc.isLocked && level >= loc.minPlayerLevel) {
                                currentLocation = loc
                                currentBg = loc.regularBgs.first()
                                hallVisitors.removeAll { !it.isFromWarehouse }
                                selectedVisitorUid = hallVisitors.firstOrNull()?.uid
                                buyerRageCount = 0
                                trySpawnVisitor()
                                syncStorage()
                                statusBanner = "Переход в сектор: ${loc.name}!"
                            }
                        },
                        onSelectOrBuyBg = { bgName, crystalCost, isLevelUnlocked ->
                            if (!isLevelUnlocked) {
                                statusBanner = "🔒 Этот интерьер откроется позже с ростом уровня!"
                                return@LocationAndBackgroundScreen
                            }
                            if (crystalCost == 0 || bgName in purchasedBgs) {
                                currentBg = bgName
                                syncStorage()
                            } else if (crystals >= crystalCost) {
                                crystals -= crystalCost
                                purchasedBgs.add(bgName)
                                currentBg = bgName
                                sound.playCoin()
                                syncStorage()
                            }
                        }
                    )

                    "Топ" -> LeaderboardScreen(
                        playerLevel = level,
                        stats = stats.value
                    )

                    "Статистика" -> StatisticsScreen(
                        playerLevel = level,
                        exp = exp,
                        credits = credits,
                        crystals = crystals,
                        stats = stats.value,
                        unlockedArtsCount = unlockedArtifacts.size,
                        unlockedClientsCount = unlockedClients.size
                    )

                    "Кодекс" -> CodexScreen(
                        unlockedArtifacts = unlockedArtifacts,
                        unlockedClients = unlockedClients
                    )
                }

                if (!isLaptopOpen) {
                    SideActionButtonsLeft(
                        activeScreen = activeScreen,
                        onSelectScreen = { activeScreen = it },
                        modifier = Modifier.align(Alignment.CenterStart)
                    )

                    SideActionButtonsRight(
                        activeScreen = activeScreen,
                        warehouseCount = warehouse.size,
                        shopCount = shopListings.size,
                        onSelectScreen = { activeScreen = it },
                        modifier = Modifier.align(Alignment.CenterEnd)
                    )
                }

                if (showEnergyTimerDialog) {
                    EnergyTimerModal(
                        energy = energy,
                        maxEnergy = maxEnergy,
                        secondsLeft = energyRegenCountdown,
                        isVip = isVip,
                        onClose = { showEnergyTimerDialog = false }
                    )
                }

                toolInRepairMiniGame?.let { brokenTool ->
                    ToolRepairMiniGameModal(
                        tool = brokenTool,
                        onFixed = {
                            brokenTool.durability = brokenTool.spec.maxDurability
                            sound.playCoin()
                            statusBanner = "✨ Инструмент «${brokenTool.spec.name}» снова как новый!"
                            toolInRepairMiniGame = null
                        },
                        onDiscardTool = {
                            ownedTools.remove(brokenTool)
                            statusBanner = "Инструмент «${brokenTool.spec.name}» выброшен."
                            toolInRepairMiniGame = null
                        },
                        onClose = { toolInRepairMiniGame = null }
                    )
                }

                if (showBuyerRagePoliceModal && activeVisitor != null) {
                    BuyerRagePoliceDialog(
                        client = activeVisitor.client,
                        onGiveSecondChanceAd = {
                            showBuyerRagePoliceModal = false
                            buyerRageCount = 0
                            askPriceSlider = activeVisitor.buyerOfferPrice.toFloat()
                            statusBanner = "📺 Второй шанс! ${activeVisitor.client.name} остыл и готов продолжить торг."
                        },
                        onLetCallPolice = {
                            showBuyerRagePoliceModal = false
                            buyerRageCount = 0
                            sound.playPolice()
                            policePenalty = 450
                            stats.value.policeVisits += 1
                            visitorUidToRemoveAfterPolice = activeVisitor.uid
                            showPoliceDialog = true
                        }
                    )
                }

                // Окно охраны свалки + кнопка покупки VIP
                if (showJunkyardGuardModal) {
                    JunkyardGuardDialog(
                        location = currentLocation,
                        onBribeWithAd = {
                            showJunkyardGuardModal = false
                            statusBanner = "📺 Охрана отпустила вас за просмотр рекламы!"
                        },
                        onOpenVip = {
                            showVipModal = true
                        },
                        onGuardCallsPolice = {
                            showJunkyardGuardModal = false
                            sound.playPolice()
                            policePenalty = 400
                            stats.value.policeVisits += 1
                            visitorUidToRemoveAfterPolice = null
                            showPoliceDialog = true
                        }
                    )
                }

                if (showPoliceDialog) {
                    PoliceOverlayDialog(
                        location = currentLocation,
                        fineAmount = policePenalty,
                        canPay = credits >= policePenalty,
                        onPayFine = {
                            credits = (credits - policePenalty).coerceAtLeast(0)
                            showPoliceDialog = false
                            visitorUidToRemoveAfterPolice?.let { uid ->
                                hallVisitors.removeAll { it.uid == uid }
                                selectedVisitorUid = hallVisitors.firstOrNull()?.uid
                            }
                            statusBanner = "Штраф оплачен. Патруль покинул мастерскую."
                            syncStorage()
                            trySpawnVisitor()
                        },
                        onWatchAdEscape = {
                            showPoliceDialog = false
                            visitorUidToRemoveAfterPolice?.let { uid ->
                                hallVisitors.removeAll { it.uid == uid }
                                selectedVisitorUid = hallVisitors.firstOrNull()?.uid
                            }
                            statusBanner = "📺 Вы договорились с инспектором за рекламу!"
                            trySpawnVisitor()
                        }
                    )
                }

                if (showVipModal) {
                    VipStarterModal(
                        isVipAlready = isVip,
                        onPurchaseVip = {
                            isVip = true
                            maxEnergy = 15
                            energy = 15
                            energyRegenCountdown = 240
                            crystals += 150
                            credits += 6000
                            sound.playCoin()
                            showVipModal = false
                            if (showJunkyardGuardModal) {
                                showJunkyardGuardModal = false
                                statusBanner = "👑 VIP оформлен! Охрана извинилась и сразу отпустила вас!"
                            } else {
                                statusBanner = "👑 VIP-статус оформлен: 100% защита от охраны свалок, 15 ⚡ (реген 4 мин) и бонусы!"
                            }
                            syncStorage()
                        },
                        onClose = { showVipModal = false }
                    )
                }
            }

            BottomNavigationPanel(
                activeScreen = activeScreen,
                onTabSelect = { activeScreen = it }
            )
        }

        if (buyerRageCount > 0) {
            RedAlertScreenVignette(intensity = buyerRageCount / 3f)
        }
    }
}

@Composable
fun RedAlertScreenVignette(intensity: Float) {
    val inf = rememberInfiniteTransition(label = "red_alert")
    val pulseAlpha by inf.animateFloat(
        initialValue = 0.35f * intensity,
        targetValue = 0.92f * intensity,
        animationSpec = infiniteRepeatable(tween(420), RepeatMode.Reverse),
        label = "pulse"
    )
    Box(
        modifier = Modifier
            .fillMaxSize()
            .border(
                width = (5 + intensity * 4).dp,
                brush = Brush.verticalGradient(
                    listOf(
                        Color(0xFFFF1744).copy(alpha = pulseAlpha.coerceIn(0f, 1f)),
                        Color(0xFFD50000).copy(alpha = (pulseAlpha * 0.75f).coerceIn(0f, 1f)),
                        Color(0xFFFF1744).copy(alpha = pulseAlpha.coerceIn(0f, 1f))
                    )
                ),
                shape = RoundedCornerShape(4.dp)
            )
    )
}

@Composable
fun TopHudBar(
    level: Int,
    exp: Int,
    credits: Int,
    crystals: Int,
    energy: Int,
    maxEnergy: Int,
    isVip: Boolean,
    locationName: String,
    onEnergyClick: () -> Unit,
    onOpenVip: () -> Unit
) {
    val needExp = level * 220
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF0B101D).copy(alpha = 0.92f))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Ур. $level", color = Color(0xFF00E5FF), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Spacer(modifier = Modifier.width(6.dp))
                Text("• $locationName", color = Color.LightGray, fontSize = 10.sp)
            }
            Spacer(modifier = Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                LinearProgressIndicator(
                    progress = (exp.toFloat() / needExp.toFloat()).coerceIn(0f, 1f),
                    color = Color(0xFF00E5FF),
                    trackColor = Color(0xFF26324D),
                    modifier = Modifier.width(92.dp).height(5.dp).clip(RoundedCornerShape(3.dp))
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = "$exp/$needExp XP",
                    color = Color(0xFF80DEEA),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xFF1A243B))
                    .clickable { onEnergyClick() }
                    .padding(horizontal = 6.dp, vertical = 3.dp)
            ) {
                Text("⚡$energy/$maxEnergy", color = Color(0xFFFFEE58), fontWeight = FontWeight.Bold, fontSize = 11.sp)
            }
            Text("🪙$credits", color = Color(0xFF69F0AE), fontWeight = FontWeight.Bold, fontSize = 11.sp)
            Text("💎$crystals", color = Color(0xFFE040FB), fontWeight = FontWeight.Bold, fontSize = 11.sp)
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (isVip) Color(0xFF00E676) else Color(0xFFFFB300))
                    .clickable { onOpenVip() }
                    .padding(horizontal = 6.dp, vertical = 3.dp)
            ) {
                Text(
                    text = if (isVip) "👑VIP" else "VIP",
                    color = Color.Black,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 10.sp
                )
            }
        }
    }
}

@Composable
fun EnergyTimerModal(
    energy: Int,
    maxEnergy: Int,
    secondsLeft: Int,
    isVip: Boolean,
    onClose: () -> Unit
) {
    val mins = secondsLeft / 60
    val secs = secondsLeft % 60
    val formatted = "%02d:%02d".format(mins, secs)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.72f))
            .clickable { onClose() },
        contentAlignment = Alignment.Center
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF121A2E)),
            border = BorderStroke(1.5.dp, Color(0xFFFFEE58)),
            modifier = Modifier
                .fillMaxWidth(0.82f)
                .clickable(enabled = false) {}
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("⚡ ЗАПАС ЭНЕРГИИ: $energy / $maxEnergy", color = Color(0xFFFFEE58), fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                Spacer(modifier = Modifier.height(10.dp))
                if (energy >= maxEnergy) {
                    Text("Энергия полностью заполнена!", color = Color(0xFF69F0AE), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                } else {
                    Text("До пополнения +1 ⚡:", color = Color.LightGray, fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(formatted, color = Color(0xFF00E5FF), fontWeight = FontWeight.ExtraBold, fontSize = 28.sp)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = if (isVip) "👑 VIP-скорость: +1 ⚡ каждые 4 минуты"
                    else "Обычная скорость: +1 ⚡ каждые 12 минут (полный бак за 1 час)",
                    color = Color.LightGray,
                    fontSize = 10.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(onClick = onClose, modifier = Modifier.fillMaxWidth()) {
                    Text("Понятно")
                }
            }
        }
    }
}

@Composable
fun SideActionButtonsLeft(
    activeScreen: String,
    onSelectScreen: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(start = 4.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        SideBadgeButton(
            icon = "🛠",
            label = "Магазин",
            selected = activeScreen == "Магазин",
            accentColor = Color(0xFF00E5FF),
            onClick = { onSelectScreen(if (activeScreen == "Магазин") "Верстак" else "Магазин") }
        )
        SideBadgeButton(
            icon = "🚜",
            label = "Свалка",
            selected = activeScreen == "Свалка",
            accentColor = Color(0xFFFF9100),
            onClick = { onSelectScreen(if (activeScreen == "Свалка") "Верстак" else "Свалка") }
        )
    }
}

@Composable
fun SideActionButtonsRight(
    activeScreen: String,
    warehouseCount: Int,
    shopCount: Int,
    onSelectScreen: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(end = 4.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.End
    ) {
        SideBadgeButton(
            icon = "📦",
            label = "Склад($warehouseCount)",
            selected = activeScreen == "Склад",
            accentColor = Color(0xFF69F0AE),
            onClick = { onSelectScreen(if (activeScreen == "Склад") "Верстак" else "Склад") }
        )
        SideBadgeButton(
            icon = "💻",
            label = "Сайт($shopCount)",
            selected = activeScreen == "Сайт",
            accentColor = Color(0xFFFFD54F),
            onClick = { onSelectScreen("Сайт") }
        )
    }
}

@Composable
fun SideBadgeButton(
    icon: String,
    label: String,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(58.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (selected) accentColor.copy(alpha = 0.28f)
                else Color(0xFF0C1220).copy(alpha = 0.82f)
            )
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) accentColor else Color(0xFF2B3854),
                shape = RoundedCornerShape(12.dp)
            )
            .clickable { onClick() }
            .padding(vertical = 7.dp, horizontal = 3.dp)
    ) {
        Text(icon, fontSize = 18.sp)
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            color = if (selected) accentColor else Color.White,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun WorkshopTabContent(
    visitors: List<HallVisitor>,
    activeVisitor: HallVisitor?,
    locationId: LocationId,
    ownedTools: List<OwnedToolState>,
    selectedToolId: String,
    askPriceSlider: Float,
    buyerRageCount: Int,
    onSelectVisitor: (HallVisitor) -> Unit,
    onSelectTool: (String) -> Unit,
    onOpenToolRepair: (OwnedToolState) -> Unit,
    onAcceptOrder: () -> Unit,
    onDeclineVisitor: () -> Unit,
    onRepairTick: (Float) -> Unit,
    onRepairStageDone: () -> Unit,
    onPriceSliderChange: (Float) -> Unit,
    onFinishWarehouseItem: (Boolean) -> Unit,
    onFinishRepairDeal: (Boolean) -> Unit,
    onFinishShopBuyerDeal: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(vertical = 6.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Ряд персонажей очереди на всю ширину экрана без обрезания по бокам
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            visitors.forEach { vis ->
                val isSelected = vis.uid == activeVisitor?.uid
                val resId = rememberDrawableRes(
                    if (vis.isFromWarehouse && vis.repairItem != null) vis.repairItem.artifact.drawableName
                    else vis.client.drawableName
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(9.dp))
                        .background(
                            when {
                                isSelected -> Color(0xFF00E5FF).copy(alpha = 0.28f)
                                vis.isFromWarehouse -> Color(0xFF1B2E24).copy(alpha = 0.9f)
                                else -> Color(0xFF111827).copy(alpha = 0.88f)
                            }
                        )
                        .border(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = when {
                                isSelected -> Color(0xFF00E5FF)
                                vis.isFromWarehouse -> Color(0xFF69F0AE)
                                else -> Color(0xFF2B3854)
                            },
                            shape = RoundedCornerShape(9.dp)
                        )
                        .clickable { onSelectVisitor(vis) }
                        .padding(horizontal = 4.dp, vertical = 4.dp)
                ) {
                    if (resId != 0) {
                        Image(
                            painter = painterResource(id = resId),
                            contentDescription = null,
                            modifier = Modifier.size(24.dp).clip(RoundedCornerShape(5.dp)),
                            contentScale = ContentScale.Crop
                        )
                    }
                    Spacer(modifier = Modifier.width(3.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (vis.isFromWarehouse) (vis.repairItem?.artifact?.name ?: "Склад") else vis.client.name,
                            color = Color.White,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = when {
                                vis.isFromWarehouse -> "📦 Склад"
                                vis.type == VisitorType.SHOP_BUYER -> "🛒 Купить"
                                else -> "🔧 Ремонт"
                            },
                            color = when {
                                vis.isFromWarehouse -> Color(0xFF69F0AE)
                                vis.type == VisitorType.SHOP_BUYER -> Color(0xFFFFD54F)
                                else -> Color(0xFF80DEEA)
                            },
                            fontSize = 7.sp,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Центральная рабочая зона с отступом от левых и правых боковых кнопок
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 64.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            if (activeVisitor == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Ожидаем посетителей в зале...", color = Color.LightGray)
                }
                return@Column
            }

            if (activeVisitor.type == VisitorType.SHOP_BUYER) {
                val clientRes = rememberDrawableRes(activeVisitor.client.drawableName)
                Column(modifier = Modifier.fillMaxWidth()) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1016).copy(alpha = 0.94f)),
                        border = BorderStroke(1.dp, if (buyerRageCount > 0) Color(0xFFFF1744) else Color(0xFF2B3854)),
                        modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (buyerRageCount > 0) "⚠️ Цена завышена! Снизьте её!" else "Настроение покупателя:",
                                color = if (buyerRageCount > 0) Color(0xFFFF8A80) else Color.LightGray,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                for (step in 1..3) {
                                    val activeRage = step <= buyerRageCount
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(if (activeRage) Color(0xFFD50000) else Color(0xFF26324D))
                                            .border(1.dp, if (activeRage) Color(0xFFFF8A80) else Color.Gray, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(if (activeRage) "😡" else "•", fontSize = 11.sp, color = Color.White)
                                    }
                                }
                            }
                        }
                    }

                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF111827).copy(alpha = 0.93f)),
                        border = BorderStroke(1.5.dp, if (buyerRageCount > 0) Color(0xFFFF1744) else Color(0xFFFFD54F)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp).fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            if (clientRes != 0) {
                                Image(
                                    painter = painterResource(id = clientRes),
                                    contentDescription = null,
                                    modifier = Modifier.size(82.dp).clip(RoundedCornerShape(12.dp)),
                                    contentScale = ContentScale.Crop
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("${activeVisitor.client.name} (${activeVisitor.client.trait})", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text("Пришёл с сайта за лотом:", color = Color.LightGray, fontSize = 10.sp)
                            Text("«${activeVisitor.targetItemName}»", color = Color(0xFF00E5FF), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Spacer(modifier = Modifier.height(5.dp))
                            Text("Готов заплатить: ~${activeVisitor.buyerOfferPrice} 🪙", color = Color(0xFF69F0AE), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Spacer(modifier = Modifier.height(6.dp))

                            Text("Ваша цена при торге: ${askPriceSlider.roundToInt()} 🪙", color = Color(0xFFFFD54F), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Slider(
                                value = askPriceSlider,
                                onValueChange = onPriceSliderChange,
                                valueRange = (activeVisitor.buyerOfferPrice * 0.7f)..(activeVisitor.buyerOfferPrice * 1.45f)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(onClick = onDeclineVisitor, modifier = Modifier.weight(1f)) {
                                    Text("Отказать", color = Color(0xFFFF5252), fontSize = 11.sp)
                                }
                                Button(
                                    onClick = onFinishShopBuyerDeal,
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00C853)),
                                    modifier = Modifier.weight(1.3f)
                                ) {
                                    Text("Продать ${askPriceSlider.roundToInt()}🪙", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
                return@Column
            }

            val item = activeVisitor.repairItem ?: return@Column
            if (!activeVisitor.orderAccepted) {
                val clientRes = rememberDrawableRes(activeVisitor.client.drawableName)
                val artRes = rememberDrawableRes(item.artifact.drawableName)

                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF101726).copy(alpha = 0.93f)),
                    border = BorderStroke(1.dp, Color(0xFF2B3854)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp).fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFF172136), RoundedCornerShape(12.dp))
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.weight(1f)
                            ) {
                                if (clientRes != 0) {
                                    Image(
                                        painter = painterResource(id = clientRes),
                                        contentDescription = null,
                                        modifier = Modifier
                                            .size(76.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .border(1.dp, Color(0xFF00E5FF), RoundedCornerShape(10.dp)),
                                        contentScale = ContentScale.Crop
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(activeVisitor.client.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp, textAlign = TextAlign.Center, maxLines = 1)
                                Text(activeVisitor.client.trait, color = Color(0xFF00E5FF), fontSize = 9.sp)
                            }

                            Text(">", color = Color(0xFFFFD54F), fontSize = 20.sp, fontWeight = FontWeight.Bold)

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.weight(1f)
                            ) {
                                if (artRes != 0) {
                                    Image(
                                        painter = painterResource(id = artRes),
                                        contentDescription = null,
                                        modifier = Modifier.size(76.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(item.artifact.name, color = Color(0xFFFFD54F), fontWeight = FontWeight.Bold, fontSize = 11.sp, textAlign = TextAlign.Center, maxLines = 1)
                                Text(item.artifact.rarity.title, color = Color(item.artifact.rarity.colorHex), fontSize = 9.sp)
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Text(item.artifact.lore, color = Color.LightGray, fontSize = 10.sp, textAlign = TextAlign.Center)
                        Spacer(modifier = Modifier.height(6.dp))

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFF0B101C), RoundedCornerShape(8.dp))
                                .padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            val dmg1 = item.activeDamage.getLocalizedDamageTitle(locationId)
                            val dmg2 = item.secondaryPending?.getLocalizedDamageTitle(locationId)
                            Text(
                                text = "🔧 Дефект: $dmg1" + (dmg2?.let { " + $it" } ?: ""),
                                color = Color(0xFFFFAB40),
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                            Text(
                                text = "💰 Бюджет гостя: ${activeVisitor.minBudget}–${activeVisitor.maxBudget} 🪙",
                                color = Color(0xFF69F0AE),
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(onClick = onDeclineVisitor, modifier = Modifier.weight(1f)) {
                                Text("Отказать", color = Color(0xFFFF5252), fontSize = 11.sp)
                            }
                            Button(
                                onClick = onAcceptOrder,
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00C853)),
                                modifier = Modifier.weight(1.3f)
                            ) {
                                Text("В ремонт", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            }
                        }
                    }
                }
            } else {
                val relevantOwned = ownedTools.filter {
                    it.spec.locationId == locationId && it.spec.damageType == item.activeDamage
                }
                val hackSpec = remember(item.activeDamage, locationId) { GameCatalog.getHackToolFor(item.activeDamage, locationId) }

                val activeOwned = relevantOwned.firstOrNull { it.spec.id == selectedToolId }
                val activeSpec = activeOwned?.spec ?: hackSpec
                val isBroken = activeOwned != null && !activeOwned.spec.isInfinite && activeOwned.durability <= 0

                RealisticWorkbenchStage(
                    item = item,
                    locationId = locationId,
                    activeTool = activeSpec,
                    toolBroken = isBroken,
                    onProgressStep = onRepairTick,
                    onStageComplete = onRepairStageDone
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    relevantOwned.forEach { owned ->
                        val selected = owned.spec.id == selectedToolId
                        val resId = rememberDrawableRes(owned.spec.drawableName)
                        val broken = !owned.spec.isInfinite && owned.durability <= 0
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .width(84.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    when {
                                        broken -> Color(0xFF4A1010)
                                        selected -> Color(0xFF00E5FF).copy(alpha = 0.28f)
                                        else -> Color(0xFF111827).copy(alpha = 0.85f)
                                    }
                                )
                                .border(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (broken) Color.Red else if (selected) Color(0xFF00E5FF) else Color(0xFF2B3854),
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable {
                                    if (broken) onOpenToolRepair(owned)
                                    else onSelectTool(owned.spec.id)
                                }
                                .padding(4.dp)
                        ) {
                            if (resId != 0) {
                                Image(painter = painterResource(id = resId), contentDescription = null, modifier = Modifier.size(30.dp))
                            }
                            Text(owned.spec.name, color = Color.White, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                text = when {
                                    owned.spec.isInfinite -> "∞ Прочность"
                                    broken -> owned.spec.brokenLabel
                                    else -> "${owned.durability}/${owned.spec.maxDurability}"
                                },
                                color = when {
                                    owned.spec.isInfinite -> Color(0xFFFFD54F)
                                    broken -> Color(0xFFFF8A80)
                                    else -> Color(0xFF69F0AE)
                                },
                                fontSize = 8.sp,
                                maxLines = 1
                            )
                        }
                    }

                    val hackSelected = selectedToolId == hackSpec.id || activeOwned == null
                    val hackRes = rememberDrawableRes(hackSpec.drawableName)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(88.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (hackSelected) Color(0xFFFF9100).copy(alpha = 0.28f) else Color(0xFF111827).copy(alpha = 0.85f))
                            .border(1.dp, if (hackSelected) Color(0xFFFFAB40) else Color(0xFF2B3854), RoundedCornerShape(10.dp))
                            .clickable { onSelectTool(hackSpec.id) }
                            .padding(4.dp)
                    ) {
                        if (hackRes != 0) {
                            Image(painter = painterResource(id = hackRes), contentDescription = null, modifier = Modifier.size(30.dp))
                        }
                        Text(hackSpec.name, color = Color(0xFFFFD54F), fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("Халтура", color = Color(0xFFFFAB40), fontSize = 8.sp)
                    }
                }

                if (item.isCompleted) {
                    if (activeVisitor.isFromWarehouse) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF111827).copy(alpha = 0.92f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("✨ Артефакт со склада готов (${item.conditionPercent}%)!", color = Color(0xFF69F0AE), fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedButton(onClick = { onFinishWarehouseItem(false) }, modifier = Modifier.weight(1f)) {
                                        Text("📦 На Склад", fontSize = 10.sp, color = Color.White)
                                    }
                                    Button(
                                        onClick = { onFinishWarehouseItem(true) },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00C853)),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("💻 На Сайт", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    } else {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF111827).copy(alpha = 0.92f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Цена: ${askPriceSlider.roundToInt()} 🪙", color = Color(0xFFFFD54F), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    Text("Бюджет: ${activeVisitor.minBudget}–${activeVisitor.maxBudget}", color = Color.LightGray, fontSize = 10.sp)
                                }
                                Slider(
                                    value = askPriceSlider,
                                    onValueChange = onPriceSliderChange,
                                    valueRange = (item.artifact.baseValue * 0.7f)..(activeVisitor.maxBudget * 1.5f),
                                    modifier = Modifier.height(24.dp)
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                    if (item.usedHackJob) {
                                        OutlinedButton(onClick = { onFinishRepairDeal(true) }, modifier = Modifier.weight(1f)) {
                                            Text("Честно (-25%)", fontSize = 9.sp, color = Color(0xFF00E5FF))
                                        }
                                    }
                                    Button(
                                        onClick = { onFinishRepairDeal(false) },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00C853)),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Сдать ${askPriceSlider.roundToInt()}🪙", fontSize = 10.sp, fontWeight = FontWeight.Bold)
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

@Composable
fun ToolsShopTab(
    location: LocationSpec,
    credits: Int,
    crystals: Int,
    ownedTools: List<OwnedToolState>,
    onBuyTool: (ToolSpec) -> Unit,
    onOpenToolRepair: (OwnedToolState) -> Unit,
    onDiscardTool: (OwnedToolState) -> Unit
) {
    var selectedCategory by remember { mutableStateOf(DamageType.DUST) }
    val locTools = remember(location.id) { GameCatalog.getToolsForLocation(location.id) }
    val toolsInTab = remember(locTools, selectedCategory) {
        locTools.filter { it.damageType == selectedCategory }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 64.dp, end = 64.dp, top = 8.dp, bottom = 8.dp)
    ) {
        Text("🛠 Инструменты: ${location.name}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            DamageType.values().forEach { type ->
                val active = type == selectedCategory
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (active) Color(0xFF00E5FF).copy(alpha = 0.28f) else Color(0xFF141D30))
                        .border(1.5.dp, if (active) Color(0xFF00E5FF) else Color(0xFF2B3854), RoundedCornerShape(10.dp))
                        .clickable { selectedCategory = type }
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = type.shortTabTitle,
                        color = if (active) Color(0xFF00E5FF) else Color.LightGray,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Раздел: ${selectedCategory.categoryTitle}",
            color = Color(0xFFFFD54F),
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp
        )
        Spacer(modifier = Modifier.height(6.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(toolsInTab, key = { it.id }) { spec ->
                val owned = ownedTools.firstOrNull { it.spec.id == spec.id }
                val resId = rememberDrawableRes(spec.drawableName)
                val borderColor = when (spec.level) {
                    3 -> Color(0xFFFFD54F)
                    2 -> Color(0xFF00E5FF)
                    else -> Color(0xFF2B3854)
                }

                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF111827).copy(alpha = 0.94f)),
                    border = BorderStroke(1.5.dp, borderColor),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (resId != 0) {
                                Image(
                                    painter = painterResource(id = resId),
                                    contentDescription = null,
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0xFF1A243B))
                                        .padding(6.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = spec.name,
                                    color = if (spec.level == 3) Color(0xFFFFD54F) else Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 14.sp
                                )
                                val resourceStr = if (spec.isInfinite) "∞ Бесконечная прочность" else "Ресурс ${spec.maxDurability}"
                                Text(
                                    text = "Уровень ${spec.level} • $resourceStr • Скорость x${spec.speedMultiplier}",
                                    color = if (spec.isInfinite) Color(0xFFFFD54F) else Color(0xFF00E5FF),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = spec.description,
                                    color = Color.LightGray,
                                    fontSize = 11.sp,
                                    lineHeight = 14.sp
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        if (owned == null) {
                            Button(
                                onClick = { onBuyTool(spec) },
                                enabled = credits >= spec.costCredits && crystals >= spec.costCrystals,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (spec.level == 3) Color(0xFFFFB300) else Color(0xFF00C853)
                                ),
                                modifier = Modifier.fillMaxWidth().height(38.dp)
                            ) {
                                val priceLabel = if (spec.costCrystals > 0) {
                                    "Купить за ${spec.costCredits} 🪙 + ${spec.costCrystals} 💎"
                                } else {
                                    "Купить за ${spec.costCredits} 🪙"
                                }
                                Text(
                                    text = priceLabel,
                                    color = if (spec.level == 3) Color.Black else Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                        } else if (spec.isInfinite) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "✨ Куплено • ∞ Не ломается",
                                    color = Color(0xFFFFD54F),
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 12.sp
                                )
                            }
                        } else {
                            val broken = owned.durability <= 0
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (broken) "Статус: ${spec.brokenLabel}" else "Прочность: ${owned.durability} / ${spec.maxDurability}",
                                    color = if (broken) Color(0xFFFF5252) else Color(0xFF69F0AE),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (owned.durability < spec.maxDurability) {
                                        OutlinedButton(onClick = { onOpenToolRepair(owned) }) {
                                            Text(spec.fixActionLabel, fontSize = 10.sp, color = Color(0xFF00E5FF))
                                        }
                                    }
                                    OutlinedButton(onClick = { onDiscardTool(owned) }) {
                                        Text("Выкинуть", fontSize = 10.sp, color = Color(0xFFFF5252))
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

@Composable
fun JunkyardTabContent(
    location: LocationSpec,
    energy: Int,
    maxEnergy: Int,
    isVip: Boolean,
    warehouseCount: Int,
    adWatchCount: Int,
    onScavenge: () -> Unit,
    onWatchAdEnergy: () -> Unit
) {
    val bgRes = rememberDrawableRes(location.junkyardBg)
    Box(modifier = Modifier.fillMaxSize()) {
        if (bgRes != 0) {
            Image(painter = painterResource(id
