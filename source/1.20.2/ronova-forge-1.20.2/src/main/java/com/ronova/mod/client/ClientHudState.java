package com.ronova.mod.client;

public class ClientHudState {
    public static boolean hasFullSet = false;
    public static int passiveCdSec = 0;
    public static float shadowSec = 0.0F;
    public static float wingsSec = 0.0F;
    public static int skillCdSec = 0;
    public static int burstCdSec = 0;
    public static int riftCdSec = 0;
    public static boolean holdingRelic = false;
    private static float lastSyncedStunSec = 0.0F;
    private static long lastSyncNano = 0L;

    public static void update(boolean fullSet, int passiveCd, float shadow, float wings,
                              int skillCd, int burstCd, int riftCd, boolean holding, float stunSec) {
        hasFullSet = fullSet;
        passiveCdSec = passiveCd;
        shadowSec = shadow;
        wingsSec = wings;
        skillCdSec = skillCd;
        burstCdSec = burstCd;
        riftCdSec = riftCd;
        holdingRelic = holding;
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
