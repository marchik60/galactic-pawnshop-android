package com.marchik60.galacticpawnshop

import kotlin.math.roundToInt

object GameCatalog {

    val locations: List<LocationSpec> = listOf(
        LocationSpec(
            id = LocationId.SPACE,
            name = "Орбитальный Док «Омега-7»",
            bgDrawable = "bg_pawnshop_space",
            unlockLevel = 1,
            unlockCost = 0,
            valueBonus = 1.0f
        ),
        LocationSpec(
            id = LocationId.SEA,
            name = "Глубоководный Купол «Бездна»",
            bgDrawable = "bg_pawnshop_sea",
            unlockLevel = 3,
            unlockCost = 1200,
            valueBonus = 1.35f
        ),
        LocationSpec(
            id = LocationId.WINTER,
            name = "Ледяной Бастион «Крио-9»",
            bgDrawable = "bg_pawnshop_winter",
            unlockLevel = 6,
            unlockCost = 3500,
            valueBonus = 1.75f
        )
    )

    fun getLocation(id: LocationId): LocationSpec =
        locations.firstOrNull { it.id == id } ?: locations.first()

    // 5 Кустарных базовых инструментов (бесконечные, но снижают цену и повышают риск полиции)
    val hackTools: Map<DamageType, ToolSpec> = mapOf(
        DamageType.DIRT to ToolSpec("hack_dirt", "Ржавая щётка", DamageType.DIRT, 0.75f, 9999, 0, "tool_dirt_1", isInfinite = true),
        DamageType.CRACK to ToolSpec("hack_crack", "Дешёвый паяльник", DamageType.CRACK, 0.75f, 9999, 0, "tool_crack_1", isInfinite = true),
        DamageType.CRYSTAL to ToolSpec("hack_crystal", "Осколок линзы", DamageType.CRYSTAL, 0.75f, 9999, 0, "tool_crystal_1", isInfinite = true),
        DamageType.SEAL to ToolSpec("hack_seal", "Синяя изолента", DamageType.SEAL, 0.75f, 9999, 0, "tool_seal_1", isInfinite = true),
        DamageType.CALIBRATION to ToolSpec("hack_calib", "Кустарный тестер", DamageType.CALIBRATION, 0.75f, 9999, 0, "tool_calib_1", isInfinite = true)
    )

    fun getHackTool(damageType: DamageType): ToolSpec =
        hackTools[damageType] ?: hackTools.getValue(DamageType.DIRT)

