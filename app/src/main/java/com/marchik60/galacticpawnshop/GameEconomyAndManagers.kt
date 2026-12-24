package com.marchik60.galacticpawnshop

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import java.util.Calendar
import kotlin.random.Random

object EconomyBalance {
    const val MAX_OFFLINE_SECONDS = 30 * 60L
    const val MAX_DAILY_CRYSTAL_ADS = 3
    const val CRYSTALS_PER_AD = 5
    const val ENERGY_COST_PER_CR = 80
    const val ENERGY_CRYSTAL_REFILL_COST = 4
    const val VIP_CRYSTAL_COST = 35
    const val VIP_BONUS_CRYSTALS = 15
    const val VIP_BONUS_CREDITS = 2500
    const val POLICE_BRIBE_CREDITS = 450
    const val POLICE_BRIBE_CRYSTALS = 3
    const val GUARD_BRIBE_CREDITS = 220

    fun getMaxWarehouseSlots(isVip: Boolean): Int = if (isVip) 24 else 12
    fun getMaxShopListings(isVip: Boolean): Int = if (isVip) 8 else 4
    fun getMaxVisitors(isVip: Boolean): Int = if (isVip) 4 else 3

    fun expNeededForLevel(level: Int): Int = 100 + (level - 1) * 45

    fun getClientOfferRange(
        artifact: ArtifactSpec,
        conditionPercent: Int,
        trait: String,
        isVip: Boolean
    ): Pair<Int, Int> {
        val condFactor = 0.5f + (conditionPercent / 100f) * 0.85f
        val traitFactor = when (trait) {
            "Щедрый" -> 1.25f
            "Скупой" -> 0.82f
            "Подозрительный" -> 0.92f
            else -> 1.0f
        }
        val vipFactor = if (isVip) 1.15f else 1.0f
        val mid = (artifact.baseValue * condFactor * traitFactor * vipFactor).toInt().coerceAtLeast(50)
        return (mid * 0.85).toInt() to (mid * 1.22).toInt()
    }

    fun getBuyerAskTolerance(trait: String, isVip: Boolean): Float {
        val base = when (trait) {
            "Щедрый" -> 1.45f
            "Скупой" -> 1.08f
            "Подозрительный" -> 1.15f
            else -> 1.25f
        }
        return if (isVip) base + 0.12f else base
    }
}

object AdMediationStub {
    fun showRewardedAd(
        context: Context,
        placement: String,
        onRewarded: () -> Unit
    ) {
        onRewarded()
    }

    fun showInterstitialIfReady(
        context: Context,
        placement: String,
        onShowStubUi: () -> Unit
    ) {
        onShowStubUi()
    }
}

enum class PoliceViolationReason(
    val title: String,
    val description: String
) {
    HACK_JOB_REPORT(
        "ЖАЛОБА НА КУСТАРНЫЙ РЕМОНТ",
        "Покупатель обнаружил изоленту, жвачку и следы халтуры вместо сертифицированных запчастей! Патруль уже у дверей."
    ),
    BUYER_RAGE_CALL(
        "ВЫЗОВ ПАТРУЛЯ РАЗЪЯРЁННЫМ КЛИЕНТОМ",
        "Вы трижды сорвали торги и довели гостя до бешенства! Клиент вызвал полицию с проверкой лицензии ломбарда."
    ),
    CONTRABAND_SCAN(
        "РЕЙД ТАМОЖЕННОГО КОНТРОЛЯ",
        "Сканер зафиксировал нелегальные детали со свалки без декларации. Инспектор требует объяснений!"
    )
}

data class FloatingRewardEvent(
    val id: Long,
    val text: String,
    val color: Color
)

data class DailyRewardState(
    val dayStamp: String,
    val adsWatchedToday: Int
)

class DailyRewardManager(context: Context) {
    private val prefs = context.getSharedPreferences("galactic_daily_rewards_v1", Context.MODE_PRIVATE)

    fun getState(): DailyRewardState {
        val today = currentDayStamp()
        val savedDay = prefs.getString("day_stamp", "") ?: ""
        return if (savedDay != today) {
            prefs.edit().putString("day_stamp", today).putInt("ads_watched", 0).apply()
            DailyRewardState(today, 0)
        } else {
            DailyRewardState(today, prefs.getInt("ads_watched", 0))
        }
    }

