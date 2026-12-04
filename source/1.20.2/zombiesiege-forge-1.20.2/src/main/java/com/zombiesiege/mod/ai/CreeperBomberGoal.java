package com.zombiesiege.mod.ai;

import com.zombiesiege.mod.entity.ThrownDynamiteEntity;
import com.zombiesiege.mod.item.ModItems;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

public class CreeperBomberGoal extends Goal {
    private static final int THROW_COOLDOWN_TICKS = 70;
    private static final double THROW_RANGE = 15.0D;

    private final Creeper creeper;
    private int throwCooldown = 20;
    private int backupTicks = 0;

    public CreeperBomberGoal(Creeper creeper) {
        this.creeper = creeper;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public boolean canUse() {
        LivingEntity target = creeper.getTarget();
        return target != null && target.isAlive();
    }

    @Override
    public boolean canContinueToUse() {
        LivingEntity target = creeper.getTarget();
        return target != null && target.isAlive();
    }

    @Override
    public void start() {
        this.throwCooldown = 15;
        this.backupTicks = 0;
    }

    @Override
    public void stop() {
        this.creeper.getNavigation().stop();
        this.backupTicks = 0;
    }

    @Override
    public void tick() {
        this.creeper.setSwellDir(-1);

        LivingEntity target = creeper.getTarget();
        if (target == null || !target.isAlive()) {
            return;
        }

        if (this.throwCooldown > 0) {
            this.throwCooldown--;
        }

        this.creeper.getLookControl().setLookAt(target, 30.0F, 30.0F);

        double dist = this.creeper.distanceTo(target);
        boolean hasLos = this.creeper.getSensing().hasLineOfSight(target);

        if (dist < 4.5D && hasLos) {
            this.creeper.getNavigation().stop();
            this.creeper.getMoveControl().strafe(-0.85F, 0.0F);
        } else if (dist > 11.0D || !hasLos) {
            this.creeper.getNavigation().moveTo(target, 1.05D);
        } else {
            this.creeper.getNavigation().stop();
        }

        if (this.throwCooldown > 0 || dist > THROW_RANGE) {
            return;
        }

        BlockHitResult hit = raycastToTarget(target, 14.0D);
        Vec3 aimPos = (hit.getType() == HitResult.Type.BLOCK)
                ? hit.getLocation()
                : target.getEyePosition();

        double distToImpact = aimPos.distanceTo(this.creeper.getEyePosition());
        if (distToImpact < 2.6D && this.backupTicks < 18) {
            this.backupTicks++;
            this.creeper.getNavigation().stop();
            this.creeper.getMoveControl().strafe(-0.85F, 0.0F);
            return;
        }

        this.backupTicks = 0;
        Level level = this.creeper.level();
        ThrownDynamiteEntity dynamite = new ThrownDynamiteEntity(level, this.creeper);
        dynamite.setItem(new ItemStack(ModItems.DYNAMITE.get()));

        Vec3 origin = dynamite.position();
        double dx = aimPos.x - origin.x;
        double dy = aimPos.y - origin.y;
        double dz = aimPos.z - origin.z;
        double horiz = Math.hypot(dx, dz);

        dynamite.shoot(dx, dy + horiz * 0.07D, dz, 1.05F, 2.0F);
        level.addFreshEntity(dynamite);

        level.playSound(null, this.creeper.getX(), this.creeper.getY(), this.creeper.getZ(),
                SoundEvents.SNOWBALL_THROW, SoundSource.HOSTILE, 0.8F, 0.7F);
        level.playSound(null, this.creeper.getX(), this.creeper.getY(), this.creeper.getZ(),
                SoundEvents.TNT_PRIMED, SoundSource.HOSTILE, 0.8F, 1.1F);

        this.throwCooldown = THROW_COOLDOWN_TICKS;
    }

    private BlockHitResult raycastToTarget(LivingEntity target, double maxDist) {
        Vec3 start = this.creeper.getEyePosition();
        Vec3 end = target.getEyePosition();
        if (start.distanceToSqr(end) > maxDist * maxDist) {
            end = start.add(end.subtract(start).normalize().scale(maxDist));
        }
        return this.creeper.level().clip(new ClipContext(
                start,
                end,
                ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE,
                this.creeper
        ));
    }
}
