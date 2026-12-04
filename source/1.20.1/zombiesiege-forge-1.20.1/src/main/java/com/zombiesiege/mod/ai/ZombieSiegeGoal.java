package com.zombiesiege.mod.ai;

import com.zombiesiege.mod.block.ModBlocks;
import com.zombiesiege.mod.entity.ThrownDynamiteEntity;
import com.zombiesiege.mod.event.ZombieSiegeEvents;
import com.zombiesiege.mod.item.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;

import javax.annotation.Nullable;
import java.util.EnumSet;

public class ZombieSiegeGoal extends Goal {
    private enum Mode {
        NONE,
        DYNAMITE,
        BREAK,
        PILLAR,
        BRIDGE
    }

    private final Zombie zombie;
    private Mode mode = Mode.NONE;

    @Nullable
    private BlockPos breakingPos;
    private int breakProgress;
    private int breakTime;

    private int placeReadyTick;
    private boolean pillaringJumpActive;
    private int pillarBaseY;

    private int backupTicks;
    private int postThrowPauseTicks;

    private int evalCooldown;
    private int continueEvalCooldown;
    private int pathCheckCooldown;
    private boolean cachedPathReachable = true;
    private int playerCheckCooldown;
    private boolean cachedNearbyPlayer = false;

    private double lastX;
    private double lastZ;
    private int lastCheckTick;
    private int stuckTicks;

    public ZombieSiegeGoal(Zombie zombie) {
        this.zombie = zombie;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        int stagger = Math.abs(zombie.getId());
        this.evalCooldown = stagger % 8;
        this.pathCheckCooldown = stagger % 15;
        this.playerCheckCooldown = stagger % 20;
    }

    private boolean hasDynamite() {
        return zombie.getPersistentData().getInt(ZombieSiegeEvents.TAG_DYNAMITE) > 0;
    }

    private void consumeDynamite() {
        CompoundTag data = zombie.getPersistentData();
        data.putInt(ZombieSiegeEvents.TAG_DYNAMITE, 0);
        if (zombie.getOffhandItem().is(ModItems.DYNAMITE.get())) {
            zombie.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
        }
    }

    private void updateStuckTracker() {
        if (zombie.tickCount - lastCheckTick >= 5) {
            double movedSq = (zombie.getX() - lastX) * (zombie.getX() - lastX)
                    + (zombie.getZ() - lastZ) * (zombie.getZ() - lastZ);
            if (movedSq < 0.04) {
                stuckTicks += 5;
            } else {
                stuckTicks = 0;
            }
            lastX = zombie.getX();
            lastZ = zombie.getZ();
            lastCheckTick = zombie.tickCount;
        }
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
        LivingEntity target = zombie.getTarget();
        if (target == null || !target.isAlive() || !hasNearbyPlayer()) {
            stuckTicks = 0;
            return false;
        }
        if (zombie.distanceToSqr(target) < 3.0 && zombie.hasLineOfSight(target)) {
            stuckTicks = 0;
            return false;
        }

        if (evalCooldown > 0) {
            evalCooldown--;
            return false;
        }
        evalCooldown = 8 + zombie.getRandom().nextInt(5);

        updateStuckTracker();

        Mode chosen = evaluateMode(target);
        if (chosen != Mode.NONE) {
            this.mode = chosen;
            return true;
        }
        return false;
    }

    @Override
    public boolean canContinueToUse() {
        LivingEntity target = zombie.getTarget();
        if (target == null || !target.isAlive() || !hasNearbyPlayer()) {
            return false;
        }
        if (postThrowPauseTicks > 0) {
            return true;
        }
        if (mode == Mode.DYNAMITE && !hasDynamite()) {
            return false;
        }
        if (zombie.distanceToSqr(target) < 2.8 && zombie.hasLineOfSight(target)) {
            return false;
        }
        if (pillaringJumpActive && !zombie.onGround()) {
            return true;
        }
        if (continueEvalCooldown > 0) {
            continueEvalCooldown--;
            return mode != Mode.NONE;
        }
        continueEvalCooldown = 8;
        Mode next = evaluateMode(target);
        this.mode = next;
        return next != Mode.NONE;
    }

    @Override
    public void start() {
        backupTicks = 0;
        postThrowPauseTicks = 0;
        pillaringJumpActive = false;
        continueEvalCooldown = 8;
    }

