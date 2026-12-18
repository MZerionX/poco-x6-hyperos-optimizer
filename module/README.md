# Poco X6 HyperOS 3/4 Smoothness Optimizer v3.0 (Magisk / KernelSU / APatch + LSPosed)

Полностью обратимый гибридный модуль (**Magisk + LSPosed**) и лёгкое встроенное приложение **Poco X6 Optimizer v3.0** в стиле **Miuix Compose HyperOS** для максимальной плавности интерфейса, ускорения анимаций HyperOS/POCO Launcher, стабильного FPS в играх, контроля фона и безопасной очистки в **HyperOS 3/4 (Android 16/17)** на **Poco X6 5G (garnet)** и других смартфонах Xiaomi/POCO.

## Что входит в архив v3.0

- **Встроенное приложение `Poco X6 Optimizer v3.0`** (`app/PocoX6Optimizer.apk`) с интерфейсом в стиле Miuix Compose HyperOS (7 вкладок: *Твики*, *Игры*, *Лаунчер*, *Фон*, *Очистка*, *Система*, *О модуле*) и встроенным **LSPosed-модулем**.
- **LSPosed-ускорение лаунчера (вкладка «Лаунчер»):** скорость анимаций `Folme` (`0.5x–Мгновенно`), `zero-delay`, независимая скорость папок (`0.5x–3.0x`), калиброванная задержка удержания жеста «Недавние» (`20–180 мс`) и компактные логи LSPosed (*Копировать / Очистить*).
- **Твики, Blur и 120 Гц:** 4 пресета (включая **«Холодный / Автономность»**), карточка **«Размытие (Blur) и эффекты»** (`Оптимизирован / Откл. / Сток`), стабильные `120 Гц` после перезагрузки, `WALT` / `GPU Adreno`, обход 60 Гц PowerKeeper (*По желанию*).
- **Игры, фон и Debloater:** настоящие иконки и названия приложений, фильтр игр, усиленный **«Стоп-фон»** (Autostart/WakeLock/Force-stop), `cgroup v2 Freezer`, вкладка **«Все пакеты»** и ручной обратимый контроль `com.miui.daemon` / `com.xiaomi.joyose`.
- **OTA-обновления и KsuWebUI:** поддержка `updateJson` в Magisk / KernelSU / APatch + встроенный OTA-установщик и совместимость с `WebUI`.

## Установка и активация

1. Прошейте **`poco-x6-hyperos3-smooth-v3.0.zip`** в **Magisk / KernelSU / APatch → Модули → Установить из хранилища** и перезагрузите смартфон.
2. Откройте **Poco X6 Optimizer** (устанавливается автоматически) и выдайте Root-доступ.
3. *(Для анимаций Folme, папок и жеста «Недавние»)*: включите **`Poco X6 Optimizer`** в **LSPosed Manager**, отметьте в области видимости лаунчер (`com.mi.android.globallauncher` или `com.miui.home`) и нажмите **«Перезапустить лаунчер»** на вкладке *«Лаунчер»*.
4. Для полного возврата к стоку удалите модуль в Magisk / KernelSU / APatch — скрипт `uninstall.sh` вернёт все настройки, частоты, ограничения фона и удалённые пакеты.

## Сообщество

- **Telegram-канал:** `https://t.me/mzerionx_project_channel` (`@mzerionx_project_channel`)
- **Telegram-чат:** `https://t.me/mzerionx_project` (`@mzerionx_project`)
