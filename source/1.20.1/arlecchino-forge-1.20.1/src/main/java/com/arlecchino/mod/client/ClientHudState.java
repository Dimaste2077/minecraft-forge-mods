package com.arlecchino.mod.client;

public class ClientHudState {
    public static boolean hasFullSet = false;
    public static int passiveCdSec = 0;
    public static float masqueSec = 0.0F;
    public static int skillCdSec = 0;
    public static int burstCdSec = 0;
    public static int throwCdSec = 0;
    public static boolean holdingScythe = false;
    public static long stunEndMs = 0L;
    public static float stunMaxSec = 0.0F;

    public static void update(boolean hasFullSet, int passiveCdSec, float masqueSec,
                              int skillCdSec, int burstCdSec, int throwCdSec, boolean holdingScythe,
                              float stunSec) {
        ClientHudState.hasFullSet = hasFullSet;
        ClientHudState.passiveCdSec = passiveCdSec;
        ClientHudState.masqueSec = masqueSec;
        ClientHudState.skillCdSec = skillCdSec;
        ClientHudState.burstCdSec = burstCdSec;
        ClientHudState.throwCdSec = throwCdSec;
        ClientHudState.holdingScythe = holdingScythe;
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
