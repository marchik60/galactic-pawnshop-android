package com.marchik60.galacticpawnshop

import androidx.compose.runtime.staticCompositionLocalOf

enum class AppLanguage(val code: String, val label: String) {
    RU("RU", "Русский"),
    EN("EN", "English")
}

data class GameStrings(
    val gameTitleMain: String,
    val gameTitleSub: String,
    val tapToStart: String,
    val loadingCalibrating: String,
    val loadingLoading: String,
    val loadingSyncing: String,
    val tabHall: String,
    val tabWorkbench: String,
    val tabTools: String,
    val scavengeBtn: String,
    val visitorsTitle: String,
    val showcaseTitle: String,
    val haggleTitle: String,
    val dealChance: String,
    val offerPrice: String,
    val acceptOrderBtn: String,
    val sellNowBtn: String,
    val rejectBtn: String,
    val handOverToClientBtn: String,
    val listForSaleBtn: String,
    val timerLabel: String,
    val landingCourse: String,
    val landingTouchdown: String,
    val languageSetting: String
)

val RuStrings = GameStrings(
    gameTitleMain = "ГАЛАКТИЧЕСКИЙ ЛОМБАРД",
    gameTitleSub = "ФУТУРИСТИЧНАЯ МАСТЕРСКАЯ АРТЕФАКТОВ",
    tapToStart = "Нажмите на экран, чтобы войти в смену",
    loadingCalibrating = "Калибровка голографического верстака...",
    loadingLoading = "Загрузка секторов, реликвий и 72 реставраций...",
    loadingSyncing = "Синхронизация нейро-терминала...",
    tabHall = "Зал",
    tabWorkbench = "Верстак",
    tabTools = "Арсенал",
    scavengeBtn = "ВЫЛАЗКА НА СВАЛКУ",
    visitorsTitle = "КЛИЕНТЫ У ПРИЛАВКА",
    showcaseTitle = "ГОЛО-ВИТРИНА",
    haggleTitle = "ТОРГИ ЗА СДЕЛКУ",
    dealChance = "Шанс согласия",
    offerPrice = "Ваша цена",
    acceptOrderBtn = "ВЗЯТЬ В РЕМОНТ",
    sellNowBtn = "ПРОДАТЬ",
    rejectBtn = "Отказ",
    handOverToClientBtn = "ОТДАТЬ КЛИЕНТУ",
    listForSaleBtn = "ВЫСТАВИТЬ НА ПРОДАЖУ",
    timerLabel = "СРОК ЗАКАЗА",
    landingCourse = "СНИЖЕНИЕ НА ПОСАДОЧНУЮ ПЛОЩАДКУ",
    landingTouchdown = "ПОСАДКА ЗАВЕРШЕНА • ШЛЮЗ ОТКРЫТ",
    languageSetting = "🌐 Язык интерфейса: Русский (RU)"
)

val EnStrings = GameStrings(
    gameTitleMain = "GALACTIC PAWNSHOP",
    gameTitleSub = "FUTURISTIC ARTIFACT RESTORATION",
    tapToStart = "Tap anywhere to start your shift",
    loadingCalibrating = "Calibrating holographic workbench...",
    loadingLoading = "Loading sectors, relics & 72 restorations...",
    loadingSyncing = "Syncing neural terminal...",
    tabHall = "Hall",
    tabWorkbench = "Bench",
    tabTools = "Arsenal",
    scavengeBtn = "SCAVENGE RUN",
    visitorsTitle = "CLIENTS AT COUNTER",
    showcaseTitle = "HOLO-SHOWCASE",
    haggleTitle = "DEAL NEGOTIATION",
    dealChance = "Deal chance",
    offerPrice = "Your price",
    acceptOrderBtn = "ACCEPT REPAIR",
    sellNowBtn = "SELL NOW",
    rejectBtn = "Pass",
    handOverToClientBtn = "GIVE TO CLIENT",
    listForSaleBtn = "LIST FOR SALE",
    timerLabel = "ORDER TIMER",
    landingCourse = "DESCENDING TO LANDING PAD",
    landingTouchdown = "TOUCHDOWN COMPLETE • AIRLOCK OPEN",
    languageSetting = "🌐 Interface Language: English (EN)"
)

fun stringsFor(lang: AppLanguage): GameStrings =
    if (lang == AppLanguage.EN) EnStrings else RuStrings

val LocalGameStrings = staticCompositionLocalOf { RuStrings }
