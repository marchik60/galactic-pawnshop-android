package com.marchik60.galacticpawnshop

object GameCatalog {

    // 11 категорий × 3 покупных уровня = 33 покупных инструмента для Космоса
    val spaceTools: List<ToolSpec> = listOf(
        ToolSpec("sp_clean_1", "Старая тряпка", LocationId.SPACE, DamageType.DUST, 1, "tool_clean_1", 120, 0, 38, 1.0f, "ПОРВАНА", "Зашить дырку", "Космо-ветошь. Ресурс на 2–3 артефакта."),
        ToolSpec("sp_clean_2", "Турбо-щётка", LocationId.SPACE, DamageType.DUST, 2, "tool_clean_2", 1100, 4, 85, 1.65f, "ОБЛЫСЕЛА", "Перебить ворс", "Орбитальная щётка. Ресурс на 5–6 вещей."),
        ToolSpec("sp_clean_3", "Пылесос «Вихрь»", LocationId.SPACE, DamageType.DUST, 3, "tool_clean_3", 3400, 22, Int.MAX_VALUE, 2.5f, "", "", "Ионный очиститель. Бесконечная прочность."),

        ToolSpec("sp_rust_1", "Кордщётка", LocationId.SPACE, DamageType.RUST, 1, "tool_rust_1", 200, 0, 38, 1.0f, "ЗАТУПИЛАСЬ", "Заточить зубья", "Сдирает нагар с обшивки. Ресурс на 2–3 вещи."),
        ToolSpec("sp_rust_2", "Шлифмашинка", LocationId.SPACE, DamageType.RUST, 2, "tool_rust_2", 1400, 6, 85, 1.7f, "СТЁРТА", "Сменить диск", "Дисковая шлифовка. Ресурс на 5–6 вещей."),
        ToolSpec("sp_rust_3", "УЗ-скребок", LocationId.SPACE, DamageType.RUST, 3, "tool_rust_3", 4100, 28, Int.MAX_VALUE, 2.6f, "", "", "Ультразвуковой скребок. Бесконечная прочность."),

        ToolSpec("sp_solder_1", "Паяльник 40Вт", LocationId.SPACE, DamageType.WIRING, 1, "tool_solder_1", 260, 0, 40, 1.0f, "ПЕРЕГОРЕЛ", "Заменить жало", "Простой паяльник. Хватает на 2–3 платы."),
        ToolSpec("sp_solder_2", "Паяльная станция", LocationId.SPACE, DamageType.WIRING, 2, "tool_solder_2", 1750, 9, 90, 1.75f, "СБОЙ НАГРЕВА", "Перепаять спираль", "Точный прогрев плат. Ресурс на 5–6 вещей."),
        ToolSpec("sp_solder_3", "Лазер-паяльник", LocationId.SPACE, DamageType.WIRING, 3, "tool_solder_3", 4900, 34, Int.MAX_VALUE, 2.7f, "", "", "Микро-лазер. Бесконечная прочность."),

        ToolSpec("sp_weld_1", "Суперклей", LocationId.SPACE, DamageType.CRACK, 1, "tool_weld_1", 160, 0, 35, 1.0f, "ЗАСОХ", "Прочистить носик", "Схватывает трещины. Хватает на 2–3 вещи."),
        ToolSpec("sp_weld_2", "Инвертор сварки", LocationId.SPACE, DamageType.CRACK, 2, "tool_weld_2", 1950, 11, 85, 1.7f, "НЕТ ЭЛЕКТРОДОВ", "Зарядить катушку", "Надёжная сварка корпуса. Ресурс на 5–6 вещей."),
        ToolSpec("sp_weld_3", "Синтезатор", LocationId.SPACE, DamageType.CRACK, 3, "tool_weld_3", 5400, 38, Int.MAX_VALUE, 2.6f, "", "", "Атомный синтез брони. Бесконечная прочность."),

        ToolSpec("sp_calib_1", "Карманная лупа", LocationId.SPACE, DamageType.CALIB, 1, "tool_calib_1", 220, 0, 40, 1.0f, "ПОЦАРАПАНА", "Отполировать стекло", "Для тонкой настройки. Хватает на 2–3 вещи."),
        ToolSpec("sp_calib_2", "Кварц-калибратор", LocationId.SPACE, DamageType.CALIB, 2, "tool_calib_2", 1600, 8, 90, 1.7f, "РАССТРОЕН", "Настроить камертон", "Резонансная настройка. Ресурс на 5–6 вещей."),
        ToolSpec("sp_calib_3", "Хроно-резонатор", LocationId.SPACE, DamageType.CALIB, 3, "tool_calib_3", 4700, 32, Int.MAX_VALUE, 2.6f, "", "", "Абсолютная точность. Бесконечная прочность."),

        ToolSpec("sp_mech_1", "Гаечный ключ", LocationId.SPACE, DamageType.MECH, 1, "tool_mech_1", 180, 0, 38, 1.0f, "ПОГНУТ", "Выправить губки", "Для болтов и сервоприводов. На 2–3 вещи."),
        ToolSpec("sp_mech_2", "Пневмо-гайковёрт", LocationId.SPACE, DamageType.MECH, 2, "tool_mech_2", 1450, 7, 88, 1.7f, "СБИТ ПАТРОН", "Смазать редуктор", "Быстрая переборка узлов. На 5–6 вещей."),
        ToolSpec("sp_mech_3", "Нано-манипулятор", LocationId.SPACE, DamageType.MECH, 3, "tool_mech_3", 4400, 30, Int.MAX_VALUE, 2.65f, "", "", "Сборка с точностью до микрона. Бесконечная прочность."),

        ToolSpec("sp_chem_1", "Спиртовой спрей", LocationId.SPACE, DamageType.CHEM, 1, "tool_chem_1", 150, 0, 36, 1.0f, "ПУСТОЙ", "Заправить баллон", "Растворяет нагар и споры. На 2–3 вещи."),
        ToolSpec("sp_chem_2", "Плазма-реактор геля", LocationId.SPACE, DamageType.CHEM, 2, "tool_chem_2", 1300, 6, 86, 1.68f, "ЗАБИТА ФОРСУНКА", "Промыть клапан", "Активная хим-очистка. На 5–6 вещей."),
        ToolSpec("sp_chem_3", "Молекулярный душ", LocationId.SPACE, DamageType.CHEM, 3, "tool_chem_3", 3900, 26, Int.MAX_VALUE, 2.55f, "", "", "Мгновенно расщепляет любой налёт. Бесконечная прочность."),

        ToolSpec("sp_energy_1", "Пусковые клеммы", LocationId.SPACE, DamageType.ENERGY, 1, "tool_energy_1", 240, 0, 40, 1.0f, "ОКИСЛИЛИСЬ", "Зачистить зажимы", "Подзарядка малых батарей. На 2–3 вещи."),
        ToolSpec("sp_energy_2", "Ионный бустер", LocationId.SPACE, DamageType.ENERGY, 2, "tool_energy_2", 1800, 10, 90, 1.75f, "РАЗРЯЖЕН", "Прогреть конденсатор", "Стабилизирует энергоядра. На 5–6 вещей."),
        ToolSpec("sp_energy_3", "Реактор Нулевой Точки", LocationId.SPACE, DamageType.ENERGY, 3, "tool_energy_3", 5200, 36, Int.MAX_VALUE, 2.75f, "", "", "Бесконечный источник энергии. Бесконечная прочность."),

        ToolSpec("sp_therm_1", "Промышленный термофен", LocationId.SPACE, DamageType.THERMAL, 1, "tool_sp_therm_1", 230, 0, 40, 1.0f, "ПЕРЕГРЕЛСЯ", "Стравить давление", "Направленный поток горячего воздуха. На 2–3 вещи."),
        ToolSpec("sp_therm_2", "Плазменный индуктор", LocationId.SPACE, DamageType.THERMAL, 2, "tool_sp_therm_2", 1750, 9, 90, 1.75f, "СБОЙ КОНТУРА", "Подать хладагент", "Точечный нагрев и крио-охлаждение. На 5–6 вещей."),
        ToolSpec("sp_therm_3", "Квантовый термосинтезатор", LocationId.SPACE, DamageType.THERMAL, 3, "tool_sp_therm_3", 5100, 35, Int.MAX_VALUE, 2.7f, "", "", "Мгновенная молекулярная закалка. Бесконечная прочность."),

        ToolSpec("sp_mag_1", "Катушечный электромагнит", LocationId.SPACE, DamageType.MAGNETIC, 1, "tool_sp_mag_1", 250, 0, 40, 1.0f, "СБИТА ПОЛЯРНОСТЬ", "Выровнять катушки", "Стягивает металлические фрагменты. На 2–3 вещи."),
        ToolSpec("sp_mag_2", "Грави-стабилизатор", LocationId.SPACE, DamageType.MAGNETIC, 2, "tool_sp_mag_2", 1850, 10, 90, 1.75f, "РАССИНХРОН", "Сбалансировать поле", "Удерживает детали в невесомости. На 5–6 вещей."),
        ToolSpec("sp_mag_3", "Сингулярный манипулятор", LocationId.SPACE, DamageType.MAGNETIC, 3, "tool_sp_mag_3", 5300, 37, Int.MAX_VALUE, 2.75f, "", "", "Поле мини-сингулярности. Бесконечная прочность."),

        ToolSpec("sp_sonic_1", "Ультразвуковой скребок", LocationId.SPACE, DamageType.ULTRASONIC, 1, "tool_sp_sonic_1", 210, 0, 38, 1.0f, "СБИТА ЧАСТОТА", "Подстроить волну", "Вибро-импульсы против нагара. На 2–3 вещи."),
        ToolSpec("sp_sonic_2", "Соно-диффузор с наногелем", LocationId.SPACE, DamageType.ULTRASONIC, 2, "tool_sp_sonic_2", 1650, 8, 88, 1.72f, "РЕЗОНАНС СБИТ", "Калибровать излучатель", "Растворяет микроосадок без следа. На 5–6 вещей."),
        ToolSpec("sp_sonic_3", "Гармонический излучатель", LocationId.SPACE, DamageType.ULTRASONIC, 3, "tool_sp_sonic_3", 4950, 34, Int.MAX_VALUE, 2.68f, "", "", "Квантовый акустический резонанс. Бесконечная прочность.")
    )

