# Poco X6 HyperOS 3/4 Smoothness Optimizer v2.0 (Magisk / KernelSU / APatch)

Полностью обратимый модуль и лёгкое встроенное приложение **Poco X6 Optimizer v2.0** в стиле **Miuix Compose HyperOS** для максимальной плавности интерфейса, стабильного FPS в играх, контроля фона и безопасной очистки в **HyperOS 3/4 (Android 16/17)** на **Poco X6 5G (garnet)** и других смартфонах Xiaomi/POCO.

## Что входит в архив v2.0

- **Встроенное приложение `Poco X6 Optimizer v2.0`** (`app/PocoX6Optimizer.apk`, ~49 КБ) с быстрым аппаратно-ускоренным интерфейсом в стиле Miuix Compose HyperOS (6 вкладок: *Твики*, *Лаунчер*, *Фон*, *Очистка*, *Система*, *О модуле*).
- **Игровой режим (Макс. FPS):** `uclamp.min=35%`, `schedtune.boost=20`, порог GPU Adreno ~50% + `adrenoboost=2`, `speed_mode=1`, `Fixed Performance Mode`, выбор игр для `GameManager (performance)`, быстрая очистка ОЗУ и ART `speed` для игр.
- **Контроль фона (вкладка «Фон»):** отключение предзагрузки HyperOS (`DISABLE_APP_PRELOAD`), ядерная заморозка кэшированных процессов (`cgroup v2 Freezer`) и точечный «Стоп-фон» с фильтрами.
- **POCO Launcher, CPU/GPU, 120 Гц и Debloater:** оптимизация `WALT hispeed_freq ~70%`, нижний порог GPU Adreno, масштабы `0.25x–1.0x`, обход 60 Гц PowerKeeper (*По желанию*), сканер `/pangu` + `/data/app`, а также защита и автовосстановление `com.miui.daemon` и `com.xiaomi.joyose`.
- **KsuWebUI (`webroot/index.html`):** полная совместимость с запуском интерфейса из KernelSU / APatch Manager.

## Установка и откат

1. Прошейте **`poco-x6-hyperos3-smooth-v2.0.zip`** в **Magisk / KernelSU / APatch → Модули → Установить из хранилища**.
2. Перезагрузите смартфон и предоставьте Root-права приложению **Poco X6 Optimizer**.
3. Для полного возврата к стоку удалите модуль в Magisk — скрипт `uninstall.sh` вернёт все настройки, частоты, ограничения фона и удалённые пакеты.
