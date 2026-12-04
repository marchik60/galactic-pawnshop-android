package com.marchik60.galacticpawnshop

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            GalacticPawnshopGame()
        }
    }
}

@Composable
fun GalacticPawnshopGame() {
    val context = LocalContext.current
    val storage = remember { GameStorage(context) }
    val haptic = LocalHapticFeedback.current

    var credits by remember { mutableIntStateOf(storage.credits) }
    var crystals by remember { mutableIntStateOf(storage.crystals) }
    var brushLevel by remember { mutableIntStateOf(storage.brushLevel) }
    var autoScanner by remember { mutableStateOf(storage.autoScannerUnlocked) }

    var showShop by remember { mutableStateOf(false) }

    var customer by remember { mutableStateOf(GameGenerator.nextCustomer()) }
    var phase by remember { mutableStateOf(GamePhase.ARRIVAL) }

    var cleanliness by remember { mutableFloatStateOf(0f) }
    var solderingDone by remember { mutableStateOf(false) }
    var patienceLeft by remember { mutableIntStateOf(customer.patience) }
    var desiredSellPrice by remember { mutableFloatStateOf(customer.artifact.baseValue.toFloat()) }
    var dealMessage by remember { mutableStateOf("") }
    var scannerUsed by remember { mutableStateOf(autoScanner) }

    fun saveStats(newCredits: Int = credits, newCrystals: Int = crystals) {
        credits = newCredits
        crystals = newCrystals
        storage.credits = newCredits
        storage.crystals = newCrystals
    }

    val brushRadius = 48f + (brushLevel - 1) * 18f

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Color(0xFF0B0E17)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Верхняя панель ресурсов и кнопка магазина
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF161B29), RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("💰 $credits кр.", color = Color(0xFFFFD54F), fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Text("💎 $crystals крист.", color = Color(0xFF80DEEA), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }

                FilledTonalButton(
                    onClick = { showShop = !showShop },
                    colors = ButtonDefaults.filledTonalButtonColors(containerColor = Color(0xFF252D42))
                ) {
                    Icon(Icons.Default.Build, contentDescription = null, tint = Color(0xFF00E5FF), modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (showShop) "В зал" else "Апгрейды", color = Color.White)
                }
            }

            if (showShop) {
                // Экран магазина улучшений
                WorkshopUpgradeScreen(
                    credits = credits,
                    brushLevel = brushLevel,
                    autoScanner = autoScanner,
                    onUpgradeBrush = { cost ->
                        saveStats(newCredits = credits - cost)
                        brushLevel += 1
                        storage.brushLevel = brushLevel
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    },
                    onUnlockScanner = { cost ->
                        saveStats(newCredits = credits - cost)
                        autoScanner = true
                        scannerUsed = true
                        storage.autoScannerUnlocked = true
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                )
            } else {
                // Основной игровой экран
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Карточка клиента с аватаром и эмоцией
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF161B29), RoundedCornerShape(16.dp))
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CustomerAvatar(
                            speciesType = customer.speciesType,
                            patienceLeft = if (phase == GamePhase.BARGAIN) patienceLeft else 3
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(customer.name, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            Text(customer.speciesName, color = Color(0xFF00E5FF), fontSize = 12.sp)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(customer.artifact.description, color = Color.LightGray, fontSize = 13.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    when (phase) {
                        GamePhase.ARRIVAL -> {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = Color(0xFF161B29)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    ArtifactVisual(type = customer.artifact.type, modifier = Modifier.size(130.dp))
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(customer.artifact.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                                    if (customer.artifact.needsSoldering) {
                                        Text("⚡ Требуется пайка схемы", color = Color(0xFFFFAB40), fontSize = 12.sp)
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text("Запрос клиента: ${customer.initialOffer} кр.", color = Color(0xFFFF8A65), fontWeight = FontWeight.Bold)

                                    if (scannerUsed || autoScanner) {
                                        Text(
                                            "📡 Сканер: потолок цены ~${customer.maxBudget} кр.",
                                            color = Color(0xFF69F0AE),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            if (!scannerUsed && !autoScanner) {
                                OutlinedButton(
                                    onClick = { scannerUsed = true },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("📺 Рентген-сканер (За рекламу)", color = Color(0xFF00E5FF))
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                            }

                            Button(
                                onClick = {
                                    if (credits >= customer.initialOffer) {
                                        saveStats(newCredits = credits - customer.initialOffer)
                                        cleanliness = 0f
                                        solderingDone = !customer.artifact.needsSoldering
                                        phase = GamePhase.WORKBENCH
                                    }
                                },
                                enabled = credits >= customer.initialOffer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Выкупить на верстак (-${customer.initialOffer} кр.)")
                            }
                        }

                        GamePhase.WORKBENCH -> {
                            Text(
                                text = "Шаг 1: Сотрите космическую пыль (${(cleanliness * 100).roundToInt()}%)",
                                color = Color(0xFF00E5FF),
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(10.dp))

                            DustCleaningWorkbench(
                                artifact = customer.artifact,
                                brushRadius = brushRadius,
                                onCleanlinessChanged = { cleanliness = it }
                            )

                            Spacer(modifier = Modifier.height(14.dp))

                            Button(
                                onClick = {
                                    if (customer.artifact.needsSoldering) {
                                        phase = GamePhase.SOLDERING
                                    } else {
                                        patienceLeft = customer.patience
                                        desiredSellPrice = customer.artifact.baseValue.toFloat()
                                        phase = GamePhase.BARGAIN
                                    }
                                },
                                enabled = cleanliness >= 0.80f,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    when {
                                        cleanliness < 0.80f -> "Очистите минимум до 80%"
                                        customer.artifact.needsSoldering -> "Далее: Пайка микросхемы →"
                                        else -> "К торгам с клиентом →"
                                    }
                                )
                            }
                        }

                        GamePhase.SOLDERING -> {
                            Text(
                                text = "Шаг 2: Соедините цветные контакты припоем",
                                color = Color(0xFF69F0AE),
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(10.dp))

                            SolderingWorkbench(
                                onAllConnected = { solderingDone = true }
                            )

                            Spacer(modifier = Modifier.height(14.dp))

                            Button(
                                onClick = {
                                    patienceLeft = customer.patience
                                    desiredSellPrice = customer.artifact.baseValue.toFloat()
                                    phase = GamePhase.BARGAIN
                                },
                                enabled = solderingDone,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(if (solderingDone) "Готово! Перейти к торгам →" else "Соедините все 3 пары контактов")
                            }
                        }

                        GamePhase.BARGAIN -> {
                            val repairBonus = if (solderingDone) 1.0f else 0.7f
                            val effectiveMaxBudget = (customer.maxBudget * (0.6f + 0.4f * cleanliness) * repairBonus).roundToInt()

                            Text("Терпение: ${"❤️".repeat(patienceLeft)}", color = Color.White, fontSize = 18.sp)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                "Ваша цена: ${desiredSellPrice.roundToInt()} кр.",
                                color = Color(0xFFFFD54F),
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold
                            )

                            Slider(
                                value = desiredSellPrice,
                                onValueChange = { desiredSellPrice = it },
                                valueRange = (customer.initialOffer.toFloat())..(customer.maxBudget * 1.4f),
                                modifier = Modifier.fillMaxWidth()
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            Button(
                                onClick = {
                                    val offer = desiredSellPrice.roundToInt()
                                    if (offer <= effectiveMaxBudget) {
                                        val bonusCrystal = if (cleanliness >= 0.96f) 1 else 0
                                        saveStats(newCredits = credits + offer, newCrystals = crystals + bonusCrystal)
                                        val profit = offer - customer.initialOffer
                                        dealMessage = "Сделка закрыта!\nВыручка: $offer кр. (Прибыль: +$profit кр.)" +
                                                if (bonusCrystal > 0) "\n💎 Идеальная чистка: +1 кристалл!" else ""
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        phase = GamePhase.RESULT
                                    } else {
                                        patienceLeft -= 1
                                        if (patienceLeft <= 0) {
                                            dealMessage = "Клиент в ярости ушёл! Вы потеряли вложенные кредиты."
                                            phase = GamePhase.RESULT
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Предложить цену")
                            }

                            if (patienceLeft == 1) {
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = { patienceLeft = 3 },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("📺 Угостить космическим кофе (+2 ❤️ за рекламу)", color = Color(0xFFFFAB40))
                                }
                            }
                        }

                        GamePhase.RESULT -> {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = Color(0xFF161B29)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = dealMessage,
                                    color = Color.White,
                                    fontSize = 17.sp,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = {
                                    customer = GameGenerator.nextCustomer()
                                    scannerUsed = autoScanner
                                    phase = GamePhase.ARRIVAL
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Следующий клиент →")
                            }
                        }
                    }
                }
            }

            Text(
                text = "Galactic Pawnshop v0.2-visual",
                color = Color.Gray,
                fontSize = 12.sp,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }
    }
}

@Composable
fun WorkshopUpgradeScreen(
    credits: Int,
    brushLevel: Int,
    autoScanner: Boolean,
    onUpgradeBrush: (Int) -> Unit,
    onUnlockScanner: (Int) -> Unit
) {
    val brushCost = brushLevel * 300
    val scannerCost = 1000

    Column(modifier = Modifier.fillMaxWidth()) {
        Text("🛠 Улучшения верстака", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(16.dp))

        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF161B29)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Ультразвуковая щетка (Ур. $brushLevel)", color = Color(0xFF00E5FF), fontWeight = FontWeight.Bold)
                Text("Увеличивает площадь очистки пыли за одно движение.", color = Color.LightGray, fontSize = 13.sp)
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = { onUpgradeBrush(brushCost) },
                    enabled = credits >= brushCost && brushLevel < 5,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (brushLevel >= 5) "Макс. уровень" else "Улучшить за $brushCost кр.")
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF161B29)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Стационарный рентген-сканер", color = Color(0xFF69F0AE), fontWeight = FontWeight.Bold)
                Text("Автоматически показывает максимальный бюджет всех клиентов.", color = Color.LightGray, fontSize = 13.sp)
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = { onUnlockScanner(scannerCost) },
                    enabled = credits >= scannerCost && !autoScanner,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (autoScanner) "Установлено" else "Купить за $scannerCost кр.")
                }
            }
        }
    }
}
