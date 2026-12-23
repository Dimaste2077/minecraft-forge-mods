package com.kaneki.mod.client;

public class ClientHudState {
    public static boolean hasFullSet = false;
    public static boolean holdingKagune = false;
    public static boolean kaguneActive = false;
    public static float enragedSec = 0.0F;
    public static int rcCells = 0;
    public static int passiveCdSec = 0;
    public static int leapCharges = 2;
    public static int leapMaxCharges = 2;
    public static int leapCdSec = 0;
    public static float leapChainSec = 0.0F;
    public static int entwinedStacks = 0;
    public static boolean hasMarkedTarget = false;
    public static int whipCdSec = 0;
    public static int enragedCdSec = 0;
    public static boolean leapAiming = false;

    public static float stunSec = 0.0F;
    public static float stunMaxSec = 0.0F;
    private static long stunUpdatedAtMs = 0L;

    public static void update(boolean hasFullSet, boolean holdingKagune, boolean kaguneActive,
                              float enragedSec, int rcCells, int passiveCdSec,
                              int leapCharges, int leapMaxCharges, int leapCdSec, float leapChainSec,
                              int entwinedStacks, boolean hasMarkedTarget,
                              int whipCdSec, int enragedCdSec, float stunSec,
                              boolean leapAiming) {
        ClientHudState.hasFullSet = hasFullSet;
        ClientHudState.holdingKagune = holdingKagune;
        ClientHudState.kaguneActive = kaguneActive;
        ClientHudState.enragedSec = enragedSec;
        ClientHudState.rcCells = rcCells;
        ClientHudState.passiveCdSec = passiveCdSec;
        ClientHudState.leapCharges = leapCharges;
        ClientHudState.leapMaxCharges = leapMaxCharges;
        ClientHudState.leapCdSec = leapCdSec;
        ClientHudState.leapChainSec = leapChainSec;
        ClientHudState.entwinedStacks = entwinedStacks;
        ClientHudState.hasMarkedTarget = hasMarkedTarget;
        ClientHudState.whipCdSec = whipCdSec;
        ClientHudState.enragedCdSec = enragedCdSec;
        ClientHudState.leapAiming = leapAiming;

        if (stunSec > 0.05F) {
            if (ClientHudState.stunSec <= 0.05F || stunSec > ClientHudState.stunMaxSec) {
                ClientHudState.stunMaxSec = stunSec;
            }
            ClientHudState.stunSec = stunSec;
            ClientHudState.stunUpdatedAtMs = System.currentTimeMillis();
        } else {
            ClientHudState.stunSec = 0.0F;
            ClientHudState.stunMaxSec = 0.0F;
            ClientHudState.stunUpdatedAtMs = 0L;
        }
    }

    public static float getStunRemainingSec() {
        if (stunSec <= 0.0F || stunUpdatedAtMs == 0L) {
            return 0.0F;
        }
        float elapsed = (System.currentTimeMillis() - stunUpdatedAtMs) / 1000.0F;
        return Math.max(0.0F, stunSec - elapsed);
    }
}
