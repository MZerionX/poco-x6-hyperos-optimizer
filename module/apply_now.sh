#!/system/bin/sh
MODDIR=${0%/*}
STATE_DIR="/data/adb/poco_x6_smooth_state"
LOG_FILE="$MODDIR/module.log"

mkdir -p "$STATE_DIR"

log_msg() {
  printf '[%s] %s\n' "$(date '+%Y-%m-%d %H:%M:%S' 2>/dev/null || echo 'apply')" "$1" >> "$LOG_FILE"
}

write_val() {
  if [ -w "$1" ]; then
    printf '%s' "$2" > "$1" 2>/dev/null && log_msg "SET $1 = $2"
  fi
}

backup_setting() {
  ns="$1"
  key="$2"
  backup_file="$STATE_DIR/backup_settings.txt"
  if ! grep -q "^${ns}:${key}=" "$backup_file" 2>/dev/null; then
    val=$(settings get "$ns" "$key" 2>/dev/null)
    [ -z "$val" ] && val="null"
    printf '%s:%s=%s\n' "$ns" "$key" "$val" >> "$backup_file"
  fi
}

restore_one_setting() {
  ns="$1"
  key="$2"
  backup_file="$STATE_DIR/backup_settings.txt"
  if [ -f "$backup_file" ]; then
    line=$(grep "^${ns}:${key}=" "$backup_file" 2>/dev/null | head -n 1)
    if [ -n "$line" ]; then
      orig_val="${line#*=}"
      if [ "$orig_val" = "null" ] || [ -z "$orig_val" ]; then
        settings delete "$ns" "$key" 2>/dev/null
      else
        settings put "$ns" "$key" "$orig_val" 2>/dev/null
      fi
      return
    fi
  fi
  settings delete "$ns" "$key" 2>/dev/null
}

# Значения по умолчанию
CPU_GOVERNOR=stock
SMOOTH_SCROLL_RENDER=1
HWUI_RENDERER=skiagl
UI_THREAD_BOOST=1
INSTANT_TOUCH_INPUT=1
FAST_CPU_RESPONSE=1
GPU_BOOST_FLOOR=1
THERMAL_RELAX=1
BYPASS_POWERKEEPER_60HZ=0
HOME_ANIM_RATE=2
OPTIMIZE_POCO_LAUNCHER=1
RECENTS_STYLE=keep
ANIMATION_SCALE=0.5
BLUR_MODE=""
BLUR_SF_EXPENSIVE=""
BLUR_NO_APPLAUNCH=""
BLUR_NO_NOISE_TEX=""
DISABLE_WINDOW_BLURS=1
UI_RENDER_LEVEL=light
ENABLE_120HZ_TWEAK=1
FORCE_MIN_120HZ=0
PHANTOM_PROCESS_LIMIT=128
TUNE_VM_AND_IO=1
AUTO_ART_COMPILE=1
AUTO_FSTRIM=1
DEBLOAT_TELEMETRY=1
DISABLE_APP_PRELOAD=1
CACHED_APPS_FREEZER=0
GAME_MODE=0
BATTERY_DOZE_TUNE=0
BATTERY_RADIO_SCAN=0
BATTERY_CPU_ECO=0
BATTERY_SYS_SAVERS=0

if [ -f "$MODDIR/config.conf" ]; then
  . "$MODDIR/config.conf"
fi

# 0. CPU Governor
gov_backup="$STATE_DIR/backup_gov.txt"
for pol in /sys/devices/system/cpu/cpufreq/policy*; do
  [ -r "$pol/scaling_governor" ] || continue
  pol_name=$(basename "$pol")
  if ! grep -q "^${pol_name}=" "$gov_backup" 2>/dev/null; then
    orig_gov=$(cat "$pol/scaling_governor" 2>/dev/null)
    [ -n "$orig_gov" ] && printf '%s=%s\n' "$pol_name" "$orig_gov" >> "$gov_backup"
  fi
done

if [ "$CPU_GOVERNOR" != "stock" ] && [ -n "$CPU_GOVERNOR" ]; then
  applied_gov=0
  for pol in /sys/devices/system/cpu/cpufreq/policy*; do
    [ -w "$pol/scaling_governor" ] || continue
    if grep -qw "$CPU_GOVERNOR" "$pol/scaling_available_governors" 2>/dev/null; then
      printf '%s' "$CPU_GOVERNOR" > "$pol/scaling_governor" 2>/dev/null && applied_gov=1
    fi
  done
  if [ "$applied_gov" = "1" ]; then
    log_msg "CPU Governor установлен: $CPU_GOVERNOR"
  else
    log_msg "CPU Governor '$CPU_GOVERNOR' не поддерживается ядром"
  fi
else
  if [ -f "$gov_backup" ]; then
    while IFS='=' read -r pol_name orig_gov; do
      [ -z "$pol_name" ] && continue
      pol_path="/sys/devices/system/cpu/cpufreq/$pol_name/scaling_governor"
      [ -w "$pol_path" ] && [ -n "$orig_gov" ] && printf '%s' "$orig_gov" > "$pol_path" 2>/dev/null
    done < "$gov_backup"
  fi
  log_msg "CPU Governor: сток (авто)"
fi

# 1. Приоритет отрисовки активного окна и отклик тача (top-app + latency_sensitive + touch rate)
top_uclamp_backup="$STATE_DIR/backup_top_uclamp.txt"
for uf in /dev/cpuctl/top-app/cpu.uclamp.max /dev/cpuctl/foreground/cpu.uclamp.max; do
  [ -r "$uf" ] || continue
  if ! grep -q "^${uf}=" "$top_uclamp_backup" 2>/dev/null; then
    orig=$(cat "$uf" 2>/dev/null)
    [ -n "$orig" ] && printf '%s=%s\n' "$uf" "$orig" >> "$top_uclamp_backup"
  fi
done

if [ "$GAME_MODE" = "1" ]; then
  write_val /dev/cpuctl/top-app/cpu.uclamp.max max
  write_val /dev/cpuctl/top-app/cpu.uclamp.min 50
  write_val /dev/cpuctl/top-app/cpu.uclamp.latency_sensitive 1
  write_val /dev/cpuctl/foreground/cpu.uclamp.max max
  write_val /dev/cpuctl/foreground/cpu.uclamp.min 20
  write_val /dev/stune/top-app/schedtune.boost 25
  write_val /dev/stune/top-app/schedtune.prefer_idle 1
  for tp in /sys/devices/virtual/touch/touch_dev/bump_sample_rate \
            /sys/class/touch/touch_dev/bump_sample_rate \
            /sys/devices/platform/goodix_ts.0/switch_report_rate; do
    write_val "$tp" 1
  done
  log_msg "Игровой буст top-app включён (uclamp.min=50, boost=25, тач max)"
elif [ "$UI_THREAD_BOOST" = "1" ] && [ "$BATTERY_CPU_ECO" != "1" ]; then
  write_val /dev/cpuctl/top-app/cpu.uclamp.max max
  write_val /dev/cpuctl/top-app/cpu.uclamp.min 35
  write_val /dev/cpuctl/top-app/cpu.uclamp.latency_sensitive 1
  write_val /dev/cpuctl/foreground/cpu.uclamp.max max
  write_val /dev/cpuctl/foreground/cpu.uclamp.min 25
  write_val /dev/cpuctl/foreground/cpu.uclamp.latency_sensitive 1
  write_val /dev/stune/top-app/schedtune.boost 15
  write_val /dev/stune/top-app/schedtune.prefer_idle 1
  for tp in /sys/devices/virtual/touch/touch_dev/bump_sample_rate \
            /sys/class/touch/touch_dev/bump_sample_rate \
            /sys/devices/platform/goodix_ts.0/switch_report_rate; do
    write_val "$tp" 1
  done
  log_msg "Приоритет отрисовки top-app/foreground (uclamp=35/25) и отклик тача включены"
else
  write_val /dev/cpuctl/top-app/cpu.uclamp.min 0
  write_val /dev/cpuctl/top-app/cpu.uclamp.latency_sensitive 0
  write_val /dev/cpuctl/foreground/cpu.uclamp.min 0
  write_val /dev/cpuctl/foreground/cpu.uclamp.latency_sensitive 0
  write_val /dev/stune/top-app/schedtune.boost 0
  if [ -f "$top_uclamp_backup" ]; then
    while IFS='=' read -r uf orig; do
      [ -w "$uf" ] && [ -n "$orig" ] && printf '%s' "$orig" > "$uf" 2>/dev/null
    done < "$top_uclamp_backup"
  fi
  for tp in /sys/devices/virtual/touch/touch_dev/bump_sample_rate \
            /sys/class/touch/touch_dev/bump_sample_rate \
            /sys/devices/platform/goodix_ts.0/switch_report_rate; do
    write_val "$tp" 0
  done
  log_msg "Приоритет отрисовки top-app в стоке"
fi

# 1a. Ультра-отклик тача и запуска (Input Boost WALT+legacy, быстрый long-press, миграция на A78 и SystemUI)
input_boost_backup="$STATE_DIR/backup_input_boost.txt"
for ibf in /sys/devices/system/cpu/cpu_boost/input_boost_ms \
           /sys/devices/system/cpu/cpu_boost/input_boost_freq \
           /sys/devices/system/cpu/cpu_boost/sched_boost_on_input \
           /sys/module/cpu_boost/parameters/input_boost_ms \
           /proc/sys/walt/input_boost_ms \
           /proc/sys/walt/input_boost_freq \
           /proc/sys/walt/input_boost/input_boost_ms \
           /proc/sys/walt/input_boost/input_boost_freq \
           /proc/sys/walt/sched_boost_on_input; do
  [ -r "$ibf" ] || continue
  if ! grep -q "^${ibf}=" "$input_boost_backup" 2>/dev/null; then
    orig=$(tr '\n\t' '  ' < "$ibf" 2>/dev/null | sed 's/  */ /g; s/^ //; s/ $//')
    [ -n "$orig" ] && printf '%s=%s\n' "$ibf" "$orig" >> "$input_boost_backup"
  fi
done

walt_mig_backup="$STATE_DIR/backup_walt_mig.txt"
for wmf in /proc/sys/walt/sched_upmigrate \
           /proc/sys/walt/sched_downmigrate \
           /proc/sys/walt/sched_busy_hyst_ns \
           /proc/sys/walt/sched_conservative_pl \
           /proc/sys/walt/sched_low_latency \
           /proc/sys/walt/sched_asymcap_boost; do
  [ -r "$wmf" ] || continue
  if ! grep -q "^${wmf}=" "$walt_mig_backup" 2>/dev/null; then
    orig=$(tr '\n\t' '  ' < "$wmf" 2>/dev/null | sed 's/  */ /g; s/^ //; s/ $//')
    [ -n "$orig" ] && printf '%s=%s\n' "$wmf" "$orig" >> "$walt_mig_backup"
  fi
done

backup_setting secure long_press_timeout
backup_setting secure multi_press_timeout
backup_setting secure tap_duration_enabled
backup_setting secure tap_duration_threshold
backup_setting secure touch_blocking_enabled

if [ "$INSTANT_TOUCH_INPUT" = "1" ] && [ "$BATTERY_CPU_ECO" != "1" ]; then
  settings put secure long_press_timeout 240 >/dev/null 2>&1
  settings put secure multi_press_timeout 200 >/dev/null 2>&1
  settings put secure tap_duration_enabled 0 >/dev/null 2>&1
  settings put secure tap_duration_threshold 0 >/dev/null 2>&1
  settings put secure touch_blocking_enabled 0 >/dev/null 2>&1

  for ibm in /sys/devices/system/cpu/cpu_boost/input_boost_ms \
             /sys/module/cpu_boost/parameters/input_boost_ms \
             /proc/sys/walt/input_boost_ms \
             /proc/sys/walt/input_boost/input_boost_ms; do
    write_val "$ibm" 150
  done
  write_val /sys/devices/system/cpu/cpu_boost/sched_boost_on_input 1
  write_val /proc/sys/walt/sched_boost_on_input 1

  ib_pair_str=""
  for pol in /sys/devices/system/cpu/cpufreq/policy*; do
    [ -r "$pol/scaling_available_frequencies" ] || continue
    pnum=${pol##*policy}
    freqs=$(tr ' ' '\n' < "$pol/scaling_available_frequencies" | grep -E '^[0-9]+$' | sort -n | uniq)
    cnt=$(printf '%s\n' "$freqs" | wc -l)
    if [ "$cnt" -gt 2 ]; then
      idx=$((cnt * 75 / 100))
      [ "$idx" -lt 1 ] && idx=1
      bf=$(printf '%s\n' "$freqs" | sed -n "${idx}p")
      [ -n "$bf" ] && ib_pair_str="${ib_pair_str:+${ib_pair_str} }${pnum}:${bf}"
    fi
  done

  ib_percpu_str=""
  for cpu_idx in 0 1 2 3 4 5 6 7; do
    cpudir="/sys/devices/system/cpu/cpu${cpu_idx}"
    [ -r "$cpudir/cpufreq/scaling_available_frequencies" ] || continue
    freqs=$(tr ' ' '\n' < "$cpudir/cpufreq/scaling_available_frequencies" | grep -E '^[0-9]+$' | sort -n | uniq)
    cnt=$(printf '%s\n' "$freqs" | wc -l)
    bf="0"
    if [ "$cnt" -gt 2 ]; then
      idx=$((cnt * 75 / 100))
      [ "$idx" -lt 1 ] && idx=1
      bf=$(printf '%s\n' "$freqs" | sed -n "${idx}p")
      [ -z "$bf" ] && bf="0"
    fi
    ib_percpu_str="${ib_percpu_str:+${ib_percpu_str} }${bf}"
  done

  for ibf_node in /sys/devices/system/cpu/cpu_boost/input_boost_freq \
                  /proc/sys/walt/input_boost_freq \
                  /proc/sys/walt/input_boost/input_boost_freq; do
    [ -w "$ibf_node" ] || continue
    cur_ib=$(cat "$ibf_node" 2>/dev/null)
    case "$cur_ib" in
      *:*)
        [ -n "$ib_pair_str" ] && write_val "$ibf_node" "$ib_pair_str"
        ;;
      *)
        [ -n "$ib_percpu_str" ] && write_val "$ibf_node" "$ib_percpu_str"
        ;;
    esac
  done

  if [ -w /proc/sys/walt/sched_upmigrate ]; then
    cur_up=$(cat /proc/sys/walt/sched_upmigrate 2>/dev/null)
    up_cnt=$(printf '%s\n' "$cur_up" | wc -w)
    if [ "$up_cnt" -ge 2 ]; then
      write_val /proc/sys/walt/sched_upmigrate "55 75"
    else
      write_val /proc/sys/walt/sched_upmigrate "55"
    fi
  fi
  if [ -w /proc/sys/walt/sched_downmigrate ]; then
    cur_dn=$(cat /proc/sys/walt/sched_downmigrate 2>/dev/null)
    dn_cnt=$(printf '%s\n' "$cur_dn" | wc -w)
    if [ "$dn_cnt" -ge 2 ]; then
      write_val /proc/sys/walt/sched_downmigrate "35 55"
    else
      write_val /proc/sys/walt/sched_downmigrate "35"
    fi
  fi
  write_val /proc/sys/walt/sched_busy_hyst_ns 15000000
  write_val /proc/sys/walt/sched_conservative_pl 0
  write_val /proc/sys/walt/sched_low_latency 1
  write_val /proc/sys/walt/sched_asymcap_boost 1

  for spid in $(pidof com.android.systemui 2>/dev/null) $(pidof com.miui.systemui.plugin 2>/dev/null) $(pidof com.mi.android.globallauncher 2>/dev/null) $(pidof com.miui.home 2>/dev/null); do
    renice -n -10 -p "$spid" >/dev/null 2>&1
    ionice -c 2 -n 0 -p "$spid" >/dev/null 2>&1
  done
  log_msg "Ультра-отклик тача и запуска включён (Input Boost 150ms, long_press=240ms, WALT 55/75 + low_latency + SystemUI -10)"
