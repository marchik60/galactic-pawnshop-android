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

    // Инвентарь, склад, витрина, посетители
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

    // Навигация и модальные экраны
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

    // Ненавязчивая строка уведомлений (без всплывающих окон на приход клиентов!)
    var toastBanner by remember { mutableStateOf<FloatingRewardEvent?>(null) }

    fun notifyBanner(text: String, color: Color = Color(0xFF00E5FF)) {
        toastBanner = FloatingRewardEvent(System.nanoTime(), text, color)
    }

    fun persistAll() {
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

        // Если на витрине есть товары, с вероятностью 42% приходит покупатель на витрину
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
            // Без всплывающих окон — только тихая плашка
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
                deadlineRemainingSec = 600 // 10 минут на ремонт!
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
            // Без всплывающих окон — только тихая плашка
            notifyBanner("🧳 Новый клиент в зале: ${client.name} (${art.name})", Color(0xFF00E5FF))
        }
    }

    // Проверка офлайн-дохода и начальное заполнение зала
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

    // Автоскрытие плавающей плашки через 3.2 секунды
    LaunchedEffect(toastBanner?.id) {
        if (toastBanner != null) {
            delay(3200L)
            toastBanner = null
        }
    }

    // Ежесекундный игровой цикл:
    // 1) 10-минутный таймер на принятые заказы клиентов в мастерской
    // 2) Появление новых посетителей в зале
    // 3) Пассивная продажа с витрины
    LaunchedEffect(showSplash, currentLocationId, deadlineExpiredItem, policeReason) {
        if (showSplash) return@LaunchedEffect
        var tick = 0
        while (true) {
            delay(1000L)
            tick += 1
            stats = stats.copy(secondsPlayed = stats.secondsPlayed + 1L)

            // Обратный отсчёт 10-минутных заказов в мастерской (если не открыто окно конфликта)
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
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            break
                        }
                    }
                }
            }

            // Приход новых клиентов раз в 14 секунд (без всплывающих диалогов)
            if (tick % 14 == 0) {
                spawnVisitorIfNeeded()
            }

            // Восстановление 1 ед. энергии каждые 45 секунд
            if (tick % 45 == 0 && energy < maxEnergy) {
                energy += 1
                persistAll()
            }

            // Пассивная авто-продажа с витрины раз в 28 секунд
            if (tick % 28 == 0 && listings.isNotEmpty() && Random.nextFloat() < 0.45f) {
                val sold = listings.removeAt(0)
                credits += sold.askPrice
                stats = stats.copy(
                    successfulDeals = stats.successfulDeals + 1,
                    totalEarned = stats.totalEarned + sold.askPrice,
                    bestProfit = maxOf(stats.bestProfit, sold.askPrice)
                )
                sound.playCoin(soundEnabled)
                notifyBanner("💰 С витрины купили «${sold.customTitle}» за +${sold.askPrice} 🪙!", Color(0xFF69F0AE))
                grantExp(18)
            }
        }
    }

    if (showSplash) {
        SplashIntroScreen(onFinished = { showSplash = false })
        return
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Живой фон текущего сектора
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
            // ВЕРХНЯЯ ПАНЕЛЬ СТАТУСА И РЕСУРСОВ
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

            // НЕНАВЯЗЧИВАЯ ПЛАВАЮЩАЯ ПЛАШКА СОБЫТИЙ
            AnimatedVisibility(
                visible = toastBanner != null,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                toastBanner?.let { banner ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF0A1326).copy(alpha = 0.92f))
                            .border(1.dp, banner.color, RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 7.dp)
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

            // ОСНОВНОЙ КОНТЕНТ ВКЛАДКИ
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (activeTab) {
                    MainTab.SHOP -> ShopHallScreen(
                        location = currentLocation,
                        palette = palette,
                        visitors = visitors,
                        listings = listings,
                        warehouse = warehouse,
                        isVip = isVip,
                        energy = energy,
                        credits = credits,
                        onAcceptRepairOrder = { vis, agreedReward ->
                            val item = vis.repairItem ?: return@ShopHallScreen
                            val maxSlots = EconomyBalance.getMaxWarehouseSlots(isVip)
                            if (warehouse.size >= maxSlots) {
                                notifyBanner("Склад переполнен ($maxSlots слотов)! Освободите место.", Color(0xFFFF5252))
                                return@ShopHallScreen
                            }
                            val acceptedItem = item.copy(
                                source = "Заказ клиента",
                                deadlineRemainingSec = 600 // ровно 10 минут на выполнение
                            )
                            warehouse.add(0, acceptedItem)
                            visitors.removeAll { it.uid == vis.uid }
                            selectedWorkbenchUid = acceptedItem.uid
                            activeTab = MainTab.WORKSHOP
                            sound.playSuccess(soundEnabled)
                            notifyBanner("🔧 Заказ принят! У вас 10:00 на реставрацию.", Color(0xFF00E5FF))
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
                            notifyBanner("✨ «${item.artifact.name}» выставлен на витрину за $askPrice 🪙", Color(0xFFFFD54F))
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
                                // Расход прочности инструмента 1–2 уровня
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
                                    sound.playSuccess(soundEnabled)
                                    stats = stats.copy(
                                        totalRestored = stats.totalRestored + 1,
                                        idealRestorations = stats.idealRestorations + if (nextCond == 100) 1 else 0
                                    )

                                    if (completed.source == "Заказ клиента") {
                                        // Заказ клиента сразу сдаётся с оплатой и опытом!
                                        val payout = EconomyBalance.estimateArtifactValue(completed)
                                        warehouse.removeAt(idx)
                                        credits += payout
                                        stats = stats.copy(
                                            successfulDeals = stats.successfulDeals + 1,
                                            totalEarned = stats.totalEarned + payout,
                                            bestProfit = maxOf(stats.bestProfit, payout)
                                        )
                                        notifyBanner("✅ Заказ «${completed.artifact.name}» сдан! +$payout 🪙", Color(0xFF69F0AE))
                                        grantExp(32)

                                        // Риск жалобы на кустарный ремонт
                                        if (completed.usedHackJob && Random.nextFloat() < 0.35f) {
                                            policeReason = PoliceViolationReason.HACK_JOB_REPORT
                                            stats = stats.copy(policeVisits = stats.policeVisits + 1)
                                        }
                                    } else {
                                        // Находка со свалки остаётся на складе готовой к витрине
                                        warehouse[idx] = completed
                                        notifyBanner("✨ «${completed.artifact.name}» отреставрирован ($nextCond%)! Выставьте на витрину.", Color(0xFFFFD54F))
                                        grantExp(26)
                                    }
                                }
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

            // НИЖНЯЯ ПАНЕЛЬ НАВИГАЦИИ
            BottomNavBar(
                activeTab = activeTab,
                palette = palette,
                visitorsCount = visitors.size,
                activeRepairsCount = warehouse.count { !it.isCompleted },
                brokenToolsCount = ownedTools.values.count { !it.spec.isInfinite && it.durability <= 0 },
                onSelectTab = { activeTab = it }
            )
        }

        // КИНЕМАТОГРАФИЧЕСКАЯ ЗАСТАВКА ПЕРЕЛЁТА РАКЕТЫ МЕЖДУ ЛОКАЦИЯМИ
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

    // ДИАЛОГ ВЫЛАЗКИ НА СВАЛКУ (15 МИНИ-ИГР НА 60 СЕК + ОХРАНА)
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
                    warehouse.add(
                        0,
                        RepairItemInstance(
                            uid = UUID.randomUUID().toString(),
                            artifact = art,
                            conditionPercent = Random.nextInt(15, 42),
                            activeDamage = art.primaryDamage,
                            secondaryPending = art.secondaryDamage,
                            source = "Свалка"
                        )
                    )
                    notifyBanner("🛸 Находка «${art.name}» (+$bonusScrap 🪙) на складе!", Color(0xFF69F0AE))
                } else {
                    val autoSell = (art.baseValue * 0.45f).roundToInt()
                    credits += autoSell
                    notifyBanner("Склад полон! Находка сдана скупщику за +$autoSell 🪙", Color(0xFFFFD54F))
                }
                sound.playSuccess(soundEnabled)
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

    // ДИАЛОГ ИСТЕЧЕНИЯ 10 МИНУТ ЗАКАЗА (КЛИЕНТ ГРОЗИТ ПОЛИЦИЕЙ ИЛИ ДОГОВОР ЗА РЕКЛАМУ)
    deadlineExpiredItem?.let { expired ->
        ClientDeadlineThreatDialog(
            item = expired,
            location = currentLocation,
            onWatchAdResolve = {
                AdMediationStub.showRewardedAd(context, "extend_order_deadline") {
                    val idx = warehouse.indexOfFirst { it.uid == expired.uid }
                    if (idx != -1) {
                        warehouse[idx] = warehouse[idx].copy(deadlineRemainingSec = 300) // +5 минут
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

    // ПРОВЕРКА ПОЛИЦИИ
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

    // БОРТОВОЙ НОУТБУК-ТЕРМИНАЛ
    if (showLaptopHub) {
        LaptopHubDialog(
            credits = credits,
            crystals = crystals,
            level = level,
            isVip = isVip,
            soundEnabled = soundEnabled,
            animatedBgEnabled = animatedBgEnabled,
            discoveredArtifactIds = discoveredArtifacts.toSet(),
            ownedToolsCount = ownedTools.size,
            stats = stats,
            dailyAdsWatched = dailyState.adsWatchedToday,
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

    // ВЫБОР СЕКТОРА И ФОНОВ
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

    // ОФЛАЙН ДОХОД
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

    // СБРОС ПРОГРЕССА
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
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF070E1D).copy(alpha = 0.88f))
            .border(1.dp, palette.primary.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp)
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

        // Кредиты и кристаллы
        Column(horizontalAlignment = Alignment.End) {
            Text("$credits 🪙", color = Color(0xFFFFD54F), fontWeight = FontWeight.Black, fontSize = 12.sp)
            Text("$crystals 💎", color = Color(0xFF00E5FF), fontWeight = FontWeight.Bold, fontSize = 11.sp)
        }

        // Энергия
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

        // Ноутбук-терминал
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(palette.primary.copy(alpha = 0.2f))
                .border(1.dp, palette.primary, RoundedCornerShape(10.dp))
                .clickable { onOpenLaptop() }
        ) {
            if (laptopRes != 0) {
                Image(painter = painterResource(laptopRes), contentDescription = "Терминал", modifier = Modifier.size(26.dp))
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
    energy: Int,
    credits: Int,
    onAcceptRepairOrder: (HallVisitor, Int) -> Unit,
    onRejectVisitor: (HallVisitor) -> Unit,
    onSellToBuyer: (HallVisitor, Int) -> Unit,
    onListFromWarehouse: (RepairItemInstance, Int) -> Unit,
    onOpenJunkyard: () -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // Кнопка вылазки на свалку
        item {
            Button(
                onClick = onOpenJunkyard,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF9100)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text(
                    text = "🛸 ВЫЛАЗКА: ${location.junkyardTitle.uppercase()} (-1 ⚡)",
                    color = Color(0xFF0A0F1C),
                    fontWeight = FontWeight.Black,
                    fontSize = 12.5.sp
                )
            }
        }

        // Посетители в зале
        item {
            Text(
                text = "👥 ПОСЕТИТЕЛИ В ЗАЛЕ (${visitors.size}/${EconomyBalance.getMaxVisitors(isVip)})",
                color = Color.White,
                fontWeight = FontWeight.Black,
                fontSize = 12.5.sp
            )
        }

        if (visitors.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF091122).copy(alpha = 0.82f))
                        .padding(14.dp)
                ) {
                    Text("Ожидаем новых клиентов в секторе...", color = Color(0xFF90A4AE), fontSize = 12.sp)
                }
            }
        } else {
            items(visitors, key = { it.uid }) { vis ->
                VisitorCard(
                    visitor = vis,
                    palette = palette,
                    onAcceptRepair = { onAcceptRepairOrder(vis, vis.maxBudget) },
                    onSellToBuyer = { price -> onSellToBuyer(vis, price) },
                    onReject = { onRejectVisitor(vis) }
                )
            }
        }

        // Голо-витрина
        item {
            Spacer(Modifier.height(4.dp))
            Text(
                text = "✨ ГОЛО-ВИТРИНА (${listings.size}/${EconomyBalance.getMaxShopListings(isVip)})",
                color = Color(0xFFFFD54F),
                fontWeight = FontWeight.Black,
                fontSize = 12.5.sp
            )
        }

        if (listings.isEmpty()) {
            item {
                Text(
                    "На витрине пусто. Отреставрируйте находки со свалки и выставьте их сюда!",
                    color = Color(0xFFB0BEC5),
                    fontSize = 11.5.sp
                )
            }
        } else {
            items(listings, key = { it.uid }) { listing ->
                val artRes = rememberDrawableRes(listing.item.artifact.drawableName)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF0B1428).copy(alpha = 0.88f))
                        .border(1.dp, Color(0xFFFFD54F).copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                        .padding(10.dp)
                ) {
                    if (artRes != 0) {
                        Image(painter = painterResource(artRes), contentDescription = null, modifier = Modifier.size(44.dp))
                        Spacer(Modifier.width(10.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(listing.customTitle, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text("Состояние: ${listing.item.conditionPercent}%", color = Color(0xFF69F0AE), fontSize = 11.sp)
                    }
                    Text("${listing.askPrice} 🪙", color = Color(0xFFFFD54F), fontWeight = FontWeight.Black, fontSize = 13.5.sp)
                }
            }
        }

        // Готовые к продаже находки со склада
        val readyForShowcase = warehouse.filter { it.isCompleted }
        if (readyForShowcase.isNotEmpty()) {
            item {
                Spacer(Modifier.height(4.dp))
                Text("📦 ГОТОВО К ВЫСТАВЛЕНИЮ НА ВИТРИНУ:", color = Color(0xFF69F0AE), fontWeight = FontWeight.Black, fontSize = 12.sp)
            }
            items(readyForShowcase, key = { it.uid }) { item ->
                val suggestedPrice = (EconomyBalance.estimateArtifactValue(item) * 1.25f).roundToInt()
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF0D1B33).copy(alpha = 0.9f))
                        .border(1.dp, Color(0xFF69F0AE).copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                        .padding(10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.artifact.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text("Качество: ${item.conditionPercent}%", color = Color(0xFF69F0AE), fontSize = 11.sp)
                    }
                    Button(
                        onClick = { onListFromWarehouse(item, suggestedPrice) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E676)),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("На витрину ($suggestedPrice 🪙)", color = Color.Black, fontWeight = FontWeight.Black, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun VisitorCard(
    visitor: HallVisitor,
    palette: SectorPalette,
    onAcceptRepair: () -> Unit,
    onSellToBuyer: (Int) -> Unit,
    onReject: () -> Unit
) {
    val clientRes = rememberDrawableRes(visitor.client.drawableName)
    var hagglePrice by remember(visitor.uid) { mutableFloatStateOf(visitor.buyerOfferPrice.toFloat()) }

    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF091224).copy(alpha = 0.90f)),
        border = BorderStroke(1.2.dp, palette.primary.copy(alpha = 0.55f)),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (clientRes != 0) {
                    Image(
                        painter = painterResource(clientRes),
                        contentDescription = null,
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .border(1.5.dp, palette.primary, CircleShape)
                    )
                    Spacer(Modifier.width(10.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(visitor.client.name, color = Color.White, fontWeight = FontWeight.Black, fontSize = 14.sp)
                    Text("${visitor.client.title} • ${visitor.client.trait}", color = palette.primary, fontSize = 11.sp)
                }
            }

            Spacer(Modifier.height(8.dp))

            if (visitor.type == VisitorType.REPAIR_ORDER && visitor.repairItem != null) {
                val item = visitor.repairItem
                val est = EconomyBalance.estimateArtifactValue(item.copy(conditionPercent = 100))
                Text(
                    text = "Просит отреставрировать: «${item.artifact.name}» (срок 10:00)",
                    color = Color(0xFFE0F7FA),
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
                Text(
                    text = "Поломки: ${item.activeDamage.shortTabTitle}${item.secondaryPending?.let { " + ${it.shortTabTitle}" } ?: ""} • Оплата: ~$est 🪙",
                    color = Color(0xFFFFD54F),
                    fontSize = 11.sp
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onAcceptRepair,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E5FF)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("🔧 Взять в работу", color = Color.Black, fontWeight = FontWeight.Black, fontSize = 11.5.sp)
                    }
                    OutlinedButton(
                        onClick = onReject,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Отказать", color = Color(0xFFB0BEC5), fontSize = 11.5.sp)
                    }
                }
            } else {
                val maxHaggle = (visitor.buyerOfferPrice * 1.25f).coerceAtLeast(visitor.buyerOfferPrice + 20f)
                val minHaggle = (visitor.buyerOfferPrice * 0.85f).coerceAtLeast(20f)
                Text(
                    text = "Хочет купить с витрины: «${visitor.targetItemName}»",
                    color = Color(0xFF69F0AE),
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
                Slider(
                    value = hagglePrice,
                    onValueChange = { hagglePrice = it },
                    valueRange = minHaggle..maxHaggle
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onSellToBuyer(hagglePrice.roundToInt()) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00C853)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("🤝 Продать за ${hagglePrice.roundToInt()} 🪙", fontWeight = FontWeight.Black, fontSize = 11.5.sp)
                    }
                    OutlinedButton(onClick = onReject, shape = RoundedCornerShape(10.dp)) {
                        Text("Отказать", color = Color(0xFFB0BEC5), fontSize = 11.5.sp)
                    }
                }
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
    onRepairTool: (ToolSpec) -> Unit
) {
    val activeItems = warehouse.filter { !it.isCompleted }
    val currentItem = activeItems.firstOrNull { it.uid == selectedUid } ?: activeItems.firstOrNull()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        // Лента активных заказов на складе с 10-минутным таймером
        if (activeItems.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                activeItems.forEach { item ->
                    val isSel = item.uid == currentItem?.uid
                    val mins = item.deadlineRemainingSec / 60
                    val secs = item.deadlineRemainingSec % 60
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSel) Color(0xFF14284B) else Color(0xFF0A1224).copy(alpha = 0.85f))
                            .border(if (isSel) 2.dp else 1.dp, if (isSel) palette.primary else Color.White.copy(alpha = 0.2f), RoundedCornerShape(12.dp))
                            .clickable { onSelectItem(item.uid) }
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Column {
                            Text(item.artifact.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                            if (item.source == "Заказ клиента") {
                                Text(
                                    text = "⏱ %02d:%02d".format(mins, secs),
                                    color = if (item.deadlineRemainingSec <= 90) Color(0xFFFF5252) else Color(0xFFFFD54F),
                                    fontWeight = FontWeight.Black,
                                    fontSize = 10.5.sp
                                )
                            } else {
                                Text("Свалка • без таймера", color = Color(0xFF69F0AE), fontSize = 10.sp)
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
                    .background(Color(0xFF091224).copy(alpha = 0.84f))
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

        // Выбор лучшего доступного инструмента для текущей поломки
        val matchingTools = ownedTools.values
            .filter { it.spec.locationId == location.id && it.spec.damageType == currentItem.activeDamage }
            .sortedByDescending { it.spec.level }

        val bestReadyTool = matchingTools.firstOrNull { it.spec.isInfinite || it.durability > 0 }
        val brokenTool = matchingTools.firstOrNull { !it.spec.isInfinite && it.durability <= 0 }
        val hackTool = remember(currentItem.activeDamage, location.id) {
            GameCatalog.getHackToolFor(currentItem.activeDamage, location.id)
        }

        val activeTool = bestReadyTool ?: hackTool
        val isHackMode = bestReadyTool == null

        var stepProgress by remember(currentItem.uid, currentItem.activeDamage) { mutableFloatStateOf(0f) }

        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF091224).copy(alpha = 0.90f)),
            border = BorderStroke(1.5.dp, palette.primary.copy(alpha = 0.6f)),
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
                            text = "Поломка: ${currentItem.activeDamage.getLocalizedDamageTitle(location.id)}",
                            color = Color(0xFFFFD54F),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (currentItem.source == "Заказ клиента") {
                        val m = currentItem.deadlineRemainingSec / 60
                        val s = currentItem.deadlineRemainingSec % 60
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFFFF5252).copy(alpha = 0.2f))
                                .border(1.dp, Color(0xFFFF5252), RoundedCornerShape(10.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text("⏱ %02d:%02d".format(m, s), color = Color(0xFFFF8A80), fontWeight = FontWeight.Black, fontSize = 12.sp)
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                // Информация о выбранном инструменте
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
                            text = if (isHackMode) "⚠️ Кустарно: ${activeTool.name}" else "🛠️ Инструмент: ${activeTool.name} (x${activeTool.speedMultiplier})",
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

                // 72 уникальные мини-игры реставрации
                UniqueArtifactMinigameHost(
                    artifact = currentItem.artifact,
                    activeDamage = currentItem.activeDamage,
                    tool = activeTool,
                    prefs = prefs,
                    onProgressDelta = { delta ->
                        val next = (stepProgress + delta).coerceIn(0f, 1f)
                        stepProgress = next
                        if (next >= 1f) {
                            onStepCompleted(currentItem.uid, activeTool, isHackMode)
                        }
                    }
                )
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
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF0A1326).copy(alpha = 0.9f)),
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
    val items = listOf(
        Triple(MainTab.SHOP, "🏪 Зал ($visitorsCount)", false),
        Triple(MainTab.WORKSHOP, "🔧 Верстак ($activeRepairsCount)", activeRepairsCount > 0),
        Triple(MainTab.TOOLS, "🛠️ Инструменты", brokenToolsCount > 0)
    )
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFF070E1D).copy(alpha = 0.92f))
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
