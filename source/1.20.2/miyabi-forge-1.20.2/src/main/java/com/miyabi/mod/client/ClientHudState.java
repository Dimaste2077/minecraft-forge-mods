package com.miyabi.mod.client;

public class ClientHudState {
    public static boolean hasFullSet = false;
    public static int frostStacks = 0;
    public static boolean deflectActive = false;
    public static float auraSec = 0.0F;
    public static int skillCdSec = 0;
    public static int shimotsukiCdSec = 0;
    public static int burstCdSec = 0;
    public static boolean holdingKatana = false;
    private static float lastSyncedStunSec = 0.0F;
    private static long lastSyncNano = 0L;

    public static void update(boolean fullSet, int frost, boolean deflect, float aura,
                              int skillCd, int shimoCd, int burstCd, boolean holding, float stunSec) {
        hasFullSet = fullSet;
        frostStacks = frost;
        deflectActive = deflect;
        auraSec = aura;
        skillCdSec = skillCd;
        shimotsukiCdSec = shimoCd;
        burstCdSec = burstCd;
        holdingKatana = holding;
        lastSyncedStunSec = Math.max(0.0F, stunSec);
        lastSyncNano = System.nanoTime();
    }

    public static float getStunRemainingSec() {
        if (lastSyncedStunSec <= 0.0F) return 0.0F;
        float elapsed = (System.nanoTime() - lastSyncNano) / 1_000_000_000.0F;
        return Math.max(0.0F, lastSyncedStunSec - elapsed);
    }
}
