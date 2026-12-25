package com.marchik60.galacticpawnshop

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import kotlin.math.roundToInt

enum class LocationId(val order: Int) {
    SPACE(0),
    SEA(1),
    WINTER(2)
}

enum class DamageType(val categoryTitle: String) {
    DIRT("Очистка от налёта и ржавчины"),
    CRACK("Лазерная сварка и пайка"),
    CRYSTAL("Калибровка энергокристалла"),
    SEAL("Герметизация и изоляция"),
    CALIBRATION("Точная юстировка контуров");

    fun getLocalizedDamageTitle(locationId: LocationId): String = when (locationId) {
        LocationId.SEA -> when (this) {
            DIRT -> "Ракушки и коралловый ил"
            CRACK -> "Трещина батискафного шва"
            CRYSTAL -> "Окисление гидро-кристалла"
            SEAL -> "Разгерметизация отсека"
            CALIBRATION -> "Сбой сонарной матрицы"
        }
        LocationId.WINTER -> when (this) {
            DIRT -> "Вековая наледь и иней"
            CRACK -> "Хрупкий скол на морозе"
            CRYSTAL -> "Замерзание термоядра"
            SEAL -> "Утечка крио-контура"
            CALIBRATION -> "Дрейф крио-сенсоров"
        }
        LocationId.SPACE -> categoryTitle
    }
}

enum class VisitorMood(val badge: String) {
    FRIENDLY("😊 Добродушный"),
    GREEDY("😒 Скупой"),
    IMPATIENT("😤 Торопится"),
    COLLECTOR("🧐 Коллекционер")
}

data class ToolSpec(
    val id: String,
    val name: String,
    val damageType: DamageType,
    val speedMultiplier: Float,
    val maxDurability: Int,
    val creditPrice: Int,
    val drawableName: String,
    val isInfinite: Boolean = false,
    val isPremiumCrystal: Boolean = false
) {
    val crystalPrice: Int
        get() = if (isPremiumCrystal) (creditPrice / 80).coerceIn(5, 120) else 0
}

data class OwnedToolState(
    val spec: ToolSpec,
    val durability: Int
)

data class ArtifactSpec(
    val id: String,
    val name: String,
    val locationId: LocationId,
    val rarity: Int, // 1..4
    val baseValue: Int,
    val drawableName: String
)

data class RepairItemInstance(
    val uid: String = UUID.randomUUID().toString(),
    val artifact: ArtifactSpec,
    val activeDamage: DamageType,
    val secondaryPending: DamageType? = null,
    val stageProgress: Float = 0f,
    val isCompleted: Boolean = false,
    val qualityScore: Float = 1.0f
) {
    val conditionPercent: Int
        get() = when {
            isCompleted -> 100
            secondaryPending != null -> (20f + stageProgress * 40f).roundToInt().coerceIn(10, 99)
            else -> (55f + stageProgress * 44f).roundToInt().coerceIn(10, 99)
        }

    val remainingDamages: List<DamageType>
        get() = if (isCompleted) emptyList() else listOfNotNull(activeDamage, secondaryPending)

    val isHackRepaired: Boolean
        get() = qualityScore < 0.85f
}

data class HallVisitor(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val drawableName: String,
    val isSeller: Boolean,
    val offerItem: RepairItemInstance? = null,
    val wantedListingUid: String? = null,
    val offerPrice: Int,
    val mood: VisitorMood = VisitorMood.FRIENDLY,
    val patienceSeconds: Int = 55
)

data class MarketListing(
    val item: RepairItemInstance,
    val askPrice: Int
)

data class LocationSpec(
    val id: LocationId,
    val name: String,
    val bgDrawable: String,
    val unlockLevel: Int,
    val unlockCost: Int,
    val valueBonus: Float
)

data class ScavengeSpot(
    val id: String,
    val title: String,
    val locationId: LocationId,
    val energyCost: Int,
    val rarityBoost: Int
)

data class FloatingRewardEvent(
    val id: Long = System.nanoTime(),
    val text: String,
    val color: androidx.compose.ui.graphics.Color
)

data class GameState(
    val level: Int = 1,
    val exp: Int = 0,
    val credits: Int = 450,
    val crystals: Int = 15,
    val energy: Int = 12,
    val maxEnergy: Int = 15,
    val isVip: Boolean = false,
    val policeHeat: Int = 0,
    val currentLocationId: LocationId = LocationId.SPACE,
    val unlockedLocations: Set<LocationId> = setOf(LocationId.SPACE),
    val extraStorageLevel: Int = 0,
    val extraShowcaseLevel: Int = 0,
    val soundEnabled: Boolean = true,
    val animatedBgEnabled: Boolean = true,
    val inventory: List<RepairItemInstance> = emptyList(),
    val listings: List<MarketListing> = emptyList(),
    val visitors: List<HallVisitor> = emptyList(),
    val ownedTools: List<OwnedToolState> = emptyList(),
    val selectedToolByDamage: Map<DamageType, String> = emptyMap(),
    val completedDeals: Int = 0
)

