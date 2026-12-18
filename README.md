<div align="center">
  <img src="assets/logo.svg" alt="Poco X6 Optimizer Logo" width="128" height="128" />
  <h1>Poco X6 HyperOS 3/4 Smoothness Optimizer (v3.0)</h1>
  <p>
    <strong>Гибридный модуль Magisk / KernelSU / APatch + LSPosed и лёгкое приложение в стиле Miuix Compose HyperOS для максимальной плавности, ускорения Folme/папок/жестов, игрового FPS, контроля фона и чистоты HyperOS 3/4 (Android 16/17) на Poco X6 5G (<code>garnet</code>)</strong>
  </p>

  <p>
    <img src="https://img.shields.io/badge/Version-v3.0-3482FF?style=for-the-badge" alt="Version v3.0" />
    <img src="https://img.shields.io/badge/HyperOS-3%20%2F%204-1D4ED8?style=for-the-badge" alt="HyperOS 3/4" />
    <img src="https://img.shields.io/badge/Android-16%20%2F%2017-0F172A?style=for-the-badge" alt="Android 16/17" />
    <img src="https://img.shields.io/badge/Device-POCO%20X6%20(garnet)-38BDF8?style=for-the-badge" alt="Device garnet" />
    <a href="https://t.me/mzerionx_project_channel"><img src="https://img.shields.io/badge/Telegram-Канал%20проектов-26A5E4?style=for-the-badge&logo=telegram&logoColor=white" alt="Telegram Channel" /></a>
    <a href="https://t.me/mzerionx_project"><img src="https://img.shields.io/badge/Telegram-Чат%20проектов-1A8CD8?style=for-the-badge&logo=telegram&logoColor=white" alt="Telegram Chat" /></a>
  </p>
</div>

---

## Что нового в v3.0

- **Гибридный Magisk + LSPosed модуль (вкладка «Лаунчер»):**
  - Управление скоростью движка анимаций **Folme** (`0.5x – Мгновенно`), `SpringForce`, `RectFSpringAnim` и `ValueAnimator` + режим **`zero-delay`**.
  - Независимая скорость анимаций **папок** (`Сток`, `0.5x`, `0.75x`, `1.25x`, `1.5x`, `2.0x`, `3.0x`) без зависаний и чёрных кадров.
  - Точная калибровка **удержания жеста «Недавние»** в HyperOS 3/4 (`20 / 40 / 70 / 120 / 180 мс`) через `NavStubView` с рабочего стола и из приложений.
  - Просмотр, **копирование** и **очистка** компактных диагностических логов LSPosed прямо в приложении.
- **Пресет «Холодный / Автономность» и Размытие (Blur):** отдельный низкотемпературный профиль и карточка **`BLUR_MODE` (`Лёгкое / Откл. / Сток`)** с тонкими настройками эффектов.
- **Стабильные 120 Гц после перезагрузки:** синхронизация системных и `secure`-ключей частоты экрана с повторной фиксацией после `BOOT_COMPLETED` + подсказка по Reels на `SkiaVK`.
- **Настоящие иконки, умный фильтр игр и Debloater «Все пакеты»:** иконки и локализованные названия приложений во всех списках, фильтр игр по умолчанию, усиленный «Стоп-фон» (`Autostart`, `WAKE_LOCK`, `force-stop`) и обратимый контроль `Joyose` / `MIUI Daemon`.
- **Стартовое окно сообщества:** быстрый доступ к каналу **`MZerionX-Project-Channel`** (`@mzerionx_project_channel`) и чату **`MZerionX-Project-Chat`** (`@mzerionx_project`).

---

## Что было добавлено в v2.0

