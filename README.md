<div align="center">
  <img src="assets/logo.svg" alt="Poco X6 Optimizer Logo" width="128" height="128" />
  <h1>Poco X6 HyperOS 3/4 Smoothness Optimizer (v3.0)</h1>
  <p>
    <strong>Гибридный модуль Magisk / KernelSU / APatch + LSPosed и лёгкое приложение в стиле Miuix Compose HyperOS для максимальной плавности, ускорения Folme/папок/жеста «Недавние», игрового FPS, контроля фона и чистоты HyperOS 3/4 (Android 16/17) на Poco X6 5G (<code>garnet</code>)</strong>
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
  - Управление скоростью движка анимаций **Folme** (`0.5x – Мгновенно`), `SpringForce`, `RectFSpringAnim` и `ValueAnimator` + режим **`zero-delay`** (убирает задержки старта анимаций без зависаний и чёрных кадров).
  - Независимая скорость анимаций **папок** (`Как общая`, `Сток`, `0.5x`, `0.75x`, `1.25x`, `1.5x`, `2.0x`, `3.0x`) с точным перехватом `com.miui.home.folder.*`, `DurationMotion` и `StepPhyEase`.
  - Калибровка **удержания жеста «Недавние»** для HyperOS 3/4 (`20 / 40 / 70 / 120 / 180 мс`) через `NavStubView` с определением замедления пальца — работает и с рабочего стола, и из приложений без ложных срабатываний на быстрых свайпах.
  - Просмотр, **копирование** и **очистка** компактных диагностических логов LSPosed прямо на вкладке *«Лаунчер»*.
- **Новый пресет «Холодный / Автономность» и Размытие (Blur):** отдельный низкотемпературный профиль и карточка **«Размытие (Blur) и эффекты»** (`Оптимизирован / Откл. / Сток`).
- **Надёжные 120 Гц после перезагрузки:** синхронизация системных и `secure`-ключей герцовки с повторной фиксацией после `BOOT_COMPLETED` + предупреждение о возможных артефактах Reels при выборе `SkiaVK (Adreno 710)`.
- **Настоящие иконки, умный фильтр игр и Debloater «Все пакеты»:** иконки и локализованные названия приложений во всех списках, фильтр игр по умолчанию, усиленный «Стоп-фон» (`Autostart 10008`, `BOOT_COMPLETED`, `WAKE_LOCK ignore`, `force-stop`) и обратимый ручной контроль `com.xiaomi.joyose` и `com.miui.daemon` с меткой *«Осторожно»*.
- **Стартовое окно сообщества:** приглашение с быстрым переходом в канал **`MZerionX-Project-Channel`** (`@mzerionx_project_channel`) и чат **`MZerionX-Project-Chat`** (`@mzerionx_project`).

---

## Возможности

### 1. Вкладка «Твики» — Плавность, Blur, CPU/GPU и 120 Гц
- **4 готовых пресета:** *Макс. FPS*, *Плавность*, *Холодный / Автономность* и *Сток*.
- **SurfaceFlinger, ADPF и HWUI:** `debug.sf.auto_latch_unsignaled=1`, `debug.sf.enable_adpf_cpu_hint=true`, `debug.renderengine.backend=threaded`, выбор **SkiaGL / SkiaVK (Vulkan)**, низкая задержка тача и плавная инерция скроллинга.
- **Размытие (Blur) и эффекты:** режим **`BLUR_MODE`** (*Оптимизирован / Откл. / Сток*) и отдельные тумблеры системного размытия.
- **CPU/GPU (WALT & Adreno 710):** динамический `hispeed_freq` (**~70%** в обычном режиме / **~80%** в играх), `up_rate_limit_us=0`, нижний порог GPU Adreno и выбор `CPU Governor` с автобэкапом.
- **Стабильные 120 Гц:** отключение `is_smart_fps`, фиксация 120 Гц после загрузки (`BOOT_COMPLETED`) и опциональный **обход 60 Гц PowerKeeper** (*отключает `PowerStateMachineService` без удаления пакета*).

### 2. Вкладка «Игры» — Макс. FPS
- **Игровой профиль:** `uclamp.min=35%`, `schedtune.boost=20`, порог GPU Adreno **~50%** + `adrenoboost=2`, `idle_timer=1000`, `bus_split=0`, `speed_mode=1`, `POWER_PERFORMANCE_MODE_OPEN=1`, термопрофиль `sconfig=20` и `vm.swappiness=20`.
- **Умный список игр и буст:** автоматический фильтр игр (с переключателем на все приложения), `GameManager (performance)`, однократная AOT-компиляция в `speed`, кнопка **«Игровой буст сейчас»** (очистка фона + макс. FPS) и **сброс облачного кэша лимитов `Joyose`** без удаления пакета.

