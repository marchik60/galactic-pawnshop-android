package com.marchik60.galacticpawnshop

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

data class JunkyardUniqueScene(
    val id: String,
    val title: String,
    val sectorTag: String,
    val prompt: String,
    val mechanic: UniqueMechanicType,
    val accent: Color,
    val secondary: Color,
    val speed: Float = 1.2f
)

object JunkyardSceneRotator {
    private const val COOLDOWN_TURNS = 5
    private val inMemoryHistory = ArrayDeque<String>(COOLDOWN_TURNS + 1)

    val allScenes: List<JunkyardUniqueScene> = listOf(
        JunkyardUniqueScene("jk_01", "Квантовый шифр-диск контейнера", "Ржавый док", "Совместите оба кольца замка с зелёным маркером за 01:00", UniqueMechanicType.M01_ORBIT_RING_LOCK, Color(0xFFFFB300), Color(0xFF00E5FF), 1.15f),
        JunkyardUniqueScene("jk_02", "Перемыкание энерго-шины 3×3", "Отвал реакторов", "Поверните сегменты цепи, соединив питание шлюза", UniqueMechanicType.M02_PLASMA_SWEEP, Color(0xFF76FF03), Color(0xFFFFD54F), 1.25f),
        JunkyardUniqueScene("jk_03", "Резка заклинившего люка", "Кладбище фрегатов", "Проведите плазменный резак по всем точкам сварного шва", UniqueMechanicType.M03_VECTOR_LASER_CUT, Color(0xFFFF5252), Color(0xFFFFEA00), 1.18f),
        JunkyardUniqueScene("jk_04", "Глушение охранного маяка", "Периметр сектора", "Зажмите палец и держите импульс в зелёном окне шкалы", UniqueMechanicType.M04_CAPACITOR_HOLD, Color(0xFF00E5FF), Color(0xFF69F0AE), 1.20f),
        JunkyardUniqueScene("jk_05", "Матрица доступа хранилища", "Грузовой отсек", "Запомните вспыхнувшую комбинацию ячеек и повторите её", UniqueMechanicType.M05_CRYSTAL_SHATTER, Color(0xFFFF9100), Color(0xFFFFE57F), 1.25f),
        JunkyardUniqueScene("jk_06", "Обход лазерной сигнализации", "Хранилище конфиската", "Нажимайте на вспыхивающие узлы периметра строго по порядку", UniqueMechanicType.M06_CONSTELLATION_LINK, Color(0xFFE040FB), Color(0xFF00E5FF), 1.20f),
        JunkyardUniqueScene("jk_07", "Прожиг примерзших петель сейфа", "Крио-отвал", "Нагрейте замок горелкой до оранжевой шкалы и резко отпустите", UniqueMechanicType.M07_THERMAL_QUENCH, Color(0xFFFF6E40), Color(0xFF40C4FF), 1.20f),
        JunkyardUniqueScene("jk_08", "Коммутация клемм контейнера", "Хим-отстойник", "Соедините попарно одноцветные контакты терминала", UniqueMechanicType.M08_GRAVITY_WELL_PULL, Color(0xFF1DE9B6), Color(0xFFFFD54F), 1.25f),
        JunkyardUniqueScene("jk_09", "Нейтрализация кислотных капсул", "Батарейный могильник", "Удерживайте заряд в зелёном окне нейтрализатора", UniqueMechanicType.M09_SONIC_BUBBLE_POP, Color(0xFF64FFDA), Color(0xFFFF4081), 1.25f),
        JunkyardUniqueScene("jk_10", "Подбор частоты грузового дрона", "Диспетчерская вышка", "Двигайте палец по горизонтали, совмещая волну перехвата", UniqueMechanicType.M10_WAVE_PHASE_TUNE, Color(0xFF40C4FF), Color(0xFF69F0AE), 1.25f),
        JunkyardUniqueScene("jk_11", "Стабилизация нестабильного ядра", "Аварийный блок", "Удерживайте светящийся индикатор строго в центре кольца", UniqueMechanicType.M11_GYRO_STABILIZER, Color(0xFFFFD54F), Color(0xFFFF5252), 1.20f),
        JunkyardUniqueScene("jk_12", "Инверсия щитка погрузчика 3×3", "Сортировочный цех", "Зажгите все 9 ячеек распределителя (нажатие меняет соседей)", UniqueMechanicType.M12_GRID_MATRIX_FLIP, Color(0xFF00E676), Color(0xFF00E5FF), 1.30f),
        JunkyardUniqueScene("jk_13", "Отсечка таймера старой мины", "Минный склад", "Тапайте по экрану ровно в момент прохождения зелёной зоны", UniqueMechanicType.M13_PENDULUM_TIMING, Color(0xFFFF1744), Color(0xFFFFD54F), 1.25f),
        JunkyardUniqueScene("jk_14", "Оптический замок камеры патруля", "Пост наблюдения", "Поверните сегменты шины, чтобы замкнуть цепь обхода", UniqueMechanicType.M14_BEAM_REFLECTOR, Color(0xFF00E5FF), Color(0xFFE040FB), 1.25f),
        JunkyardUniqueScene("jk_15", "Синхронизация катушек шлюза", "Топливный терминал", "Переключайте полюса катушек до полного согласования (+)", UniqueMechanicType.M23_POLARITY_MATCH, Color(0xFFFFAB40), Color(0xFF00E5FF), 1.20f)
    )

