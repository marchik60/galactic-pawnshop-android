package com.marchik60.galacticpawnshop

import androidx.compose.animation.core.*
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class SectorPalette(
    val primary: Color,
    val secondary: Color,
    val gold: Color,
    val glassTop: Color,
    val glassBottom: Color
)

fun getSectorPalette(locationId: LocationId): SectorPalette = when (locationId) {
    LocationId.SEA -> SectorPalette(
        primary = Color(0xFF18FFFF),
        secondary = Color(0xFF00B0FF),
        gold = Color(0xFFFFD54F),
        glassTop = Color(0xFF0D334D).copy(alpha = 0.84f),
        glassBottom = Color(0xFF051829).copy(alpha = 0.92f)
    )
    LocationId.WINTER -> SectorPalette(
        primary = Color(0xFF80D8FF),
        secondary = Color(0xFFFFAB40),
        gold = Color(0xFFFFE082),
        glassTop = Color(0xFF1B3354).copy(alpha = 0.84f),
        glassBottom = Color(0xFF0B1629).copy(alpha = 0.92f)
    )
    else -> SectorPalette(
        primary = Color(0xFF00E5FF),
        secondary = Color(0xFFD500F9),
        gold = Color(0xFFFFD54F),
        glassTop = Color(0xFF16213E).copy(alpha = 0.84f),
        glassBottom = Color(0xFF090E1C).copy(alpha = 0.93f)
    )
}

/**
 * Дорогая стеклянная карточка с верхней световой фаской (Rim Light) и мягкой тенью
 */
@Composable
fun GlassBevelPanel(
    modifier: Modifier = Modifier,
    accentColor: Color = Color(0xFF00E5FF),
    cornerRadius: Dp = 18.dp,
    glassTop: Color = Color(0xFF16213E).copy(alpha = 0.86f),
    glassBottom: Color = Color(0xFF090E1C).copy(alpha = 0.94f),
    contentPadding: PaddingValues = PaddingValues(12.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .shadow(elevation = 12.dp, shape = shape, ambientColor = accentColor.copy(alpha = 0.25f), spotColor = Color.Black)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(glassTop, glassBottom)))
            .border(
                width = 1.4.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.42f),
                        accentColor.copy(alpha = 0.55f),
                        accentColor.copy(alpha = 0.12f)
                    )
                ),
                shape = shape
            )
    ) {
        // Тонкий внутренний световой блик по верхнему краю
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(Color.Transparent, Color.White.copy(alpha = 0.65f), Color.Transparent)
                    )
                )
        )
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

/**
 * Объёмная 3D-кнопка с нижним бортиком, световым бликом и пружинным нажатием
 */
@Composable
fun JuicyGameButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    topColor: Color = Color(0xFF00E676),
    bottomColor: Color = Color(0xFF00A152),
    lipColor: Color = Color(0xFF00602B),
    textColor: Color = Color.White,
    fontSize: TextUnit = 12.sp,
    height: Dp = 42.dp,
    cornerRadius: Dp = 13.dp
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.96f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "btn_scale"
    )
    val pressOffset = if (pressed && enabled) 2.dp else 0.dp
    val shape = RoundedCornerShape(cornerRadius)

    val actualTop = if (enabled) topColor else Color(0xFF2C3545)
    val actualBottom = if (enabled) bottomColor else Color(0xFF1F2633)
    val actualLip = if (enabled) lipColor else Color(0xFF141922)

    Box(
        modifier = modifier
            .height(height)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                onClick = onClick
            )
    ) {
        // Нижний 3D-бортик (толщина кнопки)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 4.dp)
                .clip(shape)
                .background(actualLip)
        )
        // Верхняя глянцевая грань
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 4.dp)
                .offset(y = pressOffset)
                .clip(shape)
                .background(Brush.verticalGradient(listOf(actualTop, actualBottom)))
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = if (enabled) 0.55f else 0.1f), Color.Transparent)
                    ),
                    shape = shape
                )
                .padding(horizontal = 10.dp)
        ) {
            Text(
                text = text,
                color = if (enabled) textColor else Color.Gray,
                fontWeight = FontWeight.ExtraBold,
                fontSize = fontSize,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Ювелирная капсула валюты/энергии для верхней панели
 */
@Composable
fun ResourcePill(
    icon: String,
    value: String,
    accent: Color,
    pulseWhenLow: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val inf = rememberInfiniteTransition(label = "pill")
    val glowAlpha by inf.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(tween(650), RepeatMode.Reverse),
        label = "g"
    )
    val shape = RoundedCornerShape(50)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(shape)
            .background(
                Brush.horizontalGradient(
                    listOf(Color(0xFF0A0F1D).copy(alpha = 0.92f), accent.copy(alpha = 0.18f))
                )
            )
            .border(
                width = if (pulseWhenLow) 1.5.dp else 1.dp,
                color = if (pulseWhenLow) accent.copy(alpha = glowAlpha) else accent.copy(alpha = 0.45f),
                shape = shape
            )
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .padding(start = 4.dp, end = 8.dp, top = 3.dp, bottom = 3.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(18.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.25f))
        ) {
            Text(icon, fontSize = 10.sp)
        }
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = value,
            color = Color.White,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 11.sp
        )
    }
}
