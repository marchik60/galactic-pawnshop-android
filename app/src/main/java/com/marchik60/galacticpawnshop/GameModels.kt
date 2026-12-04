package com.marchik60.galacticpawnshop

import android.content.Context
import kotlin.random.Random

enum class GamePhase {
    ARRIVAL,      // Осмотр предмета и оценка
    WORKBENCH,    // Этап 1 ремонта: очистка от космической пыли
    SOLDERING,    // Этап 2 ремонта: пайка микросхемы
    BARGAIN,      // Торги с клиентом
    RESULT        // Итог сделки
}

enum class ArtifactType {
    TOASTER,
    HELMET,
    SMARTPHONE,
    WARP_CORE
}

enum class SpeciesType {
    SMUGGLER,     // Гуманоид-контрабандист
    ROBOT,        // Робот
    PIRATE,       // Циклоп-пират
    COLLECTOR     // Инопланетянка с антеннами
}

data class Artifact(
    val type: ArtifactType,
    val name: String,
    val description: String,
    val baseValue: Int,
    val rarityMultiplier: Float,
    val needsSoldering: Boolean
)

data class Customer(
    val name: String,
    val speciesName: String,
    val speciesType: SpeciesType,
    val artifact: Artifact,
    val initialOffer: Int,
    val maxBudget: Int,
    val patience: Int = 3
)

object GameGenerator {
    private val artifacts = listOf(
        Artifact(
            ArtifactType.TOASTER,
            "Плазменный тостер 2099",
            "Поджаривает хлеб антиматерией. Весь в саже и искрит.",
            140, 1.6f, needsSoldering = true
        ),
        Artifact(
            ArtifactType.HELMET,
            "Шлем космодесантника",
            "Поцарапанный визор и толстый слой лунной пыли.",
            260, 1.8f, needsSoldering = false
        ),
        Artifact(
            ArtifactType.SMARTPHONE,
            "Древний iPhone 15",
            "Доисторический артефакт с Земли. Отошел шлейф батареи.",
            420, 2.2f, needsSoldering = true
        ),
        Artifact(
            ArtifactType.WARP_CORE,
            "Ядро варп-двигателя",
            "Нестабильный контур и космический налёт.",
            340, 1.9f, needsSoldering = true
        )
    )

    private val customers = listOf(
        Triple("Зорг", "Контрабандист с Татуина", SpeciesType.SMUGGLER),
        Triple("Кси-9", "Робот-уборщик", SpeciesType.ROBOT),
        Triple("Капитан Векс", "Космический пират", SpeciesType.PIRATE),
        Triple("Лунара", "Коллекционер древностей", SpeciesType.COLLECTOR)
    )

    fun nextCustomer(): Customer {
        val (name, speciesName, speciesType) = customers.random()
        val item = artifacts.random()
        val buyPrice = (item.baseValue * Random.nextDouble(0.5, 0.75)).toInt()
        val maxSellPrice = (item.baseValue * item.rarityMultiplier).toInt()
        return Customer(
            name = name,
            speciesName = speciesName,
            speciesType = speciesType,
            artifact = item,
            initialOffer = buyPrice,
            maxBudget = maxSellPrice
        )
    }
}

class GameStorage(context: Context) {
    private val prefs = context.getSharedPreferences("galactic_pawnshop_prefs", Context.MODE_PRIVATE)

    var credits: Int
        get() = prefs.getInt("credits", 500)
        set(value) = prefs.edit().putInt("credits", value).apply()

    var crystals: Int
        get() = prefs.getInt("crystals", 5)
        set(value) = prefs.edit().putInt("crystals", value).apply()

    var brushLevel: Int
        get() = prefs.getInt("brush_level", 1)
        set(value) = prefs.edit().putInt("brush_level", value).apply()

    var autoScannerUnlocked: Boolean
        get() = prefs.getBoolean("auto_scanner", false)
        set(value) = prefs.edit().putBoolean("auto_scanner", value).apply()
}
