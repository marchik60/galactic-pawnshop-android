package com.marchik60.galacticpawnshop

import android.os.Bundle
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import kotlinx.coroutines.delay
import kotlin.math.sin
import kotlin.random.Random

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableImmersiveFullscreen()
        setContent {
            val view = LocalView.current
            LaunchedEffect(Unit) {
                enableImmersiveFullscreen()
                view.setOnSystemUiVisibilityChangeListener {
                    enableImmersiveFullscreen()
                }
            }
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Color(0xFF00E5FF),
                    secondary = Color(0xFFFFD54F),
                    background = Color(0xFF060B18),
                    surface = Color(0xFF0E172E)
                )
            ) {
                GalacticPawnshopRoot()
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) enableImmersiveFullscreen()
    }

    private fun enableImmersiveFullscreen() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.hide(WindowInsetsCompat.Type.systemBars())
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_FULLSCREEN
            )
    }
}

@Composable
fun GalacticPawnshopRoot() {
    val context = LocalContext.current
    val repo = remember { GameRepository(context) }
    val dailyMgr = remember { DailyRewardManager(context) }
    val soundHelper = remember { SoundFeedbackHelper() }

    DisposableEffect(Unit) {
        onDispose { soundHelper.release() }
    }

    var gameState by remember { mutableStateOf(repo.loadOrCreate()) }
    var dailyState by remember { mutableStateOf(dailyMgr.getState()) }

    var showSplashIntro by remember { mutableStateOf(true) }
    var transitioningToLocation by remember { mutableStateOf<LocationSpec?>(null) }

    var activeTab by remember { mutableStateOf(MainTab.SHOP) }
    var showWarehouseSheet by remember { mutableStateOf(false) }
    var showJunkyardModal by remember { mutableStateOf(false) }
    var showLocationsModal by remember { mutableStateOf(false) }
    var showSettingsModal by remember { mutableStateOf(false) }
    var showVipModal by remember { mutableStateOf(false) }
    var showCrystalShopModal by remember { mutableStateOf(false) }
    var showStatsModal by remember { mutableStateOf(false) }
    var showAdInterstitialStub by remember { mutableStateOf(false) }
    var pendingInterstitialAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    var policeEncounter by remember { mutableStateOf<PoliceViolationReason?>(null) }
    var offlineReport by remember { mutableStateOf<Pair<Long, Int>?>(null) }
    var toastBanner by remember { mutableStateOf<String?>(null) }
    var floatingReward by remember { mutableStateOf<FloatingRewardEvent?>(null) }
    var juiceBurst by remember { mutableStateOf<VisualJuiceBurst?>(null) }

    var activeRepairItemId by remember { mutableStateOf<String?>(null) }
    var activeMinigameStage by remember { mutableStateOf<ArtifactMinigameStage?>(null) }
    var toolUsageTicks by remember { mutableIntStateOf(0) }
    var failedNegotiationsStreak by remember { mutableIntStateOf(0) }

    // Анимация микро-тряски экрана при тревоге полиции
    val shakeAnim = remember { Animatable(0f) }
    LaunchedEffect(policeEncounter) {
        if (policeEncounter != null) {
            juiceBurst = VisualJuiceBurst(System.nanoTime(), isGold = false, isAlert = true, accentColor = Color(0xFFFF1744))
            shakeAnim.snapTo(0f)
            shakeAnim.animateTo(1f, animationSpec = tween(550))
            shakeAnim.snapTo(0f)
        }
    }

    fun pushToast(msg: String) {
        toastBanner = msg
    }

    fun triggerFloating(
        text: String,
        color: Color = Color(0xFFFFD54F),
        withGoldBurst: Boolean = false,
        withSparkBurst: Boolean = false
    ) {
        val now = System.nanoTime()
        floatingReward = FloatingRewardEvent(now, text, color)
        if (withGoldBurst || withSparkBurst) {
            juiceBurst = VisualJuiceBurst(
                id = now,
                isGold = withGoldBurst,
                isAlert = false,
                accentColor = color
            )
        }
    }

    fun updateState(transform: (GameState) -> GameState) {
        val next = transform(gameState).copy(lastActiveEpochMs = System.currentTimeMillis())
        gameState = next
        repo.save(next)
    }

    fun grantExperience(amount: Int, current: GameState): GameState {
        var lvl = current.level
        var exp = current.exp + amount
        while (exp >= EconomyBalance.expNeededForLevel(lvl)) {
            exp -= EconomyBalance.expNeededForLevel(lvl)
            lvl += 1
        }
        return current.copy(level = lvl, exp = exp)
    }

    LaunchedEffect(toastBanner) {
        if (toastBanner != null) {
            delay(2800L)
            toastBanner = null
        }
    }

    LaunchedEffect(floatingReward?.id) {
        if (floatingReward != null) {
            delay(1500L)
            floatingReward = null
        }
    }

    // Расчёт оффлайн-дохода при входе
    LaunchedEffect(Unit) {
        val now = System.currentTimeMillis()
        val elapsedSec = ((now - gameState.lastActiveEpochMs) / 1000L).coerceAtLeast(0L)
        if (elapsedSec >= 90L && gameState.shopListings.isNotEmpty()) {
            val capSec = if (gameState.isVip) EconomyBalance.MAX_OFFLINE_SECONDS * 2 else EconomyBalance.MAX_OFFLINE_SECONDS
            val effectiveSec = elapsedSec.coerceAtMost(capSec)
            val minutes = (effectiveSec / 60L).toInt().coerceAtLeast(1)
            val baseRatePerMin = gameState.shopListings.sumOf { (it.askingPrice * 0.045f).toInt().coerceAtLeast(8) }
            val vipMult = if (gameState.isVip) 1.35f else 1.0f
            val earned = (baseRatePerMin * minutes * vipMult).toInt().coerceAtLeast(25)
            updateState { st ->
                st.copy(
                    credits = st.credits + earned,
                    totalEarned = st.totalEarned + earned
                )
            }
            offlineReport = effectiveSec to earned
        }
    }

    // Фоновый тик: авто-поток посетителей и продажи с витрины
    LaunchedEffect(gameState.currentLocationId, gameState.isVip, policeEncounter) {
        while (true) {
            delay(4500L)
            if (policeEncounter != null || showSplashIntro || transitioningToLocation != null) continue
            val loc = GameCatalog.locationById(gameState.currentLocationId)
            val maxVis = EconomyBalance.getMaxVisitors(gameState.isVip)

            updateState { st ->
                var updatedVisitors = st.visitors
                if (updatedVisitors.size < maxVis && Random.nextFloat() < 0.72f) {
                    val newVisitor = GameCatalog.spawnVisitor(
                        location = loc,
                        playerLevel = st.level,
                        ownedInventory = st.inventory,
                        isVip = st.isVip
                    )
                    updatedVisitors = updatedVisitors + newVisitor
                }

                var updatedListings = st.shopListings
                var bonusCredits = 0
                var soldDelta = 0
                var expDelta = 0
                var policeTrigger: PoliceViolationReason? = null

                if (updatedListings.isNotEmpty() && Random.nextFloat() < 0.34f) {
                    val candidate = updatedListings.random()
                    val fairEstimate = GameCatalog.estimateSellValue(candidate.item)
                    val ratio = candidate.askingPrice.toFloat() / fairEstimate.coerceAtLeast(1)
                    val saleChance = when {
                        ratio <= 1.05f -> 0.85f
                        ratio <= 1.25f -> 0.58f
                        ratio <= 1.45f -> 0.28f
                        else -> 0.08f
                    }
                    if (Random.nextFloat() < saleChance) {
                        updatedListings = updatedListings.filterNot { it.id == candidate.id }
                        bonusCredits += candidate.askingPrice
                        soldDelta += 1
                        expDelta += 18
                        if (candidate.item.isHackRepaired && Random.nextFloat() < 0.55f) {
                            policeTrigger = PoliceViolationReason.HACK_JOB_REPORT
                        }
                    }
                }

                val withExp = if (expDelta > 0) grantExperience(expDelta, st) else st
                if (bonusCredits > 0) {
                    soundHelper.playCoin(st.soundEnabled)
                    triggerFloating("+$bonusCredits Cr (Витрина)", Color(0xFF69F0AE), withGoldBurst = true)
                }
                if (policeTrigger != null && policeEncounter == null) {
                    soundHelper.playAlarm(st.soundEnabled)
                    policeEncounter = policeTrigger
                }

                withExp.copy(
                    visitors = updatedVisitors,
                    shopListings = updatedListings,
                    credits = st.credits + bonusCredits,
                    totalEarned = st.totalEarned + bonusCredits,
                    itemsSoldCount = st.itemsSoldCount + soldDelta
                )
            }
        }
    }

    val currentLocation = remember(gameState.currentLocationId) {
        GameCatalog.locationById(gameState.currentLocationId)
    }
    val maxSlots = EconomyBalance.getMaxWarehouseSlots(gameState.isVip)
    val maxListings = EconomyBalance.getMaxShopListings(gameState.isVip)
    val activeWorkshopItem = remember(gameState.inventory, activeRepairItemId) {
        gameState.inventory.firstOrNull { it.uid == activeRepairItemId }
            ?: gameState.inventory.firstOrNull { it.needsRepair }
            ?: gameState.inventory.firstOrNull()
    }

    val shakeOffsetX = if (shakeAnim.value > 0f) {
        sin(shakeAnim.value * 36f) * 14f * (1f - shakeAnim.value)
    } else 0f

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF050914))
            .graphicsLayer { translationX = shakeOffsetX }
    ) {
        val bgName = when (activeTab) {
            MainTab.SHOP -> currentLocation.shopBgName
            MainTab.WORKSHOP -> currentLocation.workshopBgName
            MainTab.TOOLS -> currentLocation.workshopBgName
        }

        AnimatedSectorBackground(
            bgName = bgName,
            locationId = currentLocation.id
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            TopHudBar(
                gameState = gameState,
                location = currentLocation,
                maxSlots = maxSlots,
                onOpenLocations = { showLocationsModal = true },
                onOpenCrystalShop = { showCrystalShopModal = true },
                onOpenVip = { showVipModal = true },
                onOpenStats = { showStatsModal = true },
                onOpenSettings = { showSettingsModal = true }
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when (activeTab) {
                    MainTab.SHOP -> {
                        ShopHallScreen(
                            gameState = gameState,
                            location = currentLocation,
                            maxSlots = maxSlots,
                            maxListings = maxListings,
                            onBuyFromVisitor = { visitor, price ->
                                val item = visitor.offeredItem ?: return@ShopHallScreen
                                if (gameState.credits < price) {
                                    pushToast("Недостаточно кредитов! Нужно $price Cr.")
                                    return@ShopHallScreen
                                }
                                if (gameState.inventory.size >= maxSlots) {
                                    pushToast("Склад переполнен ($maxSlots/$maxSlots)! Освободите место.")
                                    return@ShopHallScreen
                                }
                                soundHelper.playCoin(gameState.soundEnabled)
                                triggerFloating("-$price Cr • +1 артефакт", Color(0xFF80D8FF), withSparkBurst = true)
                                failedNegotiationsStreak = 0
                                updateState { st ->
                                    grantExperience(14, st).copy(
                                        credits = st.credits - price,
                                        inventory = st.inventory + item,
                                        visitors = st.visitors.filterNot { it.id == visitor.id }
                                    )
                                }
                                pushToast("Куплено: ${item.spec.name} за $price Cr!")
                            },
                            onSellToVisitor = { visitor, item, price ->
                                soundHelper.playCoin(gameState.soundEnabled)
                                triggerFloating("+$price Cr", Color(0xFF69F0AE), withGoldBurst = true)
                                failedNegotiationsStreak = 0
                                updateState { st ->
                                    grantExperience(22, st).copy(
                                        credits = st.credits + price,
                                        totalEarned = st.totalEarned + price,
                                        itemsSoldCount = st.itemsSoldCount + 1,
                                        inventory = st.inventory.filterNot { it.uid == item.uid },
                                        visitors = st.visitors.filterNot { it.id == visitor.id }
                                    )
                                }
                                if (item.isHackRepaired && Random.nextFloat() < 0.65f) {
                                    soundHelper.playAlarm(gameState.soundEnabled)
                                    policeEncounter = PoliceViolationReason.HACK_JOB_REPORT
                                } else {
                                    pushToast("Сделка закрыта! +$price Cr")
                                }
                            },
                            onVisitorRageQuit = { visitor ->
                                failedNegotiationsStreak += 1
                                updateState { st ->
                                    st.copy(visitors = st.visitors.filterNot { it.id == visitor.id })
                                }
                                if (failedNegotiationsStreak >= 2 || visitor.trait == "Подозрительный") {
                                    failedNegotiationsStreak = 0
                                    soundHelper.playAlarm(gameState.soundEnabled)
                                    policeEncounter = PoliceViolationReason.BUYER_RAGE_CALL
                                } else {
                                    pushToast("${visitor.name} в ярости хлопнул дверью!")
                                }
                            },
                            onDismissVisitor = { visitor ->
                                updateState { st ->
                                    st.copy(visitors = st.visitors.filterNot { it.id == visitor.id })
                                }
                            },
                            onCallNewVisitor = {
                                if (gameState.visitors.size >= EconomyBalance.getMaxVisitors(gameState.isVip)) {
                                    pushToast("Зал уже полон посетителей!")
                                    return@ShopHallScreen
                                }
                                val newVis = GameCatalog.spawnVisitor(
                                    location = currentLocation,
                                    playerLevel = gameState.level,
                                    ownedInventory = gameState.inventory,
                                    isVip = gameState.isVip
                                )
                                updateState { st -> st.copy(visitors = st.visitors + newVis) }
                                pushToast("В шлюз вошёл: ${newVis.name}")
                            },
                            onListToShowcase = { item, askPrice ->
                                if (gameState.shopListings.size >= maxListings) {
                                    pushToast("Витрина заполнена ($maxListings/$maxListings)!")
                                    return@ShopHallScreen
                                }
                                val listing = ShopListing(
                                    id = "lst_${System.nanoTime()}",
                                    item = item,
                                    askingPrice = askPrice
                                )
                                updateState { st ->
                                    st.copy(
                                        inventory = st.inventory.filterNot { it.uid == item.uid },
                                        shopListings = st.shopListings + listing
                                    )
                                }
                                triggerFloating("На витрине: $askPrice Cr", Color(0xFFFFD54F), withSparkBurst = true)
                            },
                            onRemoveListing = { listing ->
                                if (gameState.inventory.size >= maxSlots) {
                                    pushToast("На складе нет места для снятия лота!")
                                    return@ShopHallScreen
                                }
                                updateState { st ->
                                    st.copy(
                                        shopListings = st.shopListings.filterNot { it.id == listing.id },
                                        inventory = st.inventory + listing.item
                                    )
                                }
                                pushToast("Лот возвращён на склад")
                            },
                            onOpenWarehouse = { showWarehouseSheet = true },
                            onOpenJunkyard = { showJunkyardModal = true },
                            onSendToWorkshop = { item ->
                                activeRepairItemId = item.uid
                                activeTab = MainTab.WORKSHOP
                            }
                        )
                    }

                    MainTab.WORKSHOP -> {
                        WorkshopScreen(
                            gameState = gameState,
                            location = currentLocation,
                            selectedItem = activeWorkshopItem,
                            onSelectItem = { activeRepairItemId = it.uid },
                            onOpenWarehouse = { showWarehouseSheet = true },
                            onApplyToolStage = { item, toolSpec, isHackTool ->
                                val energyCost = if (isHackTool) 4 else 8
                                if (gameState.energy < energyCost) {
                                    pushToast("Не хватает энергии ($energyCost ⚡)! Пополните батарею.")
                                    return@WorkshopScreen
                                }
                                val stage = GameCatalog.resolveStageForTool(item, toolSpec, isHackTool)
                                updateState { st -> st.copy(energy = (st.energy - energyCost).coerceAtLeast(0)) }
                                toolUsageTicks += 1
                                activeMinigameStage = stage
                            },
                            onCompleteStageResult = { _, _, _, _ -> },
                            onRefillEnergyCredits = {
                                val missing = (gameState.maxEnergy - gameState.energy).coerceAtLeast(0)
                                if (missing == 0) {
                                    pushToast("Батарея уже заряжена на 100%!")
                                    return@WorkshopScreen
                                }
                                val cost = ((missing / 25f).coerceAtLeast(1f) * EconomyBalance.ENERGY_COST_PER_CR).toInt()
                                if (gameState.credits < cost) {
                                    pushToast("Нужно $cost Cr для зарядки!")
                                    return@WorkshopScreen
                                }
                                updateState { st ->
                                    st.copy(credits = st.credits - cost, energy = st.maxEnergy)
                                }
                                triggerFloating("⚡ Энергия 100%", Color(0xFF00E5FF), withSparkBurst = true)
                            },
                            onRefillEnergyAd = {
                                AdMediationStub.showRewardedAd(context, "workshop_energy") {
                                    updateState { st -> st.copy(energy = st.maxEnergy) }
                                    triggerFloating("⚡ Полный заряд за просмотр!", Color(0xFF69F0AE), withSparkBurst = true)
                                }
                            }
                        )
                    }

                    MainTab.TOOLS -> {
                        ToolsArsenalScreen(
                            gameState = gameState,
                            location = currentLocation,
                            onUpgradeTool = { category, nextTier, price ->
                                if (gameState.credits < price) {
                                    pushToast("Недостаточно кредитов ($price Cr)!")
                                    return@ToolsArsenalScreen
                                }
                                soundHelper.playSuccess(gameState.soundEnabled)
                                updateState { st ->
                                    val updatedMap = st.toolLevels.toMutableMap().apply {
                                        put(category, nextTier)
                                    }
                                    grantExperience(20, st).copy(
                                        credits = st.credits - price,
                                        toolLevels = updatedMap
                                    )
                                }
                                triggerFloating("Инструмент Ур. $nextTier!", Color(0xFFFFD54F), withSparkBurst = true)
                            }
                        )
                    }
                }

                // Всплывающий индикатор награды
                AnimatedVisibility(
                    visible = floatingReward != null,
                    enter = fadeIn() + slideInVertically { it / 2 },
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 12.dp)
                ) {
                    floatingReward?.let { ev ->
                        Box(
                            modifier = Modifier
                                .shadow(14.dp, RoundedCornerShape(50))
                                .clip(RoundedCornerShape(50))
                                .background(Color(0xFF091326).copy(alpha = 0.95f))
                                .shimmerBorderCard(ev.color, cornerRadius = 50.dp, borderWidth = 1.5.dp)
                                .padding(horizontal = 18.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = ev.text,
                                color = ev.color,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                }

                // Нижний тост-уведомление
                AnimatedVisibility(
                    visible = toastBanner != null,
                    enter = fadeIn() + slideInVertically { it },
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    toastBanner?.let { msg ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .shadow(12.dp, RoundedCornerShape(14.dp))
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFF0D1B36).copy(alpha = 0.96f))
                                .border(1.dp, Color(0xFF00E5FF).copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                                .padding(horizontal = 14.dp, vertical = 10.dp)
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
            }

            BottomNavigationDock(
                activeTab = activeTab,
                damagedCount = gameState.inventory.count { it.needsRepair },
                visitorsCount = gameState.visitors.size,
                onSelectTab = { activeTab = it }
            )
        }

        // Полноэкранный слой фонтана монет / искр / вспышек
        RewardParticleBurstOverlay(burst = juiceBurst)

        // Интерактивная мини-игра ремонта поверх мастерской
        val currentStage = activeMinigameStage
        val currentItem = activeWorkshopItem
        if (currentStage != null && currentItem != null) {
            ArtifactRepairMinigameOverlay(
                item = currentItem,
                stage = currentStage,
                location = currentLocation,
                onFinish = { success, bonus ->
                    activeMinigameStage = null
                    if (!success) {
                        pushToast("Инструмент сорвался! Попробуйте ещё раз.")
                    } else {
                        soundHelper.playSuccess(gameState.soundEnabled)
                        val isHack = currentStage.isHackMode
                        val deltaCond = if (isHack) 28 else (34 + bonus)
                        val remDamages = currentItem.damages.filterNot { it == currentStage.damageType }
                        val nextCond = (currentItem.conditionPercent + deltaCond).coerceAtMost(100)
                        val done = remDamages.isEmpty() || nextCond >= 100
                        val repairedObj = currentItem.copy(
                            conditionPercent = if (done) 100 else nextCond,
                            damages = if (done) emptyList() else remDamages,
                            isHackRepaired = currentItem.isHackRepaired || isHack,
                            repairedByLocation = currentLocation.id
                        )
                        updateState { st ->
                            val inv = st.inventory.map { if (it.uid == currentItem.uid) repairedObj else it }
                            grantExperience(if (done) 30 else 12, st).copy(
                                inventory = inv,
                                itemsRepairedCount = if (done) st.itemsRepairedCount + 1 else st.itemsRepairedCount
                            )
                        }
                        triggerFloating(
                            text = if (done) "✨ АРТЕФАКТ ВОССТАНОВЛЕН!" else "+$deltaCond% состояния",
                            color = if (isHack) Color(0xFFFF9100) else Color(0xFF69F0AE),
                            withSparkBurst = true
                        )
                        if (toolUsageTicks >= 5) {
                            toolUsageTicks = 0
                            AdMediationStub.showInterstitialIfReady(context, "workshop_cycle") {
                                showAdInterstitialStub = true
                            }
                        }
                    }
                },
                onCancel = { activeMinigameStage = null }
            )
        }

        // Модальные окна и листы
        if (showWarehouseSheet) {
            WarehouseDrawerDialog(
                gameState = gameState,
                maxSlots = maxSlots,
                onDismiss = { showWarehouseSheet = false },
                onSendToWorkshop = { item ->
                    activeRepairItemId = item.uid
                    activeTab = MainTab.WORKSHOP
                    showWarehouseSheet = false
                },
                onQuickScrap = { item ->
                    val scrapGain = (item.spec.baseValue * 0.25f).toInt().coerceAtLeast(15)
                    soundHelper.playCoin(gameState.soundEnabled)
                    updateState { st ->
                        st.copy(
                            credits = st.credits + scrapGain,
                            inventory = st.inventory.filterNot { it.uid == item.uid }
                        )
                    }
                    triggerFloating("+$scrapGain Cr (Утиль)", Color(0xFFFFB74D), withGoldBurst = true)
                }
            )
        }

        if (showJunkyardModal) {
            JunkyardScavengeDialog(
                gameState = gameState,
                location = currentLocation,
                maxSlots = maxSlots,
                onDismiss = { showJunkyardModal = false },
                onClaimLoot = { foundItem, energySpent, wasCaughtByGuard, paidBribe ->
                    if (gameState.inventory.size >= maxSlots) {
                        pushToast("Склад переполнен!")
                        return@JunkyardScavengeDialog
                    }
                    soundHelper.playSuccess(gameState.soundEnabled)
                    updateState { st ->
                        grantExperience(18, st).copy(
                            energy = (st.energy - energySpent).coerceAtLeast(0),
                            credits = if (paidBribe) (st.credits - EconomyBalance.GUARD_BRIBE_CREDITS).coerceAtLeast(0) else st.credits,
                            inventory = st.inventory + foundItem
                        )
                    }
                    triggerFloating("+1 находка: ${foundItem.spec.name}", Color(0xFF80D8FF), withSparkBurst = true)
                    if (wasCaughtByGuard && !paidBribe) {
                        showJunkyardModal = false
                        soundHelper.playAlarm(gameState.soundEnabled)
                        policeEncounter = PoliceViolationReason.CONTRABAND_SCAN
                    }
                }
            )
        }

        if (showLocationsModal) {
            LocationsMapDialog(
                gameState = gameState,
                onDismiss = { showLocationsModal = false },
                onUnlockLocation = { loc ->
                    if (gameState.credits < loc.unlockCostCredits) {
                        pushToast("Нужно ${loc.unlockCostCredits} Cr для открытия сектора!")
                        return@LocationsMapDialog
                    }
                    soundHelper.playSuccess(gameState.soundEnabled)
                    updateState { st ->
                        grantExperience(45, st).copy(
                            credits = st.credits - loc.unlockCostCredits,
                            unlockedLocations = st.unlockedLocations + loc.id
                        )
                    }
                    showLocationsModal = false
                    transitioningToLocation = loc
                },
                onTravelToLocation = { loc ->
                    showLocationsModal = false
                    if (loc.id != gameState.currentLocationId) {
                        transitioningToLocation = loc
                    }
                }
            )
        }

        if (showCrystalShopModal) {
            CrystalBankDialog(
                gameState = gameState,
                dailyState = dailyState,
                onDismiss = { showCrystalShopModal = false },
                onWatchCrystalAd = {
                    if (dailyState.adsWatchedToday >= EconomyBalance.MAX_DAILY_CRYSTAL_ADS) {
                        pushToast("Дневной лимит рекламы исчерпан!")
                        return@CrystalBankDialog
                    }
                    AdMediationStub.showRewardedAd(context, "crystal_bank") {
                        dailyState = dailyMgr.recordAdWatched()
                        soundHelper.playCoin(gameState.soundEnabled)
                        updateState { st -> st.copy(crystals = st.crystals + EconomyBalance.CRYSTALS_PER_AD) }
                        triggerFloating("+${EconomyBalance.CRYSTALS_PER_AD} 💎", Color(0xFFEA80FC), withSparkBurst = true)
                    }
                },
                onExchangeCrystalsForCredits = { crystalsCost, creditsGain ->
                    if (gameState.crystals < crystalsCost) {
                        pushToast("Недостаточно кристаллов!")
                        return@CrystalBankDialog
                    }
                    soundHelper.playCoin(gameState.soundEnabled)
                    updateState { st ->
                        st.copy(
                            crystals = st.crystals - crystalsCost,
                            credits = st.credits + creditsGain
                        )
                    }
                    triggerFloating("+$creditsGain Cr", Color(0xFFFFD54F), withGoldBurst = true)
                },
                onBuyEnergyWithCrystals = {
                    if (gameState.crystals < EconomyBalance.ENERGY_CRYSTAL_REFILL_COST) {
                        pushToast("Нужно ${EconomyBalance.ENERGY_CRYSTAL_REFILL_COST} 💎!")
                        return@CrystalBankDialog
                    }
                    updateState { st ->
                        st.copy(
                            crystals = st.crystals - EconomyBalance.ENERGY_CRYSTAL_REFILL_COST,
                            energy = st.maxEnergy
                        )
                    }
                    triggerFloating("⚡ Энергия 100%", Color(0xFF00E5FF), withSparkBurst = true)
                }
            )
        }

        if (showVipModal) {
            VipStatusDialog(
                gameState = gameState,
                onDismiss = { showVipModal = false },
                onActivateVipWithCrystals = {
                    if (gameState.isVip) return@VipStatusDialog
                    if (gameState.crystals < EconomyBalance.VIP_CRYSTAL_COST) {
                        pushToast("Нужно ${EconomyBalance.VIP_CRYSTAL_COST} 💎 для VIP-лицензии!")
                        return@VipStatusDialog
                    }
                    soundHelper.playSuccess(gameState.soundEnabled)
                    updateState { st ->
                        st.copy(
                            isVip = true,
                            crystals = st.crystals - EconomyBalance.VIP_CRYSTAL_COST + EconomyBalance.VIP_BONUS_CRYSTALS,
                            credits = st.credits + EconomyBalance.VIP_BONUS_CREDITS,
                            maxEnergy = 150,
                            energy = 150
                        )
                    }
                    triggerFloating("👑 VIP-СТАТУС АКТИВИРОВАН!", Color(0xFFFFD54F), withGoldBurst = true)
                    showVipModal = false
                }
            )
        }

        if (showStatsModal) {
            StatsAndAchievementsDialog(
                gameState = gameState,
                onDismiss = { showStatsModal = false }
            )
        }

        if (showSettingsModal) {
            SettingsDialog(
                gameState = gameState,
                onDismiss = { showSettingsModal = false },
                onToggleSound = {
                    updateState { st -> st.copy(soundEnabled = !st.soundEnabled) }
                },
                onResetProgress = {
                    val fresh = GameState()
                    gameState = fresh
                    repo.save(fresh)
                    showSettingsModal = false
                    pushToast("Прогресс сброшен к старту!")
                }
            )
        }

        policeEncounter?.let { reason ->
            PoliceRaidDialog(
                reason = reason,
                gameState = gameState,
                onPayFineCredits = {
                    val fine = EconomyBalance.POLICE_BRIBE_CREDITS
                    if (gameState.credits < fine) {
                        pushToast("Не хватает кредитов на штраф ($fine Cr)!")
                        return@PoliceRaidDialog
                    }
                    updateState { st -> st.copy(credits = st.credits - fine) }
                    policeEncounter = null
                    pushToast("Штраф оплачен. Патруль покинул сектор.")
                },
                onPayBribeCrystals = {
                    val cost = EconomyBalance.POLICE_BRIBE_CRYSTALS
                    if (gameState.crystals < cost) {
                        pushToast("Недостаточно кристаллов ($cost 💎)!")
                        return@PoliceRaidDialog
                    }
                    updateState { st -> st.copy(crystals = st.crystals - cost) }
                    policeEncounter = null
                    pushToast("Инспектор закрыл дело за $cost 💎.")
                },
                onConfiscateAndClear = {
                    updateState { st ->
                        val cleanedInv = st.inventory.filterNot { it.isHackRepaired }
                        val finalInv = if (cleanedInv.size == st.inventory.size && st.inventory.isNotEmpty()) {
                            st.inventory.drop(1)
                        } else {
                            cleanedInv
                        }
                        st.copy(
                            inventory = finalInv,
                            credits = (st.credits * 0.85f).toInt()
                        )
                    }
                    policeEncounter = null
                    pushToast("Конфискован сомнительный товар и удержан налог 15%.")
                }
            )
        }

        offlineReport?.let { (seconds, earned) ->
            OfflineEarningsDialog(
                secondsAway = seconds,
                creditsEarned = earned,
                isVip = gameState.isVip,
                onCollect = { mult ->
                    if (mult > 1) {
                        updateState { st ->
                            st.copy(
                                credits = st.credits + earned,
                                totalEarned = st.totalEarned + earned
                            )
                        }
                        triggerFloating("+$earned Cr (x2 Бонус!)", Color(0xFF69F0AE), withGoldBurst = true)
                    } else {
                        triggerFloating("+$earned Cr", Color(0xFFFFD54F), withGoldBurst = true)
                    }
                    offlineReport = null
                }
            )
        }

        if (showAdInterstitialStub) {
            InterstitialAdStubDialog(
                onClose = {
                    showAdInterstitialStub = false
                    pendingInterstitialAction?.invoke()
                    pendingInterstitialAction = null
                }
            )
        }

        // Полноэкранный перелёт на ракете между секторами
        transitioningToLocation?.let { targetLoc ->
            SectorTransitionOverlay(
                targetLocation = targetLoc,
                onAnimationComplete = {
                    updateState { st ->
                        st.copy(
                            currentLocationId = targetLoc.id,
                            visitors = emptyList()
                        )
                    }
                    transitioningToLocation = null
                    pushToast("Добро пожаловать в сектор «${targetLoc.name}»!")
                }
            )
        }

        // Полноэкранная стартовая заставка
        if (showSplashIntro) {
            SplashIntroScreen(
                onFinished = { showSplashIntro = false }
            )
        }
    }
}

@Composable
fun TopHudBar(
    gameState: GameState,
    location: LocationSpec,
    maxSlots: Int,
    onOpenLocations: () -> Unit,
    onOpenCrystalShop: () -> Unit,
    onOpenVip: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val expNeeded = EconomyBalance.expNeededForLevel(gameState.level).coerceAtLeast(1)
    val expProgress by animateFloatAsState(
        targetValue = (gameState.exp.toFloat() / expNeeded).coerceIn(0f, 1f),
        animationSpec = tween(400),
        label = "xp_bar"
    )
    val energyRatio by animateFloatAsState(
        targetValue = (gameState.energy.toFloat() / gameState.maxEnergy.coerceAtLeast(1)).coerceIn(0f, 1f),
        animationSpec = tween(350),
        label = "en_bar"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF050B1C).copy(alpha = 0.96f), Color(0xFF09142E).copy(alpha = 0.84f))
                )
            )
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            // Бейдж уровня с пружинным нажатием
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .clip(RoundedCornerShape(11.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFF1A3160), Color(0xFF0E1C3B))))
                    .border(1.dp, Color(0xFF00E5FF).copy(alpha = 0.75f), RoundedCornerShape(11.dp))
                    .springPressScale { onOpenStats() }
                    .padding(horizontal = 9.dp, vertical = 5.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "LVL ${gameState.level}",
                        color = Color(0xFF00E5FF),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Box(
                        modifier = Modifier
                            .width(40.dp)
                            .height(3.5.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF1E3563))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(expProgress)
                                .background(Brush.horizontalGradient(listOf(Color(0xFF00E5FF), Color(0xFF69F0AE))))
                        )
                    }
                }
            }

            // Кредиты с плавным перекатом чисел
            HudResourcePill(
                icon = "🪙",
                numericValue = gameState.credits,
                accent = Color(0xFFFFD54F),
                modifier = Modifier.weight(1f),
                onClick = onOpenCrystalShop
            )

            // Кристаллы с плавным перекатом чисел
            HudResourcePill(
                icon = "💎",
                numericValue = gameState.crystals,
                accent = Color(0xFFEA80FC),
                modifier = Modifier.weight(0.85f),
                onClick = onOpenCrystalShop
            )

            // VIP-кнопка с золотым шиммером
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .clip(RoundedCornerShape(11.dp))
                    .background(
                        Brush.verticalGradient(
                            if (gameState.isVip) listOf(Color(0xFF4A360A), Color(0xFF261A04))
                            else listOf(Color(0xFF1E2842), Color(0xFF111829))
                        )
                    )
                    .shimmerBorderCard(
                        borderColor = Color(0xFFFFD54F),
                        cornerRadius = 11.dp,
                        borderWidth = 1.2.dp,
                        active = gameState.isVip
                    )
                    .springPressScale { onOpenVip() }
                    .padding(horizontal = 9.dp, vertical = 6.dp)
            ) {
                Text(
                    text = if (gameState.isVip) "👑 VIP" else "👑",
                    color = Color(0xFFFFD54F),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black
                )
            }

            // Настройки
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFF1A284A), Color(0xFF0E172E))))
                    .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(11.dp))
                    .springPressScale { onOpenSettings() }
            ) {
                Text("⚙️", fontSize = 14.sp)
            }
        }

        Spacer(modifier = Modifier.height(5.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            // Кнопка карты секторов
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Brush.horizontalGradient(listOf(Color(0xFF142952), Color(0xFF0D1B38))))
                    .border(1.dp, Color(0xFF00E5FF).copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                    .springPressScale { onOpenLocations() }
                    .padding(horizontal = 9.dp, vertical = 5.dp)
            ) {
                Text("🚀", fontSize = 12.sp)
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = location.name,
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "Карта ▾",
                    color = Color(0xFF80D8FF),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            // Шкала энергии с неоновым градиентом
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF0F1D38))
                    .border(1.dp, Color(0xFF69F0AE).copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 8.dp, vertical = 5.dp)
            ) {
                Text("⚡", fontSize = 11.sp)
                Spacer(modifier = Modifier.width(4.dp))
                Box(
                    modifier = Modifier
                        .width(50.dp)
                        .height(6.5.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF1C2F54))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(energyRatio)
                            .background(Brush.horizontalGradient(listOf(Color(0xFF00E676), Color(0xFF69F0AE))))
                    )
                }
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = "${gameState.energy}/${gameState.maxEnergy}",
                    color = Color(0xFF69F0AE),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun HudResourcePill(
    icon: String,
    numericValue: Int,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = modifier
            .clip(RoundedCornerShape(11.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF152447), Color(0xFF0C162E))))
            .border(1.dp, accent.copy(alpha = 0.6f), RoundedCornerShape(11.dp))
            .springPressScale { onClick() }
            .padding(horizontal = 8.dp, vertical = 5.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(icon, fontSize = 12.sp)
            Spacer(modifier = Modifier.width(4.dp))
            AnimatedCounterText(
                targetValue = numericValue,
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Black
            )
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(16.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.28f))
        ) {
            Text("+", color = accent, fontSize = 11.sp, fontWeight = FontWeight.Black)
        }
    }
}

