package com.marchik60.galacticpawnshop

import android.content.Context
import androidx.compose.runtime.Immutable
import org.json.JSONArray
import org.json.JSONObject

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

    companion object {
        val winterAllowed: Set<DamageType> = setOf(
            DUST, RUST, WIRING, CRACK, CALIB, MECH, CHEM, ENERGY
        )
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

enum class ScavengeMechanic {
    // 5 для Космоса
    SPACE_LOCK_RINGS,       // Попадание в зелёную зону вращающегося кольца (4 кольца)
    SPACE_WIRE_CUT_ORDER,   // Отключение охранных реле по порядку за 60 сек
    SPACE_DEBRIS_SWEEP,     // Расчистка тяжёлых обломков от капсулы
    SPACE_CAPACITOR_TAP,    // Разрядка пульсирующих конденсаторов маяка
    SPACE_FREQ_HOLD,        // Удержание частоты глушилки в коридоре
    // 5 для Глубин
    SEA_SONAR_HUNT,         // Поиск сундука по частоте пинга сонара
    SEA_VALVE_ALIGN,        // Выравнивание 4 клапанов давления шлюза
    SEA_CLAM_PRY_TAP,       // Быстрое вскрытие створок гигантской раковины
    SEA_CURRENT_GUIDE,      // Проводка батискаф-клешни к реликвии
    SEA_GLYPH_SEQUENCE,     // Активация морских рун алтаря по очереди
    // 5 для Зимы
    WINTER_ICE_DRILL,       // Бурение ледяного керна без перегрева
    WINTER_SNOW_CLEAR,      // Сметание сугроба с почтового контейнера
    WINTER_FROST_DIAL,      // Подбор шифра крио-замка по точкам
    WINTER_KNOT_UNTIE,      // Развязывание ледяных узлов мешка саней
    WINTER_BEACON_JAM       // Перехват и глушение полярного маяка
}

@Immutable
data class ScavengeMinigameSpec(
    val id: String,
    val locationId: LocationId,
    val title: String,
    val taskHint: String,
    val mechanic: ScavengeMechanic,
    val timeLimitSec: Int = 60,
    val accentHex: Long = 0xFF00E5FF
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

data class CodexEntry(
    val title: String,
    val badge: String,
    val summary: String,
    val tips: List<String>
)

data class CodexCategory(
    val id: String,
    val icon: String,
    val title: String,
    val accentHex: Long,
    val entries: List<CodexEntry>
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

    var currentLocationId: LocationId
        get() = runCatching {
            LocationId.valueOf(prefs.getString("current_location", LocationId.SPACE.name) ?: LocationId.SPACE.name)
        }.getOrDefault(LocationId.SPACE)
        set(v) = prefs.edit().putString("current_location", v.name).apply()

    var selectedBg: String
        get() = prefs.getString("selected_bg", "bg_pawnshop_01") ?: "bg_pawnshop_01"
        set(v) = prefs.edit().putString("selected_bg", v).apply()

    var animatedBgEnabled: Boolean
        get() = prefs.getBoolean("animated_bg_enabled", true)
        set(v) = prefs.edit().putBoolean("animated_bg_enabled", v).apply()

    var soundEnabled: Boolean
        get() = prefs.getBoolean("sound_enabled", true)
        set(v) = prefs.edit().putBoolean("sound_enabled", v).apply()

    var lastExitTimestamp: Long
        get() = prefs.getLong("last_exit_ts", 0L)
        set(v) = prefs.edit().putLong("last_exit_ts", v).apply()

    var recentMinigameIds: List<String>
        get() = prefs.getString("recent_minigame_ids", "")
            ?.split(",")
            ?.filter { it.isNotBlank() }
            ?: emptyList()
        set(v) = prefs.edit().putString("recent_minigame_ids", v.takeLast(6).joinToString(",")).apply()

    var recentScavengeIds: List<String>
        get() = prefs.getString("recent_scavenge_ids", "")
            ?.split(",")
            ?.filter { it.isNotBlank() }
            ?: emptyList()
        set(v) = prefs.edit().putString("recent_scavenge_ids", v.takeLast(4).joinToString(",")).apply()

    fun getUnlockedSet(key: String): MutableSet<String> =
        prefs.getStringSet(key, emptySet())?.toMutableSet() ?: mutableSetOf()

    fun saveUnlockedSet(key: String, set: Set<String>) {
        prefs.edit().putStringSet(key, set).apply()
    }

    /** Сохранение прочности каждого инструмента по ID */
    fun saveToolDurabilities(toolsMap: Map<String, OwnedToolState>) {
        val obj = JSONObject()
        toolsMap.forEach { (id, state) ->
            if (!state.spec.isInfinite) {
                obj.put(id, state.durability.coerceIn(0, state.spec.maxDurability))
            }
        }
        prefs.edit().putString("tool_durabilities_json", obj.toString()).apply()
    }

    fun loadToolDurabilities(): Map<String, Int> {
        val result = mutableMapOf<String, Int>()
        runCatching {
            val raw = prefs.getString("tool_durabilities_json", "{}") ?: "{}"
            val obj = JSONObject(raw)
            obj.keys().forEach { key ->
                result[key] = obj.getInt(key).coerceAtLeast(0)
            }
        }
        return result
    }

    /** Сохранение и загрузка склада артефактов */
    fun saveWarehouse(items: List<RepairItemInstance>) {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(serializeRepairItem(item))
        }
        prefs.edit().putString("warehouse_json", arr.toString()).apply()
    }

    fun loadWarehouse(): List<RepairItemInstance> {
        val list = mutableListOf<RepairItemInstance>()
        runCatching {
            val arr = JSONArray(prefs.getString("warehouse_json", "[]") ?: "[]")
            for (i in 0 until arr.length()) {
                deserializeRepairItem(arr.getJSONObject(i))?.let { list.add(it) }
            }
        }
        return list
    }

    /** Сохранение и загрузка витрины */
    fun saveListings(listings: List<ShopListing>) {
        val arr = JSONArray()
        listings.forEach { l ->
            arr.put(JSONObject().apply {
                put("uid", l.uid)
                put("customTitle", l.customTitle)
                put("askPrice", l.askPrice)
                put("item", serializeRepairItem(l.item))
            })
        }
        prefs.edit().putString("listings_json", arr.toString()).apply()
    }

    fun loadListings(): List<ShopListing> {
        val list = mutableListOf<ShopListing>()
        runCatching {
            val arr = JSONArray(prefs.getString("listings_json", "[]") ?: "[]")
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val item = deserializeRepairItem(o.getJSONObject("item")) ?: continue
                list.add(
                    ShopListing(
                        uid = o.getString("uid"),
                        item = item,
                        customTitle = o.optString("customTitle", item.artifact.name),
                        askPrice = o.getInt("askPrice")
                    )
                )
            }
        }
        return list
    }

    /** Сохранение и загрузка статистики */
    fun saveStats(stats: GameStatistics) {
        prefs.edit()
            .putInt("stat_restored", stats.totalRestored)
            .putInt("stat_deals", stats.successfulDeals)
            .putInt("stat_ideal", stats.idealRestorations)
            .putInt("stat_best_profit", stats.bestProfit)
            .putInt("stat_earned", stats.totalEarned)
            .putInt("stat_scavenge", stats.scavengeCount)
            .putInt("stat_police", stats.policeVisits)
            .putLong("stat_seconds", stats.secondsPlayed)
            .apply()
    }

    fun loadStats(): GameStatistics = GameStatistics(
        totalRestored = prefs.getInt("stat_restored", 0),
        successfulDeals = prefs.getInt("stat_deals", 0),
        idealRestorations = prefs.getInt("stat_ideal", 0),
        bestProfit = prefs.getInt("stat_best_profit", 0),
        totalEarned = prefs.getInt("stat_earned", 0),
        scavengeCount = prefs.getInt("stat_scavenge", 0),
        policeVisits = prefs.getInt("stat_police", 0),
        secondsPlayed = prefs.getLong("stat_seconds", 0L)
    )

    fun resetAllProgress() {
        prefs.edit().clear().apply()
    }

    private fun serializeRepairItem(item: RepairItemInstance): JSONObject = JSONObject().apply {
        put("uid", item.uid)
        put("artId", item.artifact.id)
        put("cond", item.conditionPercent)
        put("activeDmg", item.activeDamage.name)
        put("secDmg", item.secondaryPending?.name ?: "")
        put("hack", item.usedHackJob)
        put("done", item.isCompleted)
        put("source", item.source)
    }

    private fun deserializeRepairItem(o: JSONObject): RepairItemInstance? {
        val art = GameCatalog.allArtifacts.firstOrNull { it.id == o.getString("artId") } ?: return null
        val activeDmg = runCatching { DamageType.valueOf(o.getString("activeDmg")) }.getOrDefault(art.primaryDamage)
        val secRaw = o.optString("secDmg", "")
        val secDmg = if (secRaw.isNotBlank()) runCatching { DamageType.valueOf(secRaw) }.getOrNull() else null
        return RepairItemInstance(
            uid = o.getString("uid"),
            artifact = art,
            conditionPercent = o.getInt("cond"),
            activeDamage = activeDmg,
            secondaryPending = secDmg,
            usedHackJob = o.optBoolean("hack", false),
            isCompleted = o.optBoolean("done", false),
            source = o.optString("source", "Клиент")
        )
    }
}
