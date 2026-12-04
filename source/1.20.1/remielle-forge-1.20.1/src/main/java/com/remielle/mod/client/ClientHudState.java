package com.remielle.mod.client;

public class ClientHudState {
    public static boolean hasFullSet = false;
    public static int passiveCdSec = 0;
    public static float wingSec = 0.0F;
    public static int stepCdSec = 0;
    public static int burstCdSec = 0;
    public static int radianceStacks = 0;
    public static boolean flightActive = false;
    public static boolean dualWielding = false;
    public static boolean holdingBlade = false;
    public static float ownStunSec = 0.0F;
    public static long stunEndMs = 0L;
    public static float stunMaxSec = 0.0F;

    public static void update(boolean hasFullSet, int passiveCdSec, float wingSec, int stepCdSec, int burstCdSec,
                              int radianceStacks, boolean flightActive, boolean dualWielding,
                              boolean holdingBlade, float stunSec, float ownStunSec) {
        ClientHudState.hasFullSet = hasFullSet;
        ClientHudState.passiveCdSec = passiveCdSec;
        ClientHudState.wingSec = wingSec;
        ClientHudState.stepCdSec = stepCdSec;
        ClientHudState.burstCdSec = burstCdSec;
        ClientHudState.radianceStacks = radianceStacks;
        ClientHudState.flightActive = flightActive;
        ClientHudState.dualWielding = dualWielding;
        ClientHudState.holdingBlade = holdingBlade;
        ClientHudState.ownStunSec = ownStunSec;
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
