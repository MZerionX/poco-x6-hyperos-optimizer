package com.pocox6.hyperos.optimizer

enum class BloatCategory(val label: String) {
    SAFE("Телеметрия"),
    GAME("Игры/Промо"),
    GOOGLE("Google"),
    XIAOMI("Xiaomi"),
    USER("/pangu & /data/app"),
}

data class BloatItem(
    val pkg: String,
    val name: String,
    val desc: String,
    val category: BloatCategory,
    val care: Boolean = false,
)

data class ScannedApkItem(
    val pkg: String,
    val path: String,
    val source: String, // "pangu" or "data"
)

data class TweaksConfig(
    val cpuGovernor: String = "stock",
    val uiThreadBoost: Boolean = true,
    val fastCpuResponse: Boolean = true,
    val gpuBoostFloor: Boolean = true,
    val smoothScrollRender: Boolean = true,
    val hwuiRenderer: String = "skiagl",
    val animationScale: String = "0.75",
    val disableWindowBlurs: Boolean = true,
    val uiRenderLevel: String = "light",
    val enable120HzTweak: Boolean = true,
    val forceMin120Hz: Boolean = false,
    val bypassPowerkeeper60Hz: Boolean = false,
    val phantomProcessLimit: String = "128",
    val tuneVmAndIo: Boolean = true,
    val autoArtCompile: Boolean = true,
    val autoFstrim: Boolean = true,
    val debloatTelemetry: Boolean = true,
    val optimizePocoLauncher: Boolean = true,
    val homeAnimRate: String = "1",
    val recentsStyle: String = "keep",
)

data class AppStatus(
    val hasRoot: Boolean = false,
    val hasModule: Boolean = false,
    val moduleVersion: String = "v2.0",
    val device: String = "—",
    val androidVersion: String = "—",
    val sdk: String = "—",
    val currentGov: String = "—",
    val availGovs: List<String> = emptyList(),
    val activePackages: Set<String> = emptySet(),
    val disabledPackages: Set<String> = emptySet(),
    val removedPackages: Set<String> = emptySet(),
    val panguItems: List<ScannedApkItem> = emptyList(),
    val dataAppItems: List<ScannedApkItem> = emptyList(),
    val promoDirsInfo: String = "Проверка папок промо-установок...",
    val moduleLog: String = "Ожидание данных...",
)

enum class ThemeOption(val label: String) {
    AUTO("Авто"),
    LIGHT("Светлая"),
    DARK("Тёмная"),
}

object Catalog {
    const val MOD_DIR = "/data/adb/modules/poco_x6_hyperos3_smooth"
    const val CFG_PATH = "$MOD_DIR/config.conf"
    const val STATE_DIR = "/data/adb/poco_x6_smooth_state"
    const val REMOVED_FILE = "$STATE_DIR/removed_pkgs.txt"

    const val TELEGRAM_URL = "https://t.me/mzerionx_project"
    const val GITHUB_URL = "https://github.com/MZerionX/poco-x6-hyperos-optimizer"

    val protectedPackages = setOf(
        "com.miui.powerkeeper",
        "com.miui.securitycenter",
        "com.miui.securitycore",
        "com.miui.securityadd",
        "com.miui.guardprovider",
        "com.android.systemui",
        "com.mi.android.globallauncher",
        "com.miui.home",
        "com.xiaomi.finddevice",
        "com.xiaomi.account",
        "com.miui.rom",
        "com.miui.core",
        "com.android.settings",
        "com.android.phone",
        "com.android.providers.settings",
        "com.google.android.gms",
        "com.google.android.gsf",
        "com.android.vending",
        "com.pocox6.hyperos.optimizer",
    )

    val govDescs = mapOf(
        "stock" to "Использовать планировщик прошивки по умолчанию",
        "walt" to "Qualcomm WALT — лучший баланс отклика и автономности для Snapdragon 7s Gen 2",
        "schedutil" to "Стандартный энергоэффективный планировщик ядра Linux",
        "performance" to "Держит максимальные частоты CPU (высокий нагрев и расход)",
        "powersave" to "Минимальные частоты (только для экономии заряда)",
        "conservative" to "Плавное, но медленное повышение частот",
    )

    val hwuiOptions = listOf(
        "skiagl" to "SkiaGL (плавно)",
        "skiavk" to "SkiaVK (Vulkan, отклик)",
        "stock" to "Сток (по умолчанию)",
    )

    val animScaleOptions = listOf(
        "0.25" to "0.25x (ультра-быстро)",
        "0.3" to "0.3x",
        "0.35" to "0.35x",
        "0.4" to "0.4x",
        "0.45" to "0.45x",
        "0.5" to "0.5x (очень быстро)",
        "0.75" to "0.75x (рекомендуется)",
        "0.85" to "0.85x (плавно)",
        "1.0" to "1.0x (сток)",
        "keep" to "Не менять",
    )