    // 11 категорий × 3 покупных уровня = 33 покупных инструмента для Глубин
    val seaTools: List<ToolSpec> = listOf(
        ToolSpec("sea_clean_1", "Морская губка", LocationId.SEA, DamageType.DUST, 1, "tool_sea_clean_1", 140, 0, 38, 1.0f, "ПОРВАНА", "Промыть губку", "Натуральная губка от ила. Хватает на 2–3 вещи."),
        ToolSpec("sea_clean_2", "Турбо-ёрш", LocationId.SEA, DamageType.DUST, 2, "tool_sea_clean_2", 1200, 5, 85, 1.65f, "ЗАБИТ ТИНОЙ", "Очистить лопасти", "Подводная щётка. Ресурс на 5–6 вещей."),
        ToolSpec("sea_clean_3", "Гидро-вихрь", LocationId.SEA, DamageType.DUST, 3, "tool_sea_clean_3", 3600, 24, Int.MAX_VALUE, 2.5f, "", "", "Водомёт высокого давления. Бесконечная прочность."),

        ToolSpec("sea_rust_1", "Устричный нож", LocationId.SEA, DamageType.RUST, 1, "tool_sea_rust_1", 220, 0, 38, 1.0f, "ЗАТУПИЛСЯ", "Наточить клинок", "Сбивает ракушки и ржавчину. На 2–3 вещи."),
        ToolSpec("sea_rust_2", "Пневмо-шабер", LocationId.SEA, DamageType.RUST, 2, "tool_sea_rust_2", 1500, 7, 85, 1.7f, "ТРАВИТ ВОЗДУХ", "Сменить манжету", "Подводная шлифовка. Ресурс на 5–6 вещей."),
        ToolSpec("sea_rust_3", "Соник Атлантиды", LocationId.SEA, DamageType.RUST, 3, "tool_sea_rust_3", 4300, 29, Int.MAX_VALUE, 2.6f, "", "", "Ультразвук древних. Бесконечная прочность."),

        ToolSpec("sea_solder_1", "Гермо-паяльник", LocationId.SEA, DamageType.WIRING, 1, "tool_sea_solder_1", 280, 0, 40, 1.0f, "ПРОБИТ ИЗОЛЯТОР", "Заменить жало", "Паяльник для сырых контактов. На 2–3 вещи."),
        ToolSpec("sea_solder_2", "Пост батискафа", LocationId.SEA, DamageType.WIRING, 2, "tool_sea_solder_2", 1850, 10, 90, 1.75f, "СКАЧОК ТОКА", "Перепаять реле", "Импульсная станция. Ресурс на 5–6 вещей."),
        ToolSpec("sea_solder_3", "Трезубец-дуга", LocationId.SEA, DamageType.WIRING, 3, "tool_sea_solder_3", 5100, 35, Int.MAX_VALUE, 2.7f, "", "", "Плазменная дуга глубин. Бесконечная прочность."),

        ToolSpec("sea_weld_1", "Коралловый клей", LocationId.SEA, DamageType.CRACK, 1, "tool_sea_weld_1", 180, 0, 35, 1.0f, "ЗАТВЕРДЕЛ", "Пробить тюбик", "Водостойкая смола. Хватает на 2–3 вещи."),
        ToolSpec("sea_weld_2", "Подводный резак", LocationId.SEA, DamageType.CRACK, 2, "tool_sea_weld_2", 2050, 12, 85, 1.7f, "НЕТ КИСЛОРОДА", "Заправить баллон", "Кислородно-дуговая сварка. Ресурс на 5–6 вещей."),
        ToolSpec("sea_weld_3", "Синтезатор жемчуга", LocationId.SEA, DamageType.CRACK, 3, "tool_sea_weld_3", 5600, 40, Int.MAX_VALUE, 2.6f, "", "", "Восстанавливает металл и фарфор. Бесконечная прочность."),

        ToolSpec("sea_calib_1", "Подзорная линза", LocationId.SEA, DamageType.CALIB, 1, "tool_sea_calib_1", 240, 0, 40, 1.0f, "ЗАПОТЕЛА", "Протереть оптику", "Для калибровки компасов. На 2–3 вещи."),
        ToolSpec("sea_calib_2", "Астролябия-тюнер", LocationId.SEA, DamageType.CALIB, 2, "tool_sea_calib_2", 1700, 9, 90, 1.7f, "СБИТА ШКАЛА", "Выставить меридиан", "Морской калибратор. Ресурс на 5–6 вещей."),
        ToolSpec("sea_calib_3", "Эхо-сфера Бездны", LocationId.SEA, DamageType.CALIB, 3, "tool_sea_calib_3", 4900, 33, Int.MAX_VALUE, 2.6f, "", "", "Сонарная точность. Бесконечная прочность."),

        ToolSpec("sea_mech_1", "Боцманский ключ", LocationId.SEA, DamageType.MECH, 1, "tool_sea_mech_1", 200, 0, 38, 1.0f, "ЗАРЖАВЕЛ", "Смазать шарнир", "Откручивает закисшие гайки. На 2–3 вещи."),
        ToolSpec("sea_mech_2", "Гидро-трещотка", LocationId.SEA, DamageType.MECH, 2, "tool_sea_mech_2", 1550, 8, 88, 1.7f, "СОРВАН ХРАПОВИК", "Перебрать шестерни", "Подводный редуктор. На 5–6 вещей."),
        ToolSpec("sea_mech_3", "Меха-клешня Краба", LocationId.SEA, DamageType.MECH, 3, "tool_sea_mech_3", 4600, 31, Int.MAX_VALUE, 2.65f, "", "", "Ювелирная сила глубин. Бесконечная прочность."),

        ToolSpec("sea_chem_1", "Уксусный отвар", LocationId.SEA, DamageType.CHEM, 1, "tool_sea_chem_1", 170, 0, 36, 1.0f, "ВЫДОХСЯ", "Смешать реагент", "Снимает солевой камень. На 2–3 вещи."),
        ToolSpec("sea_chem_2", "Био-растворитель", LocationId.SEA, DamageType.CHEM, 2, "tool_sea_chem_2", 1400, 7, 86, 1.68f, "МУТНЫЙ ОСАДОК", "Профильтровать колбу", "Ферменты глубоководных медуз. На 5–6 вещей."),
        ToolSpec("sea_chem_3", "Эликсир Нептуна", LocationId.SEA, DamageType.CHEM, 3, "tool_sea_chem_3", 4100, 27, Int.MAX_VALUE, 2.55f, "", "", "Бережно очищает древние реликвии. Бесконечная прочность."),

        ToolSpec("sea_energy_1", "Угорь-конденсатор", LocationId.SEA, DamageType.ENERGY, 1, "tool_sea_energy_1", 260, 0, 40, 1.0f, "УСНУЛ", "Дать импульс", "Живой био-зарядник. На 2–3 вещи."),
        ToolSpec("sea_energy_2", "Сонар-генератор", LocationId.SEA, DamageType.ENERGY, 2, "tool_sea_energy_2", 1900, 11, 90, 1.75f, "СБИТ РИТМ", "Настроить катушку", "Пробуждает кристаллы Атлантиды. На 5–6 вещей."),
        ToolSpec("sea_energy_3", "Сердце Левиафана", LocationId.SEA, DamageType.ENERGY, 3, "tool_sea_energy_3", 5400, 38, Int.MAX_VALUE, 2.75f, "", "", "Неиссякаемый био-реактор. Бесконечная прочность."),

        ToolSpec("sea_therm_1", "Медный паяльник на углях", LocationId.SEA, DamageType.THERMAL, 1, "tool_sea_therm_1", 250, 0, 40, 1.0f, "ИЗБЫТОК ПАРА", "Стравить клапан", "Прогревает сплавы под толщей воды. На 2–3 вещи."),
        ToolSpec("sea_therm_2", "Гидротермальный резак", LocationId.SEA, DamageType.THERMAL, 2, "tool_sea_therm_2", 1850, 10, 90, 1.75f, "СКАЧОК ДАВЛЕНИЯ", "Сбросить пар", "Вулканическая закалка реликвий. На 5–6 вещей."),
        ToolSpec("sea_therm_3", "Горн Посейдона", LocationId.SEA, DamageType.THERMAL, 3, "tool_sea_therm_3", 5300, 36, Int.MAX_VALUE, 2.7f, "", "", "Жар подводных гейзеров. Бесконечная прочность."),

        ToolSpec("sea_mag_1", "Корабельный дегауссер", LocationId.SEA, DamageType.MAGNETIC, 1, "tool_sea_mag_1", 270, 0, 40, 1.0f, "СБИТЫ ПОЛЮСА", "Выровнять катушки", "Снимает намагничивание компасов. На 2–3 вещи."),
        ToolSpec("sea_mag_2", "Глубоководный индуктор", LocationId.SEA, DamageType.MAGNETIC, 2, "tool_sea_mag_2", 1950, 11, 90, 1.75f, "ПЕРЕГРУЗКА ПОЛЯ", "Стабилизировать узел", "Стягивает обломки со дна. На 5–6 вещей."),
        ToolSpec("sea_mag_3", "Резонатор Атлантиды", LocationId.SEA, DamageType.MAGNETIC, 3, "tool_sea_mag_3", 5500, 38, Int.MAX_VALUE, 2.75f, "", "", "Древний орихалковый магнит. Бесконечная прочность."),

        ToolSpec("sea_sonic_1", "Помповый гидро-распылитель", LocationId.SEA, DamageType.ULTRASONIC, 1, "tool_sea_sonic_1", 230, 0, 38, 1.0f, "СБИТ СОНАР", "Настроить волну", "Смывает солевой налёт струёй. На 2–3 вещи."),
        ToolSpec("sea_sonic_2", "Кавитационный сонар", LocationId.SEA, DamageType.ULTRASONIC, 2, "tool_sea_sonic_2", 1750, 9, 88, 1.72f, "ПОТЕРЯН РЕЗОНАНС", "Подстроить частоту", "Микропузырьки разрушают известняк. На 5–6 вещей."),
        ToolSpec("sea_sonic_3", "Жемчужный резонатор Сирены", LocationId.SEA, DamageType.ULTRASONIC, 3, "tool_sea_sonic_3", 5150, 35, Int.MAX_VALUE, 2.68f, "", "", "Песнь глубин очищает любой артефакт. Бесконечная прочность.")
    )

