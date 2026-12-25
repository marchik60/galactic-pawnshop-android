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
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

enum class MinigameArchetype(val badge: String, val icon: String) {
    WIPE_SURFACE("ОЧИСТКА", "✨"),
    WELD_TRACE("ШОВ / ПАЙКА", "⚡"),
    CHIP_CRUST("ЗАЧИСТКА", "🔨"),
    DIAL_ALIGN("КАЛИБРОВКА", "🧭"),
    PULSE_HOLD("РЕЗОНАНС", "🔋"),
    NODE_SEQUENCE("СБОРКА УЗЛОВ", "🔗"),
    THERMAL_TEMPER("ТЕРМО-ЗАКАЛКА", "🔥"),
    MAGNETIC_LEVITATE("МАГНИТ-СБОРКА", "🧲"),
    SONIC_DISSOLVE("УЛЬТРАЗВУК", "〰️")
}

data class ArtifactMinigameSpec(
    val id: String,
    val locationId: LocationId,
    val title: String,
    val actionPrompt: String,
    val archetype: MinigameArchetype,
    val accentColor: Color,
    val secondaryColor: Color,
    val nodeCount: Int = 5
)

internal fun DrawScope.drawCyberGrid(color: Color, alpha: Float = 0.08f, stepDp: Float = 22f) {
    val step = stepDp.dp.toPx().coerceAtLeast(8f)
    val lineColor = color.copy(alpha = alpha)
    var x = 0f
    while (x <= size.width) {
        drawLine(lineColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
        x += step
    }
    var y = 0f
    while (y <= size.height) {
        drawLine(lineColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
        y += step
    }
}

@Composable
fun GlassBevelPanel(
    accentColor: Color,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0A1226).copy(alpha = 0.96f)),
        border = BorderStroke(
            width = 1.5.dp,
            brush = Brush.verticalGradient(
                listOf(accentColor, accentColor.copy(alpha = 0.35f))
            )
        ),
        shape = RoundedCornerShape(20.dp),
        modifier = modifier.shadow(16.dp, RoundedCornerShape(20.dp))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(accentColor.copy(alpha = 0.12f), Color.Transparent)
                    )
                )
                .padding(16.dp),
            content = content
        )
    }
}

object MinigameRegistry {

    private val sessionRecentIds = ArrayDeque<String>(6)
    private var lastPickedSignature: String = ""
    private var lastPickedSpec: ArtifactMinigameSpec? = null

