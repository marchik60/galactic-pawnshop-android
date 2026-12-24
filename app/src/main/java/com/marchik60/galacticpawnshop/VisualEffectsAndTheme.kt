package com.marchik60.galacticpawnshop

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Глобальный триггер визуальных вспышек: фонтан монет, искры ремонта, тряска экрана при тревоге.
 */
data class VisualJuiceBurst(
    val id: Long,
    val isGold: Boolean = true,
    val isAlert: Boolean = false,
    val accentColor: Color = Color(0xFFFFD54F)
)

/**
 * Пружинная физика нажатия на любую интерактивную плашку или карточку.
 */
fun Modifier.springPressScale(
    enabled: Boolean = true,
    pressedScale: Float = 0.94f,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "spring_press"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled,
            onClick = onClick
        )
}

/**
 * Объёмная тактильная 3D-кнопка в стиле дорогих Sci-Fi тайкунов:
 * нижняя тень-фаска, градиентный корпус, верхний стеклянный блик и прожим при тапе.
 */
@Composable
fun Tactile3DButton(
    text: String,
    modifier: Modifier = Modifier,
    icon: String? = null,
    topColor: Color = Color(0xFF00E5FF),
    bottomColor: Color = Color(0xFF00838F),
    rimColor: Color = Color(0xFF004D40),
    textColor: Color = Color(0xFF040A14),
    enabled: Boolean = true,
    height: Dp = 42.dp,
    fontSize: TextUnit = 12.sp,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val pressDepth by animateFloatAsState(
        targetValue = if (isPressed && enabled) 3.5f else 0f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 500f),
        label = "btn_depth"
    )

    val actualTop = if (enabled) topColor else Color(0xFF263238)
    val actualBottom = if (enabled) bottomColor else Color(0xFF1C2529)
    val actualRim = if (enabled) rimColor else Color(0xFF101619)
    val actualText = if (enabled) textColor else Color(0xFF78909C)

    Box(
        modifier = modifier
            .height(height + 4.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick
            )
    ) {
        // Нижняя 3D-фаска (подложка кнопки)
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(height)
                .clip(RoundedCornerShape(13.dp))
                .background(actualRim)
        )

        // Основное тело кнопки, смещающееся вниз при нажатии
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = pressDepth.dp)
                .fillMaxWidth()
                .height(height)
                .shadow(if (enabled) 8.dp else 0.dp, RoundedCornerShape(13.dp))
                .clip(RoundedCornerShape(13.dp))
                .background(Brush.verticalGradient(listOf(actualTop, actualBottom)))
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = if (enabled) 0.55f else 0.1f), Color.Transparent)
                    ),
                    shape = RoundedCornerShape(13.dp)
                )
                .padding(horizontal = 10.dp)
        ) {
            // Верхний глянцевый блик (стекло)
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(height * 0.44f)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = if (enabled) 0.28f else 0.04f), Color.Transparent)
                        )
                    )
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (icon != null) {
                    Text(text = icon, fontSize = (fontSize.value + 2f).sp)
                    Spacer(modifier = Modifier.width(5.dp))
                }
                Text(
                    text = text,
                    color = actualText,
                    fontSize = fontSize,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Бегущий голографический блик по рамке карточки (для VIP, редких находок и 100% реставрации).
 */
fun Modifier.shimmerBorderCard(
    borderColor: Color,
    cornerRadius: Dp = 16.dp,
    borderWidth: Dp = 1.5.dp,
    active: Boolean = true
): Modifier = composed {
    if (!active) {
        return@composed this.border(borderWidth, borderColor.copy(alpha = 0.5f), RoundedCornerShape(cornerRadius))
    }
    val inf = rememberInfiniteTransition(label = "shimmer_border")
    val shift by inf.animateFloat(
        initialValue = -300f,
        targetValue = 900f,
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Restart),
        label = "shimmer_shift"
    )
    this.drawWithContent {
        drawContent()
        val strokePx = borderWidth.toPx()
        val radiusPx = cornerRadius.toPx()
        val shimmerBrush = Brush.linearGradient(
            colors = listOf(
                borderColor.copy(alpha = 0.35f),
                Color.White.copy(alpha = 0.95f),
                borderColor,
                borderColor.copy(alpha = 0.35f)
            ),
            start = Offset(shift, 0f),
            end = Offset(shift + 260f, size.height)
        )
        drawRoundRect(
            brush = shimmerBrush,
            topLeft = Offset(strokePx / 2f, strokePx / 2f),
            size = Size(size.width - strokePx, size.height - strokePx),
            cornerRadius = CornerRadius(radiusPx, radiusPx),
            style = Stroke(width = strokePx)
        )
    }
}

/**
 * Плавный перекат чисел в HUD (счётчик кредитов и кристаллов).
 */