    fun recordAdWatched(): DailyRewardState {
        val current = getState()
        val nextCount = (current.adsWatchedToday + 1).coerceAtMost(EconomyBalance.MAX_DAILY_CRYSTAL_ADS)
        prefs.edit().putString("day_stamp", current.dayStamp).putInt("ads_watched", nextCount).apply()
        return current.copy(adsWatchedToday = nextCount)
    }
}

class SoundFeedbackHelper {
    private val toneGen: ToneGenerator? = try {
        ToneGenerator(AudioManager.STREAM_MUSIC, 65)
    } catch (_: Exception) {
        null
    }

    fun playCoin(enabled: Boolean) {
        if (!enabled) return
        try {
            toneGen?.startTone(ToneGenerator.TONE_PROP_ACK, 90)
        } catch (_: Exception) {
        }
    }

    fun playSuccess(enabled: Boolean) {
        if (!enabled) return
        try {
            toneGen?.startTone(ToneGenerator.TONE_PROP_BEEP2, 140)
        } catch (_: Exception) {
        }
    }

    fun playAlarm(enabled: Boolean) {
        if (!enabled) return
        try {
            toneGen?.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 260)
        } catch (_: Exception) {
        }
    }

    fun release() {
        try {
            toneGen?.release()
        } catch (_: Exception) {
        }
    }
}

@Composable
fun AnimatedSectorBackground(
    bgName: String,
    locationId: LocationId
) {
    val bgRes = rememberDrawableRes(bgName)
    val isAnim = bgName.contains("_anim_")

    Box(modifier = Modifier.fillMaxSize()) {
        if (bgRes != 0) {
            Image(
                painter = painterResource(id = bgRes),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            val fallbackGrad = when (locationId) {
                LocationId.SEA -> listOf(Color(0xFF042238), Color(0xFF020C18))
                LocationId.WINTER -> listOf(Color(0xFF102A4C), Color(0xFF061020))
                else -> listOf(Color(0xFF131B38), Color(0xFF050812))
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(fallbackGrad))
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Black.copy(alpha = 0.28f),
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.42f)
                        )
                    )
                )
        )

        AmbientLocationOverlay(
            locationId = locationId,
            isAnimatedBg = isAnim
        )
    }
}

@Composable
fun rememberDrawableRes(name: String): Int {
    val context = LocalContext.current
    return remember(name) {
        if (name.isBlank()) return@remember 0
        val direct = context.resources.getIdentifier(name, "drawable", context.packageName)
        if (direct != 0) return@remember direct
        val fallbackName = resolveToolFallbackDrawable(name)
        if (fallbackName != null) {
            context.resources.getIdentifier(fallbackName, "drawable", context.packageName)
        } else {
            0
        }
    }
}

fun resolveToolFallbackDrawable(name: String): String? = when {
    name == "tool_hack_torch" -> "tool_solder_2"
    name == "tool_hack_magnet" -> "tool_calib_2"
    name == "tool_hack_fork" -> "tool_rust_1"
    name.startsWith("tool_sp_therm_") -> "tool_solder_${name.last()}"
    name.startsWith("tool_sp_mag_") -> "tool_calib_${name.last()}"
    name.startsWith("tool_sp_sonic_") -> "tool_clean_${name.last()}"
    name.startsWith("tool_sea_therm_") -> "tool_sea_solder_${name.last()}"
    name.startsWith("tool_sea_mag_") -> "tool_sea_calib_${name.last()}"
    name.startsWith("tool_sea_sonic_") -> "tool_sea_clean_${name.last()}"
    else -> null
}

fun getLocationCardDrawable(locId: LocationId): String = when (locId) {
    LocationId.SPACE -> "loc_space_preview"
    LocationId.SEA -> "loc_sea_preview"
    LocationId.WINTER -> "loc_winter_preview"
    LocationId.MAGIC -> "loc_magic_preview"
    LocationId.TIME -> "loc_time_preview"
}

fun currentDayStamp(): String {
    val cal = Calendar.getInstance()
    return "${cal.get(Calendar.YEAR)}-${cal.get(Calendar.DAY_OF_YEAR)}"
}
