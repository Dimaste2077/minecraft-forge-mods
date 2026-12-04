package com.juggernaut.mod.client;

public class ClientHudState {
    public static boolean hasFullSet = false;
    public static int passiveCdSec = 0;
    public static float furySec = 0.0F;
    public static int furyCdSec = 0;
    public static int wardCdSec = 0;
    public static int omniCdSec = 0;
    public static int critCount = 0;
    public static boolean holdingBlade = false;
    public static float stunSec = 0.0F;
    public static float ownStunSec = 0.0F;

    public static void update(boolean fullSet, int passiveCd, float furyS, int furyCd,
                              int wardCd, int omniCd, int crit, boolean holding,
                              float stunS, float ownStunS) {
        hasFullSet = fullSet;
        passiveCdSec = passiveCd;
        furySec = furyS;
        furyCdSec = furyCd;
        wardCdSec = wardCd;
        omniCdSec = omniCd;
        critCount = crit;
        holdingBlade = holding;
        stunSec = stunS;
        ownStunSec = ownStunS;
    }
}
