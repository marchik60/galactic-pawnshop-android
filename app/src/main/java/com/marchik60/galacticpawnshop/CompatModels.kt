package com.marchik60.galacticpawnshop

import androidx.compose.runtime.Immutable

@Immutable
data class InventoryArtifact(
    val uid: String,
    val spec: ArtifactSpec,
    val condition: Float = 0.5f,
    val purchasePrice: Int = 0,
    val repairCostPaid: Int = 0,
    val isRestored: Boolean = false,
    val activeDamage: DamageType = spec.primaryDamage,
    val secondaryPending: DamageType? = spec.secondaryDamage,
    val usedHackJob: Boolean = false
) {
    val artifact: ArtifactSpec get() = spec
    val artifactCondition: Float get() = condition

    fun toRepairItemInstance(): RepairItemInstance = RepairItemInstance(
        uid = uid,
        artifact = spec,
        conditionPercent = (condition * 100f).toInt().coerceIn(0, 100),
        activeDamage = activeDamage,
        secondaryPending = secondaryPending,
        usedHackJob = usedHackJob,
        isCompleted = isRestored
    )
}

data class ActiveRepairTask(
    val uid: String,
    val spec: ArtifactSpec,
    val condition: Float,
    val currentProgress: Float = 0f,
    val purchasePrice: Int = 0,
    val repairCostPaid: Int = 0,
    val isClientOrder: Boolean = false,
    val clientCustomer: CustomerSpec? = null,
    val activeDamage: DamageType = spec.primaryDamage,
    val secondaryPending: DamageType? = spec.secondaryDamage
) {
    val artifact: ArtifactSpec get() = spec
    val artifactCondition: Float get() = condition
}

data class PoliceRaidEvent(
    val reason: String,
    val fineAmount: Int,
    val reputationPenalty: Int = 8,
    val confiscateItemUid: String? = null,
    val confiscateItemName: String? = null
)

data class DailyQuest(
    val id: String,
    val title: String,
    val progress: Int,
    val target: Int,
    val rewardCredits: Int,
    val rewardCrystals: Int = 0,
    val claimed: Boolean = false
)

val EconomyBalance.builtInLocations: List<LocationSpec>
    get() = GameCatalog.locations.filterNot { it.isLocked }

fun EconomyBalance.customersFor(locationId: LocationId): List<CustomerSpec> = when (locationId) {
    LocationId.SPACE -> GameCatalog.spaceClients
    LocationId.SEA -> GameCatalog.seaClients
    LocationId.WINTER -> GameCatalog.winterClients
    else -> GameCatalog.allClients
}

val CustomerSpec.role: String get() = title
val CustomerSpec.dialogueLine: String get() = greeting

val ItemRarity.icon: String
    get() = when (this) {
        ItemRarity.COMMON -> "⚪"
        ItemRarity.RARE -> "💠"
        ItemRarity.LEGENDARY -> "👑"
    }

val DealMood.colorHex: Long
    get() = when (this) {
        DealMood.DELIGHTED -> 0xFF00E676
        DealMood.FRIENDLY -> 0xFF69F0AE
        DealMood.NEUTRAL -> 0xFF00E5FF
        DealMood.ANNOYED -> 0xFFFFB300
        DealMood.FURIOUS -> 0xFFFF5252
    }

val DealMood.icon: String
    get() = when (this) {
        DealMood.DELIGHTED -> "🤩"
        DealMood.FRIENDLY -> "🙂"
        DealMood.NEUTRAL -> "😐"
        DealMood.ANNOYED -> "😒"
        DealMood.FURIOUS -> "😡"
    }

val DealMood.title: String
    get() = when (this) {
        DealMood.DELIGHTED -> "В восторге"
        DealMood.FRIENDLY -> "Расположен"
        DealMood.NEUTRAL -> "Нейтрально"
        DealMood.ANNOYED -> "Раздражён"
        DealMood.FURIOUS -> "В ярости"
    }

val ActiveVisitor.artifact: ArtifactSpec get() = item.artifact
val ActiveVisitor.artifactCondition: Float get() = (item.conditionPercent / 100f).coerceIn(0f, 1f)
val ActiveVisitor.dialogueLine: String get() = lastMessage