else
  restore_one_setting secure long_press_timeout
  restore_one_setting secure multi_press_timeout
  restore_one_setting secure tap_duration_enabled
  restore_one_setting secure tap_duration_threshold
  restore_one_setting secure touch_blocking_enabled
  if [ -f "$input_boost_backup" ]; then
    while IFS='=' read -r ibf orig; do
      [ -w "$ibf" ] && [ -n "$orig" ] && printf '%s' "$orig" > "$ibf" 2>/dev/null
    done < "$input_boost_backup"
  fi
  if [ -f "$walt_mig_backup" ]; then
    while IFS='=' read -r wmf orig; do
      [ -w "$wmf" ] && [ -n "$orig" ] && printf '%s' "$orig" > "$wmf" 2>/dev/null
    done < "$walt_mig_backup"
  fi
  log_msg "Параметры ультра-отклика тача возвращены к стоку"
fi

# 1b. Мгновенный отклик планировщика частот CPU (walt / schedutil rate limits + hispeed_freq + pl + rtg_boost_freq)
rate_backup="$STATE_DIR/backup_cpu_rates.txt"
for pol in /sys/devices/system/cpu/cpufreq/policy*; do
  [ -d "$pol" ] || continue
  for sub in walt schedutil; do
    [ -d "$pol/$sub" ] || continue
    for node in up_rate_limit_us down_rate_limit_us hispeed_freq hispeed_load pl rtg_boost_freq; do
      f="$pol/$sub/$node"
      [ -r "$f" ] || continue
      if ! grep -q "^${f}=" "$rate_backup" 2>/dev/null; then
        orig=$(tr '\n\t' '  ' < "$f" 2>/dev/null | sed 's/  */ /g; s/^ //; s/ $//')
        [ -n "$orig" ] && printf '%s=%s\n' "$f" "$orig" >> "$rate_backup"
      fi
    done
  done
