package com.marchik60.galacticpawnshop

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.*
import kotlin.random.Random

/**
 * 24 уникальные интерактивные механики — по одной на каждую из 24 игр в локации.
 * Ни одна из 24 игр внутри локации не дублирует механику другой.
 */
enum class UniqueMechanicType(val badge: String, val icon: String) {
    M01_ORBIT_RING_LOCK("ОРБИТАЛЬНЫЙ ЗАМОК", "🪐"),
    M02_PLASMA_SWEEP("ПЛАЗМЕННЫЙ СМЕТАТЕЛЬ", "💨"),
    M03_VECTOR_LASER_CUT("ВЕКТОРНЫЙ РЕЗ", "⚡"),
    M04_CAPACITOR_HOLD("НАКАЧКА КОНДЕНСАТОРА", "🔋"),
    M05_CRYSTAL_SHATTER("СКОЛ КРИСТАЛЛОВ", "💎"),
    M06_CONSTELLATION_LINK("СВЯЗЬ СОЗВЕЗДИЙ", "✨"),
    M07_THERMAL_QUENCH("ТЕРМО-ЗАКАЛКА", "🔥"),
    M08_GRAVITY_WELL_PULL("ГРАВИ-СБОРКА", "🧲"),
    M09_SONIC_BUBBLE_POP("КАВИТАЦИЯ ПУЗЫРЕЙ", "🫧"),
    M10_WAVE_PHASE_TUNE("ФАЗОВЫЙ РЕЗОНАНС", "〰️"),
    M11_GYRO_STABILIZER("БАЛАНС ГИРОСКОПА", "🧭"),
    M12_GRID_MATRIX_FLIP("МАТРИЦА ПЕРЕКЛЮЧЕНИЙ", "🎛️"),
    M13_PENDULUM_TIMING("ИМПУЛЬС МАЯТНИКА", "⏱️"),
    M14_BEAM_REFLECTOR("ЗЕРКАЛЬНАЯ ПРИЗМА", "🔦"),
    M15_MICRO_SOLDER_DOTS("ТОЧЕЧНАЯ ПАЙКА", "🔌"),
    M16_MAGNETIC_SLIDER("МАГНИТНЫЙ ПОЛЗУНОК", "🎚️"),
    M17_RADAR_PING_SWEEP("СОНАРНЫЙ ПОИСК", "📡"),
    M18_PRESSURE_VALVE_TURN("ПОВОРОТ ВЕНТИЛЯ", "⚙️"),
    M19_SHIELD_HEX_PATCH("ЛАТАНИЕ ЩИТА", "🛡️"),
    M20_FREQUENCY_CATCH("ПЕРЕХВАТ СИГНАЛА", "📶"),
    M21_CRYO_LASER_TRACE("КРИО-ГРАВИРОВКА", "❄️"),
    M22_CORE_COOLANT_PUMP("ПРОКАЧКА ОХЛАЖДЕНИЯ", "🧪"),
    M23_POLARITY_MATCH("ПОЛЯРНОСТЬ КОНТУРА", "⚛️"),
    M24_HARMONIC_CHORD("ГАРМОНИЧЕСКИЙ АККОРД", "🎵")
}

