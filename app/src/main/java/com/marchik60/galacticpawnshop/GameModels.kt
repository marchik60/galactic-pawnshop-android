package com.marchik60.galacticpawnshop

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

enum class LocationId { SPACE, SEA, WINTER, MAGIC, TIME }

enum class DamageType(
    val shortTabTitle: String,
    val categoryTitle: String,
    val hackIcon: String,
    val fallbackIcon: String
) {
    DUST("Пыль", "Очистка и пыль", "tool_hack_sleeve", "tool_clean_1"),
    RUST("Ржавчина", "Ржавчина и налёт", "tool_hack_coin", "tool_rust_1"),
    WIRING("Пайка", "Пайка и электроника", "tool_hack_tape", "tool_solder_1"),
    CRACK("Сварка", "Сварка и трещины", "tool_hack_gum", "tool_weld_1"),
    CALIB("Оптика", "Калибровка и оптика", "tool_hack_hand", "tool_calib_1"),
    MECH("Механика", "Механика и крепёж", "tool_hack_wrench", "tool_rust_1"),
    CHEM("Химия", "Химия и растворители", "tool_hack_bottle", "tool_clean_1"),
    ENERGY("Энергия", "Зарядка и энергоядра", "tool_hack_wire", "tool_solder_1"),
    THERMAL("Термо", "Термо-контур", "tool_hack_torch", "tool_solder_1"),
    MAGNETIC("Магнит", "Магнитный узел", "tool_hack_magnet", "tool_calib_1"),
    ULTRASONIC("Соник", "Акустический блок", "tool_hack_fork", "tool_clean_1");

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
        MECH -> when (loc) {
            LocationId.SPACE -> "Заклинивший сервопривод"
            LocationId.SEA -> "Закисшие шестерни / Болты"
            LocationId.WINTER -> "Сорванная пружина завода"
            else -> "Поломка механизма"
        }
        CHEM -> when (loc) {
            LocationId.SPACE -> "Токсичный нагар / Споры"
            LocationId.SEA -> "Солевой камень и слизь"
            LocationId.WINTER -> "Густая смола и наледь"
            else -> "Алхимический налёт"
        }
        ENERGY -> when (loc) {
            LocationId.SPACE -> "Разряженное энергоядро"
            LocationId.SEA -> "Истощённый био-кристалл"
            LocationId.WINTER -> "Угасшая искра сияния"
            else -> "Истощение маны"
        }
        THERMAL -> when (loc) {
            LocationId.SPACE -> "Термо-деформация и крио-разрыв"
            LocationId.SEA -> "Вулканический нагар и пар"
            else -> "Термический перекос"
        }
        MAGNETIC -> when (loc) {
            LocationId.SPACE -> "Рассинхрон грави-колец"
            LocationId.SEA -> "Намагничивание и сбой полюсов"
            else -> "Магнитная аномалия"
        }
        ULTRASONIC -> when (loc) {
            LocationId.SPACE -> "Микро-нагар и солевой осадок"
            LocationId.SEA -> "Известковый камень и тина"
            else -> "Акустический засор"
        }
    }

    fun getLocalizedHackName(loc: LocationId): String = when (this) {
        DUST -> if (loc == LocationId.WINTER) "Смахнуть варежкой" else "Вытереть рукавом"
        RUST -> "Поскрести монеткой"
        WIRING -> "Синяя изолента"
        CRACK -> "Залепить жвачкой"
        CALIB -> "Постучать рукой"
        MECH -> "Подкрутить ножом"
        CHEM -> "Подышать и протереть"
        ENERGY -> "Потереть батарейку"
        THERMAL -> if (loc == LocationId.SEA) "Масляная горелка с фитилём" else "Ржавый газовый резак"
        MAGNETIC -> if (loc == LocationId.SEA) "Магнитный лот на верёвке" else "Магнит на изоленте"
        ULTRASONIC -> if (loc == LocationId.SEA) "Раковина-свисток" else "Треснутый камертон"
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
    val junkyardOnly: Boolean = false,
    val minigameId: String = ""
)

@Immutable
data class ScavengeNodeSpec(
    val id: String,
    val locationId: LocationId,
    val title: String,
    val taskHint: String,
    val timeLimitSec: Float,
    val guardCycleSec: Float,
    val mechanicIndex: Int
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

class GameState(
    credits: Int = 1500,
    crystals: Int = 15,
    level: Int = 1,
    exp: Int = 0,
    energy: Int = 5,
    maxEnergy: Int = 5,
    isVip: Boolean = false,
    currentLocationId: LocationId = LocationId.SPACE,
    selectedBg: String = "bg_pawnshop_01",
    soundEnabled: Boolean = true,
    animatedBg: Boolean = true
) {
    var credits by mutableIntStateOf(credits)
    var crystals by mutableIntStateOf(crystals)
    var level by mutableIntStateOf(level)
    var exp by mutableIntStateOf(exp)
    var energy by mutableIntStateOf(energy)
    var maxEnergy by mutableIntStateOf(maxEnergy)
    var isVip by mutableStateOf(isVip)
    var currentLocationId by mutableStateOf(currentLocationId)
    var selectedBg by mutableStateOf(selectedBg)
    var soundEnabled by mutableStateOf(soundEnabled)
    var animatedBg by mutableStateOf(animatedBg)

    val inventory = mutableStateListOf<RepairItemInstance>()
    val listings = mutableStateListOf<ShopListing>()
    val visitors = mutableStateListOf<HallVisitor>()
    val ownedTools = mutableStateListOf<OwnedToolState>()
    val unlockedBgs = mutableStateListOf<String>()
    val unlockedAvatars = mutableStateListOf<String>()
    val stats = GameStatistics()
}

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

    /** Очередь последних 5 сыгранных мини-игр для защиты от повторов подряд */
    var recentMinigameIds: List<String>
        get() = prefs.getString("recent_minigame_ids", "")
            ?.split(",")
            ?.filter { it.isNotBlank() }
            ?: emptyList()
        set(v) = prefs.edit().putString("recent_minigame_ids", v.takeLast(5).joinToString(",")).apply()

    fun getUnlockedSet(key: String): MutableSet<String> =
        prefs.getStringSet(key, emptySet())?.toMutableSet() ?: mutableSetOf()

    fun saveUnlockedSet(key: String, set: Set<String>) {
        prefs.edit().putStringSet(key, set).apply()
    }
}