done

if [ "$GAME_MODE" = "1" ]; then
  hs_pct=90
  down_us=50000
  hs_load=45
  for pol in /sys/devices/system/cpu/cpufreq/policy*; do
    target_hs=""
    if [ -r "$pol/scaling_available_frequencies" ]; then
      freqs=$(tr ' ' '\n' < "$pol/scaling_available_frequencies" | grep -E '^[0-9]+$' | sort -n | uniq)
      cnt=$(printf '%s\n' "$freqs" | wc -l)
      if [ "$cnt" -gt 2 ]; then
        idx=$((cnt * hs_pct / 100))
        [ "$idx" -lt 1 ] && idx=1
        target_hs=$(printf '%s\n' "$freqs" | sed -n "${idx}p")
      fi
    fi
    for sub in walt schedutil; do
      [ -d "$pol/$sub" ] || continue
      write_val "$pol/$sub/up_rate_limit_us" 0
      write_val "$pol/$sub/down_rate_limit_us" "$down_us"
      [ -n "$target_hs" ] && write_val "$pol/$sub/hispeed_freq" "$target_hs"
      [ -n "$target_hs" ] && write_val "$pol/$sub/rtg_boost_freq" "$target_hs"
      write_val "$pol/$sub/hispeed_load" "$hs_load"
      write_val "$pol/$sub/pl" 1
    done
  done
  log_msg "Планировщик CPU настроен для игры (down=${down_us}us, hispeed~${hs_pct}%, load=${hs_load}, pl=1)"
elif [ "$BATTERY_CPU_ECO" = "1" ]; then
  hs_pct=40
  up_us=4000
  down_us=1000
  hs_load=90
  for pol in /sys/devices/system/cpu/cpufreq/policy*; do
    target_hs=""
    if [ -r "$pol/scaling_available_frequencies" ]; then
      freqs=$(tr ' ' '\n' < "$pol/scaling_available_frequencies" | grep -E '^[0-9]+$' | sort -n | uniq)
      cnt=$(printf '%s\n' "$freqs" | wc -l)
      if [ "$cnt" -gt 2 ]; then
        idx=$((cnt * hs_pct / 100))
        [ "$idx" -lt 1 ] && idx=1
        target_hs=$(printf '%s\n' "$freqs" | sed -n "${idx}p")
      fi
    fi
    for sub in walt schedutil; do
      [ -d "$pol/$sub" ] || continue
      write_val "$pol/$sub/up_rate_limit_us" "$up_us"
      write_val "$pol/$sub/down_rate_limit_us" "$down_us"
      [ -n "$target_hs" ] && write_val "$pol/$sub/hispeed_freq" "$target_hs"
      write_val "$pol/$sub/hispeed_load" "$hs_load"
      write_val "$pol/$sub/pl" 0
    done
  done
  log_msg "Экономный профиль CPU включён (up=${up_us}us, down=${down_us}us, hispeed~${hs_pct}%, load=${hs_load})"