    val uiLevelOptions = listOf(
        "light" to "Лёгкий (макс. FPS)",
        "balanced" to "Баланс (плавность)",
        "flagship" to "Флагман",
        "stock" to "Сток",
    )

    val phantomOptions = listOf(
        "64" to "64 процесса",
        "128" to "128 (рекомендуется)",
        "256" to "256 (макс. память)",
        "keep" to "Не менять",
    )

    val homeAnimOptions = listOf(
        "0" to "Плавно (Relaxed)",
        "1" to "Баланс",
        "2" to "Быстро",
        "keep" to "Не менять",
    )

    val recentsStyleOptions = listOf(
        "keep" to "Не менять",
        "1" to "Горизонтально",
        "0" to "Вертикально (сетка)",
    )

    val bloatCatalog = listOf(
        BloatItem("com.miui.analytics", "Xiaomi Analytics", "Фоновая телеметрия и сбор данных", BloatCategory.SAFE),
        BloatItem("com.miui.msa.global", "MSA (Системная реклама)", "Главный рекламный сервис в оболочке", BloatCategory.SAFE),
        BloatItem("com.miui.systemAdSolution", "System Ad Solution", "Дополнительный модуль рекламы", BloatCategory.SAFE),
        BloatItem("com.miui.bugreport", "Отчёты об ошибках", "Фоновая отправка баг-репортов", BloatCategory.SAFE),
        BloatItem("com.miui.miservice", "Сервисы и отзывы", "Приложение обратной связи Xiaomi", BloatCategory.SAFE),
        BloatItem("com.miui.hybrid", "Quick Apps", "Служба быстрых мини-приложений и рекламы", BloatCategory.SAFE),
        BloatItem("com.miui.hybrid.accessory", "Quick Apps Accessory", "Дополнение для Quick Apps", BloatCategory.SAFE),
        BloatItem("com.miui.android.fashiongallery", "Карусель обоев", "Подгрузка новостей и фото на экран блокировки", BloatCategory.SAFE),
        BloatItem("com.mi.globalminusscreen", "Лента виджетов (App Vault)", "Крайний левый экран с виджетами и рекомендациями", BloatCategory.SAFE),
        BloatItem("com.miui.yellowpage", "Жёлтые страницы", "Справочник организаций для звонилки", BloatCategory.SAFE),
        BloatItem("com.xiaomi.glgm", "Игровой центр Xiaomi", "Магазин игр (не затрагивает Game Turbo)", BloatCategory.SAFE),
        BloatItem("com.xiaomi.macro", "MiMacro", "Макросы для Game Turbo", BloatCategory.SAFE),
        BloatItem("com.bsp.catchlog", "CatchLog", "Системный сборщик отладочных логов", BloatCategory.SAFE),
        BloatItem("com.facebook.appmanager", "Meta App Manager", "Фоновый загрузчик Facebook/Instagram", BloatCategory.SAFE),
        BloatItem("com.facebook.services", "Meta Services", "Фоновые службы Facebook", BloatCategory.SAFE),
        BloatItem("com.facebook.system", "Meta App Installer", "Системный установщик Meta", BloatCategory.SAFE),
        BloatItem("com.amazon.appmanager", "Amazon App Manager", "Фоновый помощник Amazon", BloatCategory.SAFE),
        BloatItem("com.netflix.partner.activation", "Netflix Partner Activation", "Партнёрская фоновая служба Netflix", BloatCategory.SAFE),

        BloatItem("com.block.juggle", "Block Blast", "Предустановленная игра", BloatCategory.GAME),
        BloatItem("com.block.puzzle.game.hippo.mi", "Block Puzzle Guardian", "Предустановленная игра", BloatCategory.GAME),
        BloatItem("com.crazy.juicer.xm", "Crazy Juicer", "Предустановленная игра", BloatCategory.GAME),
        BloatItem("com.jewelsblast.ivygames.Adventure.free", "Jewels Blast", "Предустановленная игра", BloatCategory.GAME),
        BloatItem("com.nf.snake", "Snake / Змейка", "Предустановленная игра", BloatCategory.GAME),
        BloatItem("com.sukhavati.gotoplaying.bubble.BubbleShooter.mint", "Bubble Shooter", "Предустановленная игра", BloatCategory.GAME),
        BloatItem("com.zhiliaoapp.musically", "TikTok (промо)", "Предустановленный TikTok", BloatCategory.GAME),
        BloatItem("com.booking", "Booking.com", "Партнёрское приложение", BloatCategory.GAME),
        BloatItem("com.linkedin.android", "LinkedIn", "Партнёрское приложение", BloatCategory.GAME),
        BloatItem("com.alibaba.aliexpresshd", "AliExpress", "Партнёрское приложение", BloatCategory.GAME),
        BloatItem("com.amazon.mShop.android.shopping", "Amazon Shopping", "Партнёрское приложение", BloatCategory.GAME),
        BloatItem("com.ebay.mobile", "eBay", "Партнёрское приложение", BloatCategory.GAME),
        BloatItem("com.netflix.mediaclient", "Netflix", "Предустановленный клиент Netflix", BloatCategory.GAME),
        BloatItem("com.spotify.music", "Spotify", "Предустановленный клиент Spotify", BloatCategory.GAME),
        BloatItem("com.opera.browser", "Opera Browser", "Предустановленный браузер", BloatCategory.GAME),
        BloatItem("com.opera.mini.native", "Opera Mini", "Предустановленный браузер", BloatCategory.GAME),
        BloatItem("com.opera.preinstall", "Opera Preinstall", "Фоновый модуль предустановки Opera", BloatCategory.GAME),
        BloatItem("cn.wps.xiaomi.abroad.lite", "WPS Office Lite", "Предустановленный офисный пакет", BloatCategory.GAME),
        BloatItem("com.yandex.zen", "Яндекс Дзен", "Предустановленная лента новостей", BloatCategory.GAME),
        BloatItem("ru.yandex.searchplugin", "Яндекс Поиск (промо)", "Предустановленный поиск", BloatCategory.GAME),
        BloatItem("ru.ozon.app.android", "Ozon (промо)", "Партнёрское приложение", BloatCategory.GAME),
        BloatItem("ru.auto.ara", "Авто.ру (промо)", "Партнёрское приложение", BloatCategory.GAME),
        BloatItem("sg.bigo.live", "Bigo Live", "Партнёрское приложение", BloatCategory.GAME),
        BloatItem("com.facebook.katana", "Facebook", "Предустановленный клиент Facebook", BloatCategory.GAME),

        BloatItem("com.google.android.apps.wellbeing", "Цифровое благополучие", "Собирает статистику экранного времени в фоне", BloatCategory.GOOGLE),
        BloatItem("com.google.android.googlequicksearchbox", "Приложение Google", "Крупный фоновый процесс и виджет поиска", BloatCategory.GOOGLE),
        BloatItem("com.android.hotwordenrollment.okgoogle", "Окей, Google (Hotword)", "Фоновое прослушивание команды «Ok Google»", BloatCategory.GOOGLE),
        BloatItem("com.android.hotwordenrollment.xgoogle", "XGoogle Hotword", "Сервис голосового триггера Google", BloatCategory.GOOGLE),
        BloatItem("com.google.android.apps.bard", "Google Gemini", "Ассистент Gemini", BloatCategory.GOOGLE),
        BloatItem("com.google.android.apps.youtube.music", "YouTube Music", "Музыкальный клиент Google", BloatCategory.GOOGLE),
        BloatItem("com.google.android.videos", "Google TV / Фильмы", "Видеосервис Google", BloatCategory.GOOGLE),
        BloatItem("com.google.android.apps.tachyon", "Google Meet (Duo)", "Видеозвонки Google", BloatCategory.GOOGLE),
        BloatItem("com.google.android.apps.docs", "Google Диск", "Облачное хранилище Drive", BloatCategory.GOOGLE),
        BloatItem("com.google.android.apps.photos", "Google Фото", "Галерея и автозагрузка Google Фото", BloatCategory.GOOGLE),
        BloatItem("com.google.android.apps.maps", "Google Карты", "Навигатор и карты Google", BloatCategory.GOOGLE),
        BloatItem("com.google.android.gm", "Gmail", "Почтовый клиент Google", BloatCategory.GOOGLE),
        BloatItem("com.google.android.youtube", "YouTube", "Стандартный клиент YouTube", BloatCategory.GOOGLE),
        BloatItem("com.android.chrome", "Google Chrome", "Если используете другой браузер", BloatCategory.GOOGLE),
        BloatItem("com.google.android.apps.subscriptions.red", "Google One", "Менеджер подписки Google One", BloatCategory.GOOGLE),
        BloatItem("com.google.android.apps.magazines", "Google Новости", "Агрегатор новостей", BloatCategory.GOOGLE),
        BloatItem("com.google.android.apps.podcasts", "Google Подкасты", "Клиент подкастов", BloatCategory.GOOGLE),
        BloatItem("com.google.android.feedback", "Google Feedback", "Отправка отзывов в Google", BloatCategory.GOOGLE),
        BloatItem("com.google.android.marvin.talkback", "TalkBack", "Озвучивание экрана", BloatCategory.GOOGLE),
        BloatItem("com.google.android.projection.gearhead", "Android Auto", "Подключение к экрану авто", BloatCategory.GOOGLE),
        BloatItem("com.google.android.tts", "Синтезатор речи Google", "Озвучивание текста", BloatCategory.GOOGLE),
        BloatItem("com.google.android.as", "Android System Intelligence", "Умные подсказки в фоне", BloatCategory.GOOGLE),

        BloatItem("com.mi.globalbrowser", "Mi Браузер", "Тяжёлый браузер с рекламой", BloatCategory.XIAOMI),
        BloatItem("com.miui.videoplayer", "Mi Видео", "Встроенный видеоплеер с рекламой", BloatCategory.XIAOMI),
        BloatItem("com.miui.player", "Mi Музыка", "Встроенный плеер музыки", BloatCategory.XIAOMI),
        BloatItem("com.xiaomi.mipicks", "GetApps", "Магазин приложений Xiaomi", BloatCategory.XIAOMI),
        BloatItem("com.xiaomi.mirror", "MIUI+ / Межустройственность", "Связь с ноутбуком/планшетом Xiaomi", BloatCategory.XIAOMI),
        BloatItem("com.miui.compass", "Компас", "Встроенный компас", BloatCategory.XIAOMI),
        BloatItem("com.miui.weather2", "Погода Xiaomi", "Встроенная погода", BloatCategory.XIAOMI),
        BloatItem("com.miui.notes", "Заметки Xiaomi", "Встроенные заметки", BloatCategory.XIAOMI),
        BloatItem("com.miui.cleaner", "Очистка MIUI", "Плитка «Очистка» в Безопасности", BloatCategory.XIAOMI),
        BloatItem("com.xiaomi.joyose", "Joyose (Игровой лимитер)", "Управляет нагревом и троттлингом в играх", BloatCategory.XIAOMI, care = true),
        BloatItem("com.miui.daemon", "MIUI Daemon (не удалять)", "Содержит MiuiPerfService и SysoptService — удаление вызывает нагрев и лаги", BloatCategory.XIAOMI, care = true),
        BloatItem("com.miui.cloudservice", "Mi Cloud", "Облачное хранилище Xiaomi", BloatCategory.XIAOMI, care = true),
        BloatItem("com.miui.cloudbackup", "Облачный бэкап Xiaomi", "Резервные копии в Mi Cloud", BloatCategory.XIAOMI, care = true),
    )

