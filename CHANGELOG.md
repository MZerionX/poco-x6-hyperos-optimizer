# История изменений (native-dev)

## v2.0 (build 200)
- **OTA-обновления**: добавлена поддержка `updateJson` для Magisk / KernelSU / APatch и встроенный OTA-проверщик / автоустановщик во вкладке «О модуле» (скачивание ZIP, безопасная отложенная переустановка APK после перезагрузки).
- **Отдельная вкладка «Игры» (`#tab-game`)**: перенесены игровой режим (`GAME_MODE`) и выбор игр с привязкой к профилям (без блокировки скролла).
- **Исправление падения FPS при вращении камеры**:
  - `cmd power set-fixed-performance-mode-enabled false` вместо `true` (убран троттлинг `libperfmgr`);
  - `debug.sf.auto_latch_unsignaled=1` и `windowsmgr.max_events_per_sec=120` без `disable_backpressure`;
  - режим питания `speed_mode=1` + `POWER_PERFORMANCE_MODE_OPEN=1` + `thermal_message/sconfig=20` (`YUANSHEN`), мягкий `idle_timer=1000` / `bus_split=0` для Adreno 710 и `swappiness=20`;
  - добавлен безопасный сброс кэша `com.xiaomi.joyose` (сам пакет остаётся под защитой).
- **Отдельная вкладка «Фон» (`#tab-bg`)**: управление `DISABLE_APP_PRELOAD`, `CACHED_APPS_FREEZER` и массовая остановка фоновых приложений.
- **Ускорение интерфейса**: дизайн в стиле HyperOS Miuix 0.9.4, кэширование состояния в `localStorage` и ленивая загрузка списков пакетов.
- **Исправления**: корректный выход `grep -vx` при удалении последнего пакета из списка игр/стоп-фона и поштучный фолбэк для полной компиляции ART (`speed-profile`).
