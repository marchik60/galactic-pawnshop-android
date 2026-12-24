package com.marchik60.galacticpawnshop

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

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
        val hackPenalty = if (item.isHackRepaired) 0.72f else 1.0f
        return (base * condFactor * hackPenalty).toInt().coerceAtLeast(25)
    }

    fun getBuyerAskTolerance(mood: VisitorMood, isVip: Boolean): Float {
        val base = when (mood) {
            VisitorMood.GENEROUS -> 1.38f
            VisitorMood.FRIENDLY -> 1.26f
            VisitorMood.NEUTRAL -> 1.18f
            VisitorMood.IMPATIENT -> 1.10f
            VisitorMood.STRICT -> 1.06f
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
    LocationId.SPACE -> "bg_space_shop"
    LocationId.SEA -> "bg_sea_shop"
    LocationId.WINTER -> "bg_winter_shop"
    LocationId.MAGIC -> "bg_magic_shop"
}

@Composable
fun AnimatedSectorBackground(
    bgName: String,
    locationId: LocationId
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
                        scaleX = pan
                        scaleY = pan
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

        AmbientLocationOverlay(locationId = locationId, isAnimatedBg = true)
    }
}

@Composable
fun SplashIntroScreen(onFinished: () -> Unit) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, animationSpec = tween(1650, easing = FastOutSlowInEasing))
        delay(220L)
        onFinished()
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF0A1633), Color(0xFF040711))))
            .padding(24.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("🚀", fontSize = 64.sp)
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "ГАЛАКТИЧЕСКИЙ ЛОМБАРД",
                color = Color(0xFF00E5FF),
                fontSize = 22.sp,
                fontWeight = FontWeight.Black,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Скупай реликвии • Реставрируй • Торгуйся",
                color = Color(0xFFFFD54F),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(22.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.72f)
                    .height(8.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF16274D))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(progress.value)
                        .background(Brush.horizontalGradient(listOf(Color(0xFF00E5FF), Color(0xFF69F0AE))))
                )
            }
        }
    }
}

@Composable
fun SectorTransitionOverlay(
    targetLocation: LocationSpec,
    onAnimationComplete: () -> Unit
) {
    val flight = remember { Animatable(0f) }
    LaunchedEffect(targetLocation.id) {
        flight.animateTo(1f, animationSpec = tween(1500, easing = FastOutSlowInEasing))
        onAnimationComplete()
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF050B1C), Color(0xFF0B1C3D))))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            repeat(28) { i ->
                val x = ((i * 73) % 100) / 100f * w
                val y = ((i * 41 + (flight.value * 900).toInt()) % 100) / 100f * h
                drawLine(
                    color = Color(0xFF80D8FF).copy(alpha = 0.55f),
                    start = Offset(x, y),
                    end = Offset(x, y + 48f),
                    strokeWidth = 3f
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier.graphicsLayer {
                    translationY = (0.5f - flight.value) * 140f
                }
            ) {
                Text("🚀", fontSize = 68.sp)
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "ГИПЕРПРЫЖОК В СЕКТОР",
                color = Color(0xFF00E5FF),
                fontSize = 12.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.2.sp
            )
            Text(
                text = targetLocation.name.uppercase(),
                color = Color(0xFFFFD54F),
                fontSize = 20.sp,
                fontWeight = FontWeight.Black
            )
        }
    }
}
