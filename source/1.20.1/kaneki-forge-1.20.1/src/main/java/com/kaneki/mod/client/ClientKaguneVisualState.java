package com.kaneki.mod.client;

import com.kaneki.mod.ability.KaguneAnimState;
import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class ClientKaguneVisualState {
    public static final class VisualEntry {
        public boolean kaguneActive;
        public boolean enragedActive;
        public KaguneAnimState state = KaguneAnimState.RETRACTED;
        public KaguneAnimState prevStrikeState = null;
        public long prevStrikeStartNs = 0L;
        public long prevStrikeEndNs = 0L;
        public long animStartNs;
        public long animEndNs;
        public boolean hasTarget;
        public Vec3 targetPos = Vec3.ZERO;
        public int actionSeq = 0;

        // High-FPS continuous animation timing
        public final long idleOriginNs = System.nanoTime();

        // Smoothed interpolation state for seamless transitions
        public float smoothedDeploy = 0.0F;
        public float smoothedEnraged = 0.0F;
        public long lastFrameNano = 0L;
    }

    private static final Map<Integer, VisualEntry> STATES = new ConcurrentHashMap<>();

    public static void update(int entityId, boolean kaguneActive, boolean enragedActive,
                              KaguneAnimState state, int durationTicks,
                              boolean hasTarget, double tx, double ty, double tz) {
        long nowNs = System.nanoTime();
        VisualEntry entry = STATES.computeIfAbsent(entityId, id -> new VisualEntry());
        entry.kaguneActive = kaguneActive;
        entry.enragedActive = enragedActive;
        KaguneAnimState incoming = state != null ? state : KaguneAnimState.IDLE;

        boolean holdingAction = entry.state.isActionPriority() && nowNs < entry.animEndNs;

        if (incoming.isActionPriority()) {
            // If rapid-clicking before previous strike returned behind back, carry its trailing return smoothly!
            if (isCombo(entry.state) && isCombo(incoming) && entry.state != incoming && nowNs < entry.animEndNs) {
                entry.prevStrikeState = entry.state;
                entry.prevStrikeStartNs = nowNs;
                entry.prevStrikeEndNs = nowNs + 220_000_000L;
            }
            // Immediately play attack or skill animation; force sequence increment so rapid clicks reset cleanly
            entry.state = incoming;
            long durNs = Math.max(250_000_000L, durationTicks * 50_000_000L);
            entry.animStartNs = nowNs;
            entry.animEndNs = nowNs + durNs;
            entry.actionSeq++;
            entry.hasTarget = hasTarget;
            entry.targetPos = hasTarget ? new Vec3(tx, ty, tz) : Vec3.ZERO;
        } else if (!holdingAction || (!kaguneActive && !enragedActive && incoming == KaguneAnimState.RETRACTED)) {
            // Never clobber an active attack/skill with IDLE/RUN/AIM packets until its duration completes
            entry.state = incoming;
            entry.animStartNs = nowNs;
            entry.animEndNs = 0L;
            entry.hasTarget = hasTarget;
            entry.targetPos = hasTarget ? new Vec3(tx, ty, tz) : Vec3.ZERO;
        }
    }

    private static boolean isCombo(KaguneAnimState st) {
        return st == KaguneAnimState.LMB_COMBO_1
                || st == KaguneAnimState.LMB_COMBO_2
                || st == KaguneAnimState.LMB_COMBO_3
                || st == KaguneAnimState.LMB_COMBO_4;
    }

    public static VisualEntry get(int entityId) {
        return STATES.get(entityId);
    }

    public static void clear() {
        STATES.clear();
        KaguneTentacleRenderer.clearCache();
    }
}
