package com.marchik60.galacticpawnshop

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog

@Composable
fun LocationsMapDialog(
    gameState: GameState,
    onDismiss: () -> Unit,
    onUnlockLocation: (LocationSpec) -> Unit,
    onTravelToLocation: (LocationSpec) -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 540.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF0E1B3A), Color(0xFF070D1F))))
                .shimmerBorderCard(Color(0xFF00E5FF), cornerRadius = 22.dp, borderWidth = 1.5.dp)
                .padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "🚀 КАРТА СЕКТОРОВ ГАЛАКТИКИ",
                    color = Color(0xFF00E5FF),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Black
                )
                Text(
                    text = "✕",
                    color = Color.White,
                    fontSize = 16.sp,
                    modifier = Modifier.clickable { onDismiss() }.padding(4.dp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                GameCatalog.locations.forEach { loc ->
                    val unlocked = loc.id in gameState.unlockedLocations
                    val isCurrent = loc.id == gameState.currentLocationId
                    val cardPreviewRes = rememberDrawableRes(getLocationCardDrawable(loc.id))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF101E3D))
                            .shimmerBorderCard(
                                borderColor = when {
                                    isCurrent -> Color(0xFF69F0AE)
                                    unlocked -> Color(0xFF00E5FF)
                                    else -> Color(0xFFFFD54F)
                                },
                                cornerRadius = 16.dp,
                                borderWidth = if (isCurrent) 1.8.dp else 1.1.dp,
                                active = isCurrent
                            )
                    ) {
                        if (cardPreviewRes != 0) {
                            Image(
                                painter = painterResource(id = cardPreviewRes),
                                contentDescription = loc.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.matchParentSize()
                            )
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .background(Color(0xFF060C1C).copy(alpha = 0.7f))
                            )
                        }

                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = loc.name,
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Black
                                )
                                if (isCurrent) {
                                    Text(
                                        text = "ВЫ ЗДЕСЬ",
                                        color = Color(0xFF69F0AE),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = loc.subtitle,
                                color = Color(0xFFB0BEC5),
                                fontSize = 11.sp
                            )
                            Spacer(modifier = Modifier.height(8.dp))

                            if (loc.isComingSoon) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color.White.copy(alpha = 0.1f))
                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = "🔒 В РАЗРАБОТКЕ (СКОРО)",
                                        color = Color(0xFF90A4AE),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                }
                            } else if (unlocked) {
                                Tactile3DButton(
                                    text = if (isCurrent) "Лавка пристыкована" else "Перелететь в сектор",
                                    icon = if (isCurrent) "⚓" else "🚀",
                                    topColor = if (isCurrent) Color(0xFF283E6B) else Color(0xFF00E5FF),
                                    bottomColor = if (isCurrent) Color(0xFF1A294A) else Color(0xFF0091EA),
                                    rimColor = if (isCurrent) Color(0xFF0D1629) else Color(0xFF004C8C),
                                    textColor = if (isCurrent) Color.White else Color(0xFF040A14),
                                    enabled = !isCurrent,
                                    height = 36.dp,
                                    fontSize = 11.sp,
                                    modifier = Modifier.fillMaxWidth(),
                                    onClick = { onTravelToLocation(loc) }
                                )
                            } else {
                                Tactile3DButton(
                                    text = "Открыть маршрут (${loc.unlockCostCredits} Cr)",
                                    icon = "🔓",
                                    topColor = Color(0xFFFFD54F),
                                    bottomColor = Color(0xFFFFA000),
                                    rimColor = Color(0xFF7A4900),
                                    textColor = Color(0xFF050A14),
                                    height = 36.dp,
                                    fontSize = 11.sp,
                                    modifier = Modifier.fillMaxWidth(),
                                    onClick = { onUnlockLocation(loc) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CrystalBankDialog(
    gameState: GameState,
    dailyState: DailyRewardState,
    onDismiss: () -> Unit,
    onWatchCrystalAd: () -> Unit,
    onExchangeCrystalsForCredits: (Int, Int) -> Unit,
    onBuyEnergyWithCrystals: () -> Unit
) {
    val adsLeft = (EconomyBalance.MAX_DAILY_CRYSTAL_ADS - dailyState.adsWatchedToday).coerceAtLeast(0)

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF141036), Color(0xFF080D21))))
                .shimmerBorderCard(Color(0xFFEA80FC), cornerRadius = 22.dp, borderWidth = 1.5.dp)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "💎 КВАНТОВЫЙ БАНК",
                    color = Color(0xFFEA80FC),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Black
                )
                Text(
                    text = "✕",
                    color = Color.White,
                    fontSize = 16.sp,
                    modifier = Modifier.clickable { onDismiss() }.padding(4.dp)
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF1E1342))
                    .border(1.dp, Color(0xFFEA80FC).copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                    .padding(12.dp)
            ) {
                Column {
                    Text(
                        text = "🎬 Бесплатные кристаллы (осталось $adsLeft/${EconomyBalance.MAX_DAILY_CRYSTAL_ADS} сегодня)",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Tactile3DButton(
                        text = if (adsLeft > 0) "Получить +${EconomyBalance.CRYSTALS_PER_AD} 💎" else "Лимит на сегодня исчерпан",
                        topColor = Color(0xFFEA80FC),
                        bottomColor = Color(0xFFAA00FF),
                        rimColor = Color(0xFF4A0072),
                        textColor = Color(0xFF050A14),
                        enabled = adsLeft > 0,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = onWatchCrystalAd
                    )
                }
            }

            BankActionRow(
                title = "Мешок кредитов (+600 Cr)",
                costText = "5 💎",
                onClick = { onExchangeCrystalsForCredits(5, 600) }
            )
            BankActionRow(
                title = "Сундук магната (+2500 Cr)",
                costText = "18 💎",
                onClick = { onExchangeCrystalsForCredits(18, 2500) }
            )
            BankActionRow(
                title = "Полная перезарядка энергии (100%)",
                costText = "${EconomyBalance.ENERGY_CRYSTAL_REFILL_COST} 💎",
                onClick = onBuyEnergyWithCrystals
            )
        }
    }
}