data class ArtifactMinigameSpec(
    val id: String,
    val locationId: LocationId,
    val slotIndex: Int, // 0..23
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
            Triple("sp_mg_01", "Орбитальный замок шлюза", "Вращайте внешнее кольцо пальцем до совпадения с зелёным маркером"),
            Triple("sp_mg_02", "Вакуумная продувка мембран", "Водите пальцем по экрану, сдувая облака космических спор"),
            Triple("sp_mg_03", "Векторный лазерный рез", "Проведите луч по ломаной линии разлома от первой точки до конца"),
            Triple("sp_mg_04", "Накачка плазменного конденсатора", "Зажмите палец и удерживайте заряд в зелёной зоне шкалы"),
            Triple("sp_mg_05", "Скол метеоритных кристаллов", "Быстрыми нажатиями расколите все кристаллы нагара"),
            Triple("sp_mg_06", "Связь навигационных созвездий", "Нажимайте на вспыхивающие звёздные узлы строго по порядку"),
            Triple("sp_mg_07", "Термо-закалка титанового сопла", "Нагрейте сплав до оранжевого пика и резко отпустите палец"),
            Triple("sp_mg_08", "Гравитационная сборка ядра", "Перетащите парящие энерго-сферы в центральную ловушку"),
            Triple("sp_mg_09", "Кавитация вакуумных капсул", "Зажмите палец на каждом пузыре осадка до его растворения"),
            Triple("sp_mg_10", "Фазовый резонанс гипер-волны", "Двигайте пальцем по горизонтали, пока волны не сольются в одну"),
            Triple("sp_mg_11", "Баланс орбитального гироскопа", "Удерживайте светящуюся точку в центре прицельного круга"),
            Triple("sp_mg_12", "Матрица силовых ячеек", "Нажимайте на тёмные ячейки щита, чтобы зажечь все 6 секторов"),
            Triple("sp_mg_13", "Импульс кварцевого маятника", "Тапайте по экрану в момент прохождения бегунка через центр"),
            Triple("sp_mg_14", "Зеркальная призма телескопа", "Поворачивайте зеркало касаниями, направляя луч в приёмник"),
            Triple("sp_mg_15", "Точечная микро-пайка шлейфа", "Задержите палец на каждой искрящейся точке контакта"),
            Triple("sp_mg_16", "Магнитный регулятор тяги", "Перетяните ползунок в подсвеченный диапазон стабилизации"),
            Triple("sp_mg_17", "Радарный поиск утечки", "Водите пальцем по радару и тапните по найденному аномальному пику"),
            Triple("sp_mg_18", "Поворот крио-вентиля", "Круговым движением пальца закрутите клапан на 3 оборота"),
            Triple("sp_mg_19", "Латание гекса-щита корпуса", "Проведите пальцем по всем повреждённым шестиугольникам"),
            Triple("sp_mg_20", "Перехват телеметрии маяка", "Ловите падающие пакеты данных нажатием в зоне приёма"),
            Triple("sp_mg_21", "Крио-гравировка рун контура", "Аккуратно обведите контур плазменным пером без срыва"),
            Triple("sp_mg_22", "Прокачка контура охлаждения", "Ритмично нажимайте на насос, поднимая давление до отметки"),
            Triple("sp_mg_23", "Полярность магнитных катушек", "Свайпайте влево или вправо в сторону указанной стрелки"),
            Triple("sp_mg_24", "Гармонический аккорд варп-ядра", "Зажмите и отпустите 4 резонатора в нужной тональности")
        )

        val seaDefs = listOf(
            Triple("sea_mg_01", "Юстировка лимба секстанта", "Поверните кольцо секстанта пальцем на звезду горизонта"),
            Triple("sea_mg_02", "Смыв глубинного ила и патины", "Водите пальцем по экрану, очищая бронзу от налёта"),
            Triple("sea_mg_03", "Коралловая спайка амфоры", "Проведите шов герметика по всей трещине сосуда"),
            Triple("sea_mg_04", "Накачка батискафного давления", "Удерживайте палец, держа стрелку манометра в зелёном окне"),
            Triple("sea_mg_05", "Скол ракушек с медного шлема", "Тапайте по ракушкам и кораллам, чтобы сбить их со стекла"),
            Triple("sea_mg_06", "Переборка штифтов замка", "Прожимайте подсвеченные пины сундука в строгом порядке"),
            Triple("sea_mg_07", "Вулканическая закалка клинка", "Разогрейте сталь в гидротерме до оранжевого и отпустите"),
            Triple("sea_mg_08", "Сборка осколков Атлантиды", "Перетяните светящиеся кристаллы в алтарное кольцо"),
            Triple("sea_mg_09", "Ультразвук соляной корки", "Зажмите палец на пузырях соли до полной кавитации"),
            Triple("sea_mg_10", "Настройка частоты эхолота", "Сдвигайте фазу пальцем, совмещая синусоиду сонара"),
            Triple("sea_mg_11", "Стабилизация кардана компаса", "Удерживайте магнитную стрелку в зелёном секторе"),
            Triple("sea_mg_12", "Рунная плита Посейдона", "Активируйте все 6 морских глифов нажатиями"),
            Triple("sea_mg_13", "Ход морского хронометра", "Нажимайте в такт маятнику, когда он проходит зелёную ось"),
            Triple("sea_mg_14", "Фокусировка линзы маяка", "Поворачивайте оптическую призму касаниями к фокусу"),
            Triple("sea_mg_15", "Герметизация заклёпок корпуса", "Зажмите палец на каждой заклёпке до щелчка"),
            Triple("sea_mg_16", "Балансировка балластных цистерн", "Выставьте уровень балласта в зелёную зону шкалы"),
            Triple("sea_mg_17", "Гидроакустический поиск", "Найдите пальцем скрытый резонанс на экране сонара"),
            Triple("sea_mg_18", "Закручивание штурвала люка", "Вращайте штурвал пальцем по кругу до полной герметизации"),
            Triple("sea_mg_19", "Перламутровое покрытие раковины", "Закрасьте пальцем все матовые участки перламутра"),
            Triple("sea_mg_20", "Перехват импульсов маяка", "Ловите био-импульсы в нижнем кольце нажатием"),
            Triple("sea_mg_21", "Гравировка морской астролябии", "Проведите резцом по дуге координатной сетки"),
            Triple("sea_mg_22", "Откачка воды из отсека", "Быстрыми нажатиями качайте помпу до осушения"),
            Triple("sea_mg_23", "Размагничивание якоря", "Свайпайте по направлению магнитных линий"),
            Triple("sea_mg_24", "Песнь жемчужного резонатора", "Зарядите 4 жемчужины поочерёдным удержанием")
        )

        val winterDefs = listOf(
            Triple("win_mg_01", "Выставление курантов на 23:55", "Поверните циферблат пальцем точно на золотую отметку"),
            Triple("win_mg_02", "Сметание морозного инея", "Водите пальцем по стеклу, счищая снежную изморозь"),
            Triple("win_mg_03", "Хрустальная спайка купола", "Проведите тёплый шов через все узлы трещины"),
            Triple("win_mg_04", "Накачка теплового генератора", "Зажмите палец и держите температуру в зелёном секторе"),
            Triple("win_mg_05", "Растопка сосулек на фонаре", "Точными нажатиями расколите все ледяные наросты"),
            Triple("win_mg_06", "Взвод шестерёнок Щелкунчика", "Нажимайте на шестерни механизма в правильной очереди"),
            Triple("win_mg_07", "Закалка полозьев саней", "Прогрейте металл до оранжевого пика и отпустите в снег"),
            Triple("win_mg_08", "Сборка ледяной звезды", "Перетащите хрустальные лучи в центр медальона"),
            Triple("win_mg_09", "Растворение крио-смолы", "Удерживайте палец на застывших каплях до оттаивания"),
            Triple("win_mg_10", "Волна Северного сияния", "Совместите спектр сияния движением пальца по горизонтали"),
            Triple("win_mg_11", "Баланс полярного маятника", "Удерживайте индикатор равновесия в зелёном круге"),
            Triple("win_mg_12", "Зажигание ледяной гирлянды", "Включите все 6 кристаллов гирлянды нажатиями"),
            Triple("win_mg_13", "Бой башенных курантов", "Нажимайте в момент прохождения стрелки через зелёный сектор"),
            Triple("win_mg_14", "Призма снежного калейдоскопа", "Поворачивайте зеркальный сегмент касаниями до совпадения"),
            Triple("win_mg_15", "Прогрев контактов телеграфа", "Зажмите палец на каждом обледеневшем контакте"),
            Triple("win_mg_16", "Регулятор давления самовара", "Переведите клапан давления в безопасную зелёную зону"),
            Triple("win_mg_17", "Поиск сигнала полярного маяка", "Найдите пальцем источник сигнала в метели на радаре"),
            Triple("win_mg_18", "Завод пружины музыкальной шкатулки", "Вращайте ключ завода по кругу до упора"),
            Triple("win_mg_19", "Полировка серебряного колокольчика", "Натрите пальцем все потускневшие грани"),
            Triple("win_mg_20", "Ловля падающих звёздных искр", "Нажимайте, когда искра входит в кольцо уловителя"),
            Triple("win_mg_21", "Морозный узор на витраже", "Проведите линию узора по контрольным точкам"),
            Triple("win_mg_22", "Подкачка горелки дирижабля", "Ритмичными нажатиями нагнетайте тёплый воздух"),
            Triple("win_mg_23", "Сброс снежного заноса", "Свайпайте в направлении указанных стрелок"),
            Triple("win_mg_24", "Мелодия хрустальных колокольцев", "Активируйте 4 ледяных колокольца удержанием")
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

@Composable
fun ArtifactMinigameStage(
    spec: ArtifactMinigameSpec,
    speedMultiplier: Float,
    modifier: Modifier = Modifier,
    onProgressDelta: (Float) -> Unit
) {
    val speed = speedMultiplier.coerceIn(0.6f, 3.0f)
    val context = LocalContext.current

    val biome = when (spec.locationId) {
        LocationId.SPACE -> ArenaBiome.SPACE
        LocationId.SEA -> ArenaBiome.SEA
        LocationId.WINTER -> ArenaBiome.WINTER
        LocationId.MAGIC -> ArenaBiome.SPACE
        LocationId.TIME -> ArenaBiome.WINTER
        else -> ArenaBiome.SPACE
    }

    LaunchedEffect(spec.id) {
        runCatching {
            MinigameRegistry.recordPlayed(spec.id, GamePrefsStorage(context))
        }
    }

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
            Text(
                text = spec.title.uppercase(),
                color = Color.White,
                fontWeight = FontWeight.Black,
                fontSize = 13.sp,
                letterSpacing = 0.5.sp,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(spec.accentColor.copy(alpha = 0.24f))
                    .border(1.dp, spec.accentColor.copy(alpha = 0.8f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = spec.mechanic.badge,
                    color = spec.accentColor,
                    fontWeight = FontWeight.Black,
                    fontSize = 9.5.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(spec.accentColor.copy(alpha = 0.22f), Color(0xFF0A1224))
                    )
                )
                .border(1.dp, spec.accentColor.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                .padding(horizontal = 10.dp, vertical = 7.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(spec.accentColor.copy(alpha = 0.28f))
            ) {
                Text(text = spec.mechanic.icon, fontSize = 15.sp)
            }
            Text(
                text = spec.actionPrompt,
                color = Color.White,
                fontSize = 12.5.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        RenderUniqueMechanicCanvas(
            id = spec.id,
            mechanic = spec.mechanic,
            accent = spec.accentColor,
            secondary = spec.secondaryColor,
            complexity = spec.complexity,
            speed = speed,
            biome = biome,
            onProgressDelta = onProgressDelta
        )
    }
}

/**
 * Универсальный рендерер всех 24 уникальных механик — используется как для 72 игр ремонта,
 * так и в качестве интерактивного ядра для 15 уникальных сцен свалки.
 */
@Composable
fun RenderUniqueMechanicCanvas(
    id: String,
    mechanic: UniqueMechanicType,
    accent: Color,
    secondary: Color,
    complexity: Int,
    speed: Float,
    heightDp: Int = 148,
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
            UniqueMechanicType.M01_ORBIT_RING_LOCK -> {
                val target = remember(id) { (Random(id.hashCode()).nextFloat() * 280f) + 40f }
                var angle by remember(id) { mutableFloatStateOf((target + 150f) % 360f) }
                val diff = abs(((angle - target + 540f) % 360f) - 180f)
                val ok = diff < 20f
                Canvas(canvasMod.pointerInput(id, speed) {
                    detectDragGestures { ch, _ ->
                        ch.consume()
                        val deg = ((atan2(ch.position.y - size.height / 2f, ch.position.x - size.width / 2f) * 180.0 / PI).toFloat() + 360f) % 360f
                        angle = deg
                        if (abs(((deg - target + 540f) % 360f) - 180f) < 20f) deltaCb(0.06f * speed)
                    }
                }) {
                    val r = size.minDimension * 0.39f
                    drawCircle(accent.copy(alpha = 0.25f), r, style = Stroke(12.dp.toPx()))
                    val tRad = Math.toRadians(target.toDouble())
                    drawCircle(Color(0xFF69F0AE).copy(alpha = 0.35f), 18.dp.toPx(), Offset(center.x + cos(tRad).toFloat() * r, center.y + sin(tRad).toFloat() * r))
                    drawCircle(Color(0xFF69F0AE), 11.dp.toPx(), Offset(center.x + cos(tRad).toFloat() * r, center.y + sin(tRad).toFloat() * r))
                    val cRad = Math.toRadians(angle.toDouble())
                    val pos = Offset(center.x + cos(cRad).toFloat() * r, center.y + sin(cRad).toFloat() * r)
                    drawLine(if (ok) Color(0xFF69F0AE) else accent, center, pos, 5.dp.toPx(), cap = StrokeCap.Round)
                    drawCircle(if (ok) Color(0xFF69F0AE) else secondary, 11.dp.toPx(), pos)
                }
            }

            UniqueMechanicType.M02_PLASMA_SWEEP -> {
                val spots = remember(id) {
                    val r = Random(id.hashCode())
                    mutableStateListOf<Offset>().apply { repeat(complexity + 4) { add(Offset(0.16f + r.nextFloat() * 0.68f, 0.2f + r.nextFloat() * 0.6f)) } }
                }
                var finger by remember(id) { mutableStateOf<Offset?>(null) }
                Canvas(canvasMod.pointerInput(id, speed) {
                    detectDragGestures(onDragEnd = { finger = null }) { ch, _ ->
                        ch.consume()
                        finger = ch.position
                        val nx = ch.position.x / size.width.coerceAtLeast(1)
                        val ny = ch.position.y / size.height.coerceAtLeast(1)
                        val idx = spots.indexOfFirst { hypot(it.x - nx, it.y - ny) < 0.15f }
                        if (idx >= 0) {
                            spots.removeAt(idx)
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            deltaCb(0.14f * speed)
                            if (spots.isEmpty()) {
                                val r = Random(System.nanoTime())
                                repeat(complexity + 3) { spots.add(Offset(0.18f + r.nextFloat() * 0.64f, 0.22f + r.nextFloat() * 0.56f)) }
                            }
                        }
                    }
                }) {
                    spots.forEach { p ->
                        val c = Offset(p.x * size.width, p.y * size.height)
                        drawCircle(secondary.copy(alpha = 0.55f), 20.dp.toPx(), c)
                        drawCircle(Color.White.copy(alpha = 0.5f), 8.dp.toPx(), c)
                    }
                    finger?.let { drawCircle(accent.copy(alpha = 0.7f), 24.dp.toPx(), it, style = Stroke(3.dp.toPx())) }
                }
            }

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
                            deltaCb(0.20f * speed)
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

            UniqueMechanicType.M04_CAPACITOR_HOLD -> {
                var hold by remember(id) { mutableStateOf(false) }
                var charge by remember(id) { mutableFloatStateOf(0.2f) }
                val inGreen = charge in 0.55f..0.85f
                LaunchedEffect(id, hold, speed) {
                    while (true) {
                        delay(30L)
                        charge = if (hold) (charge + 0.026f).coerceAtMost(1f) else (charge - 0.022f).coerceAtLeast(0f)
                        if (charge in 0.55f..0.85f) deltaCb(0.036f * speed)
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

            UniqueMechanicType.M05_CRYSTAL_SHATTER -> {
                val crystals = remember(id) {
                    val r = Random(id.hashCode())
                    mutableStateListOf<Offset>().apply { repeat(6) { add(Offset(0.16f + r.nextFloat() * 0.68f, 0.22f + r.nextFloat() * 0.56f)) } }
                }
                Canvas(canvasMod.pointerInput(id, speed) {
                    detectTapGestures { tap ->
                        val nx = tap.x / size.width.coerceAtLeast(1)
                        val ny = tap.y / size.height.coerceAtLeast(1)
                        val idx = crystals.indexOfFirst { hypot(it.x - nx, it.y - ny) < 0.17f }
                        if (idx >= 0) {
                            crystals.removeAt(idx)
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            deltaCb(0.18f * speed)
                            if (crystals.isEmpty()) {
                                val r = Random(System.nanoTime())
                                repeat(6) { crystals.add(Offset(0.18f + r.nextFloat() * 0.64f, 0.22f + r.nextFloat() * 0.56f)) }
                            }
                        }
                    }
                }) {
                    crystals.forEach { p ->
                        val c = Offset(p.x * size.width, p.y * size.height)
                        val rad = 17.dp.toPx()
                        val path = Path().apply {
                            moveTo(c.x, c.y - rad); lineTo(c.x + rad, c.y); lineTo(c.x, c.y + rad); lineTo(c.x - rad, c.y); close()
                        }
                        drawPath(path, accent.copy(alpha = 0.85f))
                        drawPath(path, Color.White, style = Stroke(2.dp.toPx()))
                    }
                }
            }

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
                        if (hypot(stars[cur].x - nx, stars[cur].y - ny) < 0.17f) {
                            cur = (cur + 1) % stars.size
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            deltaCb(0.21f * speed)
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
                                deltaCb(0.36f * speed)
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

            UniqueMechanicType.M08_GRAVITY_WELL_PULL -> {
                val init = listOf(Offset(0.18f, 0.25f), Offset(0.82f, 0.25f), Offset(0.18f, 0.75f), Offset(0.82f, 0.75f))
                val items = remember(id) { mutableStateListOf<Offset>().apply { addAll(init) } }
                var dragIdx by remember(id) { mutableIntStateOf(-1) }
                Canvas(canvasMod.pointerInput(id, speed) {
                    detectDragGestures(
                        onDragStart = { s ->
                            val nx = s.x / size.width.coerceAtLeast(1); val ny = s.y / size.height.coerceAtLeast(1)
                            dragIdx = items.indexOfFirst { hypot(it.x - nx, it.y - ny) < 0.19f }
                        },
                        onDragEnd = { dragIdx = -1 }
                    ) { ch, d ->
                        ch.consume()
                        if (dragIdx in items.indices) {
                            val p = items[dragIdx]
                            val nx = (p.x + d.x / size.width.coerceAtLeast(1)).coerceIn(0.08f, 0.92f)
                            val ny = (p.y + d.y / size.height.coerceAtLeast(1)).coerceIn(0.12f, 0.88f)
                            items[dragIdx] = Offset(nx, ny)
                            if (hypot(nx - 0.5f, ny - 0.5f) < 0.16f) {
                                items.removeAt(dragIdx); dragIdx = -1
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                deltaCb(0.26f * speed)
                                if (items.isEmpty()) items.addAll(init)
                            }
                        }
                    }
                }) {
                    drawCircle(accent.copy(alpha = 0.25f), 25.dp.toPx(), center)
                    drawCircle(accent, 25.dp.toPx(), center, style = Stroke(2.5.dp.toPx()))
                    items.forEach { p ->
                        val c = Offset(p.x * size.width, p.y * size.height)
                        drawLine(accent.copy(alpha = 0.35f), c, center, 1.5.dp.toPx())
                        drawCircle(secondary, 14.dp.toPx(), c)
                    }
                }
            }

            UniqueMechanicType.M09_SONIC_BUBBLE_POP -> {
                val init = listOf(Offset(0.24f, 0.5f), Offset(0.5f, 0.5f), Offset(0.76f, 0.5f))
                val bubbles = remember(id) { mutableStateListOf<Offset>().apply { addAll(init) } }
                var active by remember(id) { mutableIntStateOf(-1) }
                var prog by remember(id) { mutableFloatStateOf(0f) }
                LaunchedEffect(id, active, speed) {
                    while (active in bubbles.indices) {
                        delay(26L)
                        prog += 0.055f
                        if (prog >= 1f) {
                            bubbles.removeAt(active); active = -1; prog = 0f
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            deltaCb(0.35f * speed)
                            if (bubbles.isEmpty()) bubbles.addAll(init)
                        }
                    }
                }
                Canvas(canvasMod.pointerInput(id) {
                    detectTapGestures(onPress = { tap ->
                        val nx = tap.x / size.width.coerceAtLeast(1); val ny = tap.y / size.height.coerceAtLeast(1)
                        active = bubbles.indexOfFirst { hypot(it.x - nx, it.y - ny) < 0.19f }
                        prog = 0f; tryAwaitRelease(); active = -1; prog = 0f
                    })
                }) {
                    bubbles.forEachIndexed { idx, p ->
                        val c = Offset(p.x * size.width, p.y * size.height)
                        val r = 22.dp.toPx() * (if (idx == active) (1f - prog * 0.4f) else 1f)
                        drawCircle(accent.copy(alpha = 0.35f), r, c)
                        drawCircle(secondary, r, c, style = Stroke(2.5.dp.toPx()))
                    }
                }
            }

            UniqueMechanicType.M10_WAVE_PHASE_TUNE -> {
                var phase by remember(id) { mutableFloatStateOf(0.18f) }
                val matched = abs(phase - 0.65f) < 0.09f
                Canvas(canvasMod.pointerInput(id, speed) {
                    detectDragGestures { ch, _ ->
                        ch.consume()
                        phase = (ch.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        if (abs(phase - 0.65f) < 0.09f) deltaCb(0.055f * speed)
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

            UniqueMechanicType.M11_GYRO_STABILIZER -> {
                var dot by remember(id) { mutableStateOf(Offset(0.25f, 0.35f)) }
                val centered = hypot(dot.x - 0.5f, dot.y - 0.5f) < 0.16f
                Canvas(canvasMod.pointerInput(id, speed) {
                    detectDragGestures { ch, _ ->
                        ch.consume()
                        dot = Offset((ch.position.x / size.width.coerceAtLeast(1)).coerceIn(0.1f, 0.9f), (ch.position.y / size.height.coerceAtLeast(1)).coerceIn(0.1f, 0.9f))
                        if (hypot(dot.x - 0.5f, dot.y - 0.5f) < 0.16f) deltaCb(0.055f * speed)
                    }
                }) {
                    drawCircle(Color(0xFF69F0AE).copy(alpha = 0.25f), 26.dp.toPx(), center)
                    drawCircle(Color(0xFF69F0AE), 26.dp.toPx(), center, style = Stroke(2.dp.toPx()))
                    drawCircle(if (centered) Color(0xFF69F0AE) else secondary, 13.dp.toPx(), Offset(dot.x * size.width, dot.y * size.height))
                }
            }

            UniqueMechanicType.M12_GRID_MATRIX_FLIP -> {
                val cells = remember(id) { mutableStateListOf(true, false, true, false, false, true) }
                Canvas(canvasMod.pointerInput(id, speed) {
                    detectTapGestures { tap ->
                        val col = ((tap.x / size.width.coerceAtLeast(1)) * 3).toInt().coerceIn(0, 2)
                        val row = ((tap.y / size.height.coerceAtLeast(1)) * 2).toInt().coerceIn(0, 1)
                        val idx = row * 3 + col
                        if (!cells[idx]) {
                            cells[idx] = true
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            deltaCb(0.22f * speed)
                            if (cells.all { it }) {
                                cells.indices.forEach { cells[it] = it % 2 == 0 }
                            }
                        }
                    }
                }) {
                    val cw = size.width / 3f; val ch = size.height / 2f
                    cells.forEachIndexed { idx, active ->
                        val r = idx / 3; val c = idx % 3
                        drawRect(
                            color = if (active) accent.copy(alpha = 0.45f) else Color(0xFF141E36).copy(alpha = 0.85f),
                            topLeft = Offset(c * cw + 6.dp.toPx(), r * ch + 6.dp.toPx()),
                            size = Size(cw - 12.dp.toPx(), ch - 12.dp.toPx())
                        )
                    }
                }
            }

            UniqueMechanicType.M13_PENDULUM_TIMING -> {
                val pos by rememberInfiniteTransition(label = "pend").animateFloat(
                    initialValue = 0.12f, targetValue = 0.88f,
                    animationSpec = infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "p"
                )
                val hitZone = abs(pos - 0.5f) < 0.12f
                Canvas(canvasMod.pointerInput(id, speed) {
                    detectTapGestures {
                        if (abs(pos - 0.5f) < 0.14f) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            deltaCb(0.28f * speed)
                        }
                    }
                }) {
                    drawRect(Color(0xFF69F0AE).copy(alpha = 0.3f), Offset(size.width * 0.38f, 0f), Size(size.width * 0.24f, size.height))
                    drawCircle(if (hitZone) Color(0xFF69F0AE) else secondary, 18.dp.toPx(), Offset(size.width * pos, center.y))
                }
            }

            UniqueMechanicType.M14_BEAM_REFLECTOR -> {
                var rot by remember(id) { mutableIntStateOf(45) }
                val ok = rot % 180 == 0
                Canvas(canvasMod.pointerInput(id, speed) {
                    detectTapGestures {
                        rot = (rot + 45) % 360
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        if (rot % 180 == 0) deltaCb(0.35f * speed) else deltaCb(0.08f * speed)
                    }
                }) {
                    drawCircle(Color(0xFF69F0AE), 12.dp.toPx(), Offset(size.width * 0.85f, center.y))
                    rotate(rot.toFloat()) {
                        drawLine(if (ok) Color(0xFF69F0AE) else accent, Offset(size.width * 0.15f, center.y), Offset(size.width * 0.85f, center.y), 7.dp.toPx(), cap = StrokeCap.Round)
                    }
                }
            }

            UniqueMechanicType.M15_MICRO_SOLDER_DOTS -> {
                val dots = remember(id) { listOf(Offset(0.22f, 0.4f), Offset(0.5f, 0.65f), Offset(0.78f, 0.38f)) }
                var idx by remember(id) { mutableIntStateOf(0) }
                var holdProg by remember(id) { mutableFloatStateOf(0f) }
                var pressing by remember(id) { mutableStateOf(false) }
                LaunchedEffect(id, pressing, speed) {
                    while (pressing) {
                        delay(28L)
                        holdProg += 0.065f
                        if (holdProg >= 1f) {
                            holdProg = 0f; idx = (idx + 1) % dots.size
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            deltaCb(0.34f * speed)
                        }
                    }
                }
                Canvas(canvasMod.pointerInput(id) {
                    detectTapGestures(onPress = { tap ->
                        val nx = tap.x / size.width.coerceAtLeast(1); val ny = tap.y / size.height.coerceAtLeast(1)
                        if (hypot(dots[idx].x - nx, dots[idx].y - ny) < 0.18f) {
                            pressing = true; tryAwaitRelease(); pressing = false; holdProg = 0f
                        }
                    })
                }) {
                    dots.forEachIndexed { i, p ->
                        val c = Offset(p.x * size.width, p.y * size.height)
                        drawCircle(if (i == idx) secondary else accent.copy(alpha = 0.4f), if (i == idx) 18.dp.toPx() else 10.dp.toPx(), c)
                    }
                }
            }

            UniqueMechanicType.M16_MAGNETIC_SLIDER -> {
                var sliderX by remember(id) { mutableFloatStateOf(0.15f) }
                val inTarget = sliderX in 0.58f..0.82f
                Canvas(canvasMod.pointerInput(id, speed) {
                    detectDragGestures { ch, _ ->
                        ch.consume()
                        sliderX = (ch.position.x / size.width.coerceAtLeast(1)).coerceIn(0.08f, 0.92f)
                        if (sliderX in 0.58f..0.82f) deltaCb(0.055f * speed)
                    }
                }) {
                    drawRect(Color(0xFF69F0AE).copy(alpha = 0.3f), Offset(size.width * 0.58f, center.y - 16.dp.toPx()), Size(size.width * 0.24f, 32.dp.toPx()))
                    drawLine(Color.White.copy(alpha = 0.3f), Offset(size.width * 0.08f, center.y), Offset(size.width * 0.92f, center.y), 6.dp.toPx(), cap = StrokeCap.Round)
                    drawCircle(if (inTarget) Color(0xFF69F0AE) else accent, 16.dp.toPx(), Offset(size.width * sliderX, center.y))
                }
            }

            UniqueMechanicType.M17_RADAR_PING_SWEEP -> {
                var target by remember(id) { mutableStateOf(Offset(0.7f, 0.42f)) }
                var ping by remember(id) { mutableStateOf<Offset?>(null) }
                Canvas(canvasMod.pointerInput(id, speed) {
                    detectTapGestures { tap ->
                        ping = tap
                        val nx = tap.x / size.width.coerceAtLeast(1); val ny = tap.y / size.height.coerceAtLeast(1)
                        if (hypot(target.x - nx, target.y - ny) < 0.18f) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            deltaCb(0.35f * speed)
                            val r = Random(System.nanoTime())
                            target = Offset(0.2f + r.nextFloat() * 0.6f, 0.25f + r.nextFloat() * 0.5f)
                        }
                    }
                }) {
                    drawCircle(accent.copy(alpha = 0.28f), size.minDimension * 0.42f, center, style = Stroke(2.dp.toPx()))
                    drawCircle(secondary, 13.dp.toPx(), Offset(target.x * size.width, target.y * size.height))
                    ping?.let { drawCircle(Color.White.copy(alpha = 0.6f), 22.dp.toPx(), it, style = Stroke(2.dp.toPx())) }
                }
            }

            UniqueMechanicType.M18_PRESSURE_VALVE_TURN -> {
                var wheelAngle by remember(id) { mutableFloatStateOf(0f) }
                Canvas(canvasMod.pointerInput(id, speed) {
                    detectDragGestures { ch, d ->
                        ch.consume()
                        val dist = hypot(d.x, d.y)
                        if (dist > 2f) {
                            wheelAngle = (wheelAngle + dist * 0.8f) % 360f
                            deltaCb((dist / 1200f) * speed)
                        }
                    }
                }) {
                    val r = size.minDimension * 0.36f
                    drawCircle(accent, r, center, style = Stroke(8.dp.toPx()))
                    rotate(wheelAngle) {
                        drawLine(secondary, Offset(center.x - r, center.y), Offset(center.x + r, center.y), 6.dp.toPx())
                        drawLine(secondary, Offset(center.x, center.y - r), Offset(center.x, center.y + r), 6.dp.toPx())
                    }
                }
            }

            UniqueMechanicType.M19_SHIELD_HEX_PATCH -> {
                val hexes = remember(id) {
                    mutableStateListOf(Offset(0.25f, 0.35f), Offset(0.5f, 0.35f), Offset(0.75f, 0.35f), Offset(0.37f, 0.68f), Offset(0.63f, 0.68f))
                }
                Canvas(canvasMod.pointerInput(id, speed) {
                    detectDragGestures { ch, _ ->
                        ch.consume()
                        val nx = ch.position.x / size.width.coerceAtLeast(1); val ny = ch.position.y / size.height.coerceAtLeast(1)
                        val idx = hexes.indexOfFirst { hypot(it.x - nx, it.y - ny) < 0.15f }
                        if (idx >= 0) {
                            hexes.removeAt(idx)
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            deltaCb(0.22f * speed)
                            if (hexes.isEmpty()) hexes.addAll(listOf(Offset(0.25f, 0.35f), Offset(0.5f, 0.35f), Offset(0.75f, 0.35f), Offset(0.37f, 0.68f), Offset(0.63f, 0.68f)))
                        }
                    }
                }) {
                    hexes.forEach { p ->
                        drawCircle(secondary.copy(alpha = 0.78f), 18.dp.toPx(), Offset(p.x * size.width, p.y * size.height))
                    }
                }
            }

            UniqueMechanicType.M20_FREQUENCY_CATCH -> {
                val fallY by rememberInfiniteTransition(label = "drop").animateFloat(
                    initialValue = 0.1f, targetValue = 0.92f,
                    animationSpec = infiniteRepeatable(tween(1300, easing = LinearEasing), RepeatMode.Restart), label = "y"
                )
                val inCatch = fallY in 0.65f..0.88f
                Canvas(canvasMod.pointerInput(id, speed) {
                    detectTapGestures {
                        if (fallY in 0.62f..0.90f) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            deltaCb(0.28f * speed)
                        }
                    }
                }) {
                    drawCircle(Color(0xFF69F0AE), 24.dp.toPx(), Offset(center.x, size.height * 0.76f), style = Stroke(3.dp.toPx()))
                    drawCircle(if (inCatch) Color(0xFF69F0AE) else secondary, 13.dp.toPx(), Offset(center.x, size.height * fallY))
                }
            }

            UniqueMechanicType.M21_CRYO_LASER_TRACE -> {
                val arcPts = remember(id) { (0..5).map { i -> Offset(0.15f + i * 0.14f, 0.72f - sin((i / 5.0) * PI).toFloat() * 0.45f) } }
                var cur by remember(id) { mutableIntStateOf(0) }
                Canvas(canvasMod.pointerInput(id, speed) {
                    detectDragGestures { ch, _ ->
                        ch.consume()
                        val nx = ch.position.x / size.width.coerceAtLeast(1); val ny = ch.position.y / size.height.coerceAtLeast(1)
                        if (hypot(arcPts[cur].x - nx, arcPts[cur].y - ny) < 0.15f) {
                            cur = (cur + 1) % arcPts.size
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            deltaCb(0.18f * speed)
                        }
                    }
                }) {
                    arcPts.forEachIndexed { i, p ->
                        val c = Offset(p.x * size.width, p.y * size.height)
                        drawCircle(if (i == cur) Color.White else if (i < cur) accent else secondary.copy(alpha = 0.5f), if (i == cur) 13.dp.toPx() else 8.dp.toPx(), c)
                    }
                }
            }

            UniqueMechanicType.M22_CORE_COOLANT_PUMP -> {
                var level by remember(id) { mutableFloatStateOf(0.2f) }
                LaunchedEffect(id) {
                    while (true) { delay(50L); level = (level - 0.015f).coerceAtLeast(0.05f) }
                }
                Canvas(canvasMod.pointerInput(id, speed) {
                    detectTapGestures {
                        level = (level + 0.18f).coerceAtMost(1f)
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        deltaCb(0.15f * speed)
                    }
                }) {
                    val barW = 54.dp.toPx()
                    drawRect(Color(0xFF152038), Offset(center.x - barW / 2f, 14.dp.toPx()), Size(barW, size.height - 28.dp.toPx()))
                    val fillH = (size.height - 28.dp.toPx()) * level
                    drawRect(accent, Offset(center.x - barW / 2f, size.height - 14.dp.toPx() - fillH), Size(barW, fillH))
                }
            }

            UniqueMechanicType.M23_POLARITY_MATCH -> {
                var expectRight by remember(id) { mutableStateOf(true) }
                Canvas(canvasMod.pointerInput(id, speed) {
                    detectDragGestures { ch, d ->
                        ch.consume()
                        if ((expectRight && d.x > 28f) || (!expectRight && d.x < -28f)) {
                            expectRight = !expectRight
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            deltaCb(0.26f * speed)
                        }
                    }
                }) {
                    val dir = if (expectRight) 1f else -1f
                    drawLine(secondary, Offset(center.x - 45.dp.toPx() * dir, center.y), Offset(center.x + 45.dp.toPx() * dir, center.y), 8.dp.toPx(), cap = StrokeCap.Round)
                    drawCircle(accent, 14.dp.toPx(), Offset(center.x + 45.dp.toPx() * dir, center.y))
                }
            }

            UniqueMechanicType.M24_HARMONIC_CHORD -> {
                val doneBars = remember(id) { mutableStateListOf(false, false, false, false) }
                Canvas(canvasMod.pointerInput(id, speed) {
                    detectTapGestures { tap ->
                        val idx = ((tap.x / size.width.coerceAtLeast(1)) * 4).toInt().coerceIn(0, 3)
                        if (!doneBars[idx]) {
                            doneBars[idx] = true
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            deltaCb(0.26f * speed)
                            if (doneBars.all { it }) doneBars.indices.forEach { doneBars[it] = false }
                        }
                    }
                }) {
                    val w = size.width / 4f
                    doneBars.forEachIndexed { idx, ok ->
                        drawRect(
                            color = if (ok) Color(0xFF69F0AE) else accent.copy(alpha = 0.35f),
                            topLeft = Offset(idx * w + 10.dp.toPx(), 18.dp.toPx()),
                            size = Size(w - 20.dp.toPx(), size.height - 36.dp.toPx())
                        )
                    }
                }
            }
        }
    }
}
