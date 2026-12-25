package com.marchik60.galacticpawnshop

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import kotlin.random.Random

data class GameState(
    val credits: Int = 1500,
    val crystals: Int = 15,
    val level: Int = 1,
    val exp: Int = 0,
    val energy: Int = 5,
    val maxEnergy: Int = 5,
    val isVip: Boolean = false,
    val currentLocationId: LocationId = LocationId.SPACE,
    val soundEnabled: Boolean = true,
    val animatedBg: Boolean = true,
    val inventory: List<RepairItemInstance> = emptyList(),
    val listings: List<ShopListing> = emptyList(),
    val visitors: List<HallVisitor> = emptyList(),
    val ownedTools: List<OwnedToolState> = emptyList(),
    val selectedToolByDamage: Map<DamageType, String> = emptyMap(),
    val lastActiveTimestamp: Long = System.currentTimeMillis()
)

private object GameStateRepository {
    private const val PREF_NAME = "galactic_pawnshop_state_v7"

    fun load(context: Context, prefsStorage: GamePrefsStorage): GameState {
        val sp = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val locId = runCatching {
            LocationId.valueOf(sp.getString("location_id", LocationId.SPACE.name) ?: LocationId.SPACE.name)
        }.getOrDefault(LocationId.SPACE)

        val invList = mutableListOf<RepairItemInstance>()
        runCatching {
            val arr = JSONArray(sp.getString("inventory_json", "[]") ?: "[]")
            for (i in 0 until arr.length()) {
                parseRepairItem(arr.getJSONObject(i))?.let { invList.add(it) }
            }
        }

        val shopListings = mutableListOf<ShopListing>()
        runCatching {
            val arr = JSONArray(sp.getString("listings_json", "[]") ?: "[]")
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val item = parseRepairItem(obj.getJSONObject("item")) ?: continue
                shopListings.add(
                    ShopListing(
                        uid = obj.optString("uid", UUID.randomUUID().toString()),
                        item = item,
                        customTitle = obj.optString("customTitle", item.artifact.name),
                        askPrice = obj.optInt("askPrice", item.artifact.baseValue)
                    )
                )
            }
        }

        val toolsList = mutableListOf<OwnedToolState>()
        runCatching {
            val arr = JSONArray(sp.getString("tools_json", "[]") ?: "[]")
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val specId = obj.getString("id")
                val spec = GameCatalog.allTools.firstOrNull { it.id == specId } ?: continue
                toolsList.add(OwnedToolState(spec = spec, durability = obj.optInt("durability", spec.maxDurability)))
            }
        }

        val selectedMap = mutableMapOf<DamageType, String>()
        runCatching {
            val obj = JSONObject(sp.getString("selected_tools_json", "{}") ?: "{}")
            DamageType.entries.forEach { dmg ->
                if (obj.has(dmg.name)) selectedMap[dmg] = obj.getString(dmg.name)
            }
        }

        return GameState(
            credits = prefsStorage.credits,
            crystals = prefsStorage.crystals,
            level = prefsStorage.level,
            exp = prefsStorage.exp,
            energy = prefsStorage.energy,
            maxEnergy = prefsStorage.maxEnergy,
            isVip = prefsStorage.isVip,
            currentLocationId = locId,
            soundEnabled = prefsStorage.soundEnabled,
            animatedBg = sp.getBoolean("animated_bg", true),
            inventory = invList,
            listings = shopListings,
            visitors = emptyList(),
            ownedTools = toolsList,
            selectedToolByDamage = selectedMap,
            lastActiveTimestamp = sp.getLong("last_active_ts", System.currentTimeMillis())
        )
    }

    fun save(context: Context, prefsStorage: GamePrefsStorage, state: GameState) {
        prefsStorage.credits = state.credits
        prefsStorage.crystals = state.crystals
        prefsStorage.level = state.level
        prefsStorage.exp = state.exp
        prefsStorage.energy = state.energy
        prefsStorage.maxEnergy = state.maxEnergy
        prefsStorage.isVip = state.isVip
        prefsStorage.soundEnabled = state.soundEnabled

        val invArr = JSONArray()
        state.inventory.forEach { invArr.put(serializeRepairItem(it)) }

        val listArr = JSONArray()
        state.listings.forEach { l ->
            listArr.put(
                JSONObject().apply {
                    put("uid", l.uid)
                    put("item", serializeRepairItem(l.item))
                    put("customTitle", l.customTitle)
                    put("askPrice", l.askPrice)
                }
            )
        }

        val toolsArr = JSONArray()
        state.ownedTools.forEach { t ->
            toolsArr.put(
                JSONObject().apply {
                    put("id", t.spec.id)
                    put("durability", t.durability)
                }
            )
        }

        val selObj = JSONObject()
        state.selectedToolByDamage.forEach { (k, v) -> selObj.put(k.name, v) }

        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit()
            .putString("location_id", state.currentLocationId.name)
            .putBoolean("animated_bg", state.animatedBg)
            .putString("inventory_json", invArr.toString())
            .putString("listings_json", listArr.toString())
            .putString("tools_json", toolsArr.toString())
            .putString("selected_tools_json", selObj.toString())
            .putLong("last_active_ts", state.lastActiveTimestamp)
            .apply()
    }

    fun reset(context: Context, prefsStorage: GamePrefsStorage): GameState {
        val fresh = GameState()
        save(context, prefsStorage, fresh)
        return fresh
    }

    private fun serializeRepairItem(item: RepairItemInstance): JSONObject = JSONObject().apply {
        put("uid", item.uid)
        put("artifactId", item.artifact.id)
        put("conditionPercent", item.conditionPercent)
        put("activeDamage", item.activeDamage.name)
        put("secondaryPending", item.secondaryPending?.name ?: "")
        put("usedHackJob", item.usedHackJob)
        put("isCompleted", item.isCompleted)
        put("source", item.source)
    }

    private fun parseRepairItem(obj: JSONObject): RepairItemInstance? {
        val artId = obj.optString("artifactId")
        val art = GameCatalog.allArtifacts.firstOrNull { it.id == artId } ?: return null
        val activeDmg = runCatching {
            DamageType.valueOf(obj.optString("activeDamage", art.primaryDamage.name))
        }.getOrDefault(art.primaryDamage)
        val secStr = obj.optString("secondaryPending", "")
        val secDmg = if (secStr.isBlank()) null else runCatching { DamageType.valueOf(secStr) }.getOrNull()
        return RepairItemInstance(
            uid = obj.optString("uid", UUID.randomUUID().toString()),
            artifact = art,
            conditionPercent = obj.optInt("conditionPercent", 40),
            activeDamage = activeDmg,
            secondaryPending = secDmg,
            usedHackJob = obj.optBoolean("usedHackJob", false),
            isCompleted = obj.optBoolean("isCompleted", false),
            source = obj.optString("source", "Клиент")
        )
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Color(0xFF00E5FF),
                    secondary = Color(0xFFFFD54F),
                    background = Color(0xFF050812),
                    surface = Color(0xFF0D1426)
                )
            ) {
                GalacticPawnshopApp()
            }
        }
    }
}