    @Override
    public void stop() {
        clearBreakProgress();
        mode = Mode.NONE;
        backupTicks = 0;
        postThrowPauseTicks = 0;
        pillaringJumpActive = false;
        continueEvalCooldown = 0;
    }

    private void clearBreakProgress() {
        if (breakingPos != null) {
            zombie.level().destroyBlockProgress(zombie.getId(), breakingPos, -1);
            breakingPos = null;
        }
        breakProgress = 0;
        breakTime = 0;
    }

    private boolean isPathClearToTarget(LivingEntity target) {
        Path path = zombie.getNavigation().getPath();
        if (path != null && path.canReach() && stuckTicks < 15) {
            cachedPathReachable = true;
            return true;
        }
        if (pathCheckCooldown > 0) {
            pathCheckCooldown--;
            return cachedPathReachable && stuckTicks < 15;
        }
        pathCheckCooldown = 14 + zombie.getRandom().nextInt(6);
        Path fresh = zombie.getNavigation().createPath(target, 0);
        cachedPathReachable = fresh != null && fresh.canReach();
        return cachedPathReachable && stuckTicks < 15;
    }

    private Mode evaluateMode(LivingEntity target) {
        boolean pathBlocked = !isPathClearToTarget(target);
        double dist = zombie.distanceTo(target);
        double dy = target.getY() - zombie.getY();
        double horizDist = Math.hypot(target.getX() - zombie.getX(), target.getZ() - zombie.getZ());

        // 1. Bomber zombie: throw 1-time dynamite when blocked by an obstacle within throw range
        if (hasDynamite() && dist <= 15.0 && (pathBlocked || stuckTicks >= 10)) {
            BlockHitResult hit = raycastToTarget(target, 14.0);
            if (hit.getType() == HitResult.Type.BLOCK
                    || isFrontBlockedByZombieUnbreakable(target)
                    || findFrontBreakBlock(target) != null
                    || (dy < -1.5 && horizDist < 3.5 && findDigDownBlock(target) != null)) {
                return Mode.DYNAMITE;
            }
        }

        // If normal navigation can reach target cleanly, let ZombieAttackGoal handle walking
        if (!pathBlocked && !(dy > 1.35 && horizDist < 4.5)) {
            return Mode.NONE;
        }

        // 2. Dig down if target is well below
        if (dy < -1.5 && horizDist < 3.5) {
            BlockPos digPos = findDigDownBlock(target);
            if (digPos != null) {
                return Mode.BREAK;
            }
        }

        // 3. Target above -> pillar up (break overhead blocks first if needed)
        if (dy > 1.25 && (horizDist < 5.0 || pathBlocked)) {
            BlockPos headClear = zombie.blockPosition().above(2);
            if (isBlockingSolid(headClear)) {
                if (canBreakBlock(headClear)) {
                    return Mode.BREAK;
                }
            } else if (canPillarHere()) {
                return Mode.PILLAR;
            }
        }

        // 4. Horizontal wall obstacle -> break (unless Compressed Stone / Obsidian -> try side/pillar over)
        BlockPos frontBreak = findFrontBreakBlock(target);
        if (frontBreak != null) {
            return Mode.BREAK;
        }

        // If front is blocked by Compressed Stone or Obsidian, try pillaring up to climb over it
        if (isFrontBlockedByZombieUnbreakable(target) && canPillarHere()) {
            BlockPos headClear = zombie.blockPosition().above(2);
            if (!isBlockingSolid(headClear) || canBreakBlock(headClear)) {
                return isBlockingSolid(headClear) ? Mode.BREAK : Mode.PILLAR;
            }
        }

        // 5. Horizontal gap/pit -> bridge across
        BlockPos bridgePos = findBridgePos(target);
        if (bridgePos != null && dy >= -1.6 && horizDist > 1.2) {
            return Mode.BRIDGE;
        }

        return Mode.NONE;
    }

    @Override
    public void tick() {
        updateStuckTracker();

        LivingEntity target = zombie.getTarget();
        if (target == null || !target.isAlive()) {
            return;
        }

        if (postThrowPauseTicks > 0) {
            postThrowPauseTicks--;
            return;
        }

        switch (mode) {
            case DYNAMITE -> tickDynamite(target);
            case BREAK -> tickBreak(target);
            case PILLAR -> tickPillar(target);
            case BRIDGE -> tickBridge(target);
            case NONE -> {}
        }
    }

