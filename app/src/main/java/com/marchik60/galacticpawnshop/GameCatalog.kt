package com.marchik60.galacticpawnshop

object GameCatalog {

    // Свои инструменты для каждой локации. Все инструменты могут ломаться и чиниться мини-игрой.
    val spaceTools: List<ToolSpec> = listOf(
        ToolSpec("sp_clean_1", "Старая тряпка", LocationId.SPACE, DamageType.DUST, 1, "tool_clean_1", 120, 0, 38, 1.0f, "ПОРВАНА", "Зашить дырку", "Космо-ветошь. Ресурс на 2–3 артефакта."),
        ToolSpec("sp_clean_2", "Турбо-щётка", LocationId.SPACE, DamageType.DUST, 2, "tool_clean_2", 1100, 4, 85, 1.65f, "ОБЛЫСЕЛА", "Перебить ворс", "Орбитальная щётка. Ресурс на 5–6 вещей."),
        ToolSpec("sp_clean_3", "Пылесос «Вихрь»", LocationId.SPACE, DamageType.DUST, 3, "tool_clean_3", 3400, 22, 160, 2.5f, "ЗАБИТ ФИЛЬТР", "Продуть турбину", "Ионный очиститель. Высокий ресурс (~12 вещей)."),

        ToolSpec("sp_rust_1", "Кордщётка", LocationId.SPACE, DamageType.RUST, 1, "tool_rust_1", 200, 0, 38, 1.0f, "ЗАТУПИЛАСЬ", "Заточить зубья", "Сдирает нагар с обшивки. Ресурс на 2–3 вещи."),
        ToolSpec("sp_rust_2", "Шлифмашинка", LocationId.SPACE, DamageType.RUST, 2, "tool_rust_2", 1400, 6, 85, 1.7f, "СТЁРТА", "Сменить диск", "Дисковая шлифовка. Ресурс на 5–6 вещей."),
        ToolSpec("sp_rust_3", "УЗ-скребок", LocationId.SPACE, DamageType.RUST, 3, "tool_rust_3", 4100, 28, 160, 2.6f, "СБИТ КВАРЦ", "Настроить излучатель", "Ультразвуковой скребок. Высокий ресурс."),

        ToolSpec("sp_solder_1", "Паяльник 40Вт", LocationId.SPACE, DamageType.WIRING, 1, "tool_solder_1", 260, 0, 40, 1.0f, "ПЕРЕГОРЕЛ", "Заменить жало", "Простой паяльник. Хватает на 2–3 платы."),
        ToolSpec("sp_solder_2", "Паяльная станция", LocationId.SPACE, DamageType.WIRING, 2, "tool_solder_2", 1750, 9, 90, 1.75f, "СБОЙ НАГРЕВА", "Перепаять спираль", "Точный прогрев плат. Ресурс на 5–6 вещей."),
        ToolSpec("sp_solder_3", "Лазер-паяльник", LocationId.SPACE, DamageType.WIRING, 3, "tool_solder_3", 4900, 34, 160, 2.7f, "РАСФОКУС", "Откалибровать линзу", "Микро-лазер. Сверхбыстрая пайка."),

        ToolSpec("sp_weld_1", "Суперклей", LocationId.SPACE, DamageType.CRACK, 1, "tool_weld_1", 160, 0, 35, 1.0f, "ЗАСОХ", "Прочистить носик", "Схватывает трещины. Хватает на 2–3 вещи."),
        ToolSpec("sp_weld_2", "Инвертор сварки", LocationId.SPACE, DamageType.CRACK, 2, "tool_weld_2", 1950, 11, 85, 1.7f, "НЕТ ЭЛЕКТРОДОВ", "Зарядить катушку", "Надёжная сварка корпуса. Ресурс на 5–6 вещей."),
        ToolSpec("sp_weld_3", "Синтезатор", LocationId.SPACE, DamageType.CRACK, 3, "tool_weld_3", 5400, 38, 160, 2.6f, "ПЕРЕГРЕВ ЯДРА", "Охладить контур", "Атомный синтез брони. Высокий ресурс."),

        ToolSpec("sp_calib_1", "Карманная лупа", LocationId.SPACE, DamageType.CALIB, 1, "tool_calib_1", 220, 0, 40, 1.0f, "ПОЦАРАПАНА", "Отполировать стекло", "Для тонкой настройки. Хватает на 2–3 вещи."),
        ToolSpec("sp_calib_2", "Кварц-калибратор", LocationId.SPACE, DamageType.CALIB, 2, "tool_calib_2", 1600, 8, 90, 1.7f, "РАССТРОЕН", "Настроить камертон", "Резонансная настройка. Ресурс на 5–6 вещей."),
        ToolSpec("sp_calib_3", "Хроно-резонатор", LocationId.SPACE, DamageType.CALIB, 3, "tool_calib_3", 4700, 32, 160, 2.6f, "СБОЙ ФАЗЫ", "Синхронизировать", "Абсолютная точность настройки.")
    )

