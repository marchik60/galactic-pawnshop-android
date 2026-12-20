package com.marchik60.galacticpawnshop

import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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

    var currentLocation by remember { mutableStateOf(GameCatalog.locations.first()) }
    var currentBg by remember { mutableStateOf(storage.selectedBg) }
    val purchasedBgs = remember { mutableStateListOf<String>().apply { addAll(storage.getUnlockedSet("purchased_bgs")) } }

    val unlockedArtifacts = remember { mutableStateListOf<String>().apply { addAll(storage.getUnlockedSet("codex_arts")) } }
    val unlockedClients = remember { mutableStateListOf<String>().apply { addAll(storage.getUnlockedSet("codex_clients")) } }

    val ownedTools = remember {
        mutableStateListOf(
            OwnedToolState(GameCatalog.tools.first { it.id == "clean_1" }, 14)
        )
    }
    var selectedToolId by remember { mutableStateOf("clean_1") }
    var toolInRepairMiniGame by remember { mutableStateOf<OwnedToolState?>(null) }

    val warehouse = remember { mutableStateListOf<RepairItemInstance>() }
    val shopListings = remember { mutableStateListOf<ShopListing>() }

    val hallVisitors = remember { mutableStateListOf<HallVisitor>() }
    var selectedVisitorUid by remember { mutableStateOf<String?>(null) }
    var askPriceSlider by remember { mutableFloatStateOf(400f) }

    // Активный экран: "Верстак", "Магазин", "Свалка", "Склад", "Сайт", "Локации", "Топ", "Статистика", "Кодекс"
    var activeScreen by remember { mutableStateOf("Верстак") }
    var showVipModal by remember { mutableStateOf(false) }
    var statusBanner by remember { mutableStateOf("Добро пожаловать в Галактический Ломбард!") }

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
        if (hallVisitors.size >= 3) return
        val locClients = GameCatalog.allClients.filter { it.locationId == currentLocation.id }
        if (locClients.isEmpty()) return

        val freeListings = shopListings.filter { listing ->
            hallVisitors.none { it.targetListingUid == listing.uid }
        }
        val spawnBuyer = freeListings.isNotEmpty() && (hallVisitors.count { it.type == VisitorType.REPAIR_ORDER } >= 2 || Random.nextInt(100) < 55)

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
            if (stats.value.secondsPlayed % 14L == 0L && hallVisitors.size < 3) {
                trySpawnVisitor()
            }
            if (stats.value.secondsPlayed % 45L == 0L && energy < maxEnergy) {
                energy += 1
                syncStorage()
            }
        }
    }

    val activeVisitor = hallVisitors.firstOrNull { it.uid == selectedVisitorUid } ?: hallVisitors.firstOrNull()

    LaunchedEffect(activeVisitor?.uid, activeVisitor?.repairItem?.activeDamage) {
        val dmg = activeVisitor?.repairItem?.activeDamage ?: return@LaunchedEffect
        val matching = ownedTools.filter { it.spec.damageType == dmg }
        selectedToolId = matching.maxByOrNull { it.spec.level }?.spec?.id ?: "hack_${dmg.name}"
    }

    val isAnimatedBg = currentBg.contains("_anim_")
    val bgRes = rememberDrawableRes(currentBg)

    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF090D16))) {
        if (bgRes != 0) {
            Image(
                painter = painterResource(id = bgRes),
                contentDescription = null,
                modifier = Modifier
                    .fillMaxSize()
                    .blur(if (activeScreen == "Сайт" || showVipModal || toolInRepairMiniGame != null) 10.dp else 0.dp),
                contentScale = ContentScale.Crop
            )
        }

        Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.25f)))
        AmbientLocationOverlay(locationId = currentLocation.id, isAnimatedBg = isAnimatedBg)

        Column(modifier = Modifier.fillMaxSize()) {
            // Верхняя панель ресурсов (без выпадающего списка локаций)
            TopHudBar(
                level = level,
                exp = exp,
                credits = credits,
                crystals = crystals,
                energy = energy,
                maxEnergy = maxEnergy,
                locationName = currentLocation.name,
                onOpenVip = { showVipModal = true }
            )

            // Строка статуса событий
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

            // Центральная область + боковые панели действий (слева: Магазин/Свалка, справа: Склад/Сайт)
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (activeScreen) {
                    "Верстак" -> WorkshopTabContent(
                        visitors = hallVisitors,
                        activeVisitor = activeVisitor,
                        locationId = currentLocation.id,
                        ownedTools = ownedTools,
                        selectedToolId = selectedToolId,
                        askPriceSlider = askPriceSlider,
                        onSelectVisitor = { vis ->
                            selectedVisitorUid = vis.uid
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
                                val hasProperTool = ownedTools.any { it.spec.damageType == item.activeDamage && it.durability > 0 }
                                val dmgTitle = item.activeDamage.getLocalizedDamageTitle(currentLocation.id)
                                statusBanner = if (hasProperTool) {
                                    "Заказ принят! Отреставрируйте «${item.artifact.name}»."
                                } else {
                                    "⚠️ Нет инструмента ($dmgTitle)! Доступна только халтура."
                                }
                            }
                        },
                        onDeclineVisitor = {
                            val vis = activeVisitor ?: return@WorkshopTabContent
                            hallVisitors.remove(vis)
                            selectedVisitorUid = hallVisitors.firstOrNull()?.uid
                            statusBanner = "Посетитель ${vis.client.name} ушёл."
                            trySpawnVisitor()
                        },
                        onRepairTick = { mult ->
                            sound.playToolTick()
                            val tool = ownedTools.firstOrNull { it.spec.id == selectedToolId }
                            if (tool != null && tool.durability > 0) {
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
                                statusBanner = "✨ Реставрация завершена! Назначьте цену сдачи."
                            }
                        },
                        onPriceSliderChange = { askPriceSlider = it },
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

                            if (finalPrice > vis.buyerOfferPrice * 1.25f) {
                                statusBanner = "😤 ${vis.client.name} считает цену завышенной! Снизьте чуть-чуть."
                                return@WorkshopTabContent
                            }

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
                                statusBanner = "Куплен инструмент: ${spec.name}!"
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
                        warehouseCount = warehouse.size,
                        adWatchCount = adWatchCountToday,
                        onScavenge = {
                            if (energy > 0) {
                                energy -= 1
                                stats.value.scavengeCount += 1
                                val roll = Random.nextInt(100)
                                when {
                                    roll < 25 -> {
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
                                            statusBanner = "🎉 Найдено на свалке: «${found.name}» → отправлен на Склад!"
                                        } else {
                                            statusBanner = "⚠️ Склад полон (20/20)! Освободите место."
                                        }
                                    }
                                    roll < 45 -> {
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
                        onTakeToWorkbench = { item ->
                            if (hallVisitors.size >= 3) {
                                statusBanner = "В зале уже 3 посетителя! Завершите хотя бы один заказ."
                                return@WarehouseTabContent
                            }
                            val selfOrder = HallVisitor(
                                uid = "self_${System.currentTimeMillis()}",
                                type = VisitorType.REPAIR_ORDER,
                                client = GameCatalog.allClients.filter { it.locationId == currentLocation.id }.random(),
                                repairItem = item,
                                minBudget = (item.artifact.baseValue * 1.1f).roundToInt(),
                                maxBudget = (item.artifact.baseValue * 1.5f).roundToInt(),
                                orderAccepted = true
                            )
                            hallVisitors.add(selfOrder)
                            selectedVisitorUid = selfOrder.uid
                            warehouse.remove(item)
                            activeScreen = "Верстак"
                            statusBanner = "Взято со склада в ремонт: ${item.artifact.name}"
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

                    // Ноутбук открывается на чистом фоне лавки без перекрытия вкладок
                    "Сайт" -> LaptopStoreScreen(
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
                                hallVisitors.clear()
                                selectedVisitorUid = null
                                trySpawnVisitor()
                                syncStorage()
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

                // Боковые кнопки действий (СЛЕВА: Магазин, Свалка) — компактные полупрозрачные плашки у краёв экрана
                SideActionButtonsLeft(
                    activeScreen = activeScreen,
                    onSelectScreen = { activeScreen = it },
                    modifier = Modifier.align(Alignment.CenterStart)
                )

                // Боковые кнопки действий (СПРАВА: Склад, Сайт)
                SideActionButtonsRight(
                    activeScreen = activeScreen,
                    warehouseCount = warehouse.size,
                    shopCount = shopListings.size,
                    onSelectScreen = { activeScreen = it },
                    modifier = Modifier.align(Alignment.CenterEnd)
                )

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
                        onActivateDemoVip = {
                            maxEnergy = 15
                            energy = 15
                            crystals += 120
                            credits += 5000
                            GameCatalog.tools.filter { it.level == 3 }.forEach { topTool ->
                                if (ownedTools.none { it.spec.id == topTool.id }) {
                                    ownedTools.add(OwnedToolState(topTool, topTool.maxDurability))
                                }
                            }
                            sound.playCoin()
                            showVipModal = false
                            statusBanner = "👑 VIP-набор активирован: 15 ⚡ энергии и все инструменты 3 ур.!"
                            syncStorage()
                        },
                        onClose = { showVipModal = false }
                    )
                }
            }

            // Нижняя панель навигации: Верстак | Локации | Топ | Статистика | Кодекс
            BottomNavigationPanel(
                activeScreen = activeScreen,
                onTabSelect = { activeScreen = it }
            )
        }
    }
}

@Composable
fun TopHudBar(
    level: Int,
    exp: Int,
    credits: Int,
    crystals: Int,
    energy: Int,
    maxEnergy: Int,
    locationName: String,
    onOpenVip: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF0B101D).copy(alpha = 0.92f))
            .padding(horizontal = 10.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Ур. $level", color = Color(0xFF00E5FF), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Spacer(modifier = Modifier.width(6.dp))
                Text("• $locationName", color = Color.LightGray, fontSize = 11.sp)
            }
            Spacer(modifier = Modifier.height(3.dp))
            LinearProgressIndicator(
                progress = (exp.toFloat() / (level * 220f)).coerceIn(0f, 1f),
                color = Color(0xFF00E5FF),
                trackColor = Color(0xFF26324D),
                modifier = Modifier.width(120.dp).height(5.dp).clip(RoundedCornerShape(3.dp))
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("⚡$energy/$maxEnergy", color = Color(0xFFFFEE58), fontWeight = FontWeight.Bold, fontSize = 12.sp)
            Text("🪙$credits", color = Color(0xFF69F0AE), fontWeight = FontWeight.Bold, fontSize = 12.sp)
            Text("💎$crystals", color = Color(0xFFE040FB), fontWeight = FontWeight.Bold, fontSize = 12.sp)
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFFFFB300))
                    .clickable { onOpenVip() }
                    .padding(horizontal = 6.dp, vertical = 3.dp)
            ) {
                Text("VIP", color = Color.Black, fontWeight = FontWeight.ExtraBold, fontSize = 10.sp)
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
            onClick = { onSelectScreen(if (activeScreen == "Сайт") "Верстак" else "Сайт") }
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
    onSelectVisitor: (HallVisitor) -> Unit,
    onSelectTool: (String) -> Unit,
    onOpenToolRepair: (OwnedToolState) -> Unit,
    onAcceptOrder: () -> Unit,
    onDeclineVisitor: () -> Unit,
    onRepairTick: (Float) -> Unit,
    onRepairStageDone: () -> Unit,
    onPriceSliderChange: (Float) -> Unit,
    onFinishRepairDeal: (Boolean) -> Unit,
    onFinishShopBuyerDeal: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 64.dp, vertical = 6.dp), // отступы по бокам под боковые кнопки
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Очередь гостей в зале (до 3 человек)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            visitors.forEach { vis ->
                val isSelected = vis.uid == activeVisitor?.uid
                val resId = rememberDrawableRes(vis.client.drawableName)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (isSelected) Color(0xFF00E5FF).copy(alpha = 0.28f)
                            else Color(0xFF111827).copy(alpha = 0.85f)
                        )
                        .border(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) Color(0xFF00E5FF) else Color(0xFF2B3854),
                            shape = RoundedCornerShape(10.dp)
                        )
                        .clickable { onSelectVisitor(vis) }
                        .padding(4.dp)
                ) {
                    if (resId != 0) {
                        Image(
                            painter = painterResource(id = resId),
                            contentDescription = null,
                            modifier = Modifier.size(30.dp).clip(RoundedCornerShape(6.dp)),
                            contentScale = ContentScale.Crop
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Column {
                        Text(vis.client.name, color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            text = if (vis.type == VisitorType.SHOP_BUYER) "🛒 Покупка" else "🔧 Ремонт",
                            color = if (vis.type == VisitorType.SHOP_BUYER) Color(0xFFFFD54F) else Color(0xFF69F0AE),
                            fontSize = 8.sp
                        )
                    }
                }
            }
        }

        if (activeVisitor == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Ожидаем посетителей в зале...", color = Color.LightGray)
            }
            return
        }

        // Вариант 1: Посетитель пришёл купить лот с интернет-магазина
        if (activeVisitor.type == VisitorType.SHOP_BUYER) {
            val clientRes = rememberDrawableRes(activeVisitor.client.drawableName)
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF111827).copy(alpha = 0.92f)),
                border = BorderStroke(1.dp, Color(0xFFFFD54F)),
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
                            modifier = Modifier.size(86.dp).clip(RoundedCornerShape(12.dp)),
                            contentScale = ContentScale.Crop
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("${activeVisitor.client.name} (${activeVisitor.client.trait})", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text("Пришёл с сайта за лотом:", color = Color.LightGray, fontSize = 10.sp)
                    Text("«${activeVisitor.targetItemName}»", color = Color(0xFF00E5FF), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Готов заплатить: ~${activeVisitor.buyerOfferPrice} 🪙", color = Color(0xFF69F0AE), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(8.dp))

                    Text("Ваша цена при торге: ${askPriceSlider.roundToInt()} 🪙", color = Color(0xFFFFD54F), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Slider(
                        value = askPriceSlider,
                        onValueChange = onPriceSliderChange,
                        valueRange = (activeVisitor.buyerOfferPrice * 0.7f)..(activeVisitor.buyerOfferPrice * 1.4f)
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
            return
        }

        // Вариант 2: Приём заказа — наглядная таблица "Кто принёс ↔ Что принёс"
        val item = activeVisitor.repairItem ?: return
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
                    // Таблица из 2 колонок: Слева Персонаж, Справа Артефакт
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF172136), RoundedCornerShape(12.dp))
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        // Колонка 1: Персонаж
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

                        Text("➔", color = Color(0xFFFFD54F), fontSize = 20.sp, fontWeight = FontWeight.Bold)

                        // Колонка 2: Артефакт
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

                    // Табличка с параметрами заказа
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
            val relevantOwned = ownedTools.filter { it.spec.damageType == item.activeDamage }
            val hackSpec = remember(item.activeDamage, locationId) { GameCatalog.getHackToolFor(item.activeDamage, locationId) }

            val activeOwned = relevantOwned.firstOrNull { it.spec.id == selectedToolId }
            val activeSpec = activeOwned?.spec ?: hackSpec
            val isBroken = activeOwned != null && activeOwned.durability <= 0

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
                    val broken = owned.durability <= 0
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(82.dp)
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
                            text = if (broken) owned.spec.brokenLabel else "${owned.durability}/${owned.spec.maxDurability}",
                            color = if (broken) Color(0xFFFF8A80) else Color(0xFF69F0AE),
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
                        .width(84.dp)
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

@Composable
fun ToolsShopTab(
    credits: Int,
    crystals: Int,
    ownedTools: List<OwnedToolState>,
    onBuyTool: (ToolSpec) -> Unit,
    onOpenToolRepair: (OwnedToolState) -> Unit,
    onDiscardTool: (OwnedToolState) -> Unit
) {
    val grouped = remember { GameCatalog.tools.groupBy { it.damageType } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 64.dp, end = 64.dp, top = 8.dp, bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Text("🛠 Магазин инструментов", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }

        grouped.forEach { (damageType, toolsInCategory) ->
            item(key = "cat_${damageType.name}") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                        .background(Color(0xFF00E5FF).copy(alpha = 0.16f), RoundedCornerShape(8.dp))
                        .border(1.dp, Color(0xFF00E5FF).copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "▸ ${damageType.categoryTitle}",
                        color = Color(0xFF00E5FF),
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.sp
                    )
                }
            }

            items(toolsInCategory, key = { it.id }) { spec ->
                val owned = ownedTools.firstOrNull { it.spec.id == spec.id }
                val resId = rememberDrawableRes(spec.drawableName)
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF111827).copy(alpha = 0.92f))) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (resId != 0) {
                            Image(painter = painterResource(id = resId), contentDescription = null, modifier = Modifier.size(42.dp))
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${spec.name} • Ур.${spec.level}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Text(spec.description, color = Color.LightGray, fontSize = 9.sp, lineHeight = 12.sp)
                        }
                        if (owned == null) {
                            Button(
                                onClick = { onBuyTool(spec) },
                                enabled = credits >= spec.costCredits && crystals >= spec.costCrystals,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                val priceLabel = if (spec.costCrystals > 0) "${spec.costCredits}🪙+${spec.costCrystals}💎" else "${spec.costCredits}🪙"
                                Text(priceLabel, fontSize = 9.sp)
                            }
                        } else {
                            val broken = owned.durability <= 0
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = if (broken) spec.brokenLabel else "${owned.durability}/${spec.maxDurability}",
                                    color = if (broken) Color(0xFFFF5252) else Color(0xFF69F0AE),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.sp
                                )
                                if (owned.durability < spec.maxDurability) {
                                    OutlinedButton(
                                        onClick = { onOpenToolRepair(owned) },
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 1.dp),
                                        modifier = Modifier.height(24.dp)
                                    ) {
                                        Text(spec.fixActionLabel, fontSize = 8.sp, color = Color(0xFF00E5FF))
                                    }
                                    if (broken) {
                                        OutlinedButton(
                                            onClick = { onDiscardTool(owned) },
                                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 1.dp),
                                            modifier = Modifier.height(24.dp)
                                        ) {
                                            Text("Выброс", fontSize = 8.sp, color = Color(0xFFFF5252))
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
}