    private void tickDynamite(LivingEntity target) {
        clearBreakProgress();
        if (!hasDynamite()) {
            return;
        }

        BlockHitResult hit = raycastToTarget(target, 14.0);
        Vec3 aimPos = (hit.getType() == HitResult.Type.BLOCK)
                ? hit.getLocation()
                : target.getEyePosition();

        zombie.getLookControl().setLookAt(aimPos.x, aimPos.y, aimPos.z);

        double distToObstacle = aimPos.distanceTo(zombie.getEyePosition());
        if (distToObstacle < 2.6 && backupTicks < 18) {
            backupTicks++;
            zombie.getNavigation().stop();
            zombie.getMoveControl().strafe(-0.85F, 0.0F);
            return;
        }

        Level level = zombie.level();
        ThrownDynamiteEntity dynamite = new ThrownDynamiteEntity(level, zombie);
        dynamite.setItem(new ItemStack(ModItems.DYNAMITE.get()));

        Vec3 origin = dynamite.position();
        double dx = aimPos.x - origin.x;
        double dy = aimPos.y - origin.y;
        double dz = aimPos.z - origin.z;
        double horiz = Math.hypot(dx, dz);

        // Slight upward arc compensation over distance
        dynamite.shoot(dx, dy + horiz * 0.07, dz, 1.05F, 2.0F);
        level.addFreshEntity(dynamite);

        level.playSound(null, zombie.getX(), zombie.getY(), zombie.getZ(),
                SoundEvents.SNOWBALL_THROW, SoundSource.HOSTILE, 0.8F, 0.7F);
        level.playSound(null, zombie.getX(), zombie.getY(), zombie.getZ(),
                SoundEvents.TNT_PRIMED, SoundSource.HOSTILE, 0.8F, 1.1F);

        zombie.swing(InteractionHand.MAIN_HAND);
        consumeDynamite();
        postThrowPauseTicks = 6;
    }

    private void tickBreak(LivingEntity target) {
        BlockPos desired = pickBreakTarget(target);
        if (desired == null || !canBreakBlock(desired)) {
            clearBreakProgress();
            return;
        }

        if (!desired.equals(breakingPos)) {
            clearBreakProgress();
            breakingPos = desired;
            BlockState state = zombie.level().getBlockState(breakingPos);
            float speed = state.getDestroySpeed(zombie.level(), breakingPos);
            breakTime = Mth.clamp((int) Math.ceil(14.0F + speed * 12.0F), 14, 120);
            breakProgress = 0;
        }

        zombie.getNavigation().stop();
        zombie.getLookControl().setLookAt(
                breakingPos.getX() + 0.5,
                breakingPos.getY() + 0.5,
                breakingPos.getZ() + 0.5
        );

        breakProgress++;
        if (breakProgress % 4 == 0) {
            zombie.swing(InteractionHand.MAIN_HAND);
            BlockState state = zombie.level().getBlockState(breakingPos);
            SoundType soundType = state.getSoundType();
            zombie.level().playSound(null, breakingPos, soundType.getHitSound(),
                    SoundSource.BLOCKS, 0.6F, soundType.getPitch() * 0.8F);
        }

        int stage = Math.min(9, (int) ((breakProgress * 10.0F) / Math.max(1, breakTime)));
        zombie.level().destroyBlockProgress(zombie.getId(), breakingPos, stage);

        if (breakProgress >= breakTime) {
            BlockPos toDestroy = breakingPos;
            clearBreakProgress();
            zombie.level().destroyBlock(toDestroy, false, zombie);
            stuckTicks = 0;
        }
    }

    private void tickPillar(LivingEntity target) {
        clearBreakProgress();

        BlockPos zPos = zombie.blockPosition();
        BlockPos headClear = zPos.above(2);
        if (isBlockingSolid(headClear)) {
            if (canBreakBlock(headClear)) {
                mode = Mode.BREAK;
                tickBreak(target);
            }
            return;
        }

        zombie.getLookControl().setLookAt(target.getX(), target.getEyeY(), target.getZ());

        if (zombie.onGround()) {
            pillaringJumpActive = false;
            if (zombie.tickCount < placeReadyTick) {
                return;
            }
            // Gently keep zombie centered over its support column before jumping
            double cx = zPos.getX() + 0.5;
            double cz = zPos.getZ() + 0.5;
            zombie.getMoveControl().setWantedPosition(cx, zombie.getY(), cz, 0.9);
            pillarBaseY = zPos.getY();
            zombie.getJumpControl().jump();
            Vec3 vel = zombie.getDeltaMovement();
            zombie.setDeltaMovement(vel.x * 0.2, 0.46, vel.z * 0.2);
            pillaringJumpActive = true;
        } else if (pillaringJumpActive && zombie.getY() >= pillarBaseY + 0.96) {
            BlockPos placePos = BlockPos.containing(zombie.getX(), pillarBaseY, zombie.getZ());
            if (canPlaceBlockAt(placePos)) {
                placeDirt(placePos);
                placeReadyTick = zombie.tickCount + 6;
                stuckTicks = 0;
            }
            pillaringJumpActive = false;
        }
    }