@Composable
fun BottomNavigationDock(
    activeTab: MainTab,
    damagedCount: Int,
    visitorsCount: Int,
    onSelectTab: (MainTab) -> Unit
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF050A17).copy(alpha = 0.97f))
            .border(1.dp, Color.White.copy(alpha = 0.1f))
            .padding(horizontal = 10.dp, vertical = 7.dp)
    ) {
        NavTabItem(
            title = "ЗАЛ СДЕЛОК",
            icon = "🏪",
            badge = if (visitorsCount > 0) "$visitorsCount" else null,
            selected = activeTab == MainTab.SHOP,
            accent = Color(0xFFFFD54F),
            modifier = Modifier.weight(1f),
            onClick = { onSelectTab(MainTab.SHOP) }
        )
        NavTabItem(
            title = "МАСТЕРСКАЯ",
            icon = "🔧",
            badge = if (damagedCount > 0) "$damagedCount" else null,
            selected = activeTab == MainTab.WORKSHOP,
            accent = Color(0xFF00E5FF),
            modifier = Modifier.weight(1f),
            onClick = { onSelectTab(MainTab.WORKSHOP) }
        )
        NavTabItem(
            title = "ИНСТРУМЕНТЫ",
            icon = "🧰",
            badge = null,
            selected = activeTab == MainTab.TOOLS,
            accent = Color(0xFF69F0AE),
            modifier = Modifier.weight(1f),
            onClick = { onSelectTab(MainTab.TOOLS) }
        )
    }
}

@Composable
private fun NavTabItem(
    title: String,
    icon: String,
    badge: String?,
    selected: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(RoundedCornerShape(13.dp))
            .background(
                Brush.verticalGradient(
                    if (selected) listOf(accent.copy(alpha = 0.28f), accent.copy(alpha = 0.12f))
                    else listOf(Color(0xFF131F3D), Color(0xFF0B1326))
                )
            )
            .shimmerBorderCard(
                borderColor = accent,
                cornerRadius = 13.dp,
                borderWidth = 1.5.dp,
                active = selected
            )
            .springPressScale { onClick() }
            .padding(vertical = 8.dp, horizontal = 6.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(icon, fontSize = 14.sp)
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = title,
                color = if (selected) accent else Color(0xFFB0BEC5),
                fontSize = 10.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1
            )
            if (badge != null) {
                Spacer(modifier = Modifier.width(4.dp))
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(accent)
                        .padding(horizontal = 5.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = badge,
                        color = Color(0xFF050A14),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }
    }
}
