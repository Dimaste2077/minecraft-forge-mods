package com.zombiesiege.mod.ai;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

public class CreeperLeapGoal extends Goal {
    private final Creeper creeper;
    private boolean hasLeapt = false;

    public CreeperLeapGoal(Creeper creeper) {
        this.creeper = creeper;
        this.setFlags(EnumSet.noneOf(Goal.Flag.class));
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public boolean canUse() {
        if (!creeper.isAlive()) {
            return false;
        }
        if (creeper.getSwellDir() <= 0) {
            if (hasLeapt && creeper.getSwelling(0.0F) <= 0.05F) {
                hasLeapt = false;
            }
            return false;
        }
        return !hasLeapt;
    }

    @Override
    public boolean canContinueToUse() {
        return creeper.isAlive() && creeper.getSwellDir() > 0 && !hasLeapt;
    }

    @Override
    public void tick() {
        if (hasLeapt || creeper.getSwelling(0.0F) < 0.58F || !creeper.onGround()) {
            return;
        }
        LivingEntity target = creeper.getTarget() instanceof Player
                ? creeper.getTarget()
                : creeper.level().getNearestPlayer(creeper, 8.0);
        if (target != null && target.isAlive()) {
            double dx = target.getX() - creeper.getX();
            double dz = target.getZ() - creeper.getZ();
            double horizDist = Math.hypot(dx, dz);
            if (horizDist > 0.1) {
                Vec3 vel = new Vec3((dx / horizDist) * 0.54, 0.42, (dz / horizDist) * 0.54);
                creeper.setDeltaMovement(vel);
                creeper.hurtMarked = true;
                hasLeapt = true;
            }
        }
    }
}