    val specs: Map<String, ArtifactMinigameSpec> = buildMap {
        fun add(
            id: String,
            loc: LocationId,
            title: String,
            prompt: String,
            arch: MinigameArchetype,
            c1: Long,
            c2: Long,
            nodes: Int = 5
        ) {
            put(id, ArtifactMinigameSpec(id, loc, title, prompt, arch, Color(c1), Color(c2), nodes))
        }

        // === КОСМОС (24) ===
        add("sp_mg_01", LocationId.SPACE, "Балансировка ионных ячеек", "Нажимайте на подсвеченные узлы по очереди", MinigameArchetype.NODE_SEQUENCE, 0xFF00E5FF, 0xFF76FF03, 5)
        add("sp_mg_02", LocationId.SPACE, "Вакуумная продувка мембран", "Водите пальцем по полю, чтобы стереть космические споры", MinigameArchetype.WIPE_SURFACE, 0xFF1DE9B6, 0xFF00B0FF, 6)
        add("sp_mg_03", LocationId.SPACE, "Запайка титанового самописца", "Ведите пальцем по линии разлома от точки к точке", MinigameArchetype.WELD_TRACE, 0xFFFF9100, 0xFFFFD54F, 5)
        add("sp_mg_04", LocationId.SPACE, "Юстировка плазменной катушки", "Зажмите палец и удерживайте шкалу в зелёной зоне", MinigameArchetype.PULSE_HOLD, 0xFFD500F9, 0xFF00E5FF, 4)
        add("sp_mg_05", LocationId.SPACE, "Полировка линзы телескопа", "Трите экран пальцем, чтобы очистить звёздную пыль", MinigameArchetype.WIPE_SURFACE, 0xFF40C4FF, 0xFFE040FB, 7)
        add("sp_mg_06", LocationId.SPACE, "Сварка микротрещин дисплея", "Проведите плазменный шов через все узлы трещины", MinigameArchetype.WELD_TRACE, 0xFF00E676, 0xFF00E5FF, 6)
        add("sp_mg_07", LocationId.SPACE, "Синхронизация гиро-колец", "Вращайте луч пальцем и совместите его с зелёной меткой", MinigameArchetype.DIAL_ALIGN, 0xFFFFD54F, 0xFF00E5FF, 5)
        add("sp_mg_08", LocationId.SPACE, "Зачистка грави-пазов", "Тапайте по кристаллам нагара, чтобы сбить их", MinigameArchetype.CHIP_CRUST, 0xFFFF6D00, 0xFFFFAB40, 6)
        add("sp_mg_09", LocationId.SPACE, "Крио-закалка крио-контура", "Нагрейте сплав до оранжевой зоны и отпустите палец", MinigameArchetype.THERMAL_TEMPER, 0xFF80D8FF, 0xFFFF9100, 5)
        add("sp_mg_10", LocationId.SPACE, "Магнитная сборка нейро-ядра", "Перетащите парящие фрагменты в центральное кольцо", MinigameArchetype.MAGNETIC_LEVITATE, 0xFFFF4081, 0xFF00E5FF, 4)
        add("sp_mg_11", LocationId.SPACE, "Ультразвук солевых фильтров", "Зажмите палец на пузырях осадка, чтобы растворить их", MinigameArchetype.SONIC_DISSOLVE, 0xFF64FFDA, 0xFF18FFFF, 4)
        add("sp_mg_12", LocationId.SPACE, "Термо-закалка форсунки резака", "Удерживайте палец до оранжевой зоны и отпустите", MinigameArchetype.THERMAL_TEMPER, 0xFFFF3D00, 0xFFFFD740, 5)
        add("sp_mg_13", LocationId.SPACE, "Перепайка шлейфа консоли", "Поочерёдно замыкайте подсвеченные контакты платы", MinigameArchetype.NODE_SEQUENCE, 0xFF7C4DFF, 0xFF00E5FF, 5)
        add("sp_mg_14", LocationId.SPACE, "Балансировка голо-иглы", "Поверните луч пальцем точно на контрольную точку", MinigameArchetype.DIAL_ALIGN, 0xFFE040FB, 0xFFFFD54F, 4)
        add("sp_mg_15", LocationId.SPACE, "Снятие магнитного нагара", "Сбивайте куски окалины быстрыми нажатиями", MinigameArchetype.CHIP_CRUST, 0xFFFF9E80, 0xFF00E5FF, 7)
        add("sp_mg_16", LocationId.SPACE, "Магнитная центровка деки", "Стяните парящие пластины корпуса в центр захвата", MinigameArchetype.MAGNETIC_LEVITATE, 0xFF00E5FF, 0xFFE040FB, 4)
        add("sp_mg_17", LocationId.SPACE, "Ультразвук визора шлема", "Удерживайте излучатель на пузырях копоти до распада", MinigameArchetype.SONIC_DISSOLVE, 0xFF76FF03, 0xFF00E5FF, 4)
        add("sp_mg_18", LocationId.SPACE, "Юстировка орбит Земли", "Совместите вектор проекции с маркером орбиты", MinigameArchetype.DIAL_ALIGN, 0xFF00B0FF, 0xFF69F0AE, 5)
        add("sp_mg_19", LocationId.SPACE, "Фокусировка призмы луча", "Зажмите палец и держите луч в зелёной зоне накачки", MinigameArchetype.PULSE_HOLD, 0xFF18FFFF, 0xFFD500F9, 4)
        add("sp_mg_20", LocationId.SPACE, "Стабилизация варп-матрицы", "Активируйте все 7 контуров гипер-ядра по порядку", MinigameArchetype.NODE_SEQUENCE, 0xFFFFD54F, 0xFFFF4081, 7)
        add("sp_mg_21", LocationId.SPACE, "Термо-отжиг сопла турбины", "Разогрейте металл до пика и отпустите для закалки", MinigameArchetype.THERMAL_TEMPER, 0xFFFF6E40, 0xFFFFD740, 6)
        add("sp_mg_22", LocationId.SPACE, "Полировка марсианской меди", "Водите пальцем по корпусу до полного очищения", MinigameArchetype.WIPE_SURFACE, 0xFFFFAB40, 0xFFFFD54F, 6)
        add("sp_mg_23", LocationId.SPACE, "Стерилизация нано-капсул", "Растворите ультразвуком капсулы космической слизи", MinigameArchetype.SONIC_DISSOLVE, 0xFF69F0AE, 0xFF00E5FF, 4)
        add("sp_mg_24", LocationId.SPACE, "Грави-сборка гироскопа дроида", "Перетяните магнитные кольца в центральный узел", MinigameArchetype.MAGNETIC_LEVITATE, 0xFF00E5FF, 0xFF76FF03, 4)

        // === ГЛУБИНЫ (24) ===
        add("sea_mg_01", LocationId.SEA, "Юстировка лимба секстанта", "Поверните луч пальцем и совместите с меткой горизонта", MinigameArchetype.DIAL_ALIGN, 0xFF18FFFF, 0xFFFFD54F, 5)
        add("sea_mg_02", LocationId.SEA, "Реставрация античной амфоры", "Проведите шов коралловой смолой по всем узлам трещины", MinigameArchetype.WELD_TRACE, 0xFFFFAB40, 0xFF18FFFF, 5)
        add("sea_mg_03", LocationId.SEA, "Размагничивание стрелки", "Выведите стрелку компаса точно на контрольный маркер", MinigameArchetype.DIAL_ALIGN, 0xFF00E5FF, 0xFF69F0AE, 4)
        add("sea_mg_04", LocationId.SEA, "Скол ракушек с медного шлема", "Нажимайте на ракушки, чтобы сбить их со стекла", MinigameArchetype.CHIP_CRUST, 0xFFFF8A65, 0xFF18FFFF, 7)
        add("sea_mg_05", LocationId.SEA, "Вскрытие и переборка замка", "Прожимайте подсвеченные штифты замка по очереди", MinigameArchetype.NODE_SEQUENCE, 0xFFFFD54F, 0xFF00B0FF, 6)
        add("sea_mg_06", LocationId.SEA, "Пробуждение зубцов Посейдона", "Удерживайте палец, чтобы держать био-ток в зелёной зоне", MinigameArchetype.PULSE_HOLD, 0xFF00E5FF, 0xFF76FF03, 5)
        add("sea_mg_07", LocationId.SEA, "Кавитация соляной плёнки", "Удерживайте сонар на пузырях соли до их растворения", MinigameArchetype.SONIC_DISSOLVE, 0xFF80D8FF, 0xFF18FFFF, 4)
        add("sea_mg_08", LocationId.SEA, "Магнитная сборка кристалла", "Перетащите осколки Атлантиды в магнитный центр", MinigameArchetype.MAGNETIC_LEVITATE, 0xFF00E5FF, 0xFFE040FB, 4)
        add("sea_mg_09", LocationId.SEA, "Очистка корабельной рынды", "Водите пальцем по экрану, снимая зелёную патину", MinigameArchetype.WIPE_SURFACE, 0xFFFFD54F, 0xFF64FFDA, 6)
        add("sea_mg_10", LocationId.SEA, "Расчистка сургуча бутылки", "Тапайте по солевому панцирю, чтобы расколоть его", MinigameArchetype.CHIP_CRUST, 0xFF40C4FF, 0xFFFFD54F, 5)
        add("sea_mg_11", LocationId.SEA, "Вулканическая закалка короны", "Разогрейте золото до оранжевой зоны и отпустите", MinigameArchetype.THERMAL_TEMPER, 0xFFFFD740, 0xFFFF6D00, 6)
        add("sea_mg_12", LocationId.SEA, "Сброс давления манометра", "Зажмите палец и держите давление в зелёном секторе", MinigameArchetype.PULSE_HOLD, 0xFF00B0FF, 0xFF69F0AE, 4)
        add("sea_mg_13", LocationId.SEA, "Зачистка лап якоря от ржавчины", "Сбивайте куски ржавчины нажатиями по кристаллу", MinigameArchetype.CHIP_CRUST, 0xFFFF7043, 0xFF00E5FF, 7)
        add("sea_mg_14", LocationId.SEA, "Ультразвук раковины тритона", "Зажмите палец на пузырях ила, чтобы очистить перламутр", MinigameArchetype.SONIC_DISSOLVE, 0xFFFF80AB, 0xFF18FFFF, 4)
        add("sea_mg_15", LocationId.SEA, "Завод морского хронометра", "Поверните стрелку пальцем на контрольную отметку", MinigameArchetype.DIAL_ALIGN, 0xFFFFD54F, 0xFF00E5FF, 5)
        add("sea_mg_16", LocationId.SEA, "Перепайка био-фонаря", "Поочерёдно замкните узлы цепи питания фонаря", MinigameArchetype.NODE_SEQUENCE, 0xFF76FF03, 0xFF00E5FF, 5)
        add("sea_mg_17", LocationId.SEA, "Шлифовка древнего янтаря", "Полируйте янтарь движениями пальца до чистоты", MinigameArchetype.WIPE_SURFACE, 0xFFFFAB40, 0xFFFFD54F, 6)
        add("sea_mg_18", LocationId.SEA, "Закалка адмиральской сабли", "Нагрейте клинок до оранжевой шкалы и отпустите в воду", MinigameArchetype.THERMAL_TEMPER, 0xFF18FFFF, 0xFFFF9100, 5)
        add("sea_mg_19", LocationId.SEA, "Настройка частоты эхолота", "Удерживайте палец, ловя импульс в зелёной зоне", MinigameArchetype.PULSE_HOLD, 0xFF00E676, 0xFF18FFFF, 4)
        add("sea_mg_20", LocationId.SEA, "Сонар-очистка жемчужины", "Растворите ультразвуком наросты тины на жемчужине", MinigameArchetype.SONIC_DISSOLVE, 0xFFE040FB, 0xFF80D8FF, 4)
        add("sea_mg_21", LocationId.SEA, "Магнитная сборка штурвала", "Стяните рукояти галеона в центральную втулку", MinigameArchetype.MAGNETIC_LEVITATE, 0xFFFFB74D, 0xFF18FFFF, 4)
        add("sea_mg_22", LocationId.SEA, "Совмещение колец астролябии", "Выставьте луч астролябии точно по звёздной метке", MinigameArchetype.DIAL_ALIGN, 0xFFFFD54F, 0xFF40C4FF, 5)
        add("sea_mg_23", LocationId.SEA, "Магнитный поиск деталей гарпуна", "Перетащите стальные детали в магнитный уловитель", MinigameArchetype.MAGNETIC_LEVITATE, 0xFFFF6E40, 0xFF18FFFF, 4)
        add("sea_mg_24", LocationId.SEA, "Гидротермальная спайка плиты", "Прогрейте рунный шов до пика и закалите его", MinigameArchetype.THERMAL_TEMPER, 0xFF00E5FF, 0xFFFFD54F, 6)

        // === ЗИМА (10) ===
        add("win_mg_01", LocationId.WINTER, "Запайка хрустального купола", "Ведите палец по трещине купола через все точки", MinigameArchetype.WELD_TRACE, 0xFF80D8FF, 0xFFFFD54F, 5)
        add("win_mg_02", LocationId.WINTER, "Выставление стрелок на 23:55", "Поверните стрелку пальцем к контрольной метке", MinigameArchetype.DIAL_ALIGN, 0xFFFFD54F, 0xFF80D8FF, 5)
        add("win_mg_03", LocationId.WINTER, "Сборка шестерёнок Щелкунчика", "Активируйте узлы механизма по очереди", MinigameArchetype.NODE_SEQUENCE, 0xFFFF5252, 0xFFFFD54F, 6)
        add("win_mg_04", LocationId.WINTER, "Растопка наледи на фонаре", "Расколите кристаллы льда нажатиями по ним", MinigameArchetype.CHIP_CRUST, 0xFF40C4FF, 0xFFFFAB40, 6)
        add("win_mg_05", LocationId.WINTER, "Настройка валика шкатулки", "Зажмите палец и держите шкалу в зелёной зоне", MinigameArchetype.PULSE_HOLD, 0xFFE040FB, 0xFFFFD54F, 4)
        add("win_mg_06", LocationId.WINTER, "Полировка колокольчика Санты", "Сотрите иней и снежную пудру движениями пальца", MinigameArchetype.WIPE_SURFACE, 0xFFFFD740, 0xFF80D8FF, 5)
        add("win_mg_07", LocationId.WINTER, "Спайка граней скипетра Мороза", "Скрепите кристалл, проведя линию по узлам", MinigameArchetype.WELD_TRACE, 0xFF00E5FF, 0xFFFFFFFF, 5)
        add("win_mg_08", LocationId.WINTER, "Очистка купола дирижабля", "Протрите замёрзшее стекло, водя пальцем по полю", MinigameArchetype.WIPE_SURFACE, 0xFF80D8FF, 0xFFFF80AB, 6)
        add("win_mg_09", LocationId.WINTER, "Прогрев клапана термоса", "Удерживайте палец, чтобы держать нагрев в зелёном окне", MinigameArchetype.PULSE_HOLD, 0xFFFF6E40, 0xFFFFD54F, 4)
        add("win_mg_10", LocationId.WINTER, "Наведение на Северное сияние", "Совместите вектор компаса с контрольной точкой", MinigameArchetype.DIAL_ALIGN, 0xFF69F0AE, 0xFF80D8FF, 6)
    }

