package com.marchik60.galacticpawnshop

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.*
import kotlin.random.Random

/**
 * 24 футуристичные логические и инженерные головоломки — по одной на каждую из 24 игр в локации.
 */
enum class UniqueMechanicType(val badge: String, val icon: String) {
    M01_ORBIT_RING_LOCK("КВАНТОВЫЙ ШИФР-ДИСК", "🪐"),
    M02_PLASMA_SWEEP("ЭНЕРГО-ШИНА 3×3", "🔌"),
    M03_VECTOR_LASER_CUT("МАРШРУТ ЛАЗЕРА", "⚡"),
    M04_CAPACITOR_HOLD("БАЛАНС КАСКАДА", "🔋"),
    M05_CRYSTAL_SHATTER("МАТРИЦА ПАМЯТИ", "🧠"),
    M06_CONSTELLATION_LINK("КОД СОЗВЕЗДИЙ", "✨"),
    M07_THERMAL_QUENCH("ТЕРМО-РЕАКТОР", "🔥"),
    M08_GRAVITY_WELL_PULL("СБОРКА КОНТУРА", "🧲"),
    M09_SONIC_BUBBLE_POP("ГАРМОНИКА УЗЛОВ", "🫧"),
    M10_WAVE_PHASE_TUNE("ФАЗОВЫЙ РЕЗОНАНС", "〰️"),
    M11_GYRO_STABILIZER("ВЕКТОРНЫЙ БАЛАНС", "🧭"),
    M12_GRID_MATRIX_FLIP("ИНВЕРСИЯ СВЕТА 3×3", "🎛️"),
    M13_PENDULUM_TIMING("СИНХРО-ИМПУЛЬС", "⏱️"),
    M14_BEAM_REFLECTOR("ОПТИЧЕСКИЙ ЛАБИРИНТ", "🔦"),
    M15_MICRO_SOLDER_DOTS("МОСТ КОНТАКТОВ", "🔧"),
    M16_MAGNETIC_SLIDER("СВЯЗАННЫЕ КАТУШКИ", "🎚️"),
    M17_RADAR_PING_SWEEP("ТРИАНГУЛЯЦИЯ", "📡"),
    M18_PRESSURE_VALVE_TURN("КОДОВЫЕ ШЕСТЕРНИ", "⚙️"),
    M19_SHIELD_HEX_PATCH("ГЕКСА-СИНТЕЗ", "🛡️"),
    M20_FREQUENCY_CATCH("ДЕШИФРАТОР ПАКЕТОВ", "📶"),
    M21_CRYO_LASER_TRACE("КРИО-СХЕМА", "❄️"),
    M22_CORE_COOLANT_PUMP("ПЕРЕЛИВ РЕАКТОРА", "🧪"),
    M23_POLARITY_MATCH("ЛОГИКА ПОЛЯРНОСТИ", "⚛️"),
    M24_HARMONIC_CHORD("КВАНТОВЫЙ АККОРД", "🎵")
}

data class ArtifactMinigameSpec(
    val id: String,
    val locationId: LocationId,
    val slotIndex: Int,
    val title: String,
    val actionPrompt: String,
    val mechanic: UniqueMechanicType,
    val accentColor: Color,
    val secondaryColor: Color,
    val complexity: Int = 5
)

@Composable
fun GlassBevelPanel(
    accentColor: Color,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF070E20).copy(alpha = 0.97f)),
        border = BorderStroke(
            width = 1.6.dp,
            brush = Brush.verticalGradient(listOf(accentColor, Color.White.copy(alpha = 0.45f), accentColor.copy(alpha = 0.35f)))
        ),
        shape = RoundedCornerShape(22.dp),
        modifier = modifier.shadow(18.dp, RoundedCornerShape(22.dp))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(accentColor.copy(alpha = 0.14f), Color.Transparent)))
                .padding(16.dp),
            content = content
        )
    }
}

object MinigameRegistry {
    private const val COOLDOWN_TURNS = 5
    private val repairHistory = ArrayDeque<String>(COOLDOWN_TURNS + 1)
    private var lastSignature: String = ""
    private var lastSpec: ArtifactMinigameSpec? = null

