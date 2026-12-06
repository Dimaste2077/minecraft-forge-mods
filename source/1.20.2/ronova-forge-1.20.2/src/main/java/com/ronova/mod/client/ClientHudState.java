package com.ronova.mod.client;

public class ClientHudState {
    public static boolean hasFullSet = false;
    public static int denialCdSec = 0;
    public static float shadowSec = 0.0F;
    public static float wingsSec = 0.0F;
    public static int skillCdSec = 0;
    public static int burstCdSec = 0;
    public static int riftCdSec = 0;
    private static float lastSyncedStunSec = 0.0F;
    private static long lastSyncNano = 0L;

    public static void update(boolean fullSet, int denialCd, float shadow, float wings,
                              int skillCd, int burstCd, int riftCd, float stunSec) {
        hasFullSet = fullSet;
        denialCdSec = denialCd;
        shadowSec = shadow;
        wingsSec = wings;
        skillCdSec = skillCd;
        burstCdSec = burstCd;
        riftCdSec = riftCd;
        lastSyncedStunSec = Math.max(0.0F, stunSec);
        lastSyncNano = System.nanoTime();
    }

    public static float getStunRemainingSec() {
        if (lastSyncedStunSec <= 0.0F) {
            return 0.0F;
        }
        float elapsed = (System.nanoTime() - lastSyncNano) / 1_000_000_000.0F;
        return Math.max(0.0F, lastSyncedStunSec - elapsed);
    }
}