    fun archetypesForDamage(damageType: DamageType): Set<MinigameArchetype> = when (damageType) {
        DamageType.DUST -> setOf(MinigameArchetype.WIPE_SURFACE, MinigameArchetype.CHIP_CRUST)
        DamageType.RUST -> setOf(MinigameArchetype.CHIP_CRUST, MinigameArchetype.WIPE_SURFACE, MinigameArchetype.THERMAL_TEMPER)
        DamageType.WIRING -> setOf(MinigameArchetype.WELD_TRACE, MinigameArchetype.NODE_SEQUENCE, MinigameArchetype.PULSE_HOLD)
        DamageType.CRACK -> setOf(MinigameArchetype.WELD_TRACE, MinigameArchetype.CHIP_CRUST, MinigameArchetype.THERMAL_TEMPER)
        DamageType.CALIB -> setOf(MinigameArchetype.DIAL_ALIGN, MinigameArchetype.PULSE_HOLD, MinigameArchetype.NODE_SEQUENCE)
        DamageType.MECH -> setOf(MinigameArchetype.NODE_SEQUENCE, MinigameArchetype.DIAL_ALIGN, MinigameArchetype.CHIP_CRUST)
        DamageType.CHEM -> setOf(MinigameArchetype.WIPE_SURFACE, MinigameArchetype.SONIC_DISSOLVE, MinigameArchetype.PULSE_HOLD)
        DamageType.ENERGY -> setOf(MinigameArchetype.PULSE_HOLD, MinigameArchetype.NODE_SEQUENCE, MinigameArchetype.DIAL_ALIGN)
        DamageType.THERMAL -> setOf(MinigameArchetype.THERMAL_TEMPER, MinigameArchetype.PULSE_HOLD, MinigameArchetype.WELD_TRACE)
        DamageType.MAGNETIC -> setOf(MinigameArchetype.MAGNETIC_LEVITATE, MinigameArchetype.DIAL_ALIGN, MinigameArchetype.NODE_SEQUENCE)
        DamageType.ULTRASONIC -> setOf(MinigameArchetype.SONIC_DISSOLVE, MinigameArchetype.WIPE_SURFACE, MinigameArchetype.PULSE_HOLD)
    }

