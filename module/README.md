# Poco X6 HyperOS 3/4 Smoothness Optimizer v2.0 (Magisk / KernelSU / APatch)

Полностью обратимый модуль и лёгкое встроенное приложение **Poco X6 Optimizer v2.0** в стиле **Miuix Compose HyperOS** для повышения плавности интерфейса, анимаций, скроллинга и безопасной очистки в **HyperOS 3/4 (Android 16/17)** на **Poco X6 5G (garnet)** и других смартфонах Xiaomi/POCO.

## Что входит в архив v2.0

- **Встроенное приложение `Poco X6 Optimizer v2.0`** (`app/PocoX6Optimizer.apk`) с интерфейсом в стиле Miuix Compose HyperOS (5 вкладок: *Твики*, *Лаунчер*, *Очистка*, *Система*, *О модуле*).
- **POCO Launcher, CPU/GPU, 120 Гц и Debloater:** оптимизация `WALT hispeed_freq ~70%`, нижний порог GPU Adreno, масштабы `0.25x–1.0x`, обход 60 Гц PowerKeeper (*По желанию*), сканер `/pangu` + `/data/app` и защита `com.miui.daemon`.
- **KsuWebUI (`webroot/index.html`):** полная совместимость с запуском интерфейса из KernelSU / APatch Manager.

## Установка и откат

1. Прошейте **`poco-x6-hyperos3-smooth-v2.0.zip`** в **Magisk / KernelSU / APatch → Модули → Установить из хранилища**.
2. Перезагрузите смартфон и предоставьте Root-права приложению **Poco X6 Optimizer**.
3. Для полного возврата к стоку удалите модуль в Magisk — скрипт `uninstall.sh` вернёт все настройки, частоты и удалённые пакеты.
