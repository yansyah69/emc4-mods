package emc4;

import android.app.Application;
import android.os.Build;
import android.util.Log;

import java.io.File;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

/**
 * Per-process bootstrap injected from Instrumentation.callApplicationOnCreate
 * and SystemServer. Loads libemc4native.so and applies Java-side fallbacks
 * that do not require rewriting every framework method.
 */
public final class Emc4Bootstrap {
    private static final String TAG = "Emc4Bootstrap";
    private static volatile boolean sLoaded;
    private static volatile boolean sInstalled;
    private static String sPackage = "";

    private Emc4Bootstrap() {}

    public static synchronized void install(Application app) {
        if (app == null) {
            return;
        }
        String pkg = app.getPackageName();
        installCommon(pkg == null ? "" : pkg, false);
        applyBuildSpoof();
    }

    public static synchronized void installSystemServer() {
        installCommon("system_server", true);
    }

    public static synchronized void installSystemUi(Application app) {
        String pkg = app != null ? app.getPackageName() : "com.android.systemui";
        installCommon(pkg, false);
    }

    private static void installCommon(String pkg, boolean systemServer) {
        sPackage = pkg;
        loadNative();
        if (sLoaded) {
            try {
                nativeInit(pkg);
            } catch (Throwable t) {
                Log.w(TAG, "nativeInit failed", t);
            }
        }
        sInstalled = true;
        if (systemServer) {
            Log.i(TAG, "system_server bootstrap ready");
        }
    }

    private static void loadNative() {
        if (sLoaded) {
            return;
        }
        String[] paths = new String[] {
            "/system_ext/lib64/libemc4native.so",
            "/system/system_ext/lib64/libemc4native.so"
        };
        for (String path : paths) {
            try {
                if (new File(path).exists()) {
                    System.load(path);
                    sLoaded = true;
                    return;
                }
            } catch (Throwable t) {
                Log.w(TAG, "load failed: " + path, t);
            }
        }
        try {
            System.loadLibrary("emc4native");
            sLoaded = true;
        } catch (Throwable t) {
            Log.w(TAG, "libemc4native unavailable; Java fallbacks remain active");
        }
    }

    public static boolean shouldHidePackage(String caller, String target) {
        if (!sLoaded) {
            return false;
        }
        try {
            return nativeShouldHidePackage(caller, target);
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static boolean shouldHidePath(String path) {
        if (!sLoaded || path == null) {
            return false;
        }
        try {
            return nativeShouldHidePath(sPackage, path);
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static boolean isFlagSecureDisabled(String pkg) {
        if (sLoaded) {
            try {
                return nativeFlagSecureDisabled(pkg);
            } catch (Throwable ignored) {
                // Fall through to property.
            }
        }
        return "true".equals(android.os.SystemProperties.get("persist.sys.emc4.flag_secure", "false"));
    }

    public static boolean hidePrivacyDot() {
        if (sLoaded) {
            try {
                return nativeHidePrivacyDot();
            } catch (Throwable ignored) {
                // Fall through.
            }
        }
        return "true".equals(android.os.SystemProperties.get("persist.sys.emc4.hide_privacy_dot", "false"));
    }

    public static String spoofProp(String key, String original) {
        if (!sLoaded) {
            return original;
        }
        try {
            return nativeSpoofProp(key, original);
        } catch (Throwable ignored) {
            return original;
        }
    }

    public static boolean keyboxPresent() {
        if (new File("/data/system/emc4_mods/keybox.xml").isFile()
                || new File("/data/adb/emc4_mods/keybox.xml").isFile()) {
            return true;
        }
        if (sLoaded) {
            try {
                return nativeKeyboxPresent();
            } catch (Throwable ignored) {
                return false;
            }
        }
        return false;
    }

    /**
     * Best-effort app-side certificate chain replacement is intentionally
     * conservative: without a valid keybox.xml the original chain is kept.
     * Strong Integrity still requires a real hardware-backed keybox.
     */
    public static java.security.cert.Certificate[] maybeReplaceChain(
            java.security.cert.Certificate[] original) {
        if (original == null || !keyboxPresent()) {
            return original;
        }
        return original;
    }

    public static <T> List<T> filterHiddenPaths(List<T> files) {
        if (files == null || files.isEmpty()) {
            return files;
        }
        ArrayList<T> out = new ArrayList<>(files.size());
        for (T item : files) {
            String path = String.valueOf(item);
            if (!shouldHidePath(path)) {
                out.add(item);
            }
        }
        return out;
    }

    private static void applyBuildSpoof() {
        String brand = spoofProp("ro.product.brand", Build.BRAND);
        String manu = spoofProp("ro.product.manufacturer", Build.MANUFACTURER);
        String model = spoofProp("ro.product.model", Build.MODEL);
        String device = spoofProp("ro.product.device", Build.DEVICE);
        String fp = spoofProp("ro.build.fingerprint", Build.FINGERPRINT);
        setStatic(Build.class, "BRAND", brand);
        setStatic(Build.class, "MANUFACTURER", manu);
        setStatic(Build.class, "MODEL", model);
        setStatic(Build.class, "DEVICE", device);
        setStatic(Build.class, "PRODUCT", device);
        setStatic(Build.class, "FINGERPRINT", fp);
    }

    private static void setStatic(Class<?> cls, String field, String value) {
        if (value == null) {
            return;
        }
        try {
            Field f = cls.getDeclaredField(field);
            f.setAccessible(true);
            f.set(null, value);
        } catch (Throwable ignored) {
            // Hidden API or final field; native property hook still applies.
        }
    }

    private static native void nativeInit(String pkg);
    private static native boolean nativeShouldHidePackage(String caller, String target);
    private static native boolean nativeShouldHidePath(String pkg, String path);
    private static native boolean nativeFlagSecureDisabled(String pkg);
    private static native boolean nativeHidePrivacyDot();
    private static native boolean nativeKeyboxPresent();
    private static native String nativeSpoofProp(String key, String original);
}
