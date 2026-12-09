<div align="center">
  <img src="assets/logo.svg" alt="Poco X6 Optimizer Logo" width="128" height="128" />
  <h1>Poco X6 HyperOS 3/4 Smoothness Optimizer (v2.0)</h1>
  <p>
    <strong>Обратимый модуль Magisk / KernelSU / APatch и лёгкое приложение в стиле Miuix Compose HyperOS для максимальной плавности, отклика и чистоты HyperOS 3/4 (Android 16/17) на Poco X6 5G (<code>garnet</code>)</strong>
  </p>

  <p>
    <img src="https://img.shields.io/badge/Version-v2.0-3482FF?style=for-the-badge" alt="Version v2.0" />
    <img src="https://img.shields.io/badge/HyperOS-3%20%2F%204-1D4ED8?style=for-the-badge" alt="HyperOS 3/4" />
    <img src="https://img.shields.io/badge/Android-16%20%2F%2017-0F172A?style=for-the-badge" alt="Android 16/17" />
    <img src="https://img.shields.io/badge/Device-POCO%20X6%20(garnet)-38BDF8?style=for-the-badge" alt="Device garnet" />
    <a href="https://t.me/mzerionx_project"><img src="https://img.shields.io/badge/Telegram-Обсуждение%20проектов-26A5E4?style=for-the-badge&logo=telegram&logoColor=white" alt="Telegram" /></a>
  </p>
</div>

---

## Что нового в v2.0 (`native-dev`)

- **Интерфейс в стиле Miuix Compose HyperOS:** точная цветовая палитра, карточки `16dp` без рамок, плавающая капсульная панель навигации (`FloatingNavigationBar`), круглая кнопка `FAB`, `WindowDialog`-подтверждения и светлая/тёмная/авто темы — при минимальном размере APK (~45 КБ).
- **Отдельная вкладка «Лаунчер»:** закрепление **POCO Launcher** в ОЗУ, исключение из Doze, 3 потока планировщика анимаций (`sched_threads=3`), выбор скорости анимаций, стиля «Недавних» и кнопка мгновенной оптимизации и перезапуска рабочего стола.
- **Углублённая плавность и отклик:** `ADPF CPU Hint`, `Threaded RenderEngine`, `SkiaGL` / `SkiaVK`, `WALT hispeed_freq ~70%` + `up_rate_limit_us=0`, нижний порог GPU Adreno 710 и масштаб анимаций **`0.25x – 1.0x`**.
- **Обход 60 Гц PowerKeeper (*По желанию*):** отключение `PowerStateMachineService` без удаления пакета.
- **Защита `com.miui.daemon`:** больше не отключается автоматически, чтобы исключить перегрев и лаги из-за отсутствия `MiuiPerfService`/`SysoptService`.

---

## Возможности

### 1. Плавный скроллинг, CPU/GPU и интерфейс (`post-fs-data.sh` + `apply_now.sh`)
- **SurfaceFlinger, ADPF и Touch:** `debug.sf.latch_unsignaled=1`, `debug.sf.disable_backpressure=1`, `debug.sf.enable_adpf_cpu_hint=true`, `debug.renderengine.backend=threaded`, `persist.sys.scrollingcache=3`, параметры инерции прокрутки и отклик сенсора `240 Гц`.
- **Графический движок HWUI:** `SkiaGL`, `SkiaVK` (`skiavk` — Vulkan) или сток + `debug.hwui.use_hint_manager=true`.
- **Приоритет отрисовки и CPU/GPU:** `uclamp.min=15`, `uclamp.latency_sensitive=1`, `WALT hispeed_freq ~70%` + `up_rate_limit_us=0`, нижний порог GPU Adreno и выбор `CPU Governor` с бэкапом и откатом.

### 2. POCO Launcher, анимации и 120 Гц
- **Вкладка «Лаунчер»:** управление `miui_home_animation_rate`, выбор стиля «Недавних» (*Горизонтально / Вертикально*), исключение рабочего стола и обоев из Doze и многопоточный планировщик анимаций.
- **Стабильные 120 Гц:** отключение программного сброса герцовки (`is_smart_fps=0`, `peak_refresh_rate=120`), опциональные 120 Гц на статичном экране и **обход 60 Гц PowerKeeper** (*по желанию*).

### 3. Память, MGLRU, UFS 2.2 и Debloater
- **VM и UFS 2.2:** оптимизация `swappiness=60`, `page-cluster=0`, `vfs_cache_pressure=80`, `dirty_background_ratio=5`, `dirty_ratio=15`, `MGLRU` и `read_ahead_kb=128` на UFS-блоках.
- **Авто-компиляция ART (`speed`):** компиляция `SystemUI`, `POCO Launcher`, `com.miui.systemui.plugin` и `com.miui.miwallpaper`.
- **Плановый `fstrim`:** очистка `/data` и `/cache` каждые 3 дня.
- **Безопасный Debloater:** вкладки *Реклама*, *Игры/Промо*, *Google*, *Xiaomi* и живой сканер `/pangu` и `/data/app` с жёсткой защитой критических пакетов (`PowerKeeper`, `SecurityCenter`, `SystemUI`, `Launcher`, `GMS`, `Mi Account`, `FindDevice`, `com.miui.daemon`).

---

## Установка

1. Прошейте **`poco-x6-hyperos3-smooth-v2.0.zip`** в **Magisk / KernelSU / APatch → Модули → Установить из хранилища**.
2. Встроенное приложение **Poco X6 Optimizer v2.0** установится автоматически.
3. Перезагрузите смартфон и предоставьте приложению Root-права.

> **Откат:** при удалении модуля в Magisk и перезагрузке скрипт `uninstall.sh` автоматически восстановит исходные значения CPU Governor, системных параметров, отключённых пакетов и удалит приложение-компаньон.

---

## Обсуждение и обратная связь

- **Telegram:** [t.me/mzerionx_project](https://t.me/mzerionx_project) — обсуждение проектов, отзывы, багрепорты и обновления.