    fun forArtifact(
        artifact: ArtifactSpec,
        activeDamage: DamageType = artifact.primaryDamage,
        prefs: GamePrefsStorage? = null
    ): ArtifactMinigameSpec {
        val signature = "${artifact.id}_${activeDamage.name}"
        if (signature == lastPickedSignature && lastPickedSpec != null) {
            return lastPickedSpec!!
        }

        val recent = buildList {
            if (prefs != null) addAll(prefs.recentMinigameIds)
            addAll(sessionRecentIds)
        }.takeLast(5)

        val allowedArchetypes = archetypesForDamage(activeDamage)
        val locationPool = specs.values.filter { it.locationId == artifact.locationId }
            .ifEmpty { specs.values.toList() }

        val strictNonRecent = locationPool.filter {
            it.archetype in allowedArchetypes && it.id !in recent
        }
        val crossLocNonRecent = specs.values.filter {
            it.archetype in allowedArchetypes && it.id !in recent
        }
        val locationNonRecent = locationPool.filter { it.id !in recent }

        val candidatePool = when {
            strictNonRecent.isNotEmpty() -> strictNonRecent
            crossLocNonRecent.isNotEmpty() -> crossLocNonRecent
            locationNonRecent.isNotEmpty() -> locationNonRecent
            else -> locationPool
        }

        val chosen = candidatePool.random()

        if (sessionRecentIds.size >= 5) sessionRecentIds.removeFirst()
        sessionRecentIds.addLast(chosen.id)

        lastPickedSignature = signature
        lastPickedSpec = chosen
        return chosen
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

    LaunchedEffect(spec.id) {
        runCatching {
            val storage = GamePrefsStorage(context)
            val current = storage.recentMinigameIds
            if (current.lastOrNull() != spec.id) {
                storage.recentMinigameIds = (current.filterNot { it == spec.id } + spec.id).takeLast(5)
            }
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxWidth()
            .shadow(10.dp, RoundedCornerShape(18.dp))
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0E172C).copy(alpha = 0.94f), Color(0xFF070C18).copy(alpha = 0.96f))
                )
            )
            .border(1.5.dp, spec.accentColor.copy(alpha = 0.65f), RoundedCornerShape(18.dp))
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
                letterSpacing = 0.4.sp,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(spec.accentColor.copy(alpha = 0.22f))
                    .border(1.dp, spec.accentColor.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = spec.archetype.badge,
                    color = spec.accentColor,
                    fontWeight = FontWeight.Black,
                    fontSize = 10.sp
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
                .background(spec.accentColor.copy(alpha = 0.14f))
                .border(1.dp, spec.accentColor.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(spec.accentColor.copy(alpha = 0.25f))
            ) {
                Text(text = spec.archetype.icon, fontSize = 15.sp)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "ЧТО ДЕЛАТЬ:",
                    color = spec.accentColor,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.7.sp
                )
                Text(
                    text = spec.actionPrompt,
                    color = Color.White,
                    fontSize = 13.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        when (spec.archetype) {
            MinigameArchetype.WIPE_SURFACE -> WipeSurfaceCanvas(spec, speed, onProgressDelta)
            MinigameArchetype.WELD_TRACE -> WeldTraceCanvas(spec, speed, onProgressDelta)
            MinigameArchetype.CHIP_CRUST -> ChipCrustCanvas(spec, speed, onProgressDelta)
            MinigameArchetype.DIAL_ALIGN -> DialAlignCanvas(spec, speed, onProgressDelta)
            MinigameArchetype.PULSE_HOLD -> PulseHoldCanvas(spec, speed, onProgressDelta)
            MinigameArchetype.NODE_SEQUENCE -> NodeSequenceCanvas(spec, speed, onProgressDelta)
            MinigameArchetype.THERMAL_TEMPER -> ThermalTemperCanvas(spec, speed, onProgressDelta)
            MinigameArchetype.MAGNETIC_LEVITATE -> MagneticLevitateCanvas(spec, speed, onProgressDelta)
            MinigameArchetype.SONIC_DISSOLVE -> SonicDissolveCanvas(spec, speed, onProgressDelta)
        }
    }
}