object EconomyBalance {
    const val ENERGY_COST_PER_CR = 60
    const val MAX_POLICE_HEAT = 100

    fun expNeededForLevel(level: Int): Int = 100 + (level - 1) * 75

    fun getMaxStorage(extraLevel: Int, isVip: Boolean): Int =
        6 + extraLevel * 2 + if (isVip) 4 else 0

    fun getMaxShowcase(extraLevel: Int, isVip: Boolean): Int =
        3 + extraLevel + if (isVip) 2 else 0

    fun getMaxVisitors(isVip: Boolean): Int = if (isVip) 4 else 3

    fun storageUpgradeCost(currentLevel: Int): Int = 250 * (currentLevel + 1)

    fun showcaseUpgradeCost(currentLevel: Int): Int = 320 * (currentLevel + 1)

    fun estimateArtifactValue(item: RepairItemInstance): Int {
        val locMult = GameCatalog.getLocation(item.artifact.locationId).valueBonus
        val progressFactor = if (item.isCompleted) 1.0f else (0.35f + (item.conditionPercent / 100f) * 0.45f)
        val hackPenalty = if (item.isHackRepaired) 0.72f else 1.0f
        return (item.artifact.baseValue * locMult * progressFactor * hackPenalty).roundToInt().coerceAtLeast(15)
    }

    fun getBuyerAskTolerance(mood: VisitorMood, isVip: Boolean): Float {
        val base = when (mood) {
            VisitorMood.COLLECTOR -> 1.38f
            VisitorMood.FRIENDLY -> 1.24f
            VisitorMood.IMPATIENT -> 1.15f
            VisitorMood.GREEDY -> 1.08f
        }
        return if (isVip) base + 0.08f else base
    }

    fun toolRepairCost(owned: OwnedToolState): Int =
        (owned.spec.creditPrice * 0.25f).roundToInt().coerceAtLeast(25)
}

class GameStorage(context: Context) {
    private val prefs = context.getSharedPreferences("galactic_pawnshop_v4", Context.MODE_PRIVATE)

    fun save(state: GameState) {
        val root = JSONObject().apply {
            put("level", state.level)
            put("exp", state.exp)
            put("credits", state.credits)
            put("crystals", state.crystals)
            put("energy", state.energy)
            put("maxEnergy", state.maxEnergy)
            put("isVip", state.isVip)
            put("policeHeat", state.policeHeat)
            put("currentLocationId", state.currentLocationId.name)
            put("extraStorageLevel", state.extraStorageLevel)
            put("extraShowcaseLevel", state.extraShowcaseLevel)
            put("soundEnabled", state.soundEnabled)
            put("animatedBgEnabled", state.animatedBgEnabled)
            put("completedDeals", state.completedDeals)

            put("unlockedLocations", JSONArray().apply {
                state.unlockedLocations.forEach { put(it.name) }
            })

            put("inventory", JSONArray().apply {
                state.inventory.forEach { put(serializeItem(it)) }
            })

            put("listings", JSONArray().apply {
                state.listings.forEach { l ->
                    put(JSONObject().apply {
                        put("askPrice", l.askPrice)
                        put("item", serializeItem(l.item))
                    })
                }
            })

            put("ownedTools", JSONArray().apply {
                state.ownedTools.forEach { ot ->
                    put(JSONObject().apply {
                        put("id", ot.spec.id)
                        put("durability", ot.durability)
                    })
                }
            })

            put("selectedTools", JSONObject().apply {
                state.selectedToolByDamage.forEach { (dmg, id) -> put(dmg.name, id) }
            })
        }
        prefs.edit().putString("save_json", root.toString()).apply()
    }

