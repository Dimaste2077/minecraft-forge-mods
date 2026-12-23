package com.arlecchino.mod.entity;

import com.arlecchino.mod.item.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.ArrayList;
import java.util.List;

public class ArlecchinoBossEntity extends Monster implements GeoEntity {
    public static final String TAG_MARK_UNTIL = "arlecchino_boss_mark_until";

    private static final EntityDataAccessor<Integer> DATA_PHASE =
            SynchedEntityData.defineId(ArlecchinoBossEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_BLOCKING =
            SynchedEntityData.defineId(ArlecchinoBossEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_AIRBORNE =
            SynchedEntityData.defineId(ArlecchinoBossEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_ATTACK_STATE =
            SynchedEntityData.defineId(ArlecchinoBossEntity.class, EntityDataSerializers.INT);

    private static final RawAnimation ANIM_IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation ANIM_WALK = RawAnimation.begin().thenLoop("walk");
    private static final RawAnimation ANIM_PHASE = RawAnimation.begin().thenPlay("phase_transition");
    private static final RawAnimation ANIM_DASH_SLASH = RawAnimation.begin().thenPlay("dash_slash");
    private static final RawAnimation ANIM_AIR_SLASH = RawAnimation.begin().thenPlay("air_slash");
    private static final RawAnimation ANIM_THROW_SCYTHE = RawAnimation.begin().thenPlay("throw_scythe");
    private static final RawAnimation ANIM_BLOOD_ULT = RawAnimation.begin().thenPlay("blood_ult");

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

    private static final DustParticleOptions CRIMSON_DUST =
            new DustParticleOptions(new Vector3f(0.92F, 0.06F, 0.16F), 1.7F);
    private static final DustParticleOptions SCARLET_DUST =
            new DustParticleOptions(new Vector3f(1.0F, 0.34F, 0.42F), 1.9F);
    private static final DustParticleOptions DARK_ASH_DUST =
            new DustParticleOptions(new Vector3f(0.10F, 0.02F, 0.05F), 1.6F);

    private enum AttackState {
        NONE,
        PHASE_TRANSITION,
        P1_DASH_SLASH,
        P1_AIR_SLASH,
        P1_THROW_SCYTHE,
        P1_STRING_RING,
        P1_BLOOD_MARK_ULT,
        P2_SKY_DIVE,
        P2_DOUBLE_SCYTHE_CLAW,
        P2_LASER_BEAMS,
        P2_SIX_WINGS_ULT,
        P2_TRIPLE_CLAW_RINGS
    }

    private final ServerBossEvent bossEvent = new ServerBossEvent(
            Component.translatable("entity.arlecchino.arlecchino_boss"),
            BossEvent.BossBarColor.RED,
            BossEvent.BossBarOverlay.NOTCHED_10
    );

    private AttackState attackState = AttackState.NONE;
    private int attackTick = 0;
    private int actionCooldown = 35;
    private int blockTicks = 0;
    private int attackIndex = 0;
    private boolean didPhase1MarkUlt = false;
    private int ticksSinceAttacked = 0;
    private static final int PASSIVE_HEAL_DELAY_TICKS = 600;
    private static final double ARENA_BOSS_RADIUS = 15.5D;
    private static final double ARENA_TARGET_RADIUS = 17.5D;
    private static final double ARENA_MAX_Y_OFFSET = 14.0D;

    private Vec3 anchorPos = Vec3.ZERO;
    private Vec3 beamTargetPos = Vec3.ZERO;
    private final List<Vec3> ringCenters = new ArrayList<>();
    @Nullable
    private BlockPos arenaCenter = null;

    public ArlecchinoBossEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 8670;
        this.setPersistenceRequired();
        this.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.CRIMSON_MOON_SCYTHE.get()));
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 180.0D) // Ender Dragon is 200 HP
                .add(Attributes.MOVEMENT_SPEED, 0.34D)
                .add(Attributes.ATTACK_DAMAGE, 9.0D)
                .add(Attributes.ARMOR, 8.0D)
                .add(Attributes.ARMOR_TOUGHNESS, 4.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.65D)
                .add(Attributes.FOLLOW_RANGE, 44.0D);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_PHASE, 1);
        this.entityData.define(DATA_BLOCKING, false);
        this.entityData.define(DATA_AIRBORNE, false);
        this.entityData.define(DATA_ATTACK_STATE, 0);
    }

    public int getSyncedAttackState() {
        return this.entityData.get(DATA_ATTACK_STATE);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 5, state -> {
            int atk = this.getSyncedAttackState();
            if (atk == AttackState.PHASE_TRANSITION.ordinal()) return state.setAndContinue(ANIM_PHASE);
            if (atk == AttackState.P1_DASH_SLASH.ordinal() || atk == AttackState.P2_DOUBLE_SCYTHE_CLAW.ordinal()) {
                return state.setAndContinue(ANIM_DASH_SLASH);
            }
            if (atk == AttackState.P1_AIR_SLASH.ordinal() || atk == AttackState.P2_SKY_DIVE.ordinal()) {
                return state.setAndContinue(ANIM_AIR_SLASH);
            }
            if (atk == AttackState.P1_THROW_SCYTHE.ordinal()) return state.setAndContinue(ANIM_THROW_SCYTHE);
            if (atk == AttackState.P1_STRING_RING.ordinal() || atk == AttackState.P1_BLOOD_MARK_ULT.ordinal()
                    || atk == AttackState.P2_LASER_BEAMS.ordinal() || atk == AttackState.P2_SIX_WINGS_ULT.ordinal()
                    || atk == AttackState.P2_TRIPLE_CLAW_RINGS.ordinal()) {
                return state.setAndContinue(ANIM_BLOOD_ULT);
            }
            return state.isMoving() ? state.setAndContinue(ANIM_WALK) : state.setAndContinue(ANIM_IDLE);
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }

    public int getPhase() {
        return this.entityData.get(DATA_PHASE);
    }

    public boolean isBlockingStance() {
        return this.entityData.get(DATA_BLOCKING);
    }

    public boolean isAirborneState() {
        return this.entityData.get(DATA_AIRBORNE);
    }

    public void setArenaCenter(BlockPos center) {
        this.arenaCenter = center.immutable();
        this.restrictTo(this.arenaCenter, 15);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.15D, true));
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8D));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 16.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false,
                target -> isWithinArena(target.position())));
    }

    @Override
    public void setTarget(@Nullable LivingEntity target) {
        if (target != null && !isWithinArena(target.position())) {
            target = null;
        }
        super.setTarget(target);
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                        MobSpawnType reason, @Nullable SpawnGroupData spawnData,
                                        @Nullable CompoundTag tag) {
        SpawnGroupData data = super.finalizeSpawn(level, difficulty, reason, spawnData, tag);
        this.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.CRIMSON_MOON_SCYTHE.get()));
        this.setPersistenceRequired();
        if (this.arenaCenter == null) {
            this.arenaCenter = this.blockPosition().below().immutable();
        }
        this.restrictTo(this.arenaCenter, 15);
        return data;
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        this.bossEvent.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        this.bossEvent.removePlayer(player);
    }

    @Override
    public void setCustomName(@Nullable Component name) {
        super.setCustomName(name);
        if (name != null) {
            this.bossEvent.setName(name);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!this.level().isClientSide && source.getEntity() != null) {
            this.ticksSinceAttacked = 0;
        }
        if (source.is(DamageTypes.IN_FIRE) || source.is(DamageTypes.ON_FIRE)
                || source.is(DamageTypes.LAVA) || source.is(DamageTypes.HOT_FLOOR)) {
            return false;
        }
        if (this.attackState == AttackState.PHASE_TRANSITION && !source.is(DamageTypes.GENERIC_KILL)) {
            return false;
        }
        if (this.isBlockingStance() && !source.is(DamageTypes.GENERIC_KILL)) {
            amount *= 0.35F;
            if (this.level() instanceof ServerLevel sl) {
                sl.playSound(null, this.blockPosition(), SoundEvents.SHIELD_BLOCK,
                        SoundSource.HOSTILE, 0.9F, 1.25F);
                sl.sendParticles(SCARLET_DUST, this.getX(), this.getY() + 1.1, this.getZ(),
                        8, 0.35, 0.4, 0.35, 0.0);
            }
        }
        boolean damaged = super.hurt(source, amount);
        if (damaged && !this.level().isClientSide) {
            this.ticksSinceAttacked = 0;
        }
        return damaged;
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        // 100% guaranteed Boss Key drop
        this.spawnAtLocation(new ItemStack(ModItems.CRIMSON_MOON_KEY.get(), 1));
        int ashCount = 3 + this.random.nextInt(4);
        this.spawnAtLocation(new ItemStack(ModItems.CRIMSON_MOON_ASH.get(), ashCount));
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide) {
            return;
        }

        if (this.getMainHandItem().isEmpty()) {
            this.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.CRIMSON_MOON_SCYTHE.get()));
        }

        this.bossEvent.setProgress(this.getHealth() / this.getMaxHealth());

        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }

        if (this.isAlive()) {
            this.ticksSinceAttacked++;
            if (this.ticksSinceAttacked >= PASSIVE_HEAL_DELAY_TICKS && this.getHealth() < this.getMaxHealth()) {
                if (this.tickCount % 10 == 0) {
                    this.heal(2.0F);
                    this.bossEvent.setProgress(this.getHealth() / this.getMaxHealth());
                    level.sendParticles(ParticleTypes.HEART,
                            this.getX(), this.getY() + 1.9, this.getZ(),
                            2, 0.35, 0.25, 0.35, 0.0);
                }
            }
        }

        // Ambient Phase 2 Balemoon flame embers
        if (getPhase() == 2 && this.tickCount % 3 == 0) {
            double a = (this.tickCount * 0.25) % (Math.PI * 2);
            level.sendParticles(CRIMSON_DUST,
                    this.getX() + Math.cos(a) * 0.7, this.getY() + 1.15, this.getZ() + Math.sin(a) * 0.7,
                    1, 0.1, 0.25, 0.1, 0);
            if (this.tickCount % 6 == 0) {
                level.sendParticles(ParticleTypes.FLAME,
                        this.getX(), this.getY() + 1.1, this.getZ(), 1, 0.25, 0.35, 0.25, 0.01);
            }
        }

        // Trigger Phase 2 at 50% HP
        if (getPhase() == 1 && this.getHealth() <= this.getMaxHealth() * 0.5F && this.isAlive()) {
            startPhaseTransition(level);
            enforceArenaBounds();
            return;
        }

        if (this.blockTicks > 0) {
            this.blockTicks--;
            if (this.blockTicks == 0) {
                this.entityData.set(DATA_BLOCKING, false);
            }
        }

        LivingEntity target = this.getTarget();
        if (target != null && !isWithinArena(target.position())) {
            this.setTarget(null);
            target = null;
        }
        if (target == null || !target.isAlive()) {
            if (this.attackState != AttackState.NONE && this.attackState != AttackState.PHASE_TRANSITION) {
                endAttack();
            }
            if (this.arenaCenter != null) {
                double cx = this.arenaCenter.getX() + 0.5D;
                double cz = this.arenaCenter.getZ() + 0.5D;
                double dx = this.getX() - cx;
                double dz = this.getZ() - cz;
                if (dx * dx + dz * dz > 100.0D && !this.getNavigation().isInProgress()) {
                    this.getNavigation().moveTo(cx, this.arenaCenter.getY() + 1.0D, cz, 1.0D);
                }
            }
            enforceArenaBounds();
            return;
        }

        this.getLookControl().setLookAt(target, 30.0F, 30.0F);

        if (this.attackState != AttackState.NONE) {
            tickCurrentAttack(level, target);
            enforceArenaBounds();
            return;
        }

        if (this.actionCooldown > 0) {
            this.actionCooldown--;
            enforceArenaBounds();
            return;
        }

        chooseNextAttack(level, target);
        enforceArenaBounds();
    }

    private void startPhaseTransition(ServerLevel level) {
        this.entityData.set(DATA_PHASE, 2);
        this.bossEvent.setName(Component.translatable("entity.arlecchino.arlecchino_boss.phase2"));
        this.attackState = AttackState.PHASE_TRANSITION;
        this.entityData.set(DATA_ATTACK_STATE, AttackState.PHASE_TRANSITION.ordinal());
        this.attackTick = 0;
        this.entityData.set(DATA_BLOCKING, false);
        this.entityData.set(DATA_AIRBORNE, true);
        this.setNoGravity(true);
        this.setDeltaMovement(0, 0.42, 0);
        level.playSound(null, this.blockPosition(), SoundEvents.WITHER_SPAWN,
                SoundSource.HOSTILE, 1.1F, 0.8F);
    }

    private void chooseNextAttack(ServerLevel level, LivingEntity target) {
        this.attackTick = 0;
        this.ringCenters.clear();

        if (getPhase() == 1) {
            if (!this.didPhase1MarkUlt && this.getHealth() <= this.getMaxHealth() * 0.78F) {
                this.didPhase1MarkUlt = true;
                this.attackState = AttackState.P1_BLOOD_MARK_ULT;
                this.entityData.set(DATA_ATTACK_STATE, this.attackState.ordinal());
                return;
            }
            int choice = this.attackIndex % 4;
            this.attackIndex++;
            this.attackState = switch (choice) {
                case 0 -> AttackState.P1_DASH_SLASH;
                case 1 -> AttackState.P1_STRING_RING;
                case 2 -> AttackState.P1_AIR_SLASH;
                default -> AttackState.P1_THROW_SCYTHE;
            };
        } else {
            int choice = this.attackIndex % 5;
            this.attackIndex++;
            this.attackState = switch (choice) {
                case 0 -> AttackState.P2_SKY_DIVE;
                case 1 -> AttackState.P2_LASER_BEAMS;
                case 2 -> AttackState.P2_DOUBLE_SCYTHE_CLAW;
                case 3 -> AttackState.P2_TRIPLE_CLAW_RINGS;
                default -> AttackState.P2_SIX_WINGS_ULT;
            };
        }
        this.entityData.set(DATA_ATTACK_STATE, this.attackState.ordinal());
    }

    private void endAttack() {
        this.attackState = AttackState.NONE;
        this.entityData.set(DATA_ATTACK_STATE, 0);
        this.attackTick = 0;
        this.entityData.set(DATA_AIRBORNE, false);
        this.setNoGravity(false);
        this.actionCooldown = getPhase() == 1 ? 26 : 18;
    }

    private void tickCurrentAttack(ServerLevel level, LivingEntity target) {
        this.attackTick++;
        switch (this.attackState) {
            case PHASE_TRANSITION -> tickPhaseTransition(level);
            case P1_DASH_SLASH -> tickP1DashSlash(level, target);
            case P1_AIR_SLASH -> tickP1AirSlash(level, target);
            case P1_THROW_SCYTHE -> tickP1ThrowScythe(level, target);
            case P1_STRING_RING -> tickP1StringRing(level);
            case P1_BLOOD_MARK_ULT -> tickP1BloodMarkUlt(level, target);
            case P2_SKY_DIVE -> tickP2SkyDive(level, target);
            case P2_DOUBLE_SCYTHE_CLAW -> tickP2DoubleScytheClaw(level, target);
            case P2_LASER_BEAMS -> tickP2LaserBeams(level, target);
            case P2_SIX_WINGS_ULT -> tickP2SixWingsUlt(level, target);
            case P2_TRIPLE_CLAW_RINGS -> tickP2TripleClawRings(level);
            default -> endAttack();
        }
    }

    private void tickPhaseTransition(ServerLevel level) {
        if (this.attackTick < 22) {
            this.setDeltaMovement(0, this.attackTick < 10 ? 0.16 : 0.0, 0);
            if (this.attackTick % 2 == 0) {
                spawnRing(level, this.position().add(0, 0.2, 0), 3.0 + attackTick * 0.18, 22, CRIMSON_DUST);
            }
        } else if (this.attackTick == 22) {
            this.setNoGravity(false);
            this.entityData.set(DATA_AIRBORNE, false);
            Vec3 c = this.position();
            level.sendParticles(ParticleTypes.FLASH, c.x, c.y + 1.0, c.z, 3, 0.3, 0.3, 0.3, 0);
            level.playSound(null, this.blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 1.3F, 0.75F);
            spawnRing(level, c.add(0, 0.4, 0), 7.5, 48, SCARLET_DUST);
            damageNearby(level, c, 7.5, 10.0F, true, 1.1);
            endAttack();
        }
    }

    private void tickP1DashSlash(ServerLevel level, LivingEntity target) {
        if (this.attackTick <= 10) {
            level.sendParticles(CRIMSON_DUST, this.getX(), this.getY() + 1.0, this.getZ(), 4, 0.35, 0.4, 0.35, 0);
        } else if (this.attackTick == 11) {
            Vec3 dir = target.position().subtract(this.position()).normalize();
            this.setDeltaMovement(dir.x * 1.45, 0.2, dir.z * 1.45);
            level.playSound(null, this.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 1.1F, 0.7F);
        } else if (this.attackTick == 17) {
            swingScytheArc(level, target, 4.4, 10.5F, false);
            activateBriefBlock(20);
            endAttack();
        }
    }

    private void tickP1AirSlash(ServerLevel level, LivingEntity target) {
        if (this.attackTick == 1) {
            this.entityData.set(DATA_AIRBORNE, true);
            this.setDeltaMovement(0, 0.68, 0);
            level.playSound(null, this.blockPosition(), SoundEvents.PHANTOM_FLAP, SoundSource.HOSTILE, 1.0F, 0.9F);
        } else if (this.attackTick == 12) {
            Vec3 dir = target.position().subtract(this.position()).normalize();
            this.setDeltaMovement(dir.scale(1.55));
        } else if (this.attackTick == 20) {
            swingScytheArc(level, target, 4.8, 11.5F, false);
            this.entityData.set(DATA_AIRBORNE, false);
            endAttack();
        }
    }

    private void tickP1ThrowScythe(ServerLevel level, LivingEntity target) {
        if (this.attackTick == 8) {
            throwBossScytheAt(level, target, 1.85F);
            endAttack();
        }
    }

    private void tickP1StringRing(ServerLevel level) {
        if (this.attackTick == 1) {
            this.anchorPos = this.position();
            level.playSound(null, this.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 0.9F, 0.6F);
        }
        if (this.attackTick < 28 && this.attackTick % 3 == 0) {
            spawnRing(level, this.anchorPos.add(0, 0.15, 0), 5.2, 32, CRIMSON_DUST);
            spawnRing(level, this.anchorPos.add(0, 0.2, 0), 2.6, 18, SCARLET_DUST);
        } else if (this.attackTick == 28) {
            level.playSound(null, BlockPos.containing(this.anchorPos), SoundEvents.GENERIC_EXPLODE,
                    SoundSource.HOSTILE, 1.1F, 1.1F);
            level.sendParticles(ParticleTypes.FLAME, this.anchorPos.x, this.anchorPos.y + 0.5, this.anchorPos.z,
                    45, 2.5, 0.8, 2.5, 0.08);
            damageNearby(level, this.anchorPos, 5.4, 12.0F, false, 0.85);
            endAttack();
        }
    }

    private void tickP1BloodMarkUlt(ServerLevel level, LivingEntity target) {
        if (this.attackTick == 1) {
            this.anchorPos = clampHorizontalToArena(target.position(), ARENA_BOSS_RADIUS);
            spawnRing(level, this.anchorPos.add(0, 0.15, 0), 6.0, 36, SCARLET_DUST);
            level.playSound(null, this.blockPosition(), SoundEvents.WITHER_SHOOT, SoundSource.HOSTILE, 1.0F, 0.7F);
        } else if (this.attackTick == 22) {
            Vec3 c = this.position().add(0, 1.0, 0);
            level.sendParticles(ParticleTypes.FLASH, c.x, c.y, c.z, 2, 0.2, 0.2, 0.2, 0);
            damageNearby(level, this.anchorPos, 6.2, 11.0F, true, 0.9);
            activateBriefBlock(32);
            endAttack();
        }
    }

    private void tickP2SkyDive(ServerLevel level, LivingEntity target) {
        if (this.attackTick == 1) {
            this.entityData.set(DATA_AIRBORNE, true);
            this.setNoGravity(true);
            this.anchorPos = findGroundPos(level, clampHorizontalToArena(target.position(), ARENA_BOSS_RADIUS - 0.5D));
            Vec3 hover = clampHorizontalToArena(this.anchorPos, ARENA_BOSS_RADIUS - 0.5D).add(0, 7.5, 0);
            this.teleportTo(hover.x, hover.y, hover.z);
            this.setDeltaMovement(Vec3.ZERO);
            level.playSound(null, this.blockPosition(), SoundEvents.ENDER_DRAGON_FLAP, SoundSource.HOSTILE, 1.0F, 1.2F);
        } else if (this.attackTick < 28) {
            this.setDeltaMovement(Vec3.ZERO);
            if (this.attackTick < 16) {
                this.anchorPos = this.anchorPos.lerp(findGroundPos(level, clampHorizontalToArena(target.position(), ARENA_BOSS_RADIUS - 0.5D)), 0.35);
            }
            if (this.attackTick % 2 == 0) {
                spawnRing(level, this.anchorPos.add(0, 0.15, 0), 5.2, 34, SCARLET_DUST);
            }
        } else if (this.attackTick == 28) {
            Vec3 dir = this.anchorPos.subtract(this.position());
            this.setDeltaMovement(dir.normalize().scale(2.2));
        } else if (this.attackTick >= 33) {
            Vec3 divePos = clampHorizontalToArena(this.anchorPos, ARENA_BOSS_RADIUS - 0.5D);
            this.teleportTo(divePos.x, divePos.y + 0.1, divePos.z);
            this.setNoGravity(false);
            this.entityData.set(DATA_AIRBORNE, false);
            level.sendParticles(ParticleTypes.FLASH, divePos.x, divePos.y + 1.0, divePos.z, 2, 0.2, 0.2, 0.2, 0);
            level.sendParticles(ParticleTypes.FLAME, divePos.x, divePos.y + 0.4, divePos.z, 55, 2.2, 1.1, 2.2, 0.1);
            spawnRing(level, divePos.add(0, 0.4, 0), 5.4, 40, CRIMSON_DUST);
            level.playSound(null, BlockPos.containing(divePos), SoundEvents.GENERIC_EXPLODE,
                    SoundSource.HOSTILE, 1.4F, 0.75F);
            damageNearby(level, divePos, 5.4, 15.5F, true, 1.0);
            endAttack();
        }
    }

    private void tickP2DoubleScytheClaw(ServerLevel level, LivingEntity target) {
        if (this.attackTick == 6 || this.attackTick == 15) {
            throwBossScytheAt(level, target, 2.05F);
        } else if (this.attackTick == 24) {
            Vec3 dir = target.position().subtract(this.position()).normalize();
            this.setDeltaMovement(dir.x * 1.65, 0.18, dir.z * 1.65);
            level.playSound(null, this.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 1.2F, 0.65F);
        } else if (this.attackTick == 30) {
            swingScytheArc(level, target, 5.0, 12.5F, true);
            endAttack();
        }
    }

    private void tickP2LaserBeams(ServerLevel level, LivingEntity target) {
        if (this.attackTick == 1) {
            this.entityData.set(DATA_AIRBORNE, true);
            this.setNoGravity(true);
            Vec3 away = this.position().subtract(target.position());
            Vec3 hor = new Vec3(away.x, 0, away.z);
            if (hor.lengthSqr() < 0.01) hor = new Vec3(1, 0, 0);
            Vec3 edgeTarget = clampHorizontalToArena(target.position().add(hor.normalize().scale(11.0)), ARENA_BOSS_RADIUS - 0.5D);
            Vec3 edge = findGroundPos(level, edgeTarget).add(0, 3.0, 0);
            this.teleportTo(edge.x, edge.y, edge.z);
            this.setDeltaMovement(Vec3.ZERO);
        }

        int stepInCycle = (this.attackTick - 1) % 20;
        if (stepInCycle == 0) {
            this.beamTargetPos = target.position().add(0, 1.0, 0);
        }
        Vec3 start = this.getEyePosition();
        Vec3 dir = this.beamTargetPos.subtract(start).normalize();
        if (stepInCycle < 11) {
            // Aim telegraph line
            spawnBeam(level, start, dir, 20.0, 1.25, DARK_ASH_DUST);
        } else if (stepInCycle == 11) {
            // Fire piercing Balemoon ray
            level.playSound(null, this.blockPosition(), SoundEvents.TRIDENT_THUNDER, SoundSource.HOSTILE, 1.1F, 1.4F);
            spawnBeam(level, start, dir, 20.0, 0.65, SCARLET_DUST);
            spawnBeam(level, start, dir, 20.0, 0.85, CRIMSON_DUST);
            damageAlongLine(level, start, dir, 20.0, 1.65, 13.0F, true);
        }

        if (this.attackTick >= 60) {
            this.setNoGravity(false);
            this.entityData.set(DATA_AIRBORNE, false);
            endAttack();
        }
    }

    private void tickP2SixWingsUlt(ServerLevel level, LivingEntity target) {
        if (this.attackTick == 1) {
            this.entityData.set(DATA_AIRBORNE, true);
            this.setNoGravity(true);
            Vec3 groundAnchor = findGroundPos(level, clampHorizontalToArena(target.position(), ARENA_BOSS_RADIUS - 0.5D));
            Vec3 hover = groundAnchor.add(0, 6.8, 0);
            this.teleportTo(hover.x, hover.y, hover.z);
            this.setDeltaMovement(Vec3.ZERO);
            this.anchorPos = groundAnchor;
            this.ringCenters.clear();
            for (int i = 0; i < 6; i++) {
                double a = (2.0 * Math.PI * i) / 6.0;
                Vec3 zp = findGroundPos(level, clampHorizontalToArena(this.anchorPos.add(Math.cos(a) * 7.5, 0, Math.sin(a) * 7.5), ARENA_BOSS_RADIUS));
                this.ringCenters.add(zp);
            }
            level.playSound(null, this.blockPosition(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 1.1F, 1.1F);
        } else if (this.attackTick > 5 && this.attackTick < 40) {
            this.setDeltaMovement(Vec3.ZERO);
            if (this.attackTick % 4 == 0) {
                for (Vec3 zone : this.ringCenters) {
                    spawnRing(level, zone.add(0, 0.15, 0), 3.1, 18, CRIMSON_DUST);
                }
            }
            if (this.attackTick == 20) {
                this.anchorPos = findGroundPos(level, clampHorizontalToArena(target.position(), ARENA_BOSS_RADIUS - 0.5D));
            }
            if (this.attackTick > 22 && this.attackTick % 2 == 0) {
                spawnRing(level, this.anchorPos.add(0, 0.15, 0), 5.0, 30, SCARLET_DUST);
            }
        } else if (this.attackTick == 40) {
            // Detonate the 6 perimeter Balemoon spheres
            level.playSound(null, this.blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 1.4F, 0.8F);
            for (Vec3 zone : this.ringCenters) {
                level.sendParticles(ParticleTypes.FLAME, zone.x, zone.y + 0.5, zone.z, 26, 1.4, 1.2, 1.4, 0.08);
                spawnRing(level, zone.add(0, 0.3, 0), 3.2, 22, SCARLET_DUST);
                damageNearby(level, zone, 3.3, 13.0F, true, 0.8);
            }
        } else if (this.attackTick == 48) {
            // Final dive slam
            Vec3 slamPos = clampHorizontalToArena(this.anchorPos, ARENA_BOSS_RADIUS - 0.5D);
            this.teleportTo(slamPos.x, slamPos.y + 0.1, slamPos.z);
            this.setNoGravity(false);
            this.entityData.set(DATA_AIRBORNE, false);
            level.sendParticles(ParticleTypes.FLASH, slamPos.x, slamPos.y + 1.0, slamPos.z, 2, 0.2, 0.2, 0.2, 0);
            spawnRing(level, slamPos.add(0, 0.4, 0), 5.2, 36, CRIMSON_DUST);
            damageNearby(level, slamPos, 5.2, 15.0F, true, 1.0);
            endAttack();
        }
    }

    private void tickP2TripleClawRings(ServerLevel level) {
        if (this.attackTick == 1) {
            this.anchorPos = findGroundPos(level, this.position());
        }
        if (this.attackTick < 22 && this.attackTick % 3 == 0) {
            spawnRing(level, this.anchorPos.add(0, 0.15, 0), 4.5, 28, CRIMSON_DUST);
        } else if (this.attackTick == 22) {
            spawnRing(level, this.anchorPos.add(0, 0.4, 0), 4.5, 34, SCARLET_DUST);
            level.playSound(null, BlockPos.containing(this.anchorPos), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 1.0F, 1.1F);
            damageNearby(level, this.anchorPos, 4.6, 11.5F, true, 0.7);
        } else if (this.attackTick > 22 && this.attackTick < 44 && this.attackTick % 3 == 0) {
            spawnRing(level, this.anchorPos.add(0, 0.15, 0), 8.8, 42, CRIMSON_DUST);
        } else if (this.attackTick == 44) {
            spawnRing(level, this.anchorPos.add(0, 0.4, 0), 8.8, 48, SCARLET_DUST);
            level.playSound(null, BlockPos.containing(this.anchorPos), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 1.0F, 0.9F);
            damageRingBand(level, this.anchorPos, 4.4, 9.2, 12.0F, true);
        } else if (this.attackTick > 44 && this.attackTick < 64 && this.attackTick % 3 == 0) {
            spawnRing(level, this.anchorPos.add(0, 0.15, 0), 4.5, 28, SCARLET_DUST);
        } else if (this.attackTick == 64) {
            spawnRing(level, this.anchorPos.add(0, 0.4, 0), 4.5, 34, SCARLET_DUST);
            level.playSound(null, BlockPos.containing(this.anchorPos), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 1.1F, 1.0F);
            damageNearby(level, this.anchorPos, 4.6, 13.0F, true, 0.8);
            endAttack();
        }
    }

    private void activateBriefBlock(int ticks) {
        this.blockTicks = ticks;
        this.entityData.set(DATA_BLOCKING, true);
    }

    private void throwBossScytheAt(ServerLevel level, LivingEntity target, float velocity) {
        ItemStack stack = new ItemStack(ModItems.CRIMSON_MOON_SCYTHE.get());
        ThrownScytheEntity scythe = new ThrownScytheEntity(this, level, stack, true);
        scythe.setPos(this.getX(), this.getEyeY() - 0.15, this.getZ());
        Vec3 dir = target.position().add(0, target.getBbHeight() * 0.5, 0)
                .subtract(scythe.position()).normalize();
        scythe.shoot(dir.x, dir.y, dir.z, velocity, 0.6F);
        level.addFreshEntity(scythe);
        level.playSound(null, this.blockPosition(), SoundEvents.TRIDENT_THROW,
                SoundSource.HOSTILE, 1.0F, 0.78F);
    }

    private void swingScytheArc(ServerLevel level, LivingEntity focus, double radius, float baseDmg, boolean applyMark) {
        Vec3 look = focus.position().subtract(this.position());
        Vec3 hor = new Vec3(look.x, 0, look.z);
        if (hor.lengthSqr() < 0.01) hor = this.getLookAngle();
        hor = hor.normalize();

        Vec3 eye = this.getEyePosition().subtract(0, 0.35, 0);
        for (int i = -6; i <= 6; i++) {
            double rad = Math.toRadians(i * 10.0);
            double cos = Math.cos(rad);
            double sin = Math.sin(rad);
            double rx = hor.x * cos - hor.z * sin;
            double rz = hor.x * sin + hor.z * cos;
            for (double d = 1.4; d <= radius; d += 0.85) {
                Vec3 p = eye.add(rx * d, i * 0.05, rz * d);
                level.sendParticles(CRIMSON_DUST, p.x, p.y, p.z, 1, 0.03, 0.03, 0.03, 0);
                level.sendParticles(ParticleTypes.FLAME, p.x, p.y, p.z, 1, 0.04, 0.04, 0.04, 0.01);
            }
        }
        damageNearby(level, this.position(), radius, baseDmg, applyMark, 0.75);
    }

    private void damageNearby(ServerLevel level, Vec3 center, double radius, float baseDmg, boolean applyMark, double knockback) {
        AABB box = new AABB(center, center).inflate(radius);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box)) {
            if (e == this || !e.isAlive() || e instanceof ArlecchinoBossEntity) continue;
            if (e.position().distanceToSqr(center) > radius * radius) continue;
            hurtTarget(level, e, baseDmg, applyMark, center, knockback);
        }
    }

    private void damageRingBand(ServerLevel level, Vec3 center, double innerR, double outerR, float baseDmg, boolean applyMark) {
        AABB box = new AABB(center, center).inflate(outerR);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box)) {
            if (e == this || !e.isAlive() || e instanceof ArlecchinoBossEntity) continue;
            double distSq = e.position().distanceToSqr(center);
            if (distSq >= innerR * innerR && distSq <= outerR * outerR) {
                hurtTarget(level, e, baseDmg, applyMark, center, 0.6);
            }
        }
    }

    private void damageAlongLine(ServerLevel level, Vec3 start, Vec3 dir, double len, double width, float baseDmg, boolean applyMark) {
        AABB area = new AABB(start, start.add(dir.scale(len))).inflate(width + 1.0);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, area)) {
            if (e == this || !e.isAlive() || e instanceof ArlecchinoBossEntity) continue;
            Vec3 toE = e.position().add(0, e.getBbHeight() * 0.5, 0).subtract(start);
            double proj = toE.dot(dir);
            if (proj < 0 || proj > len) continue;
            Vec3 closest = start.add(dir.scale(proj));
            if (closest.distanceToSqr(e.position().add(0, e.getBbHeight() * 0.5, 0)) <= width * width) {
                hurtTarget(level, e, baseDmg, applyMark, start, 0.9);
            }
        }
    }

    private void hurtTarget(ServerLevel level, LivingEntity target, float baseDmg, boolean applyMark, Vec3 origin, double knockback) {
        long now = level.getGameTime();
        float dmg = baseDmg;
        if (now < target.getPersistentData().getLong(TAG_MARK_UNTIL)) {
            dmg *= 1.35F;
        }
        target.hurt(level.damageSources().mobAttack(this), dmg);
        target.setSecondsOnFire(3);
        if (applyMark) {
            target.getPersistentData().putLong(TAG_MARK_UNTIL, now + 240L); // 12s Blood-Debt Mark
            target.addEffect(new MobEffectInstance(MobEffects.WITHER, 60, 0));
        }
        Vec3 push = target.position().subtract(origin);
        Vec3 hor = new Vec3(push.x, 0, push.z);
        if (hor.lengthSqr() > 0.001) {
            Vec3 kb = hor.normalize().scale(knockback).add(0, 0.28, 0);
            target.setDeltaMovement(target.getDeltaMovement().add(kb));
            target.hurtMarked = true;
        }
    }

    private static Vec3 findGroundPos(ServerLevel level, Vec3 ref) {
        int x = Mth.floor(ref.x);
        int z = Mth.floor(ref.z);
        int topY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        if (Math.abs(topY - ref.y) < 10) {
            return new Vec3(ref.x, topY, ref.z);
        }
        return ref;
    }

    private static void spawnRing(ServerLevel level, Vec3 center, double radius, int points, DustParticleOptions dust) {
        for (int i = 0; i < points; i++) {
            double a = (2.0 * Math.PI * i) / points;
            level.sendParticles(dust, center.x + Math.cos(a) * radius, center.y, center.z + Math.sin(a) * radius,
                    1, 0, 0, 0, 0);
        }
    }

    private static void spawnBeam(ServerLevel level, Vec3 start, Vec3 dir, double len, double step, DustParticleOptions dust) {
        for (double d = 0.8; d <= len; d += step) {
            Vec3 p = start.add(dir.scale(d));
            level.sendParticles(dust, p.x, p.y, p.z, 1, 0.02, 0.02, 0.02, 0);
        }
    }

    private boolean isWithinArena(Vec3 pos) {
        if (this.arenaCenter == null) {
            return true;
        }
        double cx = this.arenaCenter.getX() + 0.5D;
        double cz = this.arenaCenter.getZ() + 0.5D;
        double dx = pos.x - cx;
        double dz = pos.z - cz;
        if (dx * dx + dz * dz > ARENA_TARGET_RADIUS * ARENA_TARGET_RADIUS) {
            return false;
        }
        double cy = this.arenaCenter.getY();
        return pos.y >= cy - 2.5D && pos.y <= cy + ARENA_MAX_Y_OFFSET + 1.0D;
    }

    private Vec3 clampHorizontalToArena(Vec3 pos, double maxRadius) {
        if (this.arenaCenter == null) {
            return pos;
        }
        double cx = this.arenaCenter.getX() + 0.5D;
        double cz = this.arenaCenter.getZ() + 0.5D;
        double dx = pos.x - cx;
        double dz = pos.z - cz;
        double distSq = dx * dx + dz * dz;
        if (distSq <= maxRadius * maxRadius) {
            return pos;
        }
        double dist = Math.sqrt(distSq);
        return new Vec3(cx + (dx / dist) * maxRadius, pos.y, cz + (dz / dist) * maxRadius);
    }

    private void enforceArenaBounds() {
        if (this.arenaCenter == null) {
            this.arenaCenter = this.blockPosition().below().immutable();
            this.restrictTo(this.arenaCenter, 15);
        }
        double cx = this.arenaCenter.getX() + 0.5D;
        double cy = this.arenaCenter.getY();
        double cz = this.arenaCenter.getZ() + 0.5D;

        double dx = this.getX() - cx;
        double dz = this.getZ() - cz;
        double distSq = dx * dx + dz * dz;
        double y = this.getY();

        boolean outHorizontal = distSq > ARENA_BOSS_RADIUS * ARENA_BOSS_RADIUS;
        boolean outVertical = y < cy - 1.5D || y > cy + ARENA_MAX_Y_OFFSET;

        if (!outHorizontal && !outVertical) {
            return;
        }

        if (distSq > 22.0D * 22.0D || y < cy - 3.0D) {
            this.getNavigation().stop();
            this.setDeltaMovement(Vec3.ZERO);
            this.teleportTo(cx, cy + 1.0D, cz);
            return;
        }

        double newX = this.getX();
        double newZ = this.getZ();
        Vec3 vel = this.getDeltaMovement();

        if (outHorizontal) {
            double dist = Math.sqrt(distSq);
            double nx = dx / dist;
            double nz = dz / dist;
            newX = cx + nx * (ARENA_BOSS_RADIUS - 0.25D);
            newZ = cz + nz * (ARENA_BOSS_RADIUS - 0.25D);
            double outwardDot = vel.x * nx + vel.z * nz;
            if (outwardDot > 0.0D) {
                vel = new Vec3(vel.x - outwardDot * nx, vel.y, vel.z - outwardDot * nz);
            }
            this.getNavigation().stop();
        }

        double newY = y;
        if (y < cy - 1.5D) {
            newY = cy + 1.0D;
            vel = new Vec3(vel.x, Math.max(0.0D, vel.y), vel.z);
        } else if (y > cy + ARENA_MAX_Y_OFFSET) {
            newY = cy + ARENA_MAX_Y_OFFSET;
            vel = new Vec3(vel.x, Math.min(0.0D, vel.y), vel.z);
        }

        this.setDeltaMovement(vel);
        this.teleportTo(newX, newY, newZ);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("BossPhase", getPhase());
        tag.putBoolean("DidP1Mark", this.didPhase1MarkUlt);
        tag.putInt("TicksSinceAttacked", this.ticksSinceAttacked);
        if (this.arenaCenter != null) {
            tag.putInt("ArenaX", this.arenaCenter.getX());
            tag.putInt("ArenaY", this.arenaCenter.getY());
            tag.putInt("ArenaZ", this.arenaCenter.getZ());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        int p = tag.contains("BossPhase") ? tag.getInt("BossPhase") : 1;
        this.entityData.set(DATA_PHASE, Math.max(1, Math.min(2, p)));
        this.didPhase1MarkUlt = tag.getBoolean("DidP1Mark");
        this.ticksSinceAttacked = tag.getInt("TicksSinceAttacked");
        if (tag.contains("ArenaX")) {
            this.arenaCenter = new BlockPos(tag.getInt("ArenaX"), tag.getInt("ArenaY"), tag.getInt("ArenaZ"));
            this.restrictTo(this.arenaCenter, 15);
        }
        if (p == 2) {
            this.bossEvent.setName(Component.translatable("entity.arlecchino.arlecchino_boss.phase2"));
        }
    }
}
