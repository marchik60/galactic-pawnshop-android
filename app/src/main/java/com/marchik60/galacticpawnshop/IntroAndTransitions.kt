package com.marchik60.galacticpawnshop

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun SplashIntroScreen(
    onFinished: () -> Unit
) {
    val progress = remember { Animatable(0f) }
    val introBgRes = rememberDrawableRes("bg_intro_loading")

    val loadingHints = remember {
        listOf(
            "Калибруем квантовые весы ломбарда...",
            "Протираем витрины космического сектора...",
            "Прогреваем паяльники и плазменные резаки...",
            "Проверяем радары орбитальной свалки...",
            "Открываем шлюз для первых посетителей!"
        )
    }

    LaunchedEffect(Unit) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 3600, easing = FastOutSlowInEasing)
        )
        delay(220L)
        onFinished()
    }

    val hintIndex = ((progress.value * (loadingHints.size - 1)).toInt()).coerceIn(0, loadingHints.lastIndex)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF040814))
    ) {
        if (introBgRes != 0) {
            Image(
                painter = painterResource(id = introBgRes),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0xFF040814).copy(alpha = 0.55f),
                                Color(0xFF040814).copy(alpha = 0.25f),
                                Color(0xFF040814).copy(alpha = 0.88f)
                            )
                        )
                    )
            )
        } else {
            val stars = remember { List(55) { Triple(Random.nextFloat(), Random.nextFloat(), Random.nextFloat() * 2.8f + 1f) } }
            Canvas(modifier = Modifier.fillMaxSize()) {
                stars.forEach { (sx, sy, r) ->
                    drawCircle(
                        color = Color(0xFF80D8FF).copy(alpha = 0.65f),
                        radius = r,
                        center = Offset(sx * size.width, sy * size.height)
                    )
                }
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(horizontal = 24.dp, vertical = 28.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFF00E5FF).copy(alpha = 0.16f))
                        .border(1.dp, Color(0xFF00E5FF).copy(alpha = 0.6f), RoundedCornerShape(50))
                        .padding(horizontal = 14.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "GALACTIC PAWNSHOP • 3026",
                        color = Color(0xFF80D8FF),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.2.sp
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "ГАЛАКТИЧЕСКИЙ\nЛОМБАРД",
                    color = Color.White,
                    fontSize = 30.sp,
                    lineHeight = 34.sp,
                    fontWeight = FontWeight.Black,
                    textAlign = TextAlign.Center
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = loadingHints[hintIndex],
                    color = Color(0xFFE0F7FA),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(10.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(14.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF0D172E))
                        .border(1.dp, Color(0xFF00E5FF).copy(alpha = 0.55f), CircleShape)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(progress.value.coerceIn(0.03f, 1f))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0xFF00B0FF), Color(0xFF00E5FF), Color(0xFFFFD54F))
                                )
                            )
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Загрузка секторов: ${(progress.value * 100).toInt()}%",
                        color = Color(0xFF80D8FF),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Пропустить ⏭",
                        color = Color(0xFFFFD54F),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onFinished() }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun SectorTransitionOverlay(
    targetLocation: LocationSpec,
    onAnimationComplete: () -> Unit
) {
    val flightProgress = remember { Animatable(0f) }
    val rocketSpriteRes = rememberDrawableRes("pawnshop_rocket")
    val spaceBgRes = rememberDrawableRes("bg_transition_space")

    val inf = rememberInfiniteTransition(label = "rocket_vfx")
    val flameFlicker by inf.animateFloat(
        initialValue = 0.82f,
        targetValue = 1.24f,
        animationSpec = infiniteRepeatable(tween(110, easing = LinearEasing), RepeatMode.Reverse),
        label = "flame"
    )
    val beaconBlink by inf.animateFloat(
        initialValue = 0.2f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(340, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "beacon"
    )

    val destinationAccent = when (targetLocation.id) {
        LocationId.SEA -> Color(0xFF00E5FF)
        LocationId.WINTER -> Color(0xFF81D4FA)
        else -> Color(0xFFFFD54F)
    }

    val starField = remember {
        List(75) {
            Triple(
                Random.nextFloat(),
                Random.nextFloat(),
                Random.nextFloat() * 2.5f + 1.2f
            )
        }
    }

    LaunchedEffect(targetLocation.id) {
        flightProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 2700, easing = FastOutSlowInEasing)
        )
        delay(200L)
        onAnimationComplete()
    }

    val p = flightProgress.value
    val statusText = when {
        p < 0.28f -> "Прогреваем маневровые сопла лавки-звездолёта..."
        p < 0.68f -> "Гиперпрыжок через туманность к сектору «${targetLocation.name}»..."
        p < 0.90f -> "Стыковка с орбитальным причалом..."
        else -> "Стыковка завершена! Открываем шлюз."
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF030712))
    ) {
        if (spaceBgRes != 0) {
            Image(
                painter = painterResource(id = spaceBgRes),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = 1.08f + p * 0.14f
                        scaleY = 1.08f + p * 0.14f
                        translationX = -p * 42f
                    }
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF030712).copy(alpha = 0.42f))
            )
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            val warpFactor = sin(p * Math.PI).toFloat()
            starField.forEachIndexed { idx, (sx, sy, rad) ->
                val speed = 0.6f + (idx % 5) * 0.35f
                val curX = (((sx - p * speed * 1.4f) % 1f) + 1f) % 1f * w
                val curY = sy * h
                val streakLen = 6f + warpFactor * 54f * speed
                drawLine(
                    color = if (idx % 6 == 0) destinationAccent.copy(alpha = 0.75f) else Color.White.copy(alpha = 0.65f),
                    start = Offset(curX, curY),
                    end = Offset(curX + streakLen, curY - streakLen * 0.22f),
                    strokeWidth = rad,
                    cap = StrokeCap.Round
                )
            }

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        destinationAccent.copy(alpha = 0.15f + p * 0.45f),
                        Color(0xFF1A237E).copy(alpha = 0.22f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.88f, h * 0.22f),
                    radius = w * (0.28f + p * 0.28f)
                ),
                radius = w * (0.28f + p * 0.28f),
                center = Offset(w * 0.88f, h * 0.22f)
            )
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val rocketX = maxWidth * (-0.18f + p * 1.02f)
            val rocketY = maxHeight * (0.66f - p * 0.34f) + (sin(p * 14f) * 6f).dp
            val tiltDeg = -18f + (cos(p * 10f) * 3f)

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .offset(x = rocketX, y = rocketY)
                    .size(168.dp)
                    .graphicsLayer {
                        rotationZ = tiltDeg
                        val s = 0.85f + sin(p * Math.PI).toFloat() * 0.28f
                        scaleX = s
                        scaleY = s
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val exhaustCenter = Offset(size.width * 0.16f, size.height * 0.68f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White,
                                Color(0xFF00E5FF).copy(alpha = 0.9f),
                                Color(0xFFFF9100).copy(alpha = 0.55f),
                                Color.Transparent
                            ),
                            center = exhaustCenter,
                            radius = size.width * 0.34f * flameFlicker
                        ),
                        radius = size.width * 0.34f * flameFlicker,
                        center = exhaustCenter
                    )
                }

                if (rocketSpriteRes != 0) {
                    Image(
                        painter = painterResource(id = rocketSpriteRes),
                        contentDescription = null,
                        modifier = Modifier.size(144.dp)
                    )
                } else {
                    FallbackPawnshopRocketCanvas(
                        accentColor = destinationAccent,
                        beaconAlpha = beaconBlink,
                        modifier = Modifier.size(136.dp)
                    )
                }
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .systemBarsPadding()
                .padding(horizontal = 20.dp, vertical = 26.dp)
                .fillMaxWidth()
                .shadow(16.dp, RoundedCornerShape(22.dp))
                .clip(RoundedCornerShape(22.dp))
                .background(Color(0xFF0A1226).copy(alpha = 0.92f))
                .border(1.5.dp, destinationAccent.copy(alpha = 0.7f), RoundedCornerShape(22.dp))
                .padding(16.dp)
        ) {
            Text(
                text = "КУРС: ${targetLocation.name.uppercase()}",
                color = destinationAccent,
                fontSize = 13.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.8.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = statusText,
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF15223D))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(p.coerceIn(0.04f, 1f))
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFF00E5FF), destinationAccent, Color.White)
                            )
                        )
                )
            }
        }
    }
}

