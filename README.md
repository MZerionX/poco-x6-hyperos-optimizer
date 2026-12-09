<div align="center">
  <img src="assets/logo.svg" alt="Poco X6 Optimizer Logo" width="128" height="128" />
  <h1>Poco X6 HyperOS 3/4 Smoothness Optimizer</h1>
  <p>
    <strong>Модуль Magisk / KernelSU / APatch и приложение-компаньон для максимальной плавности интерфейса, анимаций и скроллинга в HyperOS 3/4 (Android 16/17) на Poco X6 5G (<code>garnet</code>)</strong>
  </p>

  <p>
    <img src="https://img.shields.io/badge/Version-v1.0-3482FF?style=for-the-badge" alt="Version v1.0" />
    <img src="https://img.shields.io/badge/HyperOS-3%20%2F%204-1D4ED8?style=for-the-badge" alt="HyperOS 3/4" />
    <img src="https://img.shields.io/badge/Android-16%20%2F%2017-0F172A?style=for-the-badge" alt="Android 16/17" />
    <img src="https://img.shields.io/badge/Device-POCO%20X6%20(garnet)-38BDF8?style=for-the-badge" alt="Device garnet" />
    <a href="https://t.me/mzerionx_project"><img src="https://img.shields.io/badge/Telegram-Обсуждение%20проектов-26A5E4?style=for-the-badge&logo=telegram&logoColor=white" alt="Telegram" /></a>
  </p>
</div>

---

## О проекте

**Poco X6 HyperOS 3/4 Smoothness Optimizer** — это полностью обратимый Root-комплекс (системный модуль + встроенное Android-приложение **Poco X6 Optimizer**), созданный для устранения микрофризов, сбросов частоты экрана и фоновой перегрузки в **HyperOS 3/4** на **Android 16/17**.

Все параметры хранятся в `/data/adb/modules/poco_x6_hyperos3_smooth/config.conf`, применяются на раннем и пост-загрузочном этапах и **полностью откатываются** при удалении модуля в Magisk.

---

## Возможности

### 1. Плавный скроллинг, анимации и интерфейс (`post-fs-data.sh` + `apply_now.sh`)
- **SurfaceFlinger, ADPF и Touch:** `debug.sf.latch_unsignaled=1`, `debug.sf.disable_backpressure=1`, `debug.sf.enable_adpf_cpu_hint=true`, `debug.renderengine.backend=threaded`, `persist.sys.scrollingcache=3`, параметры инерции прокрутки (`ro.min.fling_velocity=8000`, `ro.max.fling_velocity=14000`) и повышенный отклик сенсора (`windowsmgr.max_events_per_sec=240`, `persist.sys.enable_low_latency_touch=1`).
- **Графический движок HWUI:** переключение между `SkiaGL` (`debug.hwui.renderer=skiagl`), `SkiaVK` (`skiavk` — Vulkan) и стоком + `debug.hwui.use_hint_manager=true`.
- **Приоритет отрисовки и отклик тача (`UI_THREAD_BOOST`):** `uclamp.min=15`, `uclamp.latency_sensitive=1`, `schedtune.boost=8` для `top-app` и ускоренный опрос тач-драйвера.
- **Мгновенный отклик CPU (`FAST_CPU_RESPONSE`):** настройка `up_rate_limit_us=0` и `down_rate_limit_us=10000` для `walt`/`schedutil` (с бэкапом и откатом).
- **Анимации HyperOS:** управление `miui_home_animation_rate` (*Плавно / Баланс / Быстро*), уровнями эффектов оболочки `deviceLevelList` (*Лёгкий / Баланс / Флагман / Сток*) и масштабом анимаций (`0.5x / 0.75x / 0.85x / 1.0x`).

### 2. Экран 120 Гц и процессор
- **Стабильные 120 Гц:** отключение программного сброса герцовки (`is_smart_fps=0`, `peak_refresh_rate=120`) + опциональная фиксация `min_refresh_rate=120`.
- **CPU Governor:** динамическое чтение доступных планировщиков ядра (`walt`, `schedutil`, `performance` и др.) с резервным копированием и восстановлением при откате.

### 3. Память, MGLRU, UFS 2.2 и обслуживание
- **VM и UFS 2.2:** оптимизация `swappiness=60`, `page-cluster=0`, `vfs_cache_pressure=80`, `dirty_background_ratio=5`, `dirty_ratio=15`, включение `MGLRU` и `read_ahead_kb=128` на UFS-блоках.
- **Фоновые процессы:** расширение `max_phantom_processes` (`64 / 128 / 256`).
- **Авто-компиляция ART (`speed`):** проверка и компиляция `com.android.systemui` и `com.mi.android.globallauncher`.
- **Плановый `fstrim`:** очистка `/data` и `/cache` каждые 3 дня.

### 4. Встроенное приложение Poco X6 Optimizer v1.0
- Светлая и тёмная темы с синхронизацией системных панелей и поддержкой выреза камеры (Edge-to-Edge).
- **4 вкладки:** *Твики*, *Очистка* (безопасный Debloater: телеметрия, предустановленные игры и промо, приложения Google, службы Xiaomi + живой сканер `/pangu` и `/data/app`), *Система* (быстрая оптимизация, полная компиляция ART, просмотр `module.log`) и *О модуле*.
- Жёсткая защита критических пакетов (`PowerKeeper`, `SecurityCenter`, `SystemUI`, `Launcher`, `GMS`, `Mi Account`, `FindDevice`).

---

## Структура репозитория

```text
.
├── assets/
│   └── logo.svg                 # Векторный логотип проекта
├── module/                      # Исходники Magisk-модуля (poco-x6-hyperos3-smooth)
│   ├── META-INF/
│   ├── post-fs-data.sh          # Ранний resetprop для SurfaceFlinger / HWUI / Touch
│   ├── service.sh               # Пост-загрузочный сервис, авто-установка APK, ART, fstrim
│   ├── apply_now.sh             # Живое применение конфигурации и CPU Governor
│   ├── action.sh                # Действие по кнопке Action в Magisk
│   ├── uninstall.sh             # Полный откат настроек, говерноров и пакетов
│   ├── config.conf              # Конфигурация по умолчанию
│   └── webroot/                 # Совместимость с KsuWebUI / MMRL
├── app/                         # Исходный код Android-приложения Poco X6 Optimizer
│   ├── AndroidManifest.xml
│   ├── res/                     # Адаптивная иконка и ресурсы
│   ├── src/                     # MainActivity.java + асинхронный RootBridge
│   └── assets/index.html        # UI приложения
└── README.md
```

---

## Установка

1. Скачайте **`poco-x6-hyperos3-smooth-v1.0.zip`** со страницы [Releases](../../releases).
2. Откройте **Magisk → Модули → Установить из хранилища** и выберите архив.
3. Встроенное приложение **Poco X6 Optimizer v1.0** установится автоматически.
4. Перезагрузите смартфон и предоставьте приложению Root-права.

> **Откат:** при удалении модуля в Magisk и перезагрузке скрипт `uninstall.sh` автоматически восстановит исходные значения CPU Governor, системных параметров, отключённых пакетов и удалит приложение-компаньон.

---

## Обсуждение и обратная связь

- **Telegram:** [t.me/mzerionx_project](https://t.me/mzerionx_project) — обсуждение проектов, отзывы, багрепорты и обновления.
