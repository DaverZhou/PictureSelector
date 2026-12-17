package com.luck.picture.lib.utils;

import android.os.SystemClock;

import java.util.WeakHashMap;

/**
 * @author：luck
 * @date：2021/12/10 10:07 上午
 * @describe：DoubleUtils
 */
public class DoubleUtils {
    private final static long TIME = 600;

    private static long lastClickTime;
    private static final WeakHashMap<Object, Long> LAUNCH_TIMES = new WeakHashMap<>();

    public static synchronized boolean isFastDoubleClick(Object host) {
        if (host == null) return false;
        long now = SystemClock.elapsedRealtime();
        Long previous = LAUNCH_TIMES.get(host);
        if (previous != null && now - previous < TIME) return true;
        LAUNCH_TIMES.put(host, now);
        return false;
    }

    public static boolean isFastDoubleClick() {
        long time = SystemClock.elapsedRealtime();
        if (time - lastClickTime < TIME) {
            return true;
        }
        lastClickTime = time;
        return false;
    }
}
