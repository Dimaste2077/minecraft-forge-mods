package com.kaneki.mod.entity;

import com.kaneki.mod.ability.KanekiAbilities;
import com.kaneki.mod.item.ModItems;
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
import org.joml.Vector3f;

import java.util.List;

public class KanekiBossEntity extends Monster {
    private static final EntityDataAccessor<Integer> DATA_PHASE =
            SynchedEntityData.defineId(KanekiBossEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_ATTACKING_TENTACLES =
            SynchedEntityData.defineId(KanekiBossEntity.class, EntityDataSerializers.BOOLEAN);

    private static final DustParticleOptions CRIMSON_DUST =
            new DustParticleOptions(new Vector3f(0.92F, 0.08F, 0.18F), 1.65F);
    private static final DustParticleOptions DARK_DUST =
            new DustParticleOptions(new Vector3f(0.12F, 0.02F, 0.05F), 1.55F);

    private enum AttackState {
        NONE,
        PHASE_TRANSITION,
        LUNGE_DASH,
        TENTACLE_SLAM,
        CENTIPEDE_BARRAGE
    }

    private final ServerBossEvent bossEvent = new ServerBossEvent(
            Component.translatable("entity.kaneki.kaneki_boss"),
            BossEvent.BossBarColor.RED,
            BossEvent.BossBarOverlay.NOTCHED_10
    );

    private AttackState attackState = AttackState.NONE;
    private int attackTick = 0;
    private int actionCooldown = 35;
    private int attackIndex = 0;
    private int ticksSinceAttacked = 0;
    private Vec3 dashDir = Vec3.ZERO;

    private static final int PASSIVE_HEAL_DELAY_TICKS = 600;
    private static final double ARENA_BOSS_RADIUS = 15.5D;
    private static final double ARENA_TARGET_RADIUS = 17.5D;
    private static final double ARENA_MAX_Y_OFFSET = 14.0D;

    @Nullable
    private BlockPos arenaCenter = null;

    public KanekiBossEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 8670;
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 190.0D)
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
        this.entityData.define(DATA_ATTACKING_TENTACLES, false);
    }

    public int getPhase() {
        return this.entityData.get(DATA_PHASE);
    }

    public boolean isAttackingTentacles() {
        return this.entityData.get(DATA_ATTACKING_TENTACLES);
    }

    public void setArenaCenter(BlockPos center) {
        this.arenaCenter = center.immutable();
        this.restrictTo(this.arenaCenter, 15);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.2D, true));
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
        this.spawnAtLocation(new ItemStack(ModItems.AOGIRI_KEY.get(), 1));
        int coreCount = 3 + this.random.nextInt(4);
        this.spawnAtLocation(new ItemStack(ModItems.RC_CELL_CORE.get(), coreCount));
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!(this.level() instanceof ServerLevel sl)) return;

        this.bossEvent.setProgress(this.getHealth() / this.getMaxHealth());

        // Enforce arena leash
        if (this.arenaCenter != null) {
            Vec3 c = new Vec3(this.arenaCenter.getX() + 0.5, this.arenaCenter.getY() + 1.0, this.arenaCenter.getZ() + 0.5);
            double horizSq = Math.pow(this.getX() - c.x, 2) + Math.pow(this.getZ() - c.z, 2);
            if (horizSq > ARENA_BOSS_RADIUS * ARENA_BOSS_RADIUS || Math.abs(this.getY() - c.y) > ARENA_MAX_Y_OFFSET) {
                this.teleportTo(c.x, c.y, c.z);
                this.setDeltaMovement(Vec3.ZERO);
            }
        }

        // Out-of-combat Ghoul passive regeneration
        this.ticksSinceAttacked++;
        if (this.ticksSinceAttacked >= PASSIVE_HEAL_DELAY_TICKS && this.tickCount % 20 == 0 && this.getHealth() < this.getMaxHealth()) {
            this.heal(4.0F);
        }

        // Trigger Phase 2 (Kakuja Centipede) at 50% HP
        if (this.getPhase() == 1 && this.getHealth() <= this.getMaxHealth() * 0.50F && this.attackState == AttackState.NONE) {
            this.attackState = AttackState.PHASE_TRANSITION;
            this.attackTick = 0;
            this.entityData.set(DATA_ATTACKING_TENTACLES, true);
            this.bossEvent.setName(Component.translatable("entity.kaneki.kaneki_boss.phase2"));
            this.bossEvent.setColor(BossEvent.BossBarColor.PURPLE);
            sl.playSound(null, this.blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 1.0F, 1.25F);
            return;
        }

        if (this.attackState != AttackState.NONE) {
            tickSpecialAttack(sl);
            return;
        }

        this.entityData.set(DATA_ATTACKING_TENTACLES, false);
        LivingEntity target = this.getTarget();
        if (target == null || !target.isAlive() || !isWithinArena(target.position())) {
            this.setTarget(null);
            return;
        }

        if (this.actionCooldown > 0) {
            this.actionCooldown--;
            return;
        }

        double dist = this.distanceTo(target);
        if (dist <= 13.0D) {
            startNextPattern(target);
        }
    }

    private void startNextPattern(LivingEntity target) {
        this.attackTick = 0;
        this.entityData.set(DATA_ATTACKING_TENTACLES, true);
        int mod = this.attackIndex % (this.getPhase() >= 2 ? 3 : 2);
        this.attackIndex++;

        if (mod == 0) {
            this.attackState = AttackState.LUNGE_DASH;
            Vec3 delta = target.position().subtract(this.position());
            Vec3 horiz = new Vec3(delta.x, 0.0, delta.z);
            this.dashDir = horiz.lengthSqr() > 0.001 ? horiz.normalize() : this.getLookAngle();
        } else if (mod == 1) {
            this.attackState = AttackState.TENTACLE_SLAM;
        } else {
            this.attackState = AttackState.CENTIPEDE_BARRAGE;
        }
    }

    private void tickSpecialAttack(ServerLevel sl) {
        this.attackTick++;

        switch (this.attackState) {
            case PHASE_TRANSITION -> {
                this.setDeltaMovement(0.0, Math.min(this.getDeltaMovement().y, 0.0), 0.0);
                if (this.attackTick % 4 == 0) {
                    sl.sendParticles(CRIMSON_DUST, this.getX(), this.getY() + 1.2, this.getZ(), 18, 0.9, 0.8, 0.9, 0.02);
                    sl.sendParticles(DARK_DUST, this.getX(), this.getY() + 1.2, this.getZ(), 14, 0.9, 0.8, 0.9, 0.02);
                }
                if (this.attackTick >= 34) {
                    this.entityData.set(DATA_PHASE, 2);
                    this.heal(25.0F);
                    this.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 999999, 0, false, false));
                    sl.sendParticles(ParticleTypes.FLASH, this.getX(), this.getY() + 1.4, this.getZ(), 2, 0.2, 0.2, 0.2, 0);
                    sl.playSound(null, this.blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 1.0F, 0.85F);
                    for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(5.5))) {
                        if (e != this && e.isAlive()) {
                            e.hurt(this.damageSources().mobAttack(this), 10.0F);
                            Vec3 push = e.position().subtract(this.position()).normalize().scale(1.1).add(0, 0.35, 0);
                            e.setDeltaMovement(push);
                            e.hurtMarked = true;
                        }
                    }
                    finishAttack(36);
                }
            }
            case LUNGE_DASH -> {
                if (this.attackTick <= 8) {
                    this.setDeltaMovement(0, this.getDeltaMovement().y, 0);
                    sl.sendParticles(CRIMSON_DUST, this.getX(), this.getY() + 1.0, this.getZ(), 6, 0.4, 0.5, 0.4, 0);
                } else if (this.attackTick == 9) {
                    this.setDeltaMovement(this.dashDir.scale(1.75).add(0.0, 0.16, 0.0));
                    this.hurtMarked = true;
                    sl.playSound(null, this.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 1.0F, 0.72F);
                } else if (this.attackTick <= 16) {
                    sl.sendParticles(CRIMSON_DUST, this.getX(), this.getY() + 1.0, this.getZ(), 8, 0.4, 0.4, 0.4, 0);
                    for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(2.2))) {
                        if (e != this && e.isAlive() && e.invulnerableTime == 0) {
                            e.hurt(this.damageSources().mobAttack(this), this.getPhase() >= 2 ? 12.0F : 9.5F);
                            this.heal(2.5F);
                        }
                    }
                } else {
                    finishAttack(this.getPhase() >= 2 ? 30 : 42);
                }
            }
            case TENTACLE_SLAM -> {
                if (this.attackTick <= 12) {
                    if (this.attackTick % 3 == 0) {
                        sl.sendParticles(DARK_DUST, this.getX(), this.getY() + 0.3, this.getZ(), 18, 2.5, 0.1, 2.5, 0);
                    }
                } else if (this.attackTick == 13) {
                    sl.playSound(null, this.blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 0.9F, 1.15F);
                    sl.sendParticles(CRIMSON_DUST, this.getX(), this.getY() + 0.9, this.getZ(), 36, 2.6, 0.5, 2.6, 0.03);
                    for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(5.2))) {
                        if (e != this && e.isAlive() && e.distanceTo(this) <= 5.4F) {
                            e.hurt(this.damageSources().indirectMagic(this, this), this.getPhase() >= 2 ? 13.0F : 10.0F);
                            KanekiAbilities.applyStun(e, 20L);
                            e.addEffect(new MobEffectInstance(MobEffects.WITHER, 60, 0));
                            Vec3 push = e.position().subtract(this.position()).normalize().scale(0.95).add(0, 0.32, 0);
                            e.setDeltaMovement(push);
                            e.hurtMarked = true;
                        }
                    }
                    finishAttack(this.getPhase() >= 2 ? 32 : 45);
                }
            }
            case CENTIPEDE_BARRAGE -> {
                if (this.attackTick % 6 == 0 && this.attackTick <= 24) {
                    sl.playSound(null, this.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 1.0F, 1.1F);
                    sl.sendParticles(CRIMSON_DUST, this.getX(), this.getY() + 1.1, this.getZ(), 24, 2.4, 0.4, 2.4, 0.02);
                    List<LivingEntity> foes = sl.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(4.6));
                    for (LivingEntity e : foes) {
                        if (e != this && e.isAlive()) {
                            e.invulnerableTime = 0;
                            e.hurt(this.damageSources().mobAttack(this), 5.5F);
                            this.heal(1.5F);
                        }
                    }
                } else if (this.attackTick > 26) {
                    finishAttack(34);
                }
            }
            default -> finishAttack(30);
        }
    }

    private void finishAttack(int cooldown) {
        this.attackState = AttackState.NONE;
        this.attackTick = 0;
        this.actionCooldown = cooldown;
        this.entityData.set(DATA_ATTACKING_TENTACLES, false);
    }

    private boolean isWithinArena(Vec3 pos) {
        if (this.arenaCenter == null) return true;
        double dx = pos.x - (this.arenaCenter.getX() + 0.5);
        double dz = pos.z - (this.arenaCenter.getZ() + 0.5);
        double dy = Math.abs(pos.y - (this.arenaCenter.getY() + 1.0));
        return (dx * dx + dz * dz) <= ARENA_TARGET_RADIUS * ARENA_TARGET_RADIUS && dy <= ARENA_MAX_Y_OFFSET;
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
        if (tag.contains("Phase")) {
            int p = tag.getInt("Phase");
            this.entityData.set(DATA_PHASE, p);
            if (p >= 2) {
                this.bossEvent.setName(Component.translatable("entity.kaneki.kaneki_boss.phase2"));
                this.bossEvent.setColor(BossEvent.BossBarColor.PURPLE);
            }
        }
        if (tag.contains("ArenaX")) {
            this.setArenaCenter(new BlockPos(tag.getInt("ArenaX"), tag.getInt("ArenaY"), tag.getInt("ArenaZ")));
        }
    }
}
