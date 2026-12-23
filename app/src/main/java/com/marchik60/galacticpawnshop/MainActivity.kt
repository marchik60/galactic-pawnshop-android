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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.graphicsLayer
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
import java.util.Calendar
import kotlin.math.roundToInt
import kotlin.random.Random

private const val MAX_SHOP_LISTINGS = 10
private const val MAX_DAILY_ENERGY_ADS = 10

object AdMediationStub {
    fun isInterstitialReady(): Boolean = true
    fun onInterstitialImpression(level: Int) {
        // TODO: Подключить Yandex Mobile Ads SDK (RuStore) или AdMob Interstitial (Google Play)
    }
}

data class FloatingRewardEvent(
    val id: Long,
    val label: String,
    val color: Color
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            var showSplash by remember { mutableStateOf(true) }
            Box(modifier = Modifier.fillMaxSize()) {
                GalacticPawnshopApp()
                if (showSplash) {
                    SplashIntroScreen(onFinished = { showSplash = false })
                }
            }
        }
    }
}

@Composable
fun SplashIntroScreen(onFinished: () -> Unit) {
    val splashBgRes = rememberDrawableRes("splash_bg")
    val logoRes = rememberDrawableRes("game_logo")
    var progressTarget by remember { mutableFloatStateOf(0f) }

    val progress by animateFloatAsState(
        targetValue = progressTarget,
        animationSpec = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
        label = "splash_progress"
    )
    val logoScale by rememberInfiniteTransition(label = "logo_pulse").animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "ls"
    )

    LaunchedEffect(Unit) {
        progressTarget = 1f
        delay(2400L)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF050812))
    ) {
        if (splashBgRes != 0) {
            Image(
                painter = painterResource(id = splashBgRes),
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
                            Color(0xFF04070F).copy(alpha = 0.35f),
                            Color.Transparent,
                            Color(0xFF04070F).copy(alpha = 0.92f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (logoRes != 0) {
                Image(
                    painter = painterResource(id = logoRes),
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxWidth(0.84f)
                        .graphicsLayer {
                            scaleX = logoScale
                            scaleY = logoScale
                        },
                    contentScale = ContentScale.Fit
                )
            } else {
                Text(
                    text = "БАРАХОЛКА\nГАЛАКТИКИ",
                    color = Color(0xFFFFD54F),
                    fontWeight = FontWeight.Black,
                    fontSize = 30.sp,
                    textAlign = TextAlign.Center,
                    lineHeight = 34.sp
                )
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 32.dp, vertical = 44.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "ЗАГРУЗКА МАСТЕРСКОЙ... ${(progress * 100).roundToInt()}%",
                color = Color(0xFF80DEEA),
                fontWeight = FontWeight.ExtraBold,
                fontSize = 12.sp,
                letterSpacing = 1.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(12.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF0D172A))
                    .border(1.2.dp, Color(0xFF00E5FF).copy(alpha = 0.6f), CircleShape)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(progress)
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFF00E5FF), Color(0xFFFFD54F), Color(0xFF69F0AE))
                            )
                        )
                )
            }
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

private fun currentDayStamp(): Int {
    val cal = Calendar.getInstance()
    return cal.get(Calendar.YEAR) * 1000 + cal.get(Calendar.DAY_OF_YEAR)
}