@Composable
private fun BankActionRow(
    title: String,
    costText: String,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF122040))
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Text(title, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        Tactile3DButton(
            text = costText,
            topColor = Color(0xFF00E5FF),
            bottomColor = Color(0xFF0091EA),
            rimColor = Color(0xFF004C8C),
            textColor = Color(0xFF040A14),
            height = 34.dp,
            fontSize = 11.sp,
            modifier = Modifier.width(82.dp),
            onClick = onClick
        )
    }
}

@Composable
fun VipStatusDialog(
    gameState: GameState,
    onDismiss: () -> Unit,
    onActivateVipWithCrystals: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF332408), Color(0xFF0B1226))))
                .shimmerBorderCard(Color(0xFFFFD54F), cornerRadius = 22.dp, borderWidth = 1.8.dp)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "👑 VIP-ЛИЦЕНЗИЯ ГАЛАКТИЧЕСКОГО КУПЦА",
                color = Color(0xFFFFD54F),
                fontSize = 15.sp,
                fontWeight = FontWeight.Black
            )
            Text("• Склад расширен до 24 ячеек (вместо 12)", color = Color.White, fontSize = 12.sp)
            Text("• Головитрина расширена до 8 капсул (вместо 4)", color = Color.White, fontSize = 12.sp)
            Text("• До 4 посетителей одновременно и +15% к цене сделок", color = Color.White, fontSize = 12.sp)
            Text("• Максимум энергии увеличен до 150 ⚡ и x2 оффлайн-доход", color = Color.White, fontSize = 12.sp)
            Text(
                text = "• Мгновенный бонус: +${EconomyBalance.VIP_BONUS_CREDITS} Cr и +${EconomyBalance.VIP_BONUS_CRYSTALS} 💎",
                color = Color(0xFF69F0AE),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(6.dp))

            if (gameState.isVip) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFFFD54F).copy(alpha = 0.22f))
                        .padding(12.dp)
                ) {
                    Text("👑 VIP-СТАТУС УЖЕ АКТИВЕН!", color = Color(0xFFFFD54F), fontWeight = FontWeight.Black)
                }
            } else {
                Tactile3DButton(
                    text = "Активировать за ${EconomyBalance.VIP_CRYSTAL_COST} 💎",
                    icon = "👑",
                    topColor = Color(0xFFFFD54F),
                    bottomColor = Color(0xFFFFA000),
                    rimColor = Color(0xFF7A4900),
                    textColor = Color(0xFF050A14),
                    height = 44.dp,
                    fontSize = 13.sp,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onActivateVipWithCrystals
                )
            }
            Tactile3DButton(
                text = "Закрыть",
                topColor = Color(0xFF283B63),
                bottomColor = Color(0xFF192642),
                rimColor = Color(0xFF0B1221),
                textColor = Color.White,
                height = 38.dp,
                modifier = Modifier.fillMaxWidth(),
                onClick = onDismiss
            )
        }
    }
}