elif [ "$FAST_CPU_RESPONSE" = "1" ]; then
  hs_pct=85
  down_us=40000
  hs_load=50
  for pol in /sys/devices/system/cpu/cpufreq/policy*; do
    # Вычисляем целевую hispeed_freq из реального списка доступных частот ядра
    target_hs=""
    if [ -r "$pol/scaling_available_frequencies" ]; then
      freqs=$(tr ' ' '\n' < "$pol/scaling_available_frequencies" | grep -E '^[0-9]+$' | sort -n | uniq)
      cnt=$(printf '%s\n' "$freqs" | wc -l)
      if [ "$cnt" -gt 2 ]; then
        idx=$((cnt * hs_pct / 100))
        [ "$idx" -lt 1 ] && idx=1
        target_hs=$(printf '%s\n' "$freqs" | sed -n "${idx}p")
      fi
    fi
    for sub in walt schedutil; do
      [ -d "$pol/$sub" ] || continue
      write_val "$pol/$sub/up_rate_limit_us" 0
      write_val "$pol/$sub/down_rate_limit_us" "$down_us"
      [ -n "$target_hs" ] && write_val "$pol/$sub/hispeed_freq" "$target_hs"
      [ -n "$target_hs" ] && write_val "$pol/$sub/rtg_boost_freq" "$target_hs"
      write_val "$pol/$sub/hispeed_load" "$hs_load"
      write_val "$pol/$sub/pl" 1
    done
  done
  log_msg "Планировщик CPU настроен (down=${down_us}us, hispeed~${hs_pct}%, load=${hs_load}, pl=1)"
else
  if [ -f "$rate_backup" ]; then
    while IFS='=' read -r f orig; do
      [ -w "$f" ] && [ -n "$orig" ] && printf '%s' "$orig" > "$f" 2>/dev/null
    done < "$rate_backup"
  fi
  log_msg "Задержки и hispeed CPU возвращены к стоку"
fi

# 1c. Мягкий нижний порог частоты GPU Adreno (исключает просадки в играх и при скролле)
gpu_root="/sys/class/kgsl/kgsl-3d0"
gpu_dir="$gpu_root/devfreq"
gpu_backup="$STATE_DIR/backup_gpu.txt"
if [ -d "$gpu_dir" ]; then
  for f in "$gpu_dir/min_freq" "$gpu_dir/adrenoboost" "$gpu_root/idle_timer" "$gpu_root/bus_split"; do
    [ -r "$f" ] || continue
    if ! grep -q "^${f}=" "$gpu_backup" 2>/dev/null; then
      orig=$(cat "$f" 2>/dev/null)
      [ -n "$orig" ] && printf '%s=%s\n' "$f" "$orig" >> "$gpu_backup"
    fi
  done

  if [ "$GAME_MODE" = "1" ]; then
    if [ -r "$gpu_dir/available_frequencies" ]; then
      gfreqs=$(tr ' ' '\n' < "$gpu_dir/available_frequencies" | grep -E '^[0-9]+$' | sort -n | uniq)
      gcnt=$(printf '%s\n' "$gfreqs" | wc -l)
      if [ "$gcnt" -ge 3 ]; then
        gidx=$((gcnt / 2))
        [ "$gidx" -lt 3 ] && gidx=3
        gfloor=$(printf '%s\n' "$gfreqs" | sed -n "${gidx}p")
        [ -n "$gfloor" ] && write_val "$gpu_dir/min_freq" "$gfloor"
      fi
    fi
    write_val "$gpu_dir/adrenoboost" 2
    write_val "$gpu_root/idle_timer" 1000
    write_val "$gpu_root/bus_split" 0
    log_msg "Игровой GPU буст Adreno включён (~50% + adrenoboost=2, idle_timer=1000, bus_split=0)"
  elif [ "$BATTERY_CPU_ECO" = "1" ]; then
    if [ -r "$gpu_dir/available_frequencies" ]; then
      gfloor=$(tr ' ' '\n' < "$gpu_dir/available_frequencies" | grep -E '^[0-9]+$' | sort -n | uniq | head -n 1)
      [ -n "$gfloor" ] && write_val "$gpu_dir/min_freq" "$gfloor"
    fi
    write_val "$gpu_dir/adrenoboost" 0
    write_val "$gpu_root/idle_timer" 64
    log_msg "Экономный режим GPU Adreno включён (min_freq мин., adrenoboost=0, idle_timer=64)"
  elif [ "$GPU_BOOST_FLOOR" = "1" ]; then
    if [ -r "$gpu_dir/available_frequencies" ]; then
      gfreqs=$(tr ' ' '\n' < "$gpu_dir/available_frequencies" | grep -E '^[0-9]+$' | sort -n | uniq)
      gcnt=$(printf '%s\n' "$gfreqs" | wc -l)
      if [ "$gcnt" -ge 3 ]; then
        gidx=$((gcnt * 30 / 100))
        [ "$gidx" -lt 2 ] && gidx=2
        gfloor=$(printf '%s\n' "$gfreqs" | sed -n "${gidx}p")
        [ -n "$gfloor" ] && write_val "$gpu_dir/min_freq" "$gfloor"
      fi
    fi
    write_val "$gpu_dir/adrenoboost" 2
    write_val "$gpu_root/idle_timer" 160
    write_val "$gpu_root/bus_split" 0
    log_msg "GPU floor для Adreno включён (~30%, adrenoboost=2, idle_timer=160)"
  else
    if [ -f "$gpu_backup" ]; then
      while IFS='=' read -r f orig; do
        [ -w "$f" ] && [ -n "$orig" ] && printf '%s' "$orig" > "$f" 2>/dev/null
      done < "$gpu_backup"
    fi
    log_msg "Параметры GPU возвращены к стоку"
  fi
fi

# 1d. Опциональный обход ограничения 60 Гц от PowerKeeper (без удаления пакета)
backup_setting system thermal_limit_refresh_rate
if [ "$BYPASS_POWERKEEPER_60HZ" = "1" ]; then
  settings put system thermal_limit_refresh_rate 120 >/dev/null 2>&1
  pm disable com.miui.powerkeeper/com.miui.powerkeeper.statemachine.PowerStateMachineService >/dev/null 2>&1
  cmd appops set com.miui.powerkeeper WRITE_SETTINGS ignore >/dev/null 2>&1
  am force-stop com.miui.powerkeeper >/dev/null 2>&1
  log_msg "Обход 60 Гц PowerKeeper включён"
else
  pm enable com.miui.powerkeeper/com.miui.powerkeeper.statemachine.PowerStateMachineService >/dev/null 2>&1
  cmd appops set com.miui.powerkeeper WRITE_SETTINGS allow >/dev/null 2>&1
  if [ "$GAME_MODE" = "1" ]; then
    settings put system thermal_limit_refresh_rate 120 >/dev/null 2>&1
  else
    restore_one_setting system thermal_limit_refresh_rate
  fi
