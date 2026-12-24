package com.marchik60.galacticpawnshop

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.delay
import java.util.UUID
import kotlin.random.Random

@Composable
fun ScavengeExpeditionDialog(
    location: LocationSpec,
    credits: Int,
    onFoundItem: (RepairItemInstance) -> Unit,
    onCaughtByGuard: () -> Unit,
    onBribeGuard: () -> Boolean,
    onClose: () -> Unit
) {
    val guardRes = rememberDrawableRes(location.guardDrawable)
    val bgRes = rememberDrawableRes(location.scrapBgDrawable)
    var searchCount by remember { mutableIntStateOf(0) }
    var guardAlert by remember { mutableStateOf(false) }
    var logMsg by remember { mutableStateOf("Осмотрите завалы сектора. С каждым поиском риск тревоги выше!") }
    var foundPreview by remember { mutableStateOf<RepairItemInstance?>(null) }

    val inf = rememberInfiniteTransition(label = "guard_pulse")
    val pulse by inf.animateFloat(
        initialValue = 0.6f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "p"
    )

    Dialog(onDismissRequest = onClose) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0A1226)),
            border = BorderStroke(1.5.dp, if (guardAlert) Color(0xFFFF5252) else Color(0xFF00E5FF)),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clip(RoundedCornerShape(14.dp))
                ) {
                    if (bgRes != 0) {
                        Image(
                            painter = painterResource(id = bgRes),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.45f))
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(10.dp)
                    ) {
                        if (guardRes != 0) {
                            Image(
                                painter = painterResource(id = guardRes),
                                contentDescription = null,
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .border(2.dp, if (guardAlert) Color(0xFFFF5252) else Color(0xFFFFD54F), CircleShape)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Column {
                            Text("СВАЛКА: ${location.name}", color = Color.White, fontWeight = FontWeight.Black, fontSize = 13.sp)
                            val riskPct = ((searchCount + 1) * 24).coerceAtMost(85)
                            Text(
                                text = "Риск обнаружения охраной: $riskPct%",
                                color = Color(0xFFFFAB40).copy(alpha = pulse),
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(logMsg, color = Color(0xFFE0F7FA), fontSize = 12.sp)
                Spacer(modifier = Modifier.height(10.dp))

                if (guardAlert) {
                    Text(
                        text = "🚨 Охранный дроид перехватил сигнал! Откупитесь или вызывайте полицию.",
                        color = Color(0xFFFF5252),
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = {
                            if (onBribeGuard()) {
                                guardAlert = false
                                logMsg = "Охрана отключила сенсоры. Можно уходить с добычей!"
                            }
                        },
                        enabled = credits >= EconomyBalance.GUARD_BRIBE_CREDITS,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFD54F)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "Договориться с охраной (${EconomyBalance.GUARD_BRIBE_CREDITS} Cr)",
                            color = Color.Black,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    OutlinedButton(
                        onClick = onCaughtByGuard,
                        border = BorderStroke(1.dp, Color(0xFFFF5252)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Сдаться патрулю сектора", color = Color(0xFFFF8A80))
                    }
                } else {
                    foundPreview?.let { item ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF13244B))
                                .padding(8.dp)
                        ) {
                            ArtifactThumbnail(drawableName = item.artifact.drawableName, size = 46)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.artifact.name, color = Color(0xFFFFD54F), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                Text("Состояние: ${item.conditionPercent}%", color = Color(0xFF80D8FF), fontSize = 11.sp)
                            }
                            Button(
                                onClick = { onFoundItem(item) },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF69F0AE))
                            ) {
                                Text("ЗАБРАТЬ", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                val risk = ((searchCount + 1) * 24).coerceAtMost(85)
                                searchCount++
                                if (Random.nextInt(100) < risk) {
                                    guardAlert = true
                                } else {
                                    val pool = GameCatalog.getArtifactsForLocation(location.id)
                                    val art = pool.random()
                                    val damCount = if (art.rarityTier >= 2 && Random.nextBoolean()) 2 else 1
                                    val damages = art.possibleDamages.shuffled().take(damCount)
                                    foundPreview = RepairItemInstance(
                                        uid = UUID.randomUUID().toString(),
                                        artifact = art,
                                        conditionPercent = 28 + Random.nextInt(32),
                                        remainingDamages = damages,
                                        isHackRepaired = false
                                    )
                                    logMsg = "Обнаружен артефакт! Заберите его или рискните искать дальше."
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E5FF)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("ИСКАТЬ ЕЩЁ", color = Color.Black, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(onClick = onClose, modifier = Modifier.weight(0.8f)) {
                            Text("Уйти", color = Color.LightGray)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PoliceEncounterDialog(
    reason: PoliceViolationReason,
    credits: Int,
    crystals: Int,
    hasConfiscatableItems: Boolean,
    onBribeCredits: () -> Unit,
    onBribeCrystals: () -> Unit,
    onBribeAd: () -> Unit,
    onSurrender: () -> Unit
) {
    val policeRes = rememberDrawableRes("char_police")
    val inf = rememberInfiniteTransition(label = "siren")
    val flash by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(420), RepeatMode.Reverse),
        label = "f"
    )
    val sirenColor = if (flash > 0.5f) Color(0xFFFF1744) else Color(0xFF2979FF)

    Dialog(onDismissRequest = {}) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0B1022)),
            border = BorderStroke(2.dp, sirenColor),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(16.dp)
            ) {
                Text("🚨 ГАЛАКТИЧЕСКАЯ ПОЛИЦИЯ 🚨", color = sirenColor, fontWeight = FontWeight.Black, fontSize = 15.sp)
                Spacer(modifier = Modifier.height(8.dp))
                if (policeRes != 0) {
                    Image(
                        painter = painterResource(id = policeRes),
                        contentDescription = null,
                        modifier = Modifier
                            .size(92.dp)
                            .clip(CircleShape)
                            .border(2.dp, sirenColor, CircleShape)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(reason.title, color = Color(0xFFFFD54F), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text(reason.description, color = Color(0xFFCFD8DC), fontSize = 12.sp)
                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = onBribeCredits,
                    enabled = credits >= EconomyBalance.POLICE_BRIBE_CREDITS,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFD54F)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "Штраф на месте (${EconomyBalance.POLICE_BRIBE_CREDITS} Cr)",
                        color = Color.Black,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Button(
                    onClick = onBribeCrystals,
                    enabled = crystals >= EconomyBalance.POLICE_BRIBE_CRYSTALS,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE040FB)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "Дипломатический жетон (${EconomyBalance.POLICE_BRIBE_CRYSTALS} 💎)",
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Button(
                    onClick = onBribeAd,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E5FF)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("📺 Амнистия за рекламу", color = Color.Black, fontWeight = FontWeight.Bold)
                }

                Spacer(modifier = Modifier.height(6.dp))

                OutlinedButton(
                    onClick = onSurrender,
                    border = BorderStroke(1.dp, Color(0xFFFF5252)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (hasConfiscatableItems) "Отдать 1 артефакт со склада" else "Оплатить конфискацию (30% Cr)",
                        color = Color(0xFFFF8A80),
                        fontSize = 11.sp
                    )
                }
            }
        }
    }
}

@Composable
fun SectorsDialog(
    state: GameState,
    onSelectSector: (LocationSpec) -> Unit,
    onUnlockSector: (LocationSpec) -> Unit,
    onClose: () -> Unit
) {
    Dialog(onDismissRequest = onClose) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0B1328)),
            border = BorderStroke(1.5.dp, Color(0xFF00E5FF)),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(14.dp)
            ) {
                Text("🌌 КАРТА СЕКТОРОВ ГАЛАКТИКИ", color = Color(0xFF00E5FF), fontWeight = FontWeight.Black, fontSize = 14.sp)

                GameCatalog.locations.forEach { loc ->
                    val unlocked = loc.id in state.unlockedLocations
                    val isCurrent = loc.id == state.currentLocationId
                    val cardBgRes = rememberDrawableRes(getLocationCardDrawable(loc.id))

                    Card(
                        border = BorderStroke(
                            width = if (isCurrent) 2.dp else 1.dp,
                            color = if (isCurrent) Color(0xFF69F0AE) else Color(0xFF00E5FF).copy(alpha = 0.4f)
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(104.dp)
                            .clickable(enabled = unlocked) { onSelectSector(loc) }
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            if (cardBgRes != 0) {
                                Image(
                                    painter = painterResource(id = cardBgRes),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(
                                                Color(0xFF050A18).copy(alpha = 0.90f),
                                                Color(0xFF050A18).copy(alpha = 0.45f)
                                            )
                                        )
                                    )
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(12.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(loc.name, color = Color.White, fontWeight = FontWeight.Black, fontSize = 14.sp)
                                    Text(loc.subtitle, color = Color(0xFFB0BEC5), fontSize = 11.sp, maxLines = 2)
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                if (isCurrent) {
                                    Text("ВЫ ЗДЕСЬ", color = Color(0xFF69F0AE), fontWeight = FontWeight.Black, fontSize = 11.sp)
                                } else if (unlocked) {
                                    Button(
                                        onClick = { onSelectSector(loc) },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E5FF)),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                                    ) {
                                        Text("ЛЕТЕТЬ", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                    }
                                } else {
                                    Button(
                                        onClick = { onUnlockSector(loc) },
                                        enabled = state.credits >= loc.unlockCredits,
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFD54F)),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text("${loc.unlockCredits} Cr", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                }

                OutlinedButton(onClick = onClose, modifier = Modifier.fillMaxWidth()) {
                    Text("Закрыть карту", color = Color.LightGray)
                }
            }
        }
    }
}

