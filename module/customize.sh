#!/sbin/sh
SKIPUNZIP=0

ui_print "***********************************************"
ui_print " Poco X6 HyperOS 3/4 Smoothness Optimizer v3.0 "
ui_print "***********************************************"

if [ "$ARCH" != "arm64" ]; then
  abort "! Поддерживаются только устройства ARM64."
fi

if [ "$API" -lt 34 ]; then
  ui_print "! Предупреждение: модуль рассчитан на Android 14-17 (HyperOS 3/4)."
fi

DEVICE=$(getprop ro.product.device)
ui_print "- Обнаружено устройство: $DEVICE (API $API)"

if [ "$DEVICE" != "garnet" ]; then
  ui_print "! Примечание: профиль создан для Poco X6 (garnet),"
  ui_print "  но безопасные твики сработают и на других Xiaomi/POCO."
fi

# Сохраняем пользовательский config.conf при обновлении модуля
OLD_CFG="/data/adb/modules/poco_x6_hyperos3_smooth/config.conf"
if [ -f "$OLD_CFG" ]; then
  ui_print "- Найден существующий config.conf, сохраняем ваши настройки..."
  cp -f "$OLD_CFG" "$MODPATH/config.conf"
fi

ui_print "- Настройка прав доступа..."
set_perm_recursive "$MODPATH" 0 0 0755 0644
set_perm "$MODPATH/post-fs-data.sh" 0 0 0755
set_perm "$MODPATH/service.sh" 0 0 0755
set_perm "$MODPATH/apply_now.sh" 0 0 0755
set_perm "$MODPATH/uninstall.sh" 0 0 0755
set_perm "$MODPATH/action.sh" 0 0 0755
[ -f "$MODPATH/zygisk/arm64-v8a.so" ] && set_perm "$MODPATH/zygisk/arm64-v8a.so" 0 0 0755

# Установка/обновление встроенного приложения Poco X6 Optimizer
STATE_DIR="/data/adb/poco_x6_smooth_state"
APK_PATH="$MODPATH/app/PocoX6Optimizer.apk"
BUNDLED_APP_VER=$(grep -m1 '^versionCode=' "$MODPATH/module.prop" 2>/dev/null | cut -d= -f2)
[ -z "$BUNDLED_APP_VER" ] && BUNDLED_APP_VER="300"

if [ -f "$STATE_DIR/skip_live_apk_install" ]; then
  rm -f "$STATE_DIR/app_installed"
  ui_print "- OTA-режим: обновление APK завершится при следующей загрузке."
elif [ "$BOOTMODE" = "true" ] && [ -f "$APK_PATH" ]; then
  ui_print "- Установка приложения Poco X6 Optimizer..."
  APK_SIZE=$(wc -c < "$APK_PATH" 2>/dev/null)
  if [ -n "$APK_SIZE" ]; then
    if pm install -r -d -S "$APK_SIZE" < "$APK_PATH" >/dev/null 2>&1; then
      mkdir -p "$STATE_DIR"
      printf '%s' "$BUNDLED_APP_VER" > "$STATE_DIR/app_installed"
      ui_print "- Приложение Poco X6 Optimizer успешно установлено!"
    else
      pm uninstall com.pocox6.hyperos.optimizer >/dev/null 2>&1
      if pm install -S "$APK_SIZE" < "$APK_PATH" >/dev/null 2>&1; then
        mkdir -p "$STATE_DIR"
        printf '%s' "$BUNDLED_APP_VER" > "$STATE_DIR/app_installed"
        ui_print "- Приложение Poco X6 Optimizer переустановлено!"
      else
        ui_print "- Установка приложения завершится автоматически после перезагрузки."
        rm -f "$STATE_DIR/app_installed"
      fi
    fi
  fi
fi

ui_print "- Готово! Перезагрузите устройство для применения модуля."