    // Строго 8 базовых категорий × 3 уровня = 24 инструмента для Зимы (никаких лишних категорий)
    val winterTools: List<ToolSpec> = listOf(
        ToolSpec("win_clean_1", "Пуховая варежка", LocationId.WINTER, DamageType.DUST, 1, "tool_win_clean_1", 120, 0, 38, 1.0f, "ПРОМОКЛА", "Просушить шерсть", "Смахивает снег и изморозь. На 2–3 вещи."),
        ToolSpec("win_clean_2", "Щётка с бубенцом", LocationId.WINTER, DamageType.DUST, 2, "tool_win_clean_2", 1050, 4, 85, 1.65f, "РАСТРЕПАЛАСЬ", "Причесать ворс", "Праздничная щетка эльфов. На 5–6 вещей."),
        ToolSpec("win_clean_3", "Вихрь Северного ветра", LocationId.WINTER, DamageType.DUST, 3, "tool_win_clean_3", 3300, 20, Int.MAX_VALUE, 2.5f, "", "", "Мгновенно сдувает сугробы. Бесконечная прочность."),

        ToolSpec("win_rust_1", "Леденцовый скребок", LocationId.WINTER, DamageType.RUST, 1, "tool_win_rust_1", 190, 0, 38, 1.0f, "ЗАТУПИЛСЯ", "Заточить кромку", "Скалывает корку льда. Хватает на 2–3 вещи."),
        ToolSpec("win_rust_2", "Тепловой фен", LocationId.WINTER, DamageType.RUST, 2, "tool_win_rust_2", 1350, 6, 85, 1.7f, "ОСТЫЛА СПИРАЛЬ", "Прогреть тен", "Бережно топит наледь. Ресурс на 5–6 вещей."),
        ToolSpec("win_rust_3", "Луч Солнцестояния", LocationId.WINTER, DamageType.RUST, 3, "tool_win_rust_3", 4000, 26, Int.MAX_VALUE, 2.6f, "", "", "Тёплый солнечный фонарь. Бесконечная прочность."),

        ToolSpec("win_solder_1", "Паяльник эльфа", LocationId.WINTER, DamageType.WIRING, 1, "tool_win_solder_1", 250, 0, 40, 1.0f, "ПЕРЕГОРЕЛ", "Заменить жало", "Чинит гирлянды и игрушки. На 2–3 вещи."),
        ToolSpec("win_solder_2", "Верстак игрушечника", LocationId.WINTER, DamageType.WIRING, 2, "tool_win_solder_2", 1700, 9, 90, 1.75f, "ЗАЕЛИ ШЕСТЕРНИ", "Смазать механизм", "Ювелирная пайка схем. На 5–6 вещей."),
        ToolSpec("win_solder_3", "Жезл Звёздной искры", LocationId.WINTER, DamageType.WIRING, 3, "tool_win_solder_3", 4800, 32, Int.MAX_VALUE, 2.7f, "", "", "Волшебная пайка контактов. Бесконечная прочность."),

        ToolSpec("win_weld_1", "Хвойная смола", LocationId.WINTER, DamageType.CRACK, 1, "tool_win_weld_1", 160, 0, 35, 1.0f, "ЗАГУСТЕЛА", "Подогреть флакон", "Склеивает стекло и дерево. На 2–3 вещи."),
        ToolSpec("win_weld_2", "Горн мастерской", LocationId.WINTER, DamageType.CRACK, 2, "tool_win_weld_2", 1900, 11, 85, 1.7f, "ПОТУХ ОГОНЬ", "Раздуть угли", "Запаивает трещины. Ресурс на 5–6 вещей."),
        ToolSpec("win_weld_3", "Молот Санты", LocationId.WINTER, DamageType.CRACK, 3, "tool_win_weld_3", 5200, 36, Int.MAX_VALUE, 2.6f, "", "", "Куёт игрушки как новые. Бесконечная прочность."),

        ToolSpec("win_calib_1", "Монокль часовщика", LocationId.WINTER, DamageType.CALIB, 1, "tool_win_calib_1", 210, 0, 40, 1.0f, "ЗАИНДЕВЕЛ", "Отполировать линзу", "Для настройки курантов. На 2–3 вещи."),
        ToolSpec("win_calib_2", "Хрустальный камертон", LocationId.WINTER, DamageType.CALIB, 2, "tool_win_calib_2", 1550, 8, 90, 1.7f, "СБИТ ТОН", "Настроить звон", "Чистый праздничный резонанс. На 5–6 вещей."),
        ToolSpec("win_calib_3", "Ключ Сияния", LocationId.WINTER, DamageType.CALIB, 3, "tool_win_calib_3", 4600, 30, Int.MAX_VALUE, 2.6f, "", "", "Точность до полуночи. Бесконечная прочность."),

        ToolSpec("win_mech_1", "Заводной ключик", LocationId.WINTER, DamageType.MECH, 1, "tool_win_mech_1", 170, 0, 38, 1.0f, "ПОГНУЛСЯ", "Выровнять ушко", "Взводит пружины игрушек. На 2–3 вещи."),
        ToolSpec("win_mech_2", "Часовой пинцет", LocationId.WINTER, DamageType.MECH, 2, "tool_win_mech_2", 1400, 7, 88, 1.7f, "РАЗЖАЛСЯ", "Подтянуть винт", "Тонкая сборка шестерёнок. На 5–6 вещей."),
        ToolSpec("win_mech_3", "Автоматон Деда Мороза", LocationId.WINTER, DamageType.MECH, 3, "tool_win_mech_3", 4300, 28, Int.MAX_VALUE, 2.65f, "", "", "Чинит любой механизм с пол-оборота. Бесконечная прочность."),

        ToolSpec("win_chem_1", "Глинтвейн-антилёд", LocationId.WINTER, DamageType.CHEM, 1, "tool_win_chem_1", 150, 0, 36, 1.0f, "ОСТЫЛ", "Подогреть колбу", "Ароматный антиобледенитель. На 2–3 вещи."),
        ToolSpec("win_chem_2", "Эссенция мандарина", LocationId.WINTER, DamageType.CHEM, 2, "tool_win_chem_2", 1250, 6, 86, 1.68f, "ВЫВЕТРИЛАСЬ", "Добавить цедры", "Полирует стекло и металл. На 5–6 вещей."),
        ToolSpec("win_chem_3", "Слеза Снегурочки", LocationId.WINTER, DamageType.CHEM, 3, "tool_win_chem_3", 3800, 25, Int.MAX_VALUE, 2.55f, "", "", "Волшебный состав вечной свежести. Бесконечная прочность."),

        ToolSpec("win_energy_1", "Батарейка из хлопушки", LocationId.WINTER, DamageType.ENERGY, 1, "tool_win_energy_1", 230, 0, 40, 1.0f, "СЕЛА", "Встряхнуть корпус", "Праздничный заряд искры. На 2–3 вещи."),
        ToolSpec("win_energy_2", "Фонарь Полярной звезды", LocationId.WINTER, DamageType.ENERGY, 2, "tool_win_energy_2", 1750, 9, 90, 1.75f, "ПОТУСКНЕЛ", "Протереть кристалл", "Питает новогодние артефакты. На 5–6 вещей."),
        ToolSpec("win_energy_3", "Генератор Северного Сияния", LocationId.WINTER, DamageType.ENERGY, 3, "tool_win_energy_3", 5000, 34, Int.MAX_VALUE, 2.75f, "", "", "Неиссякаемое сияние полюса. Бесконечная прочность.")
    )