@Composable
fun FallbackPawnshopRocketCanvas(
    accentColor: Color,
    beaconAlpha: Float,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        val finPath = Path().apply {
            moveTo(w * 0.25f, h * 0.34f)
            lineTo(w * 0.14f, h * 0.18f)
            lineTo(w * 0.44f, h * 0.30f)
            close()
            moveTo(w * 0.25f, h * 0.66f)
            lineTo(w * 0.14f, h * 0.82f)
            lineTo(w * 0.44f, h * 0.70f)
            close()
        }
        drawPath(finPath, Color(0xFFD84315))

        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFFECEFF1), Color(0xFF90A4AE), Color(0xFF455A64))),
            topLeft = Offset(w * 0.22f, h * 0.30f),
            size = Size(w * 0.52f, h * 0.40f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(24f, 24f)
        )

        val nosePath = Path().apply {
            moveTo(w * 0.72f, h * 0.30f)
            quadraticBezierTo(w * 0.96f, h * 0.50f, w * 0.72f, h * 0.70f)
            close()
        }
        drawPath(nosePath, Brush.horizontalGradient(listOf(Color(0xFFFF6D00), Color(0xFFFFD54F))))

        drawCircle(
            color = Color(0xFF0D47A1),
            radius = w * 0.11f,
            center = Offset(w * 0.56f, h * 0.50f)
        )
        drawCircle(
            color = Color(0xFF80D8FF),
            radius = w * 0.08f,
            center = Offset(w * 0.56f, h * 0.50f)
        )

        rotate(-14f, pivot = Offset(w * 0.42f, h * 0.23f)) {
            drawRoundRect(
                color = Color(0xFF1A237E),
                topLeft = Offset(w * 0.28f, h * 0.18f),
                size = Size(w * 0.28f, h * 0.10f),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(8f, 8f)
            )
            drawCircle(
                color = accentColor.copy(alpha = beaconAlpha),
                radius = 6f,
                center = Offset(w * 0.42f, h * 0.23f)
            )
        }
    }
}
