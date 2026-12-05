# Poco X6 HyperOS 3/4 Smoothness Optimizer v1.0 (Magisk / KernelSU / APatch)

Комплексный модуль для повышения плавности интерфейса, анимаций и скроллинга в **HyperOS 3/4 (Android 16/17)** на **Poco X6 5G (garnet)** и других смартфонах Xiaomi/POCO со встроенным приложением **Poco X6 Optimizer v1.0** в стиле **Miuix HyperOS**.

## Что входит в архив v1.0
- **Magisk-модуль** (`post-fs-data.sh` + `service.sh` + `apply_now.sh` + `uninstall.sh`).
- **Встроенное приложение `Poco X6 Optimizer v1.0`** (`app/PocoX6Optimizer.apk`) с адаптивной иконкой HyperOS, фирменным логотипом и интерфейсом в стиле **Miuix**:
  - 4 вкладки в парящей нижней капсуле: **Твики**, **Очистка**, **Система**, **О модуле**.
  - Светлая и тёмная темы Miuix (автоподстройка под систему + ручной переключатель).
  - Карточки настроек и модальные диалоги выбора параметров.

## Основные возможности
1. **Плавный скроллинг, анимации и интерфейс:**
   - **SurfaceFlinger и Touch (`post-fs-data.sh`):** `debug.sf.latch_unsignaled=1`, `persist.sys.scrollingcache=3`, параметры инерции прокрутки (`fling_velocity`) и отклик сенсора (`windowsmgr.max_events_per_sec=150`, `low_latency_touch=1`).
   - **Графический движок HWUI:** `debug.hwui.renderer=skiagl` для стабильной отрисовки на Adreno 710.
   - **Приоритет активного окна (`UI_THREAD_BOOST`):** мягкий `uclamp.min` / `schedtune.boost` для `top-app`.
   - **Стиль анимаций HyperOS (`miui_home_animation_rate`)**, уровни эффектов оболочки (`Лёгкий`, `Баланс`, `Флагман`, `Сток`) и масштабы анимаций `0.5x / 0.75x / 0.85x / 1.0x`.
2. **Стабильные 120 Гц и CPU Governor:** отключение программного сброса частоты (`is_smart_fps=0`), переключение доступных говерноров CPU.
3. **Память, MGLRU и UFS 2.2:** тюнинг ZRAM (`swappiness=60`, `page-cluster=0`, `dirty_ratio`, `MGLRU`), очереди UFS (`read_ahead_kb=128`), лимит фантомных процессов (`128`), плановый `fstrim`.
4. **Расширенная очистка хлама прошивки (вкладка «Очистка»):**
   - Реклама и телеметрия, предустановленные игры и промо, приложения Google, службы Xiaomi, а также живой сканер разделов `/pangu` и `/data/app` + очистка `/data/miui/app/recommended`.
5. **Авто-компиляция UI (ART speed):** проверка и компиляция `SystemUI` и `POCO Launcher`.

## Установка
1. Прошейте **`poco-x6-hyperos3-smooth-v1.0.zip`** в **Magisk → Модули → Установить из хранилища**.
2. Встроенное приложение **Poco X6 Optimizer v1.0** установится автоматически.
3. Перезагрузите смартфон и выдайте приложению Root-права в Magisk.
