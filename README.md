<p align="center">
  <img src="assets/logo.svg" alt="Poco X6 Optimizer Logo" width="128" />
</p>

<h1 align="center">Poco X6 HyperOS 3/4 Smoothness Optimizer (v2.0)</h1>

<p align="center">
  Полностью обратимый Magisk / KernelSU / APatch-модуль и нативное приложение на <b>Miuix Compose</b> для повышения плавности, отзывчивости интерфейса и безопасной очистки <b>POCO X6 5G (garnet)</b> на <b>HyperOS 3/4 (Android 16/17)</b>.
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Version-v2.0-2F7CF6?style=for-the-badge" alt="Version v2.0" />
  <img src="https://img.shields.io/badge/Device-POCO%20X6%20(garnet)-2563EB?style=for-the-badge" alt="Device garnet" />
  <img src="https://img.shields.io/badge/HyperOS-3%20%2F%204-0284C7?style=for-the-badge" alt="HyperOS 3/4" />
  <img src="https://img.shields.io/badge/UI-Miuix%20Compose%200.9.4-10B981?style=for-the-badge" alt="Miuix Compose" />
  <img src="https://img.shields.io/badge/Android-16%20%2F%2017-1D4ED8?style=for-the-badge" alt="Android 16/17" />
</p>

---

## Что нового в v2.0

- **Нативный UI на Miuix Compose (`top.yukonga.miuix.kmp` 0.9.4):** приложение полностью переписано на Kotlin + Jetpack Compose с родными компонентами HyperOS (`TopAppBar`, `FloatingNavigationBar`, `Card`, `SwitchPreference`, `WindowDropdownPreference`, `WindowDialog`, светлая/тёмная/авто тема).
- **Отдельная вкладка «Лаунчер»:** закрепление **POCO Launcher** в ОЗУ, исключение из Doze, 3 потока планировщика анимаций (`sched_threads=3`), выбор скорости анимаций, стиля меню «Недавние» и кнопка мгновенной оптимизации и перезапуска рабочего стола.
- **Углублённая плавность и отклик:** `ADPF CPU Hint`, `Threaded RenderEngine`, `SkiaGL` / `SkiaVK (Vulkan)`, `uclamp.latency_sensitive=1`, динамический `WALT/Schedutil hispeed_freq ~70%` + `up_rate_limit_us=0` и нижний порог частоты GPU Adreno 710.
- **Масштаб анимаций `0.25x – 1.0x`** и опциональный **обход лимита 60 Гц от PowerKeeper** *(по желанию, без удаления пакета)*.
- **Исправление Debloater:** `com.miui.daemon` больше не отключается автоматически (и возвращается при наличии в списке удалённых), чтобы исключить перегрев и лаги из-за отсутствия `MiuiPerfService`/`SysoptService`.

---

## Возможности

### 1. Плавный скроллинг, CPU/GPU и интерфейс (`post-fs-data.sh` + `apply_now.sh`)
- **SurfaceFlinger, ADPF и Touch:** `debug.sf.latch_unsignaled=1`, `debug.sf.disable_backpressure=1`, `debug.sf.enable_adpf_cpu_hint=true`, `debug.renderengine.backend=threaded`, `persist.sys.scrollingcache=3`, параметры инерции прокрутки и отклик сенсора `240 Гц`.
- **Графический движок HWUI:** переключение между `SkiaGL`, `SkiaVK` (`skiavk` — Vulkan) и стоком + `debug.hwui.use_hint_manager=true`.
- **Приоритет отрисовки и CPU/GPU:** `uclamp.min=15`, `uclamp.latency_sensitive=1`, `WALT hispeed_freq ~70%` + `up_rate_limit_us=0`, мягкий нижний порог GPU Adreno и выбор `CPU Governor` с бэкапом и откатом.

### 2. POCO Launcher, анимации и 120 Гц
- **Вкладка «Лаунчер»:** управление `miui_home_animation_rate`, выбор стиля «Недавних» (*Горизонтально / Вертикально*), исключение рабочего стола и обоев из Doze и многопоточный планировщик анимаций.
- **Стабильные 120 Гц:** отключение программного сброса герцовки (`is_smart_fps=0`, `peak_refresh_rate=120`) + опциональные 120 Гц на статичном экране и **обход 60 Гц PowerKeeper** (*по желанию*).

### 3. Память, MGLRU, UFS 2.2 и Debloater
- **VM и UFS 2.2:** оптимизация `swappiness=60`, `page-cluster=0`, `vfs_cache_pressure=80`, `dirty_background_ratio=5`, `dirty_ratio=15`, `MGLRU` и `read_ahead_kb=128` на UFS-блоках.
- **Авто-компиляция ART (`speed`):** компиляция `SystemUI`, `POCO Launcher`, `com.miui.systemui.plugin` и `com.miui.miwallpaper`.
- **Плановый `fstrim`:** очистка `/data` и `/cache` каждые 3 дня.
- **Безопасный Debloater:** вкладки *Телеметрия*, *Игры/Промо*, *Google*, *Xiaomi* и живой сканер `/pangu` и `/data/app` с жёсткой защитой критических пакетов (`PowerKeeper`, `SecurityCenter`, `SystemUI`, `Launcher`, `GMS`, `Mi Account`, `FindDevice`) и предупреждением на `com.miui.daemon`.

---

## Сборка и установка

1. Нативное приложение собирается автоматически через **GitHub Actions** (`.github/workflows/build.yml`, Gradle 9.4.1 + JDK 21 + Miuix 0.9.4).
2. Прошейте готовый архив **`poco-x6-hyperos3-smooth-v2.0.zip`** в **Magisk / KernelSU / APatch** → перезагрузите смартфон.
3. Выдайте Root-права приложению **Poco X6 Optimizer**.
4. Для полного удаления используйте стандартное удаление модуля в Magisk — `uninstall.sh` автоматически вернёт все настройки, частоты и пакеты в сток.

---

## Обсуждение и поддержка

- **Telegram:** [Обсуждение проекта и тестовые сборки](https://t.me/mzerionx_project)
