package com.marchik60.galacticpawnshop

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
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
    LocationId.SPACE -> "loc_card_space"
    LocationId.SEA -> "loc_card_sea"
    LocationId.WINTER -> "loc_card_winter"
    LocationId.MAGIC -> "loc_card_magic"
    LocationId.TIME -> "loc_card_magic"
}

fun getTransitionBgDrawable(locationId: LocationId): String = when (locationId) {
    LocationId.SEA -> "transition_bg_sea"
    LocationId.WINTER -> "transition_bg_winter"
    else -> "transition_bg_space"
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
                            Color(0xFF040914).copy(alpha = 0.44f),
                            Color(0xFF040914).copy(alpha = 0.30f),
                            Color(0xFF040914).copy(alpha = 0.70f)
                        )
                    )
                )
        )

        AmbientLocationOverlay(locationId = locationId, isAnimatedBg = isAnimatedBg)
    }
}

/**
 * Кинематографическая заставка перелёта ракеты между секторами
 * Использует transition_bg_space / transition_bg_sea / transition_bg_winter, transition_rocket и transition_winter_front
 */
@Composable
fun SectorTransitionOverlay(
    targetLocation: LocationSpec,
    onFinished: () -> Unit
) {
    val bgRes = rememberDrawableRes(getTransitionBgDrawable(targetLocation.id))
    val rocketRes = rememberDrawableRes("transition_rocket")
    val winterFrontRes = rememberDrawableRes("transition_winter_front")

    val progress = remember { Animatable(0f) }
    val inf = rememberInfiniteTransition(label = "rocket_flight")
    val engineFlicker by inf.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.25f,
        animationSpec = infiniteRepeatable(tween(95, easing = LinearEasing), RepeatMode.Reverse),
        label = "flame"
    )
    val wobble by inf.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(420, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "wobble"
    )

    val streamParticles = remember {
        List(28) {
            Triple(Random.nextFloat(), Random.nextFloat(), 2f + Random.nextFloat() * 4.5f)
        }
    }

    LaunchedEffect(targetLocation.id) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 2350, easing = FastOutSlowInEasing)
        )
        delay(120L)
        onFinished()
    }

    val p = progress.value
    val palette = getSectorPalette(targetLocation.id)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF030712))
    ) {
        // 1. Фон перелёта с параллакс-зумом и плавным сдвигом
        if (bgRes != 0) {
            Image(
                painter = painterResource(id = bgRes),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val scale = 1.14f - p * 0.08f
                        scaleX = scale
                        scaleY = scale
                        translationX = (0.5f - p) * 65f
                    }
            )
        }

        // Лёгкая кинематографическая виньетка
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF020610).copy(alpha = 0.55f),
                            Color.Transparent,
                            Color(0xFF020610).copy(alpha = 0.78f)
                        )
                    )
                )
        )

        // 2. Потоковые частицы (звёзды / пузырьки воды / метель) + реактивный след
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            val rocketX = w * (0.16f + p * 0.68f)
            val arcY = sin(p * PI.toFloat()) * (h * 0.14f)
            val rocketY = h * (0.64f - p * 0.24f) - arcY + wobble * 7f

            // Реактивный след за соплом
            for (i in 1..14) {
                val t = i / 14f
                val trailX = rocketX - t * 190f
                val trailY = rocketY + t * 58f + sin((p * 24f + i).toDouble()).toFloat() * 5f
                val rad = (1f - t) * 18f * engineFlicker
                val col = when {
                    i < 4 -> Color.White
                    i < 9 -> Color(0xFFFFD54F)
                    else -> palette.primary
                }
                drawCircle(
                    color = col.copy(alpha = (1f - t) * 0.72f),
                    radius = rad,
                    center = Offset(trailX, trailY)
                )
            }

            // Встречный поток атмосферы/космоса/воды
            streamParticles.forEachIndexed { idx, (sx, sy, rad) ->
                val px = (((sx - p * (1.4f + (idx % 3) * 0.35f)) % 1f + 1f) % 1f) * w
                val py = sy * h
                when (targetLocation.id) {
                    LocationId.SEA -> {
                        drawCircle(
                            color = Color(0xFF80DEEA).copy(alpha = 0.55f),
                            radius = rad * 1.4f,
                            center = Offset(px, py)
                        )
                    }
                    LocationId.WINTER -> {
                        drawCircle(
                            color = Color.White.copy(alpha = 0.8f),
                            radius = rad * 1.2f,
                            center = Offset(px, py)
                        )
                    }
                    else -> {
                        drawLine(
                            color = Color.White.copy(alpha = 0.65f),
                            start = Offset(px, py),
                            end = Offset(px + 28f, py - 6f),
                            strokeWidth = rad * 0.7f
                        )
                    }
                }
            }
        }

        // 3. Ракета (transition_rocket)
        if (rocketRes != 0) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val rocketX = maxWidth * (0.12f + p * 0.62f)
                val arcOffset = (sin(p * PI.toFloat()) * 78f).dp
                val rocketY = maxHeight * (0.54f - p * 0.22f) - arcOffset

                Image(
                    painter = painterResource(id = rocketRes),
                    contentDescription = null,
                    modifier = Modifier
                        .offset(x = rocketX, y = rocketY)
                        .size(136.dp)
                        .graphicsLayer {
                            rotationZ = -18f + wobble * 3.5f + cos(p * PI.toFloat()) * -8f
                            translationY = wobble * 6f
                        }
                )
            }
        }

        // 4. Передний план сугробов при перелёте в Полярную Резиденцию
        if (targetLocation.id == LocationId.WINTER && winterFrontRes != 0) {
            Image(
                painter = painterResource(id = winterFrontRes),
                contentDescription = null,
                contentScale = ContentScale.FillWidth,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .graphicsLayer {
                        translationY = (1f - p) * 90f
                        translationX = -p * 30f
                    }
            )
        }

        // 5. Плашка курса перелёта внизу экрана
        GlassBevelPanel(
            accentColor = palette.primary,
            glassTop = palette.glassTop,
            glassBottom = palette.glassBottom,
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .systemBarsPadding()
                .padding(horizontal = 18.dp, vertical = 22.dp)
                .fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "ГИПЕРПРЫЖОК • КУРС ЗАДАН",
                        color = palette.primary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = targetLocation.name,
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = targetLocation.subtitle,
                        color = Color.White.copy(alpha = 0.78f),
                        fontSize = 11.sp
                    )
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .padding(start = 10.dp)
                        .background(palette.primary.copy(alpha = 0.2f), androidx.compose.foundation.shape.RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "${(p * 100).toInt()}%",
                        color = palette.primary,
                        fontWeight = FontWeight.Black,
                        fontSize = 14.sp
                    )
                }
            }
        }
    }
}