@Composable
fun PoliceRaidDialog(
    reason: PoliceViolationReason,
    gameState: GameState,
    onPayFineCredits: () -> Unit,
    onPayBribeCrystals: () -> Unit,
    onConfiscateAndClear: () -> Unit
) {
    Dialog(onDismissRequest = {}) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF2B0D18), Color(0xFF12060B))))
                .shimmerBorderCard(Color(0xFFFF5252), cornerRadius = 22.dp, borderWidth = 2.dp)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "🚨 ГАЛАКТИЧЕСКАЯ ПОЛИЦИЯ",
                color = Color(0xFFFF5252),
                fontSize = 16.sp,
                fontWeight = FontWeight.Black
            )
            Text(
                text = reason.title,
                color = Color(0xFFFFD54F),
                fontSize = 13.sp,
                fontWeight = FontWeight.Black
            )
            Text(
                text = reason.description,
                color = Color.White,
                fontSize = 12.sp
            )

            Tactile3DButton(
                text = "Официальный штраф (${EconomyBalance.POLICE_BRIBE_CREDITS} Cr)",
                topColor = Color(0xFFFFD54F),
                bottomColor = Color(0xFFFFA000),
                rimColor = Color(0xFF7A4900),
                textColor = Color(0xFF050A14),
                fontSize = 11.sp,
                enabled = gameState.credits >= EconomyBalance.POLICE_BRIBE_CREDITS,
                modifier = Modifier.fillMaxWidth(),
                onClick = onPayFineCredits
            )

            Tactile3DButton(
                text = "Замять дело (${EconomyBalance.POLICE_BRIBE_CRYSTALS} 💎)",
                topColor = Color(0xFFEA80FC),
                bottomColor = Color(0xFFAA00FF),
                rimColor = Color(0xFF4A0072),
                textColor = Color(0xFF050A14),
                fontSize = 11.sp,
                enabled = gameState.crystals >= EconomyBalance.POLICE_BRIBE_CRYSTALS,
                modifier = Modifier.fillMaxWidth(),
                onClick = onPayBribeCrystals
            )

            Tactile3DButton(
                text = "Конфискация товара + 15% кассы",
                topColor = Color(0xFF455A64),
                bottomColor = Color(0xFF263238),
                rimColor = Color(0xFF101619),
                textColor = Color.White,
                fontSize = 11.sp,
                modifier = Modifier.fillMaxWidth(),
                onClick = onConfiscateAndClear
            )
        }
    }
}

@Composable
fun OfflineEarningsDialog(
    secondsAway: Long,
    creditsEarned: Int,
    isVip: Boolean,
    onCollect: (Int) -> Unit
) {
    val mins = (secondsAway / 60L).coerceAtLeast(1L)
    Dialog(onDismissRequest = { onCollect(1) }) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF102447), Color(0xFF070F21))))
                .shimmerBorderCard(Color(0xFF69F0AE), cornerRadius = 22.dp, borderWidth = 1.6.dp)
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("🌙 ВЫРУЧКА ЗА ВРЕМЯ ОТСУТСТВИЯ", color = Color(0xFF69F0AE), fontSize = 14.sp, fontWeight = FontWeight.Black)
            Text(
                text = "Головитрина работала $mins мин.${if (isVip) " (VIP x1.35)" else ""}",
                color = Color(0xFFB0BEC5),
                fontSize = 11.sp,
                textAlign = TextAlign.Center
            )
            Text("+$creditsEarned Cr", color = Color(0xFFFFD54F), fontSize = 28.sp, fontWeight = FontWeight.Black)

            Tactile3DButton(
                text = "Забрать выручку",
                topColor = Color(0xFF00E5FF),
                bottomColor = Color(0xFF0091EA),
                rimColor = Color(0xFF004C8C),
                textColor = Color(0xFF040A14),
                modifier = Modifier.fillMaxWidth(),
                onClick = { onCollect(1) }
            )
            Tactile3DButton(
                text = "Удвоить x2 (+${creditsEarned * 2} Cr)",
                icon = "🎬",
                topColor = Color(0xFF69F0AE),
                bottomColor = Color(0xFF00C853),
                rimColor = Color(0xFF004D25),
                textColor = Color(0xFF040A14),
                modifier = Modifier.fillMaxWidth(),
                onClick = { onCollect(2) }
            )
        }
    }
}

