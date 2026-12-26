package com.marchik60.galacticpawnshop

import android.annotation.SuppressLint
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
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

@SuppressLint("DiscouragedApi")
@Composable
fun rememberDrawableRes(name: String, fallbackName: String = "ic_launcher_foreground"): Int {
    val context = LocalContext.current
    return remember(name, fallbackName) {
        val clean = name.substringBeforeLast(".")
        val id = context.resources.getIdentifier(clean, "drawable", context.packageName)
        if (id != 0) id else {
            val fb = context.resources.getIdentifier(fallbackName, "drawable", context.packageName)
            if (fb != 0) fb else android.R.drawable.ic_menu_gallery
        }
    }
}

@Composable
fun ArtifactThumbnail(
    drawableName: String,
    size: Int = 48,
    modifier: Modifier = Modifier
) {
    val resId = rememberDrawableRes(drawableName)
    Image(
        painter = painterResource(id = resId),
        contentDescription = drawableName,
        contentScale = ContentScale.Fit,
        modifier = modifier.size(size.dp)
    )
}

data class VisualJuiceBurst(
    val id: Long,
    val isGold: Boolean = true,
    val isAlert: Boolean = false,
    val accentColor: Color = Color(0xFFFFD54F)
)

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
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(height)
                .clip(RoundedCornerShape(13.dp))
                .background(actualRim)
        )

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
            .width(106.dp)
            .height(94.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF13264D).copy(alpha = 0.80f), Color(0xFF081124).copy(alpha = 0.88f))
                )
            )
            .shimmerBorderCard(
                borderColor = Color(0xFFFFD54F),
                cornerRadius = 14.dp,
                borderWidth = 1.2.dp
            )
            .padding(5.dp)
    ) {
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
            drawOval(
                color = Color(0xFF00E5FF).copy(alpha = 0.75f),
                topLeft = Offset(w * 0.22f, h * 0.66f),
                size = Size(w * 0.56f, h * 0.12f),
                style = Stroke(width = 2.5f)
            )
        }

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

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 4.dp)
                .graphicsLayer { translationY = floatY }
        ) {
            ArtifactThumbnail(drawableName = listing.item.artifact.drawableName, size = 40)
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Text(
                text = listing.customTitle.ifBlank { listing.item.artifact.name },
                color = Color.White,
                fontSize = 8.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xFFFFD54F).copy(alpha = 0.22f))
                    .padding(horizontal = 5.dp, vertical = 1.dp)
            ) {
                Text(
                    text = "🪙 ${listing.askPrice}",
                    color = Color(0xFFFFD54F),
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }
    }
}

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
        initialValue = 0.16f,
        targetValue = 0.42f,
        animationSpec = infiniteRepeatable(tween(2400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "glow_pulse"
    )

    val particles = remember(locationId) {
        List(42) {
            ParticleSeed(
                x = Random.nextFloat(),
                y = Random.nextFloat(),
                speed = 0.35f + Random.nextFloat() * 0.95f,
                radius = 1.6f + Random.nextFloat() * 4.2f,
                drift = (Random.nextFloat() - 0.5f) * 0.10f
            )
        }
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        when (locationId) {
            LocationId.SEA -> {
                for (ray in 0..4) {
                    val baseX = w * (0.12f + ray * 0.2f) + sin((phase * 2 * PI + ray).toDouble()).toFloat() * 28f
                    val rayPath = Path().apply {
                        moveTo(baseX - 24f, 0f)
                        lineTo(baseX + 34f, 0f)
                        lineTo(baseX + 115f, h * 0.72f)
                        lineTo(baseX - 65f, h * 0.72f)
                        close()
                    }
                    drawPath(
                        path = rayPath,
                        brush = Brush.verticalGradient(
                            listOf(
                                Color(0xFF18FFFF).copy(alpha = glowPulse * 0.42f),
                                Color(0xFF00B0FF).copy(alpha = 0.08f),
                                Color.Transparent
                            )
                        )
                    )
                }
                particles.forEachIndexed { idx, p ->
                    val rawY = 1f - (((p.y + phase * p.speed) % 1f))
                    val swayX = sin((phase * 2f * PI + idx).toDouble()).toFloat() * 16f
                    val cx = (p.x * w + swayX).coerceIn(0f, w)
                    val cy = rawY * h
                    drawCircle(
                        color = Color(0xFF84FFFF).copy(alpha = 0.52f),
                        radius = p.radius * 1.3f,
                        center = Offset(cx, cy),
                        style = Stroke(width = 1.5f)
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.7f),
                        radius = p.radius * 0.38f,
                        center = Offset(cx - p.radius * 0.3f, cy - p.radius * 0.3f)
                    )
                }
            }

            LocationId.WINTER -> {
                val auroraPath = Path().apply {
                    moveTo(0f, h * 0.14f)
                    for (step in 0..10) {
                        val sx = (step / 10f) * w
                        val sy = h * 0.15f + sin((phase * 2 * PI + step * 0.7).toDouble()).toFloat() * 34f
                        lineTo(sx, sy)
                    }
                    lineTo(w, 0f)
                    lineTo(0f, 0f)
                    close()
                }
                drawPath(
                    path = auroraPath,
                    brush = Brush.verticalGradient(
                        listOf(
                            Color(0xFF69F0AE).copy(alpha = glowPulse * 0.55f),
                            Color(0xFF40C4FF).copy(alpha = glowPulse * 0.45f),
                            Color.Transparent
                        )
                    )
                )
                particles.forEachIndexed { idx, p ->
                    val curY = ((p.y + phase * p.speed) % 1f) * h
                    val wind = sin((phase * 2f * PI + idx * 0.7).toDouble()).toFloat() * 22f
                    val curX = (((p.x + p.drift * phase) % 1f + 1f) % 1f) * w + wind
                    drawCircle(
                        color = Color.White.copy(alpha = 0.85f),
                        radius = p.radius * 1.15f,
                        center = Offset(curX, curY)
                    )
                }
            }

            else -> {
                val orbitCenter = Offset(w * 0.5f, h * 0.32f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF00E5FF).copy(alpha = glowPulse * 0.48f),
                            Color(0xFFD500F9).copy(alpha = glowPulse * 0.22f),
                            Color.Transparent
                        ),
                        center = orbitCenter,
                        radius = w * 0.62f
                    ),
                    radius = w * 0.62f,
                    center = orbitCenter
                )
                rotate(phase * 360f, pivot = orbitCenter) {
                    drawCircle(
                        color = Color(0xFF00E5FF).copy(alpha = 0.16f),
                        radius = w * 0.36f,
                        center = orbitCenter,
                        style = Stroke(
                            width = 2f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(24f, 18f), 0f)
                        )
                    )
                }
                particles.forEachIndexed { idx, p ->
                    val curX = (((p.x - phase * p.speed * 0.35f) % 1f) + 1f) % 1f * w
                    val curY = (((p.y - phase * p.speed * 0.18f) % 1f) + 1f) % 1f * h
                    val col = when (idx % 3) {
                        0 -> Color(0xFFFFD54F)
                        1 -> Color(0xFF00E5FF)
                        else -> Color(0xFFE040FB)
                    }
                    drawCircle(
                        color = col.copy(alpha = 0.65f),
                        radius = p.radius * 0.9f,
                        center = Offset(curX, curY)
                    )
                }
            }
        }
    }
}

