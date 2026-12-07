package com.carrot123.until_eternity.entity;

public final class OcureamGuard {
    private static final ThreadLocal<Integer> BYPASS = ThreadLocal.withInitial(() -> 0);

    private OcureamGuard() {
    }

    public static boolean isBypassed() {
        return BYPASS.get() > 0;
    }

    public static void pushBypass() {
        BYPASS.set(BYPASS.get() + 1);
    }

    public static void popBypass() {
        int depth = BYPASS.get() - 1;
        if (depth <= 0) {
            BYPASS.remove();
        } else {
            BYPASS.set(depth);
        }
    }
}
