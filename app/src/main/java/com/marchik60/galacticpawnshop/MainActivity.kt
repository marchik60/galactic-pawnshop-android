package com.marchik60.galacticpawnshop

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.util.UUID
import kotlin.math.roundToInt
import kotlin.random.Random

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                GalacticPawnshopApp()
            }
        }
    }
}

@Composable
fun GalacticPawnshopApp() {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val prefs = remember { GamePrefsStorage(context) }
    val dailyManager = remember { DailyRewardManager(context) }
    val sound = remember { SoundFeedbackHelper() }

    DisposableEffect(Unit) {
        onDispose {
            prefs.lastExitTimestamp = System.currentTimeMillis()
            sound.release()
        }
    }

    var showSplash by remember { mutableStateOf(true) }
    var appLanguage by remember { mutableStateOf(prefs.language) }
    val strings = remember(appLanguage) { stringsFor(appLanguage) }

    // Основные ресурсы и прогресс
    var credits by remember { mutableIntStateOf(prefs.credits) }
    var crystals by remember { mutableIntStateOf(prefs.crystals) }
    var level by remember { mutableIntStateOf(prefs.level) }
    var exp by remember { mutableIntStateOf(prefs.exp) }
    var energy by remember { mutableIntStateOf(prefs.energy) }
    var maxEnergy by remember { mutableIntStateOf(prefs.maxEnergy) }
    var isVip by remember { mutableStateOf(prefs.isVip) }
    var currentLocationId by remember { mutableStateOf(prefs.currentLocationId) }
    var selectedBg by remember { mutableStateOf(prefs.selectedBg) }
    var animatedBgEnabled by remember { mutableStateOf(prefs.animatedBgEnabled) }
    var soundEnabled by remember { mutableStateOf(prefs.soundEnabled) }
    var dailyState by remember { mutableStateOf(dailyManager.getState()) }

    val currentLocation = remember(currentLocationId) {
        GameCatalog.locations.firstOrNull { it.id == currentLocationId } ?: GameCatalog.locations.first()
    }
    val palette = remember(currentLocationId) { getSectorPalette(currentLocationId) }

    val ownedTools = remember {
        mutableStateMapOf<String, OwnedToolState>().apply {
            val unlocked = prefs.getUnlockedSet("owned_tools_set")
            val savedDur = prefs.loadToolDurabilities()
            unlocked.forEach { id ->
                val spec = GameCatalog.allTools.firstOrNull { it.id == id }
                if (spec != null) {
                    val dur = if (spec.isInfinite) Int.MAX_VALUE else (savedDur[id] ?: spec.maxDurability)
                    put(id, OwnedToolState(spec, dur))
                }
            }
        }
    }
    val discoveredArtifacts = remember {
        mutableStateListOf<String>().apply { addAll(prefs.getUnlockedSet("discovered_artifacts")) }
    }
    val warehouse = remember {
        mutableStateListOf<RepairItemInstance>().apply { addAll(prefs.loadWarehouse()) }
    }
    val listings = remember {
        mutableStateListOf<ShopListing>().apply { addAll(prefs.loadListings()) }
    }
    val visitors = remember { mutableStateListOf<HallVisitor>() }
    var stats by remember { mutableStateOf(prefs.loadStats()) }

    var activeTab by remember { mutableStateOf(MainTab.SHOP) }
    var selectedWorkbenchUid by remember { mutableStateOf<String?>(null) }
    var selectedToolCategory by remember { mutableStateOf(DamageType.DUST) }

    var showLaptopHub by remember { mutableStateOf(false) }
    var showLocationsDialog by remember { mutableStateOf(false) }
    var showJunkyardDialog by remember { mutableStateOf(false) }
    var showConfirmReset by remember { mutableStateOf(false) }
    var transitionTargetLoc by remember { mutableStateOf<LocationSpec?>(null) }
    var policeReason by remember { mutableStateOf<PoliceViolationReason?>(null) }
    var deadlineExpiredItem by remember { mutableStateOf<RepairItemInstance?>(null) }
    var offlineOffer by remember { mutableStateOf<Pair<Long, Int>?>(null) }
    var juiceBurst by remember { mutableStateOf<VisualJuiceBurst?>(null) }

    var toastBanner by remember { mutableStateOf<FloatingRewardEvent?>(null) }

    fun notifyBanner(text: String, color: Color = Color(0xFF00E5FF)) {
        toastBanner = FloatingRewardEvent(System.nanoTime(), text, color)
    }

    fun triggerParticles(isGold: Boolean = true, isAlert: Boolean = false, accent: Color = Color(0xFFFFD54F)) {
        juiceBurst = VisualJuiceBurst(System.nanoTime(), isGold = isGold, isAlert = isAlert, accentColor = accent)
    }

    fun persistAll() {
        prefs.language = appLanguage
        prefs.credits = credits
        prefs.crystals = crystals
        prefs.level = level
        prefs.exp = exp
        prefs.energy = energy
        prefs.maxEnergy = maxEnergy
        prefs.isVip = isVip
        prefs.currentLocationId = currentLocationId
        prefs.selectedBg = selectedBg
        prefs.animatedBgEnabled = animatedBgEnabled
        prefs.soundEnabled = soundEnabled
        prefs.saveUnlockedSet("owned_tools_set", ownedTools.keys.toSet())
        prefs.saveUnlockedSet("discovered_artifacts", discoveredArtifacts.toSet())
        prefs.saveToolDurabilities(ownedTools)
        prefs.saveWarehouse(warehouse)
        prefs.saveListings(listings)
        prefs.saveStats(stats)
    }

    fun grantExp(amount: Int) {
        exp += amount
        var needed = EconomyBalance.expNeededForLevel(level)
        while (exp >= needed) {
            exp -= needed
            level += 1
            maxEnergy = (5 + level / 5).coerceAtMost(12)
            energy = maxEnergy
            credits += level * 80
            sound.playSuccess(soundEnabled)
            triggerParticles(isGold = true)
            notifyBanner("⭐ Новый уровень $level! Награда +${level * 80} 🪙", Color(0xFFFFD54F))
            needed = EconomyBalance.expNeededForLevel(level)
        }
        persistAll()
    }

    fun spawnVisitorIfNeeded() {
        val maxVis = EconomyBalance.getMaxVisitors(isVip)
        if (visitors.size >= maxVis) return

        val locClients = GameCatalog.allClients.filter { it.locationId == currentLocationId }
            .ifEmpty { GameCatalog.spaceClients }
        val client = locClients.random()

        if (listings.isNotEmpty() && Random.nextFloat() < 0.42f) {
            val target = listings.random()
            val tol = EconomyBalance.getBuyerAskTolerance(client.trait, isVip)
            val offer = (target.askPrice * (0.86f + Random.nextFloat() * (tol - 0.86f))).roundToInt().coerceAtLeast(30)
            visitors.add(
                HallVisitor(
                    uid = UUID.randomUUID().toString(),
                    type = VisitorType.SHOP_BUYER,
                    client = client,
                    targetListingUid = target.uid,
                    targetItemName = target.customTitle,
                    buyerOfferPrice = offer
                )
            )
            notifyBanner("🛍️ В зал зашёл покупатель: ${client.name}", Color(0xFF69F0AE))
        } else {
            val locArts = GameCatalog.allArtifacts.filter { it.locationId == currentLocationId && !it.junkyardOnly }
                .ifEmpty { GameCatalog.spaceArtifacts.filter { !it.junkyardOnly } }
            val art = locArts.random()
            if (art.id !in discoveredArtifacts) discoveredArtifacts.add(art.id)

            val item = RepairItemInstance(
                uid = UUID.randomUUID().toString(),
                artifact = art,
                conditionPercent = Random.nextInt(18, 46),
                activeDamage = art.primaryDamage,
                secondaryPending = art.secondaryDamage,
                source = "Заказ клиента",
                clientName = client.name,
                clientDrawable = client.drawableName,
                deadlineRemainingSec = 600
            )
            val est = EconomyBalance.estimateArtifactValue(item)
            visitors.add(
                HallVisitor(
                    uid = UUID.randomUUID().toString(),
                    type = VisitorType.REPAIR_ORDER,
                    client = client,
                    repairItem = item,
                    minBudget = (est * 0.45f).roundToInt().coerceAtLeast(45),
                    maxBudget = (est * 0.90f).roundToInt().coerceAtLeast(90)
                )
            )
            notifyBanner("🧳 Новый клиент в зале: ${client.name} (${art.name})", Color(0xFF00E5FF))
        }
    }

    LaunchedEffect(Unit) {
        val lastExit = prefs.lastExitTimestamp
        if (lastExit > 0L) {
            val diffSec = ((System.currentTimeMillis() - lastExit) / 1000L).coerceIn(0L, EconomyBalance.MAX_OFFLINE_SECONDS)
            if (diffSec >= 180L) {
                val baseIncome = ((diffSec / 60L) * (12 + level * 4 + listings.size * 6)).toInt()
                if (baseIncome > 0) offlineOffer = diffSec to baseIncome
            }
        }
        repeat(2) { spawnVisitorIfNeeded() }
    }

    LaunchedEffect(toastBanner?.id) {
        if (toastBanner != null) {
            delay(3200L)
            toastBanner = null
        }
    }

    LaunchedEffect(showSplash, currentLocationId, deadlineExpiredItem, policeReason) {
        if (showSplash) return@LaunchedEffect
        var tick = 0
        while (true) {
            delay(1000L)
            tick += 1
            stats = stats.copy(secondsPlayed = stats.secondsPlayed + 1L)

            if (deadlineExpiredItem == null && policeReason == null) {
                for (i in warehouse.indices) {
                    val item = warehouse[i]
                    if (item.source == "Заказ клиента" && !item.isCompleted && item.deadlineRemainingSec > 0) {
                        val nextSec = item.deadlineRemainingSec - 1
                        warehouse[i] = item.copy(deadlineRemainingSec = nextSec)
                        if (nextSec == 60) {
                            notifyBanner("⏰ Осталась 1 минута на заказ «${item.artifact.name}»!", Color(0xFFFFB300))
                        }
                        if (nextSec <= 0) {
                            deadlineExpiredItem = warehouse[i]
                            sound.playAlarm(soundEnabled)
                            triggerParticles(isGold = false, isAlert = true)
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            break
                        }
                    }
                }
            }

            if (tick % 14 == 0) {
                spawnVisitorIfNeeded()
            }

            if (tick % 45 == 0 && energy < maxEnergy) {
                energy += 1
                persistAll()
            }

            if (tick % 28 == 0 && listings.isNotEmpty() && Random.nextFloat() < 0.45f) {
                val sold = listings.removeAt(0)
                credits += sold.askPrice
                stats = stats.copy(
                    successfulDeals = stats.successfulDeals + 1,
                    totalEarned = stats.totalEarned + sold.askPrice,
                    bestProfit = maxOf(stats.bestProfit, sold.askPrice)
                )
                sound.playCoin(soundEnabled)
                triggerParticles(isGold = true)
                notifyBanner("💰 С витрины купили «${sold.customTitle}» за +${sold.askPrice} 🪙!", Color(0xFF69F0AE))
                grantExp(18)
            }
        }
    }

    CompositionLocalProvider(LocalGameStrings provides strings) {
        if (showSplash) {
            SplashIntroScreen(
                language = appLanguage,
                onChangeLanguage = {
                    appLanguage = it
                    prefs.language = it
                },
                onFinished = { showSplash = false }
            )
            return@CompositionLocalProvider
        }

        Box(modifier = Modifier.fillMaxSize()) {
            AnimatedSectorBackground(
                bgName = selectedBg,
                locationId = currentLocationId,
                isAnimatedBg = animatedBgEnabled
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .systemBarsPadding()
            ) {
                TopHudBar(
                    location = currentLocation,
                    credits = credits,
                    crystals = crystals,
                    level = level,
                    exp = exp,
                    energy = energy,
                    maxEnergy = maxEnergy,
                    isVip = isVip,
                    palette = palette,
                    onRefillEnergy = {
                        if (energy < maxEnergy && credits >= EconomyBalance.ENERGY_COST_PER_CR) {
                            credits -= EconomyBalance.ENERGY_COST_PER_CR
                            energy += 1
                            sound.playCoin(soundEnabled)
                            notifyBanner("⚡ +1 энергия за ${EconomyBalance.ENERGY_COST_PER_CR} 🪙", Color(0xFFFFD54F))
                            persistAll()
                        } else if (energy < maxEnergy) {
                            notifyBanner("Недостаточно кредитов для энергии!", Color(0xFFFF5252))
                        }
                    },
                    onOpenLaptop = { showLaptopHub = true },
                    onOpenLocations = { showLocationsDialog = true }
                )

                AnimatedVisibility(
                    visible = toastBanner != null,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    toastBanner?.let { banner ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 3.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF0A1326).copy(alpha = 0.88f))
                                .border(1.dp, banner.color, RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = banner.text,
                                color = banner.color,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    when (activeTab) {
                        MainTab.SHOP -> ShopHallScreen(
                            location = currentLocation,
                            palette = palette,
                            visitors = visitors,
                            listings = listings,
                            warehouse = warehouse,
                            isVip = isVip,
                            onAcceptRepairOrder = { vis, agreedPrice ->
                                val item = vis.repairItem ?: return@ShopHallScreen
                                val maxSlots = EconomyBalance.getMaxWarehouseSlots(isVip)
                                if (warehouse.size >= maxSlots) {
                                    notifyBanner("Склад переполнен ($maxSlots слотов)! Освободите место.", Color(0xFFFF5252))
                                    return@ShopHallScreen
                                }
                                val acceptedItem = item.copy(
                                    source = "Заказ клиента",
                                    deadlineRemainingSec = 600,
                                    agreedPayout = agreedPrice
                                )
                                warehouse.add(0, acceptedItem)
                                visitors.removeAll { it.uid == vis.uid }
                                selectedWorkbenchUid = acceptedItem.uid
                                activeTab = MainTab.WORKSHOP
                                sound.playSuccess(soundEnabled)
                                notifyBanner("🔧 Заказ принят за $agreedPrice 🪙! Срок: 10:00.", Color(0xFF00E5FF))
                                persistAll()
                            },
                            onRejectVisitor = { vis ->
                                visitors.removeAll { it.uid == vis.uid }
                                notifyBanner("${vis.client.name} покинул лавку.", Color(0xFFB0BEC5))
                            },
                            onSellToBuyer = { vis, finalPrice ->
                                val targetUid = vis.targetListingUid
                                val removed = listings.removeAll { it.uid == targetUid }
                                if (removed) {
                                    credits += finalPrice
                                    stats = stats.copy(
                                        successfulDeals = stats.successfulDeals + 1,
                                        totalEarned = stats.totalEarned + finalPrice,
                                        bestProfit = maxOf(stats.bestProfit, finalPrice)
                                    )
                                    sound.playCoin(soundEnabled)
                                    triggerParticles(isGold = true)
                                    notifyBanner("🤝 Продано за +$finalPrice 🪙!", Color(0xFF69F0AE))
                                    grantExp(24)
                                }
                                visitors.removeAll { it.uid == vis.uid }
                                persistAll()
                            },
                            onListFromWarehouse = { item, askPrice ->
                                val maxListings = EconomyBalance.getMaxShopListings(isVip)
                                if (listings.size >= maxListings) {
                                    notifyBanner("Витрина заполнена ($maxListings мест)!", Color(0xFFFF5252))
                                    return@ShopHallScreen
                                }
                                warehouse.removeAll { it.uid == item.uid }
                                listings.add(
                                    ShopListing(
                                        uid = UUID.randomUUID().toString(),
                                        item = item,
                                        customTitle = item.artifact.name,
                                        askPrice = askPrice
                                    )
                                )
                                sound.playSuccess(soundEnabled)
                                notifyBanner("✨ «${item.artifact.name}» на витрине за $askPrice 🪙", Color(0xFFFFD54F))
                                persistAll()
                            },
                            onRemoveListing = { listing ->
                                listings.removeAll { it.uid == listing.uid }
                                warehouse.add(0, listing.item)
                                notifyBanner("«${listing.customTitle}» снят с витрины.", Color(0xFFB0BEC5))
                                persistAll()
                            },
                            onOpenJunkyard = {
                                if (energy <= 0) {
                                    notifyBanner("⚡ Нет энергии для вылазки на свалку!", Color(0xFFFF5252))
                                } else {
                                    energy -= 1
                                    persistAll()
                                    showJunkyardDialog = true
                                }
                            }
                        )

                        MainTab.WORKSHOP -> WorkshopScreen(
                            location = currentLocation,
                            palette = palette,
                            warehouse = warehouse,
                            ownedTools = ownedTools,
                            selectedUid = selectedWorkbenchUid,
                            prefs = prefs,
                            onSelectItem = { selectedWorkbenchUid = it },
                            onStepCompleted = { itemUid, toolUsed, isHack ->
                                val idx = warehouse.indexOfFirst { it.uid == itemUid }
                                if (idx != -1) {
                                    val cur = warehouse[idx]
                                    if (!isHack && !toolUsed.isInfinite) {
                                        val st = ownedTools[toolUsed.id]
                                        if (st != null && st.durability > 0) {
                                            val nextDur = (st.durability - 1).coerceAtLeast(0)
                                            ownedTools[toolUsed.id] = st.copy(durability = nextDur)
                                            if (nextDur == 0) {
                                                notifyBanner("⚠️ Инструмент «${toolUsed.name}» сломался! Почините его.", Color(0xFFFFB300))
                                            }
                                        }
                                    }

                                    val nextCond = if (cur.secondaryPending != null) {
                                        (cur.conditionPercent + 38).coerceAtMost(75)
                                    } else {
                                        if (isHack || cur.usedHackJob) 82 else 100
                                    }

                                    if (cur.secondaryPending != null) {
                                        warehouse[idx] = cur.copy(
                                            conditionPercent = nextCond,
                                            activeDamage = cur.secondaryPending!!,
                                            secondaryPending = null,
                                            usedHackJob = cur.usedHackJob || isHack
                                        )
                                        sound.playSuccess(soundEnabled)
                                        notifyBanner("Этап 1/2 готов! Осталось: ${cur.secondaryPending!!.shortTabTitle}", Color(0xFF00E5FF))
                                    } else {
                                        val completed = cur.copy(
                                            conditionPercent = nextCond,
                                            usedHackJob = cur.usedHackJob || isHack,
                                            isCompleted = true
                                        )
                                        warehouse[idx] = completed
                                        sound.playSuccess(soundEnabled)
                                        triggerParticles(isGold = false, accent = Color(0xFF69F0AE))
                                        stats = stats.copy(
                                            totalRestored = stats.totalRestored + 1,
                                            idealRestorations = stats.idealRestorations + if (nextCond == 100) 1 else 0
                                        )
                                        notifyBanner(
                                            text = if (completed.source == "Заказ клиента")
                                                "✅ Готово! Нажмите «Отдать клиенту»."
                                            else
                                                "✨ Готово ($nextCond%)! Нажмите «Выставить на продажу».",
                                            color = Color(0xFF69F0AE)
                                        )
                                        grantExp(28)
                                    }
                                    persistAll()
                                }
                            },
                            onHandOverClientOrder = { itemUid, payout ->
                                val idx = warehouse.indexOfFirst { it.uid == itemUid }
                                if (idx != -1) {
                                    val completed = warehouse.removeAt(idx)
                                    credits += payout
                                    stats = stats.copy(
                                        successfulDeals = stats.successfulDeals + 1,
                                        totalEarned = stats.totalEarned + payout,
                                        bestProfit = maxOf(stats.bestProfit, payout)
                                    )
                                    sound.playCoin(soundEnabled)
                                    triggerParticles(isGold = true)
                                    notifyBanner("🤝 Заказ «${completed.artifact.name}» выдан клиенту! +$payout 🪙", Color(0xFF69F0AE))

                                    if (completed.usedHackJob && Random.nextFloat() < 0.35f) {
                                        policeReason = PoliceViolationReason.HACK_JOB_REPORT
                                        stats = stats.copy(policeVisits = stats.policeVisits + 1)
                                    }
                                    persistAll()
                                }
                            },
                            onListCompletedForSale = { itemUid, askPrice ->
                                val maxListings = EconomyBalance.getMaxShopListings(isVip)
                                if (listings.size >= maxListings) {
                                    notifyBanner("Витрина заполнена ($maxListings мест)!", Color(0xFFFF5252))
                                    return@WorkshopScreen
                                }
                                val idx = warehouse.indexOfFirst { it.uid == itemUid }
                                if (idx != -1) {
                                    val item = warehouse.removeAt(idx)
                                    listings.add(
                                        ShopListing(
                                            uid = UUID.randomUUID().toString(),
                                            item = item,
                                            customTitle = item.artifact.name,
                                            askPrice = askPrice
                                        )
                                    )
                                    sound.playSuccess(soundEnabled)
                                    triggerParticles(isGold = true)
                                    activeTab = MainTab.SHOP
                                    notifyBanner("✨ «${item.artifact.name}» выставлен на продажу за $askPrice 🪙!", Color(0xFFFFD54F))
                                    persistAll()
                                }
                            },
                            onRepairTool = { toolSpec ->
                                val fixCost = (toolSpec.costCredits * 0.22f).roundToInt().coerceAtLeast(35)
                                if (credits >= fixCost) {
                                    credits -= fixCost
                                    ownedTools[toolSpec.id] = OwnedToolState(toolSpec, toolSpec.maxDurability)
                                    sound.playCoin(soundEnabled)
                                    notifyBanner("🔧 «${toolSpec.name}» восстановлен за $fixCost 🪙!", Color(0xFF69F0AE))
                                    persistAll()
                                } else {
                                    notifyBanner("Нужно $fixCost 🪙 для починки инструмента!", Color(0xFFFF5252))
                                }
                            }
                        )

                        MainTab.TOOLS -> ToolsArsenalScreen(
                            location = currentLocation,
                            palette = palette,
                            credits = credits,
                            crystals = crystals,
                            ownedTools = ownedTools,
                            selectedCategory = selectedToolCategory,
                            onSelectCategory = { selectedToolCategory = it },
                            onBuyTool = { spec ->
                                if (credits >= spec.costCredits && crystals >= spec.costCrystals) {
                                    credits -= spec.costCredits
                                    crystals -= spec.costCrystals
                                    ownedTools[spec.id] = OwnedToolState(spec, if (spec.isInfinite) Int.MAX_VALUE else spec.maxDurability)
                                    sound.playSuccess(soundEnabled)
                                    notifyBanner("🛠️ Куплен инструмент: ${spec.name}!", Color(0xFF69F0AE))
                                    grantExp(15)
                                    persistAll()
                                } else {
                                    notifyBanner("Недостаточно средств для покупки!", Color(0xFFFF5252))
                                }
                            },
                            onRepairTool = { spec ->
                                val fixCost = (spec.costCredits * 0.22f).roundToInt().coerceAtLeast(35)
                                if (credits >= fixCost) {
                                    credits -= fixCost
                                    ownedTools[spec.id] = OwnedToolState(spec, spec.maxDurability)
                                    sound.playCoin(soundEnabled)
                                    notifyBanner("🔧 «${spec.name}» отремонтирован!", Color(0xFF69F0AE))
                                    persistAll()
                                } else {
                                    notifyBanner("Нужно $fixCost 🪙 для починки!", Color(0xFFFF5252))
                                }
                            }
                        )
                    }
                }

                BottomNavBar(
                    activeTab = activeTab,
                    palette = palette,
                    visitorsCount = visitors.size,
                    activeRepairsCount = warehouse.size,
                    brokenToolsCount = ownedTools.values.count { !it.spec.isInfinite && it.durability <= 0 },
                    onSelectTab = { activeTab = it }
                )
            }

            RewardParticleBurstOverlay(burst = juiceBurst)

            transitionTargetLoc?.let { target ->
                SectorTransitionOverlay(
                    targetLocation = target,
                    onFinished = {
                        currentLocationId = target.id
                        selectedBg = target.regularBgs.firstOrNull() ?: "bg_pawnshop_01"
                        selectedToolCategory = DamageType.DUST
                        visitors.clear()
                        repeat(2) { spawnVisitorIfNeeded() }
                        persistAll()
                        transitionTargetLoc = null
                    }
                )
            }
        }

        if (showJunkyardDialog) {
            JunkyardTimedMinigameDialog(
                location = currentLocation,
                credits = credits,
                level = level,
                prefs = prefs,
                onDismiss = { showJunkyardDialog = false },
                onLootClaimed = { art, bonusScrap ->
                    showJunkyardDialog = false
                    if (art.id !in discoveredArtifacts) discoveredArtifacts.add(art.id)
                    credits += bonusScrap
                    stats = stats.copy(scavengeCount = stats.scavengeCount + 1)

                    val maxSlots = EconomyBalance.getMaxWarehouseSlots(isVip)
                    if (warehouse.size < maxSlots) {
                        val found = RepairItemInstance(
                            uid = UUID.randomUUID().toString(),
                            artifact = art,
                            conditionPercent = Random.nextInt(15, 42),
                            activeDamage = art.primaryDamage,
                            secondaryPending = art.secondaryDamage,
                            source = "Свалка"
                        )
                        warehouse.add(0, found)
                        selectedWorkbenchUid = found.uid
                        activeTab = MainTab.WORKSHOP
                        notifyBanner("🛸 Находка «${art.name}» (+$bonusScrap 🪙) на верстаке!", Color(0xFF69F0AE))
                    } else {
                        val autoSell = (art.baseValue * 0.45f).roundToInt()
                        credits += autoSell
                        notifyBanner("Склад полон! Находка сдана скупщику за +$autoSell 🪙", Color(0xFFFFD54F))
                    }
                    sound.playSuccess(soundEnabled)
                    triggerParticles(isGold = true)
                    grantExp(25)
                    persistAll()
                },
                onGuardBribedWithCash = { cost ->
                    credits = (credits - cost).coerceAtLeast(0)
                    sound.playCoin(soundEnabled)
                    persistAll()
                },
                onWatchAdEscapeGuard = {
                    AdMediationStub.showRewardedAd(context, "junkyard_guard_escape") {
                        notifyBanner("📺 Охрана отвлечена! Вы ушли с находкой.", Color(0xFF69F0AE))
                    }
                }
            )
        }

        deadlineExpiredItem?.let { expired ->
            ClientDeadlineThreatDialog(
                item = expired,
                location = currentLocation,
                onWatchAdResolve = {
                    AdMediationStub.showRewardedAd(context, "extend_order_deadline") {
                        val idx = warehouse.indexOfFirst { it.uid == expired.uid }
                        if (idx != -1) {
                            warehouse[idx] = warehouse[idx].copy(deadlineRemainingSec = 300)
                        }
                        deadlineExpiredItem = null
                        sound.playSuccess(soundEnabled)
                        notifyBanner("📺 Клиент согласился подождать ещё 5 минут!", Color(0xFF69F0AE))
                        persistAll()
                    }
                },
                onCallPolicePenalty = {
                    warehouse.removeAll { it.uid == expired.uid }
                    deadlineExpiredItem = null
                    stats = stats.copy(policeVisits = stats.policeVisits + 1)
                    policeReason = PoliceViolationReason.BUYER_RAGE_CALL
                    persistAll()
                }
            )
        }

        policeReason?.let { reason ->
            PoliceInspectionDialog(
                reason = reason,
                location = currentLocation,
                credits = credits,
                crystals = crystals,
                onPayCredits = {
                    credits = (credits - EconomyBalance.POLICE_BRIBE_CREDITS).coerceAtLeast(0)
                    policeReason = null
                    sound.playCoin(soundEnabled)
                    notifyBanner("🚨 Инцидент с полицией улажен.", Color(0xFFFFD54F))
                    persistAll()
                },
                onPayCrystals = {
                    crystals = (crystals - EconomyBalance.POLICE_BRIBE_CRYSTALS).coerceAtLeast(0)
                    policeReason = null
                    sound.playSuccess(soundEnabled)
                    notifyBanner("💎 Предъявлен кристальный пропуск!", Color(0xFF00E5FF))
                    persistAll()
                },
                onWatchAdAmnesty = {
                    AdMediationStub.showRewardedAd(context, "police_amnesty") {
                        policeReason = null
                        sound.playSuccess(soundEnabled)
                        notifyBanner("📺 Патруль отозван по дипломатическому каналу!", Color(0xFF69F0AE))
                    }
                }
            )
        }

        if (showLaptopHub) {
            LaptopHubDialog(
                credits = credits,
                crystals = crystals,
                level = level,
                isVip = isVip,
                language = appLanguage,
                soundEnabled = soundEnabled,
                animatedBgEnabled = animatedBgEnabled,
                discoveredArtifactIds = discoveredArtifacts.toSet(),
                ownedToolsCount = ownedTools.size,
                stats = stats,
                dailyAdsWatched = dailyState.adsWatchedToday,
                onToggleLanguage = {
                    appLanguage = if (appLanguage == AppLanguage.RU) AppLanguage.EN else AppLanguage.RU
                    persistAll()
                },
                onToggleSound = {
                    soundEnabled = !soundEnabled
                    persistAll()
                },
                onToggleAnimatedBg = {
                    animatedBgEnabled = !animatedBgEnabled
                    persistAll()
                },
                onWatchAdForCrystals = {
                    AdMediationStub.showRewardedAd(context, "terminal_crystals") {
                        dailyState = dailyManager.recordAdWatched()
                        crystals += EconomyBalance.CRYSTALS_PER_AD
                        sound.playSuccess(soundEnabled)
                        notifyBanner("💎 Получено +${EconomyBalance.CRYSTALS_PER_AD} кристаллов!", Color(0xFF00E5FF))
                        persistAll()
                    }
                },
                onBuyVip = {
                    if (!isVip && crystals >= EconomyBalance.VIP_CRYSTAL_COST) {
                        crystals -= EconomyBalance.VIP_CRYSTAL_COST
                        isVip = true
                        credits += EconomyBalance.VIP_BONUS_CREDITS
                        crystals += EconomyBalance.VIP_BONUS_CRYSTALS
                        sound.playSuccess(soundEnabled)
                        notifyBanner("👑 VIP-статус активирован!", Color(0xFFFFD54F))
                        persistAll()
                    }
                },
                onOpenLocations = {
                    showLaptopHub = false
                    showLocationsDialog = true
                },
                onRequestReset = {
                    showLaptopHub = false
                    showConfirmReset = true
                },
                onDismiss = { showLaptopHub = false }
            )
        }

        if (showLocationsDialog) {
            LocationsAndBgDialog(
                currentLocationId = currentLocationId,
                selectedBg = selectedBg,
                playerLevel = level,
                onSelectLocation = { targetLoc ->
                    showLocationsDialog = false
                    transitionTargetLoc = targetLoc
                },
                onSelectBg = { bg ->
                    selectedBg = bg
                    persistAll()
                },
                onDismiss = { showLocationsDialog = false }
            )
        }

        offlineOffer?.let { (sec, baseIncome) ->
            OfflineIncomeDialog(
                elapsedSeconds = sec,
                earnedCredits = baseIncome,
                onClaim = { mult ->
                    val gain = baseIncome * mult
                    credits += gain
                    offlineOffer = null
                    sound.playCoin(soundEnabled)
                    notifyBanner("⏳ Получено +$gain 🪙 офлайн-дохода!", Color(0xFF69F0AE))
                    persistAll()
                }
            )
        }

        if (showConfirmReset) {
            ConfirmResetDialog(
                onConfirm = {
                    prefs.resetAllProgress()
                    credits = 1500
                    crystals = 15
                    level = 1
                    exp = 0
                    energy = 5
                    maxEnergy = 5
                    isVip = false
                    currentLocationId = LocationId.SPACE
                    selectedBg = "bg_pawnshop_01"
                    ownedTools.clear()
                    discoveredArtifacts.clear()
                    warehouse.clear()
                    listings.clear()
                    visitors.clear()
                    stats = GameStatistics()
                    showConfirmReset = false
                    repeat(2) { spawnVisitorIfNeeded() }
                    notifyBanner("Прогресс сброшен.", Color(0xFFFFB300))
                },
                onDismiss = { showConfirmReset = false }
            )
        }
    }
}

