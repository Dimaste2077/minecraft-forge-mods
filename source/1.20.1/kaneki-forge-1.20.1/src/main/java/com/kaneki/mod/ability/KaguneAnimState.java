package com.kaneki.mod.ability;

/**
 * Shared 3D animation state machine for Kaneki's Rinkaku Kagune tentacles.
 * Synchronized across tracking clients via KaguneVisualSyncPacket.
 */
public enum KaguneAnimState {
    RETRACTED(false, false),
    DEPLOY(false, true),
    RETRACT(false, true),
    IDLE(false, false),
    LMB_COMBO_1(false, true),
    LMB_COMBO_2(false, true),
    LMB_COMBO_3(false, true),
    LMB_COMBO_4(false, true),
    LEAP_AIM(true, false),
    LEAP_GRAPPLE(true, true),
    LEAP_GRAB_ATTACK(true, true),
    WHIP_SWEEP(false, true),
    ENRAGED_TRANSFORM(false, true),
    ENRAGED_IDLE(false, false),
    PASSIVE_BURST(false, true);

    private final boolean usesTargetPos;
    private final boolean actionPriority;

    KaguneAnimState(boolean usesTargetPos, boolean actionPriority) {
        this.usesTargetPos = usesTargetPos;
        this.actionPriority = actionPriority;
    }

    public boolean usesTargetPos() {
        return this.usesTargetPos;
    }

    public boolean isActionPriority() {
        return this.actionPriority;
    }

    public static KaguneAnimState fromOrdinal(int ordinal) {
        KaguneAnimState[] vals = values();
        if (ordinal < 0 || ordinal >= vals.length) {
            return IDLE;
        }
        return vals[ordinal];
    }
}