fi

# 2. Режим размытия (Blur) и тонкие настройки эффектов
if [ -z "$BLUR_MODE" ]; then
  [ "$DISABLE_WINDOW_BLURS" = "1" ] && BLUR_MODE="off" || BLUR_MODE="stock"
fi
[ -z "$BLUR_SF_EXPENSIVE" ] && { [ "$BLUR_MODE" = "stock" ] && BLUR_SF_EXPENSIVE=0 || BLUR_SF_EXPENSIVE=1; }
[ -z "$BLUR_NO_APPLAUNCH" ] && { [ "$BLUR_MODE" = "stock" ] && BLUR_NO_APPLAUNCH=0 || BLUR_NO_APPLAUNCH=1; }
[ -z "$BLUR_NO_NOISE_TEX" ] && { [ "$BLUR_MODE" = "stock" ] && BLUR_NO_NOISE_TEX=0 || BLUR_NO_NOISE_TEX=1; }

backup_setting global disable_window_blurs
backup_setting system background_blur_enable
backup_setting secure background_blur_enable
RP_BIN=""
if command -v resetprop >/dev/null 2>&1; then
  RP_BIN="resetprop"
elif [ -x /data/adb/magisk/magisk ]; then
  RP_BIN="/data/adb/magisk/magisk resetprop"
fi
case "$BLUR_MODE" in
  off)
    settings put global disable_window_blurs 1 >/dev/null 2>&1
    settings put system background_blur_enable 0 >/dev/null 2>&1
    settings put secure background_blur_enable 0 >/dev/null 2>&1
    if [ -n "$RP_BIN" ]; then
      $RP_BIN -n persist.sys.sf.disable_blurs true 2>/dev/null || true
      $RP_BIN -n persist.sys.background_blur_supported false 2>/dev/null || true
    fi
    log_msg "Размытие полностью отключено (BLUR_MODE=off)"
    ;;
  lite)
    settings put global disable_window_blurs 0 >/dev/null 2>&1
    if [ -n "$RP_BIN" ]; then
      $RP_BIN -n persist.sys.sf.disable_blurs false 2>/dev/null || true
    fi
    log_msg "Размытие оптимизировано (BLUR_MODE=lite, без принудительных Улучшенных текстур)"
    ;;
  *)
    restore_one_setting global disable_window_blurs
    restore_one_setting system background_blur_enable
    restore_one_setting secure background_blur_enable
    log_msg "Размытие возвращено к стоку (BLUR_MODE=stock)"
    ;;
esac

if [ "$BLUR_NO_NOISE_TEX" = "1" ] && [ "$BLUR_MODE" != "stock" ]; then
  settings put system background_blur_enable 0 >/dev/null 2>&1
  settings put secure background_blur_enable 0 >/dev/null 2>&1
fi

case "$HWUI_RENDERER" in
  skiagl)
    [ -n "$RP_BIN" ] && $RP_BIN debug.hwui.renderer skiagl >/dev/null 2>&1 || true
    log_msg "Графический движок HWUI: SkiaGL (OpenGL)"
    ;;
  skiavk)
    [ -n "$RP_BIN" ] && $RP_BIN debug.hwui.renderer skiavk >/dev/null 2>&1 || true
    gl_cnt=0
    if [ -f "$STATE_DIR/hwui_skiagl_pkgs.txt" ]; then
      gl_cnt=$(grep -cve '^[[:space:]]*$\|^[[:space:]]*#' "$STATE_DIR/hwui_skiagl_pkgs.txt" 2>/dev/null || echo 0)
    fi
    log_msg "Графический движок HWUI: SkiaVK (исключений на OpenGL/SkiaGL: $gl_cnt)"
    ;;
esac

if [ -n "$RP_BIN" ]; then
  if [ "$BLUR_SF_EXPENSIVE" = "1" ]; then
    $RP_BIN -n ro.sf.blurs_are_expensive 1 2>/dev/null || true
  else
    $RP_BIN -n ro.sf.blurs_are_expensive 0 2>/dev/null || true
  fi
  if [ "$BLUR_NO_APPLAUNCH" = "1" ]; then
    $RP_BIN -n ro.launcher.blur.appLaunch 0 2>/dev/null || true
  else
    $RP_BIN --delete ro.launcher.blur.appLaunch 2>/dev/null || true
  fi
  if [ "$BLUR_NO_NOISE_TEX" = "1" ]; then
    $RP_BIN -n persist.sys.add_blurnoise_supported false 2>/dev/null || true
    $RP_BIN -n persist.sys.advanced_visual_release 0 2>/dev/null || true
    $RP_BIN -n persist.sys.background_blur_supported false 2>/dev/null || true
  else
    $RP_BIN -n persist.sys.add_blurnoise_supported true 2>/dev/null || true
    $RP_BIN --delete persist.sys.advanced_visual_release 2>/dev/null || true
    [ "$BLUR_MODE" != "off" ] && { $RP_BIN --delete persist.sys.background_blur_supported 2>/dev/null || true; }
  fi
  if [ "$SMOOTH_SCROLL_RENDER" = "1" ]; then
    $RP_BIN -n persist.sys.scrollingcache 0 2>/dev/null || true
    $RP_BIN -n persist.sys.perf.topAppRenderThreadBoost.enable true 2>/dev/null || true
    $RP_BIN -n persist.sys.turbosched.enable true 2>/dev/null || true
    $RP_BIN -n persist.sys.miui.animator_sched.bigcores true 2>/dev/null || true
    $RP_BIN -n persist.sys.foreground_app_cold_start_boost true 2>/dev/null || true
    $RP_BIN -n persist.sys.enable_low_latency_touch 1 2>/dev/null || true
  else
    $RP_BIN --delete persist.sys.scrollingcache 2>/dev/null || true
    $RP_BIN --delete persist.sys.perf.topAppRenderThreadBoost.enable 2>/dev/null || true
    $RP_BIN --delete persist.sys.turbosched.enable 2>/dev/null || true
    $RP_BIN --delete persist.sys.miui.animator_sched.bigcores 2>/dev/null || true
    $RP_BIN --delete persist.sys.foreground_app_cold_start_boost 2>/dev/null || true
    $RP_BIN --delete persist.sys.enable_low_latency_touch 2>/dev/null || true
  fi
  if [ "$OPTIMIZE_POCO_LAUNCHER" = "1" ]; then
    $RP_BIN -n persist.sys.miui_animator_sched.sched_threads 4 2>/dev/null || true
  else
    $RP_BIN --delete persist.sys.miui_animator_sched.sched_threads 2>/dev/null || true
  fi
fi