    // 90 уникальных профессиональных инструментов (по 18 на каждую из 5 категорий)
    val allTools: List<ToolSpec> = buildList {
        val configs = listOf(
            Triple(DamageType.DIRT, "tool_dirt", listOf(
                "Ионный скребок Mk-I", "Ультразвуковой скрабер", "Плазменная щетка", "Нейтронный пылесос",
                "Кислотный нейтрализатор", "Вихревой очиститель", "Фотонный дезинтегратор грязи", "Крио-пескоструй",
                "Нано-растворитель налета", "Магнитный сепаратор пыли", "Лазерный аблятор коррозии", "Грави-щетка «Тайфун»",
                "Квантовый полировщик", "Сверхзвуковой парогенератор", "Антиматериальный ластик", "Сингулярный пылесборник",
                "Звездный пескоструй «Омега»", "Вечный Ионный Дезинтегратор"
            )),
            Triple(DamageType.CRACK, "tool_crack", listOf(
                "Дуговой микро-сварщик", "Лазерный спайщик Mk-II", "Плазменный резак-запайщик", "Термитный карандаш",
                "Молекулярный клей-гель", "Ультразвуковой сварщик", "Ионный синтезатор швов", "Квантовый спайщик",
                "Нано-цементный инъектор", "Фотонный запайщик трещин", "Магнитно-импульсный пресс", "Атомарный восстановитель",
                "Сверхпроводящий паяльник", "Гравитационный тигель", "Плазменная кузня «Гефест»", "Хроно-спайщик разломов",
                "Сингулярный сварочный луч", "Вечный Молекулярный Синтезатор"
            )),
            Triple(DamageType.CRYSTAL, "tool_crystal", listOf(
                "Кварцевый камертон", "Резонансный излучатель", "Призменный фокусировщик", "Энерго-инжектор Mk-III",
                "Спектральный гармонизатор", "Кристаллический зарядник", "Фазовый стабилизатор", "Лазерный огранщик ядра",
                "Плазменный накачиватель", "Квантовый резонатор", "Нейтринный подпитчик", "Астральный усилитель",
                "Сверхчастотный модулятор", "Грави-линза «Сириус»", "Темпоральный кристаллизатор", "Ядерный стабилизатор поля",
                "Гиперпространственный маяк", "Вечный Кристальный Реактор"
            )),
            Triple(DamageType.SEAL, "tool_seal", listOf(
                "Полимерный герметик", "Вакуумный запайщик", "Термо-усадочный контур", "Силиконовый нано-спрей",
                "Магнитный уплотнитель", "Плазменная мембрана", "Крио-изолятор швов", "Гермо-пена «Бастион»",
                "Силовой барьер-заплатка", "Молекулярная пленка", "Гидро-щит высокого давления", "Антирадиационный кожух",
                "Квантовая герметизация", "Фазовый кокон-изолятор", "Гравитационный затвор", "Сверхплотный экран «Эгида»",
                "Абсолютный вакуум-замок", "Вечный Силовой Герметизатор"
            )),
            Triple(DamageType.CALIBRATION, "tool_calib", listOf(
                "Цифровой мультиметр", "Оптический нивелир", "Фазовый осциллограф", "Лазерный микрометр",
                "Квантовый калибратор", "Нейро-синхронизатор", "Спектральный анализатор", "Грави-балансир",
                "Магнитный компаратор", "Хроно-детектор сбоев", "Голографический стенд", "Атомарный тюнер",
                "Сверхточный гиро-корректор", "Телеметрический сканер", "Волновой гармонизатор", "ИИ-отладчик «Оракул»",
                "Мультивселенский юстировщик", "Вечный Квантовый Юстировщик"
            ))
        )

        configs.forEach { (dmgType, prefix, names) ->
            names.forEachIndexed { idx, toolName ->
                val tier = idx + 1
                val isLastInfinite = tier == 18
                val isCrystal = tier % 4 == 0 || isLastInfinite
                val speed = (1.15f + tier * 0.14f).let { (it * 100).roundToInt() / 100f }
                val dur = if (isLastInfinite) 9999 else 14 + tier * 4
                val price = 110 * tier * tier
                val drawable = "${prefix}_${(idx % 6) + 1}"
                add(
                    ToolSpec(
                        id = "${prefix}_$tier",
                        name = toolName,
                        damageType = dmgType,
                        speedMultiplier = speed,
                        maxDurability = dur,
                        creditPrice = price,
                        drawableName = drawable,
                        isInfinite = isLastInfinite,
                        isPremiumCrystal = isCrystal
                    )
                )
            }
        }
    }