    val allTools: List<ToolSpec> = spaceTools + seaTools + winterTools

    fun getToolsForLocation(locId: LocationId): List<ToolSpec> = when (locId) {
        LocationId.SEA -> seaTools
        LocationId.WINTER -> winterTools
        else -> spaceTools
    }

    fun getHackToolFor(damageType: DamageType, locationId: LocationId): ToolSpec = ToolSpec(
        id = "hack_${damageType.name}",
        name = damageType.getLocalizedHackName(locationId),
        locationId = locationId,
        damageType = damageType,
        level = 0,
        drawableName = damageType.hackIcon,
        costCredits = 0,
        costCrystals = 0,
        maxDurability = Int.MAX_VALUE,
        speedMultiplier = 0.65f,
        brokenLabel = "",
        fixActionLabel = "",
        description = "Дедовский способ без инструмента. Есть риск брака!"
    )

    fun getRequiredLevelForRegularBg(loc: LocationSpec, indexZeroBased: Int): Int {
        if (indexZeroBased == 0) return loc.minPlayerLevel
        val total = loc.regularBgs.size.coerceAtLeast(1)
        val span = (loc.maxPlayerLevel - loc.minPlayerLevel).coerceAtLeast(1)
        return loc.minPlayerLevel + ((indexZeroBased * span) / total).coerceAtLeast(indexZeroBased)
    }

    val locations: List<LocationSpec> = listOf(
        LocationSpec(
            id = LocationId.SPACE,
            name = "Космический сектор",
            subtitle = "Уровни 1–25 • Орбитальный рынок",
            minPlayerLevel = 1,
            maxPlayerLevel = 25,
            regularBgs = (1..15).map { "bg_pawnshop_%02d".format(it) },
            premiumBgs = (16..20).map { "bg_pawnshop_%02d".format(it) },
            animBgs = (1..5).map { "bg_anim_%02d".format(it) },
            junkyardBg = "bg_junkyard_space",
            junkyardTitle = "Свалка орбитальных обломков",
            guardDrawable = "guard_space",
            guardTitle = "Робот-сторож орбитальной свалки",
            laptopDrawable = "laptop_space",
            policeDrawable = "char_space_police",
            policeTitle = "Галактический патруль"
        ),
        LocationSpec(
            id = LocationId.SEA,
            name = "Глубоководный сектор",
            subtitle = "Тест открыт • Подводный архив",
            minPlayerLevel = 1,
            maxPlayerLevel = 50,
            regularBgs = (1..15).map { "bg_sea_%02d".format(it) },
            premiumBgs = (16..20).map { "bg_sea_%02d".format(it) },
            animBgs = (1..5).map { "bg_sea_anim_%02d".format(it) },
            junkyardBg = "bg_junkyard_sea",
            junkyardTitle = "Кладбище затонувших галеонов",
            guardDrawable = "guard_sea",
            guardTitle = "Водолаз-сторож аква-кладбища",
            laptopDrawable = "laptop_sea",
            policeDrawable = "char_sea_police",
            policeTitle = "Инспектор Аква-Стражи"
        ),
        LocationSpec(
            id = LocationId.WINTER,
            name = "Полярная Резиденция",
            subtitle = "Бонус-ивент • Зимняя сказка",
            minPlayerLevel = 1,
            maxPlayerLevel = 5,
            regularBgs = (1..5).map { "bg_winter_%02d".format(it) },
            premiumBgs = (1..5).map { "bg_winter_prem_%02d".format(it) },
            animBgs = (1..2).map { "bg_winter_anim_%02d".format(it) },
            junkyardBg = "bg_winter_snowdrift",
            junkyardTitle = "Сугроб забытых посылок",
            guardDrawable = "guard_winter",
            guardTitle = "Эльф-патрульный сугроба",
            laptopDrawable = "laptop_winter",
            policeDrawable = "char_winter_police",
            policeTitle = "Снеговик-Инспектор «Буран-01»"
        ),
        LocationSpec(
            id = LocationId.MAGIC,
            name = "Магический Квартал",
            subtitle = "Уровни 51–75 • Скоро в обновлении",
            minPlayerLevel = 51,
            maxPlayerLevel = 75,
            regularBgs = emptyList(),
            premiumBgs = emptyList(),
            animBgs = emptyList(),
            junkyardBg = "",
            junkyardTitle = "",
            guardDrawable = "guard_space",
            guardTitle = "Страж руин",
            laptopDrawable = "laptop_space",
            policeDrawable = "char_space_police",
            policeTitle = "Инквизитор Тайного Совета",
            isLocked = true
        )
    )

