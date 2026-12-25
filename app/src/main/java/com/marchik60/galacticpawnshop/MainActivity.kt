package com.marchik60.galacticpawnshop

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.delay
import java.util.UUID
import kotlin.random.Random

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                GalacticPawnshopGameApp()
            }
        }
    }
}

@Composable
fun GalacticPawnshopGameApp() {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val storage = remember { GamePrefsStorage(context) }
    val dailyMgr = remember { DailyRewardManager(context) }
    val soundHelper = remember { SoundFeedbackHelper() }

    DisposableEffect(Unit) {
        onDispose { soundHelper.release() }
    }

    var credits by remember { mutableIntStateOf(storage.credits) }
    var crystals by remember { mutableIntStateOf(storage.crystals) }
    var level by remember { mutableIntStateOf(storage.level) }
    var exp by remember { mutableIntStateOf(storage.exp) }
    var energy by remember { mutableIntStateOf(storage.energy) }
    var maxEnergy by remember { mutableIntStateOf(storage.maxEnergy) }
    var isVip by remember { mutableStateOf(storage.isVip) }
    var soundEnabled by remember { mutableStateOf(storage.soundEnabled) }
    var dailyState by remember { mutableStateOf(dailyMgr.getState()) }

    var currentLocationId by remember { mutableStateOf(LocationId.SPACE) }
    var selectedBg by remember { mutableStateOf(storage.selectedBg) }
    var transitionTarget by remember { mutableStateOf<LocationSpec?>(null) }

    var activeTab by remember { mutableStateOf(MainTab.SHOP) }
    var showLocationsModal by remember { mutableStateOf(false) }
    var showJunkyardModal by remember { mutableStateOf(false) }
    var showLaptopModal by remember { mutableStateOf(false) }
    var showBankModal by remember { mutableStateOf(false) }
    var policeEvent by remember { mutableStateOf<PoliceViolationReason?>(null) }

    val unlockedBgs = remember {
        mutableStateListOf<String>().apply {
            val saved = storage.getUnlockedSet("unlocked_bgs")
            addAll(saved)
            if (!contains("bg_pawnshop_01")) add("bg_pawnshop_01")
            if (!contains("bg_sea_01")) add("bg_sea_01")
            if (!contains("bg_winter_01")) add("bg_winter_01")
        }
    }

    val ownedTools = remember {
        mutableStateMapOf<String, OwnedToolState>().apply {
            val savedIds = storage.getUnlockedSet("owned_tools")
            savedIds.forEach { id ->
                GameCatalog.allTools.find { it.id == id }?.let { spec ->
                    put(id, OwnedToolState(spec, spec.maxDurability))
                }
            }
        }
    }

    val warehouse = remember { mutableStateListOf<RepairItemInstance>() }
    val shopListings = remember { mutableStateListOf<ShopListing>() }
    val visitors = remember { mutableStateListOf<HallVisitor>() }
    var activeBenchItem by remember { mutableStateOf<RepairItemInstance?>(null) }
    var benchRevision by remember { mutableIntStateOf(0) }
    var selectedToolId by remember { mutableStateOf("") }
    var toolToRepair by remember { mutableStateOf<OwnedToolState?>(null) }

    var juiceBurst by remember { mutableStateOf<VisualJuiceBurst?>(null) }
    var toastMessage by remember { mutableStateOf<String?>(null) }

    val currentLocation = remember(currentLocationId) {
        GameCatalog.locations.find { it.id == currentLocationId } ?: GameCatalog.locations.first()
    }
    val palette = remember(currentLocationId) { getSectorPalette(currentLocationId) }

    fun syncPrefs() {
        storage.credits = credits
        storage.crystals = crystals
        storage.level = level
        storage.exp = exp
        storage.energy = energy
        storage.maxEnergy = maxEnergy
        storage.isVip = isVip
        storage.selectedBg = selectedBg
        storage.soundEnabled = soundEnabled
        storage.saveUnlockedSet("unlocked_bgs", unlockedBgs.toSet())
        storage.saveUnlockedSet("owned_tools", ownedTools.keys.toSet())
    }

    fun showBanner(msg: String) {
        toastMessage = msg
    }

    LaunchedEffect(toastMessage) {
        if (toastMessage != null) {
            delay(2600L)
            toastMessage = null
        }
    }

    fun grantExp(amount: Int) {
        exp += amount
        while (exp >= EconomyBalance.expNeededForLevel(level)) {
            exp -= EconomyBalance.expNeededForLevel(level)
            level += 1
            energy = maxEnergy
            crystals += 2
            soundHelper.playSuccess(soundEnabled)
            showBanner("🎉 Новый уровень $level! +2 💎 и полная энергия!")
        }
        syncPrefs()
    }

    fun createRandomArtifact(locId: LocationId, fromJunkyard: Boolean = false): RepairItemInstance {
        val pool = when (locId) {
            LocationId.SEA -> GameCatalog.seaArtifacts
            LocationId.WINTER -> GameCatalog.winterArtifacts
            else -> GameCatalog.spaceArtifacts
        }.filter { if (fromJunkyard) true else !it.junkyardOnly }

        val spec = pool.random()
        val startCond = if (fromJunkyard) Random.nextInt(12, 32) else Random.nextInt(25, 52)
        return RepairItemInstance(
            uid = UUID.randomUUID().toString(),
            artifact = spec,
            conditionPercent = startCond,
            activeDamage = spec.primaryDamage,
            secondaryPending = spec.secondaryDamage,
            source = if (fromJunkyard) "Свалка" else "Клиент"
        )
    }

    fun spawnVisitorFor(locId: LocationId) {
        val maxVis = EconomyBalance.getMaxVisitors(isVip)
        if (visitors.size >= maxVis) return

        val clientPool = when (locId) {
            LocationId.SEA -> GameCatalog.seaClients
            LocationId.WINTER -> GameCatalog.winterClients
            else -> GameCatalog.spaceClients
        }
        val client = clientPool.random()

        // Если на витрине есть товары, с шансом 45% приходит покупатель на витрину
        if (shopListings.isNotEmpty() && Random.nextFloat() < 0.45f) {
            val listing = shopListings.random()
            val tolerance = EconomyBalance.getBuyerAskTolerance(client.trait, isVip)
            val fair = EconomyBalance.estimateArtifactValue(listing.item)
            val offer = if (listing.askPrice <= (fair * tolerance).toInt()) {
                listing.askPrice
            } else {
                (fair * (0.85f + Random.nextFloat() * 0.25f)).toInt().coerceAtLeast(30)
            }
            visitors.add(
                HallVisitor(
                    uid = UUID.randomUUID().toString(),
                    type = VisitorType.SHOP_BUYER,
                    client = client,
                    targetListingUid = listing.uid,
                    targetItemName = listing.customTitle.ifBlank { listing.item.artifact.name },
                    buyerOfferPrice = offer
                )
            )
        } else {
            val item = createRandomArtifact(locId, fromJunkyard = false)
            val fullEstimate = (item.artifact.baseValue * 1.15f).toInt()
            val minB = (fullEstimate * 0.85f).toInt()
            val maxB = (fullEstimate * 1.25f).toInt()
            visitors.add(
                HallVisitor(
                    uid = UUID.randomUUID().toString(),
                    type = VisitorType.REPAIR_ORDER,
                    client = client,
                    repairItem = item,
                    minBudget = minB,
                    maxBudget = maxB
                )
            )
        }
    }

    LaunchedEffect(currentLocationId) {
        if (visitors.isEmpty()) {
            repeat(2) { spawnVisitorFor(currentLocationId) }
        }
        while (true) {
            delay(8500L)
            if (visitors.size < EconomyBalance.getMaxVisitors(isVip)) {
                spawnVisitorFor(currentLocationId)
            }
        }
    }

    fun startSectorFlight(target: LocationSpec) {
        if (target.isLocked) {
            showBanner("🔒 ${target.name} откроется в следующем обновлении!")
            return
        }
        if (target.id == currentLocationId) {
            showLocationsModal = false
            return
        }
        showLocationsModal = false
        transitionTarget = target
    }

    val isAnimatedBg = remember(selectedBg) {
        selectedBg.contains("_anim_")
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // 1. Живой фон выбранного интерьера ломбарда
        AnimatedSectorBackground(
            bgName = selectedBg,
            locationId = currentLocationId,
            isAnimatedBg = isAnimatedBg
        )

        // 2. Основной игровой интерфейс
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            // ВЕРХНИЙ HUD: Компактная шапка без нагромождения
            TopGameHud(
                level = level,
                exp = exp,
                credits = credits,
                crystals = crystals,
                energy = energy,
                maxEnergy = maxEnergy,
                isVip = isVip,
                location = currentLocation,
                palette = palette,
                onOpenLocations = { showLocationsModal = true },
                onOpenBank = { showBankModal = true },
                onRefillEnergy = {
                    if (energy >= maxEnergy) {
                        showBanner("⚡ Энергия уже полная!")
                    } else if (crystals >= EconomyBalance.ENERGY_CRYSTAL_REFILL_COST) {
                        crystals -= EconomyBalance.ENERGY_CRYSTAL_REFILL_COST
                        energy = maxEnergy
                        syncPrefs()
                        soundHelper.playSuccess(soundEnabled)
                        showBanner("⚡ Энергия восстановлена до максимума!")
                    } else {
                        showBankModal = true
                    }
                }
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Всплывающее уведомление
            AnimatedVisibility(
                visible = toastMessage != null,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                toastMessage?.let { msg ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 6.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF0A1428).copy(alpha = 0.94f))
                            .border(1.dp, palette.primary.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = msg,
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // ЦЕНТРАЛЬНАЯ РАБОЧАЯ ОБЛАСТЬ ВКЛАДОК
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (activeTab) {
                    MainTab.SHOP -> {
                        ShopHallScreen(
                            location = currentLocation,
                            palette = palette,
                            visitors = visitors,
                            shopListings = shopListings,
                            warehouse = warehouse,
                            isVip = isVip,
                            onAcceptRepairOrder = { vis ->
                                val item = vis.repairItem ?: return@ShopHallScreen
                                if (warehouse.size >= EconomyBalance.getMaxWarehouseSlots(isVip)) {
                                    showBanner("📦 Склад переполнен! Продайте или отремонтируйте вещи.")
                                    return@ShopHallScreen
                                }
                                warehouse.add(item)
                                visitors.remove(vis)
                                activeBenchItem = item
                                benchRevision++
                                activeTab = MainTab.WORKSHOP
                                soundHelper.playSuccess(soundEnabled)
                                showBanner("🔧 Взято в работу: ${item.artifact.name}")
                            },
                            onDeclineVisitor = { vis ->
                                visitors.remove(vis)
                                if (vis.client.trait == "Подозрительный" && Random.nextFloat() < 0.25f) {
                                    policeEvent = PoliceViolationReason.BUYER_RAGE_CALL
                                    soundHelper.playAlarm(soundEnabled)
                                }
                            },
                            onSellToBuyer = { vis ->
                                val listing = shopListings.find { it.uid == vis.targetListingUid }
                                if (listing != null) {
                                    shopListings.remove(listing)
                                    visitors.remove(vis)
                                    credits += vis.buyerOfferPrice
                                    syncPrefs()
                                    grantExp(35)
                                    soundHelper.playCoin(soundEnabled)
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    juiceBurst = VisualJuiceBurst(System.currentTimeMillis(), isGold = true)
                                    showBanner("💰 Продано за ${vis.buyerOfferPrice} 🪙!")
                                    if (listing.item.usedHackJob && Random.nextFloat() < 0.35f) {
                                        policeEvent = PoliceViolationReason.HACK_JOB_REPORT
                                        soundHelper.playAlarm(soundEnabled)
                                    }
                                } else {
                                    visitors.remove(vis)
                                }
                            },
                            onListFromWarehouse = { item ->
                                if (shopListings.size >= EconomyBalance.getMaxShopListings(isVip)) {
                                    showBanner("🪟 Все слоты витрины заняты!")
                                } else {
                                    warehouse.remove(item)
                                    val price = (EconomyBalance.estimateArtifactValue(item) * 1.15f).toInt()
                                    shopListings.add(
                                        ShopListing(
                                            uid = UUID.randomUUID().toString(),
                                            item = item,
                                            customTitle = item.artifact.name,
                                            askPrice = price
                                        )
                                    )
                                    soundHelper.playCoin(soundEnabled)
                                    showBanner("✨ Выставлено на витрину за $price 🪙")
                                }
                            },
                            onSendToWorkbench = { item ->
                                activeBenchItem = item
                                benchRevision++
                                activeTab = MainTab.WORKSHOP
                            },
                            onRemoveListing = { listing ->
                                shopListings.remove(listing)
                                warehouse.add(listing.item)
                            },
                            onOpenLaptop = { showLaptopModal = true }
                        )
                    }

                    MainTab.WORKSHOP -> {
                        WorkshopScreen(
                            locationId = currentLocationId,
                            palette = palette,
                            activeItem = activeBenchItem,
                            warehouse = warehouse,
                            ownedTools = ownedTools,
                            selectedToolId = selectedToolId,
                            revisionKey = benchRevision,
                            onSelectItem = { item ->
                                activeBenchItem = item
                                benchRevision++
                            },
                            onSelectTool = { selectedToolId = it },
                            onRepairToolRequest = { owned -> toolToRepair = owned },
                            onProgressStep = { delta ->
                                val cur = activeBenchItem ?: return@WorkshopScreen
                                val nextPct = (cur.conditionPercent + (delta * 25f).toInt()).coerceAtMost(99)
                                activeBenchItem = cur.copy(conditionPercent = nextPct)
                                benchRevision++
                            },
                            onStageComplete = {
                                val cur = activeBenchItem ?: return@WorkshopScreen
                                val activeTool = resolveActiveTool(cur.activeDamage, currentLocationId, ownedTools, selectedToolId)
                                val isHack = activeTool.level == 0

                                // Расход прочности инструмента
                                if (activeTool.level in 1..2) {
                                    ownedTools[activeTool.id]?.let { st ->
                                        st.durability = (st.durability - 14).coerceAtLeast(0)
                                    }
                                }

                                if (cur.secondaryPending != null) {
                                    val nextDamage = cur.secondaryPending!!
                                    val updated = cur.copy(
                                        conditionPercent = 65,
                                        activeDamage = nextDamage,
                                        secondaryPending = null,
                                        usedHackJob = cur.usedHackJob || isHack
                                    )
                                    activeBenchItem = updated
                                    val idx = warehouse.indexOfFirst { it.uid == cur.uid }
                                    if (idx >= 0) warehouse[idx] = updated
                                    benchRevision++
                                    soundHelper.playSuccess(soundEnabled)
                                    showBanner("⚙️ Этап 1 готов! Осталось: ${nextDamage.getLocalizedDamageTitle(currentLocationId)}")
                                } else {
                                    val completedItem = cur.copy(
                                        conditionPercent = 100,
                                        usedHackJob = cur.usedHackJob || isHack,
                                        isCompleted = true
                                    )
                                    activeBenchItem = completedItem
                                    val idx = warehouse.indexOfFirst { it.uid == cur.uid }
                                    if (idx >= 0) warehouse[idx] = completedItem
                                    benchRevision++
                                    grantExp(40)
                                    soundHelper.playSuccess(soundEnabled)
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    juiceBurst = VisualJuiceBurst(System.currentTimeMillis(), isGold = false, accentColor = palette.primary)
                                    showBanner("✨ Артефакт полностью восстановлен!")
                                }
                            },
                            onFinishToShowcase = { item ->
                                warehouse.removeAll { it.uid == item.uid }
                                activeBenchItem = warehouse.firstOrNull { !it.isCompleted }
                                if (shopListings.size < EconomyBalance.getMaxShopListings(isVip)) {
                                    val price = (EconomyBalance.estimateArtifactValue(item) * 1.18f).toInt()
                                    shopListings.add(
                                        ShopListing(
                                            uid = UUID.randomUUID().toString(),
                                            item = item,
                                            customTitle = item.artifact.name,
                                            askPrice = price
                                        )
                                    )
                                    activeTab = MainTab.SHOP
                                    showBanner("🪟 Выставлено на витрину за $price 🪙")
                                } else {
                                    warehouse.add(item)
                                    activeTab = MainTab.SHOP
                                    showBanner("📦 Убрано на склад (витрина заполнена)")
                                }
                            }
                        )
                    }

                    MainTab.TOOLS -> {
                        ToolsCatalogScreen(
                            location = currentLocation,
                            palette = palette,
                            credits = credits,
                            crystals = crystals,
                            ownedTools = ownedTools,
                            onBuyTool = { spec ->
                                if (credits < spec.costCredits || crystals < spec.costCrystals) {
                                    showBanner("❌ Недостаточно средств для покупки!")
                                } else {
                                    credits -= spec.costCredits
                                    crystals -= spec.costCrystals
                                    ownedTools[spec.id] = OwnedToolState(spec, spec.maxDurability)
                                    selectedToolId = spec.id
                                    syncPrefs()
                                    soundHelper.playCoin(soundEnabled)
                                    showBanner("🛠️ Куплено: ${spec.name}")
                                }
                            },
                            onRepairTool = { owned -> toolToRepair = owned }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // НИЖНИЙ ДОК-БАР НАВИГАЦИИ (4 крупные удобные кнопки)
            BottomDockBar(
                activeTab = activeTab,
                palette = palette,
                visitorsCount = visitors.size,
                pendingRepairCount = warehouse.count { !it.isCompleted },
                energy = energy,
                onSelectTab = { activeTab = it },
                onOpenJunkyard = {
                    if (energy <= 0) {
                        showBanner("⚡ Закончилась энергия для вылазки на свалку!")
                    } else {
                        showJunkyardModal = true
                    }
                }
            )
        }

        // 3. Эффект салюта/искр при наградах
        RewardParticleBurstOverlay(burst = juiceBurst)

        // 4. Модальное окно витрины секторов и интерьеров (с иллюстрациями loc_card_*)
        if (showLocationsModal) {
            LocationsShowcaseDialog(
                currentLocationId = currentLocationId,
                selectedBg = selectedBg,
                playerLevel = level,
                credits = credits,
                crystals = crystals,
                isVip = isVip,
                unlockedBgs = unlockedBgs,
                onSelectSector = { target -> startSectorFlight(target) },
                onSelectBg = { bgName, costCr, costGem ->
                    if (unlockedBgs.contains(bgName)) {
                        selectedBg = bgName
                        syncPrefs()
                        showBanner("🎨 Интерьер применён!")
                    } else if (costGem > 0 && isVip) {
                        unlockedBgs.add(bgName)
                        selectedBg = bgName
                        syncPrefs()
                        showBanner("👑 VIP-интерьер открыт!")
                    } else if (credits >= costCr && crystals >= costGem) {
                        credits -= costCr
                        crystals -= costGem
                        unlockedBgs.add(bgName)
                        selectedBg = bgName
                        syncPrefs()
                        soundHelper.playCoin(soundEnabled)
                        showBanner("✨ Новый интерьер куплен и установлен!")
                    } else {
                        showBanner("❌ Недостаточно ресурсов для этого интерьера")
                    }
                },
                onClose = { showLocationsModal = false }
            )
        }

        // 5. Модальное окно вылазки на свалку
        if (showJunkyardModal) {
            JunkyardScavengeDialog(
                location = currentLocation,
                palette = palette,
                onSuccessLoot = {
                    energy = (energy - 1).coerceAtLeast(0)
                    val found = createRandomArtifact(currentLocationId, fromJunkyard = true)
                    if (warehouse.size < EconomyBalance.getMaxWarehouseSlots(isVip)) {
                        warehouse.add(found)
                        activeBenchItem = found
                        benchRevision++
                        activeTab = MainTab.WORKSHOP
                        showBanner("🎁 Найдено на свалке: ${found.artifact.name}!")
                    } else {
                        val scrap = found.artifact.baseValue / 2
                        credits += scrap
                        showBanner("📦 Склад полон — находка сдана за $scrap 🪙")
                    }
                    grantExp(30)
                    soundHelper.playSuccess(soundEnabled)
                    showJunkyardModal = false
                },
                onCaughtByGuard = {
                    energy = (energy - 1).coerceAtLeast(0)
                    syncPrefs()
                    showJunkyardModal = false
                    policeEvent = PoliceViolationReason.CONTRABAND_SCAN
                    soundHelper.playAlarm(soundEnabled)
                },
                onClose = { showJunkyardModal = false }
            )
        }

        // 6. Ремонт сломанного инструмента
        toolToRepair?.let { brokenTool ->
            ToolRepairMiniGameModal(
                tool = brokenTool,
                locationId = currentLocationId,
                onFixed = {
                    brokenTool.durability = brokenTool.spec.maxDurability
                    toolToRepair = null
                    soundHelper.playSuccess(soundEnabled)
                    showBanner("🔧 ${brokenTool.spec.name} полностью восстановлен!")
                },
                onDiscardTool = {
                    ownedTools.remove(brokenTool.spec.id)
                    toolToRepair = null
                    showBanner("🗑️ Инструмент утилизирован")
                },
                onClose = { toolToRepair = null }
            )
        }

        // 7. Бортовой ноутбук (рейтинг, VIP, ежедневные кристаллы)
        if (showLaptopModal) {
            LaptopHubDialog(
                location = currentLocation,
                palette = palette,
                level = level,
                credits = credits,
                crystals = crystals,
                isVip = isVip,
                soundEnabled = soundEnabled,
                dailyState = dailyState,
                onToggleSound = {
                    soundEnabled = !soundEnabled
                    syncPrefs()
                },
                onWatchAdForCrystals = {
                    if (dailyState.adsWatchedToday < EconomyBalance.MAX_DAILY_CRYSTAL_ADS) {
                        AdMediationStub.showRewardedAd(context, "laptop_crystals") {
                            dailyState = dailyMgr.recordAdWatched()
                            crystals += EconomyBalance.CRYSTALS_PER_AD
                            syncPrefs()
                            soundHelper.playCoin(soundEnabled)
                            showBanner("💎 +${EconomyBalance.CRYSTALS_PER_AD} кристаллов получено!")
                        }
                    }
                },
                onBuyVip = {
                    if (!isVip && crystals >= EconomyBalance.VIP_CRYSTAL_COST) {
                        crystals -= EconomyBalance.VIP_CRYSTAL_COST
                        isVip = true
                        credits += EconomyBalance.VIP_BONUS_CREDITS
                        crystals += EconomyBalance.VIP_BONUS_CRYSTALS
                        syncPrefs()
                        soundHelper.playSuccess(soundEnabled)
                        showBanner("👑 VIP-статус активирован!")
                    }
                },
                onClose = { showLaptopModal = false }
            )
        }

        // 8. Банк / Пополнение ресурсов
        if (showBankModal) {
            BankQuickDialog(
                palette = palette,
                credits = credits,
                crystals = crystals,
                onExchangeGemsToCredits = {
                    if (crystals >= 5) {
                        crystals -= 5
                        credits += 650
                        syncPrefs()
                        soundHelper.playCoin(soundEnabled)
                        showBanner("🪙 Обменяно: +650 кредитов!")
                    }
                },
                onFreeAdPack = {
                    AdMediationStub.showRewardedAd(context, "bank_pack") {
                        credits += 300
                        crystals += 2
                        syncPrefs()
                        soundHelper.playCoin(soundEnabled)
                        showBanner("🎁 Бонус: +300 🪙 и +2 💎")
                    }
                },
                onClose = { showBankModal = false }
            )
        }

        // 9. Проверка патруля сектора
        policeEvent?.let { reason ->
            PoliceInspectionDialog(
                location = currentLocation,
                reason = reason,
                credits = credits,
                crystals = crystals,
                onPayCredits = {
                    val fine = EconomyBalance.POLICE_BRIBE_CREDITS
                    credits = (credits - fine).coerceAtLeast(0)
                    syncPrefs()
                    policeEvent = null
                    showBanner("🚓 Штраф $fine 🪙 оплачен. Инцидент закрыт.")
                },
                onPayCrystals = {
                    if (crystals >= EconomyBalance.POLICE_BRIBE_CRYSTALS) {
                        crystals -= EconomyBalance.POLICE_BRIBE_CRYSTALS
                        syncPrefs()
                        policeEvent = null
                        showBanner("💎 Вопрос улажен через VIP-пропуск!")
                    }
                }
            )
        }

        // 10. Кинематографическая заставка перелёта ракеты между секторами
        transitionTarget?.let { target ->
            SectorTransitionOverlay(
                targetLocation = target,
                onFinished = {
                    currentLocationId = target.id
                    val defaultBg = target.regularBgs.firstOrNull() ?: "bg_pawnshop_01"
                    if (!unlockedBgs.contains(defaultBg)) unlockedBgs.add(defaultBg)
                    selectedBg = defaultBg
                    visitors.clear()
                    repeat(2) { spawnVisitorFor(target.id) }
                    syncPrefs()
                    transitionTarget = null
                    soundHelper.playSuccess(soundEnabled)
                    showBanner("🚀 Прибытие: ${target.name}!")
                }
            )
        }
    }
}

private fun resolveActiveTool(
    damageType: DamageType,
    locationId: LocationId,
    ownedTools: Map<String, OwnedToolState>,
    selectedToolId: String
): ToolSpec {
    val matchingOwned = ownedTools.values
        .filter { it.spec.locationId == locationId && it.spec.damageType == damageType }
        .sortedByDescending { it.spec.level }

    val explicitlySelected = matchingOwned.find { it.spec.id == selectedToolId }
    if (explicitlySelected != null) return explicitlySelected.spec
    if (matchingOwned.isNotEmpty()) return matchingOwned.first().spec
    return GameCatalog.getHackToolFor(damageType, locationId)
}

@Composable
private fun TopGameHud(
    level: Int,
    exp: Int,
    credits: Int,
    crystals: Int,
    energy: Int,
    maxEnergy: Int,
    isVip: Boolean,
    location: LocationSpec,
    palette: SectorPalette,
    onOpenLocations: () -> Unit,
    onOpenBank: () -> Unit,
    onRefillEnergy: () -> Unit
) {
    GlassBevelPanel(
        accentColor = palette.primary,
        glassTop = palette.glassTop,
        glassBottom = palette.glassBottom,
        cornerRadius = 16.dp,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            // Левый блок: Уровень + кнопка смены сектора
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White.copy(alpha = 0.06f))
                    .clickable { onOpenLocations() }
                    .padding(horizontal = 8.dp, vertical = 5.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Brush.verticalGradient(listOf(palette.primary, palette.secondary)))
                ) {
                    Text(
                        text = "$level",
                        color = Color(0xFF040A14),
                        fontWeight = FontWeight.Black,
                        fontSize = 12.sp
                    )
                }
                Spacer(modifier = Modifier.width(7.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = location.name,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (isVip) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("👑", fontSize = 10.sp)
                        }
                    }
                    Text(
                        text = "🚀 Сменить сектор / фон ▾",
                        color = palette.primary,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            // Правый блок: Валюты и энергия
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                ResourcePill(
                    icon = "🪙",
                    value = "$credits",
                    accent = Color(0xFFFFD54F),
                    onClick = onOpenBank
                )
                ResourcePill(
                    icon = "💎",
                    value = "$crystals",
                    accent = Color(0xFF00E5FF),
                    onClick = onOpenBank
                )
                ResourcePill(
                    icon = "⚡",
                    value = "$energy/$maxEnergy",
                    accent = if (energy <= 1) Color(0xFFFF5252) else Color(0xFF69F0AE),
                    pulseWhenLow = energy <= 1,
                    onClick = onRefillEnergy
                )
            }
        }
    }
}

@Composable
private fun BottomDockBar(
    activeTab: MainTab,
    palette: SectorPalette,
    visitorsCount: Int,
    pendingRepairCount: Int,
    energy: Int,
    onSelectTab: (MainTab) -> Unit,
    onOpenJunkyard: () -> Unit
) {
    GlassBevelPanel(
        accentColor = palette.primary,
        glassTop = palette.glassTop,
        glassBottom = palette.glassBottom,
        cornerRadius = 18.dp,
        contentPadding = PaddingValues(6.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            DockNavItem(
                icon = "🏛️",
                label = "Лавка",
                badge = if (visitorsCount > 0) "$visitorsCount" else null,
                selected = activeTab == MainTab.SHOP,
                accent = palette.primary,
                modifier = Modifier.weight(1f),
                onClick = { onSelectTab(MainTab.SHOP) }
            )
            DockNavItem(
                icon = "🔧",
                label = "Верстак",
                badge = if (pendingRepairCount > 0) "$pendingRepairCount" else null,
                selected = activeTab == MainTab.WORKSHOP,
                accent = palette.secondary,
                modifier = Modifier.weight(1f),
                onClick = { onSelectTab(MainTab.WORKSHOP) }
            )
            DockNavItem(
                icon = "🧰",
                label = "Каталог",
                badge = null,
                selected = activeTab == MainTab.TOOLS,
                accent = palette.gold,
                modifier = Modifier.weight(1f),
                onClick = { onSelectTab(MainTab.TOOLS) }
            )
            DockNavItem(
                icon = "🛸",
                label = "Свалка",
                badge = "$energy⚡",
                selected = false,
                accent = Color(0xFFFF9100),
                modifier = Modifier.weight(1f),
                onClick = onOpenJunkyard
            )
        }
    }
}

@Composable
private fun DockNavItem(
    icon: String,
    label: String,
    badge: String?,
    selected: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(13.dp)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(50.dp)
            .clip(shape)
            .background(
                if (selected) Brush.verticalGradient(listOf(accent.copy(alpha = 0.34f), accent.copy(alpha = 0.14f)))
                else Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.05f), Color.Transparent))
            )
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) accent else Color.White.copy(alpha = 0.12f),
                shape = shape
            )
            .clickable { onClick() }
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(icon, fontSize = 15.sp)
                if (badge != null) {
                    Spacer(modifier = Modifier.width(3.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(accent.copy(alpha = 0.28f))
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                    ) {
                        Text(badge, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Black)
                    }
                }
            }
            Text(
                text = label,
                color = if (selected) Color.White else Color.White.copy(alpha = 0.72f),
                fontSize = 10.sp,
                fontWeight = if (selected) FontWeight.Black else FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun ShopHallScreen(
    location: LocationSpec,
    palette: SectorPalette,
    visitors: List<HallVisitor>,
    shopListings: List<ShopListing>,
    warehouse: List<RepairItemInstance>,
    isVip: Boolean,
    onAcceptRepairOrder: (HallVisitor) -> Unit,
    onDeclineVisitor: (HallVisitor) -> Unit,
    onSellToBuyer: (HallVisitor) -> Unit,
    onListFromWarehouse: (RepairItemInstance) -> Unit,
    onSendToWorkbench: (RepairItemInstance) -> Unit,
    onRemoveListing: (ShopListing) -> Unit,
    onOpenLaptop: () -> Unit
) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // Витрина голографических капсул
        item {
            GlassBevelPanel(
                accentColor = palette.gold,
                glassTop = palette.glassTop,
                glassBottom = palette.glassBottom,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "✨ ВИТРИНА ЛАВКИ (${shopListings.size}/${EconomyBalance.getMaxShopListings(isVip)})",
                        color = palette.gold,
                        fontWeight = FontWeight.Black,
                        fontSize = 11.sp
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(palette.primary.copy(alpha = 0.18f))
                            .border(1.dp, palette.primary.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                            .clickable { onOpenLaptop() }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text("💻 Терминал / VIP", color = palette.primary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                if (shopListings.isEmpty()) {
                    Text(
                        text = "Витрина пуста. Отреставрируйте артефакт или выставьте со склада ниже.",
                        color = Color.White.copy(alpha = 0.65f),
                        fontSize = 11.sp
                    )
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(shopListings, key = { it.uid }) { listing ->
                            HoloShowcaseCapsule(
                                listing = listing,
                                onRemove = { onRemoveListing(listing) }
                            )
                        }
                    }
                }
            }
        }

        // Очередь клиентов в зале
        item {
            Text(
                text = "👥 ПОСЕТИТЕЛИ В ЗАЛЕ (${visitors.size}/${EconomyBalance.getMaxVisitors(isVip)})",
                color = Color.White,
                fontWeight = FontWeight.Black,
                fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }

        items(visitors, key = { it.uid }) { vis ->
            val charRes = rememberDrawableRes(vis.client.drawableName)
            GlassBevelPanel(
                accentColor = if (vis.type == VisitorType.SHOP_BUYER) palette.gold else palette.primary,
                glassTop = palette.glassTop,
                glassBottom = palette.glassBottom,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(62.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.08f))
                            .border(1.dp, palette.primary.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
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
                            Text(
                                text = vis.client.name,
                                color = Color.White,
                                fontWeight = FontWeight.Black,
                                fontSize = 13.sp,
                                maxLines = 1
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(palette.primary.copy(alpha = 0.2f))
                                    .padding(horizontal = 6.dp, vertical = 1.dp)
                            ) {
                                Text(vis.client.trait, color = palette.primary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        if (vis.type == VisitorType.REPAIR_ORDER && vis.repairItem != null) {
                            Text(
                                text = "Заказ: ${vis.repairItem.artifact.name} (${vis.repairItem.conditionPercent}%)",
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 11.sp
                            )
                            Text(
                                text = "Бюджет: ${vis.minBudget}–${vis.maxBudget} 🪙",
                                color = palette.gold,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        } else {
                            Text(
                                text = "Хочет купить: ${vis.targetItemName}",
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 11.sp
                            )
                            Text(
                                text = "Предлагает: ${vis.buyerOfferPrice} 🪙",
                                color = Color(0xFF69F0AE),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    if (vis.type == VisitorType.REPAIR_ORDER) {
                        JuicyGameButton(
                            text = "🔧 ВЗЯТЬ В РЕМОНТ",
                            onClick = { onAcceptRepairOrder(vis) },
                            topColor = palette.primary,
                            bottomColor = Color(0xFF00838F),
                            lipColor = Color(0xFF004D40),
                            textColor = Color(0xFF040A14),
                            height = 38.dp,
                            modifier = Modifier.weight(1.4f)
                        )
                    } else {
                        JuicyGameButton(
                            text = "💰 ПРОДАТЬ (+${vis.buyerOfferPrice} 🪙)",
                            onClick = { onSellToBuyer(vis) },
                            height = 38.dp,
                            modifier = Modifier.weight(1.4f)
                        )
                    }
                    JuicyGameButton(
                        text = "Отказ",
                        onClick = { onDeclineVisitor(vis) },
                        topColor = Color(0xFF455A64),
                        bottomColor = Color(0xFF263238),
                        lipColor = Color(0xFF102027),
                        height = 38.dp,
                        modifier = Modifier.weight(0.7f)
                    )
                }
            }
        }

        // Склад артефактов
        if (warehouse.isNotEmpty()) {
            item {
                Text(
                    text = "📦 СКЛАД ЛАВКИ (${warehouse.size}/${EconomyBalance.getMaxWarehouseSlots(isVip)})",
                    color = Color.White,
                    fontWeight = FontWeight.Black,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 4.dp, start = 4.dp)
                )
            }
            items(warehouse, key = { it.uid }) { item ->
                GlassBevelPanel(
                    accentColor = if (item.isCompleted) Color(0xFF69F0AE) else palette.secondary,
                    glassTop = palette.glassTop,
                    glassBottom = palette.glassBottom,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ArtifactThumbnail(drawableName = item.artifact.drawableName, size = 48)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.artifact.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text(
                                text = "Состояние: ${item.conditionPercent}% • Оценка ~${EconomyBalance.estimateArtifactValue(item)} 🪙",
                                color = if (item.isCompleted) Color(0xFF69F0AE) else Color.LightGray,
                                fontSize = 11.sp
                            )
                        }
                        if (item.isCompleted) {
                            JuicyGameButton(
                                text = "На витрину",
                                onClick = { onListFromWarehouse(item) },
                                height = 36.dp,
                                modifier = Modifier.width(106.dp)
                            )
                        } else {
                            JuicyGameButton(
                                text = "Чинить",
                                onClick = { onSendToWorkbench(item) },
                                topColor = palette.primary,
                                bottomColor = Color(0xFF00838F),
                                lipColor = Color(0xFF004D40),
                                textColor = Color(0xFF040A14),
                                height = 36.dp,
                                modifier = Modifier.width(94.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WorkshopScreen(
    locationId: LocationId,
    palette: SectorPalette,
    activeItem: RepairItemInstance?,
    warehouse: List<RepairItemInstance>,
    ownedTools: Map<String, OwnedToolState>,
    selectedToolId: String,
    revisionKey: Int,
    onSelectItem: (RepairItemInstance) -> Unit,
    onSelectTool: (String) -> Unit,
    onRepairToolRequest: (OwnedToolState) -> Unit,
    onProgressStep: (Float) -> Unit,
    onStageComplete: () -> Unit,
    onFinishToShowcase: (RepairItemInstance) -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        if (activeItem == null) {
            GlassBevelPanel(
                accentColor = palette.primary,
                glassTop = palette.glassTop,
                glassBottom = palette.glassBottom,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "🔧 ВЕРСТАК СВОБОДЕН",
                    color = palette.primary,
                    fontWeight = FontWeight.Black,
                    fontSize = 14.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Возьмите заказ у посетителя в зале или найдите редкий предмет на свалке!",
                    color = Color.White.copy(alpha = 0.8f),
                    fontSize = 12.sp
                )
            }
        } else {
            val activeTool = resolveActiveTool(activeItem.activeDamage, locationId, ownedTools, selectedToolId)
            val ownedState = ownedTools[activeTool.id]
            val toolBroken = ownedState != null && ownedState.durability <= 0

            val availableForDamage = remember(activeItem.activeDamage, locationId, ownedTools.size) {
                val hack = GameCatalog.getHackToolFor(activeItem.activeDamage, locationId) to null
                val ownedList = ownedTools.values
                    .filter { it.spec.locationId == locationId && it.spec.damageType == activeItem.activeDamage }
                    .sortedBy { it.spec.level }
                    .map { it.spec to it }
                listOf(hack) + ownedList
            }

            RealisticWorkbenchStage(
                item = activeItem,
                locationId = locationId,
                activeTool = activeTool,
                toolBroken = toolBroken,
                availableTools = availableForDamage,
                selectedToolId = activeTool.id,
                onSelectTool = onSelectTool,
                onRepairCurrentTool = if (toolBroken && ownedState != null) {
                    { onRepairToolRequest(ownedState) }
                } else null,
                revisionKey = revisionKey,
                onProgressStep = onProgressStep,
                onStageComplete = onStageComplete
            )

            // Панель выбора инструмента под текущую поломку
            GlassBevelPanel(
                accentColor = palette.secondary,
                glassTop = palette.glassTop,
                glassBottom = palette.glassBottom,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "ИНСТРУМЕНТ ДЛЯ: ${activeItem.activeDamage.categoryTitle.uppercase()}",
                    color = palette.primary,
                    fontWeight = FontWeight.Black,
                    fontSize = 10.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(availableForDamage, key = { it.first.id }) { (spec, state) ->
                        val isSel = spec.id == activeTool.id
                        val isBrk = state != null && state.durability <= 0
                        val iconRes = rememberDrawableRes(spec.drawableName)
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .width(104.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isSel) palette.primary.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.06f))
                                .border(
                                    width = if (isSel) 1.5.dp else 1.dp,
                                    color = when {
                                        isBrk -> Color(0xFFFF5252)
                                        isSel -> palette.primary
                                        else -> Color.White.copy(alpha = 0.15f)
                                    },
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable {
                                    if (isBrk && state != null) onRepairToolRequest(state)
                                    else onSelectTool(spec.id)
                                }
                                .padding(6.dp)
                        ) {
                            if (iconRes != 0) {
                                Image(painter = painterResource(id = iconRes), contentDescription = null, modifier = Modifier.size(34.dp))
                            }
                            Text(spec.name, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                text = when {
                                    isBrk -> "⚠️ СЛОМАН"
                                    spec.level == 0 -> "Кустарный"
                                    spec.isInfinite -> "∞ Вечный"
                                    else -> "Прочн: ${state?.durability ?: 0}%"
                                },
                                color = if (isBrk) Color(0xFFFF5252) else palette.gold,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                if (activeItem.isCompleted) {
                    Spacer(modifier = Modifier.height(8.dp))
                    JuicyGameButton(
                        text = "✨ ВЫСТАВИТЬ ГОТОВЫЙ АРТЕФАКТ НА ВИТРИНУ",
                        onClick = { onFinishToShowcase(activeItem) },
                        height = 42.dp,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Очередь предметов на верстак
        if (warehouse.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(warehouse, key = { it.uid }) { wItem ->
                    val selected = wItem.uid == activeItem?.uid
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) palette.primary.copy(alpha = 0.25f) else Color(0xFF0A1224).copy(alpha = 0.85f))
                            .border(1.dp, if (selected) palette.primary else Color.White.copy(alpha = 0.16f), RoundedCornerShape(12.dp))
                            .clickable { onSelectItem(wItem) }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        ArtifactThumbnail(drawableName = wItem.artifact.drawableName, size = 32)
                        Spacer(modifier = Modifier.width(6.dp))
                        Column {
                            Text(wItem.artifact.name, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            Text("${wItem.conditionPercent}%", color = palette.primary, fontSize = 10.sp, fontWeight = FontWeight.Black)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ToolsCatalogScreen(
    location: LocationSpec,
    palette: SectorPalette,
    credits: Int,
    crystals: Int,
    ownedTools: Map<String, OwnedToolState>,
    onBuyTool: (ToolSpec) -> Unit,
    onRepairTool: (OwnedToolState) -> Unit
) {
    val tools = remember(location.id) { GameCatalog.getToolsForLocation(location.id) }
    var selectedCategory by remember { mutableStateOf<DamageType?>(null) }

    val filtered = remember(tools, selectedCategory) {
        if (selectedCategory == null) tools else tools.filter { it.damageType == selectedCategory }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(bottom = 8.dp)
        ) {
            item {
                FilterChip(
                    selected = selectedCategory == null,
                    onClick = { selectedCategory = null },
                    label = { Text("Все (${tools.size})", fontSize = 11.sp) }
                )
            }
            items(DamageType.entries) { dmg ->
                FilterChip(
                    selected = selectedCategory == dmg,
                    onClick = { selectedCategory = dmg },
                    label = { Text(dmg.shortTabTitle, fontSize = 11.sp) }
                )
            }
        }

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(filtered, key = { it.id }) { spec ->
                val owned = ownedTools[spec.id]
                val iconRes = rememberDrawableRes(spec.drawableName)
                GlassBevelPanel(
                    accentColor = if (owned != null) Color(0xFF69F0AE) else palette.primary,
                    glassTop = palette.glassTop,
                    glassBottom = palette.glassBottom,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(54.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White.copy(alpha = 0.08f))
                        ) {
                            if (iconRes != 0) {
                                Image(painter = painterResource(id = iconRes), contentDescription = null, modifier = Modifier.size(44.dp))
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${spec.name} • Ур.${spec.level}", color = Color.White, fontWeight = FontWeight.Black, fontSize = 13.sp)
                            Text(spec.description, color = Color.White.copy(alpha = 0.72f), fontSize = 11.sp, maxLines = 2)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        if (owned != null) {
                            if (owned.durability <= 0) {
                                JuicyGameButton(
                                    text = "Починить",
                                    onClick = { onRepairTool(owned) },
                                    topColor = Color(0xFFFF5252),
                                    bottomColor = Color(0xFFD50000),
                                    lipColor = Color(0xFF7F0000),
                                    height = 38.dp,
                                    modifier = Modifier.width(96.dp)
                                )
                            } else {
                                Text(
                                    text = if (spec.isInfinite) "✓ ВЕЧНЫЙ" else "✓ ${owned.durability}%",
                                    color = Color(0xFF69F0AE),
                                    fontWeight = FontWeight.Black,
                                    fontSize = 11.sp
                                )
                            }
                        } else {
                            val priceLabel = buildString {
                                if (spec.costCredits > 0) append("${spec.costCredits}🪙")
                                if (spec.costCrystals > 0) append(" ${spec.costCrystals}💎")
                            }
                            JuicyGameButton(
                                text = priceLabel,
                                enabled = credits >= spec.costCredits && crystals >= spec.costCrystals,
                                onClick = { onBuyTool(spec) },
                                height = 38.dp,
                                modifier = Modifier.width(102.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Обновлённая витрина секторов и интерьеров с крупными карточками loc_card_space / loc_card_sea / loc_card_winter / loc_card_magic
 * и чёткой кнопкой "ПЕРЕЛЕТЕТЬ В СЕКТОР"
 */
@Composable
private fun LocationsShowcaseDialog(
    currentLocationId: LocationId,
    selectedBg: String,
    playerLevel: Int,
    credits: Int,
    crystals: Int,
    isVip: Boolean,
    unlockedBgs: List<String>,
    onSelectSector: (LocationSpec) -> Unit,
    onSelectBg: (bgName: String, costCr: Int, costGem: Int) -> Unit,
    onClose: () -> Unit
) {
    val activeLoc = GameCatalog.locations.find { it.id == currentLocationId } ?: GameCatalog.locations.first()
    val palette = getSectorPalette(currentLocationId)

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF030712).copy(alpha = 0.92f))
                .systemBarsPadding()
                .padding(14.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Text(
                            text = "ГАЛАКТИЧЕСКАЯ КАРТА СЕКТОРОВ",
                            color = palette.primary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = "Выбор локации и интерьера лавки",
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                    JuicyGameButton(
                        text = "✕ Закрыть",
                        onClick = onClose,
                        topColor = Color(0xFF455A64),
                        bottomColor = Color(0xFF263238),
                        lipColor = Color(0xFF102027),
                        height = 38.dp,
                        modifier = Modifier.width(96.dp)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    // Большие карточки секторов (loc_card_space, loc_card_sea, loc_card_winter, loc_card_magic)
                    items(GameCatalog.locations, key = { it.id.name }) { loc ->
                        val cardRes = rememberDrawableRes(getLocationCardDrawable(loc.id))
                        val isCurrent = loc.id == currentLocationId
                        val locPalette = getSectorPalette(loc.id)

                        GlassBevelPanel(
                            accentColor = if (isCurrent) Color(0xFF69F0AE) else locPalette.primary,
                            glassTop = locPalette.glassTop,
                            glassBottom = locPalette.glassBottom,
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(158.dp)
                            ) {
                                if (cardRes != 0) {
                                    Image(
                                        painter = painterResource(id = cardRes),
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(
                                                    Color.Transparent,
                                                    Color(0xFF040914).copy(alpha = 0.88f)
                                                )
                                            )
                                        )
                                )

                                // Бейдж статуса в правом верхнем углу
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(10.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            when {
                                                loc.isLocked -> Color(0xFF263238).copy(alpha = 0.92f)
                                                isCurrent -> Color(0xFF00C853).copy(alpha = 0.92f)
                                                else -> locPalette.primary.copy(alpha = 0.92f)
                                            }
                                        )
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = when {
                                            loc.isLocked -> "🔒 СКОРО"
                                            isCurrent -> "✓ ВЫ СЕЙЧАС ЗДЕСЬ"
                                            else -> "🚀 ДОСТУПЕН"
                                        },
                                        color = if (loc.isLocked) Color.White else Color(0xFF040A14),
                                        fontWeight = FontWeight.Black,
                                        fontSize = 10.sp
                                    )
                                }

                                // Название и явная кнопка перелёта внизу карточки
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .fillMaxWidth()
                                        .padding(12.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = loc.name,
                                            color = Color.White,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 16.sp
                                        )
                                        Text(
                                            text = loc.subtitle,
                                            color = Color.White.copy(alpha = 0.82f),
                                            fontSize = 11.sp
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(10.dp))

                                    JuicyGameButton(
                                        text = when {
                                            loc.isLocked -> "СКОРО"
                                            isCurrent -> "АКТИВЕН"
                                            else -> "🚀 ПЕРЕЛЕТЕТЬ"
                                        },
                                        enabled = !loc.isLocked && !isCurrent,
                                        onClick = { onSelectSector(loc) },
                                        topColor = locPalette.primary,
                                        bottomColor = Color(0xFF00838F),
                                        lipColor = Color(0xFF004D40),
                                        textColor = Color(0xFF040A14),
                                        height = 40.dp,
                                        modifier = Modifier.width(136.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Интерьеры текущего сектора
                    item {
                        Text(
                            text = "🎨 ИНТЕРЬЕРЫ ЛОМБАРДА (${activeLoc.name.uppercase()})",
                            color = palette.gold,
                            fontWeight = FontWeight.Black,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }

                    item {
                        val allSectorBgs = buildList {
                            activeLoc.regularBgs.forEachIndexed { idx, bg ->
                                val reqLvl = GameCatalog.getRequiredLevelForRegularBg(activeLoc, idx)
                                add(Triple(bg, idx * 250, 0) to "Ур.$reqLvl")
                            }
                            activeLoc.premiumBgs.forEach { bg ->
                                add(Triple(bg, 0, 8) to "VIP / 8💎")
                            }
                            activeLoc.animBgs.forEach { bg ->
                                add(Triple(bg, 0, 12) to "✨ Живой 12💎")
                            }
                        }

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(allSectorBgs, key = { it.first.first }) { (triple, tag) ->
                                val (bgName, costCr, costGem) = triple
                                val bgRes = rememberDrawableRes(bgName)
                                val isUnlocked = unlockedBgs.contains(bgName) || (costGem > 0 && isVip)
                                val isSelected = selectedBg == bgName

                                Column(
                                    modifier = Modifier
                                        .width(146.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color(0xFF0E172A))
                                        .border(
                                            width = if (isSelected) 2.dp else 1.dp,
                                            color = if (isSelected) Color(0xFF69F0AE) else Color.White.copy(alpha = 0.2f),
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                        .clickable { onSelectBg(bgName, costCr, costGem) }
                                        .padding(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(82.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                    ) {
                                        if (bgRes != 0) {
                                            Image(
                                                painter = painterResource(id = bgRes),
                                                contentDescription = null,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = when {
                                            isSelected -> "✓ Выбран"
                                            isUnlocked -> "Установить"
                                            costCr > 0 -> "Купить $costCr 🪙"
                                            else -> tag
                                        },
                                        color = if (isSelected) Color(0xFF69F0AE) else Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth()
                                    )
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
private fun JunkyardScavengeDialog(
    location: LocationSpec,
    palette: SectorPalette,
    onSuccessLoot: () -> Unit,
    onCaughtByGuard: () -> Unit,
    onClose: () -> Unit
) {
    val bgRes = rememberDrawableRes(location.junkyardBg)
    val guardRes = rememberDrawableRes(location.guardDrawable)
    var searchProgress by remember { mutableFloatStateOf(0f) }
    var guardAlert by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (searchProgress < 1f) {
            delay(1700L)
            guardAlert = !guardAlert
        }
    }

    Dialog(onDismissRequest = onClose) {
        GlassBevelPanel(
            accentColor = if (guardAlert) Color(0xFFFF5252) else palette.primary,
            glassTop = palette.glassTop,
            glassBottom = palette.glassBottom,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = location.junkyardTitle.uppercase(),
                color = palette.gold,
                fontWeight = FontWeight.Black,
                fontSize = 14.sp
            )
            Spacer(modifier = Modifier.height(8.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .clip(RoundedCornerShape(14.dp))
            ) {
                if (bgRes != 0) {
                    Image(
                        painter = painterResource(id = bgRes),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                if (guardRes != 0) {
                    Image(
                        painter = painterResource(id = guardRes),
                        contentDescription = null,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(88.dp)
                            .graphicsLayer {
                                alpha = if (guardAlert) 1f else 0.45f
                            }
                    )
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (guardAlert) Color(0xFFD50000) else Color(0xFF00C853))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (guardAlert) "🚨 СТОРОЖ СМОТРИТ! ЗАМРИ!" else "✅ ПУТЬ ЧИСТ! КОПАЙ!",
                        color = Color.White,
                        fontWeight = FontWeight.Black,
                        fontSize = 10.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { searchProgress },
                color = palette.primary,
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
            )
            Spacer(modifier = Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                JuicyGameButton(
                    text = "🔍 ОБЫСКАТЬ ЗАВАЛ (${(searchProgress * 100).toInt()}%)",
                    onClick = {
                        if (guardAlert) {
                            onCaughtByGuard()
                        } else {
                            searchProgress = (searchProgress + 0.34f).coerceAtMost(1f)
                            if (searchProgress >= 1f) onSuccessLoot()
                        }
                    },
                    topColor = if (guardAlert) Color(0xFFFF5252) else Color(0xFF00E676),
                    bottomColor = if (guardAlert) Color(0xFFD50000) else Color(0xFF00A152),
                    lipColor = if (guardAlert) Color(0xFF7F0000) else Color(0xFF00602B),
                    height = 42.dp,
                    modifier = Modifier.weight(1.4f)
                )
                JuicyGameButton(
                    text = "Уйти",
                    onClick = onClose,
                    topColor = Color(0xFF455A64),
                    bottomColor = Color(0xFF263238),
                    lipColor = Color(0xFF102027),
                    height = 42.dp,
                    modifier = Modifier.weight(0.6f)
                )
            }
        }
    }
}

@Composable
private fun LaptopHubDialog(
    location: LocationSpec,
    palette: SectorPalette,
    level: Int,
    credits: Int,
    crystals: Int,
    isVip: Boolean,
    soundEnabled: Boolean,
    dailyState: DailyRewardState,
    onToggleSound: () -> Unit,
    onWatchAdForCrystals: () -> Unit,
    onBuyVip: () -> Unit,
    onClose: () -> Unit
) {
    val laptopRes = rememberDrawableRes(location.laptopDrawable)
    Dialog(onDismissRequest = onClose) {
        GlassBevelPanel(
            accentColor = palette.primary,
            glassTop = palette.glassTop,
            glassBottom = palette.glassBottom,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (laptopRes != 0) {
                    Image(painter = painterResource(id = laptopRes), contentDescription = null, modifier = Modifier.size(46.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("БОРТОВОЙ ТЕРМИНАЛ", color = palette.primary, fontWeight = FontWeight.Black, fontSize = 14.sp)
                    Text("Уровень лавки: $level • Баланс: $credits 🪙 / $crystals 💎", color = Color.White, fontSize = 11.sp)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            val remainingAds = (EconomyBalance.MAX_DAILY_CRYSTAL_ADS - dailyState.adsWatchedToday).coerceAtLeast(0)
            JuicyGameButton(
                text = "🎬 +${EconomyBalance.CRYSTALS_PER_AD} 💎 ЗА РЕКЛАМУ ($remainingAds/${EconomyBalance.MAX_DAILY_CRYSTAL_ADS})",
                enabled = remainingAds > 0,
                onClick = onWatchAdForCrystals,
                topColor = Color(0xFF00E5FF),
                bottomColor = Color(0xFF00838F),
                lipColor = Color(0xFF004D40),
                textColor = Color(0xFF040A14),
                height = 42.dp,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(8.dp))

            JuicyGameButton(
                text = if (isVip) "👑 VIP-СТАТУС УЖЕ АКТИВЕН" else "👑 КУПИТЬ VIP (${EconomyBalance.VIP_CRYSTAL_COST} 💎)",
                enabled = !isVip && crystals >= EconomyBalance.VIP_CRYSTAL_COST,
                onClick = onBuyVip,
                topColor = Color(0xFFFFD54F),
                bottomColor = Color(0xFFFFA000),
                lipColor = Color(0xFFFF6F00),
                textColor = Color(0xFF040A14),
                height = 42.dp,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                JuicyGameButton(
                    text = if (soundEnabled) "🔊 Звук: ВКЛ" else "🔇 Звук: ВЫКЛ",
                    onClick = onToggleSound,
                    topColor = Color(0xFF37474F),
                    bottomColor = Color(0xFF263238),
                    lipColor = Color(0xFF102027),
                    height = 38.dp,
                    modifier = Modifier.weight(1f)
                )
                JuicyGameButton(
                    text = "Закрыть",
                    onClick = onClose,
                    topColor = Color(0xFF455A64),
                    bottomColor = Color(0xFF263238),
                    lipColor = Color(0xFF102027),
                    height = 38.dp,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun BankQuickDialog(
    palette: SectorPalette,
    credits: Int,
    crystals: Int,
    onExchangeGemsToCredits: () -> Unit,
    onFreeAdPack: () -> Unit,
    onClose: () -> Unit
) {
    Dialog(onDismissRequest = onClose) {
        GlassBevelPanel(
            accentColor = palette.gold,
            glassTop = palette.glassTop,
            glassBottom = palette.glassBottom,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("🏦 МЕЖГАЛАКТИЧЕСКИЙ ОБМЕННИК", color = palette.gold, fontWeight = FontWeight.Black, fontSize = 14.sp)
            Spacer(modifier = Modifier.height(4.dp))
            Text("У вас: $credits 🪙 и $crystals 💎", color = Color.White, fontSize = 12.sp)
            Spacer(modifier = Modifier.height(12.dp))

            JuicyGameButton(
                text = "💎 5 💎 → 650 🪙 КРЕДИТОВ",
                enabled = crystals >= 5,
                onClick = onExchangeGemsToCredits,
                height = 42.dp,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            JuicyGameButton(
                text = "🎁 БЕСПЛАТНЫЙ НАБОР (+300 🪙 +2 💎)",
                onClick = onFreeAdPack,
                topColor = Color(0xFFFFD54F),
                bottomColor = Color(0xFFFFA000),
                lipColor = Color(0xFFFF6F00),
                textColor = Color(0xFF040A14),
                height = 42.dp,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            JuicyGameButton(
                text = "Закрыть",
                onClick = onClose,
                topColor = Color(0xFF455A64),
                bottomColor = Color(0xFF263238),
                lipColor = Color(0xFF102027),
                height = 38.dp,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun PoliceInspectionDialog(
    location: LocationSpec,
    reason: PoliceViolationReason,
    credits: Int,
    crystals: Int,
    onPayCredits: () -> Unit,
    onPayCrystals: () -> Unit
) {
    val policeRes = rememberDrawableRes(location.policeDrawable)
    Dialog(onDismissRequest = {}) {
        GlassBevelPanel(
            accentColor = Color(0xFFFF5252),
            glassTop = Color(0xFF2C0B16).copy(alpha = 0.94f),
            glassBottom = Color(0xFF120409).copy(alpha = 0.98f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (policeRes != 0) {
                    Image(painter = painterResource(id = policeRes), contentDescription = null, modifier = Modifier.size(64.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(location.policeTitle.uppercase(), color = Color(0xFFFF8A80), fontSize = 10.sp, fontWeight = FontWeight.Black)
                    Text(reason.title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Black)
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(reason.description, color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
            Spacer(modifier = Modifier.height(12.dp))

            JuicyGameButton(
                text = "🪙 ОПЛАТИТЬ ШТРАФ (${EconomyBalance.POLICE_BRIBE_CREDITS} 🪙)",
                onClick = onPayCredits,
                topColor = Color(0xFFFF5252),
                bottomColor = Color(0xFFD50000),
                lipColor = Color(0xFF7F0000),
                height = 42.dp,
                modifier = Modifier.fillMaxWidth()
            )
            if (crystals >= EconomyBalance.POLICE_BRIBE_CRYSTALS) {
                Spacer(modifier = Modifier.height(8.dp))
                JuicyGameButton(
                    text = "💎 VIP-ПРОПУСК (${EconomyBalance.POLICE_BRIBE_CRYSTALS} 💎)",
                    onClick = onPayCrystals,
                    topColor = Color(0xFF00E5FF),
                    bottomColor = Color(0xFF00838F),
                    lipColor = Color(0xFF004D40),
                    textColor = Color(0xFF040A14),
                    height = 40.dp,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