@Composable
fun JunkyardTabContent(
    location: LocationSpec,
    energy: Int,
    maxEnergy: Int,
    warehouseCount: Int,
    adWatchCount: Int,
    onScavenge: () -> Unit,
    onWatchAdEnergy: () -> Unit
) {
    val bgRes = rememberDrawableRes(location.junkyardBg)
    Box(modifier = Modifier.fillMaxSize()) {
        if (bgRes != 0) {
            Image(painter = painterResource(id = bgRes), contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        }
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 66.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Card(colors = CardDefaults.cardColors(containerColor = Color.Black.copy(alpha = 0.8f))) {
                Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(location.junkyardTitle, color = Color(0xFFFFD54F), fontWeight = FontWeight.Bold, fontSize = 14.sp, textAlign = TextAlign.Center)
                    Text("Находки → на Склад ($warehouseCount/20)", color = Color.White, fontSize = 10.sp)
                }
            }

            Button(
                onClick = onScavenge,
                enabled = energy > 0,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF6D00)),
                modifier = Modifier.size(138.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("ИСКАТЬ", fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
                    Text("-1 ⚡ энергии", fontSize = 10.sp)
                }
            }

            Button(
                onClick = onWatchAdEnergy,
                enabled = adWatchCount < 10 && energy < maxEnergy,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00C853))
            ) {
                Text("📺 +1 ⚡ ($adWatchCount/10)", fontSize = 11.sp)
            }
        }
    }
}

