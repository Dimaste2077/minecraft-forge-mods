package com.doomslayer.mod.entity;

import com.doomslayer.mod.ability.DoomAbilities;
import com.doomslayer.mod.item.ModItems;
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
import net.minecraft.world.BossEvent;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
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
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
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

public class DoomBossEntity extends Monster implements GeoEntity {
    private static final EntityDataAccessor<Integer> DATA_PHASE =
            SynchedEntityData.defineId(DoomBossEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_AIRBORNE =
            SynchedEntityData.defineId(DoomBossEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_ATTACK_STATE =
            SynchedEntityData.defineId(DoomBossEntity.class, EntityDataSerializers.INT);

    private static final RawAnimation ANIM_IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation ANIM_WALK = RawAnimation.begin().thenLoop("walk");
    private static final RawAnimation ANIM_PHASE = RawAnimation.begin().thenPlay("phase_transition");
    private static final RawAnimation ANIM_CRUCIBLE_DASH = RawAnimation.begin().thenPlay("crucible_dash");
    private static final RawAnimation ANIM_HELLFIRE_SLAM = RawAnimation.begin().thenPlay("hellfire_slam");
    private static final RawAnimation ANIM_CHAIN_PULL = RawAnimation.begin().thenPlay("chain_pull");
    private static final RawAnimation ANIM_DOOM_CHARGE = RawAnimation.begin().thenPlay("doom_charge");

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

    private static final DustParticleOptions HELL_DUST =
            new DustParticleOptions(new Vector3f(1.0F, 0.22F, 0.12F), 1.6F);
    private static final DustParticleOptions GOLD_EMBER =
            new DustParticleOptions(new Vector3f(1.0F, 0.65F, 0.20F), 1.8F);

    private static final int PASSIVE_HEAL_DELAY_TICKS = 600; // 30 seconds without attacks
    private static final double ARENA_BOSS_RADIUS = 15.5D;
    private static final double ARENA_TARGET_RADIUS = 17.5D;
    private static final double ARENA_MAX_Y_OFFSET = 13.0D;

    private enum AttackState {
        NONE,
        PHASE_TRANSITION,
        P1_CRUCIBLE_DASH,
        P1_HELLFIRE_SLAM,
        P1_CHAIN_PULL,
        P2_METEOR_BARRAGE,
        P2_INFERNO_NOVA,
        P2_DOOM_CHARGE
    }

    private final ServerBossEvent bossEvent = new ServerBossEvent(
            Component.translatable("entity.doomslayer.doom_boss"),
            BossEvent.BossBarColor.RED,
            BossEvent.BossBarOverlay.NOTCHED_10
    );

    private AttackState attackState = AttackState.NONE;
    private int attackTick = 0;
    private int actionCooldown = 32;
    private int attackIndex = 0;
    private int ticksSinceAttacked = 0;
    private Vec3 aimDir = new Vec3(0, 0, 1);

    @Nullable
    private BlockPos arenaCenter = null;

    public DoomBossEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 8670; // 60 XP levels from level 0, matching Raiden & Arlecchino
        this.setPersistenceRequired();
        this.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.CRUCIBLE.get()));
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 180.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.35D)
                .add(Attributes.ATTACK_DAMAGE, 9.5D)
                .add(Attributes.ARMOR, 8.0D)
                .add(Attributes.ARMOR_TOUGHNESS, 4.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.65D)
                .add(Attributes.FOLLOW_RANGE, 44.0D);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_PHASE, 1);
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
            if (atk == AttackState.P1_CRUCIBLE_DASH.ordinal()) return state.setAndContinue(ANIM_CRUCIBLE_DASH);
            if (atk == AttackState.P1_HELLFIRE_SLAM.ordinal() || atk == AttackState.P2_INFERNO_NOVA.ordinal()) {
                return state.setAndContinue(ANIM_HELLFIRE_SLAM);
            }
            if (atk == AttackState.P1_CHAIN_PULL.ordinal() || atk == AttackState.P2_METEOR_BARRAGE.ordinal()) {
                return state.setAndContinue(ANIM_CHAIN_PULL);
            }
            if (atk == AttackState.P2_DOOM_CHARGE.ordinal()) return state.setAndContinue(ANIM_DOOM_CHARGE);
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

    public boolean isAirborneState() {
        return this.entityData.get(DATA_AIRBORNE);
    }

    public void setArenaCenter(@Nullable BlockPos center) {
        this.arenaCenter = center == null ? null : center.immutable();
        if (this.arenaCenter != null) {
            this.restrictTo(this.arenaCenter, 15);
        }
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.15D, true));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.85D));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 24.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));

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
        this.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.CRUCIBLE.get()));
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
        boolean damaged = super.hurt(source, amount);
        if (damaged && !this.level().isClientSide) {
            this.ticksSinceAttacked = 0;
        }
        return damaged;
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        // 100% guaranteed single-use Hell Key drop + Argent Cores
        this.spawnAtLocation(new ItemStack(ModItems.HELL_KEY.get(), 1));
        int cores = 3 + this.random.nextInt(4);
        this.spawnAtLocation(new ItemStack(ModItems.ARGENT_CORE.get(), cores));
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide) {
            return;
        }

        if (this.getMainHandItem().isEmpty()) {
            this.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.CRUCIBLE.get()));
        }

        this.bossEvent.setProgress(this.getHealth() / this.getMaxHealth());

        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }

        // Passive heal after 30s without being attacked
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

        if (getPhase() == 2 && this.tickCount % 3 == 0) {
            double a = (this.tickCount * 0.28) % (Math.PI * 2);
            level.sendParticles(HELL_DUST,
                    this.getX() + Math.cos(a) * 0.75, this.getY() + 1.2, this.getZ() + Math.sin(a) * 0.75,
                    1, 0.08, 0.25, 0.08, 0);
            if (this.tickCount % 6 == 0) {
                level.sendParticles(ParticleTypes.FLAME,
                        this.getX(), this.getY() + 1.1, this.getZ(), 2, 0.3, 0.4, 0.3, 0.02);
            }
        }

        if (getPhase() == 1 && this.getHealth() <= this.getMaxHealth() * 0.5F && this.isAlive()) {
            startPhaseTransition(level);
            enforceArenaBounds();
            return;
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

        chooseNextAttack(target);
        enforceArenaBounds();
    }

    private void startPhaseTransition(ServerLevel level) {
        this.entityData.set(DATA_PHASE, 2);
        this.bossEvent.setName(Component.translatable("entity.doomslayer.doom_boss.phase2"));
        this.attackState = AttackState.PHASE_TRANSITION;
        this.entityData.set(DATA_ATTACK_STATE, AttackState.PHASE_TRANSITION.ordinal());
        this.attackTick = 0;
        this.entityData.set(DATA_AIRBORNE, true);
        this.setNoGravity(true);
        this.setDeltaMovement(0, 0.42, 0);
        level.playSound(null, this.blockPosition(), SoundEvents.WITHER_SPAWN,
                SoundSource.HOSTILE, 1.1F, 0.75F);
    }

    private void chooseNextAttack(LivingEntity target) {
        this.attackTick = 0;
        double dist = this.distanceTo(target);
        if (getPhase() == 1) {
            int choice = this.attackIndex % 3;
            this.attackIndex++;
            this.attackState = switch (choice) {
                case 0 -> AttackState.P1_CRUCIBLE_DASH;
                case 1 -> dist > 6.0 ? AttackState.P1_CHAIN_PULL : AttackState.P1_HELLFIRE_SLAM;
                default -> AttackState.P1_HELLFIRE_SLAM;
            };
        } else {
            int choice = this.attackIndex % 4;
            this.attackIndex++;
            this.attackState = switch (choice) {
                case 0 -> AttackState.P2_DOOM_CHARGE;
                case 1 -> AttackState.P2_METEOR_BARRAGE;
                case 2 -> AttackState.P2_INFERNO_NOVA;
                default -> AttackState.P1_HELLFIRE_SLAM;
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
        this.actionCooldown = getPhase() == 1 ? 28 : 20;
    }

    private void tickCurrentAttack(ServerLevel level, LivingEntity target) {
        this.attackTick++;
        switch (this.attackState) {
            case PHASE_TRANSITION -> tickPhaseTransition(level);
            case P1_CRUCIBLE_DASH -> tickP1CrucibleDash(level, target);
            case P1_HELLFIRE_SLAM -> tickP1HellfireSlam(level, target);
            case P1_CHAIN_PULL -> tickP1ChainPull(level, target);
            case P2_METEOR_BARRAGE -> tickP2MeteorBarrage(level, target);
            case P2_INFERNO_NOVA -> tickP2InfernoNova(level);
            case P2_DOOM_CHARGE -> tickP2DoomCharge(level, target);
            default -> endAttack();
        }
    }

    private void tickPhaseTransition(ServerLevel level) {
        if (this.attackTick < 22) {
            this.setDeltaMovement(0, this.attackTick < 10 ? 0.16 : 0.0, 0);
            if (this.attackTick % 2 == 0) {
                spawnRing(level, this.position().add(0, 0.2, 0), 3.0 + attackTick * 0.18, 20, HELL_DUST);
            }
        } else if (this.attackTick == 22) {
            this.setNoGravity(false);
            this.entityData.set(DATA_AIRBORNE, false);
            Vec3 c = this.position();
            level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, c.x, c.y + 1.0, c.z, 1, 0, 0, 0, 0);
            level.playSound(null, this.blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 1.3F, 0.75F);
            damageNearby(level, c, 7.5, 10.0F, 0, 4);
            endAttack();
        }
    }

    private void tickP1CrucibleDash(ServerLevel level, LivingEntity target) {
        if (this.attackTick <= 10) {
            level.sendParticles(HELL_DUST, this.getX(), this.getY() + 1.0, this.getZ(), 4, 0.35, 0.4, 0.35, 0);
        } else if (this.attackTick == 11) {
            Vec3 dir = target.position().subtract(this.position()).normalize();
            this.setDeltaMovement(dir.x * 1.45, 0.2, dir.z * 1.45);
            level.playSound(null, this.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 1.1F, 0.7F);
        } else if (this.attackTick == 17) {
            this.swing(InteractionHand.MAIN_HAND);
            damageNearby(level, this.position(), 4.2, 11.0F, 0, 3);
            endAttack();
        }
    }

    private void tickP1HellfireSlam(ServerLevel level, LivingEntity target) {
        if (this.attackTick == 1) {
            Vec3 dir = target.position().subtract(this.position());
            Vec3 horiz = new Vec3(dir.x, 0, dir.z);
            Vec3 step = horiz.lengthSqr() > 0.1 ? horiz.normalize().scale(0.55) : Vec3.ZERO;
            this.setDeltaMovement(step.x, 0.78, step.z);
            this.entityData.set(DATA_AIRBORNE, true);
            level.playSound(null, this.blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.HOSTILE, 1.0F, 0.75F);
        } else if (this.attackTick >= 8 && (this.onGround() || this.attackTick >= 28)) {
            this.entityData.set(DATA_AIRBORNE, false);
            Vec3 c = this.position();
            level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, c.x, c.y + 0.3, c.z, 1, 0, 0, 0, 0);
            level.sendParticles(ParticleTypes.FLAME, c.x, c.y + 0.3, c.z, 36, 1.8, 0.4, 1.8, 0.1);
            level.playSound(null, this.blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 1.2F, 0.85F);
            damageNearby(level, c, 4.5, 12.0F, 40, 4);
            endAttack();
        }
    }

    private void tickP1ChainPull(ServerLevel level, LivingEntity target) {
        if (this.attackTick <= 10) {
            level.sendParticles(GOLD_EMBER, this.getX(), this.getY() + 1.3, this.getZ(), 3, 0.25, 0.25, 0.25, 0);
        } else if (this.attackTick == 11) {
            if (this.distanceTo(target) <= 16.0) {
                Vec3 pull = this.position().subtract(target.position()).normalize().scale(1.25).add(0, 0.32, 0);
                target.setDeltaMovement(pull);
                target.hurtMarked = true;
                target.hurt(this.damageSources().mobAttack(this), 8.0F);
                DoomAbilities.stunEntity(target, 30);
                level.playSound(null, this.blockPosition(), SoundEvents.CHAIN_BREAK, SoundSource.HOSTILE, 1.1F, 0.9F);
            }
            endAttack();
        }
    }

    private void tickP2MeteorBarrage(ServerLevel level, LivingEntity target) {
        if (this.attackTick == 6 || this.attackTick == 14 || this.attackTick == 22) {
            Vec3 dir = target.getEyePosition().subtract(this.getEyePosition()).normalize();
            SmallFireball fb = new SmallFireball(level, this, dir.x, dir.y, dir.z);
            fb.setPos(this.getX() + dir.x * 0.8, this.getEyeY() - 0.1, this.getZ() + dir.z * 0.8);
            level.addFreshEntity(fb);
            level.playSound(null, this.blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.HOSTILE, 1.0F, 0.9F);
        } else if (this.attackTick >= 26) {
            endAttack();
        }
    }

    private void tickP2InfernoNova(ServerLevel level) {
        if (this.attackTick < 18) {
            if (this.attackTick % 2 == 0) {
                spawnRing(level, this.position().add(0, 0.25, 0), 2.5 + attackTick * 0.25, 18, HELL_DUST);
            }
        } else if (this.attackTick == 18) {
            Vec3 c = this.position();
            level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, c.x, c.y + 0.5, c.z, 1, 0, 0, 0, 0);
            spawnRing(level, c.add(0, 0.4, 0), 6.5, 42, GOLD_EMBER);
            level.playSound(null, this.blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 1.3F, 0.8F);
            damageNearby(level, c, 6.5, 14.0F, 40, 5);
            endAttack();
        }
    }

    private void tickP2DoomCharge(ServerLevel level, LivingEntity target) {
        if (this.attackTick < 14) {
            this.aimDir = target.position().subtract(this.position()).normalize();
            level.sendParticles(GOLD_EMBER, this.getX(), this.getY() + 1.0, this.getZ(), 5, 0.35, 0.4, 0.35, 0);
        } else if (this.attackTick >= 14 && this.attackTick <= 24) {
            this.setDeltaMovement(this.aimDir.scale(1.65));
            level.sendParticles(ParticleTypes.FLAME, this.getX(), this.getY() + 0.9, this.getZ(), 6, 0.3, 0.3, 0.3, 0.03);
            if (this.distanceTo(target) <= 2.6) {
                target.hurt(this.damageSources().mobAttack(this), 16.0F);
                DoomAbilities.stunEntity(target, 50);
                target.setSecondsOnFire(4);
                level.playSound(null, this.blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 1.0F, 0.85F);
                endAttack();
            }
        } else {
            endAttack();
        }
    }

    private void damageNearby(ServerLevel level, Vec3 center, double radius, float dmg, int stunTicks, int fireSec) {
        AABB box = new AABB(center, center).inflate(radius);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box)) {
            if (e == this || !e.isAlive()) continue;
            if (e.position().distanceTo(center) <= radius) {
                e.hurt(this.damageSources().mobAttack(this), dmg);
                if (stunTicks > 0) DoomAbilities.stunEntity(e, stunTicks);
                if (fireSec > 0) e.setSecondsOnFire(fireSec);
            }
        }
    }

    private static void spawnRing(ServerLevel level, Vec3 center, double r, int pts, DustParticleOptions dust) {
        for (int i = 0; i < pts; i++) {
            double a = (2.0 * Math.PI * i) / pts;
            level.sendParticles(dust, center.x + Math.cos(a) * r, center.y, center.z + Math.sin(a) * r,
                    1, 0.02, 0.02, 0.02, 0);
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
        this.ticksSinceAttacked = tag.getInt("TicksSinceAttacked");
        if (tag.contains("ArenaX")) {
            this.arenaCenter = new BlockPos(tag.getInt("ArenaX"), tag.getInt("ArenaY"), tag.getInt("ArenaZ"));
            this.restrictTo(this.arenaCenter, 15);
        }
        if (p == 2) {
            this.bossEvent.setName(Component.translatable("entity.doomslayer.doom_boss.phase2"));
        }
    }
}