    private void tickBridge(LivingEntity target) {
        clearBreakProgress();
        zombie.getLookControl().setLookAt(target.getX(), target.getEyeY(), target.getZ());

        BlockPos bridgePos = findBridgePos(target);
        if (bridgePos != null && zombie.tickCount >= placeReadyTick && canPlaceBlockAt(bridgePos)) {
            placeDirt(bridgePos);
            placeReadyTick = zombie.tickCount + 7;
            stuckTicks = 0;
        }
        zombie.getMoveControl().setWantedPosition(target.getX(), target.getY(), target.getZ(), 1.05);
    }

    private void placeDirt(BlockPos pos) {
        Level level = zombie.level();
        BlockState dirt = Blocks.DIRT.defaultBlockState();
        level.setBlock(pos, dirt, 3);
        SoundType soundType = dirt.getSoundType();
        level.playSound(null, pos, soundType.getPlaceSound(), SoundSource.BLOCKS,
                (soundType.getVolume() + 1.0F) / 2.0F, soundType.getPitch() * 0.8F);
        zombie.swing(InteractionHand.MAIN_HAND);
    }

    private BlockHitResult raycastToTarget(LivingEntity target, double maxDist) {
        Vec3 from = zombie.getEyePosition();
        Vec3 to = target.getEyePosition();
        Vec3 diff = to.subtract(from);
        if (diff.length() > maxDist) {
            to = from.add(diff.normalize().scale(maxDist));
        }
        return zombie.level().clip(new ClipContext(
                from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, zombie));
    }

    @Nullable
    private BlockPos pickBreakTarget(LivingEntity target) {
        double dy = target.getY() - zombie.getY();
        double horizDist = Math.hypot(target.getX() - zombie.getX(), target.getZ() - zombie.getZ());

        if (dy < -1.5 && horizDist < 3.5) {
            BlockPos dig = findDigDownBlock(target);
            if (dig != null) return dig;
        }

        if (dy > 1.25 && (horizDist < 5.0 || isFrontBlockedByZombieUnbreakable(target))) {
            BlockPos headClear = zombie.blockPosition().above(2);
            if (isBlockingSolid(headClear) && canBreakBlock(headClear)) {
                return headClear;
            }
        }

        return findFrontBreakBlock(target);
    }

    @Nullable
    private BlockPos findDigDownBlock(LivingEntity target) {
        BlockPos below = zombie.blockPosition().below();
        if (isBlockingSolid(below) && canBreakBlock(below)) {
            return below;
        }
        BlockPos frontFeet = getFrontFeetPos(target);
        if (isBlockingSolid(frontFeet) && canBreakBlock(frontFeet)) {
            return frontFeet;
        }
        BlockPos frontBelow = frontFeet.below();
        if (isBlockingSolid(frontBelow) && canBreakBlock(frontBelow)) {
            return frontBelow;
        }
        return null;
    }

    @Nullable
    private BlockPos findFrontBreakBlock(LivingEntity target) {
        BlockPos frontFeet = getFrontFeetPos(target);
        BlockPos frontHead = frontFeet.above();

        if (isBlockingSolid(frontHead) && canBreakBlock(frontHead)) {
            return frontHead;
        }
        if (isBlockingSolid(frontFeet) && canBreakBlock(frontFeet)) {
            // If it's a 1-block step with open space above, only break if zombie got stuck trying to jump it
            boolean openAbove = !isBlockingSolid(frontHead) && !isBlockingSolid(frontHead.above());
            if (!openAbove || stuckTicks >= 15) {
                return frontFeet;
            }
        }

        // Check slight side-steps (+/- 45 deg) if direct path hit Compressed Stone
        Vec3 dir = getHorizontalDir(target);
        for (double angle : new double[]{Math.PI / 4.0, -Math.PI / 4.0}) {
            double cos = Math.cos(angle);
            double sin = Math.sin(angle);
            double rx = dir.x * cos - dir.z * sin;
            double rz = dir.x * sin + dir.z * cos;
            BlockPos sideFeet = BlockPos.containing(zombie.getX() + rx * 0.95, zombie.getY() + 0.1, zombie.getZ() + rz * 0.95);
            if (!sideFeet.equals(zombie.blockPosition())) {
                BlockPos sideHead = sideFeet.above();
                if (isBlockingSolid(sideHead) && canBreakBlock(sideHead)) return sideHead;
                if (isBlockingSolid(sideFeet) && canBreakBlock(sideFeet)) return sideFeet;
            }
        }

        // Fallback short eye raycast in case zombie is pressed against a block face
        BlockHitResult hit = raycastToTarget(target, 2.5);
        if (hit.getType() == HitResult.Type.BLOCK && canBreakBlock(hit.getBlockPos())) {
            return hit.getBlockPos();
        }
        return null;
    }

