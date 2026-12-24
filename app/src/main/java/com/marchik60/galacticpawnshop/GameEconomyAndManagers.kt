package com.marchik60.galacticpawnshop

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource

enum class MainTab {
    SHOP, WORKSHOP, TOOLS
}

data class FloatingRewardEvent(
    val id: Long,
    val text: String,
    val color: Color
)

enum class PoliceViolationReason(val title: String, val description: String) {
    HACK_JOB_REPORT(
        "ЖАЛОБА НА КУСТАРНЫЙ РЕМОНТ",
        "Покупатель обнаружил халтурную пайку в артефакте и вызвал патруль сектора!"
    ),
    CONTRABAND_SCAN(
        "ТРЕВОГА ПЕРИМЕТРА СВАЛКИ",
        "Охранный дроид передал ваши координаты галактической полиции!"
    ),
    BUYER_RAGE_CALL(
        "ДОНОС НЕДОВОЛЬНОГО КЛИЕНТА",
        "Разгневанный посетитель обвинил лавку в мошенничестве с ценами!"
    )
}

object EconomyBalance {
    const val MAX_OFFLINE_SECONDS = 3600L
    const val ENERGY_COST_PER_CR = 45
    const val ENERGY_CRYSTAL_REFILL_COST = 3
    const val MAX_DAILY_CRYSTAL_ADS = 5
    const val CRYSTALS_PER_AD = 4
    const val VIP_CRYSTAL_COST = 35
    const val VIP_BONUS_CREDITS = 1500
    const val VIP_BONUS_CRYSTALS = 10
    const val GUARD_BRIBE_CREDITS = 180
    const val POLICE_BRIBE_CREDITS = 320
    const val POLICE_BRIBE_CRYSTALS = 6

    fun expNeededForLevel(level: Int): Int = 100 + (level - 1) * 65
    fun getMaxWarehouseSlots(isVip: Boolean): Int = if (isVip) 24 else 12
    fun getMaxShopListings(isVip: Boolean): Int = if (isVip) 8 else 4
    fun getMaxVisitors(isVip: Boolean): Int = if (isVip) 4 else 3

    fun estimateArtifactValue(item: RepairItemInstance): Int {
        val base = item.artifact.baseValue
        val condFactor = 0.35f + (item.conditionPercent / 100f) * 0.85f
        val hackPenalty = if (item.usedHackJob) 0.72f else 1.0f
        return (base * condFactor * hackPenalty).toInt().coerceAtLeast(25)
    }

    fun getBuyerAskTolerance(trait: String, isVip: Boolean): Float {
        val base = when (trait) {
            "Щедрый" -> 1.38f
            "Честный" -> 1.26f
            "Обычный" -> 1.18f
            "Подозрительный" -> 1.12f
            "Скупой" -> 1.06f
            else -> 1.18f
        }
        return if (isVip) base + 0.12f else base
    }
}

data class DailyRewardState(
    val adsWatchedToday: Int = 0
)

class DailyRewardManager(context: Context) {
    private val prefs = context.getSharedPreferences("galactic_daily_v7", Context.MODE_PRIVATE)

    fun getState(): DailyRewardState {
        val dayKey = System.currentTimeMillis() / 86_400_000L
        val savedDay = prefs.getLong("day_key", -1L)
        if (savedDay != dayKey) {
            prefs.edit().putLong("day_key", dayKey).putInt("ads_count", 0).apply()
            return DailyRewardState(0)
        }
        return DailyRewardState(prefs.getInt("ads_count", 0))
    }

    fun recordAdWatched(): DailyRewardState {
        val cur = getState()
        val next = cur.adsWatchedToday + 1
        prefs.edit().putInt("ads_count", next).apply()
        return DailyRewardState(next)
    }
}

class SoundFeedbackHelper {
    private var toneGen: ToneGenerator? = try {
        ToneGenerator(AudioManager.STREAM_MUSIC, 65)
    } catch (_: Exception) {
        null
    }

    fun playCoin(enabled: Boolean) {
        if (!enabled) return
        try {
            toneGen?.startTone(ToneGenerator.TONE_PROP_ACK, 90)
        } catch (_: Exception) {}
    }

    fun playSuccess(enabled: Boolean) {
        if (!enabled) return
        try {
            toneGen?.startTone(ToneGenerator.TONE_PROP_BEEP2, 140)
        } catch (_: Exception) {}
    }

    fun playAlarm(enabled: Boolean) {
        if (!enabled) return
        try {
            toneGen?.startTone(ToneGenerator.TONE_CDMA_ABBR_ALERT, 260)
        } catch (_: Exception) {}
    }

    fun release() {
        try {
            toneGen?.release()
        } catch (_: Exception) {}
        toneGen = null
    }
}

object AdMediationStub {
    fun showRewardedAd(context: Context, placement: String, onRewarded: () -> Unit) {
        onRewarded()
    }

    fun showInterstitialIfReady(context: Context, placement: String, onShowStubDialog: () -> Unit) {
        onShowStubDialog()
    }
}

@Composable
fun rememberDrawableRes(name: String): Int {
    val context = LocalContext.current
    return remember(name) {
        if (name.isBlank()) 0
        else context.resources.getIdentifier(name, "drawable", context.packageName)
    }
}

fun getLocationCardDrawable(locationId: LocationId): String = when (locationId) {
    LocationId.SPACE -> "bg_pawnshop_01"
    LocationId.SEA -> "bg_sea_01"
    LocationId.WINTER -> "bg_winter_01"
    LocationId.MAGIC -> "bg_pawnshop_02"
    LocationId.TIME -> "bg_pawnshop_03"
}

@Composable
fun AnimatedSectorBackground(
    bgName: String,
    locationId: LocationId,
    isAnimatedBg: Boolean = true
) {
    val bgRes = rememberDrawableRes(bgName)
    val inf = rememberInfiniteTransition(label = "bg_pan")
    val pan by inf.animateFloat(
        initialValue = 1.02f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(tween(9000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "bg_zoom"
    )

    Box(modifier = Modifier.fillMaxSize()) {
        if (bgRes != 0) {
            Image(
                painter = painterResource(id = bgRes),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val scale = if (isAnimatedBg) pan else 1.02f
                        scaleX = scale
                        scaleY = scale
                    }
            )
        } else {
            val grad = when (locationId) {
                LocationId.SEA -> listOf(Color(0xFF04263B), Color(0xFF020D17))
                LocationId.WINTER -> listOf(Color(0xFF102A4A), Color(0xFF060E1C))
                else -> listOf(Color(0xFF0D1836), Color(0xFF050812))
            }
            Box(modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(grad)))
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF040914).copy(alpha = 0.48f),
                            Color(0xFF040914).copy(alpha = 0.35f),
                            Color(0xFF040914).copy(alpha = 0.72f)
                        )
                    )
                )
        )

        AmbientLocationOverlay(locationId = locationId, isAnimatedBg = isAnimatedBg)
    }
}
