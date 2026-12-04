package com.marchik60.galacticpawnshop

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
    var credits by remember { mutableIntStateOf(500) }
    var crystals by remember { mutableIntStateOf(5) }
    var customer by remember { mutableStateOf(GameGenerator.nextCustomer()) }
    var phase by remember { mutableStateOf(GamePhase.ARRIVAL) }

    var cleanliness by remember { mutableFloatStateOf(0f) }
    var patienceLeft by remember { mutableIntStateOf(customer.patience) }
    var desiredSellPrice by remember { mutableFloatStateOf(customer.artifact.baseValue.toFloat()) }
    var dealMessage by remember { mutableStateOf("") }
    var scannerUsed by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Color(0xFF0E121B)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Верхняя панель ресурсов
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF1A1F2E), RoundedCornerShape(12.dp))
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("💰 Кредиты: $credits", color = Color(0xFFFFD54F), fontWeight = FontWeight.Bold)
                Text("💎 Кристаллы: $crystals", color = Color(0xFF80DEEA), fontWeight = FontWeight.Bold)
            }

            // Основная игровая зона
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "${customer.name} (${customer.species})",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = customer.artifact.description,
                    color = Color.LightGray,
                    fontSize = 14.sp
                )
                Spacer(modifier = Modifier.height(16.dp))

                when (phase) {
                    GamePhase.ARRIVAL -> {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1F2E)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text("Предмет: ${customer.artifact.name}", color = Color.White, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("Цена выкупа: ${customer.initialOffer} кредитов", color = Color(0xFFFF8A65))
                                if (scannerUsed) {
                                    Text(
                                        "📡 Рентген-сканер: потолок цены ~${customer.maxBudget} кр.",
                                        color = Color(0xFF69F0AE),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Прототип кнопки за рекламу / кристаллы
                        if (!scannerUsed) {
                            OutlinedButton(
                                onClick = { scannerUsed = true },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("📺 Рентген-сканер (За рекламу / 1💎)", color = Color(0xFF00E5FF))
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                        }

                        Button(
                            onClick = {
                                if (credits >= customer.initialOffer) {
                                    credits -= customer.initialOffer
                                    cleanliness = 0f
                                    phase = GamePhase.WORKBENCH
                                }
                            },
                            enabled = credits >= customer.initialOffer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Выкупить и отправить на верстак (-${customer.initialOffer} кр.)")
                        }
                    }

                    GamePhase.WORKBENCH -> {
                        Text(
                            text = "Проведите пальцем, чтобы счистить космическую пыль: ${(cleanliness * 100).roundToInt()}%",
                            color = Color(0xFF00E5FF),
                            fontSize = 14.sp
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        DustCleaningWorkbench(
                            artifactName = customer.artifact.name,
                            onCleanlinessChanged = { cleanliness = it }
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Button(
                            onClick = {
                                patienceLeft = customer.patience
                                desiredSellPrice = customer.artifact.baseValue.toFloat()
                                phase = GamePhase.BARGAIN
                            },
                            enabled = cleanliness >= 0.75f,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                if (cleanliness >= 0.75f) "Завершить реставрацию и перейти к торгам"
                                else "Очистите минимум до 75%"
                            )
                        }
                    }

                    GamePhase.BARGAIN -> {
                        val effectiveMaxBudget = (customer.maxBudget * (0.6f + 0.4f * cleanliness)).roundToInt()

                        Text("Терпение покупателя: ${"❤️".repeat(patienceLeft)}", color = Color.White, fontSize = 18.sp)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            "Ваша цена: ${desiredSellPrice.roundToInt()} кредитов",
                            color = Color(0xFFFFD54F),
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Slider(
                            value = desiredSellPrice,
                            onValueChange = { desiredSellPrice = it },
                            valueRange = (customer.initialOffer.toFloat())..(customer.maxBudget * 1.4f),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Button(
                            onClick = {
                                val offer = desiredSellPrice.roundToInt()
                                if (offer <= effectiveMaxBudget) {
                                    credits += offer
                                    val profit = offer - customer.initialOffer
                                    dealMessage = "Сделка состоялась! Выручка: $offer кр. (Чистая прибыль: +$profit кр.)"
                                    phase = GamePhase.RESULT
                                } else {
                                    patienceLeft -= 1
                                    if (patienceLeft <= 0) {
                                        dealMessage = "Клиент разозлился из-за высокой цены и ушёл! Товар остался пылиться на складе."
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
                        Text(dealMessage, color = Color.White, fontSize = 18.sp)
                        Spacer(modifier = Modifier.height(20.dp))
                        Button(
                            onClick = {
                                customer = GameGenerator.nextCustomer()
                                scannerUsed = false
                                phase = GamePhase.ARRIVAL
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Следующий клиент →")
                        }
                    }
                }
            }

            // Нижний колонтитул версии
            Text(
                text = "Galactic Pawnshop v0.1-mvp",
                color = Color.Gray,
                fontSize = 12.sp,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }
    }
}