    // 40 космических артефактов -> привязаны ко всем 24 космическим мини-играм sp_mg_01..24
    val spaceArtifacts: List<ArtifactSpec> = listOf(
        ArtifactSpec("sp_battery", "Ионная батарея", "Энергоблок малого челнока", 260, ItemRarity.COMMON, LocationId.SPACE, "item_battery", DamageType.ENERGY, DamageType.DUST, minigameId = "sp_mg_01"),
        ArtifactSpec("sp_bio_filter", "Био-фильтр станции", "Очиститель атмосферы от спор", 310, ItemRarity.COMMON, LocationId.SPACE, "item_bio_filter", DamageType.CHEM, DamageType.ULTRASONIC, minigameId = "sp_mg_02"),
        ArtifactSpec("sp_black_box", "Чёрный ящик", "Самописец разбитого фрегата", 760, ItemRarity.RARE, LocationId.SPACE, "item_black_box", DamageType.CRACK, DamageType.WIRING, minigameId = "sp_mg_03"),
        ArtifactSpec("sp_blaster", "Плазменный бластер", "Импульсный пистолет пирата", 590, ItemRarity.RARE, LocationId.SPACE, "item_blaster", DamageType.ENERGY, DamageType.RUST, minigameId = "sp_mg_04"),
        ArtifactSpec("sp_camera", "Орбитальная камера", "Оптика разведывательного зонда", 440, ItemRarity.COMMON, LocationId.SPACE, "item_camera", DamageType.CALIB, DamageType.DUST, minigameId = "sp_mg_05"),
        ArtifactSpec("sp_captain_log", "Журнал капитана", "Бортовой планшет в титане", 410, ItemRarity.COMMON, LocationId.SPACE, "item_captain_log", DamageType.CRACK, DamageType.WIRING, minigameId = "sp_mg_06"),
        ArtifactSpec("sp_compass", "Квантовый компас", "Указатель гиперпространства", 630, ItemRarity.RARE, LocationId.SPACE, "item_compass", DamageType.CALIB, DamageType.MAGNETIC, minigameId = "sp_mg_07"),
        ArtifactSpec("sp_compass_ring", "Кольцо навигатора", "Астролябический перстень пилота", 520, ItemRarity.RARE, LocationId.SPACE, "item_compass_ring", DamageType.MECH, DamageType.CALIB, minigameId = "sp_mg_08"),
        ArtifactSpec("sp_cryo_flask", "Крио-колба", "Контейнер глубокой заморозки", 480, ItemRarity.COMMON, LocationId.SPACE, "item_cryo_flask", DamageType.THERMAL, DamageType.DUST, minigameId = "sp_mg_09"),
        ArtifactSpec("sp_crypto_safe", "Крипто-сейф", "Взломанный сейф контрабандистов", 1250, ItemRarity.LEGENDARY, LocationId.SPACE, "item_crypto_safe", DamageType.MAGNETIC, DamageType.WIRING, minigameId = "sp_mg_10"),
        ArtifactSpec("sp_distiller", "Синтезатор воды", "Мембранный опреснитель станции", 380, ItemRarity.COMMON, LocationId.SPACE, "item_distiller", DamageType.ULTRASONIC, DamageType.RUST, minigameId = "sp_mg_11"),
        ArtifactSpec("sp_flamethrower", "Резак-огнемёт", "Горелка для вскрытия шлюзов", 840, ItemRarity.RARE, LocationId.SPACE, "item_flamethrower", DamageType.THERMAL, DamageType.RUST, minigameId = "sp_mg_12"),
        ArtifactSpec("sp_gameboy", "Космо-приставка", "Карманная консоль с Земли", 320, ItemRarity.COMMON, LocationId.SPACE, "item_gameboy", DamageType.WIRING, DamageType.DUST, minigameId = "sp_mg_13"),
        ArtifactSpec("sp_gramophone", "Голо-граммофон", "Ретро-проигрыватель с голограммой", 710, ItemRarity.RARE, LocationId.SPACE, "item_gramophone", DamageType.CALIB, DamageType.MECH, minigameId = "sp_mg_14"),
        ArtifactSpec("sp_grav_boots", "Грави-ботинки", "Магнитные сапоги для выхода в вакуум", 460, ItemRarity.COMMON, LocationId.SPACE, "item_grav_boots", DamageType.MAGNETIC, DamageType.MECH, minigameId = "sp_mg_15"),
        ArtifactSpec("sp_guitar", "Звёздная гитара", "Электрогитара из углепластика", 650, ItemRarity.RARE, LocationId.SPACE, "item_guitar", DamageType.MAGNETIC, DamageType.WIRING, minigameId = "sp_mg_16"),
        ArtifactSpec("sp_helmet", "Шлем скафандра", "Гермошлем с треснутым визором", 390, ItemRarity.COMMON, LocationId.SPACE, "item_helmet", DamageType.ULTRASONIC, DamageType.CRACK, minigameId = "sp_mg_17"),
        ArtifactSpec("sp_holo_globe", "Голо-глобус Земли", "Архивная карта Старой Земли", 910, ItemRarity.RARE, LocationId.SPACE, "item_holo_globe", DamageType.CALIB, DamageType.ENERGY, minigameId = "sp_mg_18"),
        ArtifactSpec("sp_holo_projector", "Мини-проектор", "Карманный голографический модуль", 510, ItemRarity.COMMON, LocationId.SPACE, "item_holo_projector", DamageType.ENERGY, DamageType.CALIB, minigameId = "sp_mg_19"),
        ArtifactSpec("sp_holocube", "Галактический голокуб", "Эксклюзив со свалки: карта всех врат", 1600, ItemRarity.LEGENDARY, LocationId.SPACE, "item_holocube", DamageType.ENERGY, DamageType.WIRING, junkyardOnly = true, minigameId = "sp_mg_20"),
        ArtifactSpec("sp_jetpack", "Реактивный ранец", "Маневровый ранец с двумя соплами", 1120, ItemRarity.LEGENDARY, LocationId.SPACE, "item_jetpack", DamageType.THERMAL, DamageType.WIRING, minigameId = "sp_mg_21"),
        ArtifactSpec("sp_samovar", "Марсианский самовар", "Медный сувенир первой колонии", 610, ItemRarity.RARE, LocationId.SPACE, "item_mars_samovar", DamageType.RUST, DamageType.CHEM, minigameId = "sp_mg_22"),
        ArtifactSpec("sp_medkit", "Космо-аптечка", "Набор экстренной нано-помощи", 290, ItemRarity.COMMON, LocationId.SPACE, "item_medkit", DamageType.ULTRASONIC, DamageType.CHEM, minigameId = "sp_mg_23"),
        ArtifactSpec("sp_drone", "Мини-дроид", "Автономный дрон-разведчик", 880, ItemRarity.RARE, LocationId.SPACE, "item_mini_drone", DamageType.MAGNETIC, DamageType.CALIB, minigameId = "sp_mg_24"),
        ArtifactSpec("sp_nav_chip", "Навигационный чип", "Процессор расчёта прыжков", 670, ItemRarity.RARE, LocationId.SPACE, "item_nav_chip", DamageType.CALIB, DamageType.WIRING, minigameId = "sp_mg_01"),
        ArtifactSpec("sp_cutter", "Плазменный резак", "Инженерный инструмент шахтёра", 940, ItemRarity.RARE, LocationId.SPACE, "item_plasma_cutter", DamageType.THERMAL, DamageType.RUST, minigameId = "sp_mg_04"),
        ArtifactSpec("sp_lamp", "Плазменная лампа", "Светильник с разрядом молний", 340, ItemRarity.COMMON, LocationId.SPACE, "item_plasma_lamp", DamageType.THERMAL, DamageType.CRACK, minigameId = "sp_mg_09"),
        ArtifactSpec("sp_glove", "Силовая перчатка", "Экзо-перчатка для тяжёлых грузов", 730, ItemRarity.RARE, LocationId.SPACE, "item_power_glove", DamageType.MECH, DamageType.RUST, minigameId = "sp_mg_15"),
        ArtifactSpec("sp_radar", "Портативный радар", "Сканер астероидных полей", 540, ItemRarity.COMMON, LocationId.SPACE, "item_radar", DamageType.CALIB, DamageType.ENERGY, minigameId = "sp_mg_07"),
        ArtifactSpec("sp_robot_head", "Голова андроида", "Память старого киборга-навигатора", 1320, ItemRarity.LEGENDARY, LocationId.SPACE, "item_robot_head", DamageType.MAGNETIC, DamageType.MECH, minigameId = "sp_mg_10"),
        ArtifactSpec("sp_turbine", "Турбо-самокат", "Скутер на ионной тяге", 810, ItemRarity.RARE, LocationId.SPACE, "item_scooter_turbine", DamageType.THERMAL, DamageType.RUST, minigameId = "sp_mg_21"),
        ArtifactSpec("sp_jelly", "Космический студень", "Редкий био-организм в капсуле", 780, ItemRarity.RARE, LocationId.SPACE, "item_space_jelly", DamageType.ULTRASONIC, DamageType.DUST, minigameId = "sp_mg_02"),
        ArtifactSpec("sp_tape", "Кассетный плеер", "Винтажный плеер с магнитной лентой", 410, ItemRarity.COMMON, LocationId.SPACE, "item_tape_player", DamageType.WIRING, DamageType.MECH, minigameId = "sp_mg_14"),
        ArtifactSpec("sp_toaster", "Умный тостер", "Говорящий тостер с орбитальной кухни", 280, ItemRarity.COMMON, LocationId.SPACE, "item_toaster", DamageType.DUST, DamageType.WIRING, minigameId = "sp_mg_22"),
        ArtifactSpec("sp_translator", "Космо-переводчик", "Синхронный переводчик 4000 языков", 640, ItemRarity.RARE, LocationId.SPACE, "item_translator", DamageType.CALIB, DamageType.WIRING, minigameId = "sp_mg_13"),
        ArtifactSpec("sp_turret", "Ядро турели", "Охранный модуль космической базы", 1240, ItemRarity.LEGENDARY, LocationId.SPACE, "item_turret_core", DamageType.ENERGY, DamageType.MECH, minigameId = "sp_mg_12"),
        ArtifactSpec("sp_visor", "Визор скафандра", "Тактический дисплей на глаза", 480, ItemRarity.COMMON, LocationId.SPACE, "item_visor", DamageType.ULTRASONIC, DamageType.CRACK, minigameId = "sp_mg_17"),
        ArtifactSpec("sp_warp_core", "Сердечник варп-ядра", "Эксклюзив со свалки: сердце звездолёта", 1850, ItemRarity.LEGENDARY, LocationId.SPACE, "item_warp_core", DamageType.MAGNETIC, DamageType.WIRING, junkyardOnly = true, minigameId = "sp_mg_20"),
        ArtifactSpec("sp_watch", "Часы навигатора", "Хронометр нулевого меридиана", 500, ItemRarity.COMMON, LocationId.SPACE, "item_watch", DamageType.MECH, DamageType.RUST, minigameId = "sp_mg_08"),
        ArtifactSpec("sp_smartphone", "Древний смартфон", "Стеклянный моноблок начала XXI века", 360, ItemRarity.COMMON, LocationId.SPACE, "item_smartphone", DamageType.CRACK, DamageType.ENERGY, minigameId = "sp_mg_06")
    )

