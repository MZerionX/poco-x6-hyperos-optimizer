#!/system/bin/sh
STATE_DIR="/data/adb/poco_x6_smooth_state"

# Восстановление исходного CPU Governor
if [ -f "$STATE_DIR/backup_gov.txt" ]; then
  while IFS='=' read -r pol_name orig_gov; do
    [ -z "$pol_name" ] && continue
    pol_path="/sys/devices/system/cpu/cpufreq/$pol_name/scaling_governor"
    [ -w "$pol_path" ] && [ -n "$orig_gov" ] && printf '%s' "$orig_gov" > "$pol_path" 2>/dev/null
  done < "$STATE_DIR/backup_gov.txt"
fi

# Восстановление исходных задержек CPU (walt/schedutil), GPU и uclamp
if [ -f "$STATE_DIR/backup_cpu_rates.txt" ]; then
  while IFS='=' read -r f orig; do
    [ -w "$f" ] && [ -n "$orig" ] && printf '%s' "$orig" > "$f" 2>/dev/null
  done < "$STATE_DIR/backup_cpu_rates.txt"
fi
if [ -f "$STATE_DIR/backup_gpu.txt" ]; then
  while IFS='=' read -r f orig; do
    [ -w "$f" ] && [ -n "$orig" ] && printf '%s' "$orig" > "$f" 2>/dev/null
  done < "$STATE_DIR/backup_gpu.txt"
fi
if [ -f "$STATE_DIR/backup_input_boost.txt" ]; then
  while IFS='=' read -r f orig; do
    [ -w "$f" ] && [ -n "$orig" ] && printf '%s' "$orig" > "$f" 2>/dev/null
  done < "$STATE_DIR/backup_input_boost.txt"
fi
if [ -f "$STATE_DIR/backup_walt_mig.txt" ]; then
  while IFS='=' read -r f orig; do
    [ -w "$f" ] && [ -n "$orig" ] && printf '%s' "$orig" > "$f" 2>/dev/null
  done < "$STATE_DIR/backup_walt_mig.txt"
fi
pm enable com.miui.powerkeeper/com.miui.powerkeeper.statemachine.PowerStateMachineService >/dev/null 2>&1
cmd appops set com.miui.powerkeeper WRITE_SETTINGS allow >/dev/null 2>&1
settings delete secure miui_refresh_rate >/dev/null 2>&1
settings delete secure user_refresh_rate >/dev/null 2>&1
settings delete system miui_refresh_rate >/dev/null 2>&1
settings delete system thermal_limit_refresh_rate >/dev/null 2>&1
for lpkg in com.mi.android.globallauncher com.miui.home com.miui.miwallpaper; do
  dumpsys deviceidle whitelist -"$lpkg" >/dev/null 2>&1
  cmd appops set "$lpkg" RUN_IN_BACKGROUND default >/dev/null 2>&1
  cmd appops set "$lpkg" RUN_ANY_IN_BACKGROUND default >/dev/null 2>&1
done
[ -w /dev/cpuctl/top-app/cpu.uclamp.min ] && printf '0' > /dev/cpuctl/top-app/cpu.uclamp.min 2>/dev/null
[ -w /dev/cpuctl/top-app/cpu.uclamp.latency_sensitive ] && printf '0' > /dev/cpuctl/top-app/cpu.uclamp.latency_sensitive 2>/dev/null
[ -w /dev/cpuctl/foreground/cpu.uclamp.min ] && printf '0' > /dev/cpuctl/foreground/cpu.uclamp.min 2>/dev/null
[ -w /dev/cpuctl/foreground/cpu.uclamp.latency_sensitive ] && printf '0' > /dev/cpuctl/foreground/cpu.uclamp.latency_sensitive 2>/dev/null
if [ -f "$STATE_DIR/backup_top_uclamp.txt" ]; then
  while IFS='=' read -r f orig; do
    [ -w "$f" ] && [ -n "$orig" ] && printf '%s' "$orig" > "$f" 2>/dev/null
  done < "$STATE_DIR/backup_top_uclamp.txt"
