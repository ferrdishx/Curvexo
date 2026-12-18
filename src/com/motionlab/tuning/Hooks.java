package com.motionlab.tuning;

import android.animation.Animator;
import android.app.WallpaperManager;
import android.graphics.PointF;
import android.view.SurfaceControl;
import android.app.AndroidAppHelper;
import android.app.Application;
import android.net.Uri;
import android.os.Binder;
import android.os.Bundle;
import android.os.SystemClock;
import java.util.concurrent.atomic.AtomicLong;
import android.animation.AnimatorSet;
import java.util.List;
import android.animation.ValueAnimator;
import android.os.Build;
import android.view.animation.PathInterpolator;
import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XSharedPreferences;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public final class Hooks implements IXposedHookLoadPackage {
    private static final String ID = "com.motionlab.tuning";

    private static final Binder PROCESS = new Binder();
    private static final AtomicLong LAST_OPENING = new AtomicLong(-400);
    private static final AtomicLong LAST_RETURN = new AtomicLong(-400);

    private static void confirmLauncher(String gesture) {
        AtomicLong lastConfirmation = "opening".equals(gesture) ? LAST_OPENING : LAST_RETURN;
        long now = SystemClock.elapsedRealtime();
        long previous = lastConfirmation.get();
        if (now - previous < 400 || !lastConfirmation.compareAndSet(previous, now)) return;
        Application app = AndroidAppHelper.currentApplication();
        if (app == null) return;
        new Thread(() -> {
            try {
                Bundle extras = new Bundle();
                extras.putBinder("process", PROCESS);
                app.getContentResolver().call(
                        Uri.parse("content://com.motionlab.tuning.launcher_status"),
                        "confirm", gesture, extras);
            } catch (RuntimeException error) {
                XposedBridge.log("Curvexo: launcher confirmation unavailable: " + error);
            }
        }, "Curvexo status").start();
    }

    @Override public void handleLoadPackage(XC_LoadPackage.LoadPackageParam pkg) {
        if (Build.VERSION.SDK_INT != 35 || !pkg.packageName.equals(pkg.processName)
                || !(pkg.packageName.equals("com.android.launcher3")
                || pkg.packageName.equals("org.lineageos.trebuchet"))) return;
        XSharedPreferences prefs = new XSharedPreferences(ID, "motion");
        installOpening(pkg.classLoader, prefs);
        installSpring(pkg.classLoader, prefs, "DefaultSpringConfig");
        installSpring(pkg.classLoader, prefs, "TaskbarHotseatSpringConfig");
        installRunningSpring(pkg.classLoader, prefs);
        installWallpaper(pkg.classLoader, prefs);
        installWindowFade(pkg.classLoader, prefs,
                "com.android.quickstep.SwipeUpAnimationLogic$HomeAnimationFactory");
        installWindowFade(pkg.classLoader, prefs,
                "com.android.launcher3.QuickstepTransitionManager$SpringAnimRunner");
    }

    private static void installOpening(ClassLoader loader, XSharedPreferences prefs) {
        Class<?> quickstep = XposedHelpers.findClassIfExists(
                "com.android.launcher3.QuickstepTransitionManager", loader);
        if (quickstep == null) return;
        int count = XposedBridge.hookAllMethods(quickstep, "getOpeningWindowAnimators",
                new XC_MethodHook() {
                    @Override protected void afterHookedMethod(MethodHookParam p) {
                        if (!(p.getResult() instanceof AnimatorSet)) return;
                        AnimatorSet set = (AnimatorSet) p.getResult();
                        if (!readEnabled(prefs, "opening")) return;
                        List<Animator> children = set.getChildAnimations();
                        for (Animator child : children) {
                            // The window timeline is a ValueAnimator; the background uses ObjectAnimator.
                            if (child.getClass() != ValueAnimator.class) continue;
                            child.setInterpolator(new PathInterpolator(
                                    value(prefs, "x1", .2f, 0, 1), value(prefs, "y1", 0, 0, 1),
                                    value(prefs, "x2", .65f, 0, 1), value(prefs, "y2", 1, 0, 1)));
                            long duration = Math.round(value(prefs, "duration", 500, 220, 950));
                            child.setDuration(duration);
                            confirmLauncher("opening");
                            XposedBridge.log("Curvexo: opening applied duration=" + duration + "ms");
                            return;
                        }
                        XposedBridge.log("Curvexo: opening animator not found");
                    }
                }).size();
        XposedBridge.log("Curvexo: Quickstep opening hooks = " + count);
    }

    private static void installSpring(ClassLoader loader, XSharedPreferences prefs, String name) {
        Class<?> config = XposedHelpers.findClassIfExists(
                "com.android.quickstep.util.RectFSpringAnim$" + name, loader);
        if (config == null) {
            XposedBridge.log("Curvexo: missing " + name);
            return;
        }
        XposedBridge.hookAllConstructors(config, new XC_MethodHook() {
            @Override protected void afterHookedMethod(MethodHookParam p) {
                if (p.hasThrowable() || !readEnabled(prefs, name)) return;
                Object target = p.thisObject;
                int anchor = prefs.getInt("tracking_anchor", -1);
                if (anchor >= 0 && anchor <= 2) XposedHelpers.setIntField(target, "tracking", anchor);
                float dx = value(prefs, "dx", .82f, .3f, 1);
                float dy = value(prefs, "dy", .78f, .3f, 1);
                float sx = value(prefs, "sx", 170, 60, 600);
                float sy = value(prefs, "sy", 170, 60, 600);
                XposedHelpers.setFloatField(target, "dampingX", dx);
                XposedHelpers.setFloatField(target, "dampingY", dy);
                XposedHelpers.setFloatField(target, "stiffnessX", sx);
                XposedHelpers.setFloatField(target, "stiffnessY", sy);
                XposedBridge.log("Curvexo: spring applied " + name
                        + " damping=" + dx + "," + dy + " stiffness=" + sx + "," + sy);
            }
        });
        XposedBridge.log("Curvexo: spring hook installed " + name);
    }

    private static void installRunningSpring(ClassLoader loader, XSharedPreferences prefs) {
        Class<?> rect = XposedHelpers.findClassIfExists(
                "com.android.quickstep.util.RectFSpringAnim", loader);
        Class<?> animation = XposedHelpers.findClassIfExists(
                "androidx.dynamicanimation.animation.SpringAnimation", loader);
        if (rect == null || animation == null) return;
        final Object x, y, scale;
        try {
            x = XposedHelpers.getStaticObjectField(rect, "RECT_CENTER_X");
            y = XposedHelpers.getStaticObjectField(rect, "RECT_Y");
            scale = XposedHelpers.getStaticObjectField(rect, "RECT_SCALE_PROGRESS");
        } catch (NoSuchFieldError error) {
            XposedBridge.log("Curvexo: running spring properties unavailable");
            return;
        }
        ThreadLocal<Object> active = new ThreadLocal<>();
        ThreadLocal<Float> response = new ThreadLocal<>();
        ThreadLocal<Boolean> applied = new ThreadLocal<>();
        XposedBridge.hookAllMethods(animation, "setSpring", new XC_MethodHook() {
            @Override protected void beforeHookedMethod(MethodHookParam p) {
                Object target = active.get();
                if (target == null || p.args.length != 1 || p.args[0] == null
                        || XposedHelpers.getObjectField(p.thisObject, "mTarget") != target) return;
                Object property = XposedHelpers.getObjectField(p.thisObject, "mProperty");
                if (property != x && property != y && property != scale) return;
                String axis = property == x ? "x" : property == y ? "y" : "z";
                float stiffness = value(prefs, "s" + axis, axis.equals("z") ? 260 : 170, 60, 600);
                float damping = value(prefs, "d" + axis, .82f, .3f, 1);
                Object force = p.args[0];
                Float multiplier = response.get();
                if (multiplier != null) stiffness = Math.min(600, stiffness * multiplier);
                XposedHelpers.callMethod(force, "setStiffness", stiffness);
                XposedHelpers.callMethod(force, "setDampingRatio", damping);
                applied.set(true);
                XposedBridge.log("Curvexo: running spring " + axis + " stiffness="
                        + stiffness + " damping=" + damping);
            }
        });
        XposedBridge.hookAllMethods(rect, "start", new XC_MethodHook() {
            @Override protected void beforeHookedMethod(MethodHookParam p) {
                if (!readEnabled(prefs, "running spring")) return;
                active.set(p.thisObject);
                float strength = value(prefs, "swipe_response", 0, 0, 1);
                if (strength == 0) return;
                for (Object arg : p.args) {
                    if (!(arg instanceof PointF)) continue;
                    PointF velocity = (PointF) arg;
                    float speed = (float) Math.hypot(velocity.x, velocity.y);
                    if (Float.isFinite(speed)) {
                        float normalized = Math.min(1f, speed / 3.5f);
                        response.set(1f + strength * (.65f * normalized - .25f));
                    }
                    break;
                }
            }
            @Override protected void afterHookedMethod(MethodHookParam p) {
                if (!p.hasThrowable() && Boolean.TRUE.equals(applied.get())) confirmLauncher("return");
                active.remove();
                response.remove();
                applied.remove();
            }
        });
    }

    private static void installWallpaper(ClassLoader loader, XSharedPreferences prefs) {
        Class<?> depth = XposedHelpers.findClassIfExists(
                "com.android.quickstep.util.BaseDepthController", loader);
        if (depth == null) return;
        WallpaperSettings settings = new WallpaperSettings(prefs);
        ThreadLocal<Integer> scope = new ThreadLocal<>();
        ThreadLocal<Object> controller = new ThreadLocal<>();
        java.util.concurrent.atomic.AtomicBoolean blurReported = new java.util.concurrent.atomic.AtomicBoolean();
        XC_MethodHook depthScope = new XC_MethodHook() {
            @Override protected void beforeHookedMethod(MethodHookParam p) {
                settings.refresh();
                Integer level = scope.get();
                if (level == null) controller.set(p.thisObject);
                scope.set(level == null ? 1 : level + 1);
            }

            @Override protected void afterHookedMethod(MethodHookParam p) {
                Integer level = scope.get();
                if (level == null || level == 1) {
                    scope.remove();
                    controller.remove();
                } else scope.set(level - 1);
            }
        };
        XposedBridge.hookAllMethods(depth, "applyDepthAndBlur", depthScope);
        XposedBridge.hookAllMethods(depth, "applyDepthAndBlurInternal", depthScope);
        XposedBridge.hookAllMethods(WallpaperManager.class, "setWallpaperZoomOut", new XC_MethodHook() {
            @Override protected void beforeHookedMethod(MethodHookParam p) {
                if (scope.get() == null || !settings.enabled || p.args.length != 2
                        || !(p.args[1] instanceof Float)) return;
                float original = (Float) p.args[1];
                if (original < 0 || original > 1) return;
                float eased = original <= 1f / 3f
                        ? settings.curve.getInterpolation(original * 3f) / 3f : original;
                p.args[1] = Math.min(1f, eased * settings.zoom);
            }
        });
        XposedBridge.hookAllMethods(SurfaceControl.Transaction.class, "setBackgroundBlurRadius", new XC_MethodHook() {
            @Override protected void beforeHookedMethod(MethodHookParam p) {
                if (scope.get() == null || !settings.enabled || p.args.length != 2
                        || !(p.args[1] instanceof Integer)) return;
                int original = (Integer) p.args[1];
                int radius = original > 0 ? Math.round(original * settings.blur)
                        : blurForZeroRadius(controller.get(), settings.blur);
                p.args[1] = radius;
                if (radius > 0 && blurReported.compareAndSet(false, true)) {
                    XposedBridge.log("Curvexo: wallpaper blur requested radius=" + radius
                            + "px, native=" + original + "px");
                }
            }
        });
        Class<?> quickstep = XposedHelpers.findClassIfExists(
                "com.android.launcher3.QuickstepTransitionManager", loader);
        if (quickstep == null) return;
        XposedBridge.hookAllMethods(quickstep, "getBackgroundAnimator", new XC_MethodHook() {
            @Override protected void afterHookedMethod(MethodHookParam p) {
                settings.refresh();
                if (settings.enabled && settings.duration > 0 && p.getResult() instanceof Animator)
                    ((Animator) p.getResult()).setDuration(Math.max(120, settings.duration));
            }
        });
    }

    private static int blurForZeroRadius(Object controller, float strength) {
        if (controller == null || strength <= 0) return 0;
        try {
            if (!XposedHelpers.getBooleanField(controller, "mCrossWindowBlursEnabled")
                    || XposedHelpers.getIntField(controller, "mMaxBlurRadius") != 0) return 0;
            float depth = XposedHelpers.getFloatField(controller, "mDepth");
            if (!(depth > 0f && depth <= 1f)) return 0;
            Object launcher = XposedHelpers.getObjectField(controller, "mLauncher");
            if (!(launcher instanceof android.content.Context)) return 0;
            android.content.Context context = (android.content.Context) launcher;
            android.view.WindowManager manager = context.getSystemService(android.view.WindowManager.class);
            if (manager == null || !manager.isCrossWindowBlurEnabled()) return 0;
            Object scrim = XposedHelpers.callMethod(launcher, "getScrimView");
            if (scrim == null || !Boolean.FALSE.equals(
                    XposedHelpers.callMethod(scrim, "isFullyOpaque"))) return 0;
            float density = context.getResources().getDisplayMetrics().density;
            return Math.round(Math.min(48f, 24f * depth * strength) * density);
        } catch (RuntimeException | LinkageError unavailable) {
            return 0;
        }
    }

    private static final class WallpaperSettings {
        final XSharedPreferences prefs;
        volatile long loaded = -500;
        volatile boolean enabled;
        volatile float zoom = 1f, blur = 1f;
        volatile int duration;
        volatile PathInterpolator curve = new PathInterpolator(0f, 0f, 1f, 1f);
        private float x1, y1, x2 = 1f, y2 = 1f;

        WallpaperSettings(XSharedPreferences prefs) { this.prefs = prefs; }

        synchronized void refresh() {
            long now = SystemClock.elapsedRealtime();
            if (now - loaded < 500) return;
            prefs.reload();
            enabled = prefs.getBoolean("enabled", false);
            zoom = value(prefs, "wall_zoom", 1, 0, 2);
            blur = value(prefs, "wall_blur", 1, 0, 2);
            duration = Math.round(value(prefs, "wall_duration", 0, 0, 950));
            float a = value(prefs, "wx1", 0, 0, 1);
            float b = value(prefs, "wy1", 0, 0, 1);
            float c = value(prefs, "wx2", 1, 0, 1);
            float d = value(prefs, "wy2", 1, 0, 1);
            if (a != x1 || b != y1 || c != x2 || d != y2) {
                curve = new PathInterpolator(a, b, c, d);
                x1 = a;
                y1 = b;
                x2 = c;
                y2 = d;
            }
            loaded = now;
        }
    }

    private static void installWindowFade(ClassLoader loader, XSharedPreferences prefs, String name) {
        Class<?> runner = XposedHelpers.findClassIfExists(name, loader);
        if (runner == null) return;
        XposedBridge.hookAllMethods(runner, "getWindowAlpha", new XC_MethodHook() {
            private PathInterpolator curve;
            private float x1, y1, x2, y2;

            @Override protected void beforeHookedMethod(MethodHookParam p) {
                if (p.args.length != 1 || !(p.args[0] instanceof Float)
                        || !prefs.getBoolean("enabled", false)
                        || !prefs.getBoolean("alpha_enabled", false)) return;
                float progress = (Float) p.args[0];
                float finish = value(prefs, "alpha_end", .85f, .25f, 1);
                float a = value(prefs, "ax1", .2f, 0, 1);
                float b = value(prefs, "ay1", 0, 0, 1);
                float c = value(prefs, "ax2", .65f, 0, 1);
                float d = value(prefs, "ay2", 1, 0, 1);
                if (curve == null || a != x1 || b != y1 || c != x2 || d != y2) {
                    curve = new PathInterpolator(a, b, c, d);
                    x1 = a;
                    y1 = b;
                    x2 = c;
                    y2 = d;
                }
                p.setResult(1f - curve.getInterpolation(Math.max(0, Math.min(1, progress / finish))));
            }
        });
    }

    private static boolean readEnabled(XSharedPreferences prefs, String path) {
        prefs.reload();
        if (!prefs.contains("enabled")) {
            XposedBridge.log("Curvexo: " + path + " settings missing");
            return false;
        }
        boolean enabled = prefs.getBoolean("enabled", false);
        if (!enabled) XposedBridge.log("Curvexo: " + path + " disabled");
        return enabled;
    }

    private static float value(XSharedPreferences prefs, String key, float fallback, float min, float max) {
        float value = prefs.getFloat(key, fallback);
        return Float.isFinite(value) ? Math.max(min, Math.min(max, value)) : fallback;
    }
}