    // 30 подводных артефактов -> привязаны ко всем 24 подводным мини-играм sea_mg_01..24
    val seaArtifacts: List<ArtifactSpec> = listOf(
        ArtifactSpec("sea_01", "Бронзовый секстант", "Поднято со дна Глубоководного сектора.", 680, ItemRarity.RARE, LocationId.SEA, "item_sea_01", DamageType.CALIB, DamageType.RUST, minigameId = "sea_mg_01"),
        ArtifactSpec("sea_02", "Древнегреческая амфора", "Поднято со дна Глубоководного сектора.", 390, ItemRarity.COMMON, LocationId.SEA, "item_sea_02", DamageType.CRACK, DamageType.CHEM, minigameId = "sea_mg_02"),
        ArtifactSpec("sea_03", "Компас чёрной жемчужины", "Поднято со дна Глубоководного сектора.", 680, ItemRarity.RARE, LocationId.SEA, "item_sea_03", DamageType.MAGNETIC, DamageType.CALIB, minigameId = "sea_mg_03"),
        ArtifactSpec("sea_04", "Медный водолазный шлем", "Поднято со дна Глубоководного сектора.", 390, ItemRarity.COMMON, LocationId.SEA, "item_sea_04", DamageType.RUST, DamageType.CRACK, minigameId = "sea_mg_04"),
        ArtifactSpec("sea_05", "Сундук Дейви Джонса", "Поднято со дна Глубоководного сектора.", 1200, ItemRarity.LEGENDARY, LocationId.SEA, "item_sea_05", DamageType.MECH, DamageType.RUST, minigameId = "sea_mg_05"),
        ArtifactSpec("sea_06", "Трезубец Посейдона", "Поднято со дна Глубоководного сектора.", 1200, ItemRarity.LEGENDARY, LocationId.SEA, "item_sea_06", DamageType.ENERGY, DamageType.THERMAL, minigameId = "sea_mg_06"),
        ArtifactSpec("sea_07", "Подзорная труба корсара", "Поднято со дна Глубоководного сектора.", 390, ItemRarity.COMMON, LocationId.SEA, "item_sea_07", DamageType.CALIB, DamageType.DUST, minigameId = "sea_mg_01"),
        ArtifactSpec("sea_08", "Кристалл Атлантиды", "Эксклюзив со дна: артефакт древней цивилизации.", 1800, ItemRarity.LEGENDARY, LocationId.SEA, "item_sea_08", DamageType.ENERGY, DamageType.MAGNETIC, junkyardOnly = true, minigameId = "sea_mg_08"),
        ArtifactSpec("sea_09", "Корабельный рында-колокол", "Поднято со дна Глубоководного сектора.", 390, ItemRarity.COMMON, LocationId.SEA, "item_sea_09", DamageType.RUST, DamageType.ULTRASONIC, minigameId = "sea_mg_09"),
        ArtifactSpec("sea_10", "Бутылка с картой сокровищ", "Поднято со дна Глубоководного сектора.", 390, ItemRarity.COMMON, LocationId.SEA, "item_sea_10", DamageType.CRACK, DamageType.DUST, minigameId = "sea_mg_10"),
        ArtifactSpec("sea_11", "Корона владыки глубин", "Поднято со дна Глубоководного сектора.", 1200, ItemRarity.LEGENDARY, LocationId.SEA, "item_sea_11", DamageType.THERMAL, DamageType.CHEM, minigameId = "sea_mg_11"),
        ArtifactSpec("sea_12", "Манометр батискафа", "Поднято со дна Глубоководного сектора.", 390, ItemRarity.COMMON, LocationId.SEA, "item_sea_12", DamageType.CALIB, DamageType.MECH, minigameId = "sea_mg_12"),
        ArtifactSpec("sea_13", "Якорь летучего голландца", "Поднято со дна Глубоководного сектора.", 680, ItemRarity.RARE, LocationId.SEA, "item_sea_13", DamageType.RUST, DamageType.THERMAL, minigameId = "sea_mg_13"),
        ArtifactSpec("sea_14", "Раковина-горн тритона", "Поднято со дна Глубоководного сектора.", 390, ItemRarity.COMMON, LocationId.SEA, "item_sea_14", DamageType.ULTRASONIC, DamageType.CHEM, minigameId = "sea_mg_14"),
        ArtifactSpec("sea_15", "Морской хронометр", "Поднято со дна Глубоководного сектора.", 680, ItemRarity.RARE, LocationId.SEA, "item_sea_15", DamageType.MECH, DamageType.CALIB, minigameId = "sea_mg_15"),
        ArtifactSpec("sea_16", "Фонарь-удильщик", "Поднято со дна Глубоководного сектора.", 390, ItemRarity.COMMON, LocationId.SEA, "item_sea_16", DamageType.WIRING, DamageType.ENERGY, minigameId = "sea_mg_16"),
        ArtifactSpec("sea_17", "Янтарь с древней рыбкой", "Поднято со дна Глубоководного сектора.", 390, ItemRarity.COMMON, LocationId.SEA, "item_sea_17", DamageType.DUST, DamageType.CRACK, minigameId = "sea_mg_17"),
        ArtifactSpec("sea_18", "Сабля адмирала", "Поднято со дна Глубоководного сектора.", 680, ItemRarity.RARE, LocationId.SEA, "item_sea_18", DamageType.THERMAL, DamageType.RUST, minigameId = "sea_mg_18"),
        ArtifactSpec("sea_19", "Гидролокатор «Сонар-М»", "Поднято со дна Глубоководного сектора.", 390, ItemRarity.COMMON, LocationId.SEA, "item_sea_19", DamageType.WIRING, DamageType.ULTRASONIC, minigameId = "sea_mg_19"),
        ArtifactSpec("sea_20", "Жемчужина Сирены", "Поднято со дна Глубоководного сектора.", 1200, ItemRarity.LEGENDARY, LocationId.SEA, "item_sea_20", DamageType.ULTRASONIC, DamageType.DUST, minigameId = "sea_mg_20"),
        ArtifactSpec("sea_21", "Штурвал галеона", "Поднято со дна Глубоководного сектора.", 390, ItemRarity.COMMON, LocationId.SEA, "item_sea_21", DamageType.MECH, DamageType.RUST, minigameId = "sea_mg_21"),
        ArtifactSpec("sea_22", "Астролябия мореплавателя", "Поднято со дна Глубоководного сектора.", 680, ItemRarity.RARE, LocationId.SEA, "item_sea_22", DamageType.CALIB, DamageType.MAGNETIC, minigameId = "sea_mg_22"),
        ArtifactSpec("sea_23", "Гарпун-пушка", "Поднято со дна Глубоководного сектора.", 390, ItemRarity.COMMON, LocationId.SEA, "item_sea_23", DamageType.MAGNETIC, DamageType.MECH, minigameId = "sea_mg_23"),
        ArtifactSpec("sea_24", "Скрижаль Атлантиды", "Поднято со дна Глубоководного сектора.", 680, ItemRarity.RARE, LocationId.SEA, "item_sea_24", DamageType.CRACK, DamageType.ULTRASONIC, minigameId = "sea_mg_24"),
        ArtifactSpec("sea_25", "Слеза Левиафана", "Поднято со дна Глубоководного сектора.", 680, ItemRarity.RARE, LocationId.SEA, "item_sea_25", DamageType.ENERGY, DamageType.CHEM, minigameId = "sea_mg_07"),
        ArtifactSpec("sea_26", "Судовой телеграф", "Поднято со дна Глубоководного сектора.", 390, ItemRarity.COMMON, LocationId.SEA, "item_sea_26", DamageType.WIRING, DamageType.MECH, minigameId = "sea_mg_16"),
        ArtifactSpec("sea_27", "Пиратский пиастр", "Поднято со дна Глубоководного сектора.", 390, ItemRarity.COMMON, LocationId.SEA, "item_sea_27", DamageType.RUST, DamageType.CHEM, minigameId = "sea_mg_09"),
        ArtifactSpec("sea_28", "Парусник в бутылке", "Поднято со дна Глубоководного сектора.", 390, ItemRarity.COMMON, LocationId.SEA, "item_sea_28", DamageType.CRACK, DamageType.CALIB, minigameId = "sea_mg_02"),
        ArtifactSpec("sea_29", "Клешня меха-краба", "Поднято со дна Глубоководного сектора.", 390, ItemRarity.COMMON, LocationId.SEA, "item_sea_29", DamageType.MECH, DamageType.WIRING, minigameId = "sea_mg_23"),
        ArtifactSpec("sea_30", "Сердце Океана", "Эксклюзив со дна: артефакт древней цивилизации.", 1800, ItemRarity.LEGENDARY, LocationId.SEA, "item_sea_30", DamageType.ENERGY, DamageType.MAGNETIC, junkyardOnly = true, minigameId = "sea_mg_08")
    )

