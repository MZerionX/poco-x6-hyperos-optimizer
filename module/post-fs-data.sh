#!/system/bin/sh
MODDIR=${0%/*}

# Значения по умолчанию
SMOOTH_SCROLL_RENDER=1
HWUI_RENDERER=skiagl

[ -f "$MODDIR/config.conf" ] && . "$MODDIR/config.conf"

RP=""
if command -v resetprop >/dev/null 2>&1; then
  RP="resetprop"
elif [ -x /data/adb/magisk/magisk ]; then
  RP="/data/adb/magisk/magisk resetprop"
fi

[ -z "$RP" ] && exit 0

if [ "$SMOOTH_SCROLL_RENDER" = "1" ]; then
  # Плавный скроллинг и отсутствие пропусков кадров в SurfaceFlinger
  $RP debug.sf.latch_unsignaled 1 2>/dev/null
  $RP debug.sf.hw 1 2>/dev/null
  $RP debug.egl.hw 1 2>/dev/null
  $RP persist.sys.ui.hw 1 2>/dev/null
  $RP persist.sys.scrollingcache 3 2>/dev/null

  # Отзывчивый тач и плавная инерция прокрутки на 120 Гц
  $RP windowsmgr.max_events_per_sec 150 2>/dev/null
  $RP ro.min_pointer_dur 8 2>/dev/null
  $RP ro.min.fling_velocity 8000 2>/dev/null
  $RP ro.max.fling_velocity 12000 2>/dev/null
  $RP persist.sys.enable_low_latency_touch 1 2>/dev/null
fi

if [ "$HWUI_RENDERER" = "skiagl" ]; then
  $RP debug.hwui.renderer skiagl 2>/dev/null
fi