    fun presetMaxFps(current: TweaksConfig) = current.copy(
        cpuGovernor = "stock",
        smoothScrollRender = true,
        hwuiRenderer = "skiagl",
        uiThreadBoost = true,
        fastCpuResponse = true,
        gpuBoostFloor = true,
        bypassPowerkeeper60Hz = true,
        optimizePocoLauncher = true,
        homeAnimRate = "2",
        animationScale = "0.35",
        disableWindowBlurs = true,
        uiRenderLevel = "light",
        enable120HzTweak = true,
        forceMin120Hz = false,
        phantomProcessLimit = "128",
        tuneVmAndIo = true,
        autoArtCompile = true,
        autoFstrim = true,
        debloatTelemetry = true,
    )

    fun presetBalanced(current: TweaksConfig) = current.copy(
        cpuGovernor = "stock",
        smoothScrollRender = true,
        hwuiRenderer = "skiagl",
        uiThreadBoost = true,
        fastCpuResponse = true,
        gpuBoostFloor = true,
        bypassPowerkeeper60Hz = false,
        optimizePocoLauncher = true,
        homeAnimRate = "0",
        animationScale = "0.85",
        disableWindowBlurs = false,
        uiRenderLevel = "balanced",
        enable120HzTweak = true,
        forceMin120Hz = false,
        phantomProcessLimit = "128",
        tuneVmAndIo = true,
        autoArtCompile = true,
        autoFstrim = true,
        debloatTelemetry = true,
    )

    fun presetStock() = TweaksConfig(
        cpuGovernor = "stock",
        smoothScrollRender = false,
        hwuiRenderer = "stock",
        uiThreadBoost = false,
        fastCpuResponse = false,
        gpuBoostFloor = false,
        bypassPowerkeeper60Hz = false,
        optimizePocoLauncher = false,
        homeAnimRate = "keep",
        recentsStyle = "keep",
        animationScale = "1.0",
        disableWindowBlurs = false,
        uiRenderLevel = "stock",
        enable120HzTweak = false,
        forceMin120Hz = false,
        phantomProcessLimit = "keep",
        tuneVmAndIo = false,
        autoArtCompile = false,
        autoFstrim = false,
        debloatTelemetry = false,
    )
}