@Composable
private fun TopHudBar(
    location: LocationSpec,
    credits: Int,
    crystals: Int,
    level: Int,
    exp: Int,
    energy: Int,
    maxEnergy: Int,
    isVip: Boolean,
    palette: SectorPalette,
    onRefillEnergy: () -> Unit,
    onOpenLaptop: () -> Unit,
    onOpenLocations: () -> Unit
) {
    val laptopRes = rememberDrawableRes(location.laptopDrawable)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF070E1D).copy(alpha = 0.80f))
            .border(1.dp, palette.primary.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
            .padding(horizontal = 10.dp, vertical = 7.dp)
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .clickable { onOpenLocations() }
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = location.name,
                    color = Color.White,
                    fontWeight = FontWeight.Black,
                    fontSize = 12.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (isVip) {
                    Text("👑", fontSize = 11.sp)
                }
            }
            Text(
                text = "Ур. $level ($exp/${EconomyBalance.expNeededForLevel(level)})",
                color = palette.primary,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Column(horizontalAlignment = Alignment.End) {
            AnimatedCounterText(targetValue = credits, color = Color(0xFFFFD54F), fontSize = 12.sp, suffix = " 🪙")
            AnimatedCounterText(targetValue = crystals, color = Color(0xFF00E5FF), fontSize = 11.sp, fontWeight = FontWeight.Bold, suffix = " 💎")
        }

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF132240))
                .border(1.dp, Color(0xFFFFD54F).copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                .clickable { onRefillEnergy() }
                .padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            Text("⚡$energy/$maxEnergy", color = Color(0xFFFFD54F), fontWeight = FontWeight.Black, fontSize = 11.sp)
        }

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(palette.primary.copy(alpha = 0.2f))
                .border(1.dp, palette.primary, RoundedCornerShape(10.dp))
                .clickable { onOpenLaptop() }
        ) {
            if (laptopRes != 0) {
                Image(painter = painterResource(laptopRes), contentDescription = "Терминал", modifier = Modifier.size(24.dp))
            } else {
                Text("💻", fontSize = 18.sp)
            }
        }
    }
}