@Composable
fun BankDialog(
    state: GameState,
    dailyState: DailyRewardState,
    onWatchCrystalAd: () -> Unit,
    onExchangeCrystals: (Int, Int) -> Unit,
    onRefillEnergy: () -> Unit,
    onActivateVip: () -> Unit,
    onClose: () -> Unit
) {
    val adsLeft = (EconomyBalance.MAX_DAILY_CRYSTAL_ADS - dailyState.adsWatchedToday).coerceAtLeast(0)

    Dialog(onDismissRequest = onClose) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0B1328)),
            border = BorderStroke(1.5.dp, Color(0xFFFFD54F)),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(14.dp)
            ) {
                Text("🏦 ГАЛАКТИЧЕСКИЙ БАНК И VIP", color = Color(0xFFFFD54F), fontWeight = FontWeight.Black, fontSize = 14.sp)

                Button(
                    onClick = onWatchCrystalAd,
                    enabled = adsLeft > 0,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE040FB)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "📺 +${EconomyBalance.CRYSTALS_PER_AD} 💎 за рекламу (осталось $adsLeft/${EconomyBalance.MAX_DAILY_CRYSTAL_ADS})",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                }

                Button(
                    onClick = { onExchangeCrystals(5, 450) },
                    enabled = state.crystals >= 5,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1A2F5A)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Обменять 5 💎 → 450 Cr", color = Color(0xFFFFD54F), fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = { onExchangeCrystals(15, 1600) },
                    enabled = state.crystals >= 15,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1A2F5A)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Обменять 15 💎 → 1600 Cr", color = Color(0xFFFFD54F), fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = onRefillEnergy,
                    enabled = state.crystals >= EconomyBalance.ENERGY_CRYSTAL_REFILL_COST && state.energy < state.maxEnergy,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00838F)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Полная энергия ⚡ (${EconomyBalance.ENERGY_CRYSTAL_REFILL_COST} 💎)", color = Color.White, fontWeight = FontWeight.Bold)
                }

                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1A0E)),
                    border = BorderStroke(1.dp, Color(0xFFFFD54F))
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = if (state.isVip) "👑 VIP-ЛИЦЕНЗИЯ АКТИВНА" else "👑 VIP-ЛИЦЕНЗИЯ ТОРГОВЦА",
                            color = Color(0xFFFFD54F),
                            fontWeight = FontWeight.Black,
                            fontSize = 12.sp
                        )
                        Text(
                            "• 24 слота склада и 8 витрин\n• Бонус к торгу и 20 макс. энергии\n• Мгновенный бонус +1500 Cr и +10 💎",
                            color = Color(0xFFFFECB3),
                            fontSize = 11.sp
                        )
                        if (!state.isVip) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Button(
                                onClick = onActivateVip,
                                enabled = state.crystals >= EconomyBalance.VIP_CRYSTAL_COST,
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFD54F)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("АКТИВИРОВАТЬ (${EconomyBalance.VIP_CRYSTAL_COST} 💎)", color = Color.Black, fontWeight = FontWeight.Black)
                            }
                        }
                    }
                }

                OutlinedButton(onClick = onClose, modifier = Modifier.fillMaxWidth()) {
                    Text("Закрыть", color = Color.LightGray)
                }
            }
        }
    }
}

