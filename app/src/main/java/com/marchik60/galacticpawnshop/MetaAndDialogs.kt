package com.marchik60.galacticpawnshop

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.delay
import kotlin.math.sin

/**
 * Полноэкранная анимированная заставка с локализацией RU / EN
 */
@Composable
fun SplashIntroScreen(
    language: AppLanguage,
    onChangeLanguage: (AppLanguage) -> Unit,
    onFinished: () -> Unit
) {
    val strings = stringsFor(language)
    var progress by remember { mutableFloatStateOf(0f) }

    val inf = rememberInfiniteTransition(label = "splash_anim")
    val pulse by inf.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "scale"
    )
    val letterWave by inf.animateFloat(
        initialValue = 0f,
        targetValue = 6.283f,
        animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Restart),
        label = "wave"
    )

    LaunchedEffect(Unit) {
        val steps = 42
        repeat(steps) {
            delay(48L)
            progress = ((it + 1) / steps.toFloat()).coerceIn(0f, 1f)
        }
        delay(220L)
        onFinished()
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF030712), Color(0xFF0B1938), Color(0xFF040814))
                )
            )
            .clickable { onFinished() }
            .padding(20.dp)
    ) {
        // Переключатель языка RU / EN в правом верхнем углу
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .systemBarsPadding()
                .padding(top = 8.dp)
        ) {
            AppLanguage.entries.forEach { lang ->
                val active = lang == language
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (active) Color(0xFF00E5FF) else Color(0xFF101C36))
                        .border(1.dp, Color(0xFF00E5FF), RoundedCornerShape(10.dp))
                        .clickable { onChangeLanguage(lang) }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = lang.code,
                        color = if (active) Color.Black else Color.White,
                        fontWeight = FontWeight.Black,
                        fontSize = 12.sp
                    )
                }
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(118.dp)
                    .scale(pulse)
                    .shadow(28.dp, CircleShape, ambientColor = Color(0xFF00E5FF), spotColor = Color(0xFF00E5FF))
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(Color(0xFF00E5FF).copy(alpha = 0.42f), Color(0xFF0E1A36))
                        )
                    )
                    .border(2.5.dp, Color(0xFF00E5FF), CircleShape)
            ) {
                Text("🛸", fontSize = 54.sp)
            }

            Spacer(Modifier.height(24.dp))

            val words = strings.gameTitleMain.split(" ")
            words.forEachIndexed { wIdx, word ->
                Row(
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    word.forEachIndexed { cIdx, ch ->
                        val revealThreshold = ((wIdx * 10 + cIdx) / 22f).coerceIn(0f, 0.7f)
                        val charAlpha = ((progress - revealThreshold) / 0.25f).coerceIn(0f, 1f)
                        val waveY = sin(letterWave + cIdx * 0.45f + wIdx) * 4f
                        Text(
                            text = ch.toString(),
                            color = if (wIdx == 0) Color.White else Color(0xFF00E5FF),
                            fontSize = 25.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.5.sp,
                            modifier = Modifier
                                .alpha(charAlpha)
                                .offset(y = waveY.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            Text(
                text = strings.gameTitleSub,
                color = Color(0xFFFFD54F),
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.4.sp,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(28.dp))

            LinearProgressIndicator(
                progress = { progress },
                color = Color(0xFF00E5FF),
                trackColor = Color(0xFF162340),
                modifier = Modifier
                    .fillMaxWidth(0.75f)
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
            )

            Spacer(Modifier.height(10.dp))

            Text(
                text = when {
                    progress < 0.35f -> strings.loadingCalibrating
                    progress < 0.72f -> strings.loadingLoading
                    else -> strings.loadingSyncing
                },
                color = Color(0xFF90A4AE),
                fontSize = 11.5.sp
            )

            Spacer(Modifier.height(18.dp))
            Text(
                text = strings.tapToStart,
                color = Color.White.copy(alpha = 0.55f),
                fontSize = 10.5.sp
            )
        }
    }
}

@Composable
fun ClientDeadlineThreatDialog(
    item: RepairItemInstance,
    location: LocationSpec,
    onCallPolicePenalty: () -> Unit,
    onWatchAdResolve: () -> Unit
) {
    val artRes = rememberDrawableRes(item.artifact.drawableName)
    val clientRes = rememberDrawableRes(item.clientDrawable)
    val policeRes = rememberDrawableRes(location.policeDrawable)

    Dialog(
        onDismissRequest = { },
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF120C1E)),
            border = BorderStroke(2.dp, Color(0xFFFF5252)),
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (clientRes != 0) {
                        Image(
                            painter = painterResource(clientRes),
                            contentDescription = null,
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .border(2.dp, Color(0xFFFF5252), CircleShape)
                        )
                    }
                    if (artRes != 0) {
                        Image(
                            painter = painterResource(artRes),
                            contentDescription = null,
                            modifier = Modifier
                                .size(54.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF1E1733))
                                .padding(4.dp)
                        )
                    }
                    if (policeRes != 0) {
                        Image(
                            painter = painterResource(policeRes),
                            contentDescription = null,
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .alpha(0.85f)
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                Text(
                    text = "ВРЕМЯ ВЫШЛО (10:00) • КЛИЕНТ В ЯРОСТИ!",
                    color = Color(0xFFFF5252),
                    fontWeight = FontWeight.Black,
                    fontSize = 14.5.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "${item.clientName} пришёл за вещью «${item.artifact.name}»! Срок ремонта сорван, и клиент грозится немедленно вызвать ${location.policeTitle}!",
                    color = Color(0xFFE0E0E0),
                    fontSize = 12.5.sp,
                    textAlign = TextAlign.Center,
                    lineHeight = 17.sp
                )

                Spacer(Modifier.height(14.dp))

                Button(
                    onClick = onWatchAdResolve,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00C853)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Text(
                        text = "📺 Договориться (+5 мин. и без полиции)",
                        color = Color.White,
                        fontWeight = FontWeight.Black,
                        fontSize = 12.5.sp
                    )
                }

                Spacer(Modifier.height(8.dp))

                OutlinedButton(
                    onClick = onCallPolicePenalty,
                    border = BorderStroke(1.5.dp, Color(0xFFFF5252)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(46.dp)
                ) {
                    Text(
                        text = "🚨 Пусть зовёт полицию (Штраф и срыв заказа)",
                        color = Color(0xFFFF8A80),
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp
                    )
                }
            }
        }
    }
}