@Composable
private fun ShopHallScreen(
    location: LocationSpec,
    palette: SectorPalette,
    visitors: List<HallVisitor>,
    listings: List<ShopListing>,
    warehouse: List<RepairItemInstance>,
    isVip: Boolean,
    onAcceptRepairOrder: (HallVisitor, Int) -> Unit,
    onRejectVisitor: (HallVisitor) -> Unit,
    onSellToBuyer: (HallVisitor, Int) -> Unit,
    onListFromWarehouse: (RepairItemInstance, Int) -> Unit,
    onRemoveListing: (ShopListing) -> Unit,
    onOpenJunkyard: () -> Unit
) {
    val strings = LocalGameStrings.current
    var selectedVisitorIdx by remember(visitors.size) { mutableIntStateOf(0) }
    val activeVisitor = visitors.getOrNull(selectedVisitorIdx.coerceIn(0, (visitors.size - 1).coerceAtLeast(0)))
    val readyToList = warehouse.filter { it.isCompleted && it.source != "Заказ клиента" }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        // 1. Компактная верхняя полоса: кнопка свалки + мини-индикатор голо-витрины
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Tactile3DButton(
                text = strings.scavengeBtn,
                icon = "🛸",
                topColor = Color(0xFFFFB300),
                bottomColor = Color(0xFFFF6F00),
                rimColor = Color(0xFF8D3B00),
                height = 38.dp,
                fontSize = 11.sp,
                modifier = Modifier.weight(1f),
                onClick = onOpenJunkyard
            )

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF081122).copy(alpha = 0.78f))
                    .border(1.dp, palette.gold.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "✨ ${listings.size}/${EconomyBalance.getMaxShopListings(isVip)}",
                    color = palette.gold,
                    fontWeight = FontWeight.Black,
                    fontSize = 11.5.sp
                )
            }
        }

        // Компактная лента голо-витрины (не перекрывает центр фона!)
        if (listings.isNotEmpty() || readyToList.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                readyToList.forEach { readyItem ->
                    val price = (EconomyBalance.estimateArtifactValue(readyItem) * 1.25f).roundToInt()
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF0B221C).copy(alpha = 0.88f))
                            .border(1.5.dp, Color(0xFF69F0AE), RoundedCornerShape(14.dp))
                            .clickable { onListFromWarehouse(readyItem, price) }
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("✨ ${readyItem.artifact.name}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 10.5.sp)
                            Text("Выставить: $price 🪙", color = Color(0xFF69F0AE), fontWeight = FontWeight.Black, fontSize = 10.sp)
                        }
                    }
                }
                listings.forEach { listing ->
                    HoloShowcaseCapsule(
                        listing = listing,
                        onRemove = { onRemoveListing(listing) }
                    )
                }
            }
        }

        // 2. МАКСИМАЛЬНО ОТКРЫТАЯ ЗОНА ФОНА (Интерьер лавки полностью виден!)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (visitors.size > 1) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(top = 6.dp)
                ) {
                    visitors.forEachIndexed { idx, vis ->
                        val active = idx == selectedVisitorIdx
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (active) palette.primary else Color(0xFF070E1D).copy(alpha = 0.72f))
                                .border(1.dp, palette.primary, RoundedCornerShape(50))
                                .clickable { selectedVisitorIdx = idx }
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "${idx + 1}. ${vis.client.name.substringBefore(" ")}",
                                color = if (active) Color.Black else Color.White,
                                fontWeight = FontWeight.Black,
                                fontSize = 10.sp
                            )
                        }
                    }
                }
            }

            if (activeVisitor != null) {
                val clientRes = rememberDrawableRes(activeVisitor.client.drawableName)
                val artName = activeVisitor.repairItem?.artifact?.drawableName
                    ?: listings.firstOrNull { it.uid == activeVisitor.targetListingUid }?.item?.artifact?.drawableName
                    ?: ""
                val artRes = rememberDrawableRes(artName)

                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    if (clientRes != 0) {
                        Image(
                            painter = painterResource(clientRes),
                            contentDescription = activeVisitor.client.name,
                            modifier = Modifier.size(116.dp)
                        )
                    }
                    if (artRes != 0) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(84.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        listOf(palette.primary.copy(alpha = 0.32f), Color.Transparent)
                                    )
                                )
                                .border(1.2.dp, palette.primary.copy(alpha = 0.55f), CircleShape)
                                .padding(8.dp)
                        ) {
                            Image(
                                painter = painterResource(artRes),
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
            }
        }

        // 3. Компактный футуристичный док ТОРГОВ
        if (activeVisitor != null) {
            CompactHaggleDock(
                visitor = activeVisitor,
                palette = palette,
                isVip = isVip,
                onAcceptRepair = { agreedPrice -> onAcceptRepairOrder(activeVisitor, agreedPrice) },
                onSellToBuyer = { agreedPrice -> onSellToBuyer(activeVisitor, agreedPrice) },
                onReject = { onRejectVisitor(activeVisitor) }
            )
        } else {
            GlassBevelPanel(
                accentColor = palette.primary,
                glassTop = palette.glassTop,
                glassBottom = palette.glassBottom,
                contentPadding = PaddingValues(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "📡 Сканируем эфир... Ожидаем новых посетителей в секторе.",
                    color = Color(0xFFB0BEC5),
                    fontSize = 11.5.sp
                )
            }
        }
    }
}