    // 80 уникальных артефактов (30 Космос, 25 Море, 25 Зима)
    val allArtifacts: List<ArtifactSpec> = buildList {
        val spaceNames = listOf(
            "Нейронный Компас", "Плазменный Карбюратор", "Квантовый Хронометр", "Звёздный Секстант",
            "Ядро Варп-Двигателя", "Голографический Проектор", "Гравитационный Стабилизатор", "Антиматериальная Батарея",
            "Чёрный Ящик Фрегата", "Ионный Резонатор", "Кибер-Череп Предтеч", "Астролябия Туманности",
            "Сфера Дайсона (Мини)", "Кристалл Гиперпрыжка", "Маяк Древней Цивилизации", "Двигатель Тёмной Материи",
            "Сингулярный Конденсатор", "Корона Галактического Императора", "Осколок Сверхновой", "Пульсар в Капсуле",
            "Шлем Звёздного Десантника", "Квантовый Дешифратор", "Реактор Нулевой Точки", "Артефакт Ориона",
            "Грави-Манипулятор", "Зеркало Времени", "Навигационный Куб", "Энерго-Скипетр",
            "Био-Кристалл Ксеносов", "Сердце Туманности Андромеды"
        )
        spaceNames.forEachIndexed { idx, name ->
            val rarity = (idx / 8) + 1
            add(
                ArtifactSpec(
                    id = "art_space_${idx + 1}",
                    name = name,
                    locationId = LocationId.SPACE,
                    rarity = rarity.coerceIn(1, 4),
                    baseValue = 130 + idx * 45 + rarity * 60,
                    drawableName = "art_space_${(idx % 10) + 1}"
                )
            )
        }

        val seaNames = listOf(
            "Батискафный Сонар", "Амфора Атлантиды", "Гидро-Турбина Бездна", "Жемчужина Левиафана",
            "Коралловый Компьютер", "Титановый Секстант Наутилуса", "Биолюминесцентная Лампа", "Магнитный Гарпун",
            "Сфера Глубоководного Оракула", "Акустический Маяк", "Кристалл Марианской Впадины", "Золотой Астроляб Посейдона",
            "Гидро-Реактор Потока", "Древний Водолазный Шлем", "Сундук Затонувшей Звезды", "Корона Морского Владыки",
            "Планктонный Генератор", "Трезубец Энергии", "Барометр Штормов", "Капсула Живой Воды",
            "Реликвия Затонувшего Ковчега", "Сонарная Матрица Кракена", "Нефритовый Компас Глубин", "Абиссальный Резонатор",
            "Сердце Океана"
        )
        seaNames.forEachIndexed { idx, name ->
            val rarity = (idx / 7) + 1
            add(
                ArtifactSpec(
                    id = "art_sea_${idx + 1}",
                    name = name,
                    locationId = LocationId.SEA,
                    rarity = rarity.coerceIn(1, 4),
                    baseValue = 220 + idx * 60 + rarity * 90,
                    drawableName = "art_sea_${(idx % 10) + 1}"
                )
            )
        }

        val winterNames = listOf(
            "Крио-Ядро Ледника", "Термо-Маяк Полярников", "Кристалл Вечной Мерзлоты", "Ледяной Монолит",
            "Снежный Хронометр", "Генератор Северного Сияния", "Замороженный Энерго-Куб", "Древний Мамонтовый Артефакт",
            "Криогенная Капсула", "Полярный Секстант", "Алмазная Снежинка Предтеч", "Термоядерная Грелка",
            "Щит Абсолютного Нуля", "Корона Ледяного Короля", "Осколок Кометы Галлея", "Вьюжный Резонатор",
            "Сверхпроводящая Катушка", "Крио-Стабилизатор", "Зеркало Ледяных Пещер", "Метеоритный Слиток",
            "Амулет Белого Безмолвия", "Арктический Дешифратор", "Ледяной Скипетр", "Сфера Морозного Ветра",
            "Сердце Вечной Зимы"
        )
        winterNames.forEachIndexed { idx, name ->
            val rarity = (idx / 7) + 1
            add(
                ArtifactSpec(
                    id = "art_winter_${idx + 1}",
                    name = name,
                    locationId = LocationId.WINTER,
                    rarity = rarity.coerceIn(1, 4),
                    baseValue = 340 + idx * 80 + rarity * 120,
                    drawableName = "art_winter_${(idx % 10) + 1}"
                )
            )
        }
    }

    // 40 уникальных персонажей (20 Продавцов и 20 Покупателей)
    data class CharacterTemplate(val name: String, val drawable: String, val mood: VisitorMood)