@Composable
private fun WipeSurfaceCanvas(
    spec: ArtifactMinigameSpec,
    speed: Float,
    onProgressDelta: (Float) -> Unit
) {
    val spots = remember(spec.id) {
        val rnd = Random(spec.id.hashCode())
        mutableStateListOf<Offset>().apply {
            repeat(spec.nodeCount + 4) {
                add(Offset(0.18f + rnd.nextFloat() * 0.64f, 0.22f + rnd.nextFloat() * 0.56f))
            }
        }
    }
    var brushPos by remember(spec.id) { mutableStateOf<Offset?>(null) }
    val deltaCallback by rememberUpdatedState(onProgressDelta)
    val haptic = LocalHapticFeedback.current

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(132.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF0A1122))
            .border(1.dp, spec.accentColor.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
            .pointerInput(spec.id, speed) {
                detectDragGestures(
                    onDragEnd = { brushPos = null },
                    onDragCancel = { brushPos = null }
                ) { change, dragAmount ->
                    change.consume()
                    brushPos = change.position
                    val dist = hypot(dragAmount.x, dragAmount.y)
                    if (dist > 2f) {
                        val nx = change.position.x / size.width.coerceAtLeast(1)
                        val ny = change.position.y / size.height.coerceAtLeast(1)
                        val hitIdx = spots.indexOfFirst { hypot(it.x - nx, it.y - ny) < 0.14f }
                        if (hitIdx >= 0) {
                            spots.removeAt(hitIdx)
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            deltaCallback(0.12f * speed)
                        } else {
                            deltaCallback((dist / 1600f) * speed)
                        }
                    }
                }
            }
    ) {
        drawCyberGrid(spec.accentColor, alpha = 0.06f)
        drawCircle(
            brush = Brush.radialGradient(listOf(spec.accentColor.copy(alpha = 0.22f), Color.Transparent)),
            radius = size.minDimension * 0.46f
        )
        spots.forEach { p ->
            val c = Offset(p.x * size.width, p.y * size.height)
            drawCircle(spec.secondaryColor.copy(alpha = 0.48f), radius = 20.dp.toPx(), center = c)
            drawCircle(Color.White.copy(alpha = 0.38f), radius = 9.dp.toPx(), center = c)
        }
        brushPos?.let {
            drawCircle(spec.accentColor.copy(alpha = 0.55f), radius = 24.dp.toPx(), center = it, style = Stroke(width = 3.dp.toPx()))
        }
    }
}

@Composable
private fun WeldTraceCanvas(
    spec: ArtifactMinigameSpec,
    speed: Float,
    onProgressDelta: (Float) -> Unit
) {
    val checkpoints = remember(spec.id) {
        val rnd = Random(spec.id.hashCode())
        val count = spec.nodeCount.coerceIn(4, 7)
        (0 until count).map { i ->
            val t = i.toFloat() / (count - 1).coerceAtLeast(1)
            val x = 0.14f + t * 0.72f
            val y = 0.5f + sin(t * PI * 2.0 + rnd.nextDouble()).toFloat() * 0.26f
            Offset(x, y)
        }
    }
    var weldedIndex by remember(spec.id) { mutableIntStateOf(0) }
    var sparkPos by remember(spec.id) { mutableStateOf<Offset?>(null) }
    val deltaCallback by rememberUpdatedState(onProgressDelta)
    val haptic = LocalHapticFeedback.current

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(132.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF0A1122))
            .border(1.dp, spec.accentColor.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
            .pointerInput(spec.id, speed) {
                detectDragGestures(
                    onDragEnd = { sparkPos = null },
                    onDragCancel = { sparkPos = null }
                ) { change, _ ->
                    change.consume()
                    sparkPos = change.position
                    val nx = change.position.x / size.width.coerceAtLeast(1)
                    val ny = change.position.y / size.height.coerceAtLeast(1)
                    val target = checkpoints.getOrNull(weldedIndex)
                    if (target != null && hypot(target.x - nx, target.y - ny) < 0.14f) {
                        weldedIndex = (weldedIndex + 1) % checkpoints.size
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        deltaCallback(0.18f * speed)
                    }
                }
            }
    ) {
        drawCyberGrid(spec.accentColor, alpha = 0.06f)
        for (i in 0 until checkpoints.size - 1) {
            val a = Offset(checkpoints[i].x * size.width, checkpoints[i].y * size.height)
            val b = Offset(checkpoints[i + 1].x * size.width, checkpoints[i + 1].y * size.height)
            val done = i < weldedIndex
            drawLine(
                color = if (done) spec.accentColor else Color(0xFF455A64),
                start = a,
                end = b,
                strokeWidth = if (done) 7.dp.toPx() else 3.5.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
        checkpoints.forEachIndexed { idx, p ->
            val c = Offset(p.x * size.width, p.y * size.height)
            val isNext = idx == weldedIndex
            drawCircle(
                color = if (isNext) spec.secondaryColor else spec.accentColor.copy(alpha = 0.6f),
                radius = if (isNext) 14.dp.toPx() else 7.dp.toPx(),
                center = c
            )
            if (isNext) {
                drawCircle(Color.White, radius = 5.dp.toPx(), center = c)
            }
        }
        sparkPos?.let {
            drawCircle(Color(0xFFFFEA00), radius = 11.dp.toPx(), center = it)
        }
    }
}

@Composable
private fun ChipCrustCanvas(
    spec: ArtifactMinigameSpec,
    speed: Float,
    onProgressDelta: (Float) -> Unit
) {
    val shards = remember(spec.id) {
        val rnd = Random(spec.id.hashCode())
        mutableStateListOf<Offset>().apply {
            repeat(spec.nodeCount + 2) {
                add(Offset(0.16f + rnd.nextFloat() * 0.68f, 0.22f + rnd.nextFloat() * 0.56f))
            }
        }
    }
    val deltaCallback by rememberUpdatedState(onProgressDelta)
    val haptic = LocalHapticFeedback.current

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(132.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF0A1122))
            .border(1.dp, spec.accentColor.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
            .pointerInput(spec.id, speed) {
                detectTapGestures { tap ->
                    val nx = tap.x / size.width.coerceAtLeast(1)
                    val ny = tap.y / size.height.coerceAtLeast(1)
                    val hit = shards.indexOfFirst { hypot(it.x - nx, it.y - ny) < 0.16f }
                    if (hit >= 0) {
                        shards.removeAt(hit)
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        deltaCallback(0.16f * speed)
                        if (shards.isEmpty()) {
                            val rnd = Random(System.nanoTime())
                            repeat(spec.nodeCount) {
                                shards.add(Offset(0.18f + rnd.nextFloat() * 0.64f, 0.24f + rnd.nextFloat() * 0.52f))
                            }
                        }
                    }
                }
            }
    ) {
        drawCyberGrid(spec.accentColor, alpha = 0.06f)
        shards.forEach { p ->
            val c = Offset(p.x * size.width, p.y * size.height)
            val r = 17.dp.toPx()
            val poly = Path().apply {
                moveTo(c.x, c.y - r)
                lineTo(c.x + r, c.y)
                lineTo(c.x, c.y + r)
                lineTo(c.x - r, c.y)
                close()
            }
            drawPath(poly, color = spec.accentColor.copy(alpha = 0.82f))
            drawPath(poly, color = Color.White.copy(alpha = 0.7f), style = Stroke(width = 2.dp.toPx()))
        }
    }
}