@Composable
private fun CompactHaggleDock(
    visitor: HallVisitor,
    palette: SectorPalette,
    isVip: Boolean,
    onAcceptRepair: (Int) -> Unit,
    onSellToBuyer: (Int) -> Unit,
    onReject: () -> Unit
) {
    val strings = LocalGameStrings.current
    val isRepair = visitor.type == VisitorType.REPAIR_ORDER && visitor.repairItem != null

    val basePrice = remember(visitor.uid) {
        if (isRepair) {
            EconomyBalance.estimateArtifactValue(visitor.repairItem!!.copy(conditionPercent = 100))
        } else {
            visitor.buyerOfferPrice
        }
    }
    val minSlider = (basePrice * 0.75f).roundToInt().coerceAtLeast(30)
    val maxSlider = (basePrice * 1.45f).roundToInt().coerceAtLeast(minSlider + 40)

    var desiredPrice by remember(visitor.uid) { mutableFloatStateOf(basePrice.toFloat()) }
    var haggleAttempts by remember(visitor.uid) { mutableIntStateOf(0) }
    var haggleStatus by remember(visitor.uid) { mutableStateOf<String?>(null) }

    val ratio = (desiredPrice / basePrice.coerceAtLeast(1)).coerceIn(0.7f, 1.5f)
    val tolerance = EconomyBalance.getBuyerAskTolerance(visitor.client.trait, isVip)
    val successChance = ((1.08f - (ratio - 1f) / (tolerance - 0.85f).coerceAtLeast(0.2f)) * 100f)
        .roundToInt()
        .coerceIn(15, 98)

    GlassBevelPanel(
        accentColor = palette.primary,
        glassTop = palette.glassTop,
        glassBottom = palette.glassBottom,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .shimmerBorderCard(borderColor = palette.primary, cornerRadius = 18.dp, borderWidth = 1.4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${visitor.client.name} • ${visitor.client.trait}",
                    color = Color.White,
                    fontWeight = FontWeight.Black,
                    fontSize = 13.sp
                )
                Text(
                    text = if (isRepair) {
                        "🔧 Ремонт: «${visitor.repairItem!!.artifact.name}» (${visitor.repairItem.activeDamage.shortTabTitle})"
                    } else {
                        "🛍️ Покупка: «${visitor.targetItemName}»"
                    },
                    color = palette.primary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF071122))
                    .border(1.dp, if (successChance >= 60) Color(0xFF69F0AE) else Color(0xFFFFB300), RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "${strings.dealChance}: $successChance%",
                    color = if (successChance >= 60) Color(0xFF69F0AE) else Color(0xFFFFB300),
                    fontWeight = FontWeight.Black,
                    fontSize = 10.sp
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "⚖️ ${desiredPrice.roundToInt()} 🪙",
                color = palette.gold,
                fontWeight = FontWeight.Black,
                fontSize = 12.sp
            )
            Slider(
                value = desiredPrice,
                onValueChange = { desiredPrice = it },
                valueRange = minSlider.toFloat()..maxSlider.toFloat(),
                colors = SliderDefaults.colors(
                    thumbColor = palette.gold,
                    activeTrackColor = palette.primary
                ),
                modifier = Modifier.weight(1f).height(30.dp)
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(palette.gold.copy(alpha = 0.22f))
                    .border(1.dp, palette.gold, RoundedCornerShape(8.dp))
                    .clickable {
                        if (haggleAttempts >= 2) {
                            onReject()
                            return@clickable
                        }
                        haggleAttempts += 1
                        if (Random.nextInt(100) < successChance) {
                            haggleStatus = "✅ Клиент согласен на ${desiredPrice.roundToInt()} 🪙!"
                        } else if (haggleAttempts >= 2) {
                            onReject()
                        } else {
                            desiredPrice = ((desiredPrice + basePrice) / 2f)
                            haggleStatus = "⚠️ Упрямится! Осталась 1 попытка торга."
                        }
                    }
                    .padding(horizontal = 8.dp, vertical = 5.dp)
            ) {
                Text("Торг (${2 - haggleAttempts})", color = palette.gold, fontWeight = FontWeight.Black, fontSize = 10.sp)
            }
        }

        haggleStatus?.let { msg ->
            Text(text = msg, color = Color(0xFFFFD54F), fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
        }

        Spacer(Modifier.height(4.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Tactile3DButton(
                text = if (isRepair) "${strings.acceptOrderBtn} (${desiredPrice.roundToInt()} 🪙)" else "${strings.sellNowBtn} (${desiredPrice.roundToInt()} 🪙)",
                icon = if (isRepair) "🔧" else "🤝",
                topColor = Color(0xFF00E676),
                bottomColor = Color(0xFF00A152),
                rimColor = Color(0xFF005B2E),
                height = 38.dp,
                fontSize = 11.sp,
                modifier = Modifier.weight(1f),
                onClick = {
                    val finalSum = desiredPrice.roundToInt()
                    if (isRepair) onAcceptRepair(finalSum) else onSellToBuyer(finalSum)
                }
            )
            OutlinedButton(
                onClick = onReject,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.height(42.dp)
            ) {
                Text(strings.rejectBtn, color = Color(0xFFB0BEC5), fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun WorkshopScreen(
    location: LocationSpec,
    palette: SectorPalette,
    warehouse: List<RepairItemInstance>,
    ownedTools: Map<String, OwnedToolState>,
    selectedUid: String?,
    prefs: GamePrefsStorage,
    onSelectItem: (String) -> Unit,
    onStepCompleted: (itemUid: String, toolUsed: ToolSpec, isHack: Boolean) -> Unit,
    onHandOverClientOrder: (itemUid: String, payout: Int) -> Unit,
    onListCompletedForSale: (itemUid: String, askPrice: Int) -> Unit,
    onRepairTool: (ToolSpec) -> Unit
) {
    val strings = LocalGameStrings.current
    val benchItems = warehouse
    val currentItem = benchItems.firstOrNull { it.uid == selectedUid } ?: benchItems.firstOrNull()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        if (benchItems.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                benchItems.forEach { item ->
                    val isSel = item.uid == currentItem?.uid
                    val mins = item.deadlineRemainingSec / 60
                    val secs = item.deadlineRemainingSec % 60
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSel) Color(0xFF14284B) else Color(0xFF0A1224).copy(alpha = 0.85f))
                            .border(
                                if (isSel) 2.dp else 1.dp,
                                when {
                                    item.isCompleted -> Color(0xFF69F0AE)
                                    isSel -> palette.primary
                                    else -> Color.White.copy(alpha = 0.2f)
                                },
                                RoundedCornerShape(12.dp)
                            )
                            .clickable { onSelectItem(item.uid) }
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Column {
                            Text(item.artifact.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                            when {
                                item.isCompleted -> Text("✅ Готово!", color = Color(0xFF69F0AE), fontWeight = FontWeight.Black, fontSize = 10.sp)
                                item.source == "Заказ клиента" -> Text(
                                    text = "⏱ %02d:%02d".format(mins, secs),
                                    color = if (item.deadlineRemainingSec <= 90) Color(0xFFFF5252) else Color(0xFFFFD54F),
                                    fontWeight = FontWeight.Black,
                                    fontSize = 10.5.sp
                                )
                                else -> Text("Свалка • без таймера", color = Color(0xFF80DEEA), fontSize = 10.sp)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }

        if (currentItem == null) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFF091224).copy(alpha = 0.80f))
                    .padding(20.dp)
            ) {
                Text(
                    "Верстак свободен! Возьмите заказ у посетителя в зале или найдите артефакт на свалке.",
                    color = Color(0xFFB0BEC5),
                    fontSize = 13.sp
                )
            }
            return
        }

        val matchingTools = ownedTools.values
            .filter { it.spec.locationId == location.id && it.spec.damageType == currentItem.activeDamage }
            .sortedByDescending { it.spec.level }

        val bestReadyTool = matchingTools.firstOrNull { it.spec.isInfinite || it.durability > 0 }
        val brokenTool = matchingTools.firstOrNull { !it.spec.isInfinite && it.durability <= 0 }
        val hackTool = remember(currentItem.activeDamage, location.id) {
            GameCatalog.getHackToolFor(currentItem.activeDamage, location.id)
        }

        val activeToolSpec: ToolSpec = bestReadyTool?.spec ?: hackTool
        val isHackMode = bestReadyTool == null

        val minigameSpec = remember(currentItem.uid, currentItem.activeDamage) {
            MinigameRegistry.forArtifact(currentItem.artifact, currentItem.activeDamage, prefs)
        }

        var stepProgress by remember(currentItem.uid, currentItem.activeDamage) { mutableFloatStateOf(0f) }

        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF091224).copy(alpha = 0.88f)),
            border = BorderStroke(1.5.dp, if (currentItem.isCompleted) Color(0xFF69F0AE) else palette.primary.copy(alpha = 0.65f)),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(currentItem.artifact.name, color = Color.White, fontWeight = FontWeight.Black, fontSize = 15.sp)
                        Text(
                            text = if (currentItem.isCompleted)
                                "Состояние: ${currentItem.conditionPercent}% • Реставрация завершена"
                            else
                                "Поломка: ${currentItem.activeDamage.getLocalizedDamageTitle(location.id)}",
                            color = if (currentItem.isCompleted) Color(0xFF69F0AE) else Color(0xFFFFD54F),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (currentItem.source == "Заказ клиента" && !currentItem.isCompleted) {
                        NeonCountdownBadge(
                            remainingSec = currentItem.deadlineRemainingSec,
                            label = strings.timerLabel
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                if (currentItem.isCompleted) {
                    val finalReward = if (currentItem.agreedPayout > 0) currentItem.agreedPayout
                    else EconomyBalance.estimateArtifactValue(currentItem)
                    val sellPrice = (EconomyBalance.estimateArtifactValue(currentItem) * 1.25f).roundToInt()

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF0A241E).copy(alpha = 0.90f))
                            .border(1.5.dp, Color(0xFF69F0AE), RoundedCornerShape(16.dp))
                            .padding(14.dp)
                    ) {
                        ArtifactThumbnail(drawableName = currentItem.artifact.drawableName, size = 76)
                        Text(
                            text = "✨ АРТЕФАКТ ПОЛНОСТЬЮ ВОССТАНОВЛЕН!",
                            color = Color(0xFF69F0AE),
                            fontWeight = FontWeight.Black,
                            fontSize = 13.sp
                        )

                        if (currentItem.source == "Заказ клиента") {
                            Tactile3DButton(
                                text = "${strings.handOverToClientBtn} (+$finalReward 🪙)",
                                icon = "🤝",
                                topColor = Color(0xFF00E676),
                                bottomColor = Color(0xFF00A152),
                                rimColor = Color(0xFF005B2E),
                                height = 46.dp,
                                fontSize = 12.5.sp,
                                modifier = Modifier.fillMaxWidth(),
                                onClick = { onHandOverClientOrder(currentItem.uid, finalReward) }
                            )
                        } else {
                            Tactile3DButton(
                                text = "${strings.listForSaleBtn} ($sellPrice 🪙)",
                                icon = "✨",
                                topColor = Color(0xFFFFD54F),
                                bottomColor = Color(0xFFFFA000),
                                rimColor = Color(0xFF8D5500),
                                height = 46.dp,
                                fontSize = 12.5.sp,
                                modifier = Modifier.fillMaxWidth(),
                                onClick = { onListCompletedForSale(currentItem.uid, sellPrice) }
                            )
                        }
                    }
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isHackMode) Color(0xFFFF5252).copy(alpha = 0.16f) else Color(0xFF00E5FF).copy(alpha = 0.14f))
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isHackMode) "⚠️ Кустарно: ${activeToolSpec.name}" else "🛠️ Инструмент: ${activeToolSpec.name} (x${activeToolSpec.speedMultiplier})",
                                color = if (isHackMode) Color(0xFFFF8A80) else Color(0xFF69F0AE),
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.5.sp
                            )
                            if (bestReadyTool != null && !bestReadyTool.spec.isInfinite) {
                                Text(
                                    text = "Прочность: ${bestReadyTool.durability}/${bestReadyTool.spec.maxDurability}",
                                    color = Color(0xFFB0BEC5),
                                    fontSize = 10.5.sp
                                )
                            }
                        }
                        if (brokenTool != null) {
                            Button(
                                onClick = { onRepairTool(brokenTool.spec) },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFB300)),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text("Починить", color = Color.Black, fontWeight = FontWeight.Black, fontSize = 10.5.sp)
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    LinearProgressIndicator(
                        progress = { stepProgress },
                        color = palette.primary,
                        trackColor = Color(0xFF1A2847),
                        modifier = Modifier.fillMaxWidth().height(9.dp).clip(RoundedCornerShape(5.dp))
                    )

                    Spacer(Modifier.height(10.dp))

                    ArtifactMinigameStage(
                        spec = minigameSpec,
                        speedMultiplier = activeToolSpec.speedMultiplier,
                        onProgressDelta = { delta ->
                            val next = (stepProgress + delta).coerceIn(0f, 1f)
                            stepProgress = next
                            if (next >= 1f) {
                                onStepCompleted(currentItem.uid, activeToolSpec, isHackMode)
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ToolsArsenalScreen(
    location: LocationSpec,
    palette: SectorPalette,
    credits: Int,
    crystals: Int,
    ownedTools: Map<String, OwnedToolState>,
    selectedCategory: DamageType,
    onSelectCategory: (DamageType) -> Unit,
    onBuyTool: (ToolSpec) -> Unit,
    onRepairTool: (ToolSpec) -> Unit
) {
    val allowedCategories = remember(location.id) {
        if (location.id == LocationId.WINTER) {
            DamageType.entries.filter { it in DamageType.winterAllowed }
        } else {
            DamageType.entries
        }
    }
    val safeCategory = if (selectedCategory in allowedCategories) selectedCategory else DamageType.DUST
    val toolsInCat = remember(location.id, safeCategory) {
        GameCatalog.getToolsForLocation(location.id).filter { it.damageType == safeCategory }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            allowedCategories.forEach { cat ->
                val active = cat == safeCategory
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (active) palette.primary else Color(0xFF0B1428).copy(alpha = 0.88f))
                        .border(1.dp, if (active) Color.White else palette.primary.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                        .clickable { onSelectCategory(cat) }
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = cat.shortTabTitle,
                        color = if (active) Color.Black else Color.White,
                        fontWeight = FontWeight.Black,
                        fontSize = 11.sp
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(toolsInCat, key = { it.id }) { spec ->
                val owned = ownedTools[spec.id]
                val iconRes = rememberDrawableRes(spec.drawableName)
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF0A1326).copy(alpha = 0.88f)),
                    border = BorderStroke(1.2.dp, if (owned != null) Color(0xFF69F0AE) else palette.primary.copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(12.dp)
                    ) {
                        if (iconRes != 0) {
                            Image(painter = painterResource(iconRes), contentDescription = null, modifier = Modifier.size(50.dp))
                            Spacer(Modifier.width(10.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Ур.${spec.level} • ${spec.name}", color = Color.White, fontWeight = FontWeight.Black, fontSize = 13.5.sp)
                            Text(spec.description, color = Color(0xFFB0BEC5), fontSize = 11.sp)
                            Text(
                                text = "Скорость: x${spec.speedMultiplier} • ${if (spec.isInfinite) "Вечная прочность" else "Ресурс: ${spec.maxDurability}"}",
                                color = palette.primary,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        if (owned == null) {
                            Button(
                                onClick = { onBuyTool(spec) },
                                enabled = credits >= spec.costCredits && crystals >= spec.costCrystals,
                                colors = ButtonDefaults.buttonColors(containerColor = palette.primary),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = if (spec.costCrystals > 0) "${spec.costCredits}🪙\n${spec.costCrystals}💎" else "${spec.costCredits} 🪙",
                                    color = Color.Black,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 10.5.sp
                                )
                            }
                        } else if (!spec.isInfinite && owned.durability < spec.maxDurability) {
                            val fixCost = (spec.costCredits * 0.22f).roundToInt().coerceAtLeast(35)
                            Button(
                                onClick = { onRepairTool(spec) },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFB300)),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Починить\n$fixCost 🪙", color = Color.Black, fontWeight = FontWeight.Black, fontSize = 10.sp)
                            }
                        } else {
                            Text("✅ Готов", color = Color(0xFF69F0AE), fontWeight = FontWeight.Black, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BottomNavBar(
    activeTab: MainTab,
    palette: SectorPalette,
    visitorsCount: Int,
    activeRepairsCount: Int,
    brokenToolsCount: Int,
    onSelectTab: (MainTab) -> Unit
) {
    val strings = LocalGameStrings.current
    val items = listOf(
        Triple(MainTab.SHOP, "🏪 ${strings.tabHall} ($visitorsCount)", false),
        Triple(MainTab.WORKSHOP, "🔧 ${strings.tabWorkbench} ($activeRepairsCount)", activeRepairsCount > 0),
        Triple(MainTab.TOOLS, "🛠️ ${strings.tabTools}", brokenToolsCount > 0)
    )
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFF070E1D).copy(alpha = 0.88f))
            .border(1.dp, palette.primary.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
            .padding(6.dp)
    ) {
        items.forEach { (tab, label, highlight) ->
            val selected = activeTab == tab
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (selected) palette.primary else Color.Transparent)
                    .clickable { onSelectTab(tab) }
                    .padding(vertical = 10.dp)
            ) {
                Text(
                    text = if (highlight && !selected) "$label •" else label,
                    color = if (selected) Color.Black else Color.White,
                    fontWeight = FontWeight.Black,
                    fontSize = 11.5.sp
                )
            }
        }
    }
}