fi
[ -w /dev/stune/top-app/schedtune.boost ] && printf '0' > /dev/stune/top-app/schedtune.boost 2>/dev/null

# Восстановление исходных системных настроек
if [ -f "$STATE_DIR/backup_settings.txt" ]; then
  while IFS='=' read -r ns_key orig_val; do
    [ -z "$ns_key" ] && continue
    ns="${ns_key%%:*}"
    key="${ns_key#*:}"
    if [ "$orig_val" = "null" ] || [ -z "$orig_val" ]; then
      settings delete "$ns" "$key" 2>/dev/null
    else
      settings put "$ns" "$key" "$orig_val" 2>/dev/null
    fi
  done < "$STATE_DIR/backup_settings.txt"
fi

# Сброс лимита фантомных процессов, Freezer, Doze/Location и Игрового режима
device_config delete activity_manager max_phantom_processes >/dev/null 2>&1
device_config delete activity_manager_native_boot use_freezer >/dev/null 2>&1
device_config delete device_idle light_after_inactive_to >/dev/null 2>&1
device_config delete device_idle inactive_to >/dev/null 2>&1
device_config delete device_idle sensing_to >/dev/null 2>&1
device_config delete device_idle locating_to >/dev/null 2>&1
device_config delete location background_throttle_interval_ms >/dev/null 2>&1
if [ -f "$STATE_DIR/backup_uclamp.txt" ]; then
  while IFS='=' read -r f orig; do
    [ -w "$f" ] && [ -n "$orig" ] && printf '%s' "$orig" > "$f" 2>/dev/null
  done < "$STATE_DIR/backup_uclamp.txt"
fi
if [ -f "$STATE_DIR/backup_sysctl.txt" ]; then
  while IFS='=' read -r f orig; do
    [ -w "$f" ] && [ -n "$orig" ] && printf '%s' "$orig" > "$f" 2>/dev/null
  done < "$STATE_DIR/backup_sysctl.txt"
fi
cmd power set-fixed-performance-mode-enabled false >/dev/null 2>&1
if [ -e /sys/class/thermal/thermal_message/sconfig ]; then
  chmod 0664 /sys/class/thermal/thermal_message/sconfig 2>/dev/null
  chown system:system /sys/class/thermal/thermal_message/sconfig 2>/dev/null
  printf '0' > /sys/class/thermal/thermal_message/sconfig 2>/dev/null
fi
if [ -f "$STATE_DIR/game_pkgs.txt" ]; then
  while IFS= read -r gpkg; do
    [ -z "$gpkg" ] && continue
    cmd game mode standard "$gpkg" >/dev/null 2>&1
  done < "$STATE_DIR/game_pkgs.txt"
fi

# Восстановление ограниченных в фоне пользовательских приложений
if [ -f "$STATE_DIR/bg_restricted_pkgs.txt" ]; then
  while IFS= read -r pkg; do
    [ -z "$pkg" ] && continue
    cmd appops set "$pkg" RUN_IN_BACKGROUND allow >/dev/null 2>&1
    cmd appops set "$pkg" RUN_ANY_IN_BACKGROUND allow >/dev/null 2>&1
    cmd appops set "$pkg" 10008 default >/dev/null 2>&1
    cmd appops set "$pkg" BOOT_COMPLETED default >/dev/null 2>&1
    cmd appops set "$pkg" WAKE_LOCK default >/dev/null 2>&1
    am set-standby-bucket "$pkg" active >/dev/null 2>&1
  done < "$STATE_DIR/bg_restricted_pkgs.txt"
fi

# Восстановление удалённых пакетов телеметрии
if [ -f "$STATE_DIR/removed_pkgs.txt" ]; then
  while IFS= read -r pkg; do
    [ -z "$pkg" ] && continue
    cmd package install-existing "$pkg" >/dev/null 2>&1
  done < "$STATE_DIR/removed_pkgs.txt"
fi

# Удаление встроенного приложения модуля
pm uninstall com.pocox6.hyperos.optimizer >/dev/null 2>&1

rm -rf "$STATE_DIR"