# 3. Уровень эффектов оболочки HyperOS
backup_setting system deviceLevelList
case "$UI_RENDER_LEVEL" in
  light)
    settings put system deviceLevelList "v:1,c:1,g:1" 2>/dev/null
    log_msg "Уровень эффектов: лёгкий (v:1,c:1,g:1)"
    ;;
  balanced)
    settings put system deviceLevelList "v:1,c:2,g:2" 2>/dev/null
    log_msg "Уровень эффектов: плавный баланс (v:1,c:2,g:2)"
    ;;
  flagship)
    settings put system deviceLevelList "v:1,c:3,g:3" 2>/dev/null
    log_msg "Уровень эффектов: флагманский (v:1,c:3,g:3)"
    ;;
  *)
    restore_one_setting system deviceLevelList
    log_msg "Уровень эффектов сброшен к стоку"
    ;;
esac

# 4. Стиль анимаций рабочего стола HyperOS (0=Плавно, 1=Баланс, 2=Быстро)
launcher_changed=0
if [ "$HOME_ANIM_RATE" != "keep" ] && [ -n "$HOME_ANIM_RATE" ]; then
  backup_setting system miui_home_animation_rate
  prev_home_rate=$(settings get system miui_home_animation_rate 2>/dev/null)
  settings put system miui_home_animation_rate "$HOME_ANIM_RATE" 2>/dev/null
  [ "$prev_home_rate" != "$HOME_ANIM_RATE" ] && launcher_changed=1
  log_msg "Стиль анимаций рабочего стола: miui_home_animation_rate=$HOME_ANIM_RATE"
fi

# 4b. Оптимизация POCO Launcher (Doze whitelist, фон, приоритет процесса)
if [ "$OPTIMIZE_POCO_LAUNCHER" = "1" ]; then
  for lpkg in com.mi.android.globallauncher com.miui.home com.miui.miwallpaper; do
    if pm list packages 2>/dev/null | grep -qx "package:$lpkg"; then
      dumpsys deviceidle whitelist +"$lpkg" >/dev/null 2>&1
      cmd appops set "$lpkg" RUN_IN_BACKGROUND allow >/dev/null 2>&1
      cmd appops set "$lpkg" RUN_ANY_IN_BACKGROUND allow >/dev/null 2>&1
      am set-standby-bucket "$lpkg" active >/dev/null 2>&1
    fi
  done
  for lpid in $(pidof com.mi.android.globallauncher 2>/dev/null) $(pidof com.miui.home 2>/dev/null); do
    renice -n -5 -p "$lpid" >/dev/null 2>&1
  done
  log_msg "Оптимизация POCO Launcher включена (whitelist + приоритет в ОЗУ)"
else
  for lpkg in com.mi.android.globallauncher com.miui.home com.miui.miwallpaper; do
    dumpsys deviceidle whitelist -"$lpkg" >/dev/null 2>&1
    cmd appops set "$lpkg" RUN_IN_BACKGROUND default >/dev/null 2>&1
    cmd appops set "$lpkg" RUN_ANY_IN_BACKGROUND default >/dev/null 2>&1
  done
  log_msg "Оптимизация POCO Launcher возвращена к стоку"
fi

# 4c. Стиль меню «Недавние» (task_stack_view_layout_style: 0 или 1)
if [ "$RECENTS_STYLE" = "0" ] || [ "$RECENTS_STYLE" = "1" ]; then
  backup_setting global task_stack_view_layout_style
  prev_recents=$(settings get global task_stack_view_layout_style 2>/dev/null)
  settings put global task_stack_view_layout_style "$RECENTS_STYLE" 2>/dev/null
  [ "$prev_recents" != "$RECENTS_STYLE" ] && launcher_changed=1
  log_msg "Стиль меню «Недавние»: task_stack_view_layout_style=$RECENTS_STYLE"
fi

if [ "$launcher_changed" = "1" ]; then
  pidof com.mi.android.globallauncher >/dev/null 2>&1 && am force-stop com.mi.android.globallauncher >/dev/null 2>&1
  pidof com.miui.home >/dev/null 2>&1 && am force-stop com.miui.home >/dev/null 2>&1
fi

# 5. Стабильные 120 Гц (синхронизация system + secure для HyperOS 3/4)
backup_setting system is_smart_fps
backup_setting system peak_refresh_rate
backup_setting system user_refresh_rate
backup_setting system miui_refresh_rate
backup_setting system min_refresh_rate
backup_setting secure miui_refresh_rate
backup_setting secure user_refresh_rate
if [ "$ENABLE_120HZ_TWEAK" = "1" ] || [ "$BYPASS_POWERKEEPER_60HZ" = "1" ] || [ "$GAME_MODE" = "1" ]; then
  settings put system is_smart_fps 0 >/dev/null 2>&1
  settings put system peak_refresh_rate 120 >/dev/null 2>&1
  settings put system user_refresh_rate 120 >/dev/null 2>&1
  settings put system miui_refresh_rate 120 >/dev/null 2>&1
  settings put secure miui_refresh_rate 120 >/dev/null 2>&1
  settings put secure user_refresh_rate 120 >/dev/null 2>&1
  log_msg "Включены стабильные 120 Гц (system + secure, is_smart_fps=0)"
  if [ "$FORCE_MIN_120HZ" = "1" ]; then
    settings put system min_refresh_rate 120 >/dev/null 2>&1
    log_msg "Установлена минимальная частота 120 Гц"
  else
    settings put system min_refresh_rate 0 >/dev/null 2>&1
  fi
else
  restore_one_setting system is_smart_fps
  restore_one_setting system peak_refresh_rate
  restore_one_setting system user_refresh_rate
  restore_one_setting system miui_refresh_rate
  restore_one_setting system min_refresh_rate
  restore_one_setting secure miui_refresh_rate
  restore_one_setting secure user_refresh_rate
  log_msg "Настройки частоты экрана возвращены к стоку"
fi

# 6. Масштаб системных анимаций
if [ "$ANIMATION_SCALE" != "keep" ] && [ -n "$ANIMATION_SCALE" ]; then
  backup_setting global window_animation_scale
  backup_setting global transition_animation_scale
  backup_setting global animator_duration_scale
  settings put global window_animation_scale "$ANIMATION_SCALE" 2>/dev/null
  settings put global transition_animation_scale "$ANIMATION_SCALE" 2>/dev/null
  settings put global animator_duration_scale "$ANIMATION_SCALE" 2>/dev/null
  log_msg "Масштаб анимаций установлен на ${ANIMATION_SCALE}x"
fi

# 7. Лимит фантомных процессов
if [ "$PHANTOM_PROCESS_LIMIT" != "keep" ] && [ -n "$PHANTOM_PROCESS_LIMIT" ]; then
  device_config put activity_manager max_phantom_processes "$PHANTOM_PROCESS_LIMIT" >/dev/null 2>&1
  log_msg "Лимит фантомных процессов: $PHANTOM_PROCESS_LIMIT"
fi

