package com.miyabi.mod.entity;

import com.miyabi.mod.ability.MiyabiAbilities;
import com.miyabi.mod.item.ModItems;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

public class MiyabiBossEntity extends Monster implements GeoEntity {
    private static final EntityDataAccessor<Integer> DATA_PHASE =
            SynchedEntityData.defineId(MiyabiBossEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_SHEATHED =
            SynchedEntityData.defineId(MiyabiBossEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_ATTACK_STATE =
            SynchedEntityData.defineId(MiyabiBossEntity.class, EntityDataSerializers.INT);

    private static final RawAnimation ANIM_IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation ANIM_WALK = RawAnimation.begin().thenLoop("walk");
    private static final RawAnimation ANIM_HISETSU = RawAnimation.begin().thenPlay("hisetsu_dash");
    private static final RawAnimation ANIM_FROST_WAVE = RawAnimation.begin().thenPlay("frost_wave");
    private static final RawAnimation ANIM_SHIMOTSUKI = RawAnimation.begin().thenPlay("shimotsuki_charged");
    private static final RawAnimation ANIM_SNOW = RawAnimation.begin().thenPlay("lingering_snow");
    private static final RawAnimation ANIM_PHASE = RawAnimation.begin().thenPlay("phase_transition");

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

    private enum AttackState {
        NONE,
        PHASE_TRANSITION,
        P1_HISETSU_DASH,
        P1_FROST_WAVE,
        P2_SHIMOTSUKI_CHARGED,
        P2_LINGERING_SNOW
    }

    private final ServerBossEvent bossEvent = new ServerBossEvent(
            Component.translatable("entity.miyabi.miyabi_boss"),
            BossEvent.BossBarColor.BLUE,
            BossEvent.BossBarOverlay.NOTCHED_10
    );

    private AttackState attackState = AttackState.NONE;
    private int attackTick = 0;
    private int actionCooldown = 36;
    private int attackIndex = 0;
    private int ticksOutOfCombat = 0;

    private static final double ARENA_BOSS_RADIUS = 15.5D;
    private static final double ARENA_TARGET_RADIUS = 18.0D;

    private Vec3 dashTarget = Vec3.ZERO;
    @Nullable
    private BlockPos arenaCenter = null;

    public MiyabiBossEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 9000;
        this.setPersistenceRequired();
        this.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.TAILLESS.get()));
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 200.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.36D)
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
        this.entityData.define(DATA_SHEATHED, false);
        this.entityData.define(DATA_ATTACK_STATE, 0);
    }

    public int getPhase() { return this.entityData.get(DATA_PHASE); }
    public boolean isSheathed() { return this.entityData.get(DATA_SHEATHED); }
    public int getSyncedAttackState() { return this.entityData.get(DATA_ATTACK_STATE); }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 5, state -> {
            int atk = this.getSyncedAttackState();
            if (atk == AttackState.PHASE_TRANSITION.ordinal()) return state.setAndContinue(ANIM_PHASE);
            if (atk == AttackState.P1_HISETSU_DASH.ordinal()) return state.setAndContinue(ANIM_HISETSU);
            if (atk == AttackState.P1_FROST_WAVE.ordinal()) return state.setAndContinue(ANIM_FROST_WAVE);
            if (atk == AttackState.P2_SHIMOTSUKI_CHARGED.ordinal()) return state.setAndContinue(ANIM_SHIMOTSUKI);
            if (atk == AttackState.P2_LINGERING_SNOW.ordinal()) return state.setAndContinue(ANIM_SNOW);
            return state.isMoving() ? state.setAndContinue(ANIM_WALK) : state.setAndContinue(ANIM_IDLE);
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }

    public void setArenaCenter(BlockPos center) {
        this.arenaCenter = center.immutable();
        this.restrictTo(this.arenaCenter, 15);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.18D, true));
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8D));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 16.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false,
                target -> this.isWithinArena(target.position())));
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
                                        @Nullable SpawnGroupData spawnData, @Nullable CompoundTag tag) {
        SpawnGroupData data = super.finalizeSpawn(level, difficulty, reason, spawnData, tag);
        this.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.TAILLESS.get()));
        this.setPersistenceRequired();
        if (this.arenaCenter == null) {
            this.arenaCenter = this.blockPosition().immutable();
        }
        this.restrictTo(this.arenaCenter, 15);
        return data;
    }

    private boolean isWithinArena(Vec3 pos) {
        if (this.arenaCenter == null) return true;
        double dx = pos.x - (this.arenaCenter.getX() + 0.5D);
        double dz = pos.z - (this.arenaCenter.getZ() + 0.5D);
        double dy = pos.y - this.arenaCenter.getY();
        return (dx * dx + dz * dz) <= (ARENA_TARGET_RADIUS * ARENA_TARGET_RADIUS) && dy >= -4.0D && dy <= 16.0D;
    }

    private void clampToArena() {
        if (this.arenaCenter == null) return;
        double cx = this.arenaCenter.getX() + 0.5D;
        double cz = this.arenaCenter.getZ() + 0.5D;
        double dx = this.getX() - cx;
        double dz = this.getZ() - cz;
        double distSq = dx * dx + dz * dz;
        if (distSq > ARENA_BOSS_RADIUS * ARENA_BOSS_RADIUS) {
            double dist = Math.sqrt(distSq);
            double nx = cx + (dx / dist) * (ARENA_BOSS_RADIUS - 0.5D);
            double nz = cz + (dz / dist) * (ARENA_BOSS_RADIUS - 0.5D);
            this.setPos(nx, Math.max(this.getY(), this.arenaCenter.getY() + 1.0D), nz);
            this.setDeltaMovement(Vec3.ZERO);
        }
    }

    @Override public void startSeenByPlayer(ServerPlayer p) { super.startSeenByPlayer(p); this.bossEvent.addPlayer(p); }
    @Override public void stopSeenByPlayer(ServerPlayer p) { super.stopSeenByPlayer(p); this.bossEvent.removePlayer(p); }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!(this.level() instanceof ServerLevel sl)) return;
        if (this.getMainHandItem().isEmpty()) {
            this.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.TAILLESS.get()));
        }

        this.bossEvent.setProgress(this.getHealth() / this.getMaxHealth());
        clampToArena();

        if (this.getTarget() != null && !isWithinArena(this.getTarget().position())) {
            this.setTarget(null);
        }

        if (this.getTarget() == null) {
            this.ticksOutOfCombat++;
            if (this.ticksOutOfCombat > 400 && this.getHealth() < this.getMaxHealth() && this.tickCount % 20 == 0) {
                this.heal(2.0F);
            }
        } else {
            this.ticksOutOfCombat = 0;
        }

        if (this.getPhase() == 1 && this.getHealth() <= this.getMaxHealth() * 0.55F && this.attackState == AttackState.NONE) {
            this.entityData.set(DATA_PHASE, 2);
            this.attackState = AttackState.PHASE_TRANSITION;
            this.entityData.set(DATA_ATTACK_STATE, this.attackState.ordinal());
            this.attackTick = 0;
            this.entityData.set(DATA_SHEATHED, true);
            for (ServerPlayer sp : this.bossEvent.getPlayers()) {
                sp.displayClientMessage(Component.translatable("message.miyabi.boss_phase2"), true);
            }
            return;
        }

        if (this.attackState != AttackState.NONE) {
            tickSpecialAttack(sl);
            return;
        }
        if (this.actionCooldown > 0) {
            this.actionCooldown--;
            return;
        }

        LivingEntity target = this.getTarget();
        if (target != null && target.isAlive()) {
            this.attackTick = 0;
            this.attackIndex++;
            if (this.getPhase() == 1) {
                this.attackState = (this.attackIndex % 2 == 0) ? AttackState.P1_HISETSU_DASH : AttackState.P1_FROST_WAVE;
                this.dashTarget = target.position();
                this.actionCooldown = 44;
            } else {
                this.attackState = (this.attackIndex % 2 == 0) ? AttackState.P2_SHIMOTSUKI_CHARGED : AttackState.P2_LINGERING_SNOW;
                this.dashTarget = target.position();
                this.actionCooldown = 48;
            }
            this.entityData.set(DATA_ATTACK_STATE, this.attackState.ordinal());
            this.entityData.set(DATA_SHEATHED, this.attackState == AttackState.P2_SHIMOTSUKI_CHARGED);
        }
    }

    private void tickSpecialAttack(ServerLevel sl) {
        this.attackTick++;
        LivingEntity target = this.getTarget();
        if (target != null) {
            this.getLookControl().setLookAt(target, 30.0F, 30.0F);
        }

        switch (this.attackState) {
            case PHASE_TRANSITION -> {
                if (this.attackTick % 4 == 0) {
                    MiyabiAbilities.spawnFrostRing(sl, this.position().add(0, 0.5, 0), 1.5 + this.attackTick * 0.25, 26);
                }
                if (this.attackTick == 20) {
                    sl.playSound(null, this.blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 1.0F, 0.72F);
                    for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(6.0))) {
                        if (e != this && e instanceof Player p) {
                            Vec3 push = p.position().subtract(this.position()).normalize();
                            p.setDeltaMovement(push.x * 1.15, 0.4, push.z * 1.15);
                            p.hurtMarked = true;
                            p.hurt(this.damageSources().mobAttack(this), 6.0F);
                        }
                    }
                    finishAttack();
                }
            }
            case P1_HISETSU_DASH -> {
                if (this.attackTick == 10 && target != null) {
                    Vec3 dir = target.position().subtract(this.position());
                    Vec3 horiz = new Vec3(dir.x, 0, dir.z).normalize();
                    this.setDeltaMovement(horiz.scale(1.5).add(0, 0.2, 0));
                    sl.playSound(null, this.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 0.9F, 1.2F);
                }
                if (this.attackTick >= 10 && this.attackTick <= 16) {
                    sl.sendParticles(MiyabiAbilities.FROST_CYAN, this.getX(), this.getY() + 1.0, this.getZ(), 5, 0.3, 0.4, 0.3, 0.02);
                    if (this.attackTick == 15) {
                        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(2.7))) {
                            if (e != this && e instanceof Player) {
                                e.hurt(this.damageSources().mobAttack(this), 9.0F);
                                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1));
                            }
                        }
                    }
                }
                if (this.attackTick >= 20) finishAttack();
            }
            case P1_FROST_WAVE -> {
                if (this.attackTick <= 18 && this.attackTick % 3 == 0) {
                    MiyabiAbilities.spawnFrostRing(sl, this.position().add(0, 0.4, 0), 1.5 + this.attackTick * 0.3, 24);
                }
                if (this.attackTick == 16) {
                    sl.playSound(null, this.blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 0.9F, 1.35F);
                    for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(6.0))) {
                        if (e != this && e instanceof Player) {
                            e.hurt(this.damageSources().indirectMagic(this, this), 7.5F);
                            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1));
                        }
                    }
                }
                if (this.attackTick >= 22) finishAttack();
            }
            case P2_SHIMOTSUKI_CHARGED -> {
                if (this.attackTick <= 16 && this.attackTick % 4 == 0) {
                    MiyabiAbilities.spawnFrostRing(sl, this.position().add(0, 0.4, 0), 5.8, 32);
                }
                if (this.attackTick >= 18 && this.attackTick <= 24 && this.attackTick % 2 == 0) {
                    MiyabiAbilities.spawnFrostRing(sl, this.position().add(0, 1.0, 0), 5.6, 28);
                    sl.playSound(null, this.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 0.9F, 1.4F);
                    for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(5.8))) {
                        if (e != this && e instanceof Player) {
                            e.invulnerableTime = 0;
                            e.hurt(this.damageSources().indirectMagic(this, this), 3.5F);
                            if (this.attackTick == 24) {
                                MiyabiAbilities.applyStun(e, 20L);
                            }
                        }
                    }
                }
                if (this.attackTick >= 26) finishAttack();
            }
            case P2_LINGERING_SNOW -> {
                if (this.attackTick == 10) {
                    MiyabiAbilities.spawnFrostRing(sl, this.dashTarget.add(0, 0.3, 0), 6.0, 36);
                }
                if (this.attackTick == 20) {
                    MiyabiAbilities.spawnFrostRing(sl, this.dashTarget.add(0, 0.6, 0), 6.5, 42);
                    sl.sendParticles(ParticleTypes.SNOWFLAKE, this.dashTarget.x, this.dashTarget.y + 1.4, this.dashTarget.z,
                            45, 2.8, 1.0, 2.8, 0.08);
                    sl.playSound(null, this.blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 0.9F, 1.15F);
                    for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, new AABB(this.dashTarget, this.dashTarget).inflate(6.5, 4.0, 6.5))) {
                        if (e != this && e instanceof Player) {
                            e.hurt(this.damageSources().indirectMagic(this, this), 9.5F);
                            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 2));
                        }
                    }
                    finishAttack();
                }
            }
            default -> finishAttack();
        }
    }

    private void finishAttack() {
        this.attackState = AttackState.NONE;
        this.attackTick = 0;
        this.entityData.set(DATA_ATTACK_STATE, 0);
        this.entityData.set(DATA_SHEATHED, false);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypes.IN_WALL) || source.is(DamageTypes.FALL) || source.is(DamageTypes.FREEZE)) {
            return false;
        }
        return super.hurt(source, amount);
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        // Only Key + Frostburn Crystals drop on death (chest remains solely on the Dojo altar)
        this.spawnAtLocation(new ItemStack(ModItems.HOLLOW_KEY.get(), 1));
        int count = 4 + this.random.nextInt(4);
        this.spawnAtLocation(new ItemStack(ModItems.FROSTBURN_CRYSTAL.get(), count));
    }

    @Override
    public void die(DamageSource cause) {
        super.die(cause);
        if (!this.level().isClientSide) {
            this.bossEvent.removeAllPlayers();
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Phase", this.getPhase());
        if (this.arenaCenter != null) {
            tag.putInt("ArenaX", this.arenaCenter.getX());
            tag.putInt("ArenaY", this.arenaCenter.getY());
            tag.putInt("ArenaZ", this.arenaCenter.getZ());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Phase")) this.entityData.set(DATA_PHASE, Math.max(1, tag.getInt("Phase")));
        if (tag.contains("ArenaX")) {
            this.setArenaCenter(new BlockPos(tag.getInt("ArenaX"), tag.getInt("ArenaY"), tag.getInt("ArenaZ")));
        }
    }
}
