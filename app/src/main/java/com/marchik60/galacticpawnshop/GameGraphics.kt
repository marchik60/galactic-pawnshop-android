package com.marchik60.galacticpawnshop

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun ArtifactVisual(
    type: ArtifactType,
    modifier: Modifier = Modifier.size(160.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f

        // Мягкое неоновое свечение за предметом
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF00E5FF).copy(alpha = 0.25f), Color.Transparent),
                center = Offset(cx, cy),
                radius = w * 0.5f
            ),
            radius = w * 0.5f,
            center = Offset(cx, cy)
        )

        when (type) {
            ArtifactType.TOASTER -> {
                // Корпус тостера
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(Color(0xFFB0BEC5), Color(0xFF546E7A))),
                    topLeft = Offset(w * 0.18f, h * 0.32f),
                    size = Size(w * 0.64f, h * 0.46f),
                    cornerRadius = CornerRadius(24f, 24f)
                )
                // Прорези сверху и плазменное свечение
                drawRoundRect(
                    color = Color(0xFF00E5FF),
                    topLeft = Offset(w * 0.26f, h * 0.26f),
                    size = Size(w * 0.48f, h * 0.08f),
                    cornerRadius = CornerRadius(8f, 8f)
                )
                // Рычаг сбоку
                drawRoundRect(
                    color = Color(0xFFFF5252),
                    topLeft = Offset(w * 0.82f, h * 0.45f),
                    size = Size(w * 0.08f, h * 0.16f),
                    cornerRadius = CornerRadius(6f, 6f)
                )
                // Вентиляционные полосы
                for (i in 0..2) {
                    val yPos = h * (0.44f + i * 0.09f)
                    drawLine(
                        color = Color(0xFF263238),
                        start = Offset(w * 0.28f, yPos),
                        end = Offset(w * 0.68f, yPos),
                        strokeWidth = 6f,
                        cap = StrokeCap.Round
                    )
                }
            }

            ArtifactType.HELMET -> {
                // Купол шлема
                drawCircle(
                    brush = Brush.linearGradient(listOf(Color(0xFF4CAF50), Color(0xFF1B5E20))),
                    radius = w * 0.36f,
                    center = Offset(cx, cy)
                )
                // Золотой визор
                drawRoundRect(
                    brush = Brush.horizontalGradient(listOf(Color(0xFFFFD54F), Color(0xFFFF8F00))),
                    topLeft = Offset(w * 0.22f, h * 0.36f),
                    size = Size(w * 0.56f, h * 0.24f),
                    cornerRadius = CornerRadius(28f, 28f)
                )
                // Блик на визоре
                drawLine(
                    color = Color.White.copy(alpha = 0.7f),
                    start = Offset(w * 0.28f, h * 0.42f),
                    end = Offset(w * 0.45f, h * 0.42f),
                    strokeWidth = 6f,
                    cap = StrokeCap.Round
                )
            }

            ArtifactType.SMARTPHONE -> {
                // Корпус смартфона
                drawRoundRect(
                    color = Color(0xFF212121),
                    topLeft = Offset(w * 0.3f, h * 0.14f),
                    size = Size(w * 0.4f, h * 0.72f),
                    cornerRadius = CornerRadius(22f, 22f)
                )
                // Экран
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(Color(0xFF7C4DFF), Color(0xFF00B0FF))),
                    topLeft = Offset(w * 0.33f, h * 0.18f),
                    size = Size(w * 0.34f, h * 0.62f),
                    cornerRadius = CornerRadius(14f, 14f)
                )
                // Трещина на экране
                val crack = Path().apply {
                    moveTo(w * 0.36f, h * 0.25f)
                    lineTo(w * 0.52f, h * 0.45f)
                    lineTo(w * 0.44f, h * 0.58f)
                    lineTo(w * 0.62f, h * 0.72f)
                }
                drawPath(crack, color = Color.White.copy(alpha = 0.8f), style = Stroke(width = 3f))
            }

            ArtifactType.WARP_CORE -> {
                // Внешнее кольцо
                drawCircle(
                    color = Color(0xFF37474F),
                    radius = w * 0.38f,
                    center = Offset(cx, cy),
                    style = Stroke(width = 18f)
                )
                // Энергетическое ядро
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color.White, Color(0xFFE040FB), Color(0xFF4A148C))
                    ),
                    radius = w * 0.24f,
                    center = Offset(cx, cy)
                )
                // Лопасти стабилизатора
                for (angle in listOf(0f, 90f)) {
                    drawLine(
                        color = Color(0xFF00E5FF),
                        start = Offset(cx - w * 0.36f, cy),
                        end = Offset(cx + w * 0.36f, cy),
                        strokeWidth = 6f
                    )
                }
            }
        }
    }
}