# 8. Тюнинг ZRAM/VM/MGLRU и очереди UFS 2.2
if [ "$TUNE_VM_AND_IO" = "1" ] || [ "$GAME_MODE" = "1" ]; then
  mem_mb=$(awk '/MemTotal/ {print int($2/1024)}' /proc/meminfo 2>/dev/null || echo 8000)
  if [ "$GAME_MODE" = "1" ]; then
    swapp_val=15
  elif [ "$mem_mb" -ge 10000 ] 2>/dev/null; then
    swapp_val=15
  else
    swapp_val=30
  fi
  write_val /proc/sys/vm/swappiness "$swapp_val"
  write_val /proc/sys/vm/page-cluster 0
  write_val /proc/sys/vm/vfs_cache_pressure 30
  write_val /proc/sys/vm/watermark_boost_factor 0
  write_val /proc/sys/vm/watermark_scale_factor 15
  write_val /proc/sys/vm/compaction_proactiveness 0
  write_val /proc/sys/vm/dirty_background_ratio 5
  write_val /proc/sys/vm/dirty_ratio 15
  write_val /sys/kernel/mm/lru_gen/enabled y

  for q in /sys/block/sd*/queue; do
    [ -d "$q" ] || continue
    rot=$(cat "$q/rotational" 2>/dev/null)
    if [ "$rot" = "0" ]; then
      write_val "$q/read_ahead_kb" 256
      write_val "$q/iostats" 0
      write_val "$q/add_random" 0
      write_val "$q/rq_affinity" 2
    fi
  done
  log_msg "Тюнинг VM (swappiness=${swapp_val}, compaction=0), MGLRU и UFS I/O (256KB) применён"
fi

# 9. Безопасная очистка базовой телеметрии и системной рекламы (не трогает com.miui.daemon и com.xiaomi.joyose автоматически)
removed_file="$STATE_DIR/removed_pkgs.txt"

if [ "$DEBLOAT_TELEMETRY" = "1" ]; then
  for pkg in com.miui.analytics com.miui.msa.global com.xiaomi.glgm; do
    if pm list packages 2>/dev/null | grep -qx "package:$pkg"; then
      if pm uninstall -k --user 0 "$pkg" >/dev/null 2>&1; then
        if ! grep -qx "$pkg" "$removed_file" 2>/dev/null; then
          printf '%s\n' "$pkg" >> "$removed_file"
        fi
        log_msg "Отключён пакет телеметрии: $pkg"
      fi
    fi
  done
else
  if [ -f "$removed_file" ]; then
    while IFS= read -r pkg; do
      [ -z "$pkg" ] && continue
      cmd package install-existing "$pkg" >/dev/null 2>&1 && log_msg "Восстановлен пакет: $pkg"
    done < "$removed_file"
    : > "$removed_file"
  fi
fi

# 10. Заморозка кэшированных приложений (cgroup v2 Freezer) и точечный стоп-фон
backup_setting global cached_apps_freezer
if [ "$CACHED_APPS_FREEZER" = "1" ]; then
  settings put global cached_apps_freezer enabled >/dev/null 2>&1
  device_config put activity_manager_native_boot use_freezer true >/dev/null 2>&1
  log_msg "Заморозка кэшированных приложений (Freezer) включена"
else
  restore_one_setting global cached_apps_freezer
  device_config delete activity_manager_native_boot use_freezer >/dev/null 2>&1
fi

bg_restricted_file="$STATE_DIR/bg_restricted_pkgs.txt"
if [ -f "$bg_restricted_file" ]; then
  while IFS= read -r bg_pkg; do
    [ -z "$bg_pkg" ] && continue
    if pm list packages 2>/dev/null | grep -qx "package:$bg_pkg"; then
      cmd appops set "$bg_pkg" RUN_IN_BACKGROUND ignore >/dev/null 2>&1
      cmd appops set "$bg_pkg" RUN_ANY_IN_BACKGROUND ignore >/dev/null 2>&1
      cmd appops set "$bg_pkg" 10008 ignore >/dev/null 2>&1
      cmd appops set "$bg_pkg" BOOT_COMPLETED ignore >/dev/null 2>&1
      cmd appops set "$bg_pkg" WAKE_LOCK ignore >/dev/null 2>&1
      am set-standby-bucket "$bg_pkg" restricted >/dev/null 2>&1
      am force-stop "$bg_pkg" >/dev/null 2>&1
    fi
  done < "$bg_restricted_file"
  log_msg "Применены ограничения фона для выбранных приложений"
fi

# 11. Игровой режим (speed_mode, POWER_PERFORMANCE_MODE_OPEN, thermal sconfig=20, без Fixed-cap, GameManager)
backup_setting system speed_mode
backup_setting system POWER_PERFORMANCE_MODE_OPEN
game_pkgs_file="$STATE_DIR/game_pkgs.txt"
sconfig_node="/sys/class/thermal/thermal_message/sconfig"
# Снимаем Fixed Performance Mode, так как на Qualcomm libperfmgr он может ограничивать пиковые частоты
cmd power set-fixed-performance-mode-enabled false >/dev/null 2>&1
if [ "$GAME_MODE" = "1" ]; then
  settings put system speed_mode 1 2>/dev/null
  settings put system POWER_PERFORMANCE_MODE_OPEN 1 2>/dev/null
  if [ -e "$sconfig_node" ]; then
    chown root:root "$sconfig_node" 2>/dev/null
    chmod 0644 "$sconfig_node" 2>/dev/null
    write_val "$sconfig_node" 20
    chmod 0444 "$sconfig_node" 2>/dev/null
  fi
  for pol in /sys/devices/system/cpu/cpufreq/policy*; do
    [ -r "$pol/cpuinfo_max_freq" ] && [ -w "$pol/scaling_max_freq" ] || continue
    cmax=$(cat "$pol/cpuinfo_max_freq" 2>/dev/null)
    smax=$(cat "$pol/scaling_max_freq" 2>/dev/null)
    if [ -n "$cmax" ] && [ -n "$smax" ] && [ "$smax" -lt "$cmax" ] 2>/dev/null; then
      write_val "$pol/scaling_max_freq" "$cmax"
    fi
  done
  if [ -f "$game_pkgs_file" ]; then
    while IFS= read -r gpkg; do
      [ -z "$gpkg" ] && continue
      if pm list packages 2>/dev/null | grep -qx "package:$gpkg"; then
        cmd game mode performance "$gpkg" >/dev/null 2>&1
        dumpsys deviceidle whitelist +"$gpkg" >/dev/null 2>&1
        cmd appops set "$gpkg" RUN_IN_BACKGROUND allow >/dev/null 2>&1
        am set-standby-bucket "$gpkg" active >/dev/null 2>&1
      fi
    done < "$game_pkgs_file"
  fi
  log_msg "Игровой режим активирован (speed_mode=1, POWER_PERFORMANCE_MODE_OPEN=1, sconfig=20 [lock], GameManager)"
