package com.marchik60.galacticpawnshop

import kotlin.random.Random

enum class GamePhase {
    ARRIVAL,    // Осмотр предмета и оценка
    WORKBENCH,  // Ремонт и очистка от космической пыли
    BARGAIN,    // Торги с клиентом
    RESULT      // Итог сделки
}

data class Artifact(
    val name: String,
    val description: String,
    val baseValue: Int,        // Базовая цена чистого предмета
    val rarityMultiplier: Float
)

data class Customer(
    val name: String,
    val species: String,
    val artifact: Artifact,
    val initialOffer: Int,     // Сколько просит клиент на старте
    val maxBudget: Int,        // Максимум, за который удастся продать после ремонта
    val patience: Int = 3      // Попытки торга
)

object GameGenerator {
    private val artifacts = listOf(
        Artifact("Плазменный тостер 2099", "Поджаривает хлеб антиматерией. Весь в саже.", 120, 1.5f),
        Artifact("Шлем космодесантника", "Треснутый визор и слой лунной пыли.", 250, 1.8f),
        Artifact("Древний iPhone 15", "Доисторический артефакт с Земли.", 400, 2.2f),
        Artifact("Ядро варп-двигателя", "Фонит, но после полировки сойдет за лампу.", 300, 1.7f)
    )

    private val customers = listOf(
        "Зорг" to "Контрабандист с Татуина",
        "Кси-9" to "Робот-уборщик",
        "Капитан Векс" to "Космический пират",
        "Лунара" to "Коллекционер древностей"
    )

    fun nextCustomer(): Customer {
        val (name, species) = customers.random()
        val item = artifacts.random()
        val buyPrice = (item.baseValue * Random.nextDouble(0.5, 0.8)).toInt()
        val maxSellPrice = (item.baseValue * item.rarityMultiplier).toInt()
        return Customer(
            name = name,
            species = species,
            artifact = item,
            initialOffer = buyPrice,
            maxBudget = maxSellPrice
        )
    }
}