@Composable
fun GalacticPawnshopApp() {
    val context = LocalContext.current
    val prefsStorage = remember { GamePrefsStorage(context) }
    val dailyManager = remember { DailyRewardManager(context) }
    val soundHelper = remember { SoundFeedbackHelper() }

    DisposableEffect(Unit) {
        onDispose { soundHelper.release() }
    }

    var state by remember { mutableStateOf(GameStateRepository.load(context, prefsStorage)) }
    var dailyState by remember { mutableStateOf(dailyManager.getState()) }

    fun updateState(transform: (GameState) -> GameState) {
        val next = transform(state)
        state = next
        GameStateRepository.save(context, prefsStorage, next)
    }

    var showSplash by remember { mutableStateOf(true) }
    var activeTab by remember { mutableStateOf(MainTab.SHOP) }

    // Модальные окна
    var showBank by remember { mutableStateOf(false) }
    var showSectors by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showScavenge by remember { mutableStateOf(false) }
    var policeReason by remember { mutableStateOf<PoliceViolationReason?>(null) }
    var interstitialBanner by remember { mutableStateOf<String?>(null) }
    var offlineReport by remember { mutableStateOf<Pair<Long, Int>?>(null) }

    // Выставление на витрину и карточки клиентов
    var listingCandidate by remember { mutableStateOf<RepairItemInstance?>(null) }
    var activePopupVisitor by remember { mutableStateOf<HallVisitor?>(null) }
    var lastSpottedVisitorId by remember { mutableStateOf<String?>(null) }

    // Выбранный предмет в мастерской и ремонт инструмента
    var selectedWorkshopUid by remember { mutableStateOf<String?>(null) }
    var repairingToolState by remember { mutableStateOf<OwnedToolState?>(null) }
    var revisionKey by remember { mutableIntStateOf(0) }

    // Анимации, перелёты и всплывающие награды
    var flightTargetSector by remember { mutableStateOf<LocationSpec?>(null) }
    var floatingEvents by remember { mutableStateOf<List<FloatingRewardEvent>>(emptyList()) }
    var visualBurst by remember { mutableStateOf<VisualJuiceBurst?>(null) }

    fun triggerFloating(text: String, color: Color, isGold: Boolean = false, isAlert: Boolean = false) {
        val id = System.nanoTime()
        floatingEvents = floatingEvents + FloatingRewardEvent(id, text, color)
        visualBurst = VisualJuiceBurst(id = id, isGold = isGold, isAlert = isAlert, accentColor = color)
    }

    fun addExp(cur: GameState, gain: Int): GameState {
        var lvl = cur.level
        var xp = cur.exp + gain
        var needed = EconomyBalance.expNeededForLevel(lvl)
        while (xp >= needed) {
            xp -= needed
            lvl += 1
            needed = EconomyBalance.expNeededForLevel(lvl)
        }
        return cur.copy(level = lvl, exp = xp)
    }

    fun createRandomVisitor(currentState: GameState): HallVisitor {
        val pool = GameCatalog.allArtifacts
            .filter { it.locationId == currentState.currentLocationId && !it.junkyardOnly }
            .ifEmpty { GameCatalog.spaceArtifacts.filter { !it.junkyardOnly } }
        val art = pool.random()
        val clients = GameCatalog.allClients
            .filter { it.locationId == currentState.currentLocationId }
            .ifEmpty { GameCatalog.spaceClients }
        val client = clients.random()
        val isSeller = currentState.listings.isEmpty() || Random.nextFloat() < 0.72f

        return if (isSeller) {
            val hasSecond = art.secondaryDamage != null && Random.nextBoolean()
            val startCond = (32 + Random.nextInt(38)).coerceIn(25, 75)
            val instance = RepairItemInstance(
                uid = UUID.randomUUID().toString(),
                artifact = art,
                conditionPercent = startCond,
                activeDamage = art.primaryDamage,
                secondaryPending = if (hasSecond) art.secondaryDamage else null,
                usedHackJob = false,
                isCompleted = false,
                source = client.name
            )
            val baseAsk = (art.baseValue * (0.34f + Random.nextFloat() * 0.22f)).toInt().coerceAtLeast(25)
            HallVisitor(
                uid = UUID.randomUUID().toString(),
                type = VisitorType.REPAIR_ORDER,
                client = client,
                repairItem = instance,
                minBudget = (baseAsk * 0.85f).toInt().coerceAtLeast(20),
                maxBudget = (baseAsk * 1.15f).toInt().coerceAtLeast(30)
            )
        } else {
            val targetListing = currentState.listings.random()
            val mult = when (client.trait) {
                "Щедрый" -> 1.15f
                "Честный" -> 1.05f
                "Обычный" -> 0.96f
                "Скупой" -> 0.88f
                "Подозрительный" -> 0.84f
                else -> 0.96f
            }
            val bid = (targetListing.askPrice * mult).toInt().coerceAtLeast(20)
            HallVisitor(
                uid = UUID.randomUUID().toString(),
                type = VisitorType.SHOP_BUYER,
                client = client,
                targetListingUid = targetListing.uid,
                targetItemName = targetListing.customTitle,
                buyerOfferPrice = bid
            )
        }
    }

    // Проверка оффлайн-дохода при запуске
    LaunchedEffect(Unit) {
        val now = System.currentTimeMillis()
        val elapsedSec = ((now - state.lastActiveTimestamp) / 1000L).coerceIn(0L, EconomyBalance.MAX_OFFLINE_SECONDS)
        if (elapsedSec >= 60L && state.listings.isNotEmpty()) {
            val avgPrice = state.listings.map { it.askPrice }.average().toInt()
            val earned = ((elapsedSec / 60L) * (avgPrice * 0.08f)).toInt().coerceAtLeast(15)
            offlineReport = elapsedSec to earned
            updateState { it.copy(credits = it.credits + earned, lastActiveTimestamp = now) }
        } else {
            updateState { it.copy(lastActiveTimestamp = now) }
        }
    }

    // Главный 1-секундный тик игры (энергия, спавн гостей, витрина)
    LaunchedEffect(showSplash) {
        if (showSplash) return@LaunchedEffect
        var secCounter = 0
        while (true) {
            delay(1000L)
            secCounter++
            var autoSoldNotice: Pair<String, Int>? = null
            var hackPoliceNotice = false

            updateState { cur ->
                val newEnergy = if (secCounter % 4 == 0 && cur.energy < cur.maxEnergy) {
                    (cur.energy + 1).coerceAtMost(cur.maxEnergy)
                } else cur.energy

                val updatedVisitors = cur.visitors.toMutableList()
                val maxVis = EconomyBalance.getMaxVisitors(cur.isVip)
                if (updatedVisitors.size < maxVis && (updatedVisitors.isEmpty() || secCounter % 8 == 0)) {
                    updatedVisitors.add(createRandomVisitor(cur))
                } else if (updatedVisitors.isNotEmpty() && secCounter % 45 == 0) {
                    updatedVisitors.removeAt(0)
                }

                var newCredits = cur.credits
                val updatedListings = cur.listings.toMutableList()
                if (secCounter % 14 == 0 && updatedListings.isNotEmpty()) {
                    val soldIdx = Random.nextInt(updatedListings.size)
                    val sold = updatedListings[soldIdx]
                    val est = EconomyBalance.estimateArtifactValue(sold.item)
                    val ratio = sold.askPrice.toFloat() / est.coerceAtLeast(1)
                    val buyChance = when {
                        ratio <= 1.0f -> 0.85f
                        ratio <= 1.25f -> 0.55f
                        ratio <= 1.45f -> 0.25f
                        else -> 0.05f
                    }
                    if (Random.nextFloat() < buyChance) {
                        updatedListings.removeAt(soldIdx)
                        newCredits += sold.askPrice
                        autoSoldNotice = sold.customTitle to sold.askPrice
                        if (sold.item.usedHackJob && Random.nextFloat() < 0.35f) {
                            hackPoliceNotice = true
                        }
                    }
                }

                cur.copy(
                    energy = newEnergy,
                    credits = newCredits,
                    visitors = updatedVisitors,
                    listings = updatedListings,
                    lastActiveTimestamp = System.currentTimeMillis()
                )
            }

            autoSoldNotice?.let { (name, price) ->
                soundHelper.playCoin(state.soundEnabled)
                triggerFloating("Витрина: $name +$price Cr", Color(0xFFFFD54F), isGold = true)
            }
            if (hackPoliceNotice && policeReason == null) {
                soundHelper.playAlarm(state.soundEnabled)
                policeReason = PoliceViolationReason.HACK_JOB_REPORT
            }
        }
    }

    // Авто-всплытие карточки при входе первого/нового клиента
    LaunchedEffect(state.visitors.firstOrNull()?.uid, activeTab, showSplash) {
        val first = state.visitors.firstOrNull()
        if (!showSplash && activeTab == MainTab.SHOP && first != null && first.uid != lastSpottedVisitorId && activePopupVisitor == null) {
            lastSpottedVisitorId = first.uid
            activePopupVisitor = first
        }
    }

    // Синхронизация выбранного артефакта в мастерской
    LaunchedEffect(state.inventory) {
        val valid = state.inventory.any { it.uid == selectedWorkshopUid }
        if (!valid) {
            selectedWorkshopUid = state.inventory.firstOrNull { !it.isCompleted }?.uid
                ?: state.inventory.firstOrNull()?.uid
        }
    }

    if (showSplash) {
        SplashIntroScreen(onFinished = { showSplash = false })
        return
    }

    val currentLocation = GameCatalog.locations.firstOrNull { it.id == state.currentLocationId }
        ?: GameCatalog.locations.first()
    val maxSlots = EconomyBalance.getMaxWarehouseSlots(state.isVip)
    val maxListings = EconomyBalance.getMaxShopListings(state.isVip)
    val brokenToolsCount = state.ownedTools.count { !it.spec.isInfinite && it.durability <= 0 }
    val uncompletedItemsCount = state.inventory.count { !it.isCompleted }

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedSectorBackground(
            bgName = currentLocation.regularBgs.firstOrNull() ?: getLocationCardDrawable(state.currentLocationId),
            locationId = state.currentLocationId,
            isAnimatedBg = state.animatedBg
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
        ) {
            TopHudBar(
                state = state,
                location = currentLocation,
                floatingEvents = floatingEvents,
                onDismissFloating = { id -> floatingEvents = floatingEvents.filterNot { it.id == id } },
                onOpenBank = { showBank = true },
                onOpenSectors = { showSectors = true },
                onOpenSettings = { showSettings = true }
            )

            Box(modifier = Modifier.weight(1f)) {
                when (activeTab) {
                    MainTab.SHOP -> {
                        ShopHallTab(
                            state = state,
                            location = currentLocation,
                            maxSlots = maxSlots,
                            maxListings = maxListings,
                            onVisitorDeal = { visitor, finalPrice ->
                                val isSeller = visitor.type == VisitorType.REPAIR_ORDER
                                if (isSeller && visitor.repairItem != null) {
                                    if (state.credits < finalPrice) {
                                        triggerFloating("Недостаточно кредитов!", Color(0xFFFF5252))
                                    } else if (state.inventory.size >= maxSlots) {
                                        triggerFloating("Склад переполнен!", Color(0xFFFF5252))
                                    } else {
                                        soundHelper.playCoin(state.soundEnabled)
                                        triggerFloating("Куплено: -$finalPrice Cr", Color(0xFF00E5FF))
                                        updateState { cur ->
                                            addExp(
                                                cur.copy(
                                                    credits = cur.credits - finalPrice,
                                                    inventory = cur.inventory + visitor.repairItem,
                                                    visitors = cur.visitors.filterNot { it.uid == visitor.uid }
                                                ),
                                                gain = 18
                                            )
                                        }
                                        activePopupVisitor = null
                                    }
                                } else if (!isSeller && visitor.targetListingUid != null) {
                                    val listing = state.listings.firstOrNull { it.uid == visitor.targetListingUid }
                                    if (listing != null) {
                                        soundHelper.playCoin(state.soundEnabled)
                                        triggerFloating("Продано: +$finalPrice Cr", Color(0xFFFFD54F), isGold = true)
                                        updateState { cur ->
                                            addExp(
                                                cur.copy(
                                                    credits = cur.credits + finalPrice,
                                                    listings = cur.listings.filterNot { it.uid == listing.uid },
                                                    visitors = cur.visitors.filterNot { it.uid == visitor.uid }
                                                ),
                                                gain = 28
                                            )
                                        }
                                        activePopupVisitor = null
                                        if (listing.item.usedHackJob && Random.nextFloat() < 0.45f) {
                                            soundHelper.playAlarm(state.soundEnabled)
                                            policeReason = PoliceViolationReason.HACK_JOB_REPORT
                                        }
                                    }
                                }
                            },
                            onVisitorLeave = { visitor, angry ->
                                updateState { cur ->
                                    cur.copy(visitors = cur.visitors.filterNot { it.uid == visitor.uid })
                                }
                                activePopupVisitor = null
                                if (angry && Random.nextFloat() < 0.35f) {
                                    soundHelper.playAlarm(state.soundEnabled)
                                    policeReason = PoliceViolationReason.BUYER_RAGE_CALL
                                }
                            },
                            onRemoveListing = { listing ->
                                if (state.inventory.size >= maxSlots) {
                                    triggerFloating("Освободите место на складе!", Color(0xFFFF5252))
                                } else {
                                    updateState { cur ->
                                        cur.copy(
                                            listings = cur.listings.filterNot { it.uid == listing.uid },
                                            inventory = cur.inventory + listing.item
                                        )
                                    }
                                }
                            },
                            onSelectForWorkshop = { item ->
                                selectedWorkshopUid = item.uid
                                activeTab = MainTab.WORKSHOP
                            },
                            onOpenListDialog = { item -> listingCandidate = item },
                            onQuickScrap = { item ->
                                val scrapGain = (item.artifact.baseValue * 0.25f).toInt().coerceAtLeast(15)
                                soundHelper.playCoin(state.soundEnabled)
                                triggerFloating("Утиль: +$scrapGain Cr", Color(0xFFFFD54F), isGold = true)
                                updateState { cur ->
                                    cur.copy(
                                        credits = cur.credits + scrapGain,
                                        inventory = cur.inventory.filterNot { it.uid == item.uid }
                                    )
                                }
                            },
                            onOpenScavenge = {
                                if (state.energy < 2) {
                                    triggerFloating("Мало энергии! Нужно 2 ⚡", Color(0xFFFF5252))
                                } else {
                                    updateState { it.copy(energy = (it.energy - 2).coerceAtLeast(0)) }
                                    showScavenge = true
                                }
                            },
                            onBuyEnergyWithCredits = {
                                if (state.credits >= EconomyBalance.ENERGY_COST_PER_CR && state.energy < state.maxEnergy) {
                                    soundHelper.playSuccess(state.soundEnabled)
                                    updateState {
                                        it.copy(
                                            credits = it.credits - EconomyBalance.ENERGY_COST_PER_CR,
                                            energy = (it.energy + 3).coerceAtMost(it.maxEnergy)
                                        )
                                    }
                                }
                            },
                            onWatchEnergyAd = {
                                AdMediationStub.showRewardedAd(context, "energy_refill") {
                                    soundHelper.playSuccess(state.soundEnabled)
                                    triggerFloating("+5 Энергии ⚡", Color(0xFF00E5FF))
                                    updateState {
                                        it.copy(energy = (it.energy + 5).coerceAtMost(it.maxEnergy))
                                    }
                                }
                            }
                        )
                    }

                    MainTab.WORKSHOP -> {
                        val selectedItem = state.inventory.firstOrNull { it.uid == selectedWorkshopUid }
                            ?: state.inventory.firstOrNull()
                        val reqDamage = selectedItem?.activeDamage ?: DamageType.DUST
                        val currentToolId = state.selectedToolByDamage[reqDamage]
                            ?: GameCatalog.getHackToolFor(reqDamage, state.currentLocationId).id

                        WorkshopTab(
                            state = state,
                            location = currentLocation,
                            selectedItem = selectedItem,
                            selectedToolId = currentToolId,
                            revisionKey = revisionKey,
                            onSelectItem = { uid -> selectedWorkshopUid = uid },
                            onSelectTool = { dmg, toolId ->
                                updateState { cur ->
                                    cur.copy(selectedToolByDamage = cur.selectedToolByDamage + (dmg to toolId))
                                }
                            },
                            onProgressStep = { itemUid, speedMult ->
                                val item = state.inventory.firstOrNull { it.uid == itemUid } ?: return@WorkshopTab
                                val dmg = item.activeDamage
                                val chosenId = state.selectedToolByDamage[dmg]
                                    ?: GameCatalog.getHackToolFor(dmg, state.currentLocationId).id
                                val isHack = chosenId.startsWith("hack_")

                                updateState { cur ->
                                    val nextTools = cur.ownedTools.map { owned ->
                                        if (owned.spec.id == chosenId && !owned.spec.isInfinite && owned.durability > 0) {
                                            owned.copy(durability = (owned.durability - 1).coerceAtLeast(0))
                                        } else owned
                                    }
                                    val deltaCond = (4 * speedMult).toInt().coerceAtLeast(2)
                                    val nextInv = cur.inventory.map { inv ->
                                        if (inv.uid == itemUid && !inv.isCompleted) {
                                            inv.copy(
                                                conditionPercent = (inv.conditionPercent + deltaCond).coerceAtMost(99),
                                                usedHackJob = inv.usedHackJob || isHack
                                            )
                                        } else inv
                                    }
                                    cur.copy(ownedTools = nextTools, inventory = nextInv)
                                }
                            },
                            onStageComplete = { itemUid ->
                                val item = state.inventory.firstOrNull { it.uid == itemUid } ?: return@WorkshopTab
                                val dmg = item.activeDamage
                                val chosenId = state.selectedToolByDamage[dmg]
                                    ?: GameCatalog.getHackToolFor(dmg, state.currentLocationId).id
                                val isHack = chosenId.startsWith("hack_")
                                val nextStageDamage = item.secondaryPending
                                val allDone = nextStageDamage == null

                                soundHelper.playSuccess(state.soundEnabled)
                                revisionKey++

                                if (allDone) {
                                    triggerFloating("Артефакт отреставрирован! +35 XP", Color(0xFF69F0AE))
                                } else {
                                    triggerFloating("Этап завершён!", Color(0xFF00E5FF))
                                }

                                updateState { cur ->
                                    val nextInv = cur.inventory.map { inv ->
                                        if (inv.uid == itemUid) {
                                            inv.copy(
                                                conditionPercent = if (allDone) 100 else (inv.conditionPercent + 15).coerceAtMost(95),
                                                activeDamage = nextStageDamage ?: inv.activeDamage,
                                                secondaryPending = null,
                                                usedHackJob = inv.usedHackJob || isHack,
                                                isCompleted = allDone
                                            )
                                        } else inv
                                    }
                                    addExp(cur.copy(inventory = nextInv), if (allDone) 35 else 12)
                                }
                            },
                            onOpenToolRepair = { owned -> repairingToolState = owned },
                            onGoToToolsTab = { activeTab = MainTab.TOOLS }
                        )
                    }

                    MainTab.TOOLS -> {
                        ToolsCatalogTab(
                            state = state,
                            onBuyTool = { spec ->
                                val alreadyOwned = state.ownedTools.any { it.spec.id == spec.id }
                                if (alreadyOwned) return@ToolsCatalogTab

                                val canAfford = if (spec.costCrystals > 0) state.crystals >= spec.costCrystals
                                else state.credits >= spec.costCredits

                                if (!canAfford) {
                                    triggerFloating("Недостаточно средств!", Color(0xFFFF5252))
                                    return@ToolsCatalogTab
                                }

                                soundHelper.playCoin(state.soundEnabled)
                                triggerFloating("Куплен: ${spec.name}", Color(0xFF69F0AE))
                                updateState { cur ->
                                    val newOwned = OwnedToolState(spec = spec, durability = spec.maxDurability)
                                    cur.copy(
                                        credits = if (spec.costCrystals == 0) cur.credits - spec.costCredits else cur.credits,
                                        crystals = if (spec.costCrystals > 0) cur.crystals - spec.costCrystals else cur.crystals,
                                        ownedTools = cur.ownedTools + newOwned,
                                        selectedToolByDamage = cur.selectedToolByDamage + (spec.damageType to spec.id)
                                    )
                                }
                            },
                            onOpenToolRepair = { owned -> repairingToolState = owned }
                        )
                    }
                }
            }

            BottomNavBar(
                activeTab = activeTab,
                workshopBadge = uncompletedItemsCount,
                toolsBadge = brokenToolsCount,
                onSelectTab = { activeTab = it }
            )
        }

        // Частицы наград
        RewardParticleBurstOverlay(burst = visualBurst)

        // Всплывающая карточка гостя
        activePopupVisitor?.let { vis ->
            val currentVis = state.visitors.firstOrNull { it.uid == vis.uid }
            if (currentVis != null) {
                IncomingVisitorPopupDialog(
                    visitor = currentVis,
                    isVip = state.isVip,
                    onDeal = { price ->
                        val isSeller = currentVis.type == VisitorType.REPAIR_ORDER
                        if (isSeller && currentVis.repairItem != null) {
                            if (state.credits < price) {
                                triggerFloating("Недостаточно кредитов!", Color(0xFFFF5252))
                            } else if (state.inventory.size >= maxSlots) {
                                triggerFloating("Склад переполнен!", Color(0xFFFF5252))
                            } else {
                                soundHelper.playCoin(state.soundEnabled)
                                triggerFloating("Сделка: -$price Cr", Color(0xFF00E5FF))
                                updateState { cur ->
                                    addExp(
                                        cur.copy(
                                            credits = cur.credits - price,
                                            inventory = cur.inventory + currentVis.repairItem,
                                            visitors = cur.visitors.filterNot { it.uid == currentVis.uid }
                                        ),
                                        18
                                    )
                                }
                                activePopupVisitor = null
                            }
                        } else if (!isSeller && currentVis.targetListingUid != null) {
                            val listing = state.listings.firstOrNull { it.uid == currentVis.targetListingUid }
                            if (listing != null) {
                                soundHelper.playCoin(state.soundEnabled)
                                triggerFloating("Продано: +$price Cr", Color(0xFFFFD54F), isGold = true)
                                updateState { cur ->
                                    addExp(
                                        cur.copy(
                                            credits = cur.credits + price,
                                            listings = cur.listings.filterNot { it.uid == listing.uid },
                                            visitors = cur.visitors.filterNot { it.uid == currentVis.uid }
                                        ),
                                        28
                                    )
                                }
                                activePopupVisitor = null
                            }
                        }
                    },
                    onReject = { angry ->
                        updateState { cur ->
                            cur.copy(visitors = cur.visitors.filterNot { it.uid == currentVis.uid })
                        }
                        activePopupVisitor = null
                        if (angry && Random.nextFloat() < 0.35f) {
                            soundHelper.playAlarm(state.soundEnabled)
                            policeReason = PoliceViolationReason.BUYER_RAGE_CALL
                        }
                    },
                    onMinimize = { activePopupVisitor = null }
                )
            } else {
                activePopupVisitor = null
            }
        }

        // Модалка ремонта сломанного инструмента
        repairingToolState?.let { brokenTool ->
            ToolRepairMiniGameModal(
                tool = brokenTool,
                locationId = state.currentLocationId,
                onFixed = {
                    soundHelper.playSuccess(state.soundEnabled)
                    triggerFloating("${brokenTool.spec.name} починен!", Color(0xFF69F0AE))
                    updateState { cur ->
                        cur.copy(
                            ownedTools = cur.ownedTools.map {
                                if (it.spec.id == brokenTool.spec.id) it.copy(durability = it.spec.maxDurability) else it
                            }
                        )
                    }
                    repairingToolState = null
                },
                onDiscardTool = {
                    updateState { cur ->
                        val nextTools = cur.ownedTools.filterNot { it.spec.id == brokenTool.spec.id }
                        val hackId = GameCatalog.getHackToolFor(brokenTool.spec.damageType, state.currentLocationId).id
                        cur.copy(
                            ownedTools = nextTools,
                            selectedToolByDamage = cur.selectedToolByDamage + (brokenTool.spec.damageType to hackId)
                        )
                    }
                    repairingToolState = null
                },
                onClose = { repairingToolState = null }
            )
        }

        // Выставление на витрину
        listingCandidate?.let { item ->
            ListPriceDialog(
                item = item,
                onConfirm = { askPrice ->
                    updateState { cur ->
                        cur.copy(
                            inventory = cur.inventory.filterNot { it.uid == item.uid },
                            listings = cur.listings + ShopListing(
                                uid = UUID.randomUUID().toString(),
                                item = item,
                                customTitle = item.artifact.name,
                                askPrice = askPrice
                            )
                        )
                    }
                    listingCandidate = null
                    soundHelper.playSuccess(state.soundEnabled)
                    triggerFloating("Выставлено за $askPrice Cr", Color(0xFFFFD54F))
                },
                onDismiss = { listingCandidate = null }
            )
        }

        // Вылазка на свалку
        if (showScavenge) {
            ScavengeExpeditionDialog(
                location = currentLocation,
                credits = state.credits,
                onFoundItem = { found ->
                    showScavenge = false
                    if (state.inventory.size >= maxSlots) {
                        triggerFloating("Склад полон! Находка продана за 40 Cr", Color(0xFFFFD54F))
                        updateState { it.copy(credits = it.credits + 40) }
                    } else {
                        soundHelper.playSuccess(state.soundEnabled)
                        triggerFloating("Находка: ${found.artifact.name}!", Color(0xFF69F0AE))
                        updateState { addExp(it.copy(inventory = it.inventory + found), 15) }
                    }
                },
                onCaughtByGuard = {
                    showScavenge = false
                    soundHelper.playAlarm(state.soundEnabled)
                    policeReason = PoliceViolationReason.CONTRABAND_SCAN
                },
                onBribeGuard = {
                    if (state.credits >= EconomyBalance.GUARD_BRIBE_CREDITS) {
                        updateState { it.copy(credits = it.credits - EconomyBalance.GUARD_BRIBE_CREDITS) }
                        triggerFloating("Охрана подкуплена!", Color(0xFFFFD54F))
                        true
                    } else false
                },
                onClose = { showScavenge = false }
            )
        }

        // Полиция
        policeReason?.let { reason ->
            PoliceEncounterDialog(
                reason = reason,
                policeDrawable = currentLocation.policeDrawable,
                credits = state.credits,
                crystals = state.crystals,
                hasConfiscatableItems = state.inventory.isNotEmpty() || state.listings.isNotEmpty(),
                onBribeCredits = {
                    updateState { it.copy(credits = (it.credits - EconomyBalance.POLICE_BRIBE_CREDITS).coerceAtLeast(0)) }
                    policeReason = null
                    triggerFloating("Патруль отпущен", Color(0xFFFFD54F))
                },
                onBribeCrystals = {
                    updateState { it.copy(crystals = (it.crystals - EconomyBalance.POLICE_BRIBE_CRYSTALS).coerceAtLeast(0)) }
                    policeReason = null
                    triggerFloating("Патруль отпущен", Color(0xFFE040FB))
                },
                onBribeAd = {
                    AdMediationStub.showRewardedAd(context, "police_bribe") {
                        policeReason = null
                        triggerFloating("Амнистия получена!", Color(0xFF69F0AE))
                    }
                },
                onSurrender = {
                    updateState { cur ->
                        val lostName = cur.inventory.firstOrNull()?.artifact?.name
                            ?: cur.listings.firstOrNull()?.item?.artifact?.name
                        if (lostName != null) {
                            triggerFloating("Конфисковано: $lostName", Color(0xFFFF5252), isAlert = true)
                        }
                        if (cur.inventory.isNotEmpty()) {
                            cur.copy(inventory = cur.inventory.drop(1))
                        } else if (cur.listings.isNotEmpty()) {
                            cur.copy(listings = cur.listings.drop(1))
                        } else {
                            cur.copy(credits = (cur.credits * 0.7f).toInt())
                        }
                    }
                    policeReason = null
                }
            )
        }

        // Карта секторов
        if (showSectors) {
            SectorsDialog(
                state = state,
                onSelectSector = { targetLoc ->
                    if (targetLoc.id != state.currentLocationId) {
                        showSectors = false
                        flightTargetSector = targetLoc
                    } else {
                        showSectors = false
                    }
                },
                onClose = { showSectors = false }
            )
        }

        // Банк / Кристаллы / VIP
        if (showBank) {
            BankDialog(
                state = state,
                dailyState = dailyState,
                onWatchCrystalAd = {
                    AdMediationStub.showRewardedAd(context, "bank_crystals") {
                        dailyState = dailyManager.recordAdWatched()
                        soundHelper.playCoin(state.soundEnabled)
                        triggerFloating("+${EconomyBalance.CRYSTALS_PER_AD} 💎", Color(0xFFE040FB))
                        updateState { it.copy(crystals = it.crystals + EconomyBalance.CRYSTALS_PER_AD) }
                    }
                },
                onExchangeCrystals = { crysCost, credGain ->
                    if (state.crystals >= crysCost) {
                        soundHelper.playCoin(state.soundEnabled)
                        triggerFloating("+$credGain Cr", Color(0xFFFFD54F), isGold = true)
                        updateState { it.copy(crystals = it.crystals - crysCost, credits = it.credits + credGain) }
                    }
                },
                onRefillEnergy = {
                    if (state.crystals >= EconomyBalance.ENERGY_CRYSTAL_REFILL_COST) {
                        soundHelper.playSuccess(state.soundEnabled)
                        triggerFloating("Энергия 100% ⚡", Color(0xFF00E5FF))
                        updateState {
                            it.copy(
                                crystals = it.crystals - EconomyBalance.ENERGY_CRYSTAL_REFILL_COST,
                                energy = it.maxEnergy
                            )
                        }
                    }
                },
                onActivateVip = {
                    if (!state.isVip && state.crystals >= EconomyBalance.VIP_CRYSTAL_COST) {
                        soundHelper.playSuccess(state.soundEnabled)
                        triggerFloating("VIP СТАТУС АКТИВИРОВАН!", Color(0xFFFFD54F), isGold = true)
                        updateState {
                            it.copy(
                                isVip = true,
                                crystals = it.crystals - EconomyBalance.VIP_CRYSTAL_COST + EconomyBalance.VIP_BONUS_CRYSTALS,
                                credits = it.credits + EconomyBalance.VIP_BONUS_CREDITS,
                                maxEnergy = 20,
                                energy = 20
                            )
                        }
                    }
                },
                onClose = { showBank = false }
            )
        }

        // Настройки
        if (showSettings) {
            SettingsDialog(
                state = state,
                onToggleSound = { updateState { it.copy(soundEnabled = !it.soundEnabled) } },
                onToggleBg = { updateState { it.copy(animatedBg = !it.animatedBg) } },
                onReset = {
                    val fresh = GameStateRepository.reset(context, prefsStorage)
                    state = fresh
                    showSettings = false
                    triggerFloating("Прогресс сброшен", Color(0xFFFF5252))
                },
                onClose = { showSettings = false }
            )
        }

        // Оффлайн-прибыль
        offlineReport?.let { (sec, earned) ->
            OfflineIncomeDialog(
                elapsedSeconds = sec,
                earnedCredits = earned,
                onDoubleWithAd = {
                    AdMediationStub.showRewardedAd(context, "offline_double") {
                        soundHelper.playCoin(state.soundEnabled)
                        triggerFloating("Удвоено: +$earned Cr", Color(0xFFFFD54F), isGold = true)
                        updateState { it.copy(credits = it.credits + earned) }
                        offlineReport = null
                    }
                },
                onClaim = { offlineReport = null }
            )
        }

        // Рекламная пауза
        interstitialBanner?.let { label ->
            InterstitialStubDialog(
                placementLabel = label,
                onDismiss = { interstitialBanner = null }
            )
        }

        // Полноэкранный перелёт в другой сектор
        flightTargetSector?.let { target ->
            SectorTransitionOverlay(
                targetLocation = target,
                onAnimationComplete = {
                    updateState { cur ->
                        cur.copy(
                            currentLocationId = target.id,
                            visitors = emptyList()
                        )
                    }
                    flightTargetSector = null
                    triggerFloating("Прибытие: ${target.name}", Color(0xFF00E5FF))
                }
            )
        }
    }
}