    fun pickNext(prefs: GamePrefsStorage): JunkyardUniqueScene {
        val recent = (prefs.recentScavengeIds + inMemoryHistory).takeLast(COOLDOWN_TURNS)
        val available = allScenes.filter { it.id !in recent }
        val chosen = if (available.isNotEmpty()) available.random()
        else allScenes.filterNot { it.id == recent.lastOrNull() }.random()

        if (inMemoryHistory.size >= COOLDOWN_TURNS) inMemoryHistory.removeFirst()
        inMemoryHistory.addLast(chosen.id)
        prefs.recentScavengeIds = (prefs.recentScavengeIds.filterNot { it == chosen.id } + chosen.id).takeLast(COOLDOWN_TURNS)
        return chosen
    }
}

@Composable
fun JunkyardTimedMinigameDialog(
    location: LocationSpec,
    credits: Int,
    level: Int,
    prefs: GamePrefsStorage,
    onDismiss: () -> Unit,
    onLootClaimed: (artifact: ArtifactSpec, bonusCredits: Int) -> Unit,
    onGuardBribedWithCash: (cost: Int) -> Unit,
    onWatchAdEscapeGuard: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scene = remember { JunkyardSceneRotator.pickNext(prefs) }
    val targetLoot = remember(location.id, level) {
        val locItems = GameCatalog.allArtifacts.filter { it.locationId == location.id }
            .ifEmpty { GameCatalog.spaceArtifacts }
        val filtered = locItems.filter {
            it.rarity != ItemRarity.LEGENDARY || level >= 3 || it.junkyardOnly
        }.ifEmpty { locItems }
        filtered.random()
    }

    val biome = when (location.id) {
        LocationId.SPACE -> ArenaBiome.SPACE
        LocationId.SEA -> ArenaBiome.SEA
        LocationId.WINTER -> ArenaBiome.WINTER
        else -> ArenaBiome.JUNKYARD
    }

    val bgRes = rememberDrawableRes(location.junkyardBg)
    val guardRes = rememberDrawableRes(location.guardDrawable)
    val lootRes = rememberDrawableRes(targetLoot.drawableName)

    var progress by remember { mutableFloatStateOf(0f) }
    var secondsLeft by remember { mutableIntStateOf(60) }
    var isCompleted by remember { mutableStateOf(false) }
    var isCaughtByGuard by remember { mutableStateOf(false) }

    val bribeCost = EconomyBalance.GUARD_BRIBE_CREDITS
    val bonusScrap = remember(targetLoot) { (targetLoot.baseValue * 0.22f).roundToInt().coerceAtLeast(30) }

    LaunchedEffect(isCompleted, isCaughtByGuard) {
        while (!isCompleted && !isCaughtByGuard && secondsLeft > 0) {
            delay(1000L)
            secondsLeft -= 1
            if (secondsLeft in 1..10) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            if (secondsLeft <= 0 && !isCompleted) {
                isCaughtByGuard = true
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            }
        }
    }

    val timerColor by animateColorAsState(
        targetValue = when {
            secondsLeft <= 10 -> Color(0xFFFF5252)
            secondsLeft <= 25 -> Color(0xFFFFB300)
            else -> Color(0xFF69F0AE)
        },
        label = "junkTimer"
    )

    Dialog(
        onDismissRequest = { if (!isCaughtByGuard) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF070D1D)),
            border = BorderStroke(
                width = 2.dp,
                brush = Brush.horizontalGradient(
                    listOf(
                        if (isCaughtByGuard) Color(0xFFFF5252) else scene.accent,
                        Color.White.copy(alpha = 0.6f),
                        if (isCaughtByGuard) Color(0xFFFF5252) else scene.accent
                    )
                )
            ),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .shadow(26.dp, RoundedCornerShape(24.dp))
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                if (bgRes != 0) {
                    Image(
                        painter = painterResource(bgRes),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        alpha = 0.28f,
                        modifier = Modifier.matchParentSize()
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    (if (isCaughtByGuard) Color(0xFFFF1744) else scene.accent).copy(alpha = 0.18f),
                                    Color(0xFF060B17).copy(alpha = 0.93f)
                                )
                            )
                        )
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "🛸 ${location.junkyardTitle.uppercase()} // ${scene.sectorTag.uppercase()}",
                                color = scene.accent,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.7.sp
                            )
                            Text(
                                text = scene.title,
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Black
                            )
                        }

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(timerColor.copy(alpha = 0.2f))
                                .border(1.5.dp, timerColor, RoundedCornerShape(12.dp))
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "⏱ %02d:%02d".format(secondsLeft / 60, secondsLeft % 60),
                                color = timerColor,
                                fontWeight = FontWeight.Black,
                                fontSize = 14.sp
                            )
                        }

                        if (!isCaughtByGuard) {
                            Spacer(Modifier.width(8.dp))
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.12f))
                                    .clickable { onDismiss() }
                            ) {
                                Text("✕", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    when {
                        isCaughtByGuard -> {
                            if (guardRes != 0) {
                                Image(
                                    painter = painterResource(guardRes),
                                    contentDescription = null,
                                    modifier = Modifier
                                        .size(88.dp)
                                        .clip(CircleShape)
                                        .border(2.dp, Color(0xFFFF5252), CircleShape)
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "ТРЕВОГА! ПРИШЛА ОХРАНА!",
                                color = Color(0xFFFF5252),
                                fontWeight = FontWeight.Black,
                                fontSize = 15.5.sp,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = location.guardTitle,
                                color = Color(0xFFFFD54F),
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "1 минута истекла! Патруль заблокировал выход с находкой «${targetLoot.name}».",
                                color = Color(0xFFCFD8DC),
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(14.dp))

                            Button(
                                onClick = {
                                    onGuardBribedWithCash(bribeCost)
                                    onLootClaimed(targetLoot, 0)
                                },
                                enabled = credits >= bribeCost,
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFB300)),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Text(
                                    text = "🪙 Дать взятку и забрать находку ($bribeCost 🪙)",
                                    color = Color.Black,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 12.sp
                                )
                            }

                            Spacer(Modifier.height(8.dp))

                            Button(
                                onClick = {
                                    onWatchAdEscapeGuard()
                                    onLootClaimed(targetLoot, 0)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00C853)),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Text(
                                    text = "📺 Отвлечь охрану (Реклама) и уйти с лутом",
                                    color = Color.White,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 12.sp
                                )
                            }

                            Spacer(Modifier.height(8.dp))

                            OutlinedButton(
                                onClick = onDismiss,
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().height(42.dp)
                            ) {
                                Text("Бросить находку и уйти", color = Color(0xFFB0BEC5), fontSize = 12.sp)
                            }
                        }

                        isCompleted -> {
                            if (lootRes != 0) {
                                Image(
                                    painter = painterResource(lootRes),
                                    contentDescription = null,
                                    modifier = Modifier
                                        .size(90.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(Color(0xFF132240))
                                        .border(2.dp, Color(0xFF69F0AE), RoundedCornerShape(18.dp))
                                        .padding(8.dp)
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "АРТЕФАКТ ДОБЫТ ЗА ${60 - secondsLeft} СЕК!",
                                color = Color(0xFF69F0AE),
                                fontWeight = FontWeight.Black,
                                fontSize = 16.sp
                            )
                            Text(
                                text = "${targetLoot.name} (${targetLoot.rarity.title})",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp
                            )
                            Text(
                                text = "Найдено лома на сумму: +$bonusScrap 🪙",
                                color = Color(0xFFFFD54F),
                                fontSize = 12.sp
                            )
                            Spacer(Modifier.height(14.dp))
                            Button(
                                onClick = { onLootClaimed(targetLoot, bonusScrap) },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E676)),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().height(50.dp)
                            ) {
                                Text(
                                    text = "📦 ОТПРАВИТЬ НА СКЛАД (+$bonusScrap 🪙)",
                                    color = Color(0xFF04101C),
                                    fontWeight = FontWeight.Black,
                                    fontSize = 13.sp
                                )
                            }
                        }

                        else -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(scene.accent.copy(alpha = 0.22f), Color(0xFF0B1426))
                                        )
                                    )
                                    .border(1.dp, scene.accent.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
                                    .padding(10.dp)
                            ) {
                                Text(scene.mechanic.icon, fontSize = 20.sp)
                                Text(
                                    text = scene.prompt,
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Spacer(Modifier.height(8.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("ПРОГРЕСС ВСКРЫТИЯ", color = Color(0xFFB0BEC5), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                Text("${(progress * 100).roundToInt()}%", color = scene.accent, fontSize = 11.sp, fontWeight = FontWeight.Black)
                            }
                            Spacer(Modifier.height(4.dp))
                            LinearProgressIndicator(
                                progress = { progress.coerceIn(0f, 1f) },
                                color = scene.accent,
                                trackColor = Color(0xFF18243E),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(5.dp))
                            )

                            Spacer(Modifier.height(10.dp))

                            RenderUniqueMechanicCanvas(
                                id = "${scene.id}_${targetLoot.id}",
                                mechanic = scene.mechanic,
                                accent = scene.accent,
                                secondary = scene.secondary,
                                complexity = 5,
                                speed = scene.speed,
                                heightDp = 172,
                                biome = biome,
                                onProgressDelta = { delta ->
                                    if (!isCompleted && !isCaughtByGuard) {
                                        progress = (progress + delta).coerceIn(0f, 1f)
                                        if (progress >= 1f) {
                                            isCompleted = true
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        }
                                    }
                                }
                            )

                            Spacer(Modifier.height(10.dp))

                            Button(
                                onClick = {
                                    AdMediationStub.showRewardedAd(context, "junkyard_skip_${scene.id}") {
                                        isCompleted = true
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF14274E)),
                                border = BorderStroke(1.dp, Color(0xFF00E5FF)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().height(40.dp)
                            ) {
                                Text(
                                    text = "📺 Взломать автоматически за рекламу",
                                    color = Color(0xFF00E5FF),
                                    fontWeight = FontWeight.Black,
                                    fontSize = 11.5.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