@Composable
fun SettingsDialog(
    state: GameState,
    onToggleSound: () -> Unit,
    onToggleBg: () -> Unit,
    onReset: () -> Unit,
    onClose: () -> Unit
) {
    var confirmReset by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onClose) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0B1328)),
            border = BorderStroke(1.dp, Color(0xFF00E5FF)),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(16.dp)) {
                Text("⚙️ НАСТРОЙКИ ИГРЫ", color = Color(0xFF00E5FF), fontWeight = FontWeight.Black, fontSize = 15.sp)

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Звуковые сигналы", color = Color.White, modifier = Modifier.weight(1f))
                    Switch(checked = state.soundEnabled, onCheckedChange = { onToggleSound() })
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Анимация фонов", color = Color.White, modifier = Modifier.weight(1f))
                    Switch(checked = state.animatedBg, onCheckedChange = { onToggleBg() })
                }

                if (!confirmReset) {
                    OutlinedButton(
                        onClick = { confirmReset = true },
                        border = BorderStroke(1.dp, Color(0xFFFF5252)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Сбросить прогресс", color = Color(0xFFFF8A80))
                    }
                } else {
                    Button(
                        onClick = onReset,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF5252)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("ТОЧНО УДАЛИТЬ СОХРАНЕНИЕ?", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }

                Button(onClick = onClose, modifier = Modifier.fillMaxWidth()) {
                    Text("Готово")
                }
            }
        }
    }
}