@Composable
fun BottomNavBar(
    activeTab: MainTab,
    workshopBadge: Int,
    toolsBadge: Int,
    onSelectTab: (MainTab) -> Unit
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF060B18).copy(alpha = 0.96f))
            .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        NavTabItem(
            title = "ЛАВКА",
            icon = "🏪",
            selected = activeTab == MainTab.SHOP,
            badgeCount = 0,
            badgeColor = Color(0xFF00E5FF),
            modifier = Modifier.weight(1f),
            onClick = { onSelectTab(MainTab.SHOP) }
        )
        NavTabItem(
            title = "МАСТЕРСКАЯ",
            icon = "🔧",
            selected = activeTab == MainTab.WORKSHOP,
            badgeCount = workshopBadge,
            badgeColor = Color(0xFF00E5FF),
            modifier = Modifier.weight(1f),
            onClick = { onSelectTab(MainTab.WORKSHOP) }
        )
        NavTabItem(
            title = "ИНСТРУМЕНТЫ",
            icon = "🛠️",
            selected = activeTab == MainTab.TOOLS,
            badgeCount = toolsBadge,
            badgeColor = Color(0xFFFF5252),
            modifier = Modifier.weight(1f),
            onClick = { onSelectTab(MainTab.TOOLS) }
        )
    }
}

@Composable
private fun NavTabItem(
    title: String,
    icon: String,
    selected: Boolean,
    badgeCount: Int,
    badgeColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(
                if (selected) Brush.verticalGradient(listOf(Color(0xFF15325B), Color(0xFF0B1933)))
                else Brush.verticalGradient(listOf(Color(0xFF0C1426), Color(0xFF090F1E)))
            )
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) Color(0xFF00E5FF) else Color.White.copy(alpha = 0.12f),
                shape = RoundedCornerShape(13.dp)
            )
            .clickable { onClick() }
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(text = icon, fontSize = 15.sp)
            Text(
                text = title,
                color = if (selected) Color(0xFF00E5FF) else Color(0xFF90A4AE),
                fontSize = 10.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1
            )
            if (badgeCount > 0) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(18.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(badgeColor)
                ) {
                    Text(
                        text = "$badgeCount",
                        color = Color(0xFF050A14),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }
    }
}