    val sellerTemplates: List<CharacterTemplate> = listOf(
        CharacterTemplate("Старатель Зорг", "char_seller_1", VisitorMood.FRIENDLY),
        CharacterTemplate("Контрабандистка Лира", "char_seller_2", VisitorMood.GREEDY),
        CharacterTemplate("Киборг-Мусорщик R-9", "char_seller_3", VisitorMood.IMPATIENT),
        CharacterTemplate("Капитан Вектор", "char_seller_4", VisitorMood.FRIENDLY),
        CharacterTemplate("Туманный Странник", "char_seller_5", VisitorMood.COLLECTOR),
        CharacterTemplate("Механик Гайка", "char_seller_6", VisitorMood.FRIENDLY),
        CharacterTemplate("Пират Небулы", "char_seller_7", VisitorMood.GREEDY),
        CharacterTemplate("Дайвер Бездны", "char_seller_8", VisitorMood.IMPATIENT),
        CharacterTemplate("Археолог Ксено", "char_seller_9", VisitorMood.COLLECTOR),
        CharacterTemplate("Бродяга с Пояса", "char_seller_10", VisitorMood.FRIENDLY),
        CharacterTemplate("Наёмник Крайт", "char_seller_11", VisitorMood.IMPATIENT),
        CharacterTemplate("Шахтёр Астероидов", "char_seller_12", VisitorMood.FRIENDLY),
        CharacterTemplate("Тень Ориона", "char_seller_13", VisitorMood.GREEDY),
        CharacterTemplate("Ледоруб Борей", "char_seller_14", VisitorMood.FRIENDLY),
        CharacterTemplate("Инженер-Изгой", "char_seller_15", VisitorMood.COLLECTOR),
        CharacterTemplate("Пилигрим Пустоты", "char_seller_16", VisitorMood.FRIENDLY),
        CharacterTemplate("Сборщик Обломков", "char_seller_17", VisitorMood.GREEDY),
        CharacterTemplate("Хранитель Маяка", "char_seller_18", VisitorMood.COLLECTOR),
        CharacterTemplate("Разведчик Сектора", "char_seller_19", VisitorMood.IMPATIENT),
        CharacterTemplate("Таинственный Курьер", "char_seller_20", VisitorMood.GREEDY)
    )

    val buyerTemplates: List<CharacterTemplate> = listOf(
        CharacterTemplate("Лорд Альдебаран", "char_buyer_1", VisitorMood.COLLECTOR),
        CharacterTemplate("Баронесса Астра", "char_buyer_2", VisitorMood.COLLECTOR),
        CharacterTemplate("Магнат Кредитов", "char_buyer_3", VisitorMood.GREEDY),
        CharacterTemplate("Профессор Солярис", "char_buyer_4", VisitorMood.FRIENDLY),
        CharacterTemplate("Адмирал Флота", "char_buyer_5", VisitorMood.IMPATIENT),
        CharacterTemplate("Коллекционер Зета", "char_buyer_6", VisitorMood.COLLECTOR),
        CharacterTemplate("Герцог Криоса", "char_buyer_7", VisitorMood.FRIENDLY),
        CharacterTemplate("Куратор Музея", "char_buyer_8", VisitorMood.COLLECTOR),
        CharacterTemplate("Синдикат-Брокер", "char_buyer_9", VisitorMood.GREEDY),
        CharacterTemplate("Принцесса Океана", "char_buyer_10", VisitorMood.FRIENDLY),
        CharacterTemplate("Кибер-Меценат", "char_buyer_11", VisitorMood.COLLECTOR),
        CharacterTemplate("Инспектор Гильдии", "char_buyer_12", VisitorMood.IMPATIENT),
        CharacterTemplate("Торговец Редкостями", "char_buyer_13", VisitorMood.GREEDY),
        CharacterTemplate("Звёздный Дипломат", "char_buyer_14", VisitorMood.FRIENDLY),
        CharacterTemplate("Архивариус Ордена", "char_buyer_15", VisitorMood.COLLECTOR),
        CharacterTemplate("Капитан Лайнера", "char_buyer_16", VisitorMood.IMPATIENT),
        CharacterTemplate("Олигарх Титана", "char_buyer_17", VisitorMood.COLLECTOR),
        CharacterTemplate("Исследовательница Луна", "char_buyer_18", VisitorMood.FRIENDLY),
        CharacterTemplate("Антиквар Веги", "char_buyer_19", VisitorMood.GREEDY),
        CharacterTemplate("Посланник Совета", "char_buyer_20", VisitorMood.COLLECTOR)
    )

