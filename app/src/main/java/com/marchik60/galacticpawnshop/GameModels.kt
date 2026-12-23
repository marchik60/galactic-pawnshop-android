package com.marchik60.galacticpawnshop

import android.content.Context
import androidx.compose.runtime.Immutable

enum class LocationId { SPACE, SEA, WINTER, MAGIC, TIME }

enum class DamageType(
    val shortTabTitle: String,
    val categoryTitle: String,
    val hackIcon: String
) {
    DUST("Пыль", "Очистка и пыль", "tool_hack_sleeve"),
    RUST("Ржавчина", "Ржавчина и налёт", "tool_hack_coin"),
    WIRING("Пайка", "Пайка и электроника", "tool_hack_tape"),
    CRACK("Сварка", "Сварка и трещины", "tool_hack_gum"),
    CALIB("Оптика", "Калибровка и оптика", "tool_hack_hand");

    fun getLocalizedDamageTitle(loc: LocationId): String = when (this) {
        DUST -> when (loc) {
            LocationId.SPACE -> "Космическая пыль и копоть"
            LocationId.SEA -> "Морской ил и тина"
            LocationId.WINTER -> "Снег и изморозь"
            else -> "Магическая пыль"
        }
        RUST -> when (loc) {
            LocationId.SPACE -> "Окисление обшивки"
            LocationId.SEA -> "Ржавчина и ракушки"
            LocationId.WINTER -> "Корка льда"
            else -> "Коррозия"
        }
        WIRING -> when (loc) {
            LocationId.SPACE -> "Сгоревшая плата / Провода"
            LocationId.SEA -> "Замкнутые контакты"
            LocationId.WINTER -> "Обрыв гирлянды / Схемы"
            else -> "Разрыв контура"
        }
        CRACK -> "Трещина корпуса"
        CALIB -> when (loc) {
            LocationId.SPACE -> "Сбой квантовой калибровки"
            LocationId.SEA -> "Сбитый компас / Оптика"
            LocationId.WINTER -> "Сбой часового механизма"
            else -> "Сбой рун"
        }
    }

    fun getLocalizedHackName(loc: LocationId): String = when (this) {
        DUST -> if (loc == LocationId.WINTER) "Смахнуть варежкой" else "Вытереть рукавом"
        RUST -> "Поскрести монеткой"
        WIRING -> "Синяя изолента"
        CRACK -> "Залепить жвачкой"
        CALIB -> "Постучать рукой"
    }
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
    val locationId: LocationId,
    val damageType: DamageType,
    val level: Int,
    val drawableName: String,
    val costCredits: Int,
    val costCrystals: Int,
    val maxDurability: Int,
    val speedMultiplier: Float,
    val brokenLabel: String,
    val fixActionLabel: String,
    val description: String
) {
    val isInfinite: Boolean get() = level >= 3
}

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
    val guardDrawable: String,
    val guardTitle: String,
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
    val repairItem: RepairItemInstance? = null,
    val minBudget: Int = 0,
    val maxBudget: Int = 0,
    var orderAccepted: Boolean = false,
    val isFromWarehouse: Boolean = false,
    val targetListingUid: String? = null,
    val targetItemName: String? = null,
    val buyerOfferPrice: Int = 0
)

data class LeaderboardEntry(
    val rank: Int,
    val name: String,
    val level: Int,
    val restored: Int,
    val deals: Int,
    val isPlayer: Boolean = false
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
    private val prefs = context.getSharedPreferences("galactic_pawnshop_v7", Context.MODE_PRIVATE)

    var credits: Int
        get() = prefs.getInt("credits", 1500)
        set(v) = prefs.edit().putInt("credits", v).apply()

    var crystals: Int
        get() = prefs.getInt("crystals", 15)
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

    var isVip: Boolean
        get() = prefs.getBoolean("is_vip", false)
        set(v) = prefs.edit().putBoolean("is_vip", v).apply()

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