@Composable
fun OfflineIncomeDialog(
    elapsedSeconds: Long,
    earnedCredits: Int,
    onDoubleWithAd: () -> Unit,
    onClaim: () -> Unit
) {
    val mins = (elapsedSeconds / 60L).coerceAtLeast(1L)
    Dialog(onDismissRequest = onClaim) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0B1328)),
            border = BorderStroke(1.5.dp, Color(0xFF69F0AE)),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(16.dp)
            ) {
                Text("⏳ ДОХОД ЗА ВРЕМЯ ОТСУТСТВИЯ", color = Color(0xFF69F0AE), fontWeight = FontWeight.Black, fontSize = 14.sp)
                Spacer(modifier = Modifier.height(6.dp))
                Text("Вас не было: $mins мин.", color = Color(0xFFB0BEC5), fontSize = 12.sp)
                Text("Витрины принесли: +$earnedCredits Cr", color = Color(0xFFFFD54F), fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = onDoubleWithAd,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFD54F)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("📺 УДВОИТЬ (+${earnedCredits * 2} Cr)", color = Color.Black, fontWeight = FontWeight.Black)
                }
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedButton(onClick = onClaim, modifier = Modifier.fillMaxWidth()) {
                    Text("Забрать $earnedCredits Cr", color = Color.White)
                }
            }
        }
    }
}

@Composable
fun InterstitialStubDialog(
    placementLabel: String,
    onDismiss: () -> Unit
) {
    var secLeft by remember { mutableIntStateOf(3) }
    LaunchedEffect(Unit) {
        while (secLeft > 0) {
            delay(1000L)
            secLeft--
        }
    }

    Dialog(onDismissRequest = {}) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0A0F1E)),
            border = BorderStroke(1.dp, Color(0xFF00E5FF)),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(18.dp)
            ) {
                Text("📡 КОСМО-ТРАНСЛЯЦИЯ ($placementLabel)", color = Color(0xFF00E5FF), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Spacer(modifier = Modifier.height(10.dp))
                Text("Рекламная пауза торговой гильдии", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = onDismiss,
                    enabled = secLeft == 0,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (secLeft > 0) "Закрыть через $secLeft..." else "ПРОДОЛЖИТЬ ИГРУ")
                }
            }
        }
    }
}
