#!/system/bin/sh
MODDIR=${0%/*}
STATE_DIR="/data/adb/poco_x6_smooth_state"
LOG_FILE="$MODDIR/module.log"
BUNDLED_APP_VER=$(grep -m1 '^versionCode=' "$MODDIR/module.prop" 2>/dev/null | cut -d= -f2)
[ -z "$BUNDLED_APP_VER" ] && BUNDLED_APP_VER="300"

mkdir -p "$STATE_DIR"

log_msg() {
  printf '[%s] %s\n' "$(date '+%Y-%m-%d %H:%M:%S' 2>/dev/null || echo 'boot')" "$1" >> "$LOG_FILE"
}

# Ожидание завершения загрузки (макс. 120 секунд)
COUNT=0
while [ "$(getprop sys.boot_completed)" != "1" ] && [ "$COUNT" -lt 60 ]; do
  sleep 2
  COUNT=$((COUNT + 1))
done
sleep 10

: > "$LOG_FILE"
log_msg "Запуск модуля Poco X6 HyperOS 3/4 Smoothness Optimizer v3.0"

# Авто-установка/обновление встроенного приложения
APK_PATH="$MODDIR/app/PocoX6Optimizer.apk"
INSTALLED_VER=$(cat "$STATE_DIR/app_installed" 2>/dev/null || echo "")
if [ -f "$APK_PATH" ] && [ "$INSTALLED_VER" != "$BUNDLED_APP_VER" ]; then
  APK_SIZE=$(wc -c < "$APK_PATH" 2>/dev/null)
  if [ -n "$APK_SIZE" ]; then
    if pm install -r -d -S "$APK_SIZE" < "$APK_PATH" >/dev/null 2>&1; then
      printf '%s' "$BUNDLED_APP_VER" > "$STATE_DIR/app_installed"
      log_msg "Встроенное приложение Poco X6 Optimizer v3.0 установлено/обновлено"
    else
      pm uninstall com.pocox6.hyperos.optimizer >/dev/null 2>&1
      if pm install -S "$APK_SIZE" < "$APK_PATH" >/dev/null 2>&1; then
        printf '%s' "$BUNDLED_APP_VER" > "$STATE_DIR/app_installed"
        log_msg "Встроенное приложение Poco X6 Optimizer v3.0 переустановлено"
      else
        log_msg "Не удалось автоустановить APK (можно установить вручную)"
      fi
    fi
  fi
fi

AUTO_ART_COMPILE=1
AUTO_FSTRIM=1
ENABLE_120HZ_TWEAK=1
FORCE_MIN_120HZ=0
BYPASS_POWERKEEPER_60HZ=0
GAME_MODE=0
[ -f "$MODDIR/config.conf" ] && . "$MODDIR/config.conf"

# Применение всех параметров конфигурации
sh "$MODDIR/apply_now.sh"

# Повторная синхронизация 120 Гц после того, как PowerKeeper/DisplayFeature завершат BOOT_COMPLETED
if [ "$ENABLE_120HZ_TWEAK" = "1" ] || [ "$BYPASS_POWERKEEPER_60HZ" = "1" ] || [ "$GAME_MODE" = "1" ]; then
  (
    for delay in 20 35; do
      sleep "$delay"
      [ -f "$MODDIR/config.conf" ] && . "$MODDIR/config.conf"
      if [ "$ENABLE_120HZ_TWEAK" = "1" ] || [ "$BYPASS_POWERKEEPER_60HZ" = "1" ] || [ "$GAME_MODE" = "1" ]; then
        settings put system is_smart_fps 0 >/dev/null 2>&1
        settings put system peak_refresh_rate 120 >/dev/null 2>&1
        settings put system user_refresh_rate 120 >/dev/null 2>&1
        settings put system miui_refresh_rate 120 >/dev/null 2>&1
        settings put secure miui_refresh_rate 120 >/dev/null 2>&1
        settings put secure user_refresh_rate 120 >/dev/null 2>&1
        if [ "$FORCE_MIN_120HZ" = "1" ]; then
          settings put system min_refresh_rate 120 >/dev/null 2>&1
        else
          settings put system min_refresh_rate 0 >/dev/null 2>&1
        fi
      fi
    done
    log_msg "Повторная синхронизация 120 Гц после BOOT_COMPLETED завершена."
  ) &
fi

# AOT-компиляция SystemUI, POCO Launcher и компонентов интерфейса (только если ещё не в speed)
if [ "$AUTO_ART_COMPILE" = "1" ]; then
  (
    for pkg in com.android.systemui com.mi.android.globallauncher com.miui.home com.miui.systemui.plugin com.miui.miwallpaper; do
      if pm list packages 2>/dev/null | grep -qx "package:$pkg"; then
        status=$(dumpsys package "$pkg" 2>/dev/null | grep -m 1 "status=")
        case "$status" in
          *status=speed*)
            log_msg "$pkg уже скомпилирован (speed)"
            ;;
          *)
            cmd package compile -m speed -f "$pkg" >/dev/null 2>&1
            log_msg "Выполнена ART-компиляция speed для $pkg"
            ;;
        esac
      fi
    done
    for pkg in com.android.settings com.miui.securitycenter com.xiaomi.misettings com.android.camera; do
      if pm list packages 2>/dev/null | grep -qx "package:$pkg"; then
        status=$(dumpsys package "$pkg" 2>/dev/null | grep -m 1 "status=")
        case "$status" in
          *status=speed*) ;;
          *)
            cmd package compile -m speed-profile "$pkg" >/dev/null 2>&1
            log_msg "Выполнена ART-компиляция speed-profile для $pkg"
            ;;
        esac
      fi
    done
  ) &
fi

# Автоматический fstrim раз в 3 дня (259200 секунд)
if [ "$AUTO_FSTRIM" = "1" ]; then
  now=$(date +%s 2>/dev/null || echo 0)
  last_trim=0
  [ -f "$STATE_DIR/last_trim" ] && last_trim=$(cat "$STATE_DIR/last_trim" 2>/dev/null || echo 0)
  diff=$((now - last_trim))
  if [ "$now" -gt 0 ] && [ "$diff" -ge 259200 ]; then
    fstrim /data 2>/dev/null
    fstrim /cache 2>/dev/null
    printf '%s' "$now" > "$STATE_DIR/last_trim"
    log_msg "Выполнен плановый fstrim /data и /cache"
  fi
fi

log_msg "Оптимизация при загрузке завершена."
