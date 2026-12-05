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

# Сброс лимита фантомных процессов
device_config delete activity_manager max_phantom_processes 2>/dev/null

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