    // Новогодние артефакты — строго 8 базовых зимних категорий поломок
    val winterArtifacts: List<ArtifactSpec> = listOf(
        ArtifactSpec("winter_01", "Волшебный снежный шар", "Эксклюзив из сугроба: редкая новогодняя реликвия.", 1500, ItemRarity.LEGENDARY, LocationId.WINTER, "item_winter_01", DamageType.CRACK, DamageType.DUST, junkyardOnly = true, minigameId = "win_mg_01"),
        ArtifactSpec("winter_02", "Часы «Без пяти полночь»", "Праздничный артефакт Полярной Резиденции.", 750, ItemRarity.RARE, LocationId.WINTER, "item_winter_02", DamageType.MECH, DamageType.CALIB, minigameId = "win_mg_02"),
        ArtifactSpec("winter_03", "Заводной Щелкунчик", "Праздничный артефакт Полярной Резиденции.", 360, ItemRarity.COMMON, LocationId.WINTER, "item_winter_03", DamageType.MECH, DamageType.CRACK, minigameId = "win_mg_03"),
        ArtifactSpec("winter_04", "Фонарь Полярной звезды", "Праздничный артефакт Полярной Резиденции.", 360, ItemRarity.COMMON, LocationId.WINTER, "item_winter_04", DamageType.ENERGY, DamageType.RUST, minigameId = "win_mg_04"),
        ArtifactSpec("winter_05", "Музыкальная шкатулка феи", "Праздничный артефакт Полярной Резиденции.", 750, ItemRarity.RARE, LocationId.WINTER, "item_winter_05", DamageType.MECH, DamageType.CALIB, minigameId = "win_mg_05"),
        ArtifactSpec("winter_06", "Колокольчик саней Санты", "Праздничный артефакт Полярной Резиденции.", 360, ItemRarity.COMMON, LocationId.WINTER, "item_winter_06", DamageType.RUST, DamageType.DUST, minigameId = "win_mg_06"),
        ArtifactSpec("winter_07", "Ледяной скипетр Мороза", "Праздничный артефакт Полярной Резиденции.", 750, ItemRarity.RARE, LocationId.WINTER, "item_winter_07", DamageType.CRACK, DamageType.ENERGY, minigameId = "win_mg_07"),
        ArtifactSpec("winter_08", "Стеклянный шар-дирижабль", "Праздничный артефакт Полярной Резиденции.", 360, ItemRarity.COMMON, LocationId.WINTER, "item_winter_08", DamageType.CRACK, DamageType.DUST, minigameId = "win_mg_08"),
        ArtifactSpec("winter_09", "Термос с эликсиром тепла", "Праздничный артефакт Полярной Резиденции.", 360, ItemRarity.COMMON, LocationId.WINTER, "item_winter_09", DamageType.RUST, DamageType.CHEM, minigameId = "win_mg_09"),
        ArtifactSpec("winter_10", "Компас Северного сияния", "Эксклюзив из сугроба: редкая новогодняя реликвия.", 1500, ItemRarity.LEGENDARY, LocationId.WINTER, "item_winter_10", DamageType.CALIB, DamageType.ENERGY, junkyardOnly = true, minigameId = "win_mg_10")
    )

    val allArtifacts: List<ArtifactSpec> = spaceArtifacts + seaArtifacts + winterArtifacts

    // 15 мини-игр для свалки (по 5 на каждую локацию, лимит 60 секунд на прохождение)
    val scavengeMinigames: List<ScavengeMinigameSpec> = listOf(
        // === КОСМОС (5) ===
        ScavengeMinigameSpec(
            id = "junk_sp_1",
            locationId = LocationId.SPACE,
            title = "Взлом кодового кольца шлюза",
            taskHint = "Успей за 60 сек! Нажимай, когда бегунок в зелёном секторе (4 кольца).",
            mechanic = ScavengeMechanic.SPACE_LOCK_RINGS,
            timeLimitSec = 60,
            accentHex = 0xFF00E5FF
        ),
        ScavengeMinigameSpec(
            id = "junk_sp_2",
            locationId = LocationId.SPACE,
            title = "Отключение реле лазерной сетки",
            taskHint = "Нажимай на мигающие узлы контура по порядку до конца таймера!",
            mechanic = ScavengeMechanic.SPACE_WIRE_CUT_ORDER,
            timeLimitSec = 60,
            accentHex = 0xFFFF5252
        ),
        ScavengeMinigameSpec(
            id = "junk_sp_3",
            locationId = LocationId.SPACE,
            title = "Разбор завала грузового отсека",
            taskHint = "Смахивай пальцем обломки обшивки в стороны, чтобы открыть контейнер!",
            mechanic = ScavengeMechanic.SPACE_DEBRIS_SWEEP,
            timeLimitSec = 60,
            accentHex = 0xFF69F0AE
        ),
        ScavengeMinigameSpec(
            id = "junk_sp_4",
            locationId = LocationId.SPACE,
            title = "Разрядка охранного маяка",
            taskHint = "Быстро кликай по перегруженным ячейкам, чтобы погасить сигнал тревоги!",
            mechanic = ScavengeMechanic.SPACE_CAPACITOR_TAP,
            timeLimitSec = 60,
            accentHex = 0xFFFFD54F
        ),
        ScavengeMinigameSpec(
            id = "junk_sp_5",
            locationId = LocationId.SPACE,
            title = "Глушение частоты дрона-патруля",
            taskHint = "Зажми палец и удерживай волну глушилки в зелёном окне!",
            mechanic = ScavengeMechanic.SPACE_FREQ_HOLD,
            timeLimitSec = 60,
            accentHex = 0xFFE040FB
        ),

        // === ГЛУБИНЫ (5) ===
        ScavengeMinigameSpec(
            id = "junk_sea_1",
            locationId = LocationId.SEA,
            title = "Сонарный поиск затонувшего сундука",
            taskHint = "Сканируй дно нажатиями и найди сундук в иле до приплыва патруля!",
            mechanic = ScavengeMechanic.SEA_SONAR_HUNT,
            timeLimitSec = 60,
            accentHex = 0xFF18FFFF
        ),
        ScavengeMinigameSpec(
            id = "junk_sea_2",
            locationId = LocationId.SEA,
            title = "Стравливание давления гермолюка",
            taskHint = "Поверни вентили давления точно на зелёные отметки!",
            mechanic = ScavengeMechanic.SEA_VALVE_ALIGN,
            timeLimitSec = 60,
            accentHex = 0xFF40C4FF
        ),
        ScavengeMinigameSpec(
            id = "junk_sea_3",
            locationId = LocationId.SEA,
            title = "Вскрытие гигантской тридакны",
            taskHint = "Быстрыми тапами расколи створки раковины за 1 минуту!",
            mechanic = ScavengeMechanic.SEA_CLAM_PRY_TAP,
            timeLimitSec = 60,
            accentHex = 0xFFFFAB40
        ),
        ScavengeMinigameSpec(
            id = "junk_sea_4",
            locationId = LocationId.SEA,
            title = "Проводка клешни в течении",
            taskHint = "Перетащи манипулятор к капсуле сквозь подводное течение!",
            mechanic = ScavengeMechanic.SEA_CURRENT_GUIDE,
            timeLimitSec = 60,
            accentHex = 0xFF64FFDA
        ),
        ScavengeMinigameSpec(
            id = "junk_sea_5",
            locationId = LocationId.SEA,
            title = "Активация рун алтаря Атлантиды",
            taskHint = "Поочерёдно зажги все морские глифы замка!",
            mechanic = ScavengeMechanic.SEA_GLYPH_SEQUENCE,
            timeLimitSec = 60,
            accentHex = 0xFFFFD54F
        ),

        // === ЗИМА (5) ===
        ScavengeMinigameSpec(
            id = "junk_win_1",
            locationId = LocationId.WINTER,
            title = "Бурение ледяного керна",
            taskHint = "Удерживай бур, отпуская при перегреве выше оранжевой черты!",
            mechanic = ScavengeMechanic.WINTER_ICE_DRILL,
            timeLimitSec = 60,
            accentHex = 0xFF80D8FF
        ),
        ScavengeMinigameSpec(
            id = "junk_win_2",
            locationId = LocationId.WINTER,
            title = "Расчистка снежного завала",
            taskHint = "Води пальцем по сугробу, чтобы откопать посылку за 60 сек!",
            mechanic = ScavengeMechanic.WINTER_SNOW_CLEAR,
            timeLimitSec = 60,
            accentHex = 0xFFE0F7FA
        ),
        ScavengeMinigameSpec(
            id = "junk_win_3",
            locationId = LocationId.WINTER,
            title = "Подбор шифра крио-сейфа",
            taskHint = "Вращай диск замка и фиксируй зелёные метки ригелей!",
            mechanic = ScavengeMechanic.WINTER_FROST_DIAL,
            timeLimitSec = 60,
            accentHex = 0xFFFFD54F
        ),
        ScavengeMinigameSpec(
            id = "junk_win_4",
            locationId = LocationId.WINTER,
            title = "Развязывание ледяных узлов саней",
            taskHint = "Быстро кликай по замёрзшим узлам, чтобы открыть мешок!",
            mechanic = ScavengeMechanic.WINTER_KNOT_UNTIE,
            timeLimitSec = 60,
            accentHex = 0xFFFF80AB
        ),
        ScavengeMinigameSpec(
            id = "junk_win_5",
            locationId = LocationId.WINTER,
            title = "Глушение полярного метео-маяка",
            taskHint = "Замкни все обледеневшие реле передатчика по очереди!",
            mechanic = ScavengeMechanic.WINTER_BEACON_JAM,
            timeLimitSec = 60,
            accentHex = 0xFF69F0AE
        )
    )

    fun getScavengeMinigamesFor(locationId: LocationId): List<ScavengeMinigameSpec> =
        scavengeMinigames.filter { it.locationId == locationId }
            .ifEmpty { scavengeMinigames.filter { it.locationId == LocationId.SPACE } }

