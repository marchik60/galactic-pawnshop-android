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
    get() = listOf(
        LocationSpec(
            id = LocationId.SPACE,
            name = "Орбитальный сектор",
            title = "Орбитальный сектор",
            subtitle = "Станция контрабандистов и дроидов",
            unlockCost = 0,
            regularBgs = listOf("bg_space_pawnshop", "bg_space_workshop"),
            shopBg = "bg_space_pawnshop",
            workshopBg = "bg_space_workshop",
            junkyardBg = "bg_space_junkyard",
            junkyardTitle = "Орбитальный отвал",
            guardTitle = "Дрон-патруль",
            guardDrawable = "guard_space_drone",
            accentColorHex = 0xFF00E5FF,
            secondaryColorHex = 0xFFFFB300,
            isBuiltIn = true
        ),
        LocationSpec(
            id = LocationId.SEA,
            name = "Глубоководный купол",
            title = "Глубоководный купол",
            subtitle = "Затонувшие архивы и батискафы",
            unlockCost = 1200,
            regularBgs = listOf("bg_sea_pawnshop", "bg_sea_workshop"),
            shopBg = "bg_sea_pawnshop",
            workshopBg = "bg_sea_workshop",
            junkyardBg = "bg_sea_junkyard",
            junkyardTitle = "Бездный отвал",
            guardTitle = "Гидро-страж",
            guardDrawable = "guard_sea_drone",
            accentColorHex = 0xFF18FFFF,
            secondaryColorHex = 0xFF69F0AE,
            isBuiltIn = true
        ),
        LocationSpec(
            id = LocationId.WINTER,
            name = "Полярная станция",
            title = "Полярная станция",
            subtitle = "Крио-хранилище и часовые башни",
            unlockCost = 2500,
            regularBgs = listOf("bg_winter_pawnshop", "bg_winter_workshop"),
            shopBg = "bg_winter_pawnshop",
            workshopBg = "bg_winter_workshop",
            junkyardBg = "bg_winter_junkyard",
            junkyardTitle = "Ледяной отвал",
            guardTitle = "Крио-патруль",
            guardDrawable = "guard_winter_drone",
            accentColorHex = 0xFF80D8FF,
            secondaryColorHex = 0xFFFFD54F,
            isBuiltIn = true
        )
    )

fun EconomyBalance.customersFor(locationId: LocationId): List<CustomerSpec> =
    GameCatalog.clientsForLocation(locationId)

val CustomerSpec.role: String get() = title
val CustomerSpec.dialogueLine: String get() = greeting
val ItemRarity.icon: String
    get() = when (this) {
        ItemRarity.COMMON -> "⚪"
        ItemRarity.RARE -> "💠"
        ItemRarity.LEGENDARY -> "👑"
    }