@Composable
fun NeonCountdownBadge(
    remainingSec: Int,
    label: String = "ТАЙМЕР",
    modifier: Modifier = Modifier
) {
    val isUrgent = remainingSec <= 90
    val mins = (remainingSec.coerceAtLeast(0)) / 60
    val secs = (remainingSec.coerceAtLeast(0)) % 60

    val inf = rememberInfiniteTransition(label = "timer_pulse")
    val pulseScale by inf.animateFloat(
        initialValue = 1f,
        targetValue = if (isUrgent) 1.07f else 1.02f,
        animationSpec = infiniteRepeatable(
            tween(if (isUrgent) 380 else 900, easing = FastOutSlowInEasing),
            RepeatMode.Reverse
        ),
        label = "t_scale"
    )
    val borderGlow by inf.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(450), RepeatMode.Reverse),
        label = "t_glow"
    )

    val mainColor = when {
        remainingSec <= 60 -> Color(0xFFFF1744)
        remainingSec <= 180 -> Color(0xFFFF9100)
        else -> Color(0xFF00E5FF)
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
            .graphicsLayer {
                scaleX = pulseScale
                scaleY = pulseScale
            }
            .shadow(10.dp, RoundedCornerShape(12.dp), ambientColor = mainColor, spotColor = mainColor)
            .clip(RoundedCornerShape(12.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(Color(0xFF090F1E), mainColor.copy(alpha = 0.28f))
                )
            )
            .border(1.8.dp, mainColor.copy(alpha = borderGlow), RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(text = if (isUrgent) "🚨" else "⏱️", fontSize = 14.sp)
        Column {
            Text(
                text = label,
                color = mainColor,
                fontSize = 8.5.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.7.sp
            )
            Text(
                text = "%02d:%02d".format(mins, secs),
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.sp
            )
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
