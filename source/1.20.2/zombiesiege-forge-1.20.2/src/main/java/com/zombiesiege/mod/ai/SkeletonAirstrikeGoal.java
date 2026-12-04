package com.zombiesiege.mod.ai;

import com.zombiesiege.mod.entity.ThrownDynamiteEntity;
import com.zombiesiege.mod.item.ModItems;
import com.zombiesiege.mod.sound.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;

import java.util.EnumSet;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Allows rare (5%) artillery skeletons to call in a 5-dynamite aerial bombardment
 * synchronized with the incoming airstrike sound.
 */
public class SkeletonAirstrikeGoal extends Goal {
    private static final int BOMB_COUNT = 5;
    private static final int FIRST_DROP_TICK = 44;
    private static final int DROP_INTERVAL_TICKS = 12;
    private static final int SKELETON_COOLDOWN_TICKS = 280; // 14s per skeleton
    private static final int GLOBAL_MIN_GAP_TICKS = 100;     // 5s global gap per level to prevent lag spikes
    private static final double MIN_TRIGGER_DIST_SQ = 25.0D; // >= 5 blocks away
    private static final double MAX_TRIGGER_DIST_SQ = 784.0D; // <= 28 blocks away

    private static final Map<Level, Long> LAST_STRIKE_TIME = new WeakHashMap<>();

    private final AbstractSkeleton skeleton;
    private int cooldownTicks = 25;
    private int checkCooldown;
    private int activeTicks = 0;
    private int dropIndex = 0;
    private boolean active = false;

    private Vec3 strikeOrigin = Vec3.ZERO;
    private double runDirX = 1.0D;
    private double runDirZ = 0.0D;

    public SkeletonAirstrikeGoal(AbstractSkeleton skeleton) {
        this.skeleton = skeleton;
        this.setFlags(EnumSet.noneOf(Goal.Flag.class));
        this.checkCooldown = Math.abs(skeleton.getId()) % 15;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return this.active;
    }

    @Override
    public boolean canUse() {
        if (this.active) {
            return true;
        }
        if (this.cooldownTicks > 0) {
            this.cooldownTicks--;
            return false;
        }
        if (this.checkCooldown > 0) {
            this.checkCooldown--;
            return false;
        }
        this.checkCooldown = 15;

        LivingEntity target = this.skeleton.getTarget();
        if (target == null || !target.isAlive() || !(target instanceof Player)) {
            return false;
        }

        double distSq = this.skeleton.distanceToSqr(target);
        if (distSq < MIN_TRIGGER_DIST_SQ || distSq > MAX_TRIGGER_DIST_SQ) {
            return false;
        }
        if (!this.skeleton.getSensing().hasLineOfSight(target)) {
            return false;
        }

        Level level = this.skeleton.level();
        long now = level.getGameTime();
        Long lastStrike = LAST_STRIKE_TIME.get(level);
        return lastStrike == null || (now - lastStrike) >= GLOBAL_MIN_GAP_TICKS;
    }

    @Override
    public boolean canContinueToUse() {
        return this.active && this.skeleton.isAlive() && this.dropIndex < BOMB_COUNT;
    }

    @Override
    public void start() {
        LivingEntity target = this.skeleton.getTarget();
        if (target == null || !target.isAlive()) {
            this.active = false;
            return;
        }

        Level level = this.skeleton.level();
        LAST_STRIKE_TIME.put(level, level.getGameTime());

        this.active = true;
        this.activeTicks = 0;
        this.dropIndex = 0;
        this.strikeOrigin = target.position();

        double dx = target.getX() - this.skeleton.getX();
        double dz = target.getZ() - this.skeleton.getZ();
        double len = Math.hypot(dx, dz);
        if (len > 0.1D) {
            this.runDirX = dx / len;
            this.runDirZ = dz / len;
        } else {
            double angle = this.skeleton.getRandom().nextDouble() * Math.PI * 2.0D;
            this.runDirX = Math.cos(angle);
            this.runDirZ = Math.sin(angle);
        }

        level.playSound(null, this.strikeOrigin.x, this.strikeOrigin.y, this.strikeOrigin.z,
                ModSounds.AIRSTRIKE.get(), SoundSource.HOSTILE, 2.5F, 1.0F);

        if (level instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE,
                    this.skeleton.getX(), this.skeleton.getEyeY() + 0.3D, this.skeleton.getZ(),
                    4, 0.15D, 0.25D, 0.15D, 0.04D);
        }
    }

    @Override
    public void stop() {
        this.active = false;
        this.activeTicks = 0;
        this.dropIndex = 0;
        this.cooldownTicks = SKELETON_COOLDOWN_TICKS;
    }

    @Override
    public void tick() {
        if (!this.active) {
            return;
        }

        int scheduledTick = FIRST_DROP_TICK + this.dropIndex * DROP_INTERVAL_TICKS;
        if (this.activeTicks >= scheduledTick && this.dropIndex < BOMB_COUNT) {
            dropBomb(this.dropIndex);
            this.dropIndex++;
        }

        this.activeTicks++;
        if (this.dropIndex >= BOMB_COUNT) {
            this.active = false;
        }
    }

    private void dropBomb(int index) {
        Level level = this.skeleton.level();
        double along = (index - 2) * 1.8D;
        double side = (this.skeleton.getRandom().nextDouble() - 0.5D) * 1.8D;

        double bx = this.strikeOrigin.x + this.runDirX * along - this.runDirZ * side;
        double bz = this.strikeOrigin.z + this.runDirZ * along + this.runDirX * side;
        double spawnY = findClearAirHeight(level, bx, this.strikeOrigin.y, bz);

        ThrownDynamiteEntity dynamite = new ThrownDynamiteEntity(level, this.skeleton);
        dynamite.setItem(new ItemStack(ModItems.DYNAMITE.get()));
        dynamite.setPos(bx, spawnY, bz);
        dynamite.setDeltaMovement(0.0D, -0.35D, 0.0D);
        level.addFreshEntity(dynamite);
    }

    private static double findClearAirHeight(Level level, double x, double baseY, double z) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int ix = (int) Math.floor(x);
        int iz = (int) Math.floor(z);
        int startY = (int) Math.floor(baseY) + 2;
        int clearUp = 2;

        for (int dy = 3; dy <= 18; dy++) {
            pos.set(ix, startY + dy - 2, iz);
            BlockState state = level.getBlockState(pos);
            if (!state.isAir() && state.getCollisionShape(level, pos) != Shapes.empty()) {
                break;
            }
            clearUp = dy;
        }
        return baseY + Math.max(4, clearUp - 1);
    }
}