    val seaTools: List<ToolSpec> = listOf(
        ToolSpec("sea_clean_1", "Морская губка", LocationId.SEA, DamageType.DUST, 1, "tool_sea_clean_1", 140, 0, 38, 1.0f, "ПОРВАНА", "Промыть губку", "Натуральная губка от ила. Хватает на 2–3 вещи."),
        ToolSpec("sea_clean_2", "Турбо-ёрш", LocationId.SEA, DamageType.DUST, 2, "tool_sea_clean_2", 1200, 5, 85, 1.65f, "ЗАБИТ ТИНОЙ", "Очистить лопасти", "Подводная щётка. Ресурс на 5–6 вещей."),
        ToolSpec("sea_clean_3", "Гидро-вихрь", LocationId.SEA, DamageType.DUST, 3, "tool_sea_clean_3", 3600, 24, 160, 2.5f, "УПАЛО ДАВЛЕНИЕ", "Продуть сопло", "Водомёт высокого давления. Высокий ресурс."),

        ToolSpec("sea_rust_1", "Устричный нож", LocationId.SEA, DamageType.RUST, 1, "tool_sea_rust_1", 220, 0, 38, 1.0f, "ЗАТУПИЛСЯ", "Наточить клинок", "Сбивает ракушки и ржавчину. На 2–3 вещи."),
        ToolSpec("sea_rust_2", "Пневмо-шабер", LocationId.SEA, DamageType.RUST, 2, "tool_sea_rust_2", 1500, 7, 85, 1.7f, "ТРАВИТ ВОЗДУХ", "Сменить манжету", "Подводная шлифовка. Ресурс на 5–6 вещей."),
        ToolSpec("sea_rust_3", "Соник Атлантиды", LocationId.SEA, DamageType.RUST, 3, "tool_sea_rust_3", 4300, 29, 160, 2.6f, "СБИТ КРИСТАЛЛ", "Настроить резонанс", "Ультразвук древних. Высокий ресурс."),

        ToolSpec("sea_solder_1", "Гермо-паяльник", LocationId.SEA, DamageType.WIRING, 1, "tool_sea_solder_1", 280, 0, 40, 1.0f, "ПРОБИТ ИЗОЛЯТОР", "Заменить жало", "Паяльник для сырых контактов. На 2–3 вещи."),
        ToolSpec("sea_solder_2", "Пост батискафа", LocationId.SEA, DamageType.WIRING, 2, "tool_sea_solder_2", 1850, 10, 90, 1.75f, "СКАЧОК ТОКА", "Перепаять реле", "Импульсная станция. Ресурс на 5–6 вещей."),
        ToolSpec("sea_solder_3", "Трезубец-дуга", LocationId.SEA, DamageType.WIRING, 3, "tool_sea_solder_3", 5100, 35, 160, 2.7f, "РАЗРЯЖЕН", "Зарядить катушку", "Плазменная дуга глубин. Сверхбыстрая работа."),

        ToolSpec("sea_weld_1", "Коралловый клей", LocationId.SEA, DamageType.CRACK, 1, "tool_sea_weld_1", 180, 0, 35, 1.0f, "ЗАТВЕРДЕЛ", "Пробить тюбик", "Водостойкая смола. Хватает на 2–3 вещи."),
        ToolSpec("sea_weld_2", "Подводный резак", LocationId.SEA, DamageType.CRACK, 2, "tool_sea_weld_2", 2050, 12, 85, 1.7f, "НЕТ КИСЛОРОДА", "Заправить баллон", "Кислородно-дуговая сварка. Ресурс на 5–6 вещей."),
        ToolSpec("sea_weld_3", "Синтезатор жемчуга", LocationId.SEA, DamageType.CRACK, 3, "tool_sea_weld_3", 5600, 40, 160, 2.6f, "ТУСКЛАЯ СФЕРА", "Очистить жемчужину", "Восстанавливает металл и фарфор. Высокий ресурс."),

        ToolSpec("sea_calib_1", "Подзорная линза", LocationId.SEA, DamageType.CALIB, 1, "tool_sea_calib_1", 240, 0, 40, 1.0f, "ЗАПОТЕЛА", "Протереть оптику", "Для калибровки компасов. На 2–3 вещи."),
        ToolSpec("sea_calib_2", "Астролябия-тюнер", LocationId.SEA, DamageType.CALIB, 2, "tool_sea_calib_2", 1700, 9, 90, 1.7f, "СБИТА ШКАЛА", "Выставить меридиан", "Морской калибратор. Ресурс на 5–6 вещей."),
        ToolSpec("sea_calib_3", "Эхо-сфера Бездны", LocationId.SEA, DamageType.CALIB, 3, "tool_sea_calib_3", 4900, 33, 160, 2.6f, "ТИХИЙ ЗВОН", "Настроить камертон", "Сонарная точность. Высокий ресурс.")
    )

