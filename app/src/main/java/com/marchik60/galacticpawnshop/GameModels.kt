package com.marchik60.galacticpawnshop

import android.content.Context
import androidx.compose.runtime.Immutable

enum class LocationId { SPACE, SEA, WINTER, MAGIC, TIME }

enum class DamageType(val title: String, val hackName: String, val hackIcon: String) {
    DUST("Пыль / Ил / Снег", "Вытереть рукавом", "tool_clean_1"),
    RUST("Ржавчина / Наледь", "Поскрести монеткой", "tool_rust_1"),
    WIRING("Сгоревшая плата / Провода", "Скрутка на синюю изоленту", "tool_hack_tape"),
    CRACK("Трещина корпуса", "Залепить жвачкой", "tool_weld_1"),
    CALIB("Сбой калибровки / Рун", "Постучать по корпусу", "tool_calib_1")
}

enum class ItemRarity(val title: String, val colorHex: Long) {
    COMMON("Обычный", 0xFFB0BEC5),
    RARE("Редкий", 0xFF00E5FF),
    LEGENDARY("Легендарный", 0xFFFFD54F)
}

@Immutable
data class ToolSpec(
    val id: String,
    val name: String,
    val damageType: DamageType,
    val level: Int, // 0 = халтура, 1 = базовый, 2 = мастер, 3 = профи
    val drawableName: String,
    val costCredits: Int,
    val costCrystals: Int,
    val maxDurability: Int,
    val speedMultiplier: Float,
    val brokenLabel: String,      // Например: "ПОРВАНА", "ЗАТУПИЛАСЬ", "ПЕРЕГОРЕЛ"
    val fixActionLabel: String,   // Например: "Зашить дырку", "Заточить", "Заменить жало"
    val description: String
)

data class OwnedToolState(
    val spec: ToolSpec,
    var durability: Int
)

@Immutable
data class LocationSpec(
    val id: LocationId,
    val name: String,
    val subtitle: String,
    val minPlayerLevel: Int,
    val maxPlayerLevel: Int,
    val regularBgs: List<String>,
    val premiumBgs: List<String>,
    val animBgs: List<String>,
    val junkyardBg: String,
    val junkyardTitle: String,
    val laptopDrawable: String,
    val policeDrawable: String,
    val policeTitle: String,
    val isLocked: Boolean = false
)

@Immutable
data class ArtifactSpec(
    val id: String,
    val name: String,
    val lore: String,
    val baseValue: Int,
    val rarity: ItemRarity,
    val locationId: LocationId,
    val drawableName: String,
    val primaryDamage: DamageType,
    val secondaryDamage: DamageType? = null,
    val junkyardOnly: Boolean = false
)

@Immutable
data class ClientSpec(
    val id: String,
    val name: String,
    val title: String,
    val locationId: LocationId,
    val drawableName: String,
    val trait: String
)

data class RepairItemInstance(
    val uid: String,
    val artifact: ArtifactSpec,
    var conditionPercent: Int,
    var activeDamage: DamageType,
    var secondaryPending: DamageType?,
    var usedHackJob: Boolean = false,
    var isCompleted: Boolean = false,
    val source: String = "Клиент"
)

data class ShopListing(
    val uid: String,
    val item: RepairItemInstance,
    val customTitle: String,
    val askPrice: Int
)

enum class VisitorType { REPAIR_ORDER, SHOP_BUYER }

data class HallVisitor(
    val uid: String,
    val type: VisitorType,
    val client: ClientSpec,
    // Для клиента на ремонт:
    val repairItem: RepairItemInstance? = null,
    val minBudget: Int = 0,
    val maxBudget: Int = 0,
    var orderAccepted: Boolean = false,
    // Для покупателя с интернет-магазина:
    val targetListingUid: String? = null,
    val targetItemName: String? = null,
    val buyerOfferPrice: Int = 0
)

data class GameStatistics(
    var totalRestored: Int = 0,
    var successfulDeals: Int = 0,
    var idealRestorations: Int = 0,
    var bestProfit: Int = 0,
    var totalEarned: Int = 0,
    var scavengeCount: Int = 0,
    var policeVisits: Int = 0,
    var secondsPlayed: Long = 0L
)

class GamePrefsStorage(context: Context) {
    private val prefs = context.getSharedPreferences("galactic_pawnshop_v4", Context.MODE_PRIVATE)

    var credits: Int
        get() = prefs.getInt("credits", 1200)
        set(v) = prefs.edit().putInt("credits", v).apply()

    var crystals: Int
        get() = prefs.getInt("crystals", 12)
        set(v) = prefs.edit().putInt("crystals", v).apply()

    var level: Int
        get() = prefs.getInt("level", 1)
        set(v) = prefs.edit().putInt("level", v).apply()

    var exp: Int
        get() = prefs.getInt("exp", 0)
        set(v) = prefs.edit().putInt("exp", v).apply()

    var energy: Int
        get() = prefs.getInt("energy", 5)
        set(v) = prefs.edit().putInt("energy", v).apply()

    var maxEnergy: Int
        get() = prefs.getInt("max_energy", 5)
        set(v) = prefs.edit().putInt("max_energy", v).apply()

    var selectedBg: String
        get() = prefs.getString("selected_bg", "bg_pawnshop_01") ?: "bg_pawnshop_01"
        set(v) = prefs.edit().putString("selected_bg", v).apply()

    var soundEnabled: Boolean
        get() = prefs.getBoolean("sound_enabled", true)
        set(v) = prefs.edit().putBoolean("sound_enabled", v).apply()

    fun getUnlockedSet(key: String): MutableSet<String> =
        prefs.getStringSet(key, emptySet())?.toMutableSet() ?: mutableSetOf()

    fun saveUnlockedSet(key: String, set: Set<String>) {
        prefs.edit().putStringSet(key, set).apply()
    }
}
