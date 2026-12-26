package com.marchik60.galacticpawnshop

import kotlin.math.roundToInt

enum class LocationId(val index: Int, val code: String) {
    SPACE(0, "space"),
    SEA(1, "sea"),
    WINTER(2, "winter"),
    MAGIC(3, "magic"),
    CUSTOM(4, "custom")
}

enum class ItemRarity(val title: String, val multiplier: Float, val colorHex: Long) {
    COMMON("Обычный", 1.0f, 0xFF90A4AE),
    RARE("Редкий", 1.45f, 0xFF29B6F6),
    EPIC("Эпический", 2.1f, 0xFFAB47BC),
    LEGENDARY("Легендарный", 3.2f, 0xFFFFCA28)
}

enum class DamageType(val title: String, val toolCategory: String, val icon: String) {
    CORROSION("Коррозия и окисление", "Очистка", "🧪"),
    FRACTURE("Трещины и сколы", "Сварка", "⚡"),
    DISCHARGE("Разрядка ядра", "Энергия", "🔋"),
    MISALIGNMENT("Сбой калибровки", "Юстировка", "🔭"),
    ENCRUSTATION("Налёт и кристаллизация", "Полировка", "💎")
}

enum class DealMood(val title: String, val icon: String, val colorHex: Long) {
    DELIGHTED("В восторге!", "🤩", 0xFF00E676),
    FRIENDLY("Доволен сделкой", "😊", 0xFF69F0AE),
    NEUTRAL("Сдержан", "😐", 0xFFFFD54F),
    ANNOYED("Раздражён ценой", "😒", 0xFFFF9100),
    FURIOUS("В ярости! Грозит полицией!", "😡", 0xFFFF5252)
}

data class LocationSpec(
    val id: LocationId,
    val title: String,
    val subtitle: String,
    val unlockCost: Int,
    val shopBg: String,
    val workshopBg: String,
    val junkyardBg: String,
    val junkyardTitle: String,
    val guardTitle: String,
    val guardDrawable: String,
    val accentColorHex: Long,
    val secondaryColorHex: Long,
    val isBuiltIn: Boolean = true
)

data class ToolSpec(
    val id: String,
    val locationId: LocationId,
    val name: String,
    val category: String,
    val drawableName: String,
    val unlockCost: Int,
    val upgradeBaseCost: Int,
    val maxDurability: Int = 100,
    val description: String,
    val level: Int = 1,
    val durability: Int = 100,
    val unlocked: Boolean = false
) {
    val speedMultiplier: Float
        get() = (1.0f + (level - 1) * 0.25f) * (if (durability <= 0) 0.45f else 1.0f)

    val upgradeCost: Int
        get() = (upgradeBaseCost * (1.0 + (level - 1) * 0.65)).roundToInt()

    val repairCost: Int
        get() = ((maxDurability - durability) * (1.4 + level * 0.35)).roundToInt().coerceAtLeast(15)
}

data class ArtifactSpec(
    val id: String,
    val locationId: LocationId,
    val name: String,
    val lore: String,
    val drawableName: String,
    val rarity: ItemRarity,
    val baseValue: Int,
    val primaryDamage: DamageType,
    val secondaryDamage: DamageType,
    val junkyardOnly: Boolean = false,
    val minigameId: String = ""
)

data class CustomerSpec(
    val id: String,
    val locationId: LocationId,
    val name: String,
    val role: String,
    val drawableName: String,
    val greeting: String,
    val patience: Int,
    val generosity: Float,
    val riskFactor: Float
)

data class InventoryArtifact(
    val uid: String,
    val spec: ArtifactSpec,
    val condition: Float, // 0f..1f (1f = 100% идеально отреставрирован)
    val purchasePrice: Int,
    val isOnShowcase: Boolean = false,
    val showcasePrice: Int = 0
) {
    val isRestored: Boolean get() = condition >= 0.999f

    val estimatedMarketValue: Int
        get() {
            val condMult = 0.45f + condition * 1.15f
            return (spec.baseValue * spec.rarity.multiplier * condMult).roundToInt().coerceAtLeast(25)
        }
}

data class ActiveRepairTask(
    val uid: String,
    val spec: ArtifactSpec,
    val initialCondition: Float,
    val currentProgress: Float,
    val purchasePrice: Int,
    val repairCostPaid: Int,
    val isClientOrder: Boolean = false,
    val clientCustomer: CustomerSpec? = null,
    val clientOfferBonus: Int = 0
)

enum class TradeMode {
    BUY_FROM_CUSTOMER,
    SELL_TO_CUSTOMER,
    CLIENT_REPAIR_ORDER
}

data class ActiveVisitor(
    val uid: String,
    val customer: CustomerSpec,
    val mode: TradeMode,
    val artifact: ArtifactSpec,
    val artifactCondition: Float,
    val fairPrice: Int,
    val initialOffer: Int,
    val counterOffer: Int,
    val roundsLeft: Int,
    val mood: DealMood = DealMood.NEUTRAL,
    val dialogueLine: String = "",
    val showcaseItemUid: String? = null
)

data class PoliceRaidEvent(
    val reason: String,
    val fineAmount: Int,
    val confiscateItemUid: String?,
    val confiscateItemName: String?,
    val reputationPenalty: Int = 12
)

data class DailyQuest(
    val id: String,
    val title: String,
    val target: Int,
    val progress: Int,
    val rewardCredits: Int,
    val rewardCrystals: Int,
    val claimed: Boolean
)

data class UpgradeState(
    val workshopLevel: Int = 1,
    val showcaseSlots: Int = 3,
    val scannerLevel: Int = 1,
    val charismaLevel: Int = 1,
    val securityLevel: Int = 1
)

data class WorkshopSlotConfig(
    val slotIndex: Int,
    val toolId: String,
    val speedMultiplier: Float
)
