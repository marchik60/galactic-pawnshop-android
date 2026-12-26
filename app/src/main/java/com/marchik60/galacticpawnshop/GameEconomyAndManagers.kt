package com.marchik60.galacticpawnshop

import android.content.Context
import kotlin.math.roundToInt
import kotlin.random.Random

object EconomyBalance {
    const val STARTING_CREDITS = 850
    const val STARTING_CRYSTALS = 15
    const val GUARD_BRIBE_CREDITS = 140
    const val MAX_BARGAIN_ROUNDS = 3

    fun calculateMarketPrice(spec: ArtifactSpec, condition: Float, scannerLevel: Int = 1): Int {
        val condFactor = 0.45f + condition.coerceIn(0f, 1f) * 1.15f
        val scannerBonus = 1.0f + (scannerLevel - 1) * 0.04f
        return (spec.baseValue * spec.rarity.multiplier * condFactor * scannerBonus)
            .roundToInt()
            .coerceAtLeast(30)
    }

    fun calculateRepairCost(spec: ArtifactSpec, condition: Float, workshopLevel: Int): Int {
        val missing = (1f - condition.coerceIn(0f, 1f)).coerceAtLeast(0.05f)
        val raw = spec.baseValue * 0.24f * missing * spec.rarity.multiplier
        val discount = (1.0f - (workshopLevel - 1) * 0.06f).coerceIn(0.6f, 1.0f)
        return (raw * discount).roundToInt().coerceAtLeast(15)
    }

    fun calculateInitialOffer(
        mode: TradeMode,
        fairPrice: Int,
        customer: CustomerSpec,
        charismaLevel: Int
    ): Int {
        val charismaShift = (charismaLevel - 1) * 0.03f
        return when (mode) {
            TradeMode.BUY_FROM_CUSTOMER -> {
                val askMult = (1.18f - (customer.generosity - 1.0f) * 0.25f - charismaShift).coerceIn(0.85f, 1.38f)
                (fairPrice * askMult).roundToInt().coerceAtLeast(20)
            }
            TradeMode.SELL_TO_CUSTOMER -> {
                val bidMult = (0.86f + (customer.generosity - 1.0f) * 0.22f + charismaShift).coerceIn(0.72f, 1.15f)
                (fairPrice * bidMult).roundToInt().coerceAtLeast(25)
            }
            TradeMode.CLIENT_REPAIR_ORDER -> {
                val rewardMult = (1.12f + (customer.generosity - 1.0f) * 0.20f + charismaShift).coerceIn(0.95f, 1.45f)
                (fairPrice * rewardMult).roundToInt().coerceAtLeast(45)
            }
        }
    }

    fun evaluateCounterOffer(
        visitor: ActiveVisitor,
        playerProposedPrice: Int,
        charismaLevel: Int
    ): CounterResult {
        val fair = visitor.fairPrice.coerceAtLeast(1)
        val proposed = playerProposedPrice.coerceAtLeast(1)
        val ratio = proposed.toFloat() / fair.toFloat()
        val charismaBonus = (charismaLevel - 1) * 0.03f

        return when (visitor.mode) {
            TradeMode.BUY_FROM_CUSTOMER -> {
                val minAcceptableRatio = (0.76f - charismaBonus).coerceIn(0.62f, 0.85f)
                when {
                    ratio >= 0.94f -> CounterResult(
                        accepted = true,
                        finalPrice = proposed,
                        newMood = DealMood.DELIGHTED,
                        reply = "Отличная цена! Беру кредиты, артефакт ваш!",
                        triggerPolice = false
                    )
                    ratio >= minAcceptableRatio -> {
                        val acceptedNow = Random.nextFloat() < (0.55f + charismaBonus)
                        if (acceptedNow) {
                            CounterResult(
                                accepted = true,
                                finalPrice = proposed,
                                newMood = DealMood.FRIENDLY,
                                reply = "Ладно, убедили! По рукам за $proposed 🪙.",
                                triggerPolice = false
                            )
                        } else {
                            val mid = ((proposed + visitor.counterOffer) / 2f).roundToInt()
                            CounterResult(
                                accepted = false,
                                finalPrice = mid,
                                newMood = DealMood.NEUTRAL,
                                reply = "Маловато... Давайте сойдёмся на $mid 🪙?",
                                triggerPolice = false
                            )
                        }
                    }
                    else -> {
                        val stepDown = (visitor.counterOffer * 0.94f).roundToInt().coerceAtLeast((fair * 0.80f).roundToInt())
                        val roundsOut = visitor.roundsLeft <= 1
                        CounterResult(
                            accepted = false,
                            finalPrice = stepDown,
                            newMood = if (roundsOut) DealMood.FURIOUS else DealMood.ANNOYED,
                            reply = if (roundsOut) "Вы издеваетесь?! Я ухожу!" else "Слишком дёшево! Минимум $stepDown 🪙.",
                            walkedAway = roundsOut,
                            triggerPolice = false
                        )
                    }
                }
            }

            TradeMode.SELL_TO_CUSTOMER,
            TradeMode.CLIENT_REPAIR_ORDER -> {
                val maxFairRatio = (1.28f + charismaBonus + (visitor.customer.generosity - 1.0f) * 0.25f)
                val scamRatio = (1.42f + charismaBonus)

                when {
                    ratio <= 1.08f -> CounterResult(
                        accepted = true,
                        finalPrice = proposed,
                        newMood = DealMood.DELIGHTED,
                        reply = "Честная рыночная цена! Оплачиваю $proposed 🪙 с удовольствием!",
                        triggerPolice = false
                    )
                    ratio <= maxFairRatio -> {
                        val chance = (0.68f - (ratio - 1.08f) * 1.4f + charismaBonus).coerceIn(0.25f, 0.85f)
                        if (Random.nextFloat() < chance) {
                            CounterResult(
                                accepted = true,
                                finalPrice = proposed,
                                newMood = DealMood.FRIENDLY,
                                reply = "Дороговато, но работа блестящая. Договорились за $proposed 🪙!",
                                triggerPolice = false
                            )
                        } else {
                            val mid = ((proposed + visitor.counterOffer) / 2f).roundToInt()
                            CounterResult(
                                accepted = false,
                                finalPrice = mid,
                                newMood = DealMood.ANNOYED,
                                reply = "Выше рынка! Максимум готов отдать $mid 🪙.",
                                walkedAway = visitor.roundsLeft <= 1,
                                triggerPolice = visitor.roundsLeft <= 1 && ratio > scamRatio
                            )
                        }
                    }
                    else -> {
                        val isScam = ratio >= scamRatio
                        val roundsOut = visitor.roundsLeft <= 1
                        val politeCap = (fair * 1.15f).roundToInt()
                        CounterResult(
                            accepted = false,
                            finalPrice = politeCap,
                            newMood = DealMood.FURIOUS,
                            reply = if (isScam) {
                                "Это грабёж! Цена в полтора раза выше средней рыночной ($fair 🪙)! Вызываю патруль!"
                            } else {
                                "Слишком завышено! Средняя цена по сектору $fair 🪙. Дам максимум $politeCap 🪙."
                            },
                            walkedAway = roundsOut || isScam,
                            triggerPolice = isScam
                        )
                    }
                }
            }
        }
    }
}

data class CounterResult(
    val accepted: Boolean,
    val finalPrice: Int,
    val newMood: DealMood,
    val reply: String,
    val walkedAway: Boolean = false,
    val triggerPolice: Boolean = false
)

object AdMediationStub {
    fun showRewardedAd(
        context: Context,
        placement: String,
        onRewardEarned: () -> Unit
    ) {
        onRewardEarned()
    }
}