    fun load(): GameState {
        val raw = prefs.getString("save_json", null) ?: return createInitialState()
        return try {
            val root = JSONObject(raw)
            val unlocked = mutableSetOf<LocationId>()
            val uArr = root.optJSONArray("unlockedLocations")
            if (uArr != null) {
                for (i in 0 until uArr.length()) {
                    runCatching { unlocked.add(LocationId.valueOf(uArr.getString(i))) }
                }
            }
            if (unlocked.isEmpty()) unlocked.add(LocationId.SPACE)

            val inv = mutableListOf<RepairItemInstance>()
            val invArr = root.optJSONArray("inventory")
            if (invArr != null) {
                for (i in 0 until invArr.length()) {
                    deserializeItem(invArr.getJSONObject(i))?.let { inv.add(it) }
                }
            }

            val listings = mutableListOf<MarketListing>()
            val listArr = root.optJSONArray("listings")
            if (listArr != null) {
                for (i in 0 until listArr.length()) {
                    val obj = listArr.getJSONObject(i)
                    val item = deserializeItem(obj.getJSONObject("item"))
                    if (item != null) {
                        listings.add(MarketListing(item = item, askPrice = obj.optInt("askPrice", item.artifact.baseValue)))
                    }
                }
            }

            val owned = mutableListOf<OwnedToolState>()
            val toolArr = root.optJSONArray("ownedTools")
            if (toolArr != null) {
                for (i in 0 until toolArr.length()) {
                    val obj = toolArr.getJSONObject(i)
                    val spec = GameCatalog.allTools.firstOrNull { it.id == obj.optString("id") }
                    if (spec != null) {
                        owned.add(OwnedToolState(spec = spec, durability = obj.optInt("durability", spec.maxDurability)))
                    }
                }
            }

            val selMap = mutableMapOf<DamageType, String>()
            val selObj = root.optJSONObject("selectedTools")
            if (selObj != null) {
                DamageType.entries.forEach { dmg ->
                    val id = selObj.optString(dmg.name, "")
                    if (id.isNotEmpty()) selMap[dmg] = id
                }
            }

            val curLoc = runCatching {
                LocationId.valueOf(root.optString("currentLocationId", LocationId.SPACE.name))
            }.getOrDefault(LocationId.SPACE)

            GameState(
                level = root.optInt("level", 1),
                exp = root.optInt("exp", 0),
                credits = root.optInt("credits", 450),
                crystals = root.optInt("crystals", 15),
                energy = root.optInt("energy", 12),
                maxEnergy = root.optInt("maxEnergy", 15),
                isVip = root.optBoolean("isVip", false),
                policeHeat = root.optInt("policeHeat", 0),
                currentLocationId = curLoc,
                unlockedLocations = unlocked,
                extraStorageLevel = root.optInt("extraStorageLevel", 0),
                extraShowcaseLevel = root.optInt("extraShowcaseLevel", 0),
                soundEnabled = root.optBoolean("soundEnabled", true),
                animatedBgEnabled = root.optBoolean("animatedBgEnabled", true),
                inventory = inv,
                listings = listings,
                visitors = listOf(GameCatalog.spawnVisitor(curLoc, listings)),
                ownedTools = owned,
                selectedToolByDamage = selMap,
                completedDeals = root.optInt("completedDeals", 0)
            )
        } catch (_: Exception) {
            createInitialState()
        }
    }

    fun reset(): GameState {
        prefs.edit().remove("save_json").apply()
        return createInitialState()
    }

    private fun createInitialState(): GameState {
        val starterItem = GameCatalog.rollScavengeArtifact(LocationId.SPACE, 0)
        return GameState(
            inventory = listOf(starterItem),
            visitors = listOf(GameCatalog.spawnVisitor(LocationId.SPACE, emptyList()))
        )
    }

    private fun serializeItem(item: RepairItemInstance): JSONObject = JSONObject().apply {
        put("uid", item.uid)
        put("artifactId", item.artifact.id)
        put("activeDamage", item.activeDamage.name)
        put("secondaryPending", item.secondaryPending?.name ?: "")
        put("stageProgress", item.stageProgress.toDouble())
        put("isCompleted", item.isCompleted)
        put("qualityScore", item.qualityScore.toDouble())
    }

    private fun deserializeItem(obj: JSONObject): RepairItemInstance? {
        val art = GameCatalog.allArtifacts.firstOrNull { it.id == obj.optString("artifactId") } ?: return null
        val active = runCatching { DamageType.valueOf(obj.optString("activeDamage")) }.getOrDefault(DamageType.DIRT)
        val secRaw = obj.optString("secondaryPending", "")
        val sec = if (secRaw.isNotEmpty()) runCatching { DamageType.valueOf(secRaw) }.getOrNull() else null
        return RepairItemInstance(
            uid = obj.optString("uid", UUID.randomUUID().toString()),
            artifact = art,
            activeDamage = active,
            secondaryPending = sec,
            stageProgress = obj.optDouble("stageProgress", 0.0).toFloat(),
            isCompleted = obj.optBoolean("isCompleted", false),
            qualityScore = obj.optDouble("qualityScore", 1.0).toFloat()
        )
    }
}