@Composable
fun CustomerAvatar(
    speciesType: SpeciesType,
    patienceLeft: Int,
    sizeDp: Dp = 84.dp
) {
    Canvas(modifier = Modifier.size(sizeDp)) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f

        // Цвет кожи / корпуса персонажа
        val baseColor = when (speciesType) {
            SpeciesType.SMUGGLER -> Color(0xFF81C784)
            SpeciesType.ROBOT -> Color(0xFF90A4AE)
            SpeciesType.PIRATE -> Color(0xFFE57373)
            SpeciesType.COLLECTOR -> Color(0xFFBA68C8)
        }

        // Фон портрета
        drawCircle(color = Color(0xFF1E2638), radius = w * 0.48f, center = Offset(cx, cy))

        // Голова
        if (speciesType == SpeciesType.ROBOT) {
            drawRoundRect(
                color = baseColor,
                topLeft = Offset(w * 0.24f, h * 0.24f),
                size = Size(w * 0.52f, h * 0.52f),
                cornerRadius = CornerRadius(16f, 16f)
            )
        } else {
            drawCircle(color = baseColor, radius = w * 0.32f, center = Offset(cx, cy * 1.05f))
        }

        // Антенны у коллекционера
        if (speciesType == SpeciesType.COLLECTOR) {
            drawLine(baseColor, Offset(w * 0.35f, h * 0.25f), Offset(w * 0.25f, h * 0.1f), strokeWidth = 5f)
            drawLine(baseColor, Offset(w * 0.65f, h * 0.25f), Offset(w * 0.75f, h * 0.1f), strokeWidth = 5f)
            drawCircle(Color(0xFF00E5FF), radius = 6f, center = Offset(w * 0.25f, h * 0.1f))
            drawCircle(Color(0xFF00E5FF), radius = 6f, center = Offset(w * 0.75f, h * 0.1f))
        }

        // Глаза
        if (speciesType == SpeciesType.PIRATE) {
            // Один кибер-глаз по центру
            drawCircle(Color.White, radius = w * 0.11f, center = Offset(cx, cy * 0.95f))
            drawCircle(Color(0xFFFF1744), radius = w * 0.05f, center = Offset(cx, cy * 0.95f))
        } else {
            drawCircle(Color.White, radius = w * 0.07f, center = Offset(w * 0.38f, cy * 0.95f))
            drawCircle(Color.White, radius = w * 0.07f, center = Offset(w * 0.62f, cy * 0.95f))
            drawCircle(Color.Black, radius = w * 0.03f, center = Offset(w * 0.38f, cy * 0.95f))
            drawCircle(Color.Black, radius = w * 0.03f, center = Offset(w * 0.62f, cy * 0.95f))
        }

        // Эмоция рта в зависимости от терпения (3 = улыбка, 2 = нейтрально, 1 = злость)
        val mouthPath = Path().apply {
            when {
                patienceLeft >= 3 -> {
                    moveTo(w * 0.38f, h * 0.62f)
                    quadraticBezierTo(cx, h * 0.74f, w * 0.62f, h * 0.62f)
                }
                patienceLeft == 2 -> {
                    moveTo(w * 0.38f, h * 0.65f)
                    lineTo(w * 0.62f, h * 0.65f)
                }
                else -> {
                    moveTo(w * 0.38f, h * 0.70f)
                    quadraticBezierTo(cx, h * 0.58f, w * 0.62f, h * 0.70f)
                }
            }
        }
        drawPath(mouthPath, color = Color(0xFF1A1F2E), style = Stroke(width = 5f, cap = StrokeCap.Round))
    }
}