- **Интерфейс в стиле Miuix Compose HyperOS (7 вкладок):** *Твики*, *Игры*, *Лаунчер*, *Фон*, *Очистка*, *Система*, *О модуле*. Карточки `16dp`, плавающая капсульная панель навигации, круглая `FAB`, `WindowDialog`-окна и авто/светлая/тёмная темы.
- **Быстрый 120 Гц UI:** аппаратное ускорение `WebView` (`LAYER_TYPE_HARDWARE`), отключение дорогостоящего `backdrop-filter`, `content-visibility: auto`, мгновенная загрузка из кэша, объединение стартовых `su`-запросов и ленивая подгрузка списков пакетов.
- **Отдельная вкладка «Игры» (Макс. FPS):** `uclamp.min=35%`, `schedtune.boost=20`, `WALT/schedutil` (`hispeed ~80%`, `down=20ms`), порог GPU Adreno ~50% + `idle_timer=1000` + `bus_split=0`, `speed_mode=1`, `POWER_PERFORMANCE_MODE_OPEN=1`, термопрофиль `sconfig=20`, выбор игр для `GameManager (performance)` прямо на вкладке, кнопка **«Игровой буст сейчас»** (очистка ОЗУ + макс. FPS), **ART `speed`** для игр и сброс облачного кэша лимитов `Joyose` без удаления пакета.
- **Отдельная вкладка «Фон»:**
  - **Отключение предзагрузки приложений** (`DISABLE_APP_PRELOAD`) — блокирует системные демоны HyperOS Preload/Precache.
  - **Заморозка фона (cgroup v2 Freezer)** (`CACHED_APPS_FREEZER`) — ~через 10 секунд после ухода в кэш процесс замораживается на уровне ядра, не тратя CPU и батарею, и мгновенно размораживается при открытии.
  - **Точечный «Стоп-фон»** — фильтры (*Все / В фоне сейчас / Ограничены*), поиск и запрет автозапуска/фона для выбранных пользовательских приложений (`Restricted + ignore background`).
- **Отдельная вкладка «Лаунчер»:** закрепление **POCO Launcher** в ОЗУ, исключение из Doze, 3 потока планировщика анимаций (`sched_threads=3`), выбор скорости анимаций, стиля «Недавних» и кнопка мгновенной оптимизации и перезапуска рабочего стола.
- **Защита критических системных служб:** `com.miui.daemon` и `com.xiaomi.joyose` полностью защищены от удаления и автоматически восстанавливаются модулем при наличии в `removed_pkgs.txt`, чтобы не допустить просадок FPS в играх, перегрева и лагов.
- **OTA-обновления:** поддержка `updateJson` прямо в **Magisk / KernelSU / APatch**, а также встроенный OTA-проверщик и автоустановщик во вкладке **«О модуле»** (скачивает ZIP, устанавливает модуль и безопасно обновляет APK при перезагрузке).
- **Обход 60 Гц PowerKeeper (*По желанию*):** отключение `PowerStateMachineService` без удаления пакета.

---

## Возможности

### 1. Плавный скроллинг, CPU/GPU и интерфейс (`post-fs-data.sh` + `apply_now.sh`)
- **SurfaceFlinger, ADPF и Touch:** `debug.sf.auto_latch_unsignaled=1`, `debug.sf.enable_adpf_cpu_hint=true`, `debug.renderengine.backend=threaded`, `persist.sys.scrollingcache=3`, параметры инерции прокрутки и отклик сенсора `120/240 Гц`.
- **Графический движок HWUI:** `SkiaGL`, `SkiaVK` (`skiavk` — Vulkan) или сток + `debug.hwui.use_hint_manager=true`.
- **Приоритет отрисовки и CPU/GPU:** `uclamp.min=15` (`35` в Игровом режиме), `uclamp.latency_sensitive=1`, `WALT hispeed_freq ~70%` (`~80%` в Игровом режиме) + `up_rate_limit_us=0`, нижний порог GPU Adreno и выбор `CPU Governor` с бэкапом и откатом.