@Composable
private fun DialAlignCanvas(
    spec: ArtifactMinigameSpec,
    speed: Float,
    onProgressDelta: (Float) -> Unit
) {
    val targetAngle = remember(spec.id) { (Random(spec.id.hashCode()).nextFloat() * 300f) + 30f }
    var currentAngle by remember(spec.id) { mutableFloatStateOf((targetAngle + 140f) % 360f) }
    val deltaCallback by rememberUpdatedState(onProgressDelta)
    val diff = abs(((currentAngle - targetAngle + 540f) % 360f) - 180f)
    val aligned = diff < 22f

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(132.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF0A1122))
            .border(1.dp, if (aligned) Color(0xFF69F0AE) else spec.accentColor.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
            .pointerInput(spec.id, speed) {
                detectDragGestures { change, _ ->
                    change.consume()
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val deg = ((atan2(change.position.y - cy, change.position.x - cx) * 180.0 / PI).toFloat() + 360f) % 360f
                    currentAngle = deg
                    val d = abs(((deg - targetAngle + 540f) % 360f) - 180f)
                    if (d < 22f) {
                        deltaCallback(0.055f * speed)
                    }
                }
            }
    ) {
        drawCyberGrid(spec.accentColor, alpha = 0.06f)
        val radius = size.minDimension * 0.38f
        drawCircle(Color(0xFF1C2842), radius = radius, style = Stroke(width = 9.dp.toPx()))
        val tRad = Math.toRadians(targetAngle.toDouble())
        val tPos = Offset(center.x + cos(tRad).toFloat() * radius, center.y + sin(tRad).toFloat() * radius)
        drawCircle(Color(0xFF69F0AE), radius = 11.dp.toPx(), center = tPos)

        val cRad = Math.toRadians(currentAngle.toDouble())
        val cPos = Offset(center.x + cos(cRad).toFloat() * radius, center.y + sin(cRad).toFloat() * radius)
        val lineColor = if (aligned) Color(0xFF69F0AE) else spec.accentColor
        drawLine(lineColor, center, cPos, strokeWidth = 5.dp.toPx(), cap = StrokeCap.Round)
        drawCircle(lineColor, radius = 11.dp.toPx(), center = cPos)
    }
}