    val specs: Map<String, ArtifactMinigameSpec> = buildMap {
        val mechanics = UniqueMechanicType.entries

        val spaceDefs = listOf(
            Triple("sp_mg_01", "Квантовый шифр-диск шлюза", "Совместите оба кодовых кольца с зелёным сектором"),
            Triple("sp_mg_02", "Энерго-шина 3×3", "Поворачивайте сегменты схемы, соединив вход (IN) и выход (OUT)"),
            Triple("sp_mg_03", "Векторный лазерный контур", "Проведите непрерывный луч по всем узлам разлома"),
            Triple("sp_mg_04", "Баланс плазменного каскада", "Удерживайте заряд в зелёном коридоре стабилизации"),
            Triple("sp_mg_05", "Квантовая матрица памяти", "Запомните вспыхнувшую комбинацию узлов и повторите её"),
            Triple("sp_mg_06", "Код навигационных созвездий", "Активируйте звёздные узлы строго по возрастанию номера"),
            Triple("sp_mg_07", "Термо-реактор закалки", "Нагрейте сплав до оранжевой зоны и вовремя сбросьте тепло"),
            Triple("sp_mg_08", "Гравитационная сборка ядра", "Распределите 4 энерго-модуля по правильным слотам ядра"),
            Triple("sp_mg_09", "Гармоника вакуумных узлов", "Зарядите все нестабильные капсулы до резонанса"),
            Triple("sp_mg_10", "Фазовый резонанс гипер-волны", "Настройте частоту и амплитуду под эталонную кривую"),
            Triple("sp_mg_11", "Векторный баланс гироскопа", "Удерживайте маркер в центре гравитационного кольца"),
            Triple("sp_mg_12", "Инверсия света 3×3", "Нажатие переключает клетку и соседей — зажгите все 9 ячеек!"),
            Triple("sp_mg_13", "Синхро-импульс маятника", "Поймайте 4 точных импульса в центральной зелёной зоне"),
            Triple("sp_mg_14", "Оптический лабиринт призм", "Поверните 4 зеркала так, чтобы луч дошёл до приёмника"),
            Triple("sp_mg_15", "Мост микро-контактов", "Соедините попарно одноцветные клеммы на плате"),
            Triple("sp_mg_16", "Связанные магнитные катушки", "Сбалансируйте 3 связанных регулятора в зелёной зоне"),
            Triple("sp_mg_17", "Триангуляция утечки", "Найдите скрытый источник сигнала по индикатору мощности"),
            Triple("sp_mg_18", "Кодовые шестерни клапана", "Выставьте 3 кодовые шестерни на зелёные метки"),
            Triple("sp_mg_19", "Гекса-синтез брони", "Активируйте всю сотовую матрицу щита без разрывов"),
            Triple("sp_mg_20", "Дешифратор пакетов маяка", "Перехватывайте только зелёные пакеты данных в кольце"),
            Triple("sp_mg_21", "Крио-схема охлаждения", "Замкните контур хладагента от генератора к ядру"),
            Triple("sp_mg_22", "Перелив реакторных камер", "Выровняйте давление в трёх сообщающихся колбах"),
            Triple("sp_mg_23", "Логика магнитной полярности", "Переключите полярность (+/-) всех катушек в нужный режим"),
            Triple("sp_mg_24", "Квантовый аккорд варп-ядра", "Повторите свето-звуковую последовательность кристаллов")
        )

        val seaDefs = listOf(
            Triple("sea_mg_01", "Юстировка лимба секстанта", "Совместите оба кольца секстанта со звездой горизонта"),
            Triple("sea_mg_02", "Трубопровод батискафа 3×3", "Поверните трубы от клапана IN до шлюза OUT"),
            Triple("sea_mg_03", "Коралловая спайка амфоры", "Проведите герметик через все контрольные точки трещины"),
            Triple("sea_mg_04", "Накачка батискафного давления", "Удерживайте стрелку манометра в зелёном секторе"),
            Triple("sea_mg_05", "Шифр древней скрижали", "Запомните порядок вспышки глифов и повторите его"),
            Triple("sea_mg_06", "Переборка штифтов замка", "Прожмите нумерованные пины сундука по порядку"),
            Triple("sea_mg_07", "Вулканическая закалка клинка", "Разогрейте металл до оранжевого пика и закалите"),
            Triple("sea_mg_08", "Сборка осколков Атлантиды", "Установите 4 кристалла в резонансные гнёзда"),
            Triple("sea_mg_09", "Ультразвук соляной корки", "Нейтрализуйте все соляные капсулы удержанием"),
            Triple("sea_mg_10", "Настройка частоты эхолота", "Совместите синусоиду сонара с эталонной волной"),
            Triple("sea_mg_11", "Стабилизация кардана компаса", "Удерживайте магнитную стрелку строго по центру"),
            Triple("sea_mg_12", "Рунная плита Посейдона 3×3", "Переключайте руны и соседей — зажгите всю плиту!"),
            Triple("sea_mg_13", "Ход морского хронометра", "Фиксируйте маятник в зелёной зоне 4 раза подряд"),
            Triple("sea_mg_14", "Фокусировка линзы маяка", "Выстройте все 4 призмы маяка в единый луч"),
            Triple("sea_mg_15", "Герметизация био-контура", "Соедините одноцветные капилляры глубин"),
            Triple("sea_mg_16", "Балансировка балластных цистерн", "Выставьте 3 связанных клапана в зелёный диапазон"),
            Triple("sea_mg_17", "Гидроакустический поиск", "Найдите затонувший резонатор по силе эхо-сигнала"),
            Triple("sea_mg_18", "Кодовый штурвал гермолюка", "Выставьте 3 диска люка на зелёные риски"),
            Triple("sea_mg_19", "Перламутровая сетка", "Заполните все ячейки перламутрового щита"),
            Triple("sea_mg_20", "Перехват импульсов бездны", "Ловите только зелёные импульсы в приёмнике"),
            Triple("sea_mg_21", "Гравировка астролябии", "Замкните дугу координатной сетки по точкам"),
            Triple("sea_mg_22", "Откачка балластных отсеков", "Выровняйте уровень воды в 3 отсеках"),
            Triple("sea_mg_23", "Размагничивание якоря", "Согласуйте полюса всех катушек дегауссера"),
            Triple("sea_mg_24", "Песнь жемчужного резонатора", "Повторите комбинацию сияния жемчужин")
        )

        val winterDefs = listOf(
            Triple("win_mg_01", "Выставление курантов на 23:55", "Совместите часовое и минутное кольца с золотой меткой"),
            Triple("win_mg_02", "Теплотрасса резиденции 3×3", "Поверните трубы обогрева от котла IN до выхода OUT"),
            Triple("win_mg_03", "Хрустальная спайка купола", "Проведите тёплый шов через все узлы трещины"),
            Triple("win_mg_04", "Накачка теплового генератора", "Удерживайте температуру в зелёном секторе"),
            Triple("win_mg_05", "Мелодия шкатулки (Память)", "Запомните вспыхнувшие ноты и повторите комбинацию"),
            Triple("win_mg_06", "Взвод шестерёнок Щелкунчика", "Нажимайте на шестерни строго по номерам 1→5"),
            Triple("win_mg_07", "Закалка полозьев саней", "Прогрейте сталь до оранжевой шкалы и закалите"),
            Triple("win_mg_08", "Сборка ледяной звезды", "Поместите 4 хрустальных луча в гнездо медальона"),
            Triple("win_mg_09", "Растворение крио-смолы", "Растопите все ледяные капсулы удержанием"),
            Triple("win_mg_10", "Волна Северного сияния", "Совместите спектр сияния с эталонной кривой"),
            Triple("win_mg_11", "Баланс полярного маятника", "Удерживайте индикатор в центре зелёного круга"),
            Triple("win_mg_12", "Гирлянда Полярной звезды 3×3", "Нажатие меняет лампу и соседей — зажгите все 9!"),
            Triple("win_mg_13", "Бой башенных курантов", "Поймайте 4 удара маятника точно по центру"),
            Triple("win_mg_14", "Призма снежного калейдоскопа", "Поверните 4 зеркала в единую световую линию"),
            Triple("win_mg_15", "Спайка гирлянды Санты", "Соедините одноцветные провода гирлянды"),
            Triple("win_mg_16", "Регулятор давления самовара", "Выставьте 3 связанных клапана в зелёную зону"),
            Triple("win_mg_17", "Поиск полярного маяка", "Найдите источник сигнала в метели по индикатору"),
            Triple("win_mg_18", "Кодовый замок сундука подарков", "Совместите 3 кодовых диска с зелёной чертой"),
            Triple("win_mg_19", "Кристальная решётка витража", "Активируйте все соты ледяного узора"),
            Triple("win_mg_20", "Ловля звёздных искр", "Ловите только зелёные искры в кольце"),
            Triple("win_mg_21", "Морозный узор на стекле", "Соедините контрольные точки узора по дуге"),
            Triple("win_mg_22", "Баланс горелок дирижабля", "Выровняйте давление в 3 баллонах"),
            Triple("win_mg_23", "Полярность магнитов саней", "Переключите полюса катушек в нужный режим"),
            Triple("win_mg_24", "Перезвон хрустальных колокольцев", "Повторите комбинацию звона колокольцев")
        )

        val spacePalette = listOf(0xFF00E5FF to 0xFF76FF03, 0xFFD500F9 to 0xFF00E5FF, 0xFFFF9100 to 0xFFFFD54F, 0xFF1DE9B6 to 0xFF40C4FF)
        val seaPalette = listOf(0xFF18FFFF to 0xFF69F0AE, 0xFF00B0FF to 0xFFFFD54F, 0xFF64FFDA to 0xFFE040FB, 0xFFFFAB40 to 0xFF00E5FF)
        val winterPalette = listOf(0xFF80D8FF to 0xFFFFD54F, 0xFF40C4FF to 0xFF69F0AE, 0xFFE0F7FA to 0xFFFF80AB, 0xFFFFD740 to 0xFF00E5FF)

        spaceDefs.forEachIndexed { idx, (id, title, prompt) ->
            val (c1, c2) = spacePalette[idx % spacePalette.size]
            put(id, ArtifactMinigameSpec(id, LocationId.SPACE, idx, title, prompt, mechanics[idx], Color(c1), Color(c2), 4 + (idx % 4)))
        }
        seaDefs.forEachIndexed { idx, (id, title, prompt) ->
            val (c1, c2) = seaPalette[idx % seaPalette.size]
            put(id, ArtifactMinigameSpec(id, LocationId.SEA, idx, title, prompt, mechanics[idx], Color(c1), Color(c2), 4 + (idx % 4)))
        }
        winterDefs.forEachIndexed { idx, (id, title, prompt) ->
            val (c1, c2) = winterPalette[idx % winterPalette.size]
            put(id, ArtifactMinigameSpec(id, LocationId.WINTER, idx, title, prompt, mechanics[idx], Color(c1), Color(c2), 4 + (idx % 4)))
        }
    }