    val spaceClients: List<ClientSpec> = listOf(
        ClientSpec("sp_c1", "Андроид-гейша", "Артистка орбитального театра", LocationId.SPACE, "char_android_geisha", "Щедрый"),
        ClientSpec("sp_c2", "Лорд Вейн", "Аристократ и коллекционер", LocationId.SPACE, "char_aristocrat", "Скупой"),
        ClientSpec("sp_c3", "Ботаник Грин", "Исследователь ксено-флоры", LocationId.SPACE, "char_botanist", "Честный"),
        ClientSpec("sp_c4", "Охотник за головами", "Наёмник с окраины галактики", LocationId.SPACE, "char_bounty_hunter", "Подозрительный"),
        ClientSpec("sp_c5", "Космо-повар Боб", "Шеф космического камбуза", LocationId.SPACE, "char_chef", "Обычный"),
        ClientSpec("sp_c6", "Антиквар Ковальски", "Ценитель земных раритетов", LocationId.SPACE, "char_collector", "Щедрый"),
        ClientSpec("sp_c7", "Хакер Вектор", "Мастер кибер-взлома", LocationId.SPACE, "char_hacker", "Подозрительный"),
        ClientSpec("sp_c8", "Инспектор Руссо", "Ревизор торгового сектора", LocationId.SPACE, "char_inspector", "Честный"),
        ClientSpec("sp_c9", "Механик Вася", "Инженер ремонтного дока", LocationId.SPACE, "char_mechanic", "Честный"),
        ClientSpec("sp_c10", "Доктор Новак", "Врач орбитального госпиталя", LocationId.SPACE, "char_medic", "Обычный"),
        ClientSpec("sp_c11", "Торговец Зорг", "Владелец грузового челнока", LocationId.SPACE, "char_merchant", "Скупой"),
        ClientSpec("sp_c12", "Шахтёр Гордон", "Добытчик редких изотопов", LocationId.SPACE, "char_miner", "Обычный"),
        ClientSpec("sp_c13", "Монах Ордена Звёзд", "Хранитель древних хроник", LocationId.SPACE, "char_monk", "Честный"),
        ClientSpec("sp_c14", "Скиталец Каин", "Исследователь заброшенных баз", LocationId.SPACE, "char_nomad", "Обычный"),
        ClientSpec("sp_c15", "Пират Флинт", "Капитан корсарского корвета", LocationId.SPACE, "char_pirate", "Подозрительный"),
        ClientSpec("sp_c16", "Профессор Смит", "Ксеноархеолог академии", LocationId.SPACE, "char_professor", "Щедрый"),
        ClientSpec("sp_c17", "Дроид-курьер", "Старый почтовый робот", LocationId.SPACE, "char_robot", "Обычный"),
        ClientSpec("sp_c18", "Рок-звезда Джекс", "Гитарист галактического тура", LocationId.SPACE, "char_rockstar", "Щедрый"),
        ClientSpec("sp_c19", "Контрабандист Рик", "Перевозчик тайных грузов", LocationId.SPACE, "char_smuggler", "Подозрительный"),
        ClientSpec("sp_c20", "Турист Том", "Охотник за дешёвыми сувенирами", LocationId.SPACE, "char_tourist", "Скупой")
    )

    val seaClients: List<ClientSpec> = (1..15).map { i ->
        val names = listOf(
            "Капитан Бартоломью", "Русалка Ариэлла", "Водолаз Петрович",
            "Осьминог Октавиус", "Жрица Таласса", "Робот Краб-9",
            "Шаманка рифов", "Акула Финн", "Доктор Моро",
            "Полярный капитан", "Человек-амфибия", "Юнга-ныряльщик",
            "Ведьма Урсула", "Мудрец Тортуга", "Адмирал флота"
        )
        val traits = listOf("Подозрительный", "Щедрый", "Честный", "Скупой")
        ClientSpec(
            id = "sea_c%02d".format(i),
            name = names[i - 1],
            title = "Обитатель Глубоководного сектора",
            locationId = LocationId.SEA,
            drawableName = "char_sea_%02d".format(i),
            trait = traits[i % traits.size]
        )
    }

    val winterClients: List<ClientSpec> = (1..5).map { i ->
        val names = listOf(
            "Эльф-мастер Тинкер", "Зимняя чародейка", "Олень-почтальон Рудольф",
            "Пряничный барон Хруст", "Капитан Умка"
        )
        val traits = listOf("Честный", "Щедрый", "Обычный", "Скупой", "Честный")
        ClientSpec(
            id = "winter_c%02d".format(i),
            name = names[i - 1],
            title = "Гость Полярной Резиденции",
            locationId = LocationId.WINTER,
            drawableName = "char_winter_%02d".format(i),
            trait = traits[i - 1]
        )
    }

    val allClients: List<ClientSpec> = spaceClients + seaClients + winterClients

    val funnyTrashMessages: List<String> = listOf(
        "Левый носок космонавта с биркой «Не терять» (+15 🪙 за ветошь).",
        "Пустая консервная банка «Завтрак туриста 3026» (+12 🪙).",
        "Моток уже пожеванной синей изоленты (+20 🪙).",
        "Инструкция от тостера на неизвестном языке (+10 🪙).",
        "Погнутая вилка из столовой орбитальной станции (+18 🪙).",
        "Старый календарь за 2026 год с отметкой «Сделать игру» (+25 🪙)."
    )

    val codexCategories: List<CodexCategory> = listOf(
        CodexCategory(
            id = "shop",
            icon = "🏪",
            title = "Лавка, посетители и торг",
            accentHex = 0xFFFFD54F,
            entries = listOf(
                CodexEntry(
                    title = "Как работают посетители в зале",
                    badge = "СДЕЛКИ",
                    summary = "В ломбард заходят поставщики с поломанными вещами и покупатели, желающие купить товар с витрины.",
                    tips = listOf(
                        "Используйте ползунок цены, чтобы сбить цену покупки или поднять цену продажи.",
                        "Следите за показателем «Шанс сделки»: при двух неудачных попытках торга клиент уйдёт.",
                        "Щедрые клиенты готовы платить существенно выше номинала."
                    )
                ),
                CodexEntry(
                    title = "Голо-витрина и пассивные продажи",
                    badge = "ВИТРИНА",
                    summary = "Отреставрированные артефакты можно выставить на витрину по выбранной цене.",
                    tips = listOf(
                        "Пока вы работаете в мастерской или на свалке, покупатели периодически забирают товары с витрины сами.",
                        "Открывайте новые уровни и VIP, чтобы увеличить вместимость витрины и склада."
                    )
                )
            )
        ),
        CodexCategory(
            id = "repair",
            icon = "🔧",
            title = "Мастерская, инструменты и прочность",
            accentHex = 0xFF00E5FF,
            entries = listOf(
                CodexEntry(
                    title = "72 уникальные мини-игры реставрации",
                    badge = "ВЕРСТАК",
                    summary = "В каждом из трёх секторов (Космос, Глубины, Зима) доступно по 24 уникальных мини-игры ремонта.",
                    tips = listOf(
                        "В Космосе и Глубинах действует 11 категорий поломок.",
                        "В Полярной Резиденции (Зима) используется строго 8 базовых категорий поломок.",
                        "Инструменты 3-го уровня обладают бесконечной прочностью и скоростью x2.5–x2.75."
                    )
                ),
                CodexEntry(
                    title = "Износ и починка инструментов",
                    badge = "ПРОЧНОСТЬ",
                    summary = "Инструменты 1-го и 2-го уровней расходуют прочность при каждом ремонте.",
                    tips = listOf(
                        "Когда прочность падает до нуля, инструмент блокируется — почините его за кредиты прямо на верстаке или во вкладке инструментов.",
                        "Прочность всех инструментов автоматически сохраняется между запусками игры."
                    )
                ),
                CodexEntry(
                    title = "Дедовский способ (кустарный ремонт)",
                    badge = "РИСК ПОЛИЦИИ",
                    summary = "Если нужного инструмента нет, можно починить вещь подручными средствами, но с потерей качества.",
                    tips = listOf(
                        "Кустарный ремонт снижает итоговую стоимость артефакта и может привлечь проверку полиции.",
                        "Держите под рукой резерв кредитов на случай инспекции."
                    )
                )
            )
        ),
        CodexCategory(
            id = "scavenge",
            icon = "🛸",
            title = "Вылазки на свалку (60 секунд)",
            accentHex = 0xFFFF5252,
            entries = listOf(
                CodexEntry(
                    title = "15 мини-игр на время (по 5 на локацию)",
                    badge = "ТАЙМЕР 1:00",
                    summary = "Вылазка тратит энергию ⚡ и запускает одну из 5 уникальных мини-игр текущего сектора на 60 секунд.",
                    tips = listOf(
                        "Если успеете выполнить задачу мини-игры до истечения минуты — получите редкий артефакт на склад.",
                        "Если время 00:00 выйдет — сработает сигнализация и вас перехватит охрана!"
                    )
                )
            )
        ),
        CodexCategory(
            id = "sectors",
            icon = "🌌",
            title = "Сектора, перелёты и офлайн-доход",
            accentHex = 0xFF69F0AE,
            entries = listOf(
                CodexEntry(
                    title = "Три игровых сектора",
                    badge = "ЛОКАЦИИ",
                    summary = "Переключайтесь между Космическим, Глубоководным и Полярным секторами в окне выбора локаций.",
                    tips = listOf(
                        "В каждом секторе свой набор артефактов, инструментов, клиентов, стражей и фонов лавки.",
                        "Во время вашего отсутствия лавка продолжает приносить офлайн-доход."
                    )
                )
            )
        )
    )
}