@Composable
fun WarehouseTabContent(
    warehouse: List<RepairItemInstance>,
    onTakeToWorkbench: (RepairItemInstance) -> Unit,
    onSendToLaptop: (RepairItemInstance) -> Unit,
    onDiscard: (RepairItemInstance) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 64.dp, vertical = 8.dp)) {
        Text("📦 Склад (${warehouse.size}/20)", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        Spacer(modifier = Modifier.height(6.dp))

        if (warehouse.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("На складе пусто.\nПоищите артефакты на свалке!", color = Color.LightGray, textAlign = TextAlign.Center, fontSize = 12.sp)
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(warehouse, key = { it.uid }) { item ->
                    val resId = rememberDrawableRes(item.artifact.drawableName)
                    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF111827).copy(alpha = 0.92f))) {
                        Column(modifier = Modifier.padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            if (resId != 0) {
                                Image(painter = painterResource(id = resId), contentDescription = null, modifier = Modifier.size(52.dp))
                            }
                            Text(item.artifact.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 10.sp, maxLines = 1)
                            Text("${item.source} • ${item.conditionPercent}%", color = Color(0xFF00E5FF), fontSize = 8.sp)
                            Spacer(modifier = Modifier.height(4.dp))
                            Button(
                                onClick = { onTakeToWorkbench(item) },
                                contentPadding = PaddingValues(2.dp),
                                modifier = Modifier.fillMaxWidth().height(24.dp)
                            ) {
                                Text("На верстак", fontSize = 9.sp)
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = { onSendToLaptop(item) },
                                    contentPadding = PaddingValues(1.dp),
                                    modifier = Modifier.weight(1f).height(22.dp)
                                ) {
                                    Text("Сайт", fontSize = 8.sp)
                                }
                                OutlinedButton(
                                    onClick = { onDiscard(item) },
                                    contentPadding = PaddingValues(1.dp),
                                    modifier = Modifier.weight(0.8f).height(22.dp)
                                ) {
                                    Text("Утиль", fontSize = 8.sp, color = Color(0xFFFF5252))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Экран Ноутбука на чистом размытом фоне лавки с адаптивной привязкой к матрице экрана
 * под любое разрешение (HD, FullHD+, 2K, любые соотношения сторон).
 */
@Composable
fun LaptopStoreScreen(
    laptopDrawable: String,
    listings: List<ShopListing>,
    onClose: () -> Unit,
    onUpdatePrice: (Int, Int) -> Unit,
    onRemoveListing: (ShopListing) -> Unit
) {
    val laptopRes = rememberDrawableRes(laptopDrawable)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 60.dp),
        contentAlignment = Alignment.Center
    ) {
        // Адаптивный размер квадратной картинки ноутбука под любую диагональ и плотность пикселей
        val laptopSize = min(maxWidth, maxHeight * 0.82f)
        // Внутренняя рамка экрана внутри спрайта ноутбука (строго в долях от laptopSize)
        val screenWidth = laptopSize * 0.72f
        val screenHeight = laptopSize * 0.45f
        val screenOffsetY = -laptopSize * 0.085f

        Box(
            modifier = Modifier.size(laptopSize),
            contentAlignment = Alignment.Center
        ) {
            if (laptopRes != 0) {
                Image(
                    painter = painterResource(id = laptopRes),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit
                )
            }

            // Область строго внутри рамки дисплея ноутбука
            Column(
                modifier = Modifier
                    .width(screenWidth)
                    .height(screenHeight)
                    .offset(y = screenOffsetY)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xFF070D19).copy(alpha = 0.86f))
                    .padding(horizontal = 8.dp, vertical = 5.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("🌐 ВИТРИНА ЛАВКИ", color = Color(0xFF00E5FF), fontWeight = FontWeight.Bold, fontSize = 10.sp)
                    Text(
                        "✖",
                        color = Color(0xFFFF5252),
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        modifier = Modifier.clickable { onClose() }.padding(horizontal = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.height(3.dp))

                if (listings.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            "Витрина пуста.\nВыставьте товары со Склада, чтобы привлечь покупателей!",
                            color = Color.LightGray,
                            fontSize = 9.sp,
                            textAlign = TextAlign.Center,
                            lineHeight = 12.sp
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(listings.size) { idx ->
                            val item = listings[idx]
                            val artRes = rememberDrawableRes(item.item.artifact.drawableName)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFF111C33), RoundedCornerShape(6.dp))
                                    .padding(horizontal = 5.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (artRes != 0) {
                                    Image(painter = painterResource(id = artRes), contentDescription = null, modifier = Modifier.size(22.dp))
                                }
                                Column(modifier = Modifier.weight(1f).padding(horizontal = 4.dp)) {
                                    Text(item.customTitle, color = Color.White, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("В продаже", color = Color(0xFF69F0AE), fontSize = 7.sp)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("-", color = Color.Yellow, fontSize = 11.sp, modifier = Modifier.clickable { onUpdatePrice(idx, -25) }.padding(horizontal = 3.dp))
                                    Text("${item.askPrice}🪙", color = Color(0xFFFFD54F), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                    Text("+", color = Color.Yellow, fontSize = 11.sp, modifier = Modifier.clickable { onUpdatePrice(idx, 25) }.padding(horizontal = 3.dp))
                                }
                                Spacer(modifier = Modifier.width(3.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Color(0xFF37474F))
                                        .clickable { onRemoveListing(item) }
                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                ) {
                                    Text("Снять", color = Color.White, fontSize = 8.sp)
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
fun LocationAndBackgroundScreen(
    currentLocation: LocationSpec,
    currentBg: String,
    playerLevel: Int,
    crystals: Int,
    purchasedBgs: List<String>,
    onSelectLocation: (LocationSpec) -> Unit,
    onSelectOrBuyBg: (String, Int, Boolean) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 64.dp, vertical = 8.dp)
            .background(Color(0xFF0E1424).copy(alpha = 0.94f), RoundedCornerShape(16.dp))
            .border(1.dp, Color(0xFF00E5FF).copy(alpha = 0.5f), RoundedCornerShape(16.dp))
            .padding(10.dp)
    ) {
        Text("🌍 Сектора и интерьеры", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            GameCatalog.locations.forEach { loc ->
                val locked = loc.isLocked || playerLevel < loc.minPlayerLevel
                val active = currentLocation.id == loc.id
                Column(
                    modifier = Modifier
                        .width(120.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (active) Color(0xFF00E5FF).copy(alpha = 0.25f) else Color(0xFF192238))
                        .border(1.dp, if (active) Color(0xFF00E5FF) else Color(0xFF2B3854), RoundedCornerShape(10.dp))
                        .clickable(enabled = !locked) { onSelectLocation(loc) }
                        .padding(7.dp)
                ) {
                    Text(loc.name, color = if (locked) Color.Gray else Color.White, fontWeight = FontWeight.Bold, fontSize = 10.sp, maxLines = 1)
                    Text(
                        text = when {
                            loc.isLocked -> "🔒 Скоро"
                            playerLevel < loc.minPlayerLevel -> "🔒 С ${loc.minPlayerLevel} ур."
                            active -> "✅ Выбран"
                            else -> "Перейти"
                        },
                        color = if (locked) Color.Gray else Color(0xFF69F0AE),
                        fontSize = 9.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Text("🖼 Интерьеры лавки (открываются по уровню):", color = Color(0xFFFFD54F), fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(6.dp))

        // Формируем список фонов с постепенным открытием обычных фонов по уровню
        val allLocBgs = buildList {
            currentLocation.regularBgs.forEachIndexed { idx, bg ->
                val reqLvl = GameCatalog.getRequiredLevelForRegularBg(currentLocation, idx)
                add(Triple(bg, 0, reqLvl))
            }
            currentLocation.premiumBgs.forEach { bg ->
                add(Triple(bg, 25, currentLocation.minPlayerLevel))
            }
            currentLocation.animBgs.forEach { bg ->
                add(Triple(bg, 60, currentLocation.minPlayerLevel))
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(allLocBgs) { (bgName, crystalPrice, reqLevel) ->
                val resId = rememberDrawableRes(bgName)
                val levelUnlocked = playerLevel >= reqLevel
                val owned = levelUnlocked && (crystalPrice == 0 || bgName in purchasedBgs)
                val active = currentBg == bgName

                Box(
                    modifier = Modifier
                        .height(78.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .border(2.dp, if (active) Color(0xFF00E5FF) else Color.DarkGray, RoundedCornerShape(8.dp))
                        .clickable { onSelectOrBuyBg(bgName, crystalPrice, levelUnlocked) }
                ) {
                    if (resId != 0) {
                        Image(
                            painter = painterResource(id = resId),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            alpha = if (levelUnlocked) 1f else 0.4f,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .background(Color.Black.copy(alpha = 0.78f))
                            .padding(2.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = when {
                                !levelUnlocked -> "🔒 Ур. $reqLevel"
                                active -> "✅ Активен"
                                owned -> "Доступен"
                                else -> "$crystalPrice 💎"
                            },
                            color = when {
                                !levelUnlocked -> Color(0xFFFF8A80)
                                owned -> Color(0xFF69F0AE)
                                else -> Color(0xFFE040FB)
                            },
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LeaderboardScreen(playerLevel: Int, stats: GameStatistics) {
    val rivals = remember(playerLevel, stats.totalRestored, stats.successfulDeals) {
        val list = mutableListOf(
            LeaderboardEntry(0, "Антиквар_99", 48, 310, 420),
            LeaderboardEntry(0, "КосмоБарыга", 34, 195, 280),
            LeaderboardEntry(0, "НеоМастер", 22, 118, 165),
            LeaderboardEntry(0, "СтарЛорд_RU", 14, 64, 90),
            LeaderboardEntry(0, "ТехноКот", 7, 25, 38),
            LeaderboardEntry(0, "Вы (Мастер)", playerLevel, stats.totalRestored, stats.successfulDeals, isPlayer = true)
        )
        list.sortedWith(
            compareByDescending<LeaderboardEntry> { it.level }
                .thenByDescending { it.restored }
                .thenByDescending { it.deals }
        ).mapIndexed { index, entry -> entry.copy(rank = index + 1) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 64.dp, vertical = 8.dp)
            .background(Color(0xFF0C1220).copy(alpha = 0.93f), RoundedCornerShape(16.dp))
            .padding(10.dp)
    ) {
        Text("🏆 Топ мастеров галактики", color = Color(0xFFFFD54F), fontWeight = FontWeight.Bold, fontSize = 14.sp)
        Text("Рейтинг: Уровень → Восстановлено → Сделки", color = Color.LightGray, fontSize = 9.sp)
        Spacer(modifier = Modifier.height(8.dp))

        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(rivals) { row ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            if (row.isPlayer) Color(0xFF00E5FF).copy(alpha = 0.25f) else Color(0xFF161F33),
                            RoundedCornerShape(10.dp)
                        )
                        .border(
                            1.dp,
                            if (row.isPlayer) Color(0xFF00E5FF) else Color.Transparent,
                            RoundedCornerShape(10.dp)
                        )
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("#${row.rank} ${row.name}", color = if (row.isPlayer) Color(0xFF00E5FF) else Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        Text("Починено: ${row.restored} • Сделок: ${row.deals}", color = Color.LightGray, fontSize = 9.sp)
                    }
                    Text("Ур. ${row.level}", color = Color(0xFFFFD54F), fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
fun StatisticsScreen(
    playerLevel: Int,
    exp: Int,
    credits: Int,
    crystals: Int,
    stats: GameStatistics,
    unlockedArtsCount: Int,
    unlockedClientsCount: Int
) {
    val rows = listOf(
        "Текущий уровень" to "$playerLevel ($exp / ${playerLevel * 220} XP)",
        "Баланс кредитов" to "$credits 🪙",
        "Звёздные кристаллы" to "$crystals 💎",
        "Отреставрировано вещей" to "${stats.totalRestored}",
        "Идеальных реставраций (100%)" to "${stats.idealRestorations}",
        "Успешных сделок" to "${stats.successfulDeals}",
        "Всего заработано" to "${stats.totalEarned} 🪙",
        "Рекорд прибыли за 1 сделку" to "+${stats.bestProfit} 🪙",
        "Вылазок на свалку" to "${stats.scavengeCount}",
        "Визитов патруля" to "${stats.policeVisits}",
        "Изучено артефактов" to "$unlockedArtsCount / ${GameCatalog.allArtifacts.size}",
        "Встречено клиентов" to "$unlockedClientsCount / ${GameCatalog.allClients.size}",
        "Время в игре" to "${stats.secondsPlayed / 60} мин ${stats.secondsPlayed % 60} сек"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 64.dp, vertical = 8.dp)
            .background(Color(0xFF0C1220).copy(alpha = 0.93f), RoundedCornerShape(16.dp))
            .padding(10.dp)
    ) {
        Text("📊 Статистика мастерской", color = Color(0xFF00E5FF), fontWeight = FontWeight.Bold, fontSize = 14.sp)
        Spacer(modifier = Modifier.height(8.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            items(rows) { (label, value) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF161F33), RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(label, color = Color.LightGray, fontSize = 10.sp)
                    Text(value, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                }
            }
        }
    }
}

@Composable
fun CodexScreen(
    unlockedArtifacts: List<String>,
    unlockedClients: List<String>
) {
    var selectedLoc by remember { mutableStateOf(LocationId.SPACE) }
    var showCharacters by remember { mutableStateOf(false) }

    val totalAll = GameCatalog.allArtifacts.size + GameCatalog.allClients.size
    val unlockedAll = unlockedArtifacts.size + unlockedClients.size
    val globalPct = if (totalAll > 0) (unlockedAll * 100 / totalAll) else 0

    val locArts = GameCatalog.allArtifacts.filter { it.locationId == selectedLoc }
    val locClients = GameCatalog.allClients.filter { it.locationId == selectedLoc }
    val locUnlockedCount = locArts.count { it.id in unlockedArtifacts } + locClients.count { it.id in unlockedClients }
    val locTotalCount = locArts.size + locClients.size
    val locPct = if (locTotalCount > 0) (locUnlockedCount * 100 / locTotalCount) else 0

    val bwMatrix = remember { ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) }) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 64.dp, vertical = 8.dp)
            .background(Color(0xFF0C1220).copy(alpha = 0.93f), RoundedCornerShape(16.dp))
            .padding(10.dp)
    ) {
        Text("📖 Кодекс коллекции: $globalPct%", color = Color(0xFFFFD54F), fontWeight = FontWeight.Bold, fontSize = 13.sp)
        Spacer(modifier = Modifier.height(4.dp))

        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            GameCatalog.locations.filter { !it.isLocked }.forEach { loc ->
                FilterChip(
                    selected = selectedLoc == loc.id,
                    onClick = { selectedLoc = loc.id },
                    label = { Text(loc.name, fontSize = 9.sp) }
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Сектор: $locPct%", color = Color(0xFF00E5FF), fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Row {
                TextButton(onClick = { showCharacters = false }, contentPadding = PaddingValues(4.dp)) {
                    Text("Вещи (${locArts.size})", color = if (!showCharacters) Color.Yellow else Color.Gray, fontSize = 10.sp)
                }
                TextButton(onClick = { showCharacters = true }, contentPadding = PaddingValues(4.dp)) {
                    Text("Гости (${locClients.size})", color = if (showCharacters) Color.Yellow else Color.Gray, fontSize = 10.sp)
                }
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (!showCharacters) {
                items(locArts) { art ->
                    val isOpen = art.id in unlockedArtifacts
                    val resId = rememberDrawableRes(art.drawableName)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .background(Color(0xFF182238), RoundedCornerShape(10.dp))
                            .padding(6.dp)
                    ) {
                        if (resId != 0) {
                            Image(
                                painter = painterResource(id = resId),
                                contentDescription = null,
                                colorFilter = if (isOpen) null else bwMatrix,
                                alpha = if (isOpen) 1f else 0.45f,
                                modifier = Modifier.size(48.dp)
                            )
                        }
                        Text(
                            text = if (isOpen) art.name else "Не изучено",
                            color = if (isOpen) Color.White else Color.Gray,
                            fontSize = 9.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            } else {
                items(locClients) { cl ->
                    val isOpen = cl.id in unlockedClients
                    val resId = rememberDrawableRes(cl.drawableName)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .background(Color(0xFF182238), RoundedCornerShape(10.dp))
                            .padding(6.dp)
                    ) {
                        if (resId != 0) {
                            Image(
                                painter = painterResource(id = resId),
                                contentDescription = null,
                                colorFilter = if (isOpen) null else bwMatrix,
                                alpha = if (isOpen) 1f else 0.45f,
                                modifier = Modifier.size(48.dp).clip(RoundedCornerShape(8.dp))
                            )
                        }
                        Text(
                            text = if (isOpen) cl.name else "Неизвестный",
                            color = if (isOpen) Color.White else Color.Gray,
                            fontSize = 9.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PoliceOverlayDialog(
    location: LocationSpec,
    fineAmount: Int,
    canPay: Boolean,
    onPayFine: () -> Unit,
    onWatchAdEscape: () -> Unit
) {
    val copRes = rememberDrawableRes(location.policeDrawable)
    Box(
        modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.82f)),
        contentAlignment = Alignment.Center
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF260909)),
            border = BorderStroke(2.dp, Color(0xFFFF1744)),
            modifier = Modifier.fillMaxWidth(0.86f)
        ) {
            Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                if (copRes != 0) {
                    Image(painter = painterResource(id = copRes), contentDescription = null, modifier = Modifier.size(110.dp))
                }
                Text("🚨 ${location.policeTitle}", color = Color(0xFFFF5252), fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "Поступила жалоба на нечестную торговлю! Оплатите штраф $fineAmount 🪙 или уладьте вопрос.",
                    color = Color.White,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = onPayFine,
                    enabled = canPay,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD50000)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Оплатить штраф ($fineAmount 🪙)")
                }
                Spacer(modifier = Modifier.height(6.dp))
                Button(
                    onClick = onWatchAdEscape,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00C853)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("📺 Договориться (За рекламу)")
                }
            }
        }
    }
}

@Composable
fun VipStarterModal(onActivateDemoVip: () -> Unit, onClose: () -> Unit) {
    Box(
        modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.8f)),
        contentAlignment = Alignment.Center
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF161D30)),
            border = BorderStroke(2.dp, Color(0xFFFFD54F)),
            modifier = Modifier.fillMaxWidth(0.86f)
        ) {
            Column(modifier = Modifier.padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("👑 НАБОР ГРАНД-МАСТЕРА", color = Color(0xFFFFD54F), fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
                Spacer(modifier = Modifier.height(10.dp))
                Text("• Максимум энергии навсегда: 15 ⚡ (вместо 5)\n• Все 5 профессиональных инструментов 3 уровня\n• +120 💎 кристаллов и +5000 🪙 кредитов", color = Color.White, fontSize = 12.sp)
                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = onActivateDemoVip,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFB300)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Активировать VIP-пак", color = Color.Black, fontWeight = FontWeight.Bold)
                }
                TextButton(onClick = onClose) {
                    Text("Закрыть", color = Color.LightGray)
                }
            }
        }
    }
}

@Composable
fun BottomNavigationPanel(
    activeScreen: String,
    onTabSelect: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF0A0E1A).copy(alpha = 0.96f))
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        val tabs = listOf(
            "Верстак" to "🔧",
            "Локации" to "🌍",
            "Топ" to "🏆",
            "Статистика" to "📊",
            "Кодекс" to "📖"
        )
        tabs.forEach { (id, icon) ->
            val selected = activeScreen == id
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onTabSelect(id) }
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(icon, fontSize = 17.sp)
                Text(
                    text = id,
                    color = if (selected) Color(0xFF00E5FF) else Color.Gray,
                    fontSize = 9.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                )
            }
        }
    }
}