@Composable
fun LaptopHubDialog(
    credits: Int,
    crystals: Int,
    level: Int,
    isVip: Boolean,
    language: AppLanguage,
    soundEnabled: Boolean,
    animatedBgEnabled: Boolean,
    discoveredArtifactIds: Set<String>,
    ownedToolsCount: Int,
    stats: GameStatistics,
    dailyAdsWatched: Int,
    onToggleLanguage: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleAnimatedBg: () -> Unit,
    onWatchAdForCrystals: () -> Unit,
    onBuyVip: () -> Unit,
    onOpenLocations: () -> Unit,
    onRequestReset: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = stringsFor(language)
    var selectedTab by remember { mutableIntStateOf(0) }
    var codexSubMode by remember { mutableIntStateOf(0) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0A1224)),
            border = BorderStroke(1.5.dp, Color(0xFF00E5FF)),
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.85f)
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "💻 БОРТОВОЙ ТЕРМИНАЛ ЛОМБАРДА",
                            color = Color(0xFF00E5FF),
                            fontWeight = FontWeight.Black,
                            fontSize = 14.5.sp
                        )
                        Text(
                            text = "Ур. $level • $credits 🪙 • $crystals 💎 ${if (isVip) "• 👑 VIP" else ""}",
                            color = Color(0xFFB0BEC5),
                            fontSize = 11.sp
                        )
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.1f))
                            .clickable { onDismiss() }
                    ) {
                        Text("✕", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(Modifier.height(10.dp))

                val tabs = listOf("⚡ Терминал", "📖 Кодекс", "🏆 Топ", "📊 Статистика")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    tabs.forEachIndexed { index, title ->
                        val active = selectedTab == index
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) Color(0xFF00E5FF) else Color(0xFF13203B))
                                .border(
                                    1.dp,
                                    if (active) Color.White else Color(0xFF00E5FF).copy(alpha = 0.35f),
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable { selectedTab = index }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = title,
                                color = if (active) Color(0xFF04101C) else Color.White,
                                fontWeight = FontWeight.Black,
                                fontSize = 11.5.sp
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                when (selectedTab) {
                    0 -> {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onOpenLocations,
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E5FF)),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Text("🚀 Карта секторов и фоны лавки", color = Color.Black, fontWeight = FontWeight.Black, fontSize = 13.sp)
                            }

                            val adsLeft = (EconomyBalance.MAX_DAILY_CRYSTAL_ADS - dailyAdsWatched).coerceAtLeast(0)
                            Button(
                                onClick = onWatchAdForCrystals,
                                enabled = adsLeft > 0,
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00C853)),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Text(
                                    text = "📺 Получить +${EconomyBalance.CRYSTALS_PER_AD} 💎 (осталось $adsLeft/${EconomyBalance.MAX_DAILY_CRYSTAL_ADS})",
                                    fontWeight = FontWeight.Black,
                                    fontSize = 12.5.sp
                                )
                            }

                            if (!isVip) {
                                Button(
                                    onClick = onBuyVip,
                                    enabled = crystals >= EconomyBalance.VIP_CRYSTAL_COST,
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFB300)),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth().height(50.dp)
                                ) {
                                    Text(
                                        text = "👑 Активировать VIP (${EconomyBalance.VIP_CRYSTAL_COST} 💎)",
                                        color = Color.Black,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 13.sp
                                    )
                                }
                            } else {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xFFFFD54F).copy(alpha = 0.16f))
                                        .border(1.dp, Color(0xFFFFD54F), RoundedCornerShape(12.dp))
                                        .padding(12.dp)
                                ) {
                                    Text(
                                        text = "👑 VIP-статус активен: 24 слота склада, 8 слотов витрины, щедрые покупатели!",
                                        color = Color(0xFFFFD54F),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                }
                            }

                            OutlinedButton(
                                onClick = onToggleLanguage,
                                border = BorderStroke(1.dp, Color(0xFFFFD54F)),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().height(44.dp)
                            ) {
                                Text(
                                    text = strings.languageSetting,
                                    color = Color(0xFFFFD54F),
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            OutlinedButton(
                                onClick = onToggleSound,
                                border = BorderStroke(1.dp, Color(0xFF00E5FF)),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().height(44.dp)
                            ) {
                                Text(
                                    text = if (soundEnabled) "🔊 Звуковые сигналы: ВКЛ" else "🔇 Звуковые сигналы: ВЫКЛ",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            OutlinedButton(
                                onClick = onToggleAnimatedBg,
                                border = BorderStroke(1.dp, Color(0xFF00E5FF)),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().height(44.dp)
                            ) {
                                Text(
                                    text = if (animatedBgEnabled) "✨ Анимация фона лавки: ВКЛ" else "🖼️ Статичный фон лавки",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Spacer(Modifier.height(6.dp))

                            OutlinedButton(
                                onClick = onRequestReset,
                                border = BorderStroke(1.dp, Color(0xFFFF5252).copy(alpha = 0.7f)),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().height(42.dp)
                            ) {
                                Text("🗑️ Сбросить весь прогресс", color = Color(0xFFFF8A80), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }

                    1 -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = codexSubMode == 0,
                                onClick = { codexSubMode = 0 },
                                label = { Text("📚 Правила и советы") }
                            )
                            FilterChip(
                                selected = codexSubMode == 1,
                                onClick = { codexSubMode = 1 },
                                label = { Text("🏺 Каталог (${discoveredArtifactIds.size}/${GameCatalog.allArtifacts.size})") }
                            )
                        }
                        Spacer(Modifier.height(8.dp))

                        if (codexSubMode == 0) {
                            LazyColumn(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(GameCatalog.codexCategories) { cat ->
                                    val accent = Color(cat.accentHex)
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(Color(0xFF101C36))
                                            .border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                                            .padding(12.dp)
                                    ) {
                                        Text("${cat.icon} ${cat.title}", color = accent, fontWeight = FontWeight.Black, fontSize = 13.5.sp)
                                        Spacer(Modifier.height(6.dp))
                                        cat.entries.forEach { entry ->
                                            Text("• ${entry.title}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                            Text(entry.summary, color = Color(0xFFB0BEC5), fontSize = 11.sp)
                                            entry.tips.forEach { tip ->
                                                Text("   — $tip", color = Color(0xFF80DEEA), fontSize = 10.5.sp)
                                            }
                                            Spacer(Modifier.height(6.dp))
                                        }
                                    }
                                }
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                items(GameCatalog.allArtifacts, key = { it.id }) { art ->
                                    val known = art.id in discoveredArtifactIds
                                    val resId = rememberDrawableRes(art.drawableName)
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (known) Color(0xFF111D38) else Color(0xFF0B1120))
                                            .border(1.dp, if (known) Color(art.rarity.colorHex).copy(alpha = 0.5f) else Color.White.copy(alpha = 0.1f), RoundedCornerShape(12.dp))
                                            .padding(8.dp)
                                    ) {
                                        if (resId != 0) {
                                            Image(
                                                painter = painterResource(resId),
                                                contentDescription = null,
                                                modifier = Modifier.size(40.dp).alpha(if (known) 1f else 0.25f)
                                            )
                                        }
                                        Spacer(Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = if (known) art.name else "Неизвестный артефакт",
                                                color = if (known) Color.White else Color(0xFF78909C),
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.5.sp
                                            )
                                            Text(
                                                text = "${art.rarity.title} • База: ${art.baseValue} 🪙",
                                                color = Color(art.rarity.colorHex),
                                                fontSize = 10.5.sp
                                            )
                                        }
                                        Text(if (known) "✅" else "🔒", fontSize = 14.sp)
                                    }
                                }
                            }
                        }
                    }

                    2 -> {
                        val entries = remember(level, stats.totalRestored, stats.successfulDeals) {
                            listOf(
                                LeaderboardEntry(1, "Архивариус Зет", 50, 420, 610),
                                LeaderboardEntry(2, "Капитан Бартоломью", 38, 290, 415),
                                LeaderboardEntry(3, "Антиквар Ковальски", 25, 185, 270),
                                LeaderboardEntry(4, "Мастер Лира", 14, 92, 140),
                                LeaderboardEntry(5, "ВЫ (Ваш ломбард)", level, stats.totalRestored, stats.successfulDeals, isPlayer = true),
                                LeaderboardEntry(6, "Стажёр Борис", 3, 12, 18)
                            ).sortedWith(compareByDescending<LeaderboardEntry> { it.restored * 10 + it.deals * 5 + it.level * 20 })
                                .mapIndexed { idx, e -> e.copy(rank = idx + 1) }
                        }

                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(entries) { row ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (row.isPlayer) Color(0xFF00E5FF).copy(alpha = 0.22f) else Color(0xFF101B33))
                                        .border(1.5.dp, if (row.isPlayer) Color(0xFF00E5FF) else Color.White.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
                                        .padding(horizontal = 12.dp, vertical = 10.dp)
                                ) {
                                    Text(
                                        text = when (row.rank) {
                                            1 -> "🥇"
                                            2 -> "🥈"
                                            3 -> "🥉"
                                            else -> "#${row.rank}"
                                        },
                                        color = Color(0xFFFFD54F),
                                        fontWeight = FontWeight.Black,
                                        fontSize = 14.sp,
                                        modifier = Modifier.width(34.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = row.name,
                                            color = if (row.isPlayer) Color(0xFF00E5FF) else Color.White,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 13.sp
                                        )
                                        Text(
                                            text = "Ур. ${row.level} • Починено: ${row.restored} • Сделок: ${row.deals}",
                                            color = Color(0xFFB0BEC5),
                                            fontSize = 10.5.sp
                                        )
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        val rows = listOf(
                            "🪙 Текущие кредиты" to "$credits 🪙",
                            "💎 Кристаллы" to "$crystals 💎",
                            "⭐ Уровень мастера" to "$level",
                            "🔧 Отреставрировано вещей" to "${stats.totalRestored}",
                            "✨ Идеальных реставраций (100%)" to "${stats.idealRestorations}",
                            "🤝 Успешных сделок в зале" to "${stats.successfulDeals}",
                            "💰 Лучшая прибыль со сделки" to "${stats.bestProfit} 🪙",
                            "📈 Всего заработано" to "${stats.totalEarned} 🪙",
                            "🛸 Вылазок на свалку" to "${stats.scavengeCount}",
                            "🚨 Визитов полиции" to "${stats.policeVisits}",
                            "🛠️ Куплено инструментов" to "$ownedToolsCount / ${GameCatalog.allTools.size}",
                            "🎮 Доступно мини-игр" to "72 ремонта + 15 свалки"
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rows.forEach { (label, value) ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xFF101B33))
                                        .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(label, color = Color(0xFFCFD8DC), fontSize = 12.sp)
                                    Text(value, color = Color(0xFF00E5FF), fontWeight = FontWeight.Black, fontSize = 12.5.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LocationsAndBgDialog(
    currentLocationId: LocationId,
    selectedBg: String,
    playerLevel: Int,
    onSelectLocation: (LocationSpec) -> Unit,
    onSelectBg: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val activeLoc = remember(currentLocationId) {
        GameCatalog.locations.firstOrNull { it.id == currentLocationId } ?: GameCatalog.locations.first()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0A1224)),
            border = BorderStroke(1.5.dp, Color(0xFF00E5FF)),
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.84f)
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("🚀 СЕКТОРЫ И ИНТЕРЬЕРЫ ЛАВКИ", color = Color(0xFF00E5FF), fontWeight = FontWeight.Black, fontSize = 14.sp)
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.1f))
                            .clickable { onDismiss() }
                    ) {
                        Text("✕", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(Modifier.height(10.dp))

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(GameCatalog.locations) { loc ->
                        val isCurrent = loc.id == currentLocationId
                        val cardRes = rememberDrawableRes(getLocationCardDrawable(loc.id))
                        Card(
                            colors = CardDefaults.cardColors(containerColor = if (isCurrent) Color(0xFF14274E) else Color(0xFF0F182E)),
                            border = BorderStroke(if (isCurrent) 2.dp else 1.dp, if (isCurrent) Color(0xFF00E5FF) else Color.White.copy(alpha = 0.16f)),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(10.dp)
                            ) {
                                if (cardRes != 0) {
                                    Image(
                                        painter = painterResource(cardRes),
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.size(64.dp).clip(RoundedCornerShape(12.dp))
                                    )
                                    Spacer(Modifier.width(10.dp))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(loc.name, color = Color.White, fontWeight = FontWeight.Black, fontSize = 14.sp)
                                    Text(loc.subtitle, color = Color(0xFFB0BEC5), fontSize = 11.sp)
                                    if (!loc.isLocked) {
                                        Text("24 мини-игры ремонта + 5 свалки", color = Color(0xFF69F0AE), fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                                Button(
                                    onClick = { if (!loc.isLocked) onSelectLocation(loc) },
                                    enabled = !loc.isLocked && !isCurrent,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isCurrent) Color(0xFF00C853) else Color(0xFF00E5FF)
                                    ),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text(
                                        text = when {
                                            loc.isLocked -> "Скоро"
                                            isCurrent -> "Здесь"
                                            else -> "Лететь"
                                        },
                                        color = Color.Black,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Spacer(Modifier.height(6.dp))
                        Text("🖼️ Фоны сектора «${activeLoc.name}»:", color = Color(0xFFFFD54F), fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            activeLoc.regularBgs.forEachIndexed { idx, bgName ->
                                val reqLvl = GameCatalog.getRequiredLevelForRegularBg(activeLoc, idx)
                                val unlocked = playerLevel >= reqLvl
                                val isSel = selectedBg == bgName
                                val bgPreviewRes = rememberDrawableRes(bgName)
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .width(92.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xFF101C36))
                                        .border(if (isSel) 2.dp else 1.dp, if (isSel) Color(0xFF00E5FF) else Color.White.copy(alpha = 0.2f), RoundedCornerShape(12.dp))
                                        .clickable(enabled = unlocked) { onSelectBg(bgName) }
                                        .padding(6.dp)
                                ) {
                                    if (bgPreviewRes != 0) {
                                        Image(
                                            painter = painterResource(bgPreviewRes),
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxWidth().height(54.dp).clip(RoundedCornerShape(8.dp)).alpha(if (unlocked) 1f else 0.35f)
                                        )
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = if (unlocked) "Зал #${idx + 1}" else "Ур. $reqLvl",
                                        color = if (isSel) Color(0xFF00E5FF) else Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun OfflineIncomeDialog(
    elapsedSeconds: Long,
    earnedCredits: Int,
    onClaim: (multiplier: Int) -> Unit
) {
    val mins = (elapsedSeconds / 60L).coerceAtLeast(1L)
    Dialog(onDismissRequest = { onClaim(1) }) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0F172A)),
            border = BorderStroke(1.5.dp, Color(0xFF69F0AE)),
            shape = RoundedCornerShape(22.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("⏳ ПАССИВНЫЙ ДОХОД ЛАВКИ", color = Color(0xFF69F0AE), fontWeight = FontWeight.Black, fontSize = 15.sp)
                Spacer(Modifier.height(6.dp))
                Text(
                    "За время вашего отсутствия ($mins мин.) голо-витрина принесла прибыль:",
                    color = Color(0xFFB0BEC5),
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(10.dp))
                Text("+$earnedCredits 🪙", color = Color(0xFFFFD54F), fontWeight = FontWeight.Black, fontSize = 26.sp)
                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = { onClaim(2) },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00C853)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("📺 Забрать x2 (+${earnedCredits * 2} 🪙)", fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(6.dp))
                OutlinedButton(
                    onClick = { onClaim(1) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Забрать $earnedCredits 🪙", color = Color.White)
                }
            }
        }
    }
}

@Composable
fun PoliceInspectionDialog(
    reason: PoliceViolationReason,
    location: LocationSpec,
    credits: Int,
    crystals: Int,
    onPayCredits: () -> Unit,
    onPayCrystals: () -> Unit,
    onWatchAdAmnesty: () -> Unit
) {
    val policeRes = rememberDrawableRes(location.policeDrawable)
    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF140C1C)),
            border = BorderStroke(2.dp, Color(0xFFFF5252)),
            shape = RoundedCornerShape(22.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                if (policeRes != 0) {
                    Image(
                        painter = painterResource(policeRes),
                        contentDescription = null,
                        modifier = Modifier.size(76.dp).clip(CircleShape).border(2.dp, Color(0xFFFF5252), CircleShape)
                    )
                    Spacer(Modifier.height(8.dp))
                }
                Text("🚨 ${reason.title}", color = Color(0xFFFF5252), fontWeight = FontWeight.Black, fontSize = 15.sp, textAlign = TextAlign.Center)
                Text(location.policeTitle, color = Color(0xFFFFD54F), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Text(reason.description, color = Color(0xFFCFD8DC), fontSize = 12.sp, textAlign = TextAlign.Center)
                Spacer(Modifier.height(14.dp))

                Button(
                    onClick = onPayCredits,
                    enabled = credits >= EconomyBalance.POLICE_BRIBE_CREDITS,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFB300)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("🪙 Уладить штрафом (${EconomyBalance.POLICE_BRIBE_CREDITS} 🪙)", color = Color.Black, fontWeight = FontWeight.Black)
                }
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = onPayCrystals,
                    enabled = crystals >= EconomyBalance.POLICE_BRIBE_CRYSTALS,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E5FF)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("💎 Кристальный пропуск (${EconomyBalance.POLICE_BRIBE_CRYSTALS} 💎)", color = Color.Black, fontWeight = FontWeight.Black)
                }
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = onWatchAdAmnesty,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00C853)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("📺 Дипломатическая амнистия (Реклама)", fontWeight = FontWeight.Black)
                }
            }
        }
    }
}

@Composable
fun ConfirmResetDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF0F172A),
        title = { Text("Сбросить прогресс?", color = Color.White, fontWeight = FontWeight.Bold) },
        text = { Text("Весь капитал, кристаллы, инструменты и прогресс будут сброшены.", color = Color(0xFFB0BEC5)) },
        confirmButton = {
            Button(onClick = onConfirm, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD50000))) {
                Text("Сбросить")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена", color = Color.White) }
        }
    )
}

@Composable
fun ArtifactThumbnail(
    drawableName: String,
    modifier: Modifier = Modifier,
    size: Int = 46
) {
    val resId = rememberDrawableRes(drawableName)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(size.dp)
    ) {
        if (resId != 0) {
            Image(
                painter = painterResource(resId),
                contentDescription = null,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text("📦", fontSize = (size * 0.55f).sp)
        }
    }
}