@Composable
fun AnimatedCounterText(
    targetValue: Int,
    color: Color = Color.White,
    fontSize: TextUnit = 13.sp,
    fontWeight: FontWeight = FontWeight.Black,
    suffix: String = ""
) {
    val animatedVal by animateIntAsState(
        targetValue = targetValue,
        animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
        label = "counter_roll"
    )
    Text(
        text = "$animatedVal$suffix",
        color = color,
        fontSize = fontSize,
        fontWeight = fontWeight,
        maxLines = 1
    )
}

/**
 * Голографическая витрина-капсула для зала сделок:
 * конус света снизу, неоновый подиум, стеклянный купол и парящий артефакт.
 */
@Composable
fun HoloShowcaseCapsule(
    listing: ShopListing,
    onRemove: () -> Unit
) {
    val inf = rememberInfiniteTransition(label = "holo_capsule")
    val floatY by inf.animateFloat(
        initialValue = -3.5f,
        targetValue = 3.5f,
        animationSpec = infiniteRepeatable(tween(1700, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "capsule_float"
    )
    val beamPulse by inf.animateFloat(
        initialValue = 0.22f,
        targetValue = 0.45f,
        animationSpec = infiniteRepeatable(tween(1400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "beam_pulse"
    )

    Box(
        modifier = Modifier
            .width(114.dp)
            .height(104.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF13264D).copy(alpha = 0.92f), Color(0xFF081124).copy(alpha = 0.96f))
                )
            )
            .shimmerBorderCard(
                borderColor = Color(0xFFFFD54F),
                cornerRadius = 14.dp,
                borderWidth = 1.2.dp
            )
            .padding(6.dp)
    ) {
        // Голографический луч проектора снизу
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val beamPath = Path().apply {
                moveTo(w * 0.28f, h * 0.72f)
                lineTo(w * 0.14f, h * 0.14f)
                lineTo(w * 0.86f, h * 0.14f)
                lineTo(w * 0.72f, h * 0.72f)
                close()
            }
            drawPath(
                path = beamPath,
                brush = Brush.verticalGradient(
                    listOf(
                        Color.Transparent,
                        Color(0xFF00E5FF).copy(alpha = beamPulse * 0.55f),
                        Color(0xFFFFD54F).copy(alpha = beamPulse)
                    )
                )
            )
            // Светящееся кольцо подиума
            drawOval(
                color = Color(0xFF00E5FF).copy(alpha = 0.75f),
                topLeft = Offset(w * 0.22f, h * 0.66f),
                size = Size(w * 0.56f, h * 0.12f),
                style = Stroke(width = 2.5f)
            )
        }

        // Кнопка снятия лота
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(18.dp)
                .clip(CircleShape)
                .background(Color(0xFF2B121C))
                .border(1.dp, Color(0xFFFF5252).copy(alpha = 0.7f), CircleShape)
                .clickable { onRemove() }
        ) {
            Text("✕", color = Color(0xFFFF8A80), fontSize = 9.sp, fontWeight = FontWeight.Black)
        }

        // Парящий артефакт в центре капсулы
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 6.dp)
                .graphicsLayer { translationY = floatY }
        ) {
            ArtifactThumbnail(drawableName = listing.item.spec.drawableName, size = 46)
        }

        // Название и золотой ценник внизу
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Text(
                text = listing.item.spec.name,
                color = Color.White,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xFFFFD54F).copy(alpha = 0.22f))
                    .padding(horizontal = 6.dp, vertical = 1.dp)
            ) {
                Text(
                    text = "🪙 ${listing.askingPrice} Cr",
                    color = Color(0xFFFFD54F),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }
    }
}

/**
 * Живая атмосфера поверх фонового арта каждого сектора:
 * Космос (звёздная пыль + энергетические сполохи),
 * Море (пузырьки + каустика воды),
 * Зима (снегопад + морозная кайма).
 */