    val winterTools: List<ToolSpec> = listOf(
        ToolSpec("win_clean_1", "Пуховая варежка", LocationId.WINTER, DamageType.DUST, 1, "tool_win_clean_1", 120, 0, 38, 1.0f, "ПРОМОКЛА", "Просушить шерсть", "Смахивает снег и изморозь. На 2–3 вещи."),
        ToolSpec("win_clean_2", "Щётка с бубенцом", LocationId.WINTER, DamageType.DUST, 2, "tool_win_clean_2", 1050, 4, 85, 1.65f, "РАСТРЕПАЛАСЬ", "Причесать ворс", "Праздничная щетка эльфов. На 5–6 вещей."),
        ToolSpec("win_clean_3", "Вихрь Северного ветра", LocationId.WINTER, DamageType.DUST, 3, "tool_win_clean_3", 3300, 20, 160, 2.5f, "СБИТ ПОТОК", "Зарядить кристаллом", "Мгновенно сдувает сугробы. Высокий ресурс."),

        ToolSpec("win_rust_1", "Леденцовый скребок", LocationId.WINTER, DamageType.RUST, 1, "tool_win_rust_1", 190, 0, 38, 1.0f, "ЗАТУПИЛСЯ", "Заточить кромку", "Скалывает корку льда. Хватает на 2–3 вещи."),
        ToolSpec("win_rust_2", "Тепловой фен", LocationId.WINTER, DamageType.RUST, 2, "tool_win_rust_2", 1350, 6, 85, 1.7f, "ОСТЫЛА СПИРАЛЬ", "Прогреть тен", "Бережно топит наледь. Ресурс на 5–6 вещей."),
        ToolSpec("win_rust_3", "Луч Солнцестояния", LocationId.WINTER, DamageType.RUST, 3, "tool_win_rust_3", 4000, 26, 160, 2.6f, "ПОТУСКНЕЛ", "Протереть руны", "Тёплый солнечный фонарь. Высокий ресурс."),

        ToolSpec("win_solder_1", "Паяльник эльфа", LocationId.WINTER, DamageType.WIRING, 1, "tool_win_solder_1", 250, 0, 40, 1.0f, "ПЕРЕГОРЕЛ", "Заменить жало", "Чинит гирлянды и игрушки. На 2–3 вещи."),
        ToolSpec("win_solder_2", "Верстак игрушечника", LocationId.WINTER, DamageType.WIRING, 2, "tool_win_solder_2", 1700, 9, 90, 1.75f, "ЗАЕЛИ ШЕСТЕРНИ", "Смазать механизм", "Ювелирная пайка схем. На 5–6 вещей."),
        ToolSpec("win_solder_3", "Жезл Звёздной искры", LocationId.WINTER, DamageType.WIRING, 3, "tool_win_solder_3", 4800, 32, 160, 2.7f, "ПОГАСЛА ЗВЕЗДА", "Зажечь искру", "Волшебная пайка контактов. Высокий ресурс."),

        ToolSpec("win_weld_1", "Хвойная смола", LocationId.WINTER, DamageType.CRACK, 1, "tool_win_weld_1", 160, 0, 35, 1.0f, "ЗАГУСТЕЛА", "Подогреть флакон", "Склеивает стекло и дерево. На 2–3 вещи."),
        ToolSpec("win_weld_2", "Горн мастерской", LocationId.WINTER, DamageType.CRACK, 2, "tool_win_weld_2", 1900, 11, 85, 1.7f, "ПОТУХ ОГОНЬ", "Раздуть угли", "Запаивает трещины. Ресурс на 5–6 вещей."),
        ToolSpec("win_weld_3", "Молот Санты", LocationId.WINTER, DamageType.CRACK, 3, "tool_win_weld_3", 5200, 36, 160, 2.6f, "РАССЫПАЛАСЬ ПЫЛЬ", "Посыпать звёздами", "Куёт игрушки как новые. Высокий ресурс."),

        ToolSpec("win_calib_1", "Монокль часовщика", LocationId.WINTER, DamageType.CALIB, 1, "tool_win_calib_1", 210, 0, 40, 1.0f, "ЗАИНДЕВЕЛ", "Отполировать линзу", "Для настройки курантов. На 2–3 вещи."),
        ToolSpec("win_calib_2", "Хрустальный камертон", LocationId.WINTER, DamageType.CALIB, 2, "tool_win_calib_2", 1550, 8, 90, 1.7f, "СБИТ ТОН", "Настроить звон", "Чистый праздничный резонанс. На 5–6 вещей."),
        ToolSpec("win_calib_3", "Ключ Сияния", LocationId.WINTER, DamageType.CALIB, 3, "tool_win_calib_3", 4600, 30, 160, 2.6f, "СБИТ ХОД", "Завести пружину", "Точность до полуночи. Высокий ресурс.")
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
        maxDurability = 99999,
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

    // На время тестирования водный и новогодний сектора открыты с 1 уровня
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
        ),
        LocationSpec(
            id = LocationId.TIME,
            name = "Хроно-Архив",
            subtitle = "Уровни 76–100 • Скоро в обновлении",
            minPlayerLevel = 76,
            maxPlayerLevel = 100,
            regularBgs = emptyList(),
            premiumBgs = emptyList(),
            animBgs = emptyList(),
            junkyardBg = "",
            junkyardTitle = "",
            guardDrawable = "guard_space",
            guardTitle = "Страж времени",
            laptopDrawable = "laptop_space",
            policeDrawable = "char_space_police",
            policeTitle = "Патруль Времени",
            isLocked = true
        )
    )

    val spaceArtifacts: List<ArtifactSpec> = listOf(
        ArtifactSpec("sp_battery", "Ионная батарея", "Энергоблок малого челнока", 260, ItemRarity.COMMON, LocationId.SPACE, "item_battery", DamageType.WIRING, DamageType.DUST),
        ArtifactSpec("sp_bio_filter", "Био-фильтр станции", "Очиститель атмосферы от спор", 310, ItemRarity.COMMON, LocationId.SPACE, "item_bio_filter", DamageType.DUST),
        ArtifactSpec("sp_black_box", "Чёрный ящик", "Самописец разбитого фрегата", 760, ItemRarity.RARE, LocationId.SPACE, "item_black_box", DamageType.CRACK, DamageType.WIRING),
        ArtifactSpec("sp_blaster", "Плазменный бластер", "Импульсный пистолет пирата", 590, ItemRarity.RARE, LocationId.SPACE, "item_blaster", DamageType.WIRING, DamageType.RUST),
        ArtifactSpec("sp_camera", "Орбитальная камера", "Оптика разведывательного зонда", 440, ItemRarity.COMMON, LocationId.SPACE, "item_camera", DamageType.CALIB, DamageType.DUST),
        ArtifactSpec("sp_captain_log", "Журнал капитана", "Бортовой планшет в титане", 410, ItemRarity.COMMON, LocationId.SPACE, "item_captain_log", DamageType.CRACK),
        ArtifactSpec("sp_compass", "Квантовый компас", "Указатель гиперпространства", 630, ItemRarity.RARE, LocationId.SPACE, "item_compass", DamageType.CALIB, DamageType.WIRING),
        ArtifactSpec("sp_compass_ring", "Кольцо навигатора", "Астролябический перстень пилота", 520, ItemRarity.RARE, LocationId.SPACE, "item_compass_ring", DamageType.RUST, DamageType.CALIB),
        ArtifactSpec("sp_cryo_flask", "Крио-колба", "Контейнер глубокой заморозки", 480, ItemRarity.COMMON, LocationId.SPACE, "item_cryo_flask", DamageType.CRACK, DamageType.DUST),
        ArtifactSpec("sp_crypto_safe", "Крипто-сейф", "Взломанный сейф контрабандистов", 1250, ItemRarity.LEGENDARY, LocationId.SPACE, "item_crypto_safe", DamageType.CRACK, DamageType.WIRING),
        ArtifactSpec("sp_distiller", "Синтезатор воды", "Мембранный опреснитель станции", 380, ItemRarity.COMMON, LocationId.SPACE, "item_distiller", DamageType.DUST, DamageType.RUST),
        ArtifactSpec("sp_flamethrower", "Резак-огнемёт", "Горелка для вскрытия шлюзов", 840, ItemRarity.RARE, LocationId.SPACE, "item_flamethrower", DamageType.WIRING, DamageType.RUST),
        ArtifactSpec("sp_gameboy", "Космо-приставка", "Карманная консоль с Земли", 320, ItemRarity.COMMON, LocationId.SPACE, "item_gameboy", DamageType.WIRING, DamageType.DUST),
        ArtifactSpec("sp_gramophone", "Голо-граммофон", "Ретро-проигрыватель с голограммой", 710, ItemRarity.RARE, LocationId.SPACE, "item_gramophone", DamageType.CALIB, DamageType.CRACK),
        ArtifactSpec("sp_grav_boots", "Грави-ботинки", "Магнитные сапоги для выхода в вакуум", 460, ItemRarity.COMMON, LocationId.SPACE, "item_grav_boots", DamageType.RUST, DamageType.DUST),
        ArtifactSpec("sp_guitar", "Звёздная гитара", "Электрогитара из углепластика", 650, ItemRarity.RARE, LocationId.SPACE, "item_guitar", DamageType.CRACK),
        ArtifactSpec("sp_helmet", "Шлем скафандра", "Гермошлем с треснутым визором", 390, ItemRarity.COMMON, LocationId.SPACE, "item_helmet", DamageType.DUST, DamageType.CRACK),
        ArtifactSpec("sp_holo_globe", "Голо-глобус Земли", "Архивная карта Старой Земли", 910, ItemRarity.RARE, LocationId.SPACE, "item_holo_globe", DamageType.CALIB, DamageType.WIRING),
        ArtifactSpec("sp_holo_projector", "Мини-проектор", "Карманный голографический модуль", 510, ItemRarity.COMMON, LocationId.SPACE, "item_holo_projector", DamageType.WIRING, DamageType.CALIB),
        ArtifactSpec("sp_holocube", "Галактический голокуб", "Эксклюзив со свалки: карта всех врат", 1600, ItemRarity.LEGENDARY, LocationId.SPACE, "item_holocube", DamageType.CALIB, DamageType.WIRING, junkyardOnly = true),
        ArtifactSpec("sp_jetpack", "Реактивный ранец", "Маневровый ранец с двумя соплами", 1120, ItemRarity.LEGENDARY, LocationId.SPACE, "item_jetpack", DamageType.RUST, DamageType.WIRING),
        ArtifactSpec("sp_samovar", "Марсианский самовар", "Медный сувенир первой колонии", 610, ItemRarity.RARE, LocationId.SPACE, "item_mars_samovar", DamageType.RUST, DamageType.DUST),
        ArtifactSpec("sp_medkit", "Космо-аптечка", "Набор экстренной нано-помощи", 290, ItemRarity.COMMON, LocationId.SPACE, "item_medkit", DamageType.DUST),
        ArtifactSpec("sp_drone", "Мини-дроид", "Автономный дрон-разведчик", 880, ItemRarity.RARE, LocationId.SPACE, "item_mini_drone", DamageType.WIRING, DamageType.CALIB),
        ArtifactSpec("sp_nav_chip", "Навигационный чип", "Процессор расчёта прыжков", 670, ItemRarity.RARE, LocationId.SPACE, "item_nav_chip", DamageType.CALIB, DamageType.WIRING),
        ArtifactSpec("sp_cutter", "Плазменный резак", "Инженерный инструмент шахтёра", 940, ItemRarity.RARE, LocationId.SPACE, "item_plasma_cutter", DamageType.WIRING, DamageType.RUST),
        ArtifactSpec("sp_lamp", "Плазменная лампа", "Светильник с разрядом молний", 340, ItemRarity.COMMON, LocationId.SPACE, "item_plasma_lamp", DamageType.WIRING, DamageType.CRACK),
        ArtifactSpec("sp_glove", "Силовая перчатка", "Экзо-перчатка для тяжёлых грузов", 730, ItemRarity.RARE, LocationId.SPACE, "item_power_glove", DamageType.WIRING, DamageType.RUST),
        ArtifactSpec("sp_radar", "Портативный радар", "Сканер астероидных полей", 540, ItemRarity.COMMON, LocationId.SPACE, "item_radar", DamageType.CALIB, DamageType.WIRING),
        ArtifactSpec("sp_robot_head", "Голова андроида", "Память старого киборга-навигатора", 1320, ItemRarity.LEGENDARY, LocationId.SPACE, "item_robot_head", DamageType.WIRING, DamageType.CRACK),
        ArtifactSpec("sp_turbine", "Турбо-самокат", "Скутер на ионной тяге", 810, ItemRarity.RARE, LocationId.SPACE, "item_scooter_turbine", DamageType.CRACK, DamageType.RUST),
        ArtifactSpec("sp_jelly", "Космический студень", "Редкий био-организм в капсуле", 780, ItemRarity.RARE, LocationId.SPACE, "item_space_jelly", DamageType.CALIB, DamageType.DUST),
        ArtifactSpec("sp_tape", "Кассетный плеер", "Винтажный плеер с магнитной лентой", 410, ItemRarity.COMMON, LocationId.SPACE, "item_tape_player", DamageType.WIRING, DamageType.DUST),
        ArtifactSpec("sp_toaster", "Умный тостер", "Говорящий тостер с орбитальной кухни", 280, ItemRarity.COMMON, LocationId.SPACE, "item_toaster", DamageType.DUST, DamageType.WIRING),
        ArtifactSpec("sp_translator", "Космо-переводчик", "Синхронный переводчик 4000 языков", 640, ItemRarity.RARE, LocationId.SPACE, "item_translator", DamageType.CALIB, DamageType.WIRING),
        ArtifactSpec("sp_turret", "Ядро турели", "Охранный модуль космической базы", 1240, ItemRarity.LEGENDARY, LocationId.SPACE, "item_turret_core", DamageType.CRACK, DamageType.WIRING),
        ArtifactSpec("sp_visor", "Визор скафандра", "Тактический дисплей на глаза", 480, ItemRarity.COMMON, LocationId.SPACE, "item_visor", DamageType.CALIB, DamageType.CRACK),
        ArtifactSpec("sp_warp_core", "Сердечник варп-ядра", "Эксклюзив со свалки: сердце звездолёта", 1850, ItemRarity.LEGENDARY, LocationId.SPACE, "item_warp_core", DamageType.CALIB, DamageType.WIRING, junkyardOnly = true),
        ArtifactSpec("sp_watch", "Часы навигатора", "Хронометр нулевого меридиана", 500, ItemRarity.COMMON, LocationId.SPACE, "item_watch", DamageType.CALIB, DamageType.RUST),
        ArtifactSpec("sp_smartphone", "Древний смартфон", "Стеклянный моноблок начала XXI века", 360, ItemRarity.COMMON, LocationId.SPACE, "item_smartphone", DamageType.CRACK, DamageType.WIRING)
    )

    val seaArtifacts: List<ArtifactSpec> = (1..30).map { i ->
        val names = listOf(
            "Бронзовый секстант", "Древнегреческая амфора", "Компас чёрной жемчужины",
            "Медный водолазный шлем", "Сундук Дейви Джонса", "Трезубец Посейдона",
            "Подзорная труба корсара", "Кристалл Атлантиды", "Корабельный рында-колокол",
            "Бутылка с картой сокровищ", "Корона владыки глубин", "Манометр батискафа",
            "Якорь летучего голландца", "Раковина-горн тритона", "Морской хронометр",
            "Фонарь-удильщик", "Янтарь с древней рыбкой", "Сабля адмирала",
            "Гидролокатор «Сонар-М»", "Жемчужина Сирены", "Штурвал галеона",
            "Астролябия мореплавателя", "Гарпун-пушка", "Скрижаль Атлантиды",
            "Слеза Левиафана", "Судовой телеграф", "Пиратский пиастр",
            "Парусник в бутылке", "Клешня меха-краба", "Сердце Океана"
        )
        val isExclusive = (i == 8 || i == 30)
        val rarity = when {
            isExclusive || i in listOf(5, 6, 11, 20) -> ItemRarity.LEGENDARY
            i in listOf(1, 3, 13, 15, 18, 22, 24, 25) -> ItemRarity.RARE
            else -> ItemRarity.COMMON
        }
        val baseVal = when (rarity) {
            ItemRarity.LEGENDARY -> if (isExclusive) 1800 else 1200
            ItemRarity.RARE -> 680
            ItemRarity.COMMON -> 390
        }
        val dmg1 = DamageType.values()[i % DamageType.values().size]
        val dmg2 = if (rarity != ItemRarity.COMMON) DamageType.DUST else null

        ArtifactSpec(
            id = "sea_%02d".format(i),
            name = names[i - 1],
            lore = if (isExclusive) "Эксклюзив со дна: артефакт древней цивилизации." else "Поднято со дна Глубоководного сектора.",
            baseValue = baseVal,
            rarity = rarity,
            locationId = LocationId.SEA,
            drawableName = "item_sea_%02d".format(i),
            primaryDamage = dmg1,
            secondaryDamage = dmg2,
            junkyardOnly = isExclusive
        )
    }

    val winterArtifacts: List<ArtifactSpec> = (1..10).map { i ->
        val names = listOf(
            "Волшебный снежный шар", "Часы «Без пяти полночь»", "Заводной Щелкунчик",
            "Фонарь Полярной звезды", "Музыкальная шкатулка феи", "Колокольчик саней Санты",
            "Ледяной скипетр Мороза", "Стеклянный шар-дирижабль", "Термос с эликсиром тепла",
            "Компас Северного сияния"
        )
        val isExclusive = (i == 1 || i == 10)
        val rarity = when {
            isExclusive -> ItemRarity.LEGENDARY
            i in listOf(2, 5, 7) -> ItemRarity.RARE
            else -> ItemRarity.COMMON
        }
        val baseVal = when (rarity) {
            ItemRarity.LEGENDARY -> 1500
            ItemRarity.RARE -> 750
            ItemRarity.COMMON -> 360
        }
        val dmg1 = when (i % 4) {
            0 -> DamageType.DUST
            1 -> DamageType.RUST
            2 -> DamageType.CRACK
            else -> DamageType.CALIB
        }
        ArtifactSpec(
            id = "winter_%02d".format(i),
            name = names[i - 1],
            lore = if (isExclusive) "Эксклюзив из сугроба: редкая новогодняя реликвия." else "Праздничный артефакт Полярной Резиденции.",
            baseValue = baseVal,
            rarity = rarity,
            locationId = LocationId.WINTER,
            drawableName = "item_winter_%02d".format(i),
            primaryDamage = dmg1,
            secondaryDamage = if (rarity == ItemRarity.LEGENDARY) DamageType.DUST else null,
            junkyardOnly = isExclusive
        )
    }

    val allArtifacts: List<ArtifactSpec> = spaceArtifacts + seaArtifacts + winterArtifacts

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
}
