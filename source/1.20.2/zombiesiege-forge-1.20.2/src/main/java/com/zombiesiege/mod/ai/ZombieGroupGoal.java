package com.zombiesiege.mod.ai;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.phys.AABB;

import javax.annotation.Nullable;
import java.util.EnumSet;
import java.util.List;

/**
 * Keeps zombies moving together in packs and sharing combat targets within their group.
 */
public class ZombieGroupGoal extends Goal {
    private static final double GROUP_SCAN_RADIUS = 24.0;
    private static final double FOLLOW_DISTANCE_SQ = 20.25; // 4.5 blocks
    private static final double TARGET_SHARE_RADIUS = 20.0;

    private final Zombie zombie;
    @Nullable
    private Zombie leader;
    private int scanCooldown;
    private int shareCooldown;
    private int playerCheckCooldown;
    private boolean cachedNearbyPlayer = false;

    public ZombieGroupGoal(Zombie zombie) {
        this.zombie = zombie;
        this.setFlags(EnumSet.of(Flag.MOVE));
        int stagger = Math.abs(zombie.getId());
        this.scanCooldown = stagger % 25;
        this.shareCooldown = stagger % 25;
        this.playerCheckCooldown = stagger % 20;
    }

    private boolean hasNearbyPlayer() {
        if (playerCheckCooldown > 0) {
            playerCheckCooldown--;
            return cachedNearbyPlayer;
        }
        playerCheckCooldown = 20;
        cachedNearbyPlayer = zombie.level().hasNearbyAlivePlayer(zombie.getX(), zombie.getY(), zombie.getZ(), 56.0D);
        return cachedNearbyPlayer;
    }

    @Override
    public boolean canUse() {
        if (zombie.getTarget() != null) {
            shareTargetWithPack(zombie.getTarget());
            return false;
        }

        if (scanCooldown > 0) {
            scanCooldown--;
            return false;
        }
        scanCooldown = 25 + zombie.getRandom().nextInt(15);

        if (!hasNearbyPlayer()) {
            return false;
        }

        Zombie foundLeader = findPackLeader();
        if (foundLeader == null || foundLeader == zombie) {
            return false;
        }

        // Adopt leader's target
        LivingEntity leaderTarget = foundLeader.getTarget();
        if (leaderTarget != null && leaderTarget.isAlive()) {
            zombie.setTarget(leaderTarget);
            return false;
        }

        if (zombie.distanceToSqr(foundLeader) > FOLLOW_DISTANCE_SQ) {
            this.leader = foundLeader;
            return true;
        }
        return false;
    }

    @Override
    public boolean canContinueToUse() {
        if (zombie.getTarget() != null) {
            return false;
        }
        if (leader == null || !leader.isAlive()) {
            return false;
        }
        if (leader.getTarget() != null && leader.getTarget().isAlive()) {
            zombie.setTarget(leader.getTarget());
            return false;
        }
        double distSq = zombie.distanceToSqr(leader);
        return distSq > 10.24 && distSq < GROUP_SCAN_RADIUS * GROUP_SCAN_RADIUS;
    }

    @Override
    public void start() {
        if (leader != null) {
            zombie.getNavigation().moveTo(leader, 1.0);
        }
    }

    @Override
    public void stop() {
        leader = null;
    }

    @Override
    public void tick() {
        if (leader == null) return;
        if (zombie.tickCount % 12 == 0 || zombie.getNavigation().isDone()) {
            zombie.getNavigation().moveTo(leader, 1.0);
        }
    }

    private void shareTargetWithPack(LivingEntity target) {
        if (shareCooldown > 0) {
            shareCooldown--;
            return;
        }
        shareCooldown = 25;
        if (!target.isAlive() || !hasNearbyPlayer()) return;

        AABB box = zombie.getBoundingBox().inflate(TARGET_SHARE_RADIUS);
        List<Zombie> nearby = zombie.level().getEntitiesOfClass(Zombie.class, box,
                other -> other != zombie && other.isAlive() && other.getTarget() == null);
        for (Zombie ally : nearby) {
            ally.setTarget(target);
        }
    }

    @Nullable
    private Zombie findPackLeader() {
        AABB box = zombie.getBoundingBox().inflate(GROUP_SCAN_RADIUS);
        List<Zombie> nearby = zombie.level().getEntitiesOfClass(Zombie.class, box,
                other -> other.isAlive() && other.getType() == zombie.getType());
        Zombie best = zombie;
        for (Zombie candidate : nearby) {
            if (candidate.getId() < best.getId()) {
                best = candidate;
            }
        }
        return best;
    }
}