@Composable
fun AmbientLocationOverlay(
    locationId: LocationId,
    isAnimatedBg: Boolean
) {
    val inf = rememberInfiniteTransition(label = "sector_ambient")
    val phase by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Restart),
        label = "ambient_phase"
    )
    val glowPulse by inf.animateFloat(
        initialValue = 0.14f,
        targetValue = 0.34f,
        animationSpec = infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "glow_pulse"
    )

    val particles = remember(locationId) {
        List(36) {
            ParticleSeed(
                x = Random.nextFloat(),
                y = Random.nextFloat(),
                speed = 0.4f + Random.nextFloat() * 0.9f,
                radius = 1.5f + Random.nextFloat() * 3.8f,
                drift = (Random.nextFloat() - 0.5f) * 0.08f
            )
        }
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        when (locationId) {
            LocationId.SEA -> {
                // Мягкое бирюзовое свечение сверху (лучи сквозь толщу воды)
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(
                            Color(0xFF00E5FF).copy(alpha = glowPulse * 0.65f),
                            Color.Transparent,
                            Color(0xFF004D40).copy(alpha = 0.25f)
                        )
                    )
                )
                // Поднимающиеся пузырьки воздуха
                particles.forEachIndexed { idx, p ->
                    val rawY = 1f - (((p.y + phase * p.speed) % 1f))
                    val swayX = sin((phase * 2f * PI + idx).toDouble()).toFloat() * 14f
                    val cx = (p.x * w + swayX).coerceIn(0f, w)
                    val cy = rawY * h
                    drawCircle(
                        color = Color(0xFF80DEEA).copy(alpha = 0.42f),
                        radius = p.radius * 1.25f,
                        center = Offset(cx, cy),
                        style = Stroke(width = 1.4f)
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.55f),
                        radius = p.radius * 0.35f,
                        center = Offset(cx - p.radius * 0.3f, cy - p.radius * 0.3f)
                    )
                }
            }

            LocationId.WINTER -> {
                // Ледяное северное сияние в верхней части
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(
                            Color(0xFF80D8FF).copy(alpha = glowPulse * 0.75f),
                            Color.Transparent
                        )
                    )
                )
                // Плавный снегопад
                particles.forEachIndexed { idx, p ->
                    val curY = ((p.y + phase * p.speed) % 1f) * h
                    val wind = sin((phase * 2f * PI + idx * 0.7).toDouble()).toFloat() * 18f
                    val curX = (((p.x + p.drift * phase) % 1f + 1f) % 1f) * w + wind
                    drawCircle(
                        color = Color.White.copy(alpha = 0.72f),
                        radius = p.radius * 1.1f,
                        center = Offset(curX, curY)
                    )
                }
            }

            else -> {
                // Космическая туманность и золотисто-лазурные пылинки
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF00E5FF).copy(alpha = glowPulse * 0.55f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.82f, h * 0.24f),
                        radius = w * 0.55f
                    ),
                    radius = w * 0.55f,
                    center = Offset(w * 0.82f, h * 0.24f)
                )
                particles.forEachIndexed { idx, p ->
                    val curX = (((p.x - phase * p.speed * 0.35f) % 1f) + 1f) % 1f * w
                    val curY = (((p.y - phase * p.speed * 0.18f) % 1f) + 1f) % 1f * h
                    val col = if (idx % 4 == 0) Color(0xFFFFD54F) else Color(0xFF80D8FF)
                    drawCircle(
                        color = col.copy(alpha = 0.55f),
                        radius = p.radius * 0.85f,
                        center = Offset(curX, curY)
                    )
                }
            }
        }
    }
}

private data class ParticleSeed(
    val x: Float,
    val y: Float,
    val speed: Float,
    val radius: Float,
    val drift: Float
)

/**
 * Фонтан золотых монет / неоновых искр при награде и красный стробоскоп при тревоге полиции.
 */
@Composable
fun RewardParticleBurstOverlay(
    burst: VisualJuiceBurst?
) {
    if (burst == null) return

    val progress = remember(burst.id) { Animatable(0f) }
    LaunchedEffect(burst.id) {
        progress.animateTo(1f, animationSpec = tween(durationMillis = 950, easing = FastOutSlowInEasing))
    }

    val sparks = remember(burst.id) {
        List(22) { idx ->
            val angle = (idx / 22f) * 2f * PI.toFloat() + Random.nextFloat() * 0.3f
            val velocity = 120f + Random.nextFloat() * 240f
            Triple(angle, velocity, 4f + Random.nextFloat() * 5f)
        }
    }

    val p = progress.value
    if (p >= 0.99f) return

    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        if (burst.isAlert) {
            val flashAlpha = (sin(p * PI * 4).toFloat().coerceAtLeast(0f)) * 0.36f
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Transparent, Color(0xFFFF1744).copy(alpha = flashAlpha)),
                    center = Offset(w / 2f, h / 2f),
                    radius = w * 0.75f
                )
            )
        }

        val origin = Offset(w * 0.5f, h * 0.52f)
        val targetHud = Offset(w * 0.36f, h * 0.05f)

        sparks.forEachIndexed { idx, (angle, vel, rad) ->
            // Сначала разлёт фонтаном, затем притяжение к счётчику монет вверху
            val burstX = origin.x + cos(angle) * vel * p
            val burstY = origin.y + sin(angle) * vel * p - (p * p * 140f)

            val finalX = if (burst.isGold) {
                burstX * (1f - p * p) + targetHud.x * (p * p)
            } else burstX

            val finalY = if (burst.isGold) {
                burstY * (1f - p * p) + targetHud.y * (p * p)
            } else burstY

            val alpha = (1f - p).coerceIn(0f, 1f)
            val color = if (burst.isGold) {
                if (idx % 2 == 0) Color(0xFFFFD54F) else Color(0xFFFFAB00)
            } else {
                burst.accentColor
            }

            rotate(p * 360f + idx * 25f, pivot = Offset(finalX, finalY)) {
                drawCircle(
                    color = color.copy(alpha = alpha),
                    radius = rad * (1f - p * 0.35f),
                    center = Offset(finalX, finalY)
                )
                drawCircle(
                    color = Color.White.copy(alpha = alpha * 0.8f),
                    radius = rad * 0.4f,
                    center = Offset(finalX - 1.5f, finalY - 1.5f)
                )
            }
        }
    }
}
