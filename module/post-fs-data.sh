#!/system/bin/sh
MODDIR=${0%/*}

# Значения по умолчанию
SMOOTH_SCROLL_RENDER=1
HWUI_RENDERER=skiagl
OPTIMIZE_POCO_LAUNCHER=1
DISABLE_APP_PRELOAD=1
GAME_MODE=0

[ -f "$MODDIR/config.conf" ] && . "$MODDIR/config.conf"

RP=""
if command -v resetprop >/dev/null 2>&1; then
  RP="resetprop"
elif [ -x /data/adb/magisk/magisk ]; then
  RP="/data/adb/magisk/magisk resetprop"
fi

[ -z "$RP" ] && exit 0

if [ "$SMOOTH_SCROLL_RENDER" = "1" ]; then
  # Плавный скроллинг, ADPF и отсутствие пропусков кадров в SurfaceFlinger
  $RP debug.sf.latch_unsignaled 1 2>/dev/null
  $RP debug.sf.disable_backpressure 1 2>/dev/null
  $RP debug.sf.enable_gl_backpressure 0 2>/dev/null
  $RP debug.sf.enable_adpf_cpu_hint true 2>/dev/null
  $RP debug.sf.frame_rate_multiple_threshold 120 2>/dev/null
  $RP debug.sf.hw 1 2>/dev/null
  $RP debug.egl.hw 1 2>/dev/null
  $RP debug.renderengine.backend threaded 2>/dev/null
  $RP debug.hwui.use_hint_manager true 2>/dev/null
  $RP persist.sys.ui.hw 1 2>/dev/null
  $RP persist.sys.scrollingcache 3 2>/dev/null

  # Отзывчивый тач 240 Гц и плавная инерция прокрутки на 120 Гц
  $RP windowsmgr.max_events_per_sec 240 2>/dev/null
  $RP ro.min_pointer_dur 8 2>/dev/null
  $RP ro.min.fling_velocity 8000 2>/dev/null
  $RP ro.max.fling_velocity 14000 2>/dev/null
  $RP persist.sys.enable_low_latency_touch 1 2>/dev/null
fi

case "$HWUI_RENDERER" in
  skiagl)
    $RP debug.hwui.renderer skiagl 2>/dev/null
    ;;
  skiavk)
    $RP debug.hwui.renderer skiavk 2>/dev/null
    ;;
esac

if [ "$OPTIMIZE_POCO_LAUNCHER" = "1" ]; then
  $RP persist.sys.miui_animator_sched.sched_threads 3 2>/dev/null
fi

if [ "$DISABLE_APP_PRELOAD" = "1" ]; then
  # Отключение фоновой предзагрузки HyperOS (Preload / Precache / Prestart)
  $RP persist.sys.preload.enable false 2>/dev/null
  $RP persist.sys.precache.enable false 2>/dev/null
  $RP persist.sys.prestart.proc false 2>/dev/null
  $RP persist.sys.prestart.feedback.enable false 2>/dev/null
  $RP persist.sys.performance.appLaunchPreload.enable false 2>/dev/null
  $RP persist.sys.spc.proc_restart_enable false 2>/dev/null
  $RP persist.sys.app_dexfile_preload.enable false 2>/dev/null
fi

if [ "$GAME_MODE" = "1" ]; then
  # Игровой профиль: ADPF, TurboSched, RenderThread boost, низкая задержка тача и Qualcomm Game Tuning
  $RP debug.sf.latch_unsignaled 1 2>/dev/null
  $RP debug.sf.disable_backpressure 1 2>/dev/null
  $RP debug.sf.enable_adpf_cpu_hint true 2>/dev/null
  $RP debug.hwui.use_hint_manager true 2>/dev/null
  $RP persist.sys.enable_low_latency_touch 1 2>/dev/null
  $RP persist.sys.perf.topAppRenderThreadBoost.enable true 2>/dev/null
  $RP persist.sys.turbosched.enable true 2>/dev/null
  $RP persist.vendor.qti.games.gt.prof 1 2>/dev/null
fi