@Composable
private fun PulseHoldCanvas(
    spec: ArtifactMinigameSpec,
    speed: Float,
    onProgressDelta: (Float) -> Unit
) {
    var holding by remember(spec.id) { mutableStateOf(false) }
    var level by remember(spec.id) { mutableFloatStateOf(0.25f) }
    val deltaCallback by rememberUpdatedState(onProgressDelta)
    val inZone = level in 0.52f..0.82f

    LaunchedEffect(spec.id, holding, speed) {
        while (true) {
            delay(32L)
            level = if (holding) (level + 0.028f).coerceAtMost(1f) else (level - 0.022f).coerceAtLeast(0f)
            if (level in 0.52f..0.82f) {
                deltaCallback(0.032f * speed)
            }
        }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .height(132.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF0A1122))
            .border(1.dp, if (inZone) Color(0xFF69F0AE) else spec.accentColor.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
            .pointerInput(spec.id) {
                detectTapGestures(
                    onPress = {
                        holding = true
                        tryAwaitRelease()
                        holding = false
                    }
                )
            }
            .padding(horizontal = 16.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(30.dp)
                    .clip(RoundedCornerShape(9.dp))
            ) {
                drawRect(Color(0xFF1A243B))
                drawRect(
                    color = Color(0xFF00E676).copy(alpha = 0.35f),
                    topLeft = Offset(size.width * 0.52f, 0f),
                    size = Size(size.width * 0.30f, size.height)
                )
                drawRect(
                    color = if (inZone) Color(0xFF00E676) else spec.accentColor,
                    topLeft = Offset.Zero,
                    size = Size(size.width * level, size.height)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = if (inZone) "⚡ ОТЛИЧНО! УДЕРЖИВАЙТЕ В ЗЕЛЁНОЙ ЗОНЕ!" else if (holding) "НАКАЧКА ИМПУЛЬСА..." else "НАЖМИТЕ И УДЕРЖИВАЙТЕ ПАЛЕЦ ЗДЕСЬ",
                color = if (inZone) Color(0xFF69F0AE) else Color.White,
                fontWeight = FontWeight.Black,
                fontSize = 12.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun NodeSequenceCanvas(
    spec: ArtifactMinigameSpec,
    speed: Float,
    onProgressDelta: (Float) -> Unit
) {
    val count = spec.nodeCount.coerceIn(4, 7)
    val points = remember(spec.id) {
        val rnd = Random(spec.id.hashCode())
        (0 until count).map { i ->
            val angle = (2.0 * PI * i / count) - PI / 2.0
            val r = 0.28f + (rnd.nextFloat() * 0.08f)
            Offset(0.5f + cos(angle).toFloat() * r * 1.45f, 0.5f + sin(angle).toFloat() * r)
        }
    }
    var activeStep by remember(spec.id) { mutableIntStateOf(0) }
    val deltaCallback by rememberUpdatedState(onProgressDelta)
    val haptic = LocalHapticFeedback.current

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(132.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF0A1122))
            .border(1.dp, spec.accentColor.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
            .pointerInput(spec.id, speed) {
                detectTapGestures { tap ->
                    val nx = tap.x / size.width.coerceAtLeast(1)
                    val ny = tap.y / size.height.coerceAtLeast(1)
                    val target = points[activeStep]
                    if (hypot(target.x - nx, target.y - ny) < 0.16f) {
                        activeStep = (activeStep + 1) % count
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        deltaCallback((1.05f / count) * speed)
                    }
                }
            }
    ) {
        drawCyberGrid(spec.accentColor, alpha = 0.06f)
        points.forEachIndexed { idx, p ->
            val c = Offset(p.x * size.width, p.y * size.height)
            val isTarget = idx == activeStep
            val isDone = idx < activeStep
            drawCircle(
                color = when {
                    isTarget -> spec.secondaryColor
                    isDone -> spec.accentColor
                    else -> Color(0xFF263238)
                },
                radius = if (isTarget) 17.dp.toPx() else 11.dp.toPx(),
                center = c
            )
            if (isTarget) {
                drawCircle(
                    color = Color.White,
                    radius = 22.dp.toPx(),
                    center = c,
                    style = Stroke(width = 2.5.dp.toPx())
                )
            }
        }
    }
}

@Composable
private fun ThermalTemperCanvas(
    spec: ArtifactMinigameSpec,
    speed: Float,
    onProgressDelta: (Float) -> Unit
) {
    val isSea = spec.locationId == LocationId.SEA
    var heat by remember(spec.id) { mutableFloatStateOf(0.18f) }
    var holding by remember(spec.id) { mutableStateOf(false) }
    var readyToQuench by remember(spec.id) { mutableStateOf(false) }
    val deltaCallback by rememberUpdatedState(onProgressDelta)
    val haptic = LocalHapticFeedback.current

    LaunchedEffect(spec.id, holding, speed) {
        while (true) {
            delay(30L)
            if (holding) {
                heat = (heat + 0.025f).coerceAtMost(1f)
                if (heat >= 0.72f && !readyToQuench) {
                    readyToQuench = true
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
            } else {
                if (readyToQuench) {
                    readyToQuench = false
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    deltaCallback(0.35f * speed)
                }
                heat = (heat - 0.036f).coerceAtLeast(0.1f)
            }
        }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .height(132.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF0A1122))
            .border(
                1.5.dp,
                if (readyToQuench) Color(0xFFFFD54F) else spec.accentColor.copy(alpha = 0.4f),
                RoundedCornerShape(14.dp)
            )
            .pointerInput(spec.id) {
                detectTapGestures(
                    onPress = {
                        holding = true
                        tryAwaitRelease()
                        holding = false
                    }
                )
            }
            .padding(horizontal = 16.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(30.dp)
                    .clip(RoundedCornerShape(9.dp))
            ) {
                drawRect(Color(0xFF1A243B))
                drawRect(
                    color = Color(0xFFFF6D00).copy(alpha = 0.36f),
                    topLeft = Offset(size.width * 0.72f, 0f),
                    size = Size(size.width * 0.28f, size.height)
                )
                drawRect(
                    brush = Brush.horizontalGradient(listOf(Color(0xFF40C4FF), Color(0xFFFF9100), Color(0xFFFFEA00))),
                    topLeft = Offset.Zero,
                    size = Size(size.width * heat, size.height)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = when {
                    readyToQuench -> if (isSea) "💧 ОТПУСТИТЕ ДЛЯ ЗАКАЛКИ В ВОДЕ!" else "❄️ ОТПУСТИТЕ ДЛЯ КРИО-ЗАКАЛКИ!"
                    holding -> "🔥 ПРОГРЕВ СПЛАВА..."
                    else -> "ЗАЖМИТЕ ПАЛЕЦ ДЛЯ НАГРЕВА ДО ОРАНЖЕВОЙ ЗОНЫ"
                },
                color = if (readyToQuench) Color(0xFFFFEA00) else Color.White,
                fontWeight = FontWeight.Black,
                fontSize = 11.5.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun MagneticLevitateCanvas(
    spec: ArtifactMinigameSpec,
    speed: Float,
    onProgressDelta: (Float) -> Unit
) {
    val initialPoints = remember(spec.id) {
        listOf(
            Offset(0.18f, 0.24f),
            Offset(0.82f, 0.24f),
            Offset(0.18f, 0.76f),
            Offset(0.82f, 0.76f)
        )
    }
    val fragments = remember(spec.id) {
        mutableStateListOf<Offset>().apply { addAll(initialPoints) }
    }
    var draggedIndex by remember(spec.id) { mutableIntStateOf(-1) }
    val deltaCallback by rememberUpdatedState(onProgressDelta)
    val haptic = LocalHapticFeedback.current

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(132.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF0A1122))
            .border(1.dp, spec.accentColor.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
            .pointerInput(spec.id, speed) {
                detectDragGestures(
                    onDragStart = { start ->
                        val nx = start.x / size.width.coerceAtLeast(1)
                        val ny = start.y / size.height.coerceAtLeast(1)
                        draggedIndex = fragments.indexOfFirst { hypot(it.x - nx, it.y - ny) < 0.18f }
                    },
                    onDragEnd = { draggedIndex = -1 },
                    onDragCancel = { draggedIndex = -1 }
                ) { change, dragAmount ->
                    change.consume()
                    if (draggedIndex in fragments.indices) {
                        val cur = fragments[draggedIndex]
                        val nextX = (cur.x + dragAmount.x / size.width.coerceAtLeast(1)).coerceIn(0.08f, 0.92f)
                        val nextY = (cur.y + dragAmount.y / size.height.coerceAtLeast(1)).coerceIn(0.12f, 0.88f)
                        fragments[draggedIndex] = Offset(nextX, nextY)

                        if (hypot(nextX - 0.5f, nextY - 0.5f) < 0.16f) {
                            fragments.removeAt(draggedIndex)
                            draggedIndex = -1
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            deltaCallback(0.26f * speed)
                            if (fragments.isEmpty()) {
                                fragments.addAll(initialPoints)
                            }
                        }
                    }
                }
            }
    ) {
        drawCyberGrid(spec.accentColor, alpha = 0.06f)
        drawCircle(color = spec.accentColor.copy(alpha = 0.22f), radius = 26.dp.toPx(), center = center)
        drawCircle(color = spec.accentColor, radius = 26.dp.toPx(), center = center, style = Stroke(width = 2.5.dp.toPx()))

        fragments.forEach { p ->
            val pos = Offset(p.x * size.width, p.y * size.height)
            drawLine(spec.accentColor.copy(alpha = 0.25f), pos, center, strokeWidth = 1.5.dp.toPx())
            drawCircle(spec.secondaryColor, radius = 14.dp.toPx(), center = pos)
            drawCircle(Color.White, radius = 5.dp.toPx(), center = pos)
        }
    }
}

@Composable
private fun SonicDissolveCanvas(
    spec: ArtifactMinigameSpec,
    speed: Float,
    onProgressDelta: (Float) -> Unit
) {
    val initialBubbles = remember(spec.id) {
        listOf(
            Offset(0.24f, 0.48f),
            Offset(0.50f, 0.62f),
            Offset(0.76f, 0.38f)
        )
    }
    val bubbles = remember(spec.id) {
        mutableStateListOf<Offset>().apply { addAll(initialBubbles) }
    }
    var activeIdx by remember(spec.id) { mutableIntStateOf(-1) }
    var dissolveCharge by remember(spec.id) { mutableFloatStateOf(0f) }
    val deltaCallback by rememberUpdatedState(onProgressDelta)
    val haptic = LocalHapticFeedback.current

    LaunchedEffect(spec.id, activeIdx, speed) {
        while (activeIdx in bubbles.indices) {
            delay(28L)
            dissolveCharge += 0.048f
            if (dissolveCharge >= 1f) {
                bubbles.removeAt(activeIdx)
                activeIdx = -1
                dissolveCharge = 0f
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                deltaCallback(0.35f * speed)
                if (bubbles.isEmpty()) {
                    bubbles.addAll(initialBubbles)
                }
            }
        }
    }

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(132.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF0A1122))
            .border(1.dp, spec.accentColor.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
            .pointerInput(spec.id) {
                detectTapGestures(
                    onPress = { tap ->
                        val nx = tap.x / size.width.coerceAtLeast(1)
                        val ny = tap.y / size.height.coerceAtLeast(1)
                        activeIdx = bubbles.indexOfFirst { hypot(it.x - nx, it.y - ny) < 0.18f }
                        dissolveCharge = 0f
                        tryAwaitRelease()
                        activeIdx = -1
                        dissolveCharge = 0f
                    }
                )
            }
    ) {
        drawCyberGrid(spec.accentColor, alpha = 0.06f)
        bubbles.forEachIndexed { idx, p ->
            val c = Offset(p.x * size.width, p.y * size.height)
            val isTarget = idx == activeIdx
            val baseR = 22.dp.toPx() * (if (isTarget) (1f - dissolveCharge * 0.45f) else 1f)
            drawCircle(spec.accentColor.copy(alpha = 0.35f), radius = baseR, center = c)
            drawCircle(spec.secondaryColor, radius = baseR, center = c, style = Stroke(width = 2.5.dp.toPx()))
            if (isTarget) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.7f),
                    radius = baseR + (dissolveCharge * 18.dp.toPx()),
                    center = c,
                    style = Stroke(width = 2.dp.toPx())
                )
            }
        }
    }
}

@Composable
fun ScavengeStealthMinigameDialog(
    node: ScavengeNodeSpec,
    guardTitle: String,
    onSuccess: () -> Unit,
    onCaughtByGuard: () -> Unit,
    onCancel: () -> Unit
) {
    var timeLeft by remember(node.id) { mutableFloatStateOf(node.timeLimitSec) }
    var progress by remember(node.id) { mutableFloatStateOf(0f) }
    var holding by remember(node.id) { mutableStateOf(false) }
    var elapsed by remember(node.id) { mutableFloatStateOf(0f) }
    var finished by remember(node.id) { mutableStateOf(false) }

    val cyclePos = (elapsed % node.guardCycleSec) / node.guardCycleSec
    val guardWatching = cyclePos > 0.65f
    val guardWarning = cyclePos in 0.52f..0.65f

    val statusColor by animateColorAsState(
        targetValue = when {
            guardWatching -> Color(0xFFFF1744)
            guardWarning -> Color(0xFFFFAB00)
            else -> Color(0xFF00E676)
        },
        label = "stealthColor"
    )

    LaunchedEffect(node.id) {
        while (!finished) {
            delay(40L)
            elapsed += 0.04f
            timeLeft = (timeLeft - 0.04f).coerceAtLeast(0f)

            if (holding) {
                if (guardWatching) {
                    finished = true
                    onCaughtByGuard()
                    break
                } else {
                    progress = (progress + 0.014f).coerceAtMost(1f)
                    if (progress >= 1f) {
                        finished = true
                        onSuccess()
                        break
                    }
                }
            }
            if (timeLeft <= 0f && !finished) {
                finished = true
                onCaughtByGuard()
                break
            }
        }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.82f))
            .padding(18.dp)
    ) {
        GlassBevelPanel(
            accentColor = statusColor,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = node.title.uppercase(),
                    color = Color.White,
                    fontWeight = FontWeight.Black,
                    fontSize = 15.sp,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "⏱ %.1fс".format(timeLeft),
                    color = if (timeLeft < 4f) Color(0xFFFF5252) else Color(0xFFFFD54F),
                    fontWeight = FontWeight.Black,
                    fontSize = 15.sp
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF0A1324))
                    .border(1.dp, Color(0xFF00E5FF).copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Text(text = "🕵️", fontSize = 18.sp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "ЗАДАЧА:",
                        color = Color(0xFF00E5FF),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = "${node.taskHint}. Зажимайте кнопку, только пока охрана не смотрит!",
                        color = Color.White,
                        fontSize = 13.sp,
                        lineHeight = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(statusColor.copy(alpha = 0.25f))
                    .border(1.5.dp, statusColor, RoundedCornerShape(12.dp))
                    .padding(10.dp)
            ) {
                Text(
                    text = when {
                        guardWatching -> "🚨 $guardTitle СМОТРИТ СЮДА! ОТПУСТИ!"
                        guardWarning -> "⚠️ Охрана оборачивается... Приготовься замереть!"
                        else -> "👁️ Путь чист! Зажми кнопку взлома!"
                    },
                    color = Color.White,
                    fontWeight = FontWeight.Black,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(18.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF1A233A))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(progress)
                        .background(Brush.horizontalGradient(listOf(Color(0xFF00E5FF), Color(0xFF00E676))))
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        if (holding) Color(0xFF00BFA5) else Color(0xFF1E88E5)
                    )
                    .pointerInput(node.id) {
                        detectTapGestures(
                            onPress = {
                                holding = true
                                tryAwaitRelease()
                                holding = false
                            }
                        )
                    }
            ) {
                Text(
                    text = if (holding) "ВСКРЫВАЕМ ТАЙНИК... (${(progress * 100).roundToInt()}%)" else "ЗАЖМИ И ДЕРЖИ ДЛЯ ПОИСКА",
                    color = Color.White,
                    fontWeight = FontWeight.Black,
                    fontSize = 13.sp
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Отступить со свалки",
                color = Color(0xFF90A4AE),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        finished = true
                        onCancel()
                    }
                    .padding(vertical = 4.dp)
            )
        }
    }
}