### 2. Вкладка «Игры» (Макс. FPS)
- **Ядро и графика:** повышенный `uclamp.min=35%`, `schedtune.boost=20`, минимальная частота Adreno 710 на ~50% + `adrenoboost=2`, `idle_timer=1000`, `bus_split=0`, `vm.swappiness=20` и пропы `turbosched`, `topAppRenderThreadBoost`, `qti.games.gt.prof`.
- **Система и игры:** `speed_mode=1`, `POWER_PERFORMANCE_MODE_OPEN=1`, термопрофиль `sconfig=20` (без ограничивающего пиковые частоты `Fixed Performance`), стабильные 120 Гц, список игр в `game_pkgs.txt` для `cmd game mode performance` и однократная AOT-компиляция выбранных игр в `speed`.
- **Быстрый буст и Joyose:** кнопка *«Игровой буст сейчас»* очищает кэшированный фон через `am kill-all`, активирует игровой профиль и показывает объём освобождённой ОЗУ, а кнопка *«Сбросить кэш лимитов Joyose»* очищает облачные ограничения FPS без удаления пакета.

### 3. POCO Launcher, анимации и 120 Гц
- **Вкладка «Лаунчер»:** управление `miui_home_animation_rate`, выбор стиля «Недавних» (*Горизонтально / Вертикально*), исключение рабочего стола и обоев из Doze и многопоточный планировщик анимаций.
- **Масштаб анимаций:** гибкий выбор **`0.25x – 1.0x`**.
- **Стабильные 120 Гц:** отключение программного сброса герцовки (`is_smart_fps=0`, `peak_refresh_rate=120`), опциональные 120 Гц на статичном экране и **обход 60 Гц PowerKeeper** (*по желанию*).

### 4. Контроль фона, память, UFS 2.2 и Debloater
- **Вкладка «Фон»:** отключение предзагрузки HyperOS (`DISABLE_APP_PRELOAD`), ядерная заморозка кэшированных приложений (`CACHED_APPS_FREEZER`) и точечный «Стоп-фон».
- **VM и UFS 2.2:** оптимизация `swappiness=60` (`20` в Игровом режиме), `page-cluster=0`, `vfs_cache_pressure=80`, `dirty_background_ratio=5`, `dirty_ratio=15`, `MGLRU` и `read_ahead_kb=128` на UFS-блоках.
- **ART и `fstrim`:** авто-компиляция UI (`speed`), кнопка компиляции всех приложений (`speed-profile` с поштучным fallback для оверлеев/заглушек) и плановый `fstrim` каждые 3 дня.
- **Безопасный Debloater:** вкладки *Реклама*, *Игры/Промо*, *Google*, *Xiaomi* и живой сканер `/pangu` и `/data/app` с защитой `PowerKeeper`, `SecurityCenter`, `SystemUI`, `Launcher`, `GMS`, `Mi Account`, `FindDevice`, `com.miui.daemon` и `com.xiaomi.joyose`.

---

## Установка

1. Прошейте **`poco-x6-hyperos3-smooth-v3.0.zip`** в **Magisk / KernelSU / APatch → Модули → Установить из хранилища**.
2. Встроенное приложение **Poco X6 Optimizer v3.0** установится автоматически.
3. Перезагрузите смартфон, предоставьте приложению Root-права и при необходимости включите модуль в **LSPosed** для лаунчера.

> **Откат:** при удалении модуля в Magisk и перезагрузке скрипт `uninstall.sh` автоматически восстановит исходные значения CPU Governor, GPU, `Fixed Performance`, системных настроек, ограничений фона, отключённых пакетов и удалит приложение-компаньон.

---

## Обсуждение и обратная связь

- **Telegram-канал:** [MZerionX-Project-Channel](https://t.me/mzerionx_project_channel) (`@mzerionx_project_channel`) — релизы, модули и обновления.
- **Telegram-чат:** [MZerionX-Project-Chat](https://t.me/mzerionx_project) (`@mzerionx_project`) — обсуждение проектов, отзывы, багрепорты и тесты.
