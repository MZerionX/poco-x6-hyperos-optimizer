package com.pocox6.hyperos.optimizer.xposed;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.os.Handler;
import android.os.Message;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewParent;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Collections;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XSharedPreferences;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public class HyperXposedEntry implements IXposedHookLoadPackage {

    private static final String MODULE_PKG = "com.pocox6.hyperos.optimizer";
    private static final String PREF_NAME = "xposed_prefs";
    private static final String TAG = "[PocoX6Optimizer-Xposed] ";

    private static XSharedPreferences prefs;
    private static volatile long lastReloadAt = 0L;

    private static volatile boolean folmeZeroDelay = true;
    private static volatile float folmeSpeed = 2.0f;
    private static volatile boolean folmeInstant = false;
    private static volatile float folderSpeed = 2.0f;
    private static volatile boolean folderInstant = false;
    private static volatile boolean splitFolderSpeed = false;
    private static volatile boolean recentsFastSwipe = true;
    private static volatile int recentsHoldMs = 40;

    private static volatile String lastPrefSignature = "";
    private static volatile long lastFolderTransitionAt = 0L;
    private static volatile long recentsGestureDownAt = 0L;
    private static volatile long lastMotionDownTime = -1L;
    private static volatile String activeTouchMethod = "";
    private static volatile float gestureDownX = 0f;
    private static volatile float gestureDownY = 0f;
    private static volatile float gestureSampleX = 0f;
    private static volatile float gestureSampleY = 0f;
    private static volatile long gestureSampleAt = 0L;
    private static volatile float gestureLastY = 0f;
    private static volatile long gesturePauseStartAt = 0L;
    private static volatile boolean gestureActive = false;
    private static volatile int recentsEventTraceCount = 0;
    private static volatile int recentsGestureIdx = 0;
    private static volatile int predFalseMask = 0;
    private static volatile int predTrueMask = 0;
    private static volatile int springForceHits = 0;
    private static volatile int valAnimHits = 0;
    private static volatile int folderHits = 0;
    private static volatile int folmeScaleHits = 0;

    private static Class<?> cachedFolmeCls = null;
    private static Class<?> cachedEaseMgrCls = null;
    private static Class<?> cachedAnimCfgCls = null;
    private static Constructor<?> cachedAnimCfgCopyCtor = null;
    private static Constructor<?> cachedAnimCfgEmptyCtor = null;
    private static Method cachedAnimCfgCopyMethod = null;
    private static final AtomicBoolean hookedRuntimeStateCls = new AtomicBoolean(false);

    private static final ThreadLocal<Integer> tlFolderDepth = new ThreadLocal<Integer>() {
        @Override
        protected Integer initialValue() {
            return 0;
        }
    };
    private static final ThreadLocal<Boolean> tlInSpringHook = new ThreadLocal<Boolean>();
    private static final ThreadLocal<Boolean> tlInAnimHook = new ThreadLocal<Boolean>();

    private static final class SpringBackup {
        float stiffness;
        float damping;
        SpringBackup(float s, float d) {
            this.stiffness = s;
            this.damping = d;
        }
    }

    // SpringForce and ValueAnimator inherit Object.equals/hashCode (identity-based)
    private static final Map<Object, SpringBackup> origSpringMap =
            Collections.synchronizedMap(new WeakHashMap<Object, SpringBackup>());
    private static final Map<ValueAnimator, Long> origAnimDurMap =
            Collections.synchronizedMap(new WeakHashMap<ValueAnimator, Long>());

    private static float parseSpeed(String s) {
        if ("instant".equals(s)) return 4.0f;
        if ("stock".equals(s)) return 1.0f;
        try {
            return Math.max(0.25f, Math.min(8.0f, Float.parseFloat(s)));
        } catch (Throwable ignored) {
            return 2.0f;
        }
    }

    private static boolean isScaleActive(float spd, boolean inst) {
        return inst || Math.abs(spd - 1.0f) >= 0.02f;
    }

    private static void applyFolmeTimeRatioIfPresent() {
        if (cachedFolmeCls == null) return;
        try {
            float ratio = splitFolderSpeed ? 1.0f : (folmeInstant ? 4.0f : (isScaleActive(folmeSpeed, false) ? folmeSpeed : 1.0f));
            XposedHelpers.callStaticMethod(cachedFolmeCls, "setTimeRatio", ratio);
        } catch (Throwable ignored) {}
    }

    private static void refreshPrefsIfNeeded() {
        long now = SystemClock.uptimeMillis();
        if (now - lastReloadAt < 1500L && prefs != null) {
            return;
        }
        lastReloadAt = now;
        try {
            if (prefs == null) {
                prefs = new XSharedPreferences(MODULE_PKG, PREF_NAME);
            } else {
                prefs.reload();
            }
            folmeZeroDelay = prefs.getBoolean("folme_zero_delay", true);
            String speedStr = prefs.getString("folme_speed", "2.0");
            folmeInstant = "instant".equals(speedStr);
            folmeSpeed = parseSpeed(speedStr);

            String folderStr = prefs.getString("folder_speed", "same");
            if ("same".equals(folderStr) || folderStr == null || folderStr.isEmpty()) {
                folderInstant = folmeInstant;
                folderSpeed = folmeSpeed;
                splitFolderSpeed = false;
            } else {
                folderInstant = "instant".equals(folderStr);
                folderSpeed = parseSpeed(folderStr);
                splitFolderSpeed = (folderInstant != folmeInstant) || (Math.abs(folderSpeed - folmeSpeed) >= 0.05f);
            }

            recentsFastSwipe = prefs.getBoolean("recents_fast_swipe", true);
            recentsHoldMs = Math.max(15, Math.min(350, prefs.getInt("recents_hold_ms", 40)));

            String sig = folmeZeroDelay + "|" + speedStr + "|" + folderStr + "|" + splitFolderSpeed + "|" + recentsFastSwipe + "|" + recentsHoldMs;
            if (!sig.equals(lastPrefSignature)) {
                if (!lastPrefSignature.isEmpty()) {
                    XposedBridge.log(TAG + "Prefs updated: folme=" + speedStr + ", folder=" + folderStr
                            + ", split=" + splitFolderSpeed + ", holdMs=" + recentsHoldMs);
                }
                lastPrefSignature = sig;
            }
            applyFolmeTimeRatioIfPresent();
        } catch (Throwable ignored) {}
    }

    private static boolean isLauncherPkg(String pkg) {
        return "com.mi.android.globallauncher".equals(pkg)
                || "com.miui.home".equals(pkg);
    }

    private static boolean hasFolderToken(String s) {
        return s != null && s.toLowerCase(Locale.ROOT).contains("folder");
    }

    private static boolean isFolderViewOrObject(Object obj) {
        if (obj == null) return false;
        try {
            if (obj instanceof Object[]) {
                for (Object el : (Object[]) obj) {
                    if (isFolderViewOrObject(el)) return true;
                }
                return false;
            }
            if (hasFolderToken(obj.getClass().getName())) return true;
            if (obj instanceof View) {
                ViewParent p = ((View) obj).getParent();
                for (int depth = 0; p != null && depth < 5; depth++) {
                    if (hasFolderToken(p.getClass().getName())) return true;
                    p = p.getParent();
                }
            }
            try {
                Method m = obj.getClass().getMethod("getTargetObject");
                Object inner = m.invoke(obj);
                if (inner != null && inner != obj && isFolderViewOrObject(inner)) {
                    return true;
                }
            } catch (Throwable ignored) {}
        } catch (Throwable ignored) {}
        return false;
    }

    private static boolean isInFolderTransitionWindow() {
        long last = lastFolderTransitionAt;
        return last > 0L && (SystemClock.uptimeMillis() - last) <= 140L;
    }

    private static boolean isFolderFast(Object targetObj, boolean allowWindow) {
        if (!splitFolderSpeed) return false;
        Integer d = tlFolderDepth.get();
        if (d != null && d > 0) return true;
        if (targetObj != null && isFolderViewOrObject(targetObj)) {
            lastFolderTransitionAt = SystemClock.uptimeMillis();
            return true;
        }
        return allowWindow && isInFolderTransitionWindow();
    }

    private static void pushFolderContext(boolean isFold, XC_MethodHook.MethodHookParam param) {
        if (!isFold) return;
        lastFolderTransitionAt = SystemClock.uptimeMillis();
        Integer d = tlFolderDepth.get();
        tlFolderDepth.set((d == null ? 0 : d) + 1);
        param.setObjectExtra("foldPushed", Boolean.TRUE);
    }

    private static void popFolderContext(XC_MethodHook.MethodHookParam param) {
        if (!Boolean.TRUE.equals(param.getObjectExtra("foldPushed"))) return;
        Integer d = tlFolderDepth.get();
        if (d != null && d > 0) tlFolderDepth.set(d - 1);
    }

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lpparam) {
        if (lpparam == null || !isLauncherPkg(lpparam.packageName)) {
            return;
        }
        refreshPrefsIfNeeded();
        String prefInfo = "prefs=null";
        try {
            if (prefs != null) {
                prefInfo = "exists=" + prefs.getFile().exists() + " canRead=" + prefs.getFile().canRead();
            }
        } catch (Throwable ignored) {}

        XposedBridge.log(TAG + "Loaded into " + lpparam.packageName
                + " (" + prefInfo
                + ", folmeZeroDelay=" + folmeZeroDelay
                + ", folmeSpeed=" + (folmeInstant ? "instant" : folmeSpeed)
                + ", folderSpeed=" + (folderInstant ? "instant" : folderSpeed)
                + ", split=" + splitFolderSpeed
                + ", recentsFast=" + recentsFastSwipe
                + ", holdMs=" + recentsHoldMs + ")");

        hookFolderEntrypoints(lpparam.classLoader);
        hookFolmeAndSprings(lpparam.classLoader, lpparam.packageName);
        hookLauncherAnimations(lpparam.classLoader);
        hookRecentsLatency(lpparam.classLoader);
    }

    private static boolean shouldHookFolderMethod(String mName, boolean launcherOnlyFolder) {
        if (mName == null) return false;
        String low = mName.toLowerCase(Locale.ROOT);
        if (low.startsWith("get") || low.startsWith("is") || low.startsWith("has") || low.startsWith("can")
                || low.contains("draw") || low.contains("measure") || low.contains("layout")
                || low.contains("touch") || low.contains("scroll") || low.contains("focus")) {
            return false;
        }
        if (launcherOnlyFolder) {
            return low.contains("folder");
        }
        return low.contains("open") || low.contains("close") || low.contains("anim")
                || low.contains("folder") || low.contains("cling") || low.contains("spring")
                || low.contains("expand") || low.contains("collapse") || low.contains("init");
    }

    private static void hookFolderClassDynamic(ClassLoader cl, String clsName, final boolean launcherOnlyFolder) {
        try {
            Class<?> cls = XposedHelpers.findClassIfExists(clsName, cl);
            if (cls == null) return;
            final String shortName = cls.getSimpleName();
            int cnt = 0;
            XC_MethodHook ctxHook = new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    refreshPrefsIfNeeded();
                    if (!splitFolderSpeed) return;
                    pushFolderContext(true, param);
                    if (folderHits < 10) {
                        folderHits++;
                        XposedBridge.log(TAG + "[Folder] entered " + shortName + "." + param.method.getName()
                                + " speed=" + (folderInstant ? "instant" : folderSpeed));
                    }
                }

                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    popFolderContext(param);
                }
            };
            for (Method m : cls.getDeclaredMethods()) {
                if (Modifier.isAbstract(m.getModifiers())) continue;
                if (shouldHookFolderMethod(m.getName(), launcherOnlyFolder)) {
                    try {
                        XposedBridge.hookMethod(m, ctxHook);
                        cnt++;
                    } catch (Throwable ignored) {}
                }
            }
            if (cnt > 0) {
                XposedBridge.log(TAG + "Folder entrypoint " + clsName + " hooks=" + cnt);
            }
        } catch (Throwable ignored) {}
    }

    private static void hookFolderEntrypoints(ClassLoader cl) {
        hookFolderClassDynamic(cl, "com.miui.home.launcher.Launcher", true);
        for (String clsName : new String[]{
                "com.miui.home.folder.Folder",
                "com.miui.home.folder.FolderCling",
                "com.miui.home.folder.FolderIcon",
                "com.miui.home.folder.FolderIcon2x2",
                "com.miui.home.folder.FolderIcon4x4",
                "com.miui.home.folder.FolderSheet",
                "com.miui.home.launcher.Folder",
                "com.miui.home.launcher.FolderCling",
                "com.miui.home.launcher.FolderIcon",
                "com.miui.home.launcher.folder.FolderIcon2x2",
                "com.miui.home.launcher.folder.FolderIcon4x4"
        }) {
            hookFolderClassDynamic(cl, clsName, false);
        }
    }

    private static float[] adjustEaseFactors(int style, float[] orig, float spd, boolean inst) {
        if (orig == null || orig.length == 0) return orig;
        float[] out = orig.clone();
        if (!isScaleActive(spd, inst)) return out;
        if (style == -2) {
            if (out.length >= 2) {
                if (inst) {
                    out[0] = Math.max(out[0], 0.94f);
                    out[1] = 0.09f;
                } else {
                    if (spd >= 2.0f) out[0] = Math.max(out[0], 0.88f);
                    out[1] = Math.min(2.0f, Math.max(0.08f, out[1] / spd));
                }
            }
        } else if (style == -1) {
            out[0] = inst ? Math.max(out[0] * 2.5f, 2.5f) : (spd < 1.0f ? Math.max(0.1f, out[0] * spd) : out[0] * Math.min(spd, 2.2f));
        } else if (style >= 0) {
            if (out.length >= 1 && out[0] > 20.0f) {
                out[0] = inst ? Math.max(60.0f, out[0] / 4.0f) : Math.max(55.0f, out[0] / spd);
            }
        }
        return out;
    }

    private static double[] toDoubleArray(float[] arr) {
        if (arr == null) return null;
        double[] d = new double[arr.length];
        for (int i = 0; i < arr.length; i++) d[i] = arr[i];
        return d;
    }

    private static float[] extractEaseFactors(Object ease) {
        if (ease == null) return null;
        try {
            Field fFactors = XposedHelpers.findFieldIfExists(ease.getClass(), "factors");
            Object fv = (fFactors != null) ? fFactors.get(ease) : null;
            if (fv instanceof float[]) {
                return (float[]) fv;
            }
            if (fv instanceof double[]) {
                double[] dArr = (double[]) fv;
                float[] fArr = new float[dArr.length];
                for (int i = 0; i < dArr.length; i++) fArr[i] = (float) dArr[i];
                return fArr;
            }
        } catch (Throwable ignored) {}
        return null;
    }

    private static double extractEaseDuration(Object ease) {
        if (ease == null) return 0.0;
        try {
            Field fDur = XposedHelpers.findFieldIfExists(ease.getClass(), "duration");
            if (fDur != null) {
                Object dv = fDur.get(ease);
                if (dv instanceof Number) {
                    double v = ((Number) dv).doubleValue();
                    if (v > 0.0) return v;
                }
            }
        } catch (Throwable ignored) {}
        try {
            Object dv = XposedHelpers.callMethod(ease, "getDuration");
            if (dv instanceof Number) {
                double v = ((Number) dv).doubleValue();
                if (v > 0.0) return v;
            }
        } catch (Throwable ignored) {}
        float[] f = extractEaseFactors(ease);
        if (f != null && f.length >= 1 && f[0] > 0.0f) {
            return f[0];
        }
        return 0.0;
    }

    private static boolean isValidScaledEase(int style, Object res) {
        if (res == null) return false;
        if (style >= 0) return extractEaseDuration(res) >= 10.0;
        float[] f = extractEaseFactors(res);
        return f != null && f.length > 0;
    }

    private static Object callEaseGetStyle(int style, float[] factors) {
        if (cachedEaseMgrCls == null || factors == null) return null;
        try {
            Object res = XposedHelpers.callStaticMethod(cachedEaseMgrCls, "getStyle", style, factors);
            if (isValidScaledEase(style, res)) return res;
        } catch (Throwable ignored) {}
        try {
            Object res = XposedHelpers.callStaticMethod(cachedEaseMgrCls, "getStyle", style, toDoubleArray(factors));
            if (isValidScaledEase(style, res)) return res;
        } catch (Throwable ignored) {}
        return null;
    }

    private static Object createScaledEaseFrom(Object ease, float spd, boolean inst) {
        if (cachedEaseMgrCls == null) return ease;
        try {
            if (ease == null) {
                Object defEase = XposedHelpers.getStaticObjectField(cachedAnimCfgCls, "sDefEase");
                if (defEase != null) {
                    return createScaledEaseFrom(defEase, spd, inst);
                }
                float[] defF = adjustEaseFactors(-2, new float[]{0.85f, 0.35f}, spd, inst);
                Object res = callEaseGetStyle(-2, defF);
                return (res != null) ? res : ease;
            }
            int style = XposedHelpers.getIntField(ease, "style");
            float[] fArr = extractEaseFactors(ease);
            double dur = (style >= 0) ? extractEaseDuration(ease) : 0.0;
            if (dur <= 0.0 && style >= 0 && fArr != null && fArr.length >= 1 && fArr[0] > 20.0f) {
                dur = fArr[0];
            }

            if (style >= 0 && dur > 20.0) {
                long nextDur = inst ? Math.max(60L, Math.round(dur / 4.0)) : Math.max(55L, Math.round(dur / spd));
                if (fArr != null && fArr.length >= 1 && Math.abs(fArr[0] - dur) < 1.5) {
                    float[] nextF = fArr.clone();
                    nextF[0] = (float) nextDur;
                    Object res = callEaseGetStyle(style, nextF);
                    if (res != null && extractEaseDuration(res) >= 10.0) return res;
                }
                if (fArr != null) {
                    try {
                        Object res = XposedHelpers.callStaticMethod(cachedEaseMgrCls, "getStyle", style, nextDur, fArr);
                        if (res != null && extractEaseDuration(res) >= 10.0) return res;
                    } catch (Throwable ignored) {}
                }
                return ease;
            }

            if (fArr != null && fArr.length > 0) {
                float[] scaled = adjustEaseFactors(style, fArr, spd, inst);
                Object res = callEaseGetStyle(style, scaled);
                if (res != null) {
                    float[] checkF = extractEaseFactors(res);
                    if (checkF != null && checkF.length > 0) return res;
                }
            }
        } catch (Throwable ignored) {}
        return ease;
    }

    private static Object cloneAnimConfigRaw(Object origCfg) {
        if (cachedAnimCfgCls == null || origCfg == null) return null;
        try {
            if (cachedAnimCfgCopyCtor != null) {
                return cachedAnimCfgCopyCtor.newInstance(origCfg);
            }
            if (cachedAnimCfgEmptyCtor != null && cachedAnimCfgCopyMethod != null) {
                Object c = cachedAnimCfgEmptyCtor.newInstance();
                cachedAnimCfgCopyMethod.invoke(c, origCfg);
                return c;
            }
        } catch (Throwable ignored) {}
        return null;
    }

    private static Object cloneAndScaleConfigIfPossible(Object origCfg, boolean isFold, String srcTag) {
        if (cachedAnimCfgCls == null || cachedEaseMgrCls == null || origCfg == null) return origCfg;
        float spd = isFold ? folderSpeed : folmeSpeed;
        boolean inst = isFold ? folderInstant : folmeInstant;
        if (!isScaleActive(spd, inst) && !folmeZeroDelay) return origCfg;
        Object cloned = cloneAnimConfigRaw(origCfg);
        if (cloned == null) return origCfg;
        try {
            if (folmeZeroDelay || inst) {
                Field fD = XposedHelpers.findFieldIfExists(cachedAnimCfgCls, "delay");
                if (fD != null) fD.setLong(cloned, 0L);
                Field fMD = XposedHelpers.findFieldIfExists(cachedAnimCfgCls, "minDuration");
                if (fMD != null) fMD.setLong(cloned, 0L);
            }
            if (isScaleActive(spd, inst)) {
                Field fEase = XposedHelpers.findFieldIfExists(cachedAnimCfgCls, "ease");
                Object origEase = (fEase != null) ? fEase.get(cloned) : null;
                Object scaledEase = createScaledEaseFrom(origEase, spd, inst);
                if (fEase != null && scaledEase != null) {
                    fEase.set(cloned, scaledEase);
                }
                Field fSpec = XposedHelpers.findFieldIfExists(cachedAnimCfgCls, "mSpecificConfigs");
                if (fSpec != null) {
                    Object specMap = fSpec.get(cloned);
                    if (specMap instanceof Map) {
                        for (Object sub : ((Map<?, ?>) specMap).values()) {
                            if (sub != null && cachedAnimCfgCls.isInstance(sub)) {
                                Object subEase = (fEase != null) ? fEase.get(sub) : null;
                                Object subScaled = createScaledEaseFrom(subEase, spd, inst);
                                if (fEase != null && subScaled != null) {
                                    fEase.set(sub, subScaled);
                                }
                            }
                        }
                    }
                }
                if (folmeScaleHits < 10) {
                    folmeScaleHits++;
                    XposedBridge.log(TAG + "[FolmeScale] " + (isFold ? "Folder" : "General")
                            + " spd=" + (inst ? "instant" : spd)
                            + " via=" + srcTag
                            + " ease=" + (origEase != null ? origEase : "default")
                            + " -> " + scaledEase);
                }
            }
            return cloned;
        } catch (Throwable ignored) {
            return origCfg;
        }
    }

    private static void hookStateStyleClass(Class<?> stateCls) {
        if (stateCls == null || !hookedRuntimeStateCls.compareAndSet(false, true)) return;
        int cnt = 0;
        for (String mName : new String[]{"to", "fromTo", "toTag"}) {
            final String fn = mName;
            try {
                cnt += XposedBridge.hookAllMethods(stateCls, mName, new XC_MethodHook() {
                    @Override
                    protected void beforeHookedMethod(MethodHookParam param) {
                        refreshPrefsIfNeeded();
                        if (!splitFolderSpeed) return;
                        Object targetObj = null;
                        try {
                            targetObj = XposedHelpers.callMethod(param.thisObject, "getTarget");
                        } catch (Throwable ignored) {}
                        boolean isFold = isFolderFast(targetObj, true);
                        pushFolderContext(isFold, param);

                        try {
                            if (param.args == null || cachedAnimCfgCls == null) return;
                            String srcTag = fn + "(" + (targetObj != null ? targetObj.getClass().getSimpleName() : "null") + ")";
                            for (int i = 0; i < param.args.length; i++) {
                                Object a = param.args[i];
                                if (a == null) continue;
                                if (cachedAnimCfgCls.isInstance(a)) {
                                    param.args[i] = cloneAndScaleConfigIfPossible(a, isFold, srcTag);
                                } else if (a instanceof Object[]) {
                                    Object[] arr = (Object[]) a;
                                    boolean copied = false;
                                    for (int j = 0; j < arr.length; j++) {
                                        if (arr[j] != null && cachedAnimCfgCls.isInstance(arr[j])) {
                                            if (!copied) {
                                                arr = arr.clone();
                                                copied = true;
                                            }
                                            arr[j] = cloneAndScaleConfigIfPossible(arr[j], isFold, srcTag);
                                        }
                                    }
                                    if (copied) param.args[i] = arr;
                                }
                            }
                        } catch (Throwable t) {
                            XposedBridge.log(TAG + "FolmeState hook error: " + t.getMessage());
                        }
                    }

                    @Override
                    protected void afterHookedMethod(MethodHookParam param) {
                        popFolderContext(param);
                    }
                }).size();
            } catch (Throwable ignored) {}
        }
        XposedBridge.log(TAG + "Runtime IStateStyle " + stateCls.getName() + " hooks=" + cnt
                + " copyCtor=" + (cachedAnimCfgCopyCtor != null)
                + " emptyCtor=" + (cachedAnimCfgEmptyCtor != null)
                + " copyMethod=" + (cachedAnimCfgCopyMethod != null));
    }

    private static void hookFolmeAndSprings(ClassLoader cl, final String pkg) {
        try {
            Class<?> animCfgCls = XposedHelpers.findClassIfExists("miuix.animation.base.AnimConfig", cl);
            cachedAnimCfgCls = animCfgCls;
            if (animCfgCls != null) {
                try {
                    cachedAnimCfgCopyCtor = animCfgCls.getDeclaredConstructor(animCfgCls);
                    cachedAnimCfgCopyCtor.setAccessible(true);
                } catch (Throwable ignored) {}
                try {
                    cachedAnimCfgEmptyCtor = animCfgCls.getDeclaredConstructor();
                    cachedAnimCfgEmptyCtor.setAccessible(true);
                } catch (Throwable ignored) {}
                try {
                    cachedAnimCfgCopyMethod = animCfgCls.getDeclaredMethod("copy", animCfgCls);
                    cachedAnimCfgCopyMethod.setAccessible(true);
                } catch (Throwable ignored) {}

                final Field delayField = XposedHelpers.findFieldIfExists(animCfgCls, "delay");
                final Field minDurField = XposedHelpers.findFieldIfExists(animCfgCls, "minDuration");

                XposedBridge.hookAllConstructors(animCfgCls, new XC_MethodHook() {
                    @Override
                    protected void afterHookedMethod(MethodHookParam param) {
                        refreshPrefsIfNeeded();
                        boolean isFold = isFolderFast(null, true);
                        boolean inst = isFold ? folderInstant : folmeInstant;
                        if (!folmeZeroDelay && !inst) return;
                        try {
                            if (delayField != null) delayField.setLong(param.thisObject, 0L);
                            if (minDurField != null) minDurField.setLong(param.thisObject, 0L);
                        } catch (Throwable ignored) {}
                    }
                });

                XposedBridge.hookAllMethods(animCfgCls, "setDelay", new XC_MethodHook() {
                    @Override
                    protected void beforeHookedMethod(MethodHookParam param) {
                        refreshPrefsIfNeeded();
                        boolean isFold = isFolderFast(null, true);
                        boolean inst = isFold ? folderInstant : folmeInstant;
                        if ((folmeZeroDelay || inst) && param.args != null && param.args.length > 0 && param.args[0] instanceof Long) {
                            param.args[0] = 0L;
                        }
                    }
                });

                XposedBridge.hookAllMethods(animCfgCls, "setMinDuration", new XC_MethodHook() {
                    @Override
                    protected void beforeHookedMethod(MethodHookParam param) {
                        refreshPrefsIfNeeded();
                        boolean isFold = isFolderFast(null, true);
                        boolean inst = isFold ? folderInstant : folmeInstant;
                        if ((folmeZeroDelay || inst) && param.args != null && param.args.length > 0 && param.args[0] instanceof Long) {
                            param.args[0] = 0L;
                        }
                    }
                });
            }
        } catch (Throwable t) {
            XposedBridge.log(TAG + "AnimConfig hook warning: " + t.getMessage());
        }

        try {
            Class<?> easeMgrCls = XposedHelpers.findClassIfExists("miuix.animation.utils.EaseManager", cl);
            cachedEaseMgrCls = easeMgrCls;
            if (easeMgrCls != null) {
                StringBuilder sigs = new StringBuilder();
                for (Method m : easeMgrCls.getDeclaredMethods()) {
                    if ("getStyle".equals(m.getName())) {
                        if (sigs.length() > 0) sigs.append("; ");
                        sigs.append(m.toString());
                    }
                }
                XposedBridge.log(TAG + "EaseManager.getStyle signatures: " + sigs);
            }
        } catch (Throwable t) {
            XposedBridge.log(TAG + "EaseManager lookup warning: " + t.getMessage());
        }

        for (String stateClsName : new String[]{
                "miuix.animation.controller.FolmeState",
                "miuix.animation.controller.StateComposer"
        }) {
            Class<?> sc = XposedHelpers.findClassIfExists(stateClsName, cl);
            if (sc != null) {
                hookStateStyleClass(sc);
                break;
            }
        }

        try {
            Class<?> folmeCls = XposedHelpers.findClassIfExists("miuix.animation.Folme", cl);
            if (folmeCls != null) {
                cachedFolmeCls = folmeCls;
                applyFolmeTimeRatioIfPresent();
                int trHooks = XposedBridge.hookAllMethods(folmeCls, "getTimeRatio", new XC_MethodHook() {
                    @Override
                    protected void afterHookedMethod(MethodHookParam param) {
                        refreshPrefsIfNeeded();
                        if (splitFolderSpeed) {
                            param.setResult(1.0f);
                        } else if (folmeInstant) {
                            param.setResult(4.0f);
                        } else if (isScaleActive(folmeSpeed, false)) {
                            param.setResult(folmeSpeed);
                        }
                    }
                }).size();

                XC_MethodHook useHook = new XC_MethodHook() {
                    @Override
                    protected void afterHookedMethod(MethodHookParam param) {
                        if (!hookedRuntimeStateCls.get() && param.getResult() != null) {
                            try {
                                Object st = XposedHelpers.callMethod(param.getResult(), "state");
                                if (st != null) hookStateStyleClass(st.getClass());
                            } catch (Throwable ignored) {}
                        }
                    }
                };
                XposedBridge.hookAllMethods(folmeCls, "useAt", useHook);
                XposedBridge.hookAllMethods(folmeCls, "useValue", useHook);
                XposedBridge.log(TAG + pkg + ": Folme getTimeRatio hooks=" + trHooks);
            }
        } catch (Throwable t) {
            XposedBridge.log(TAG + "Folme hook warning: " + t.getMessage());
        }
    }

    private static void safeUpdateSpringForce(Object sf, boolean isFold) {
        if (sf == null || Boolean.TRUE.equals(tlInSpringHook.get())) return;
        float spd = isFold ? folderSpeed : folmeSpeed;
        boolean inst = isFold ? folderInstant : folmeInstant;
        SpringBackup b = origSpringMap.get(sf);
        if (b == null) {
            try {
                float k = (Float) XposedHelpers.callMethod(sf, "getStiffness");
                float d = (Float) XposedHelpers.callMethod(sf, "getDampingRatio");
                if (k <= 0f) return;
                b = new SpringBackup(k, d);
                origSpringMap.put(sf, b);
            } catch (Throwable ignored) {
                return;
            }
        }
        try {
            tlInSpringHook.set(Boolean.TRUE);
            float targetK = !isScaleActive(spd, inst)
                    ? b.stiffness
                    : Math.max(10.0f, Math.min(8000.0f, b.stiffness * (inst ? 10.0f : spd * spd)));
            float targetD = (!inst && spd < 2.0f)
                    ? b.damping
                    : (inst ? Math.max(b.damping, 0.94f) : Math.max(b.damping, 0.88f));
            XposedHelpers.callMethod(sf, "setStiffness", targetK);
            XposedHelpers.callMethod(sf, "setDampingRatio", targetD);
        } catch (Throwable ignored) {
        } finally {
            tlInSpringHook.set(Boolean.FALSE);
        }
    }

    private static void hookLauncherAnimations(ClassLoader cl) {
        for (String clsName : new String[]{
                "androidx.dynamicanimation.animation.SpringForce",
                "com.miui.home.launcher.animate.SpringForce"
        }) {
            try {
                Class<?> sfCls = XposedHelpers.findClassIfExists(clsName, cl);
                if (sfCls == null) continue;
                int cnt = XposedBridge.hookAllMethods(sfCls, "setStiffness", new XC_MethodHook() {
                    @Override
                    protected void beforeHookedMethod(MethodHookParam param) {
                        if (Boolean.TRUE.equals(tlInSpringHook.get())) return;
                        refreshPrefsIfNeeded();
                        if (param.args != null && param.args.length > 0 && param.args[0] instanceof Float) {
                            float origK = (Float) param.args[0];
                            if (origK <= 0f) return;
                            SpringBackup b = origSpringMap.get(param.thisObject);
                            if (b == null) {
                                float curD = 1.0f;
                                try { curD = (Float) XposedHelpers.callMethod(param.thisObject, "getDampingRatio"); } catch (Throwable ignored) {}
                                b = new SpringBackup(origK, curD);
                                origSpringMap.put(param.thisObject, b);
                            } else {
                                b.stiffness = origK;
                            }
                            boolean isFold = isFolderFast(null, true);
                            float spd = isFold ? folderSpeed : folmeSpeed;
                            boolean inst = isFold ? folderInstant : folmeInstant;
                            if (!isScaleActive(spd, inst)) return;
                            float mult = inst ? 10.0f : (spd * spd);
                            param.args[0] = Math.max(10.0f, Math.min(8000.0f, origK * mult));
                            if (springForceHits < 8) {
                                springForceHits++;
                                XposedBridge.log(TAG + "SpringForce.setStiffness " + origK + " -> " + param.args[0] + (isFold ? " [Folder]" : ""));
                            }
                        }
                    }
                }).size();
                XposedBridge.hookAllMethods(sfCls, "setDampingRatio", new XC_MethodHook() {
                    @Override
                    protected void beforeHookedMethod(MethodHookParam param) {
                        if (Boolean.TRUE.equals(tlInSpringHook.get())) return;
                        refreshPrefsIfNeeded();
                        if (param.args != null && param.args.length > 0 && param.args[0] instanceof Float) {
                            float origD = (Float) param.args[0];
                            SpringBackup b = origSpringMap.get(param.thisObject);
                            if (b == null) {
                                float curK = 1500.0f;
                                try { curK = (Float) XposedHelpers.callMethod(param.thisObject, "getStiffness"); } catch (Throwable ignored) {}
                                b = new SpringBackup(curK, origD);
                                origSpringMap.put(param.thisObject, b);
                            } else {
                                b.damping = origD;
                            }
                            boolean isFold = isFolderFast(null, true);
                            float spd = isFold ? folderSpeed : folmeSpeed;
                            boolean inst = isFold ? folderInstant : folmeInstant;
                            if (!inst && spd < 2.0f) return;
                            param.args[0] = inst ? Math.max(origD, 0.94f) : Math.max(origD, 0.88f);
                        }
                    }
                });
                XposedBridge.log(TAG + clsName + " found, setStiffness hooks=" + cnt);
            } catch (Throwable ignored) {}
        }

        for (String saClsName : new String[]{
                "androidx.dynamicanimation.animation.SpringAnimation",
                "com.miui.home.launcher.animate.SpringAnimation"
        }) {
            try {
                Class<?> saCls = XposedHelpers.findClassIfExists(saClsName, cl);
                if (saCls == null) continue;
                XC_MethodHook saHook = new XC_MethodHook() {
                    @Override
                    protected void beforeHookedMethod(MethodHookParam param) {
                        refreshPrefsIfNeeded();
                        Object targetObj = null;
                        Object springObj = null;
                        try { targetObj = XposedHelpers.getObjectField(param.thisObject, "mTarget"); } catch (Throwable ignored) {}
                        try { springObj = XposedHelpers.callMethod(param.thisObject, "getSpring"); } catch (Throwable ignored) {}
                        if (springObj == null) {
                            try { springObj = XposedHelpers.getObjectField(param.thisObject, "mSpring"); } catch (Throwable ignored) {}
                        }
                        if (springObj == null) return;
                        if (!splitFolderSpeed && !origSpringMap.containsKey(springObj)) return;
                        boolean isFold = isFolderFast(targetObj, true);
                        safeUpdateSpringForce(springObj, isFold);
                    }
                };
                XposedBridge.hookAllMethods(saCls, "start", saHook);
                XposedBridge.hookAllMethods(saCls, "animateToFinalPosition", saHook);
            } catch (Throwable ignored) {}
        }

        try {
            Class<?> rectSpringCls = XposedHelpers.findClassIfExists("com.miui.home.recents.util.RectFSpringAnim", cl);
            if (rectSpringCls != null) {
                for (String mName : new String[]{"setDamping", "setStiffness", "setDuration", "setSpringResponse"}) {
                    final String fn = mName;
                    XposedBridge.hookAllMethods(rectSpringCls, mName, new XC_MethodHook() {
                        @Override
                        protected void beforeHookedMethod(MethodHookParam param) {
                            refreshPrefsIfNeeded();
                            boolean isFold = isFolderFast(null, false);
                            float spd = isFold ? folderSpeed : folmeSpeed;
                            boolean inst = isFold ? folderInstant : folmeInstant;
                            if (!isScaleActive(spd, inst)) return;
                            if (param.args == null || param.args.length == 0) return;
                            if ("setDuration".equals(fn) && param.args[0] instanceof Long) {
                                long dur = (Long) param.args[0];
                                if (dur > 40L) {
                                    param.args[0] = inst ? Math.max(60L, dur / 4L) : Math.max(55L, Math.round(dur / spd));
                                }
                            } else if ("setStiffness".equals(fn) && param.args[0] instanceof Float) {
                                float k = (Float) param.args[0];
                                if (k > 0f) param.args[0] = Math.max(10.0f, Math.min(8000.0f, k * (inst ? 10.0f : spd * spd)));
                            } else if ("setSpringResponse".equals(fn) && param.args[0] instanceof Float) {
                                float r = (Float) param.args[0];
                                param.args[0] = inst ? 0.09f : Math.min(2.0f, Math.max(0.08f, r / spd));
                            } else if ("setDamping".equals(fn) && param.args[0] instanceof Float && (inst || spd >= 2.0f)) {
                                param.args[0] = Math.max((Float) param.args[0], inst ? 0.94f : 0.88f);
                            }
                        }
                    });
                }
            }
        } catch (Throwable ignored) {}

        try {
            XposedBridge.hookAllMethods(ValueAnimator.class, "setDuration", new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    if (Boolean.TRUE.equals(tlInAnimHook.get())) return;
                    refreshPrefsIfNeeded();
                    if (!(param.thisObject instanceof ValueAnimator)) return;
                    ValueAnimator va = (ValueAnimator) param.thisObject;
                    Object targetObj = (va instanceof ObjectAnimator)
                            ? ((ObjectAnimator) va).getTarget()
                            : null;
                    if (param.args != null && param.args.length > 0 && param.args[0] instanceof Long) {
                        long dur = (Long) param.args[0];
                        if (dur > 40L && dur <= 2000L) {
                            origAnimDurMap.put(va, dur);
                            boolean isFold = isFolderFast(targetObj, true);
                            float spd = isFold ? folderSpeed : folmeSpeed;
                            boolean inst = isFold ? folderInstant : folmeInstant;
                            if (!isScaleActive(spd, inst)) return;
                            long next = inst ? Math.max(60L, dur / 4L) : Math.max(55L, Math.round(dur / spd));
                            param.args[0] = next;
                            if (valAnimHits < 8) {
                                valAnimHits++;
                                XposedBridge.log(TAG + "ValueAnimator.setDuration " + dur + " -> " + next + (isFold ? " [Folder]" : ""));
                            }
                        }
                    }
                }
            });
            XposedBridge.hookAllMethods(ValueAnimator.class, "start", new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    if (Boolean.TRUE.equals(tlInAnimHook.get())) return;
                    if (!(param.thisObject instanceof ValueAnimator)) return;
                    ValueAnimator va = (ValueAnimator) param.thisObject;
                    Long origDur = origAnimDurMap.get(va);
                    if (origDur == null) return;
                    refreshPrefsIfNeeded();
                    if (!splitFolderSpeed && !isScaleActive(folmeSpeed, folmeInstant)) {
                        try {
                            tlInAnimHook.set(Boolean.TRUE);
                            va.setDuration(origDur);
                        } catch (Throwable ignored) {
                        } finally {
                            tlInAnimHook.set(Boolean.FALSE);
                        }
                        return;
                    }
                    Object targetObj = (va instanceof ObjectAnimator)
                            ? ((ObjectAnimator) va).getTarget()
                            : null;
                    boolean isFold = isFolderFast(targetObj, true);
                    float spd = isFold ? folderSpeed : folmeSpeed;
                    boolean inst = isFold ? folderInstant : folmeInstant;
                    long targetDur = !isScaleActive(spd, inst)
                            ? origDur
                            : (inst ? Math.max(60L, origDur / 4L) : Math.max(55L, Math.round(origDur / spd)));
                    try {
                        tlInAnimHook.set(Boolean.TRUE);
                        if (va.getDuration() != targetDur) {
                            va.setDuration(targetDur);
                        }
                    } catch (Throwable ignored) {
                    } finally {
                        tlInAnimHook.set(Boolean.FALSE);
                    }
                }
            });
        } catch (Throwable ignored) {}
    }

    private static void traceRecentsCall(String label) {
        if (recentsGestureIdx > 6 || recentsEventTraceCount >= 24) return;
        recentsEventTraceCount++;
        long dt = (recentsGestureDownAt > 0L) ? (SystemClock.uptimeMillis() - recentsGestureDownAt) : -1L;
        XposedBridge.log(TAG + "[RecentsTrace] g" + recentsGestureIdx + " +" + dt + "ms " + label);
    }

    private static void hookRecentsLatency(ClassLoader cl) {
        Class<?> navCls = XposedHelpers.findClassIfExists("com.miui.home.recents.NavStubView", cl);
        if (navCls == null) {
            XposedBridge.log(TAG + "NavStubView not found for Recents hook");
            return;
        }

        int touchHooks = 0;
        for (String touchM : new String[]{"onTouchEvent", "onPointerEvent", "onInputConsumerEvent"}) {
            final String tm = touchM;
            try {
                touchHooks += XposedBridge.hookAllMethods(navCls, touchM, new XC_MethodHook() {
                    @Override
                    protected void beforeHookedMethod(MethodHookParam param) {
                        if (param.args == null || param.args.length == 0 || !(param.args[0] instanceof MotionEvent)) return;
                        MotionEvent ev = (MotionEvent) param.args[0];
                        int act = ev.getActionMasked();
                        long now = SystemClock.uptimeMillis();
                        if (act == MotionEvent.ACTION_DOWN) {
                            if (ev.getDownTime() != lastMotionDownTime) {
                                refreshPrefsIfNeeded();
                                lastMotionDownTime = ev.getDownTime();
                                activeTouchMethod = tm;
                                recentsGestureDownAt = now;
                                gestureDownX = ev.getRawX();
                                gestureDownY = ev.getRawY();
                                gestureSampleX = gestureDownX;
                                gestureSampleY = gestureDownY;
                                gestureSampleAt = now;
                                gestureLastY = gestureDownY;
                                gesturePauseStartAt = now;
                                gestureActive = true;
                                recentsGestureIdx++;
                                recentsEventTraceCount = 0;
                                predFalseMask = 0;
                                predTrueMask = 0;
                                traceRecentsCall(tm + "(DOWN)");
                            }
                        } else if (act == MotionEvent.ACTION_MOVE) {
                            if (!gestureActive || !tm.equals(activeTouchMethod)) return;
                            float x = ev.getRawX();
                            float y = ev.getRawY();
                            gestureLastY = y;
                            long dt = now - gestureSampleAt;
                            if (dt >= 20L) {
                                float dx = x - gestureSampleX;
                                float dy = y - gestureSampleY;
                                double dist = Math.hypot(dx, dy);
                                if ((dist / dt) > 2.0) {
                                    gesturePauseStartAt = now;
                                }
                                gestureSampleX = x;
                                gestureSampleY = y;
                                gestureSampleAt = now;
                            }
                        } else if (act == MotionEvent.ACTION_UP || act == MotionEvent.ACTION_CANCEL) {
                            if (!tm.equals(activeTouchMethod)) return;
                            gestureActive = false;
                            traceRecentsCall(tm + (act == MotionEvent.ACTION_UP ? "(UP)" : "(CANCEL)"));
                        }
                    }
                }).size();
            } catch (Throwable ignored) {}
        }

        int pauseHooks = 0;
        try {
            pauseHooks = XposedBridge.hookAllMethods(navCls, "isPauseWhileSwipeUp", new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    refreshPrefsIfNeeded();
                    Object r = param.getResult();
                    if (!(r instanceof Boolean)) return;
                    boolean orig = (Boolean) r;

                    if (recentsFastSwipe) {
                        long now = SystemClock.uptimeMillis();
                        long pauseElapsed = now - gesturePauseStartAt;
                        long totalElapsed = now - recentsGestureDownAt;
                        float totalDy = gestureDownY - gestureLastY;
                        if (!orig && gestureActive && totalDy >= 110.0f
                                && pauseElapsed >= recentsHoldMs && totalElapsed >= recentsHoldMs + 15L) {
                            param.setResult(Boolean.TRUE);
                            if ((predTrueMask & 1) == 0) {
                                predTrueMask |= 1;
                                traceRecentsCall("isPauseWhileSwipeUp -> FORCED true (pause=" + pauseElapsed + "ms dy=" + Math.round(totalDy) + ")");
                            }
                            return;
                        } else if (orig && recentsHoldMs >= 75 && gestureActive
                                && pauseElapsed < recentsHoldMs && totalElapsed < recentsHoldMs + 120L) {
                            param.setResult(Boolean.FALSE);
                            return;
                        }
                    }

                    if (orig) {
                        if ((predTrueMask & 1) == 0) {
                            predTrueMask |= 1;
                            long pauseElapsed = SystemClock.uptimeMillis() - gesturePauseStartAt;
                            float totalDy = gestureDownY - gestureLastY;
                            traceRecentsCall("isPauseWhileSwipeUp -> true (pause=" + pauseElapsed + "ms dy=" + Math.round(totalDy) + ")");
                        }
                    } else if ((predFalseMask & 1) == 0) {
                        predFalseMask |= 1;
                        traceRecentsCall("isPauseWhileSwipeUp -> false");
                    }
                }
            }).size();
        } catch (Throwable ignored) {}

        final String[] predNames = new String[]{"isToHomeHoldState", "isToRecentsHoldState", "isToAppHoldState", "isAllowToAppHoldState"};
        for (int pi = 0; pi < predNames.length; pi++) {
            final String pm = predNames[pi];
            final int bit = 1 << (pi + 1);
            final boolean isAppHoldPred = "isToAppHoldState".equals(pm);
            try {
                XposedBridge.hookAllMethods(navCls, pm, new XC_MethodHook() {
                    @Override
                    protected void afterHookedMethod(MethodHookParam param) {
                        if (isAppHoldPred) refreshPrefsIfNeeded();
                        Object r = param.getResult();
                        if (!(r instanceof Boolean)) return;
                        boolean val = (Boolean) r;
                        long now = SystemClock.uptimeMillis();
                        long pauseElapsed = now - gesturePauseStartAt;
                        long totalElapsed = now - recentsGestureDownAt;
                        float totalDy = gestureDownY - gestureLastY;

                        if (isAppHoldPred && recentsFastSwipe && gestureActive) {
                            if (!val && totalDy >= 150.0f
                                    && pauseElapsed >= recentsHoldMs
                                    && totalElapsed >= recentsHoldMs + 25L) {
                                param.setResult(Boolean.TRUE);
                                if ((predTrueMask & bit) == 0) {
                                    predTrueMask |= bit;
                                    traceRecentsCall(pm + " -> FORCED true (pause=" + pauseElapsed + "ms dy=" + Math.round(totalDy) + ")");
                                }
                                return;
                            } else if (val && recentsHoldMs >= 75
                                    && pauseElapsed < recentsHoldMs
                                    && totalElapsed < recentsHoldMs + 120L) {
                                param.setResult(Boolean.FALSE);
                                return;
                            }
                        }

                        String extra = "";
                        if (param.args != null && param.args.length > 0) {
                            extra = " (arg=" + param.args[0] + " pause=" + pauseElapsed + "ms dy=" + Math.round(totalDy) + ")";
                        }
                        if (val) {
                            if ((predTrueMask & bit) == 0) {
                                predTrueMask |= bit;
                                traceRecentsCall(pm + " -> true" + extra);
                            }
                        } else if ((predFalseMask & bit) == 0) {
                            predFalseMask |= bit;
                            traceRecentsCall(pm + " -> false" + extra);
                        }
                    }
                });
            } catch (Throwable ignored) {}
        }

        for (String stepM : new String[]{
                "enterHomeHoldState", "enterRecentsHoldState", "enterAppHoldState",
                "performHomeToRecents", "performAppToRecents"
        }) {
            final String sm = stepM;
            try {
                XposedBridge.hookAllMethods(navCls, stepM, new XC_MethodHook() {
                    @Override
                    protected void beforeHookedMethod(MethodHookParam param) {
                        traceRecentsCall(sm + "()");
                    }
                });
            } catch (Throwable ignored) {}
        }

        Class<?> gsmCls = XposedHelpers.findClassIfExists("com.miui.home.recents.GestureStateMachine", cl);
        if (gsmCls != null) {
            try {
                XposedBridge.hookAllMethods(gsmCls, "transitionStateTo", new XC_MethodHook() {
                    @Override
                    protected void beforeHookedMethod(MethodHookParam param) {
                        Object st = (param.args != null && param.args.length > 0) ? param.args[0] : null;
                        String sn = (st != null) ? st.getClass().getSimpleName() : "null";
                        traceRecentsCall("GSM -> " + sn);
                    }
                });
            } catch (Throwable ignored) {}
        }

        XposedBridge.log(TAG + "NavStubView Recents hooks: touch=" + touchHooks + ", isPauseWhileSwipeUp=" + pauseHooks);
    }
}