@Composable
fun AnimatedSectorBackground(
    bgRes: Int,
    isAnimatedBg: Boolean,
    palette: SectorPalette,
    blurRadius: androidx.compose.ui.unit.Dp
) {
    if (bgRes == 0) return

    if (!isAnimatedBg) {
        Image(
            painter = painterResource(id = bgRes),
            contentDescription = null,
            modifier = Modifier
                .fillMaxSize()
                .blur(blurRadius),
            contentScale = ContentScale.Crop
        )
        return
    }

    val infiniteTransition = rememberInfiniteTransition(label = "bg_anim")
    val scale by infiniteTransition.animateFloat(
        initialValue = 1.06f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bg_scale"
    )
    val panX by infiniteTransition.animateFloat(
        initialValue = -18f,
        targetValue = 18f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 11500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bg_pan_x"
    )
    val panY by infiniteTransition.animateFloat(
        initialValue = -10f,
        targetValue = 10f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 8200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bg_pan_y"
    )
    val shimmerAlpha by infiniteTransition.animateFloat(
        initialValue = 0.08f,
        targetValue = 0.24f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bg_shimmer"
    )

    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = bgRes),
            contentDescription = null,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = panX
                    translationY = panY
                }
                .blur(blurRadius),
            contentScale = ContentScale.Crop
        )

        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.primary.copy(alpha = shimmerAlpha),
                        palette.secondary.copy(alpha = shimmerAlpha * 0.5f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.5f + panX * 4f, size.height * 0.35f + panY * 4f),
                    radius = size.maxDimension * 0.65f
                ),
                radius = size.maxDimension * 0.65f,
                center = Offset(size.width * 0.5f + panX * 4f, size.height * 0.35f + panY * 4f)
            )
        }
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
    var workbenchRevision by remember { mutableIntStateOf(0) }
    var showVipModal by remember { mutableStateOf(false) }
    var statusBanner by remember { mutableStateOf("Добро пожаловать в Барахолку Галактики!") }

    var buyerRageCount by remember { mutableIntStateOf(0) }
    var showBuyerRagePoliceModal by remember { mutableStateOf(false) }
    var showJunkyardGuardModal by remember { mutableStateOf(false) }

    var policePenalty by remember { mutableIntStateOf(0) }
    var showPoliceDialog by remember { mutableStateOf(false) }
    var visitorUidToRemoveAfterPolice by remember { mutableStateOf<String?>(null) }

    val stats = remember { mutableStateOf(GameStatistics()) }

    var adDayStamp by remember { mutableIntStateOf(currentDayStamp()) }
    var adWatchCountToday by remember { mutableIntStateOf(0) }

    var levelsSinceInterstitial by remember { mutableIntStateOf(0) }
    var showInterstitialStubModal by remember { mutableStateOf(false) }
    var interstitialTriggeredLevel by remember { mutableIntStateOf(1) }

    val floatingRewards = remember { mutableStateListOf<FloatingRewardEvent>() }
    val palette = remember(currentLocation.id) { getSectorPalette(currentLocation.id) }

    fun spawnFloatingReward(label: String, color: Color) {
        floatingRewards.add(FloatingRewardEvent(System.nanoTime(), label, color))
    }

    fun getTodayAdWatches(): Int {
        val today = currentDayStamp()
        if (adDayStamp != today) {
            adDayStamp = today
            adWatchCountToday = 0
        }
        return adWatchCountToday
    }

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

    fun watchAdForEnergy() {
        val usedToday = getTodayAdWatches()
        if (energy >= maxEnergy) {
            statusBanner = "⚡ Энергия уже полная ($energy/$maxEnergy)!"
            return
        }
        if (usedToday >= MAX_DAILY_ENERGY_ADS) {
            statusBanner = "📺 Дневной лимит рекламы за энергию исчерпан ($usedToday/$MAX_DAILY_ENERGY_ADS)."
            return
        }
        adWatchCountToday = usedToday + 1
        energy = (energy + 1).coerceAtMost(maxEnergy)
        sound.playCoin()
        spawnFloatingReward("+1 ⚡", Color(0xFFFFEE58))
        statusBanner = "📺 Реклама просмотрена: +1 ⚡ энергии ($adWatchCountToday/$MAX_DAILY_ENERGY_ADS за сегодня)"
        syncStorage()
    }

    fun grantExp(points: Int) {
        exp += points
        val need = level * 220
        if (exp >= need) {
            exp -= need
            level += 1
            levelsSinceInterstitial += 1
            spawnFloatingReward("LEVEL UP! Ур. $level", palette.gold)

            if (!isVip && levelsSinceInterstitial >= 2 && AdMediationStub.isInterstitialReady()) {
                levelsSinceInterstitial = 0
                interstitialTriggeredLevel = level
                AdMediationStub.onInterstitialImpression(level)
                showInterstitialStubModal = true
            }

            val unlockedRegularBg = currentLocation.regularBgs
                .mapIndexedNotNull { idx, bg ->
                    val reqLvl = GameCatalog.getRequiredLevelForRegularBg(currentLocation, idx)
                    if (level >= reqLvl) reqLvl to bg else null
                }
                .maxByOrNull { it.first }
                ?.second

            if (
                unlockedRegularBg != null &&
                unlockedRegularBg != currentBg &&
                !currentBg.contains("_prem_") &&
                !currentBg.contains("_anim_")
            ) {
                currentBg = unlockedRegularBg
                statusBanner = "🎉 Уровень $level! Автоматически сменён интерьер лавки."
            } else {
                statusBanner = "🎉 Новый уровень: $level! Открыты новые интерьеры и клиенты."
            }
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

    val isFullScreenMiniGame = activeScreen == "Верстак" &&
        activeVisitor?.type == VisitorType.REPAIR_ORDER &&
        activeVisitor.orderAccepted &&
        activeVisitor.repairItem?.isCompleted == false

    val isAnimatedBg = currentBg.contains("_anim_")
    val bgRes = rememberDrawableRes(currentBg)
    val isLaptopOpen = activeScreen == "Сайт"

    val advanceRepairStage: () -> Unit = {
        val item = activeVisitor?.repairItem
        if (item != null) {
            if (item.secondaryPending != null) {
                item.activeDamage = item.secondaryPending!!
                item.secondaryPending = null
                workbenchRevision += 1
                statusBanner = "Первый этап готов! Далее: ${item.activeDamage.getLocalizedDamageTitle(currentLocation.id)}"
            } else {
                item.isCompleted = true
                item.conditionPercent = if (item.usedHackJob) Random.nextInt(68, 86) else 100
                workbenchRevision += 1
                statusBanner = if (activeVisitor.isFromWarehouse) {
                    "✨ Артефакт со склада восстановлен на ${item.conditionPercent}%! Отправьте на Склад или Сайт."
                } else {
                    "✨ Реставрация для ${activeVisitor.client.name} завершена! Назначьте цену."
                }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF060A14))) {
        val blurRadius = if (
            !isFullScreenMiniGame &&
            (isLaptopOpen || showVipModal || toolInRepairMiniGame != null || showJunkyardGuardModal || showBuyerRagePoliceModal || showInterstitialStubModal)
        ) 12.dp else 0.dp

        AnimatedSectorBackground(
            bgRes = bgRes,
            isAnimatedBg = isAnimatedBg,
            palette = palette,
            blurRadius = blurRadius
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF04070F).copy(alpha = 0.55f),
                            Color.Transparent,
                            Color(0xFF04070F).copy(alpha = 0.72f)
                        )
                    )
                )
        )
        AmbientLocationOverlay(locationId = currentLocation.id, isAnimatedBg = isAnimatedBg)

        Column(modifier = Modifier.fillMaxSize()) {
            if (!isFullScreenMiniGame) {
                TopHudBar(
                    level = level,
                    exp = exp,
                    credits = credits,
                    crystals = crystals,
                    energy = energy,
                    maxEnergy = maxEnergy,
                    isVip = isVip,
                    locationName = currentLocation.name,
                    palette = palette,
                    onEnergyClick = { showEnergyTimerDialog = true },
                    onOpenVip = { showVipModal = true }
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(palette.glassBottom, palette.primary.copy(alpha = 0.16f), palette.glassBottom)
                            )
                        )
                        .border(1.dp, palette.primary.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = statusBanner,
                        color = Color(0xFFE0F7FA),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (activeScreen) {
                    "Верстак" -> WorkshopTabContent(
                        visitors = hallVisitors,
                        activeVisitor = activeVisitor,
                        locationId = currentLocation.id,
                        palette = palette,
                        ownedTools = ownedTools,
                        selectedToolId = selectedToolId,
                        askPriceSlider = askPriceSlider,
                        buyerRageCount = buyerRageCount,
                        workbenchRevision = workbenchRevision,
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
                        onCloseFullScreenMiniGame = {
                            activeVisitor?.orderAccepted = false
                            workbenchRevision += 1
                            statusBanner = "Ремонт поставлен на паузу."
                        },
                        onRepairTick = { mult ->
                            sound.playToolTick()
                            val tool = ownedTools.firstOrNull { it.spec.id == selectedToolId }
                            if (tool != null && !tool.spec.isInfinite && tool.durability > 0) {
                                tool.durability = (tool.durability - 1).coerceAtLeast(0)
                                if (tool.durability == 0) {
                                    statusBanner = "⚠️ Инструмент «${tool.spec.name}» (${tool.spec.brokenLabel})! Почините или выберите другой."
                                }
                            } else if (selectedToolId.startsWith("hack_")) {
                                activeVisitor?.repairItem?.usedHackJob = true
                            }
                            activeVisitor?.repairItem?.let {
                                it.conditionPercent = (it.conditionPercent + (mult * 2).roundToInt()).coerceAtMost(100)
                            }
                        },
                        onRepairStageDone = advanceRepairStage,
                        onSkipMiniGameAd = {
                            adWatchCountToday += 1
                            sound.playCoin()
                            advanceRepairStage()
                        },
                        onPriceSliderChange = { askPriceSlider = it },
                        onFinishWarehouseItem = { sendToLaptop ->
                            val vis = activeVisitor ?: return@WorkshopTabContent
                            val ordItem = vis.repairItem ?: return@WorkshopTabContent
                            stats.value.totalRestored += 1
                            if (ordItem.conditionPercent >= 98) stats.value.idealRestorations += 1
                            grantExp(70)
                            spawnFloatingReward("+70 XP", palette.primary)

                            if (sendToLaptop && shopListings.size < MAX_SHOP_LISTINGS) {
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
                                if (sendToLaptop && shopListings.size >= MAX_SHOP_LISTINGS) {
                                    statusBanner = "⚠️ Витрина полна ($MAX_SHOP_LISTINGS/$MAX_SHOP_LISTINGS), предмет убран на Склад."
                                } else {
                                    statusBanner = "📦 Восстановленный «${ordItem.artifact.name}» убран на Склад!"
                                }
                                if (warehouse.size < 20) warehouse.add(ordItem)
                                hallVisitors.remove(vis)
                                selectedVisitorUid = hallVisitors.firstOrNull()?.uid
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
                            spawnFloatingReward("+$finalPrice 🪙", Color(0xFF69F0AE))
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
                            spawnFloatingReward("+$finalPrice 🪙", Color(0xFF69F0AE))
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
                        palette = palette,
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
                                spawnFloatingReward("Куплено!", palette.gold)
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
                        palette = palette,
                        energy = energy,
                        maxEnergy = maxEnergy,
                        isVip = isVip,
                        warehouseCount = warehouse.size,
                        adWatchCount = getTodayAdWatches(),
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
                                            spawnFloatingReward("📦 ${found.name}", palette.gold)
                                            statusBanner = "🎉 Найдено на свалке: «${found.name}» — отправлен на Склад!"
                                        } else {
                                            statusBanner = "⚠️ Склад полон (20/20)! Освободите место."
                                        }
                                    }
                                    roll < 48 -> {
                                        crystals += 1
                                        spawnFloatingReward("+1 💎", Color(0xFFE040FB))
                                        statusBanner = "💎 Удача! Вы откопали 1 Звёздный кристалл!"
                                    }
                                    else -> {
                                        val joke = GameCatalog.funnyTrashMessages.random()
                                        credits += 18
                                        spawnFloatingReward("+18 🪙", Color(0xFF69F0AE))
                                        statusBanner = joke
                                    }
                                }
                                sound.playCoin()
                                syncStorage()
                            }
                        },
                        onWatchAdEnergy = { watchAdForEnergy() }
                    )

                    "Склад" -> WarehouseTabContent(
                        warehouse = warehouse,
                        palette = palette,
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
                            if (shopListings.size < MAX_SHOP_LISTINGS) {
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
                                statusBanner = "На витрине сайта максимум $MAX_SHOP_LISTINGS лотов одновременно!"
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
                        palette = palette,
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
                        palette = palette,
                        stats = stats.value
                    )

                    "Статистика" -> StatisticsScreen(
                        playerLevel = level,
                        exp = exp,
                        credits = credits,
                        crystals = crystals,
                        palette = palette,
                        stats = stats.value,
                        unlockedArtsCount = unlockedArtifacts.size,
                        unlockedClientsCount = unlockedClients.size
                    )

                    "Кодекс" -> CodexScreen(
                        palette = palette,
                        unlockedArtifacts = unlockedArtifacts,
                        unlockedClients = unlockedClients
                    )
                }

                if (!isLaptopOpen && !isFullScreenMiniGame) {
                    SideActionButtonsLeft(
                        activeScreen = activeScreen,
                        palette = palette,
                        onSelectScreen = { activeScreen = it },
                        modifier = Modifier.align(Alignment.CenterStart)
                    )

                    SideActionButtonsRight(
                        activeScreen = activeScreen,
                        warehouseCount = warehouse.size,
                        shopCount = shopListings.size,
                        palette = palette,
                        onSelectScreen = { activeScreen = it },
                        modifier = Modifier.align(Alignment.CenterEnd)
                    )
                }

                FloatingRewardsOverlay(
                    events = floatingRewards,
                    onEventFinished = { floatingRewards.remove(it) }
                )

                if (showEnergyTimerDialog) {
                    EnergyTimerModal(
                        energy = energy,
                        maxEnergy = maxEnergy,
                        secondsLeft = energyRegenCountdown,
                        isVip = isVip,
                        palette = palette,
                        adWatchCount = getTodayAdWatches(),
                        onWatchAdEnergy = {
                            watchAdForEnergy()
                            if (energy >= maxEnergy) showEnergyTimerDialog = false
                        },
                        onClose = { showEnergyTimerDialog = false }
                    )
                }

                toolInRepairMiniGame?.let { brokenTool ->
                    ToolRepairMiniGameModal(
                        tool = brokenTool,
                        onFixed = {
                            brokenTool.durability = brokenTool.spec.maxDurability
                            workbenchRevision += 1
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

                if (showInterstitialStubModal) {
                    InterstitialAdStubDialog(
                        reachedLevel = interstitialTriggeredLevel,
                        palette = palette,
                        onOpenVip = {
                            showInterstitialStubModal = false
                            showVipModal = true
                        },
                        onClose = { showInterstitialStubModal = false }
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
                            spawnFloatingReward("👑 VIP АКТИВИРОВАН!", Color(0xFFFFD54F))
                            showVipModal = false
                            if (showJunkyardGuardModal) {
                                showJunkyardGuardModal = false
                                statusBanner = "👑 VIP оформлен! Охрана извинилась и сразу отпустила вас!"
                            } else {
                                statusBanner = "👑 VIP-статус оформлен: без рекламы между уровнями, 15 ⚡ и 100% защита!"
                            }
                            syncStorage()
                        },
                        onClose = { showVipModal = false }
                    )
                }
            }

            if (!isFullScreenMiniGame) {
                BottomNavigationPanel(
                    activeScreen = activeScreen,
                    palette = palette,
                    onTabSelect = { activeScreen = it }
                )
            }
        }

        if (buyerRageCount > 0 && !isFullScreenMiniGame) {
            RedAlertScreenVignette(intensity = buyerRageCount / 3f)
        }
    }
}