    fun forArtifact(
        artifact: ArtifactSpec,
        activeDamage: DamageType = artifact.primaryDamage,
        prefs: GamePrefsStorage? = null
    ): ArtifactMinigameSpec {
        val sig = "${artifact.id}_${activeDamage.name}"
        if (sig == lastSignature && lastSpec != null) return lastSpec!!

        val recent = buildList {
            if (prefs != null) addAll(prefs.recentMinigameIds)
            addAll(repairHistory)
        }.takeLast(COOLDOWN_TURNS)

        val locGames = specs.values.filter { it.locationId == artifact.locationId }
            .ifEmpty { specs.values.toList() }

        val exact = artifact.minigameId.takeIf { it.isNotBlank() }?.let { specs[it] }
            ?.takeIf { it.locationId == artifact.locationId }

        val available = locGames.filter { it.id !in recent }
        val chosen = when {
            exact != null && exact.id !in recent -> exact
            available.isNotEmpty() -> available.random()
            else -> locGames.filterNot { it.id == recent.lastOrNull() }.randomOrNull() ?: locGames.random()
        }

        if (repairHistory.size >= COOLDOWN_TURNS) repairHistory.removeFirst()
        repairHistory.addLast(chosen.id)
        lastSignature = sig
        lastSpec = chosen
        return chosen
    }

    fun forToolCalibration(tool: ToolSpec): ArtifactMinigameSpec {
        val toolMechanics = listOf(
            UniqueMechanicType.M02_PLASMA_SWEEP,
            UniqueMechanicType.M05_CRYSTAL_SHATTER,
            UniqueMechanicType.M12_GRID_MATRIX_FLIP,
            UniqueMechanicType.M14_BEAM_REFLECTOR,
            UniqueMechanicType.M18_PRESSURE_VALVE_TURN
        )
        val mech = toolMechanics[abs(tool.id.hashCode()) % toolMechanics.size]
        return ArtifactMinigameSpec(
            id = "tool_cal_${tool.id}_${System.currentTimeMillis() / 10000}",
            locationId = tool.locationId,
            slotIndex = 0,
            title = "Калибровка: ${tool.name}",
            actionPrompt = "Восстановите контур инструмента за 01:00 — при провале он сломается окончательно!",
            mechanic = mech,
            accentColor = Color(0xFFFFB300),
            secondaryColor = Color(0xFF00E5FF),
            complexity = 4 + tool.level
        )
    }

    fun recordPlayed(specId: String, prefs: GamePrefsStorage?) {
        if (repairHistory.lastOrNull() != specId) {
            if (repairHistory.size >= COOLDOWN_TURNS) repairHistory.removeFirst()
            repairHistory.addLast(specId)
        }
        prefs?.let { storage ->
            val updated = (storage.recentMinigameIds.filterNot { it == specId } + specId).takeLast(COOLDOWN_TURNS)
            storage.recentMinigameIds = updated
        }
    }
}

/**
 * Сцена мини-игры со встроенным жёстким таймером 01:00 (60 секунд) и кнопкой пропуска за рекламу.
 */