    private boolean isFrontBlockedByZombieUnbreakable(LivingEntity target) {
        BlockPos frontFeet = getFrontFeetPos(target);
        BlockPos frontHead = frontFeet.above();
        return isZombieUnbreakable(zombie.level().getBlockState(frontHead))
                || isZombieUnbreakable(zombie.level().getBlockState(frontFeet));
    }

    @Nullable
    private BlockPos findBridgePos(LivingEntity target) {
        BlockPos frontFeet = getFrontFeetPos(target);
        BlockPos frontHead = frontFeet.above();
        BlockPos frontBelow = frontFeet.below();
        if (!isBlockingSolid(frontFeet) && !isBlockingSolid(frontHead) && canPlaceBlockAt(frontBelow)) {
            // Only bridge if there's an actual drop (air/liquid at frontBelow AND frontBelow.below())
            if (canPlaceBlockAt(frontBelow.below()) || !zombie.level().getBlockState(frontBelow).getFluidState().isEmpty()) {
                return frontBelow;
            }
        }
        return null;
    }

    private boolean canPillarHere() {
        BlockPos zPos = zombie.blockPosition();
        return !isBlockingSolid(zPos.above(2)) && (zombie.onGround() || pillaringJumpActive);
    }

    private Vec3 getHorizontalDir(LivingEntity target) {
        double dx = target.getX() - zombie.getX();
        double dz = target.getZ() - zombie.getZ();
        double len = Math.hypot(dx, dz);
        if (len < 1.0E-4) {
            return new Vec3(1, 0, 0);
        }
        return new Vec3(dx / len, 0, dz / len);
    }

    private BlockPos getFrontFeetPos(LivingEntity target) {
        Vec3 dir = getHorizontalDir(target);
        BlockPos zPos = zombie.blockPosition();
        BlockPos candidate = BlockPos.containing(
                zombie.getX() + dir.x * 0.95,
                zombie.getY() + 0.1,
                zombie.getZ() + dir.z * 0.95
        );
        if (candidate.getX() == zPos.getX() && candidate.getZ() == zPos.getZ()) {
            int ox = Math.abs(dir.x) >= Math.abs(dir.z) ? (dir.x >= 0 ? 1 : -1) : 0;
            int oz = Math.abs(dir.z) > Math.abs(dir.x) ? (dir.z >= 0 ? 1 : -1) : 0;
            candidate = zPos.offset(ox, 0, oz);
        }
        return candidate;
    }

    private boolean isBlockingSolid(BlockPos pos) {
        BlockState state = zombie.level().getBlockState(pos);
        if (state.isAir()) return false;
        return state.getCollisionShape(zombie.level(), pos) != Shapes.empty();
    }

    private boolean isZombieUnbreakable(BlockState state) {
        return state.is(ModBlocks.COMPRESSED_STONE.get())
                || state.is(Blocks.OBSIDIAN)
                || state.is(Blocks.CRYING_OBSIDIAN);
    }

    private boolean canBreakBlock(BlockPos pos) {
        Level level = zombie.level();
        BlockState state = level.getBlockState(pos);
        if (state.isAir()) return false;
        if (isZombieUnbreakable(state)) return false;
        if (state.getDestroySpeed(level, pos) < 0.0F) return false;
        if (!state.getFluidState().isEmpty() && state.getCollisionShape(level, pos) == Shapes.empty()) {
            return false;
        }
        return true;
    }

    private boolean canPlaceBlockAt(BlockPos pos) {
        BlockState state = zombie.level().getBlockState(pos);
        return state.isAir() || state.canBeReplaced();
    }
}