else
  restore_one_setting system speed_mode
  restore_one_setting system POWER_PERFORMANCE_MODE_OPEN
  if [ "$THERMAL_RELAX" = "1" ] && [ "$BATTERY_CPU_ECO" != "1" ]; then
    if [ -e "$sconfig_node" ]; then
      chown root:root "$sconfig_node" 2>/dev/null
      chmod 0644 "$sconfig_node" 2>/dev/null
      write_val "$sconfig_node" 10
      chmod 0444 "$sconfig_node" 2>/dev/null
    fi
    for pol in /sys/devices/system/cpu/cpufreq/policy*; do
      [ -r "$pol/cpuinfo_max_freq" ] && [ -w "$pol/scaling_max_freq" ] || continue
      cmax=$(cat "$pol/cpuinfo_max_freq" 2>/dev/null)
      smax=$(cat "$pol/scaling_max_freq" 2>/dev/null)
      if [ -n "$cmax" ] && [ -n "$smax" ] && [ "$smax" -lt "$cmax" ] 2>/dev/null; then
        write_val "$pol/scaling_max_freq" "$cmax"
      fi
    done
    log_msg "Ослаблен ранний троттлинг HyperOS (sconfig=10, защищён от сброса PowerKeeper)"
  else
    if [ -e "$sconfig_node" ]; then
      chmod 0664 "$sconfig_node" 2>/dev/null
      chown system:system "$sconfig_node" 2>/dev/null
      printf '0' > "$sconfig_node" 2>/dev/null
    fi
  fi
  if [ -f "$game_pkgs_file" ]; then
    while IFS= read -r gpkg; do
      [ -z "$gpkg" ] && continue
      cmd game mode standard "$gpkg" >/dev/null 2>&1
    done < "$game_pkgs_file"
  fi
  log_msg "Игровой режим выключен"
fi

# 12. Экономия батареи: ограничение фоновых ядер (uclamp.max для background / system-background)
uclamp_backup="$STATE_DIR/backup_uclamp.txt"
for f in /dev/cpuctl/background/cpu.uclamp.max /dev/cpuctl/system-background/cpu.uclamp.max; do
  [ -r "$f" ] || continue
  if ! grep -q "^${f}=" "$uclamp_backup" 2>/dev/null; then
    orig=$(cat "$f" 2>/dev/null)
    [ -n "$orig" ] && printf '%s=%s\n' "$f" "$orig" >> "$uclamp_backup"
  fi
done
if [ "$BATTERY_CPU_ECO" = "1" ] && [ "$GAME_MODE" != "1" ]; then
  write_val /dev/cpuctl/background/cpu.uclamp.max 40
  write_val /dev/cpuctl/system-background/cpu.uclamp.max 50
  log_msg "Ограничены фоновые ядра uclamp (bg=40%, sys-bg=50%)"
else
  if [ -f "$uclamp_backup" ]; then
    while IFS='=' read -r f orig; do
      [ -w "$f" ] && [ -n "$orig" ] && printf '%s' "$orig" > "$f" 2>/dev/null
    done < "$uclamp_backup"
  fi
fi

# 13. Экономия батареи: ускоренный вход в Doze и ограничение фоновой геолокации
backup_setting global adaptive_battery_management_enabled
backup_setting global app_standby_enabled
if [ "$BATTERY_DOZE_TUNE" = "1" ]; then
  device_config put device_idle light_after_inactive_to 60000 >/dev/null 2>&1
  device_config put device_idle inactive_to 300000 >/dev/null 2>&1
  device_config put device_idle sensing_to 0 >/dev/null 2>&1
  device_config put device_idle locating_to 0 >/dev/null 2>&1
  device_config put location background_throttle_interval_ms 1800000 >/dev/null 2>&1
  settings put global adaptive_battery_management_enabled 1 >/dev/null 2>&1
  settings put global app_standby_enabled 1 >/dev/null 2>&1
  log_msg "Глубокий Doze и троттлинг фоновой геолокации включены"
else
  device_config delete device_idle light_after_inactive_to >/dev/null 2>&1
  device_config delete device_idle inactive_to >/dev/null 2>&1
  device_config delete device_idle sensing_to >/dev/null 2>&1
  device_config delete device_idle locating_to >/dev/null 2>&1
  device_config delete location background_throttle_interval_ms >/dev/null 2>&1
  restore_one_setting global adaptive_battery_management_enabled
  restore_one_setting global app_standby_enabled
fi

# 14. Экономия батареи: отключение фонового сканирования Wi-Fi / BLE и автопробуждения Wi-Fi
backup_setting global wifi_scan_always_enabled
backup_setting global ble_scan_always_enabled
backup_setting global wifi_wakeup_enabled
backup_setting global network_recommendations_enabled
if [ "$BATTERY_RADIO_SCAN" = "1" ]; then
  settings put global wifi_scan_always_enabled 0 >/dev/null 2>&1
  settings put global ble_scan_always_enabled 0 >/dev/null 2>&1
  settings put global wifi_wakeup_enabled 0 >/dev/null 2>&1
  settings put global network_recommendations_enabled 0 >/dev/null 2>&1
  log_msg "Фоновое сканирование Wi-Fi / BLE отключено"
else
  restore_one_setting global wifi_scan_always_enabled
  restore_one_setting global ble_scan_always_enabled
  restore_one_setting global wifi_wakeup_enabled
  restore_one_setting global network_recommendations_enabled
fi

# 15. Экономия батареи: снижение системного расхода (логи и опросы ядра)
sysctl_backup="$STATE_DIR/backup_sysctl.txt"
for f in /proc/sys/kernel/sched_schedstats /proc/sys/vm/stat_interval; do
  [ -r "$f" ] || continue
  if ! grep -q "^${f}=" "$sysctl_backup" 2>/dev/null; then
    orig=$(cat "$f" 2>/dev/null)
    [ -n "$orig" ] && printf '%s=%s\n' "$f" "$orig" >> "$sysctl_backup"
  fi
done
backup_setting global wifi_verbose_logging_enabled
backup_setting global activity_starts_logging_enabled
backup_setting global send_action_app_error
backup_setting secure send_security_reports
if [ "$BATTERY_SYS_SAVERS" = "1" ]; then
  write_val /proc/sys/kernel/sched_schedstats 0
  write_val /proc/sys/vm/stat_interval 15
  settings put global wifi_verbose_logging_enabled 0 >/dev/null 2>&1
  settings put global activity_starts_logging_enabled 0 >/dev/null 2>&1
  settings put global send_action_app_error 0 >/dev/null 2>&1
  settings put secure send_security_reports 0 >/dev/null 2>&1
  log_msg "Системные логи и частые опросы ядра отключены"
else
  if [ -f "$sysctl_backup" ]; then
    while IFS='=' read -r f orig; do
      [ -w "$f" ] && [ -n "$orig" ] && printf '%s' "$orig" > "$f" 2>/dev/null
    done < "$sysctl_backup"
  fi
  restore_one_setting global wifi_verbose_logging_enabled
  restore_one_setting global activity_starts_logging_enabled
  restore_one_setting global send_action_app_error
  restore_one_setting secure send_security_reports
fi