@Composable
fun ArtifactMinigameStage(
    spec: ArtifactMinigameSpec,
    speedMultiplier: Float,
    modifier: Modifier = Modifier,
    timeLimitSec: Int = 60,
    onTimeExpired: () -> Unit = {},
    onSkipWithAd: (() -> Unit)? = null,
    onProgressDelta: (Float) -> Unit
) {
    val speed = speedMultiplier.coerceIn(0.6f, 3.0f)
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    var secondsLeft by remember(spec.id) { mutableIntStateOf(timeLimitSec) }
    var expiredFired by remember(spec.id) { mutableStateOf(false) }

    val biome = when (spec.locationId) {
        LocationId.SPACE -> ArenaBiome.SPACE
        LocationId.SEA -> ArenaBiome.SEA
        LocationId.WINTER -> ArenaBiome.WINTER
        else -> ArenaBiome.SPACE
    }

    LaunchedEffect(spec.id) {
        runCatching {
            MinigameRegistry.recordPlayed(spec.id, GamePrefsStorage(context))
        }
    }

    LaunchedEffect(spec.id) {
        while (secondsLeft > 0 && !expiredFired) {
            delay(1000L)
            secondsLeft -= 1
            if (secondsLeft in 1..10) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            if (secondsLeft <= 0 && !expiredFired) {
                expiredFired = true
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onTimeExpired()
            }
        }
    }

    val timerColor by animateColorAsState(
        targetValue = when {
            secondsLeft <= 10 -> Color(0xFFFF5252)
            secondsLeft <= 25 -> Color(0xFFFFB300)
            else -> Color(0xFF69F0AE)
        },
        label = "mg_timer"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxWidth()
            .shadow(16.dp, RoundedCornerShape(20.dp))
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0C162E).copy(alpha = 0.97f), Color(0xFF050A16).copy(alpha = 0.99f))
                )
            )
            .border(
                width = 1.6.dp,
                brush = Brush.horizontalGradient(
                    listOf(spec.accentColor, Color.White.copy(alpha = 0.5f), spec.accentColor)
                ),
                shape = RoundedCornerShape(20.dp)
            )
            .padding(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = spec.title.uppercase(),
                    color = Color.White,
                    fontWeight = FontWeight.Black,
                    fontSize = 12.5.sp,
                    letterSpacing = 0.4.sp
                )
                Text(
                    text = spec.mechanic.badge,
                    color = spec.accentColor,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.5.sp
                )
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(timerColor.copy(alpha = 0.2f))
                    .border(1.4.dp, timerColor, RoundedCornerShape(10.dp))
                    .padding(horizontal = 9.dp, vertical = 5.dp)
            ) {
                Text(
                    text = "⏱ %02d:%02d".format(secondsLeft / 60, secondsLeft % 60),
                    color = timerColor,
                    fontWeight = FontWeight.Black,
                    fontSize = 13.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(7.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(spec.accentColor.copy(alpha = 0.22f), Color(0xFF0A1224))
                    )
                )
                .border(1.dp, spec.accentColor.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Text(text = spec.mechanic.icon, fontSize = 16.sp)
            Text(
                text = spec.actionPrompt,
                color = Color.White,
                fontSize = 12.sp,
                lineHeight = 15.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        RenderUniqueMechanicCanvas(
            id = spec.id,
            mechanic = spec.mechanic,
            accent = spec.accentColor,
            secondary = spec.secondaryColor,
            complexity = spec.complexity,
            speed = speed,
            biome = biome,
            onProgressDelta = { delta ->
                if (!expiredFired) onProgressDelta(delta)
            }
        )

        if (onSkipWithAd != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = {
                    if (!expiredFired) {
                        expiredFired = true
                        AdMediationStub.showRewardedAd(context, "skip_minigame_${spec.id}") {
                            onSkipWithAd()
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF15284C)),
                border = BorderStroke(1.dp, Color(0xFF00E5FF)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(38.dp)
            ) {
                Text(
                    text = "📺 Пропустить мини-игру за рекламу (Авто-успех)",
                    color = Color(0xFF00E5FF),
                    fontWeight = FontWeight.Black,
                    fontSize = 11.5.sp
                )
            }
        }
    }
}

/**
 * Рендерер футуристичных логических головоломок для верстака, ремонта инструментов и свалки.
 */
@Composable
fun RenderUniqueMechanicCanvas(
    id: String,
    mechanic: UniqueMechanicType,
    accent: Color,
    secondary: Color,
    complexity: Int,
    speed: Float,
    heightDp: Int = 166,
    biome: ArenaBiome = ArenaBiome.SPACE,
    onProgressDelta: (Float) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val deltaCb by rememberUpdatedState(onProgressDelta)
    val frameMod = Modifier
        .fillMaxWidth()
        .height(heightDp.dp)
        .clip(RoundedCornerShape(16.dp))
        .background(Color(0xFF060B18))
        .border(
            width = 1.4.dp,
            brush = Brush.verticalGradient(listOf(accent, accent.copy(alpha = 0.35f), accent)),
            shape = RoundedCornerShape(16.dp)
        )

    Box(modifier = frameMod) {
        BiomeAnimatedBackdrop(biome = biome, accent = accent)
        val canvasMod = Modifier.fillMaxSize()

        when (mechanic) {
            // 1. Энерго-шина 3x3 (поворот сегментов цепи от IN слева к OUT справа)
            UniqueMechanicType.M02_PLASMA_SWEEP,
            UniqueMechanicType.M14_BEAM_REFLECTOR,
            UniqueMechanicType.M21_CRYO_LASER_TRACE -> {
                // Готовый путь через средний ряд с изгибами: (0,1)->(0,0)->(1,0)->(1,1)->(1,2)->(2,2)->(2,1)
                // Типы плиток: 0 = прямая (гориз/верт), 1 = уголок (90 град)
                val tileTypes = remember(id) { listOf(1, 0, 1, 1, 1, 0, 1, 1, 1) }
                val targetRots = remember(id) { listOf(1, 0, 2, 0, 2, 1, 0, 3, 1) }
                val rots = remember(id) {
                    val rnd = Random(id.hashCode())
                    mutableStateListOf<Int>().apply {
                        for (i in 0..8) {
                            var r = rnd.nextInt(4)
                            if (r == targetRots[i]) r = (r + 1) % 4
                            add(r)
                        }
                    }
                }
                val solvedCount = (0..8).count { i ->
                    if (tileTypes[i] == 0) (rots[i] % 2) == (targetRots[i] % 2)
                    else rots[i] == targetRots[i]
                }

                Canvas(canvasMod.pointerInput(id, speed) {
                    detectTapGestures { tap ->
                        val col = ((tap.x / size.width.coerceAtLeast(1)) * 3).toInt().coerceIn(0, 2)
                        val row = ((tap.y / size.height.coerceAtLeast(1)) * 3).toInt().coerceIn(0, 2)
                        val idx = row * 3 + col
                        rots[idx] = (rots[idx] + 1) % 4
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        val nowSolved = (0..8).count { i ->
                            if (tileTypes[i] == 0) (rots[i] % 2) == (targetRots[i] % 2)
                            else rots[i] == targetRots[i]
                        }
                        if (nowSolved == 9) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            deltaCb(1.0f)
                        } else {
                            deltaCb(0.06f * speed)
                        }
                    }
                }) {
                    val cw = size.width / 3f
                    val ch = size.height / 3f
                    for (idx in 0..8) {
                        val r = idx / 3
                        val c = idx % 3
                        val cx = c * cw + cw / 2f
                        val cy = r * ch + ch / 2f
                        val isOk = if (tileTypes[idx] == 0) (rots[idx] % 2) == (targetRots[idx] % 2) else rots[idx] == targetRots[idx]
                        drawRect(
                            color = (if (isOk) Color(0xFF69F0AE) else accent).copy(alpha = 0.14f),
                            topLeft = Offset(c * cw + 4.dp.toPx(), r * ch + 4.dp.toPx()),
                            size = Size(cw - 8.dp.toPx(), ch - 8.dp.toPx())
                        )
                        rotate(rots[idx] * 90f, pivot = Offset(cx, cy)) {
                            val wireCol = if (isOk) Color(0xFF69F0AE) else secondary
                            if (tileTypes[idx] == 0) {
                                drawLine(wireCol, Offset(cx - cw * 0.42f, cy), Offset(cx + cw * 0.42f, cy), 6.dp.toPx(), cap = StrokeCap.Round)
                            } else {
                                drawLine(wireCol, Offset(cx, cy - ch * 0.42f), Offset(cx, cy), 6.dp.toPx(), cap = StrokeCap.Round)
                                drawLine(wireCol, Offset(cx, cy), Offset(cx + cw * 0.42f, cy), 6.dp.toPx(), cap = StrokeCap.Round)
                            }
                            drawCircle(Color.White, 4.dp.toPx(), Offset(cx, cy))
                        }
                    }
                }
            }

            // 2. Логическая матрица «Инверсия света 3x3» (нажатие инвертирует клетку и ортогональных соседей)
            UniqueMechanicType.M12_GRID_MATRIX_FLIP,
            UniqueMechanicType.M19_SHIELD_HEX_PATCH -> {
                val grid = remember(id) {
                    mutableStateListOf(
                        true, false, true,
                        false, false, false,
                        true, false, true
                    )
                }
                Canvas(canvasMod.pointerInput(id, speed) {
                    detectTapGestures { tap ->
                        val col = ((tap.x / size.width.coerceAtLeast(1)) * 3).toInt().coerceIn(0, 2)
                        val row = ((tap.y / size.height.coerceAtLeast(1)) * 3).toInt().coerceIn(0, 2)
                        val targets = listOf(row to col, (row - 1) to col, (row + 1) to col, row to (col - 1), row to (col + 1))
                        targets.forEach { (r, c) ->
                            if (r in 0..2 && c in 0..2) {
                                val i = r * 3 + c
                                grid[i] = !grid[i]
                            }
                        }
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        val lit = grid.count { it }
                        if (lit == 9) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            deltaCb(1.0f)
                        } else {
                            deltaCb(0.08f * speed)
                        }
                    }
                }) {
                    val cw = size.width / 3f
                    val ch = size.height / 3f
                    grid.forEachIndexed { idx, on ->
                        val r = idx / 3
                        val c = idx % 3
                        val pad = 5.dp.toPx()
                        drawRoundRect(
                            color = if (on) Color(0xFF69F0AE).copy(alpha = 0.55f) else Color(0xFF13203B).copy(alpha = 0.9f),
                            topLeft = Offset(c * cw + pad, r * ch + pad),
                            size = Size(cw - pad * 2, ch - pad * 2),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(10.dp.toPx())
                        )
                        drawCircle(
                            color = if (on) Color.White else accent.copy(alpha = 0.4f),
                            radius = if (on) 9.dp.toPx() else 5.dp.toPx(),
                            center = Offset(c * cw + cw / 2f, r * ch + ch / 2f)
                        )
                    }
                }
            }

            // 3. Шифр-матрица памяти (повтор вспыхнувшей последовательности из 4 узлов)
            UniqueMechanicType.M05_CRYSTAL_SHATTER,
            UniqueMechanicType.M24_HARMONIC_CHORD -> {
                val sequence = remember(id) {
                    val rnd = Random(id.hashCode())
                    List(4) { rnd.nextInt(6) }
                }
                var showingIdx by remember(id) { mutableIntStateOf(0) }
                var isShowing by remember(id) { mutableStateOf(true) }
                var inputStep by remember(id) { mutableIntStateOf(0) }
                var errorFlash by remember(id) { mutableStateOf(false) }

                LaunchedEffect(id, isShowing) {
                    if (isShowing) {
                        for (i in sequence.indices) {
                            showingIdx = sequence[i]
                            delay(420L)
                            showingIdx = -1
                            delay(140L)
                        }
                        isShowing = false
                    }
                }

                LaunchedEffect(errorFlash) {
                    if (errorFlash) {
                        delay(350L)
                        errorFlash = false
                        isShowing = true
                    }
                }

                Canvas(canvasMod.pointerInput(id, isShowing, speed) {
                    detectTapGestures { tap ->
                        if (isShowing || errorFlash) return@detectTapGestures
                        val col = ((tap.x / size.width.coerceAtLeast(1)) * 3).toInt().coerceIn(0, 2)
                        val row = ((tap.y / size.height.coerceAtLeast(1)) * 2).toInt().coerceIn(0, 1)
                        val tapped = row * 3 + col
                        if (tapped == sequence[inputStep]) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            inputStep += 1
                            deltaCb(0.26f * speed)
                            if (inputStep >= sequence.size) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                deltaCb(1.0f)
                            }
                        } else {
                            inputStep = 0
                            errorFlash = true
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                    }
                }) {
                    val cw = size.width / 3f
                    val ch = size.height / 2f
                    for (i in 0..5) {
                        val r = i / 3
                        val c = i % 3
                        val isLit = (isShowing && showingIdx == i) || (!isShowing && inputStep > 0 && sequence[inputStep - 1] == i)
                        val col = when {
                            errorFlash -> Color(0xFFFF5252)
                            isLit -> Color(0xFF69F0AE)
                            else -> accent.copy(alpha = 0.25f)
                        }
                        drawRoundRect(
                            color = col,
                            topLeft = Offset(c * cw + 8.dp.toPx(), r * ch + 8.dp.toPx()),
                            size = Size(cw - 16.dp.toPx(), ch - 16.dp.toPx()),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(12.dp.toPx())
                        )
                    }
                }
            }

            // 4. Квантовый шифр-диск (2 концентрических кольца: внутреннее и внешнее)
            UniqueMechanicType.M01_ORBIT_RING_LOCK,
            UniqueMechanicType.M18_PRESSURE_VALVE_TURN -> {
                val targetOuter = remember(id) { (Random(id.hashCode()).nextFloat() * 260f) + 50f }
                val targetInner = remember(id) { (Random(id.hashCode() + 99).nextFloat() * 260f) + 50f }
                var outerAngle by remember(id) { mutableFloatStateOf((targetOuter + 140f) % 360f) }
                var innerAngle by remember(id) { mutableFloatStateOf((targetInner + 190f) % 360f) }

                val outerOk = abs(((outerAngle - targetOuter + 540f) % 360f) - 180f) < 18f
                val innerOk = abs(((innerAngle - targetInner + 540f) % 360f) - 180f) < 20f

                Canvas(canvasMod.pointerInput(id, speed) {
                    detectDragGestures { ch, _ ->
                        ch.consume()
                        val dx = ch.position.x - size.width / 2f
                        val dy = ch.position.y - size.height / 2f
                        val dist = hypot(dx, dy)
                        val deg = ((atan2(dy, dx) * 180.0 / PI).toFloat() + 360f) % 360f
                        if (dist > size.minDimension * 0.25f) outerAngle = deg else innerAngle = deg

                        val oOk = abs(((outerAngle - targetOuter + 540f) % 360f) - 180f) < 18f
                        val iOk = abs(((innerAngle - targetInner + 540f) % 360f) - 180f) < 20f
                        if (oOk && iOk) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            deltaCb(0.14f * speed)
                        } else if (oOk || iOk) {
                            deltaCb(0.03f * speed)
                        }
                    }
                }) {
                    val rOut = size.minDimension * 0.40f
                    val rIn = size.minDimension * 0.22f
                    drawCircle(accent.copy(alpha = 0.25f), rOut, style = Stroke(10.dp.toPx()))
                    drawCircle(secondary.copy(alpha = 0.25f), rIn, style = Stroke(9.dp.toPx()))

                    val tOutRad = Math.toRadians(targetOuter.toDouble())
                    drawCircle(Color(0xFF69F0AE), 11.dp.toPx(), Offset(center.x + cos(tOutRad).toFloat() * rOut, center.y + sin(tOutRad).toFloat() * rOut))
                    val tInRad = Math.toRadians(targetInner.toDouble())
                    drawCircle(Color(0xFF69F0AE), 9.dp.toPx(), Offset(center.x + cos(tInRad).toFloat() * rIn, center.y + sin(tInRad).toFloat() * rIn))

                    val cOutRad = Math.toRadians(outerAngle.toDouble())
                    drawCircle(if (outerOk) Color(0xFF69F0AE) else accent, 10.dp.toPx(), Offset(center.x + cos(cOutRad).toFloat() * rOut, center.y + sin(cOutRad).toFloat() * rOut))
                    val cInRad = Math.toRadians(innerAngle.toDouble())
                    drawCircle(if (innerOk) Color(0xFF69F0AE) else secondary, 9.dp.toPx(), Offset(center.x + cos(cInRad).toFloat() * rIn, center.y + sin(cInRad).toFloat() * rIn))
                }
            }

            // 5. Связанные катушки / перелив реактора (3 связанных канала: сдвиг одного меняет соседний)
            UniqueMechanicType.M16_MAGNETIC_SLIDER,
            UniqueMechanicType.M22_CORE_COOLANT_PUMP -> {
                val bars = remember(id) { mutableStateListOf(0.22f, 0.78f, 0.30f) }
                val allAligned = bars.all { abs(it - 0.5f) < 0.12f }

                Canvas(canvasMod.pointerInput(id, speed) {
                    detectTapGestures { tap ->
                        val idx = ((tap.x / size.width.coerceAtLeast(1)) * 3).toInt().coerceIn(0, 2)
                        bars[idx] = ((bars[idx] + 0.22f) % 1.0f).coerceIn(0.1f, 0.9f)
                        val neighbor = (idx + 1) % 3
                        bars[neighbor] = ((bars[neighbor] + 0.11f) % 1.0f).coerceIn(0.1f, 0.9f)
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        if (bars.all { abs(it - 0.5f) < 0.14f }) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            deltaCb(0.45f * speed)
                        } else {
                            deltaCb(0.06f * speed)
                        }
                    }
                }) {
                    val colW = size.width / 3f
                    drawRect(
                        color = Color(0xFF69F0AE).copy(alpha = 0.22f),
                        topLeft = Offset(0f, size.height * 0.36f),
                        size = Size(size.width, size.height * 0.28f)
                    )
                    bars.forEachIndexed { idx, v ->
                        val ok = abs(v - 0.5f) < 0.14f
                        val bx = idx * colW + colW * 0.28f
                        val bw = colW * 0.44f
                        val fillH = (size.height - 24.dp.toPx()) * v
                        drawRoundRect(
                            color = if (ok || allAligned) Color(0xFF69F0AE) else accent,
                            topLeft = Offset(bx, size.height - 12.dp.toPx() - fillH),
                            size = Size(bw, fillH),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(8.dp.toPx())
                        )
                    }
                }
            }

            // 6. Соединение парных одноцветных клемм (Мост контактов)
            UniqueMechanicType.M15_MICRO_SOLDER_DOTS,
            UniqueMechanicType.M08_GRAVITY_WELL_PULL -> {
                val colors = listOf(Color(0xFF00E5FF), Color(0xFFFFD54F), Color(0xFFE040FB))
                val rightMap = remember(id) { listOf(2, 0, 1) }
                var pickedLeft by remember(id) { mutableStateOf<Int?>(null) }
                val connected = remember(id) { mutableStateListOf<Int>() }

                Canvas(canvasMod.pointerInput(id, speed) {
                    detectTapGestures { tap ->
                        val row = ((tap.y / size.height.coerceAtLeast(1)) * 3).toInt().coerceIn(0, 2)
                        if (tap.x < size.width * 0.42f) {
                            if (row !in connected) {
                                pickedLeft = row
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        } else if (tap.x > size.width * 0.58f && pickedLeft != null) {
                            val colorIdx = rightMap[row]
                            if (pickedLeft == colorIdx && colorIdx !in connected) {
                                connected.add(colorIdx)
                                pickedLeft = null
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                deltaCb(0.36f * speed)
                                if (connected.size == 3) connected.clear()
                            } else {
                                pickedLeft = null
                            }
                        }
                    }
                }) {
                    val stepY = size.height / 3f
                    connected.forEach { cIdx ->
                        val rRow = rightMap.indexOf(cIdx)
                        drawLine(
                            color = colors[cIdx],
                            start = Offset(size.width * 0.18f, stepY * cIdx + stepY / 2f),
                            end = Offset(size.width * 0.82f, stepY * rRow + stepY / 2f),
                            strokeWidth = 7.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                    for (i in 0..2) {
                        val lCenter = Offset(size.width * 0.18f, stepY * i + stepY / 2f)
                        drawCircle(colors[i], if (pickedLeft == i) 18.dp.toPx() else 14.dp.toPx(), lCenter)
                        if (pickedLeft == i) drawCircle(Color.White, 21.dp.toPx(), lCenter, style = Stroke(2.dp.toPx()))

                        val rColorIdx = rightMap[i]
                        val rCenter = Offset(size.width * 0.82f, stepY * i + stepY / 2f)
                        drawCircle(colors[rColorIdx], 14.dp.toPx(), rCenter)
                    }
                }
            }

            // 7. Векторный маршрут по контрольным узлам
            UniqueMechanicType.M03_VECTOR_LASER_CUT -> {
                val pts = remember(id) {
                    val r = Random(id.hashCode())
                    (0..4).map { i -> Offset(0.14f + i * 0.18f, 0.5f + sin(i * 1.4 + r.nextDouble()).toFloat() * 0.28f) }
                }
                var step by remember(id) { mutableIntStateOf(0) }
                Canvas(canvasMod.pointerInput(id, speed) {
                    detectDragGestures { ch, _ ->
                        ch.consume()
                        val nx = ch.position.x / size.width.coerceAtLeast(1)
                        val ny = ch.position.y / size.height.coerceAtLeast(1)
                        if (hypot(pts[step].x - nx, pts[step].y - ny) < 0.15f) {
                            step = (step + 1) % pts.size
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            deltaCb(0.22f * speed)
                        }
                    }
                }) {
                    for (i in 0 until pts.size - 1) {
                        drawLine(
                            if (i < step) accent else Color(0xFF37474F),
                            Offset(pts[i].x * size.width, pts[i].y * size.height),
                            Offset(pts[i + 1].x * size.width, pts[i + 1].y * size.height),
                            if (i < step) 7.dp.toPx() else 3.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                    pts.forEachIndexed { idx, p ->
                        val c = Offset(p.x * size.width, p.y * size.height)
                        drawCircle(if (idx == step) secondary else accent, if (idx == step) 13.dp.toPx() else 6.dp.toPx(), c)
                    }
                }
            }

            // 8. Накачка конденсатора / удержание в зелёном коридоре
            UniqueMechanicType.M04_CAPACITOR_HOLD,
            UniqueMechanicType.M09_SONIC_BUBBLE_POP -> {
                var hold by remember(id) { mutableStateOf(false) }
                var charge by remember(id) { mutableFloatStateOf(0.2f) }
                val inGreen = charge in 0.55f..0.85f
                LaunchedEffect(id, hold, speed) {
                    while (true) {
                        delay(30L)
                        charge = if (hold) (charge + 0.026f).coerceAtMost(1f) else (charge - 0.022f).coerceAtLeast(0f)
                        if (charge in 0.55f..0.85f) deltaCb(0.042f * speed)
                    }
                }
                Box(canvasMod.pointerInput(id) {
                    detectTapGestures(onPress = { hold = true; tryAwaitRelease(); hold = false })
                }.padding(16.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Canvas(Modifier.fillMaxWidth().height(32.dp).clip(RoundedCornerShape(10.dp))) {
                            drawRect(Color(0xFF16223A))
                            drawRect(Color(0xFF00E676).copy(alpha = 0.35f), Offset(size.width * 0.55f, 0f), Size(size.width * 0.30f, size.height))
                            drawRect(if (inGreen) Color(0xFF00E676) else accent, Offset.Zero, Size(size.width * charge, size.height))
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(if (inGreen) "⚡ УДЕРЖИВАЙТЕ В ЗЕЛЁНОМ ОКНЕ!" else "ЗАЖМИТЕ И УДЕРЖИВАЙТЕ ПАЛЕЦ", color = Color.White, fontWeight = FontWeight.Black, fontSize = 11.5.sp)
                    }
                }
            }

            // 9. Код созвездий по порядку
            UniqueMechanicType.M06_CONSTELLATION_LINK -> {
                val stars = remember(id) {
                    (0 until 5).map { i ->
                        val a = (2.0 * PI * i / 5.0) - PI / 2.0
                        Offset(0.5f + cos(a).toFloat() * 0.34f, 0.5f + sin(a).toFloat() * 0.32f)
                    }
                }
                var cur by remember(id) { mutableIntStateOf(0) }
                Canvas(canvasMod.pointerInput(id, speed) {
                    detectTapGestures { tap ->
                        val nx = tap.x / size.width.coerceAtLeast(1)
                        val ny = tap.y / size.height.coerceAtLeast(1)
                        if (hypot(stars[cur].x - nx, stars[cur].y - ny) < 0.18f) {
                            cur = (cur + 1) % stars.size
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            deltaCb(0.22f * speed)
                        }
                    }
                }) {
                    stars.forEachIndexed { i, p ->
                        val c = Offset(p.x * size.width, p.y * size.height)
                        drawCircle(if (i == cur) secondary else if (i < cur) accent else Color(0xFF263238), if (i == cur) 17.dp.toPx() else 10.dp.toPx(), c)
                        if (i == cur) drawCircle(Color.White, 22.dp.toPx(), c, style = Stroke(2.dp.toPx()))
                    }
                }
            }

            // 10. Термо-закалка (нагреть и отпустить в пике)
            UniqueMechanicType.M07_THERMAL_QUENCH -> {
                var heat by remember(id) { mutableFloatStateOf(0.15f) }
                var hold by remember(id) { mutableStateOf(false) }
                var armed by remember(id) { mutableStateOf(false) }
                LaunchedEffect(id, hold, speed) {
                    while (true) {
                        delay(28L)
                        if (hold) {
                            heat = (heat + 0.026f).coerceAtMost(1f)
                            if (heat >= 0.72f) armed = true
                        } else {
                            if (armed) {
                                armed = false
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                deltaCb(0.38f * speed)
                            }
                            heat = (heat - 0.038f).coerceAtLeast(0.1f)
                        }
                    }
                }
                Box(canvasMod.pointerInput(id) {
                    detectTapGestures(onPress = { hold = true; tryAwaitRelease(); hold = false })
                }.padding(16.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Canvas(Modifier.fillMaxWidth().height(32.dp).clip(RoundedCornerShape(10.dp))) {
                            drawRect(Color(0xFF16223A))
                            drawRect(Color(0xFFFF6D00).copy(alpha = 0.35f), Offset(size.width * 0.72f, 0f), Size(size.width * 0.28f, size.height))
                            drawRect(Brush.horizontalGradient(listOf(Color(0xFF40C4FF), Color(0xFFFF9100), Color(0xFFFFEA00))), Offset.Zero, Size(size.width * heat, size.height))
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(if (armed) "❄️ ОТПУСТИТЕ ДЛЯ ЗАКАЛКИ!" else "НАГРЕЙТЕ ДО ОРАНЖЕВОГО И ОТПУСТИТЕ", color = if (armed) Color(0xFFFFEA00) else Color.White, fontWeight = FontWeight.Black, fontSize = 11.5.sp)
                    }
                }
            }

            // 11. Фазовый резонанс волны
            UniqueMechanicType.M10_WAVE_PHASE_TUNE -> {
                var phase by remember(id) { mutableFloatStateOf(0.18f) }
                val matched = abs(phase - 0.65f) < 0.09f
                Canvas(canvasMod.pointerInput(id, speed) {
                    detectDragGestures { ch, _ ->
                        ch.consume()
                        phase = (ch.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        if (abs(phase - 0.65f) < 0.09f) deltaCb(0.065f * speed)
                    }
                }) {
                    val p1 = Path(); val p2 = Path()
                    for (i in 0..60) {
                        val x = size.width * (i / 60f)
                        val y1 = center.y + sin(i * 0.25f) * size.height * 0.28f
                        val y2 = center.y + sin(i * (0.12f + phase * 0.20f)) * size.height * 0.28f
                        if (i == 0) { p1.moveTo(x, y1); p2.moveTo(x, y2) } else { p1.lineTo(x, y1); p2.lineTo(x, y2) }
                    }
                    drawPath(p1, Color(0xFF69F0AE).copy(alpha = 0.45f), style = Stroke(8.dp.toPx(), cap = StrokeCap.Round))
                    drawPath(p2, if (matched) Color(0xFF69F0AE) else accent, style = Stroke(4.dp.toPx(), cap = StrokeCap.Round))
                }
            }

            // 12. Векторный баланс гироскопа
            UniqueMechanicType.M11_GYRO_STABILIZER -> {
                var dot by remember(id) { mutableStateOf(Offset(0.25f, 0.35f)) }
                val centered = hypot(dot.x - 0.5f, dot.y - 0.5f) < 0.16f
                Canvas(canvasMod.pointerInput(id, speed) {
                    detectDragGestures { ch, _ ->
                        ch.consume()
                        dot = Offset((ch.position.x / size.width.coerceAtLeast(1)).coerceIn(0.1f, 0.9f), (ch.position.y / size.height.coerceAtLeast(1)).coerceIn(0.1f, 0.9f))
                        if (hypot(dot.x - 0.5f, dot.y - 0.5f) < 0.16f) deltaCb(0.065f * speed)
                    }
                }) {
                    drawCircle(Color(0xFF69F0AE).copy(alpha = 0.25f), 26.dp.toPx(), center)
                    drawCircle(Color(0xFF69F0AE), 26.dp.toPx(), center, style = Stroke(2.dp.toPx()))
                    drawCircle(if (centered) Color(0xFF69F0AE) else secondary, 13.dp.toPx(), Offset(dot.x * size.width, dot.y * size.height))
                }
            }

            // 13. Синхро-импульс маятника / перехват сигнала
            UniqueMechanicType.M13_PENDULUM_TIMING,
            UniqueMechanicType.M20_FREQUENCY_CATCH -> {
                val pos by rememberInfiniteTransition(label = "pend").animateFloat(
                    initialValue = 0.12f, targetValue = 0.88f,
                    animationSpec = infiniteRepeatable(tween(1150, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "p"
                )
                val hitZone = abs(pos - 0.5f) < 0.13f
                Canvas(canvasMod.pointerInput(id, speed) {
                    detectTapGestures {
                        if (abs(pos - 0.5f) < 0.15f) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            deltaCb(0.28f * speed)
                        }
                    }
                }) {
                    drawRect(Color(0xFF69F0AE).copy(alpha = 0.3f), Offset(size.width * 0.37f, 0f), Size(size.width * 0.26f, size.height))
                    drawCircle(if (hitZone) Color(0xFF69F0AE) else secondary, 18.dp.toPx(), Offset(size.width * pos, center.y))
                }
            }

            // 14. Триангуляция скрытого маяка
            UniqueMechanicType.M17_RADAR_PING_SWEEP -> {
                var target by remember(id) { mutableStateOf(Offset(0.72f, 0.42f)) }
                var ping by remember(id) { mutableStateOf<Offset?>(null) }
                var lastDist by remember(id) { mutableFloatStateOf(1f) }
                Canvas(canvasMod.pointerInput(id, speed) {
                    detectTapGestures { tap ->
                        ping = tap
                        val nx = tap.x / size.width.coerceAtLeast(1)
                        val ny = tap.y / size.height.coerceAtLeast(1)
                        val d = hypot(target.x - nx, target.y - ny)
                        lastDist = d
                        if (d < 0.18f) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            deltaCb(0.36f * speed)
                            val r = Random(System.nanoTime())
                            target = Offset(0.2f + r.nextFloat() * 0.6f, 0.22f + r.nextFloat() * 0.56f)
                        }
                    }
                }) {
                    drawCircle(accent.copy(alpha = 0.28f), size.minDimension * 0.42f, center, style = Stroke(2.dp.toPx()))
                    ping?.let { p ->
                        val ringCol = if (lastDist < 0.28f) Color(0xFF69F0AE) else if (lastDist < 0.5f) Color(0xFFFFD54F) else Color(0xFFFF5252)
                        drawCircle(ringCol.copy(alpha = 0.75f), (1f - lastDist.coerceIn(0f, 0.8f)) * 42.dp.toPx(), p, style = Stroke(3.dp.toPx()))
                    }
                }
            }

            // 15. Логика магнитной полярности
            UniqueMechanicType.M23_POLARITY_MATCH -> {
                val poles = remember(id) { mutableStateListOf(true, false, true, false) }
                Canvas(canvasMod.pointerInput(id, speed) {
                    detectTapGestures { tap ->
                        val idx = ((tap.x / size.width.coerceAtLeast(1)) * 4).toInt().coerceIn(0, 3)
                        poles[idx] = !poles[idx]
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        if (poles.all { it }) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            deltaCb(0.55f * speed)
                            poles[0] = false; poles[2] = false
                        } else {
                            deltaCb(0.05f * speed)
                        }
                    }
                }) {
                    val w = size.width / 4f
                    poles.forEachIndexed { idx, plus ->
                        val pad = 8.dp.toPx()
                        drawRoundRect(
                            color = if (plus) Color(0xFF69F0AE).copy(alpha = 0.45f) else Color(0xFFFF5252).copy(alpha = 0.35f),
                            topLeft = Offset(idx * w + pad, 20.dp.toPx()),
                            size = Size(w - pad * 2, size.height - 40.dp.toPx()),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(12.dp.toPx())
                        )
                        val cx = idx * w + w / 2f
                        val cy = center.y
                        drawLine(Color.White, Offset(cx - 10.dp.toPx(), cy), Offset(cx + 10.dp.toPx(), cy), 3.dp.toPx())
                        if (plus) {
                            drawLine(Color.White, Offset(cx, cy - 10.dp.toPx()), Offset(cx, cy + 10.dp.toPx()), 3.dp.toPx())
                        }
                    }
                }
            }
        }
    }
}