### 3. Вкладка «Лаунчер» — HyperOS / POCO Launcher + LSPosed
- **LSPosed-движок:** скорость анимаций **Folme** (`0.5x – Мгновенно`), `zero-delay`, независимая скорость открытия/закрытия **папок** (`0.5x – 3.0x`) и точная задержка удержания жеста **«Недавние»** (`20 / 40 / 70 / 120 / 180 мс`).
- **Системная оптимизация лаунчера:** закрепление в ОЗУ, исключение из Doze, 3 потока планировщика анимаций (`sched_threads=3`), стиль «Недавних» (*Горизонтально / Вертикально*), кнопка перезапуска лаунчера и компактные логи LSPosed (*Копировать / Очистить*).

### 4. Вкладки «Фон» и «Очистка» — Контроль фона и Debloater
- **Контроль фона:** отключение предзагрузки HyperOS (`DISABLE_APP_PRELOAD`), ядерная заморозка кэша (`cgroup v2 Freezer`) и точечный **«Стоп-фон»** с фильтрами, иконками и ограничениями HyperOS Autostart (`10008`), `BOOT_COMPLETED`, `WAKE_LOCK` и `force-stop`.
- **Безопасный Debloater:** вкладка *«Все пакеты»* по умолчанию + категории (*Реклама*, *Игры/Промо*, *Google*, *Xiaomi*), живой сканер `/pangu` и `/data/app`, защита критических служб (`PowerKeeper`, `SecurityCenter`, `SystemUI`, `Launcher`, `GMS`, `Mi Account`, `FindDevice`) и ручной обратимый контроль `com.miui.daemon` / `com.xiaomi.joyose`.

### 5. Вкладки «Система» и «О модуле» — Память, ART, OTA и KsuWebUI
- **Память, UFS 2.2 и ART:** ZRAM/VM/MGLRU, `read_ahead_kb=128`, плановый `fstrim` каждые 3 дня и компиляция приложений (`speed` / `speed-profile` с поштучным fallback).
- **OTA и WebUI:** поддержка `updateJson` прямо в **Magisk / KernelSU / APatch**, встроенный OTA-проверщик и автоустановщик, а также полная совместимость с **KsuWebUI**.

---

## Установка

### Шаг 1. Прошивка модуля (Magisk / KernelSU / APatch)
1. Скачайте архив **`poco-x6-hyperos3-smooth-v3.0.zip`**.
2. Откройте **Magisk / KernelSU / APatch → Модули → Установить из хранилища** и выберите архив.
3. Встроенное приложение **Poco X6 Optimizer v3.0** установится автоматически (при обновлении поверх `v1.0` / `v2.0` все ваши настройки `config.conf` сохраняются).
4. **Перезагрузите смартфон.**

### Шаг 2. Root-доступ
1. Откройте приложение **Poco X6 Optimizer** (или откройте интерфейс через **KsuWebUI** в KernelSU / APatch).
2. Предоставьте приложению **Root-права** в запросе Magisk / KernelSU / APatch.

### Шаг 3. Активация LSPosed (для анимаций Folme, папок и жеста «Недавние»)
> Без активации в LSPosed все остальные системные твики (Игры, CPU/GPU, Blur, 120 Гц, Фон, Debloater) продолжат работать, но управление скоростью `Folme`, папок и задержкой жеста «Недавние» требует LSPosed.

1. Откройте **LSPosed Manager → Модули** и включите **`Poco X6 Optimizer`**.
2. В области видимости (**Scope**) выберите ваш системный лаунчер:
   - **`POCO Launcher`** (`com.mi.android.globallauncher`) — для смартфонов POCO;
   - **`Рабочий стол MIUI / HyperOS`** (`com.miui.home`) — для Xiaomi / Redmi.
3. В **Poco X6 Optimizer** перейдите на вкладку **«Лаунчер»**, выберите нужную скорость анимаций / задержку «Недавних» и нажмите **«Применить»** (кнопка галочки), затем **«Перезапустить лаунчер»** (или перезагрузите смартфон).

### Откат и удаление
- При удалении модуля в **Magisk / KernelSU / APatch** и перезагрузке скрипт `uninstall.sh` автоматически восстановит исходные значения CPU Governor, GPU, `Fixed Performance`, системных ключей, ограничений фона, отключённых пакетов и удалит приложение-компаньон.
- В любой момент можно быстро вернуть все настройки в сток прямо из приложения: вкладка **«О модуле» → «Вернуть все твики в Сток»**.

---

## Обсуждение и обратная связь

- **Telegram-канал:** [MZerionX-Project-Channel](https://t.me/mzerionx_project_channel) (`@mzerionx_project_channel`) — релизы, модули и обновления.
- **Telegram-чат:** [MZerionX-Project-Chat](https://t.me/mzerionx_project) (`@mzerionx_project`) — обсуждение проектов, отзывы, багрепорты и тесты.