@Composable
private fun FloatingRewardsOverlay(
    events: List<FloatingRewardEvent>,
    onEventFinished: (FloatingRewardEvent) -> Unit
) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        events.forEach { ev ->
            key(ev.id) {
                var started by remember { mutableStateOf(false) }
                val offsetY by animateFloatAsState(
                    targetValue = if (started) -135f else 0f,
                    animationSpec = tween(1150, easing = FastOutSlowInEasing),
                    label = "fy"
                )
                val alpha by animateFloatAsState(
                    targetValue = if (started) 0f else 1f,
                    animationSpec = tween(1150, easing = LinearEasing),
                    label = "fa"
                )
                LaunchedEffect(ev.id) {
                    started = true
                    delay(1180L)
                    onEventFinished(ev)
                }
                Box(
                    modifier = Modifier
                        .graphicsLayer {
                            translationY = offsetY
                            this.alpha = alpha
                        }
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFF070D19).copy(alpha = 0.88f))
                        .border(1.5.dp, ev.color, RoundedCornerShape(50))
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = ev.label,
                        color = ev.color,
                        fontWeight = FontWeight.Black,
                        fontSize = 15.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun InterstitialAdStubDialog(
    reachedLevel: Int,
    palette: SectorPalette,
    onOpenVip: () -> Unit,
    onClose: () -> Unit
) {
    var secondsLeft by remember { mutableIntStateOf(3) }
    LaunchedEffect(Unit) {
        while (secondsLeft > 0) {
            delay(1000L)
            secondsLeft -= 1
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.86f)),
        contentAlignment = Alignment.Center
    ) {
        GlassBevelPanel(
            accentColor = palette.primary,
            glassTop = palette.glassTop,
            glassBottom = palette.glassBottom,
            contentPadding = PaddingValues(18.dp),
            modifier = Modifier.fillMaxWidth(0.86f)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("📺 РЕКЛАМНАЯ ПАУЗА (SDK STUB)", color = palette.primary, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "Вы достигли $reachedLevel уровня! Слот межстраничной рекламы (каждые 2 уровня).",
                    color = Color.White,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(14.dp))
                JuicyGameButton(
                    text = if (secondsLeft > 0) "Продолжить через $secondsLeft сек..." else "Продолжить игру",
                    onClick = onClose,
                    enabled = secondsLeft == 0,
                    topColor = Color(0xFF00E5FF),
                    bottomColor = Color(0xFF0091EA),
                    lipColor = Color(0xFF004C8C),
                    textColor = Color.Black,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                JuicyGameButton(
                    text = "👑 Отключить рекламу (VIP)",
                    onClick = onOpenVip,
                    topColor = Color(0xFFFFD54F),
                    bottomColor = Color(0xFFFFA000),
                    lipColor = Color(0xFF8D5500),
                    textColor = Color.Black,
                    fontSize = 11.sp,
                    height = 38.dp,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun FullScreenMiniGameOverlay(
    item: RepairItemInstance,
    locationId: LocationId,
    activeTool: ToolSpec,
    toolBroken: Boolean,
    availableTools: List<Pair<ToolSpec, OwnedToolState?>>,
    selectedToolId: String,
    onSelectTool: (String) -> Unit,
    onRepairCurrentTool: (() -> Unit)?,
    revisionKey: Int,
    onCloseFullScreen: () -> Unit,
    onProgressStep: (Float) -> Unit,
    onStageComplete: () -> Unit,
    onSkipMiniGameAd: () -> Unit
) {
    val artRes = rememberDrawableRes(item.artifact.drawableName)
    val toolRes = rememberDrawableRes(activeTool.drawableName)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 10.dp, vertical = 12.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 58.dp)
        ) {
            key(item.uid, item.activeDamage, revisionKey) {
                when (locationId) {
                    LocationId.SEA -> SeaArtifactMiniGame(
                        item = item,
                        activeTool = activeTool,
                        toolBroken = toolBroken,
                        artRes = artRes,
                        toolRes = toolRes,
                        availableTools = availableTools,
                        selectedToolId = selectedToolId,
                        onSelectTool = onSelectTool,
                        onRepairCurrentTool = onRepairCurrentTool,
                        onCloseFullScreen = onCloseFullScreen,
                        onProgressStep = onProgressStep,
                        onStageComplete = onStageComplete
                    )
                    LocationId.WINTER -> WinterArtifactMiniGame(
                        item = item,
                        activeTool = activeTool,
                        toolBroken = toolBroken,
                        artRes = artRes,
                        toolRes = toolRes,
                        availableTools = availableTools,
                        selectedToolId = selectedToolId,
                        onSelectTool = onSelectTool,
                        onRepairCurrentTool = onRepairCurrentTool,
                        onCloseFullScreen = onCloseFullScreen,
                        onProgressStep = onProgressStep,
                        onStageComplete = onStageComplete
                    )
                    else -> SpaceArtifactMiniGame(
                        item = item,
                        activeTool = activeTool,
                        toolBroken = toolBroken,
                        artRes = artRes,
                        toolRes = toolRes,
                        availableTools = availableTools,
                        selectedToolId = selectedToolId,
                        onSelectTool = onSelectTool,
                        onRepairCurrentTool = onRepairCurrentTool,
                        onCloseFullScreen = onCloseFullScreen,
                        onProgressStep = onProgressStep,
                        onStageComplete = onStageComplete
                    )
                }
            }
        }

        JuicyGameButton(
            text = "📺 Пропустить этап (Реклама)",
            onClick = onSkipMiniGameAd,
            topColor = Color(0xFFFFD54F),
            bottomColor = Color(0xFFFFA000),
            lipColor = Color(0xFF8D5500),
            textColor = Color.Black,
            fontSize = 13.sp,
            height = 46.dp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
        )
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
    palette: SectorPalette,
    onEnergyClick: () -> Unit,
    onOpenVip: () -> Unit
) {
    val needExp = level * 220
    val progress = (exp.toFloat() / needExp.toFloat()).coerceIn(0f, 1f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF060A14).copy(alpha = 0.96f), Color(0xFF0C1426).copy(alpha = 0.86f))
                )
            )
            .padding(horizontal = 10.dp, vertical = 7.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(32.dp)
                        .shadow(6.dp, RoundedCornerShape(10.dp))
                        .clip(RoundedCornerShape(10.dp))
                        .background(Brush.linearGradient(listOf(palette.primary, palette.secondary)))
                        .border(1.dp, Color.White.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                ) {
                    Text("$level", color = Color.Black, fontWeight = FontWeight.Black, fontSize = 14.sp)
                }
                Spacer(modifier = Modifier.width(7.dp))
                Column {
                    Text(
                        text = locationName,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Box(
                        modifier = Modifier
                            .width(84.dp)
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.12f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(progress)
                                .background(Brush.horizontalGradient(listOf(palette.primary, palette.gold)))
                        )
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                ResourcePill(
                    icon = "⚡",
                    value = "$energy/$maxEnergy",
                    accent = Color(0xFFFFEE58),
                    pulseWhenLow = energy == 0,
                    onClick = onEnergyClick
                )
                ResourcePill(
                    icon = "🪙",
                    value = "$credits",
                    accent = Color(0xFF69F0AE)
                )
                ResourcePill(
                    icon = "💎",
                    value = "$crystals",
                    accent = Color(0xFFE040FB)
                )
                JuicyGameButton(
                    text = if (isVip) "👑" else "VIP",
                    onClick = onOpenVip,
                    topColor = if (isVip) Color(0xFF69F0AE) else Color(0xFFFFD54F),
                    bottomColor = if (isVip) Color(0xFF00C853) else Color(0xFFFFA000),
                    lipColor = if (isVip) Color(0xFF00602B) else Color(0xFF8D5500),
                    textColor = Color.Black,
                    fontSize = 10.sp,
                    height = 28.dp,
                    cornerRadius = 9.dp,
                    modifier = Modifier.width(42.dp)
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
    palette: SectorPalette,
    adWatchCount: Int,
    onWatchAdEnergy: () -> Unit,
    onClose: () -> Unit
) {
    val mins = secondsLeft / 60
    val secs = secondsLeft % 60
    val formatted = "%02d:%02d".format(mins, secs)
    val canWatchAd = energy < maxEnergy && adWatchCount < MAX_DAILY_ENERGY_ADS

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.78f))
            .clickable { onClose() },
        contentAlignment = Alignment.Center
    ) {
        GlassBevelPanel(
            accentColor = Color(0xFFFFEE58),
            glassTop = palette.glassTop,
            glassBottom = palette.glassBottom,
            contentPadding = PaddingValues(18.dp),
            modifier = Modifier
                .fillMaxWidth(0.84f)
                .clickable(enabled = false) {}
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("⚡ ЗАПАС ЭНЕРГИИ: $energy / $maxEnergy", color = Color(0xFFFFEE58), fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                Spacer(modifier = Modifier.height(10.dp))
                if (energy >= maxEnergy) {
                    Text("Энергия полностью заполнена!", color = Color(0xFF69F0AE), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                } else {
                    Text("До пополнения +1 ⚡:", color = Color.LightGray, fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(formatted, color = palette.primary, fontWeight = FontWeight.ExtraBold, fontSize = 30.sp)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = if (isVip) "👑 VIP-скорость: +1 ⚡ каждые 4 минуты"
                    else "Обычная скорость: +1 ⚡ каждые 12 минут",
                    color = Color.LightGray,
                    fontSize = 10.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(14.dp))
                JuicyGameButton(
                    text = "📺 +1 ⚡ за рекламу ($adWatchCount/$MAX_DAILY_ENERGY_ADS)",
                    onClick = onWatchAdEnergy,
                    enabled = canWatchAd,
                    topColor = Color(0xFF69F0AE),
                    bottomColor = Color(0xFF00C853),
                    lipColor = Color(0xFF00602B),
                    textColor = Color.Black,
                    fontSize = 12.sp,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                JuicyGameButton(
                    text = "Понятно",
                    onClick = onClose,
                    topColor = Color(0xFF37474F),
                    bottomColor = Color(0xFF263238),
                    lipColor = Color(0xFF102027),
                    textColor = Color.White,
                    height = 38.dp,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
fun SideActionButtonsLeft(
    activeScreen: String,
    palette: SectorPalette,
    onSelectScreen: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(start = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SideBadgeButton(
            icon = "🛠",
            label = "Магазин",
            selected = activeScreen == "Магазин",
            accentColor = palette.primary,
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
    palette: SectorPalette,
    onSelectScreen: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(end = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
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
            accentColor = palette.gold,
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
    val shape = RoundedCornerShape(16.dp)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(62.dp)
            .shadow(10.dp, shape)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    if (selected) listOf(accentColor.copy(alpha = 0.42f), Color(0xFF0A101E).copy(alpha = 0.92f))
                    else listOf(Color(0xFF1A2540).copy(alpha = 0.88f), Color(0xFF090E1A).copy(alpha = 0.95f))
                )
            )
            .border(
                width = if (selected) 1.6.dp else 1.dp,
                brush = Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.45f), accentColor.copy(alpha = if (selected) 0.9f else 0.35f))
                ),
                shape = shape
            )
            .clickable { onClick() }
            .padding(vertical = 8.dp, horizontal = 3.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(accentColor.copy(alpha = 0.2f))
        ) {
            Text(icon, fontSize = 17.sp)
        }
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            color = if (selected) Color.White else Color.LightGray,
            fontSize = 9.sp,
            fontWeight = FontWeight.ExtraBold,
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
    palette: SectorPalette,
    ownedTools: List<OwnedToolState>,
    selectedToolId: String,
    askPriceSlider: Float,
    buyerRageCount: Int,
    workbenchRevision: Int = 0,
    onSelectVisitor: (HallVisitor) -> Unit,
    onSelectTool: (String) -> Unit,
    onOpenToolRepair: (OwnedToolState) -> Unit,
    onAcceptOrder: () -> Unit,
    onDeclineVisitor: () -> Unit,
    onCloseFullScreenMiniGame: () -> Unit = {},
    onRepairTick: (Float) -> Unit,
    onRepairStageDone: () -> Unit,
    onSkipMiniGameAd: () -> Unit = onRepairStageDone,
    onPriceSliderChange: (Float) -> Unit,
    onFinishWarehouseItem: (Boolean) -> Unit,
    onFinishRepairDeal: (Boolean) -> Unit,
    onFinishShopBuyerDeal: () -> Unit
) {
    val itemInRepair = activeVisitor?.repairItem
    val isMiniGameActive = activeVisitor?.type == VisitorType.REPAIR_ORDER &&
        activeVisitor.orderAccepted &&
        itemInRepair != null &&
        !itemInRepair.isCompleted

    if (isMiniGameActive) {
        val relevantOwned = ownedTools.filter {
            it.spec.locationId == locationId && it.spec.damageType == itemInRepair.activeDamage
        }
        val hackSpec = remember(itemInRepair.activeDamage, locationId) {
            GameCatalog.getHackToolFor(itemInRepair.activeDamage, locationId)
        }
        val availableTools: List<Pair<ToolSpec, OwnedToolState?>> = remember(
            relevantOwned.map { "${it.spec.id}_${it.durability}" },
            itemInRepair.activeDamage,
            locationId
        ) {
            buildList {
                add(hackSpec to null)
                relevantOwned.sortedBy { it.spec.level }.forEach { owned ->
                    add(owned.spec to owned)
                }
            }
        }
        val activeOwned = relevantOwned.firstOrNull { it.spec.id == selectedToolId }
        val activeSpec = activeOwned?.spec ?: hackSpec
        val isBroken = activeOwned != null && !activeOwned.spec.isInfinite && activeOwned.durability <= 0

        FullScreenMiniGameOverlay(
            item = itemInRepair,
            locationId = locationId,
            activeTool = activeSpec,
            toolBroken = isBroken,
            availableTools = availableTools,
            selectedToolId = selectedToolId,
            onSelectTool = onSelectTool,
            onRepairCurrentTool = if (activeOwned != null && isBroken) {
                { onOpenToolRepair(activeOwned) }
            } else null,
            revisionKey = workbenchRevision,
            onCloseFullScreen = onCloseFullScreenMiniGame,
            onProgressStep = onRepairTick,
            onStageComplete = onRepairStageDone,
            onSkipMiniGameAd = onSkipMiniGameAd
        )
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            visitors.forEach { vis ->
                val isSelected = vis.uid == activeVisitor?.uid
                val chipAccent = when {
                    isSelected -> palette.primary
                    vis.isFromWarehouse -> Color(0xFF69F0AE)
                    vis.type == VisitorType.SHOP_BUYER -> palette.gold
                    else -> Color(0xFF455A64)
                }
                val resId = rememberDrawableRes(
                    if (vis.isFromWarehouse && vis.repairItem != null) vis.repairItem.artifact.drawableName
                    else vis.client.drawableName
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .shadow(if (isSelected) 8.dp else 2.dp, RoundedCornerShape(12.dp))
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            Brush.verticalGradient(
                                if (isSelected) listOf(chipAccent.copy(alpha = 0.34f), palette.glassBottom)
                                else listOf(palette.glassTop, palette.glassBottom)
                            )
                        )
                        .border(
                            width = if (isSelected) 1.6.dp else 1.dp,
                            color = chipAccent.copy(alpha = if (isSelected) 0.95f else 0.4f),
                            shape = RoundedCornerShape(12.dp)
                        )
                        .clickable { onSelectVisitor(vis) }
                        .padding(horizontal = 5.dp, vertical = 5.dp)
                ) {
                    if (resId != 0) {
                        Image(
                            painter = painterResource(id = resId),
                            contentDescription = null,
                            modifier = Modifier
                                .size(26.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .border(1.dp, chipAccent.copy(alpha = 0.6f), RoundedCornerShape(7.dp)),
                            contentScale = ContentScale.Crop
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (vis.isFromWarehouse) (vis.repairItem?.artifact?.name ?: "Склад") else vis.client.name,
                            color = Color.White,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = when {
                                vis.isFromWarehouse -> "📦 Склад"
                                vis.type == VisitorType.SHOP_BUYER -> "🛒 Купить"
                                else -> "🔧 Ремонт"
                            },
                            color = chipAccent,
                            fontSize = 7.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 70.dp),
            verticalArrangement = Arrangement.Bottom
        ) {
            if (activeVisitor == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    GlassBevelPanel(accentColor = palette.primary) {
                        Text("Ожидаем посетителей в зале...", color = Color.LightGray, fontSize = 12.sp)
                    }
                }
                return@Column
            }

            if (activeVisitor.type == VisitorType.SHOP_BUYER) {
                val clientRes = rememberDrawableRes(activeVisitor.client.drawableName)
                Column(modifier = Modifier.fillMaxWidth()) {
                    GlassBevelPanel(
                        accentColor = if (buyerRageCount > 0) Color(0xFFFF1744) else palette.gold,
                        cornerRadius = 12.dp,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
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

                    GlassBevelPanel(
                        accentColor = if (buyerRageCount > 0) Color(0xFFFF1744) else palette.gold,
                        glassTop = palette.glassTop,
                        glassBottom = palette.glassBottom,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            if (clientRes != 0) {
                                Image(
                                    painter = painterResource(id = clientRes),
                                    contentDescription = null,
                                    modifier = Modifier
                                        .size(82.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .border(1.5.dp, palette.gold, RoundedCornerShape(14.dp)),
                                    contentScale = ContentScale.Crop
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("${activeVisitor.client.name} (${activeVisitor.client.trait})", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                            Text("Пришёл с сайта за лотом:", color = Color.LightGray, fontSize = 10.sp)
                            Text("«${activeVisitor.targetItemName}»", color = palette.primary, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("Готов заплатить: ~${activeVisitor.buyerOfferPrice} 🪙", color = Color(0xFF69F0AE), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Spacer(modifier = Modifier.height(6.dp))

                            Text("Ваша цена при торге: ${askPriceSlider.roundToInt()} 🪙", color = palette.gold, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                            Slider(
                                value = askPriceSlider,
                                onValueChange = onPriceSliderChange,
                                valueRange = (activeVisitor.buyerOfferPrice * 0.7f)..(activeVisitor.buyerOfferPrice * 1.45f),
                                colors = SliderDefaults.colors(thumbColor = palette.gold, activeTrackColor = palette.gold)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                JuicyGameButton(
                                    text = "Отказать",
                                    onClick = onDeclineVisitor,
                                    topColor = Color(0xFFFF5252),
                                    bottomColor = Color(0xFFD50000),
                                    lipColor = Color(0xFF7F0000),
                                    fontSize = 11.sp,
                                    height = 38.dp,
                                    modifier = Modifier.weight(1f)
                                )
                                JuicyGameButton(
                                    text = "Продать ${askPriceSlider.roundToInt()}🪙",
                                    onClick = onFinishShopBuyerDeal,
                                    topColor = Color(0xFF69F0AE),
                                    bottomColor = Color(0xFF00C853),
                                    lipColor = Color(0xFF00602B),
                                    textColor = Color.Black,
                                    fontSize = 11.sp,
                                    height = 38.dp,
                                    modifier = Modifier.weight(1.3f)
                                )
                            }
                        }
                    }
                }
                return@Column
            }

            val item = activeVisitor.repairItem ?: return@Column
            val clientRes = rememberDrawableRes(activeVisitor.client.drawableName)
            val artRes = rememberDrawableRes(item.artifact.drawableName)
            val rarityColor = Color(item.artifact.rarity.colorHex)

            if (!activeVisitor.orderAccepted) {
                GlassBevelPanel(
                    accentColor = rarityColor,
                    glassTop = palette.glassTop,
                    glassBottom = palette.glassBottom,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color.Black.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(14.dp))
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
                                            .size(74.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .border(1.5.dp, palette.primary, RoundedCornerShape(12.dp)),
                                        contentScale = ContentScale.Crop
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(activeVisitor.client.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp, textAlign = TextAlign.Center, maxLines = 1)
                                Text(activeVisitor.client.trait, color = palette.primary, fontSize = 9.sp)
                            }

                            Text("➔", color = palette.gold, fontSize = 20.sp, fontWeight = FontWeight.Black)

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.weight(1f)
                            ) {
                                if (artRes != 0) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(74.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(rarityColor.copy(alpha = 0.14f))
                                            .border(1.dp, rarityColor.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                                    ) {
                                        Image(
                                            painter = painterResource(id = artRes),
                                            contentDescription = null,
                                            modifier = Modifier.size(64.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(item.artifact.name, color = palette.gold, fontWeight = FontWeight.Bold, fontSize = 11.sp, textAlign = TextAlign.Center, maxLines = 1)
                                Text(item.artifact.rarity.title, color = rarityColor, fontWeight = FontWeight.Bold, fontSize = 9.sp)
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Text(item.artifact.lore, color = Color.LightGray, fontSize = 10.sp, textAlign = TextAlign.Center, lineHeight = 13.sp)
                        Spacer(modifier = Modifier.height(6.dp))

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color.Black.copy(alpha = 0.42f), RoundedCornerShape(10.dp))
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
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 11.sp
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            JuicyGameButton(
                                text = "Отказать",
                                onClick = onDeclineVisitor,
                                topColor = Color(0xFFFF5252),
                                bottomColor = Color(0xFFD50000),
                                lipColor = Color(0xFF7F0000),
                                fontSize = 11.sp,
                                height = 38.dp,
                                modifier = Modifier.weight(1f)
                            )
                            JuicyGameButton(
                                text = "В ремонт",
                                onClick = onAcceptOrder,
                                topColor = Color(0xFF69F0AE),
                                bottomColor = Color(0xFF00C853),
                                lipColor = Color(0xFF00602B),
                                textColor = Color.Black,
                                fontSize = 11.sp,
                                height = 38.dp,
                                modifier = Modifier.weight(1.3f)
                            )
                        }
                    }
                }
            } else {
                if (activeVisitor.isFromWarehouse) {
                    GlassBevelPanel(
                        accentColor = Color(0xFF69F0AE),
                        glassTop = palette.glassTop,
                        glassBottom = palette.glassBottom,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            if (artRes != 0) {
                                Image(painter = painterResource(id = artRes), contentDescription = null, modifier = Modifier.size(64.dp))
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("«${item.artifact.name}»", color = palette.gold, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                            Text("✨ Артефакт со склада готов (${item.conditionPercent}%)!", color = Color(0xFF69F0AE), fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                JuicyGameButton(
                                    text = "📦 На Склад",
                                    onClick = { onFinishWarehouseItem(false) },
                                    topColor = Color(0xFF455A64),
                                    bottomColor = Color(0xFF263238),
                                    lipColor = Color(0xFF102027),
                                    fontSize = 10.sp,
                                    height = 36.dp,
                                    modifier = Modifier.weight(1f)
                                )
                                JuicyGameButton(
                                    text = "💻 На Сайт",
                                    onClick = { onFinishWarehouseItem(true) },
                                    topColor = Color(0xFF69F0AE),
                                    bottomColor = Color(0xFF00C853),
                                    lipColor = Color(0xFF00602B),
                                    textColor = Color.Black,
                                    fontSize = 10.sp,
                                    height = 36.dp,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                } else {
                    GlassBevelPanel(
                        accentColor = Color(0xFF69F0AE),
                        glassTop = palette.glassTop,
                        glassBottom = palette.glassBottom,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color.Black.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (clientRes != 0) {
                                    Image(
                                        painter = painterResource(id = clientRes),
                                        contentDescription = null,
                                        modifier = Modifier
                                            .size(52.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .border(1.5.dp, palette.primary, RoundedCornerShape(10.dp)),
                                        contentScale = ContentScale.Crop
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Заказчик: ${activeVisitor.client.name}", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 11.sp, maxLines = 1)
                                    Text(activeVisitor.client.trait, color = palette.primary, fontSize = 9.sp)
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text("Лот: «${item.artifact.name}»", color = palette.gold, fontWeight = FontWeight.Bold, fontSize = 10.sp, maxLines = 1)
                                    Text(
                                        text = if (item.usedHackJob) "⚠️ Халтура (${item.conditionPercent}%)" else "✨ Состояние: ${item.conditionPercent}%",
                                        color = if (item.usedHackJob) Color(0xFFFFAB40) else Color(0xFF69F0AE),
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                if (artRes != 0) {
                                    Image(
                                        painter = painterResource(id = artRes),
                                        contentDescription = null,
                                        modifier = Modifier.size(48.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Ваша цена: ${askPriceSlider.roundToInt()} 🪙", color = palette.gold, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                                Text("Бюджет: ${activeVisitor.minBudget}–${activeVisitor.maxBudget} 🪙", color = Color(0xFF69F0AE), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                            Slider(
                                value = askPriceSlider,
                                onValueChange = onPriceSliderChange,
                                valueRange = (item.artifact.baseValue * 0.7f)..(activeVisitor.maxBudget * 1.5f),
                                colors = SliderDefaults.colors(thumbColor = palette.gold, activeTrackColor = palette.gold),
                                modifier = Modifier.height(28.dp)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                if (item.usedHackJob) {
                                    JuicyGameButton(
                                        text = "Честно (-25%)",
                                        onClick = { onFinishRepairDeal(true) },
                                        topColor = Color(0xFF40C4FF),
                                        bottomColor = Color(0xFF0091EA),
                                        lipColor = Color(0xFF004C8C),
                                        fontSize = 9.sp,
                                        height = 38.dp,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                JuicyGameButton(
                                    text = "Сдать ${askPriceSlider.roundToInt()}🪙",
                                    onClick = { onFinishRepairDeal(false) },
                                    topColor = Color(0xFF69F0AE),
                                    bottomColor = Color(0xFF00C853),
                                    lipColor = Color(0xFF00602B),
                                    textColor = Color.Black,
                                    fontSize = 11.sp,
                                    height = 38.dp,
                                    modifier = Modifier.weight(1f)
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
fun ToolsShopTab(
    location: LocationSpec,
    palette: SectorPalette,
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
            .padding(start = 70.dp, end = 70.dp, top = 6.dp, bottom = 6.dp)
    ) {
        Text("🛠 Инструменты: ${location.name}", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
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
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (active) Brush.horizontalGradient(listOf(palette.primary.copy(alpha = 0.35f), palette.secondary.copy(alpha = 0.25f)))
                            else Brush.horizontalGradient(listOf(palette.glassTop, palette.glassBottom))
                        )
                        .border(1.5.dp, if (active) palette.primary else Color.White.copy(alpha = 0.16f), RoundedCornerShape(12.dp))
                        .clickable { selectedCategory = type }
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = type.shortTabTitle,
                        color = if (active) Color.White else Color.LightGray,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Раздел: ${selectedCategory.categoryTitle}",
            color = palette.gold,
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
                    3 -> palette.gold
                    2 -> palette.primary
                    else -> Color(0xFF4FC3F7)
                }

                GlassBevelPanel(
                    accentColor = borderColor,
                    glassTop = palette.glassTop,
                    glassBottom = palette.glassBottom,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (resId != 0) {
                            Image(
                                painter = painterResource(id = resId),
                                contentDescription = null,
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.Black.copy(alpha = 0.35f))
                                    .border(1.dp, borderColor.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                                    .padding(6.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = spec.name,
                                color = if (spec.level == 3) palette.gold else Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.sp
                            )
                            val resourceStr = if (spec.isInfinite) "∞ Бесконечная прочность" else "Ресурс ${spec.maxDurability}"
                            Text(
                                text = "Уровень ${spec.level} • $resourceStr • Скорость x${spec.speedMultiplier}",
                                color = if (spec.isInfinite) palette.gold else palette.primary,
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
                        val priceLabel = if (spec.costCrystals > 0) {
                            "Купить за ${spec.costCredits} 🪙 + ${spec.costCrystals} 💎"
                        } else {
                            "Купить за ${spec.costCredits} 🪙"
                        }
                        JuicyGameButton(
                            text = priceLabel,
                            onClick = { onBuyTool(spec) },
                            enabled = credits >= spec.costCredits && crystals >= spec.costCrystals,
                            topColor = if (spec.level == 3) Color(0xFFFFD54F) else Color(0xFF69F0AE),
                            bottomColor = if (spec.level == 3) Color(0xFFFFA000) else Color(0xFF00C853),
                            lipColor = if (spec.level == 3) Color(0xFF8D5500) else Color(0xFF00602B),
                            textColor = Color.Black,
                            fontSize = 12.sp,
                            height = 38.dp,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else if (spec.isInfinite) {
                        Text(
                            text = "✨ Куплено • ∞ Не ломается",
                            color = palette.gold,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.sp
                        )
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
                                    JuicyGameButton(
                                        text = spec.fixActionLabel,
                                        onClick = { onOpenToolRepair(owned) },
                                        topColor = palette.primary,
                                        bottomColor = Color(0xFF0091EA),
                                        lipColor = Color(0xFF004C8C),
                                        textColor = Color.Black,
                                        fontSize = 10.sp,
                                        height = 32.dp
                                    )
                                }
                                JuicyGameButton(
                                    text = "Выкинуть",
                                    onClick = { onDiscardTool(owned) },
                                    topColor = Color(0xFFFF5252),
                                    bottomColor = Color(0xFFD50000),
                                    lipColor = Color(0xFF7F0000),
                                    fontSize = 10.sp,
                                    height = 32.dp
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
fun JunkyardTabContent(
    location: LocationSpec,
    palette: SectorPalette,
    energy: Int,
    maxEnergy: Int,
    isVip: Boolean,
    warehouseCount: Int,
    adWatchCount: Int,
    onScavenge: () -> Unit,
    onWatchAdEnergy: () -> Unit
) {
    val bgRes = rememberDrawableRes(location.junkyardBg)
    val canWatchAd = adWatchCount < MAX_DAILY_ENERGY_ADS && energy < maxEnergy
    val pulse by rememberInfiniteTransition(label = "radar").animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(tween(950, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "s"
    )

    Box(modifier = Modifier.fillMaxSize()) {
        if (bgRes != 0) {
            Image(painter = painterResource(id = bgRes), contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        }
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 70.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            GlassBevelPanel(
                accentColor = Color(0xFFFF9100),
                glassTop = palette.glassTop,
                glassBottom = palette.glassBottom,
                contentPadding = PaddingValues(10.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(location.junkyardTitle, color = palette.gold, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, textAlign = TextAlign.Center)
                    Text("Находки сразу на Склад ($warehouseCount/20)", color = Color.White, fontSize = 10.sp)
                    Text(
                        text = if (isVip) "👑 VIP-пропуск: охрана свалки не трогает (0% риска)" else "⚠️ Осторожно: охрана патрулирует свалку (30% риск)",
                        color = if (isVip) Color(0xFF69F0AE) else Color(0xFFFFAB40),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(144.dp)
                    .graphicsLayer {
                        scaleX = if (energy > 0) pulse else 1f
                        scaleY = if (energy > 0) pulse else 1f
                    }
                    .shadow(18.dp, CircleShape, ambientColor = Color(0xFFFF6D00))
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            if (energy > 0) listOf(Color(0xFFFFAB00), Color(0xFFFF6D00), Color(0xFFBF360C))
                            else listOf(Color(0xFF455A64), Color(0xFF263238))
                        )
                    )
                    .border(
                        3.dp,
                        Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.85f), Color(0xFFFFD54F).copy(alpha = 0.3f))),
                        CircleShape
                    )
                    .clickable(enabled = energy > 0) { onScavenge() }
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("ИСКАТЬ", color = Color.White, fontWeight = FontWeight.Black, fontSize = 18.sp)
                    Text("-1 ⚡ энергии", color = Color.White.copy(alpha = 0.9f), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }

            JuicyGameButton(
                text = "📺 +1 ⚡ ($adWatchCount/$MAX_DAILY_ENERGY_ADS)",
                onClick = onWatchAdEnergy,
                enabled = canWatchAd,
                topColor = Color(0xFF69F0AE),
                bottomColor = Color(0xFF00C853),
                lipColor = Color(0xFF00602B),
                textColor = Color.Black,
                fontSize = 12.sp,
                modifier = Modifier.fillMaxWidth(0.82f)
            )
        }
    }
}

@Composable
fun WarehouseTabContent(
    warehouse: List<RepairItemInstance>,
    palette: SectorPalette,
    hasFreeWarehouseBenchSlot: Boolean,
    onTakeToWorkbench: (RepairItemInstance) -> Unit,
    onSendToLaptop: (RepairItemInstance) -> Unit,
    onDiscard: (RepairItemInstance) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 70.dp, vertical = 6.dp)) {
        Text("📦 Склад (${warehouse.size}/20)", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
        Text(
            text = if (hasFreeWarehouseBenchSlot) "Свободен 1 отдельный слот на верстаке для ремонта со склада"
            else "⚠️ Слот верстака для склада занят — закончите текущий ремонт",
            color = if (hasFreeWarehouseBenchSlot) Color(0xFF69F0AE) else Color(0xFFFFAB40),
            fontSize = 9.sp
        )
        Spacer(modifier = Modifier.height(6.dp))

        if (warehouse.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                GlassBevelPanel(accentColor = palette.primary) {
                    Text("На складе пусто.\nПоищите артефакты на свалке!", color = Color.LightGray, textAlign = TextAlign.Center, fontSize = 12.sp)
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(warehouse, key = { it.uid }) { item ->
                    val resId = rememberDrawableRes(item.artifact.drawableName)
                    val rarityColor = Color(item.artifact.rarity.colorHex)
                    GlassBevelPanel(
                        accentColor = rarityColor,
                        glassTop = palette.glassTop,
                        glassBottom = palette.glassBottom,
                        contentPadding = PaddingValues(7.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            if (resId != 0) {
                                Image(painter = painterResource(id = resId), contentDescription = null, modifier = Modifier.size(50.dp))
                            }
                            Text(item.artifact.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 10.sp, maxLines = 1)
                            Text("${item.source} • ${item.conditionPercent}%", color = palette.primary, fontSize = 8.sp)
                            Spacer(modifier = Modifier.height(4.dp))
                            JuicyGameButton(
                                text = "На верстак",
                                onClick = { onTakeToWorkbench(item) },
                                enabled = hasFreeWarehouseBenchSlot,
                                topColor = palette.primary,
                                bottomColor = Color(0xFF0091EA),
                                lipColor = Color(0xFF004C8C),
                                textColor = Color.Black,
                                fontSize = 9.sp,
                                height = 28.dp,
                                cornerRadius = 8.dp,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                                JuicyGameButton(
                                    text = "Сайт",
                                    onClick = { onSendToLaptop(item) },
                                    topColor = Color(0xFF69F0AE),
                                    bottomColor = Color(0xFF00C853),
                                    lipColor = Color(0xFF00602B),
                                    textColor = Color.Black,
                                    fontSize = 8.sp,
                                    height = 26.dp,
                                    cornerRadius = 7.dp,
                                    modifier = Modifier.weight(1f)
                                )
                                JuicyGameButton(
                                    text = "Утиль",
                                    onClick = { onDiscard(item) },
                                    topColor = Color(0xFFFF5252),
                                    bottomColor = Color(0xFFD50000),
                                    lipColor = Color(0xFF7F0000),
                                    fontSize = 8.sp,
                                    height = 26.dp,
                                    cornerRadius = 7.dp,
                                    modifier = Modifier.weight(0.9f)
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
fun LaptopStoreScreen(
    locationId: LocationId,
    laptopDrawable: String,
    listings: List<ShopListing>,
    onClose: () -> Unit,
    onUpdatePrice: (Int, Int) -> Unit,
    onRemoveListing: (ShopListing) -> Unit
) {
    val laptopRes = rememberDrawableRes(laptopDrawable)
    val isWinter = locationId == LocationId.WINTER

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        val laptopSize = min(maxWidth, maxHeight * 0.96f)
        val screenWidth = if (isWinter) laptopSize * 0.78f else laptopSize * 0.72f
        val screenHeight = if (isWinter) laptopSize * 0.51f else laptopSize * 0.45f
        val screenOffsetY = if (isWinter) -laptopSize * 0.088f else -laptopSize * 0.085f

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

            Column(
                modifier = Modifier
                    .width(screenWidth)
                    .height(screenHeight)
                    .offset(y = screenOffsetY)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF070D19).copy(alpha = 0.92f))
                    .border(1.dp, Color(0xFF00E5FF).copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 9.dp, vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("🌐 ВИТРИНА ЛАВКИ (${listings.size}/$MAX_SHOP_LISTINGS)", color = Color(0xFF00E5FF), fontWeight = FontWeight.ExtraBold, fontSize = 11.sp)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFFFF1744).copy(alpha = 0.25f))
                            .clickable { onClose() }
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text("✖", color = Color(0xFFFF5252), fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                if (listings.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            "Витрина пуста.\nВыставьте товары со Склада, чтобы привлечь покупателей!",
                            color = Color.LightGray,
                            fontSize = 11.sp,
                            textAlign = TextAlign.Center,
                            lineHeight = 14.sp
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        items(listings.size) { idx ->
                            val item = listings[idx]
                            val artRes = rememberDrawableRes(item.item.artifact.drawableName)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFF111C33), RoundedCornerShape(7.dp))
                                    .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(7.dp))
                                    .padding(horizontal = 6.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (artRes != 0) {
                                    Image(painter = painterResource(id = artRes), contentDescription = null, modifier = Modifier.size(26.dp))
                                }
                                Column(modifier = Modifier.weight(1f).padding(horizontal = 5.dp)) {
                                    Text(item.customTitle, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("Состояние: ${item.item.conditionPercent}%", color = Color(0xFF69F0AE), fontSize = 8.sp)
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .background(Color(0xFF1A2847), RoundedCornerShape(6.dp))
                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = " − ",
                                        color = Color(0xFFFFAB40),
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.clickable { onUpdatePrice(idx, -25) }
                                    )
                                    Text(
                                        text = "${item.askPrice}🪙",
                                        color = Color(0xFFFFD54F),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 3.dp)
                                    )
                                    Text(
                                        text = " + ",
                                        color = Color(0xFF69F0AE),
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.clickable { onUpdatePrice(idx, 25) }
                                    )
                                }
                                Spacer(modifier = Modifier.width(5.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color(0xFF37474F))
                                        .clickable { onRemoveListing(item) }
                                        .padding(horizontal = 6.dp, vertical = 4.dp)
                                ) {
                                    Text("Снять", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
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
fun BuyerRagePoliceDialog(
    client: ClientSpec,
    onGiveSecondChanceAd: () -> Unit,
    onLetCallPolice: () -> Unit
) {
    val clientRes = rememberDrawableRes(client.drawableName)
    Box(
        modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.84f)),
        contentAlignment = Alignment.Center
    ) {
        GlassBevelPanel(
            accentColor = Color(0xFFFF1744),
            glassTop = Color(0xFF3A0D16),
            glassBottom = Color(0xFF180509),
            contentPadding = PaddingValues(16.dp),
            modifier = Modifier.fillMaxWidth(0.86f)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (clientRes != 0) {
                    Image(
                        painter = painterResource(id = clientRes),
                        contentDescription = null,
                        modifier = Modifier.size(96.dp).clip(RoundedCornerShape(14.dp)).border(1.5.dp, Color(0xFFFF5252), RoundedCornerShape(14.dp)),
                        contentScale = ContentScale.Crop
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text("😡 ${client.name} В ЯРОСТИ (3/3)!", color = Color(0xFFFF5252), fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "Покупатель возмущён завышенной ценой, собирается уходить и угрожает вызвать полицию за обман на витрине!",
                    color = Color.White,
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(14.dp))
                JuicyGameButton(
                    text = "Пусть вызывает полицию",
                    onClick = onLetCallPolice,
                    topColor = Color(0xFFFF5252),
                    bottomColor = Color(0xFFD50000),
                    lipColor = Color(0xFF7F0000),
                    fontSize = 11.sp,
                    height = 38.dp,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                JuicyGameButton(
                    text = "📺 Дать второй шанс (За рекламу)",
                    onClick = onGiveSecondChanceAd,
                    topColor = Color(0xFF69F0AE),
                    bottomColor = Color(0xFF00C853),
                    lipColor = Color(0xFF00602B),
                    textColor = Color.Black,
                    fontSize = 11.sp,
                    height = 40.dp,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
fun JunkyardGuardDialog(
    location: LocationSpec,
    onBribeWithAd: () -> Unit,
    onOpenVip: () -> Unit,
    onGuardCallsPolice: () -> Unit
) {
    val guardRes = rememberDrawableRes(location.guardDrawable)
    Box(
        modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.84f)),
        contentAlignment = Alignment.Center
    ) {
        GlassBevelPanel(
            accentColor = Color(0xFFFF9100),
            glassTop = Color(0xFF2E1E0A),
            glassBottom = Color(0xFF140C04),
            contentPadding = PaddingValues(16.dp),
            modifier = Modifier.fillMaxWidth(0.86f)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (guardRes != 0) {
                    Image(
                        painter = painterResource(id = guardRes),
                        contentDescription = null,
                        modifier = Modifier.size(105.dp).clip(RoundedCornerShape(14.dp)).border(1.5.dp, Color(0xFFFF9100), RoundedCornerShape(14.dp)),
                        contentScale = ContentScale.Crop
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text("🚨 СТОЙ! ОХРАНА СВАЛКИ!", color = Color(0xFFFFAB40), fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                Text(location.guardTitle, color = Color(0xFFFFD54F), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "Вы попались на закрытой территории! Охрана уже вызывает полицию. Только VIP-пропуск защищает от проверок на 100%.",
                    color = Color.White,
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(12.dp))
                JuicyGameButton(
                    text = "📺 Договориться с охраной (Реклама)",
                    onClick = onBribeWithAd,
                    topColor = Color(0xFF69F0AE),
                    bottomColor = Color(0xFF00C853),
                    lipColor = Color(0xFF00602B),
                    textColor = Color.Black,
                    fontSize = 11.sp,
                    height = 38.dp,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                JuicyGameButton(
                    text = "👑 Купить VIP-пропуск (100% защита)",
                    onClick = onOpenVip,
                    topColor = Color(0xFFFFD54F),
                    bottomColor = Color(0xFFFFA000),
                    lipColor = Color(0xFF8D5500),
                    textColor = Color.Black,
                    fontSize = 11.sp,
                    height = 38.dp,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                JuicyGameButton(
                    text = "Вызвать полицию (Штраф)",
                    onClick = onGuardCallsPolice,
                    topColor = Color(0xFFFF5252),
                    bottomColor = Color(0xFFD50000),
                    lipColor = Color(0xFF7F0000),
                    fontSize = 11.sp,
                    height = 36.dp,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
fun LocationAndBackgroundScreen(
    currentLocation: LocationSpec,
    currentBg: String,
    palette: SectorPalette,
    playerLevel: Int,
    crystals: Int,
    purchasedBgs: List<String>,
    onSelectLocation: (LocationSpec) -> Unit,
    onSelectOrBuyBg: (String, Int, Boolean) -> Unit
) {
    GlassBevelPanel(
        accentColor = palette.primary,
        glassTop = palette.glassTop,
        glassBottom = palette.glassBottom,
        contentPadding = PaddingValues(10.dp),
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 70.dp, vertical = 6.dp)
    ) {
        Text("🌍 Сектора и интерьеры", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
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
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (active) palette.primary.copy(alpha = 0.28f) else Color.Black.copy(alpha = 0.35f))
                        .border(1.2.dp, if (active) palette.primary else Color.White.copy(alpha = 0.14f), RoundedCornerShape(12.dp))
                        .clickable(enabled = !locked) { onSelectLocation(loc) }
                        .padding(8.dp)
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
        Text("🖼 Интерьеры лавки (открываются по уровню):", color = palette.gold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(6.dp))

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
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(allLocBgs) { (bgName, crystalPrice, reqLevel) ->
                val resId = rememberDrawableRes(bgName)
                val levelUnlocked = playerLevel >= reqLevel
                val owned = levelUnlocked && (crystalPrice == 0 || bgName in purchasedBgs)
                val active = currentBg == bgName
                val isAnim = bgName.contains("_anim_")

                Box(
                    modifier = Modifier
                        .height(78.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .border(2.dp, if (active) palette.primary else Color.White.copy(alpha = 0.2f), RoundedCornerShape(10.dp))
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
                    if (isAnim) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(4.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0xFF00E5FF).copy(alpha = 0.85f))
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                        ) {
                            Text("✨ LIVE", color = Color.Black, fontSize = 8.sp, fontWeight = FontWeight.Black)
                        }
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .background(Color.Black.copy(alpha = 0.78f))
                            .padding(3.dp),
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
fun LeaderboardScreen(playerLevel: Int, palette: SectorPalette, stats: GameStatistics) {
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

    GlassBevelPanel(
        accentColor = palette.gold,
        glassTop = palette.glassTop,
        glassBottom = palette.glassBottom,
        contentPadding = PaddingValues(10.dp),
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 70.dp, vertical = 6.dp)
    ) {
        Text("🏆 Топ мастеров галактики", color = palette.gold, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
        Text("Рейтинг: Уровень • Восстановлено • Сделки", color = Color.LightGray, fontSize = 9.sp)
        Spacer(modifier = Modifier.height(8.dp))

        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(rivals) { row ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            if (row.isPlayer) palette.primary.copy(alpha = 0.28f) else Color.Black.copy(alpha = 0.35f),
                            RoundedCornerShape(10.dp)
                        )
                        .border(
                            1.dp,
                            if (row.isPlayer) palette.primary else Color.White.copy(alpha = 0.08f),
                            RoundedCornerShape(10.dp)
                        )
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("#${row.rank} ${row.name}", color = if (row.isPlayer) palette.primary else Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        Text("Починено: ${row.restored} • Сделок: ${row.deals}", color = Color.LightGray, fontSize = 9.sp)
                    }
                    Text("Ур. ${row.level}", color = palette.gold, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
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
    palette: SectorPalette,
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

    GlassBevelPanel(
        accentColor = palette.primary,
        glassTop = palette.glassTop,
        glassBottom = palette.glassBottom,
        contentPadding = PaddingValues(10.dp),
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 70.dp, vertical = 6.dp)
    ) {
        Text("📊 Статистика мастерской", color = palette.primary, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
        Spacer(modifier = Modifier.height(8.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            items(rows) { (label, value) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.Black.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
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
    palette: SectorPalette,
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

    GlassBevelPanel(
        accentColor = palette.gold,
        glassTop = palette.glassTop,
        glassBottom = palette.glassBottom,
        contentPadding = PaddingValues(10.dp),
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 70.dp, vertical = 6.dp)
    ) {
        Text("📖 Кодекс коллекции: $globalPct%", color = palette.gold, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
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
            Text("Сектор: $locPct%", color = palette.primary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Row {
                TextButton(onClick = { showCharacters = false }, contentPadding = PaddingValues(4.dp)) {
                    Text("Вещи (${locArts.size})", color = if (!showCharacters) palette.gold else Color.Gray, fontSize = 10.sp)
                }
                TextButton(onClick = { showCharacters = true }, contentPadding = PaddingValues(4.dp)) {
                    Text("Гости (${locClients.size})", color = if (showCharacters) palette.gold else Color.Gray, fontSize = 10.sp)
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
                    val rarityColor = if (isOpen) Color(art.rarity.colorHex) else Color.DarkGray
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .background(Color.Black.copy(alpha = 0.38f), RoundedCornerShape(10.dp))
                            .border(1.dp, rarityColor.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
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
                            .background(Color.Black.copy(alpha = 0.38f), RoundedCornerShape(10.dp))
                            .border(1.dp, if (isOpen) palette.primary.copy(alpha = 0.45f) else Color.DarkGray, RoundedCornerShape(10.dp))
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
        modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.84f)),
        contentAlignment = Alignment.Center
    ) {
        GlassBevelPanel(
            accentColor = Color(0xFFFF1744),
            glassTop = Color(0xFF380A0A),
            glassBottom = Color(0xFF160404),
            contentPadding = PaddingValues(16.dp),
            modifier = Modifier.fillMaxWidth(0.86f)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (copRes != 0) {
                    Image(painter = painterResource(id = copRes), contentDescription = null, modifier = Modifier.size(110.dp))
                }
                Text("🚨 ${location.policeTitle}", color = Color(0xFFFF5252), fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "Поступила жалоба! Оплатите штраф $fineAmount 🪙 или уладьте вопрос с патрулём.",
                    color = Color.White,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(14.dp))
                JuicyGameButton(
                    text = "Оплатить штраф ($fineAmount 🪙)",
                    onClick = onPayFine,
                    enabled = canPay,
                    topColor = Color(0xFFFF5252),
                    bottomColor = Color(0xFFD50000),
                    lipColor = Color(0xFF7F0000),
                    fontSize = 11.sp,
                    height = 38.dp,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                JuicyGameButton(
                    text = "📺 Договориться (За рекламу)",
                    onClick = onWatchAdEscape,
                    topColor = Color(0xFF69F0AE),
                    bottomColor = Color(0xFF00C853),
                    lipColor = Color(0xFF00602B),
                    textColor = Color.Black,
                    fontSize = 11.sp,
                    height = 40.dp,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
fun VipStarterModal(
    isVipAlready: Boolean,
    onPurchaseVip: () -> Unit,
    onClose: () -> Unit
) {
    Box(
        modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.82f)),
        contentAlignment = Alignment.Center
    ) {
        GlassBevelPanel(
            accentColor = Color(0xFFFFD54F),
            glassTop = Color(0xFF2B210E),
            glassBottom = Color(0xFF120D05),
            contentPadding = PaddingValues(18.dp),
            modifier = Modifier.fillMaxWidth(0.86f)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("👑 VIP-СТАТУС МАСТЕРА", color = Color(0xFFFFD54F), fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    "• Отключение рекламы между уровнями\n" +
                        "• 100% иммунитет от охраны на всех свалках\n" +
                        "• Максимум энергии навсегда: 15 ⚡ (реген каждые 4 мин)\n" +
                        "• Стартовый бонус: +150 💎 кристаллов и +6000 🪙 кредитов",
                    color = Color.White,
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                )
                Spacer(modifier = Modifier.height(14.dp))
                JuicyGameButton(
                    text = if (isVipAlready) "👑 VIP уже активен (Тест-бонус)" else "Купить VIP • 199 ₽",
                    onClick = onPurchaseVip,
                    topColor = Color(0xFFFFD54F),
                    bottomColor = Color(0xFFFFA000),
                    lipColor = Color(0xFF8D5500),
                    textColor = Color.Black,
                    fontSize = 13.sp,
                    height = 44.dp,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                JuicyGameButton(
                    text = "Закрыть",
                    onClick = onClose,
                    topColor = Color(0xFF455A64),
                    bottomColor = Color(0xFF263238),
                    lipColor = Color(0xFF102027),
                    fontSize = 11.sp,
                    height = 36.dp,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
fun BottomNavigationPanel(
    activeScreen: String,
    palette: SectorPalette,
    onTabSelect: (String) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(16.dp, RoundedCornerShape(22.dp))
                .clip(RoundedCornerShape(22.dp))
                .background(Brush.verticalGradient(listOf(palette.glassTop, palette.glassBottom)))
                .border(
                    1.2.dp,
                    Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.38f), palette.primary.copy(alpha = 0.38f))),
                    RoundedCornerShape(22.dp)
                )
                .padding(horizontal = 6.dp, vertical = 5.dp),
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
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (selected) Brush.verticalGradient(
                                listOf(palette.primary.copy(alpha = 0.32f), palette.secondary.copy(alpha = 0.18f))
                            ) else Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                        )
                        .border(
                            width = if (selected) 1.dp else 0.dp,
                            color = if (selected) palette.primary.copy(alpha = 0.75f) else Color.Transparent,
                            shape = RoundedCornerShape(14.dp)
                        )
                        .clickable { onTabSelect(id) }
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(icon, fontSize = if (selected) 18.sp else 16.sp)
                    Text(
                        text = id,
                        color = if (selected) Color.White else Color.LightGray.copy(alpha = 0.72f),
                        fontSize = 9.sp,
                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium
                    )
                }
            }
        }
    }
}