    // 15 свалок (по 5 на каждую локацию)
    val scavengeSpots: List<ScavengeSpot> = listOf(
        ScavengeSpot("sp_space_1", "Пояс обломков «Альфа»", LocationId.SPACE, 2, 0),
        ScavengeSpot("sp_space_2", "Кладбище звездолётов", LocationId.SPACE, 2, 1),
        ScavengeSpot("sp_space_3", "Заброшенный док-станция", LocationId.SPACE, 2, 1),
        ScavengeSpot("sp_space_4", "Шлейф кометоида", LocationId.SPACE, 2, 2),
        ScavengeSpot("sp_space_5", "Аномалия Сектора Ноль", LocationId.SPACE, 2, 3),

        ScavengeSpot("sp_sea_1", "Риф затонувших дронов", LocationId.SEA, 2, 0),
        ScavengeSpot("sp_sea_2", "Разлом Батискафов", LocationId.SEA, 2, 1),
        ScavengeSpot("sp_sea_3", "Руины Древнего Купола", LocationId.SEA, 2, 1),
        ScavengeSpot("sp_sea_4", "Гейзеры Бездны", LocationId.SEA, 2, 2),
        ScavengeSpot("sp_sea_5", "Желоб Левиафана", LocationId.SEA, 2, 3),

        ScavengeSpot("sp_winter_1", "Замёрзший космопорт", LocationId.WINTER, 2, 0),
        ScavengeSpot("sp_winter_2", "Ледниковая расщелина", LocationId.WINTER, 2, 1),
        ScavengeSpot("sp_winter_3", "Бункер «Вечная Зима»", LocationId.WINTER, 2, 1),
        ScavengeSpot("sp_winter_4", "Метеоритный кратер", LocationId.WINTER, 2, 2),
        ScavengeSpot("sp_winter_5", "Сердце Ледяного Шторма", LocationId.WINTER, 2, 3)
    )

    fun rollScavengeArtifact(locationId: LocationId, rarityBoost: Int): RepairItemInstance {
        val pool = allArtifacts.filter { it.locationId == locationId }.ifEmpty { allArtifacts }
        val maxRarity = (2 + rarityBoost).coerceIn(1, 4)
        val filtered = pool.filter { it.rarity <= maxRarity }.ifEmpty { pool }
        val chosen = filtered.random()

        val allDamages = DamageType.entries.shuffled()
        val primary = allDamages[0]
        val secondary = if (chosen.rarity >= 2 || (0..100).random() < 55) allDamages[1] else null

        return RepairItemInstance(
            artifact = chosen,
            activeDamage = primary,
            secondaryPending = secondary,
            stageProgress = 0f,
            isCompleted = false,
            qualityScore = 1.0f
        )
    }

    fun spawnVisitor(locationId: LocationId, listings: List<MarketListing>): HallVisitor {
        val wantsToBuy = listings.isNotEmpty() && (0..100).random() < 52
        return if (wantsToBuy) {
            val targetListing = listings.random()
            val buyer = buyerTemplates.random()
            val mult = when (buyer.mood) {
                VisitorMood.COLLECTOR -> 1.12f
                VisitorMood.FRIENDLY -> 1.04f
                VisitorMood.IMPATIENT -> 0.98f
                VisitorMood.GREEDY -> 0.90f
            }
            val offer = (targetListing.askPrice * mult).roundToInt().coerceAtLeast(20)
            HallVisitor(
                name = buyer.name,
                drawableName = buyer.drawable,
                isSeller = false,
                wantedListingUid = targetListing.item.uid,
                offerPrice = offer,
                mood = buyer.mood,
                patienceSeconds = (45..70).random()
            )
        } else {
            val seller = sellerTemplates.random()
            val brokenItem = rollScavengeArtifact(locationId, 1)
            val baseBroken = brokenItem.artifact.baseValue * 0.42f
            val offer = (baseBroken * (0.85f + (0..30).random() / 100f)).roundToInt().coerceAtLeast(25)
            HallVisitor(
                name = seller.name,
                drawableName = seller.drawable,
                isSeller = true,
                offerItem = brokenItem,
                offerPrice = offer,
                mood = seller.mood,
                patienceSeconds = (50..75).random()
            )
        }
    }
}
