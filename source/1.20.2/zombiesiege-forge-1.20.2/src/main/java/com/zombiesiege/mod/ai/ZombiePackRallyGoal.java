package com.zombiesiege.mod.ai;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

import java.util.EnumSet;
import java.util.List;

/**
 * Before attacking a hostile entity (3+ pack) or an armored player (larger horde for higher armor),
 * zombies call nearby zombies and gather into a pack before charging together.
 */
public class ZombiePackRallyGoal extends Goal {
    private static final double PACK_RADIUS = 8.5;
    private static final double CALL_RADIUS = 30.0;
    private static final double ACTIVE_PLAYER_RADIUS = 56.0;
    private static final int MAX_RALLY_TICKS = 140; // 7s max wait before attacking with whoever arrived

    private final Zombie zombie;
    private int rallyTicks = 0;
    private LivingEntity ralliedForTarget = null;
    private boolean packUnleashed = false;

    private int canUseScanCooldown = 0;
    private int tickScanCooldown = 0;
    private int playerCheckCooldown = 0;
    private boolean cachedNearbyPlayer = false;
    private int cachedPackCount = 1;
    private int cachedWiderCount = 1;
    private Zombie cachedLeader;

    public ZombiePackRallyGoal(Zombie zombie) {
        this.zombie = zombie;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        int stagger = Math.abs(zombie.getId());
        this.canUseScanCooldown = stagger % 10;
        this.playerCheckCooldown = stagger % 20;
        this.cachedLeader = zombie;
    }

    public static int getRequiredPackSize(LivingEntity target) {
        if (target instanceof Player player) {
            int armor = player.getArmorValue();
            if (armor <= 0) {
                return 1;
            }
            return Mth.clamp(2 + armor / 3, 3, 10);
        }
        if (target instanceof Enemy) {
            return 3;
        }
        return 1;
    }

    private boolean hasNearbyPlayer() {
        if (playerCheckCooldown > 0) {
            playerCheckCooldown--;
            return cachedNearbyPlayer;
        }
        playerCheckCooldown = 20;
        cachedNearbyPlayer = zombie.level().hasNearbyAlivePlayer(
                zombie.getX(), zombie.getY(), zombie.getZ(), ACTIVE_PLAYER_RADIUS);
        return cachedNearbyPlayer;
    }

    @Override
    public boolean canUse() {
        LivingEntity target = zombie.getTarget();
        if (target == null || !target.isAlive() || !hasNearbyPlayer()) {
            resetRally();
            return false;
        }

        if (target != ralliedForTarget) {
            ralliedForTarget = target;
            rallyTicks = 0;
            packUnleashed = false;
            canUseScanCooldown = 0;
        }

        if (packUnleashed) {
            return false;
        }

        int required = getRequiredPackSize(target);
        if (required <= 1) {
            packUnleashed = true;
            return false;
        }

        // Immediate self-defense if hit by target or already at point-blank range
        if (zombie.getLastHurtByMob() == target || zombie.distanceToSqr(target) < 20.25) {
            packUnleashed = true;
            return false;
        }

        if (canUseScanCooldown > 0) {
            canUseScanCooldown--;
            return false;
        }
        canUseScanCooldown = 10 + zombie.getRandom().nextInt(6);

        refreshPackStats();
        if (cachedPackCount >= required || cachedWiderCount <= 1) {
            packUnleashed = true;
            return false;
        }

        return true;
    }

    @Override
    public boolean canContinueToUse() {
        LivingEntity target = zombie.getTarget();
        if (target == null || !target.isAlive() || packUnleashed || !hasNearbyPlayer()) {
            return false;
        }
        if (zombie.getLastHurtByMob() == target || zombie.distanceToSqr(target) < 20.25) {
            packUnleashed = true;
            return false;
        }

        int required = getRequiredPackSize(target);
        if (cachedPackCount >= required) {
            packUnleashed = true;
            return false;
        }

        if (rallyTicks >= MAX_RALLY_TICKS) {
            packUnleashed = true;
            return false;
        }

        if (cachedPackCount >= cachedWiderCount && rallyTicks >= 30) {
            packUnleashed = true;
            return false;
        }

        return true;
    }

    @Override
    public void start() {
        rallyTicks = 0;
        tickScanCooldown = 0;
    }

    @Override
    public void tick() {
        rallyTicks++;
        LivingEntity target = zombie.getTarget();
        if (target == null) return;

        if (tickScanCooldown <= 0) {
            tickScanCooldown = 10;
            refreshPackStatsAndAlert(target);
        } else {
            tickScanCooldown--;
        }

        Zombie leader = (cachedLeader != null && cachedLeader.isAlive()) ? cachedLeader : zombie;
        if (leader != zombie) {
            zombie.getLookControl().setLookAt(leader, 30.0F, 30.0F);
            if (zombie.distanceToSqr(leader) > 9.0) {
                if (zombie.tickCount % 10 == 0 || zombie.getNavigation().isDone()) {
                    zombie.getNavigation().moveTo(leader, 1.15);
                }
            } else {
                zombie.getNavigation().stop();
                zombie.getLookControl().setLookAt(target, 30.0F, 30.0F);
            }
        } else {
            // Leader holds staging ground and watches target while pack gathers
            zombie.getNavigation().stop();
            zombie.getLookControl().setLookAt(target, 30.0F, 30.0F);
        }
    }

    private void resetRally() {
        rallyTicks = 0;
        ralliedForTarget = null;
        packUnleashed = false;
        canUseScanCooldown = 0;
        tickScanCooldown = 0;
    }

    private void refreshPackStats() {
        refreshPackStatsAndAlert(null);
    }

    private void refreshPackStatsAndAlert(LivingEntity targetToShare) {
        List<Zombie> allies = zombie.level().getEntitiesOfClass(Zombie.class,
                zombie.getBoundingBox().inflate(CALL_RADIUS),
                LivingEntity::isAlive);
        double packSq = PACK_RADIUS * PACK_RADIUS;
        int near = 0;
        Zombie best = zombie;
        for (Zombie ally : allies) {
            if (ally.distanceToSqr(zombie) <= packSq) {
                near++;
            }
            if (ally.getId() < best.getId()) {
                best = ally;
            }
            if (targetToShare != null && ally != zombie && ally.getTarget() == null) {
                ally.setTarget(targetToShare);
            }
        }
        cachedPackCount = near;
        cachedWiderCount = allies.size();
        cachedLeader = best;
    }
}
