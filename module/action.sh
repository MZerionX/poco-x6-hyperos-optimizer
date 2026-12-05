#!/system/bin/sh
MODDIR=${0%/*}
STATE_DIR="/data/adb/poco_x6_smooth_state"

echo "=========================================="
echo " Poco X6 HyperOS 3: Быстрая оптимизация   "
echo "=========================================="

echo "- Применение настроек из config.conf..."
sh "$MODDIR/apply_now.sh"

echo "- Очистка кэша POCO Launcher..."
rm -rf /data/user/0/com.mi.android.globallauncher/cache/* 2>/dev/null
rm -rf /data/user/0/com.mi.android.globallauncher/code_cache/* 2>/dev/null

echo "- AOT-компиляция SystemUI и POCO Launcher..."
for pkg in com.android.systemui com.mi.android.globallauncher; do
  if pm list packages 2>/dev/null | grep -qx "package:$pkg"; then
    cmd package compile -m speed -f "$pkg"
  fi
done

echo "- Оптимизация памяти UFS (fstrim)..."
fstrim -v /data 2>/dev/null
fstrim -v /cache 2>/dev/null
mkdir -p "$STATE_DIR"
date +%s > "$STATE_DIR/last_trim" 2>/dev/null

echo "- Готово! Интерфейс обновлён."
