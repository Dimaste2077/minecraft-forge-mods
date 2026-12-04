package com.doomslayer.mod.client;

public class ClientHudState {
    public static boolean holdingCrucible = false;
    public static boolean slamming = false;
    public static boolean aiming = false;
    public static boolean dashing = false;
    public static int slamCdSec = 0;
    public static int hookCdSec = 0;
    public static int chargeCdSec = 0;
    public static int furyHitMask = 0;
    public static float furyWindowSec = 0.0F;
    public static float furyActiveSec = 0.0F;
    public static int furyCdSec = 0;
    public static long stunEndMs = 0L;
    public static float stunMaxSec = 0.0F;

    public static void update(boolean holdingCrucible, boolean slamming, boolean aiming, boolean dashing,
                              int slamCdSec, int hookCdSec, int chargeCdSec,
                              int furyHitMask, float furyWindowSec, float furyActiveSec, int furyCdSec,
                              float stunSec) {
        ClientHudState.holdingCrucible = holdingCrucible;
        ClientHudState.slamming = slamming;
        ClientHudState.aiming = aiming;
        ClientHudState.dashing = dashing;
        ClientHudState.slamCdSec = slamCdSec;
        ClientHudState.hookCdSec = hookCdSec;
        ClientHudState.chargeCdSec = chargeCdSec;
        ClientHudState.furyHitMask = furyHitMask;
        ClientHudState.furyWindowSec = furyWindowSec;
        ClientHudState.furyActiveSec = furyActiveSec;
        ClientHudState.furyCdSec = furyCdSec;
        updateStun(stunSec);
    }

    public static void updateStun(float stunSec) {
        if (stunSec <= 0.01F) {
            stunEndMs = 0L;
            stunMaxSec = 0.0F;
            return;
        }
        long nowMs = System.currentTimeMillis();
        long newEndMs = nowMs + Math.round(stunSec * 1000.0F);
        if (stunEndMs <= nowMs || stunSec > stunMaxSec || newEndMs > stunEndMs + 150L) {
            stunMaxSec = Math.max(stunMaxSec, stunSec);
        }
        stunEndMs = newEndMs;
    }

    public static float getStunRemainingSec() {
        if (stunEndMs <= 0L) return 0.0F;
        long rem = stunEndMs - System.currentTimeMillis();
        if (rem <= 0L) {
            stunEndMs = 0L;
            stunMaxSec = 0.0F;
            return 0.0F;
        }
        return rem / 1000.0F;
    }
}
