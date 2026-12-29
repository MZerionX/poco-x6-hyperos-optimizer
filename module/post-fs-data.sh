#!/system/bin/sh
MODDIR=${0%/*}

# Значения по умолчанию
SMOOTH_SCROLL_RENDER=1
HWUI_RENDERER=skiagl
OPTIMIZE_POCO_LAUNCHER=1
DISABLE_APP_PRELOAD=1
BLUR_MODE=""
BLUR_SF_EXPENSIVE=""
BLUR_NO_APPLAUNCH=""
BLUR_NO_NOISE_TEX=""
DISABLE_WINDOW_BLURS=0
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
  # Плавный скроллинг, ADPF и правильный frame-pacing в SurfaceFlinger (без рассинхрона игр)
  $RP debug.sf.latch_unsignaled 1 2>/dev/null
  $RP debug.sf.auto_latch_unsignaled 1 2>/dev/null
  $RP debug.sf.enable_adpf_cpu_hint true 2>/dev/null
  $RP debug.sf.frame_rate_multiple_threshold 120 2>/dev/null
  $RP debug.sf.hw 1 2>/dev/null
  $RP debug.egl.hw 1 2>/dev/null
  $RP debug.renderengine.backend threaded 2>/dev/null
  $RP debug.hwui.use_hint_manager true 2>/dev/null
  $RP persist.sys.ui.hw 1 2>/dev/null
  $RP persist.sys.scrollingcache 0 2>/dev/null
  $RP persist.sys.perf.topAppRenderThreadBoost.enable true 2>/dev/null
  $RP persist.sys.turbosched.enable true 2>/dev/null
  $RP persist.sys.miui.animator_sched.bigcores true 2>/dev/null
  $RP persist.sys.foreground_app_cold_start_boost true 2>/dev/null
  $RP ro.vendor.qti.sys.fw.bg_apps_limit 60 2>/dev/null

  # Отклик тача 240 Гц и лёгкий длинный свайп без торможения низких скоростей
  $RP windowsmgr.max_events_per_sec 240 2>/dev/null
  $RP ro.min_pointer_dur 1 2>/dev/null
  $RP ro.max.fling_velocity 24000 2>/dev/null
  $RP persist.sys.enable_low_latency_touch 1 2>/dev/null
  $RP persist.vendor.qti.inputopts.enable true 2>/dev/null
  $RP persist.vendor.qti.inputopts.movetouchslop 0.6 2>/dev/null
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
  $RP persist.sys.miui_animator_sched.sched_threads 4 2>/dev/null
fi

if [ -z "$BLUR_MODE" ]; then
  [ "$DISABLE_WINDOW_BLURS" = "1" ] && BLUR_MODE="off" || BLUR_MODE="stock"
fi
[ -z "$BLUR_SF_EXPENSIVE" ] && { [ "$BLUR_MODE" = "stock" ] && BLUR_SF_EXPENSIVE=0 || BLUR_SF_EXPENSIVE=1; }
[ -z "$BLUR_NO_APPLAUNCH" ] && { [ "$BLUR_MODE" = "stock" ] && BLUR_NO_APPLAUNCH=0 || BLUR_NO_APPLAUNCH=1; }
[ -z "$BLUR_NO_NOISE_TEX" ] && { [ "$BLUR_MODE" = "stock" ] && BLUR_NO_NOISE_TEX=0 || BLUR_NO_NOISE_TEX=1; }

case "$BLUR_MODE" in
  lite)
    $RP -n persist.sys.sf.disable_blurs false 2>/dev/null || true
    $RP -n persist.sys.background_blur_supported true 2>/dev/null || true
    ;;
  off)
    $RP -n ro.surface_flinger.supports_background_blur 0 2>/dev/null || $RP ro.surface_flinger.supports_background_blur 0 2>/dev/null
    $RP -n ro.miui.has_real_blur 0 2>/dev/null || $RP ro.miui.has_real_blur 0 2>/dev/null
    $RP -n persist.sys.sf.disable_blurs true 2>/dev/null || true
    $RP -n persist.sys.background_blur_supported false 2>/dev/null || true
    ;;
esac

if [ "$BLUR_SF_EXPENSIVE" = "1" ]; then
  $RP -n ro.sf.blurs_are_expensive 1 2>/dev/null || $RP ro.sf.blurs_are_expensive 1 2>/dev/null
fi
if [ "$BLUR_NO_APPLAUNCH" = "1" ]; then
  $RP -n ro.launcher.blur.appLaunch 0 2>/dev/null || $RP ro.launcher.blur.appLaunch 0 2>/dev/null
fi
if [ "$BLUR_NO_NOISE_TEX" = "1" ]; then
  $RP -n persist.sys.add_blurnoise_supported false 2>/dev/null || true
  $RP -n persist.sys.advanced_visual_release 0 2>/dev/null || true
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
  $RP debug.sf.auto_latch_unsignaled 1 2>/dev/null
  $RP debug.sf.enable_adpf_cpu_hint true 2>/dev/null
  $RP debug.hwui.use_hint_manager true 2>/dev/null
  $RP persist.sys.enable_low_latency_touch 1 2>/dev/null
  $RP persist.sys.perf.topAppRenderThreadBoost.enable true 2>/dev/null
  $RP persist.sys.turbosched.enable true 2>/dev/null
  $RP persist.vendor.qti.games.gt.prof 1 2>/dev/null
fi