@Composable
fun StatsAndAchievementsDialog(
    gameState: GameState,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF0E1B3A), Color(0xFF070D1F))))
                .shimmerBorderCard(Color(0xFF00E5FF), cornerRadius = 22.dp, borderWidth = 1.5.dp)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("📊 СТАТИСТИКА ЛОМБАРДА", color = Color(0xFF00E5FF), fontSize = 15.sp, fontWeight = FontWeight.Black)
            Text("• Уровень мастера: ${gameState.level} (Опыт: ${gameState.exp}/${EconomyBalance.expNeededForLevel(gameState.level)})", color = Color.White, fontSize = 12.sp)
            Text("• Всего заработано: ${gameState.totalEarned} Cr", color = Color(0xFFFFD54F), fontSize = 12.sp)
            Text("• Продано артефактов: ${gameState.itemsSoldCount}", color = Color.White, fontSize = 12.sp)
            Text("• Отреставрировано предметов: ${gameState.itemsRepairedCount}", color = Color(0xFF69F0AE), fontSize = 12.sp)
            Text("• Открыто секторов: ${gameState.unlockedLocations.size}", color = Color.White, fontSize = 12.sp)

            Spacer(modifier = Modifier.height(6.dp))
            Tactile3DButton(
                text = "Закрыть",
                topColor = Color(0xFF00E5FF),
                bottomColor = Color(0xFF0091EA),
                rimColor = Color(0xFF004C8C),
                textColor = Color(0xFF040A14),
                modifier = Modifier.fillMaxWidth(),
                onClick = onDismiss
            )
        }
    }
}

@Composable
fun SettingsDialog(
    gameState: GameState,
    onDismiss: () -> Unit,
    onToggleSound: () -> Unit,
    onResetProgress: () -> Unit
) {
    var confirmReset by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF0E1B3A), Color(0xFF070D1F))))
                .border(1.5.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(22.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("⚙️ НАСТРОЙКИ", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Black)

            Tactile3DButton(
                text = if (gameState.soundEnabled) "Звуковые сигналы: ВКЛ" else "Звуковые сигналы: ВЫКЛ",
                icon = if (gameState.soundEnabled) "🔊" else "🔇",
                topColor = if (gameState.soundEnabled) Color(0xFF69F0AE) else Color(0xFF455A64),
                bottomColor = if (gameState.soundEnabled) Color(0xFF00C853) else Color(0xFF263238),
                rimColor = if (gameState.soundEnabled) Color(0xFF004D25) else Color(0xFF101619),
                textColor = if (gameState.soundEnabled) Color(0xFF040A14) else Color.White,
                modifier = Modifier.fillMaxWidth(),
                onClick = onToggleSound
            )

            if (!confirmReset) {
                Tactile3DButton(
                    text = "Сбросить прогресс игры",
                    topColor = Color(0xFF6E2232),
                    bottomColor = Color(0xFF4A1520),
                    rimColor = Color(0xFF260910),
                    textColor = Color(0xFFFF8A80),
                    fontSize = 12.sp,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { confirmReset = true }
                )
            } else {
                Tactile3DButton(
                    text = "ТОЧНО СБРОСИТЬ ВСЁ?",
                    topColor = Color(0xFFFF5252),
                    bottomColor = Color(0xFFD50000),
                    rimColor = Color(0xFF6E0000),
                    textColor = Color.White,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onResetProgress
                )
            }

            Tactile3DButton(
                text = "Готово",
                topColor = Color(0xFF283B63),
                bottomColor = Color(0xFF192642),
                rimColor = Color(0xFF0B1221),
                textColor = Color.White,
                modifier = Modifier.fillMaxWidth(),
                onClick = onDismiss
            )
        }
    }
}

@Composable
fun InterstitialAdStubDialog(
    onClose: () -> Unit
) {
    Dialog(onDismissRequest = onClose) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xFF0E172E))
                .border(1.dp, Color(0xFF00E5FF), RoundedCornerShape(20.dp))
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("📡 ГАЛАКТИЧЕСКИЙ СПОНСОР", color = Color(0xFF00E5FF), fontSize = 14.sp, fontWeight = FontWeight.Black)
            Text(
                text = "Рекламная пауза между циклами мастерской (заглушка медиации для теста).",
                color = Color(0xFFB0BEC5),
                fontSize = 12.sp,
                textAlign = TextAlign.Center
            )
            Tactile3DButton(
                text = "Продолжить работу",
                topColor = Color(0xFF00E5FF),
                bottomColor = Color(0xFF0091EA),
                rimColor = Color(0xFF004C8C),
                textColor = Color(0xFF040A14),
                modifier = Modifier.fillMaxWidth(),
                onClick = onClose
            )
        }
    }
}
