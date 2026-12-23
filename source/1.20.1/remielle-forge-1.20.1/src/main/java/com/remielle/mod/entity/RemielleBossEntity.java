package com.remielle.mod.entity;

import com.remielle.mod.ability.RemielleAbilities;
import com.remielle.mod.item.ModItems;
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

import java.util.ArrayList;
import java.util.List;

public class RemielleBossEntity extends Monster implements GeoEntity {
    private static final EntityDataAccessor<Integer> DATA_PHASE =
            SynchedEntityData.defineId(RemielleBossEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_CHANNELING =
            SynchedEntityData.defineId(RemielleBossEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_ATTACK_STATE =
            SynchedEntityData.defineId(RemielleBossEntity.class, EntityDataSerializers.INT);

    private static final RawAnimation ANIM_IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation ANIM_WALK = RawAnimation.begin().thenLoop("walk");
    private static final RawAnimation ANIM_PHASE = RawAnimation.begin().thenPlay("phase_transition");
    private static final RawAnimation ANIM_CRESCENT_DASH = RawAnimation.begin().thenPlay("crescent_dash");
    private static final RawAnimation ANIM_LUMEN_PILLARS = RawAnimation.begin().thenPlay("lumen_pillars");
    private static final RawAnimation ANIM_WING_WAVES = RawAnimation.begin().thenPlay("wing_waves");
    private static final RawAnimation ANIM_CROSS_BLADES = RawAnimation.begin().thenPlay("cross_blades");
    private static final RawAnimation ANIM_SOAR_DIVE = RawAnimation.begin().thenPlay("soar_dive");

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

    private static final DustParticleOptions LUMEN_PINK =
            new DustParticleOptions(new Vector3f(0.95F, 0.45F, 0.88F), 1.6F);
    private static final DustParticleOptions LUMEN_ICE =
            new DustParticleOptions(new Vector3f(0.84F, 0.93F, 1.00F), 1.8F);
    private static final DustParticleOptions LUMEN_VIOLET =
            new DustParticleOptions(new Vector3f(0.68F, 0.25F, 0.95F), 1.7F);

    private enum AttackState {
        NONE,
        PHASE_TRANSITION,
        P1_CRESCENT_DASH,
        P1_LUMEN_PILLARS,
        P1_WING_WAVES,
        P1_REFRACTION_RING,
        P2_CROSS_BLADES,
        P2_LUMINIZE_TEMPEST,
        P2_SOAR_ENTRY_SLAM,
        P2_VOID_BLOOM
    }

    private final ServerBossEvent bossEvent = new ServerBossEvent(
            Component.translatable("entity.remielle.remielle_boss"),
            BossEvent.BossBarColor.PINK,
            BossEvent.BossBarOverlay.NOTCHED_10
    );

    private AttackState attackState = AttackState.NONE;
    private int attackTick = 0;
    private int actionCooldown = 30;
    private int attackIndex = 0;
    private int ticksSinceAttacked = 0;
    private static final int PASSIVE_HEAL_DELAY_TICKS = 600;
    private static final double ARENA_BOSS_RADIUS = 15.5D;
    private static final double ARENA_TARGET_RADIUS = 17.5D;

    private final List<Vec3> markers = new ArrayList<>();
    private final List<Vec3> wavePos = new ArrayList<>();
    private final List<Vec3> waveDir = new ArrayList<>();
    @Nullable
    private BlockPos arenaCenter = null;

    public RemielleBossEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 8670;
        this.setPersistenceRequired();
        this.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.MOONLIGHT_WHISPER.get()));
        this.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(ModItems.VOID_RADIANCE.get()));
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 180.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.37D)
                .add(Attributes.ATTACK_DAMAGE, 8.5D)
                .add(Attributes.ARMOR, 8.0D)
                .add(Attributes.ARMOR_TOUGHNESS, 4.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.65D)
                .add(Attributes.FOLLOW_RANGE, 44.0D);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_PHASE, 1);
        this.entityData.define(DATA_CHANNELING, false);
        this.entityData.define(DATA_ATTACK_STATE, 0);
    }

    public int getPhase() {
        return this.entityData.get(DATA_PHASE);
    }

    public boolean isChanneling() {
        return this.entityData.get(DATA_CHANNELING);
    }

    public int getSyncedAttackState() {
        return this.entityData.get(DATA_ATTACK_STATE);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 5, state -> {
            int atk = this.getSyncedAttackState();
            if (atk == AttackState.PHASE_TRANSITION.ordinal()) return state.setAndContinue(ANIM_PHASE);
            if (atk == AttackState.P1_CRESCENT_DASH.ordinal()) return state.setAndContinue(ANIM_CRESCENT_DASH);
            if (atk == AttackState.P1_LUMEN_PILLARS.ordinal() || atk == AttackState.P2_LUMINIZE_TEMPEST.ordinal()) {
                return state.setAndContinue(ANIM_LUMEN_PILLARS);
            }
            if (atk == AttackState.P1_WING_WAVES.ordinal() || atk == AttackState.P1_REFRACTION_RING.ordinal()
                    || atk == AttackState.P2_VOID_BLOOM.ordinal()) {
                return state.setAndContinue(ANIM_WING_WAVES);
            }
            if (atk == AttackState.P2_CROSS_BLADES.ordinal()) return state.setAndContinue(ANIM_CROSS_BLADES);
            if (atk == AttackState.P2_SOAR_ENTRY_SLAM.ordinal()) return state.setAndContinue(ANIM_SOAR_DIVE);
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
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.2D, true));
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.85D));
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
        this.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.MOONLIGHT_WHISPER.get()));
        this.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(ModItems.VOID_RADIANCE.get()));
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
    public boolean hurt(DamageSource source, float amount) {
        if (!this.level().isClientSide && source.getEntity() != null) {
            this.ticksSinceAttacked = 0;
        }
        if (source.is(DamageTypes.IN_FIRE) || source.is(DamageTypes.ON_FIRE) || source.is(DamageTypes.LAVA)) {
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
        this.spawnAtLocation(new ItemStack(ModItems.MOONLIGHT_KEY.get(), 1));
        int cores = 3 + this.random.nextInt(4);
        this.spawnAtLocation(new ItemStack(ModItems.LUMEN_CORE.get(), cores));
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide) {
            return;
        }

        if (this.getMainHandItem().isEmpty()) {
            this.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.MOONLIGHT_WHISPER.get()));
        }
        if (this.getOffhandItem().isEmpty()) {
            this.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(ModItems.VOID_RADIANCE.get()));
        }

        this.bossEvent.setProgress(this.getHealth() / this.getMaxHealth());

        if (!(this.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        this.ticksSinceAttacked++;
        if (this.ticksSinceAttacked >= PASSIVE_HEAL_DELAY_TICKS && this.getHealth() < this.getMaxHealth()) {
            if (this.tickCount % 20 == 0) {
                this.heal(2.5F);
            }
        }

        if (this.getPhase() == 1 && this.getHealth() <= this.getMaxHealth() * 0.5F
                && this.attackState != AttackState.PHASE_TRANSITION) {
            startPhaseTransition(serverLevel);
            enforceArenaBounds();
            return;
        }

        LivingEntity target = this.getTarget();
        if (target == null || !target.isAlive() || !isWithinArena(target.position())) {
            this.setTarget(null);
            if (this.attackState != AttackState.NONE) {
                endAttack();
            }
            enforceArenaBounds();
            return;
        }

        if (this.attackState != AttackState.NONE) {
            tickCurrentAttack(serverLevel, target);
            enforceArenaBounds();
            return;
        }

        if (this.actionCooldown > 0) {
            this.actionCooldown--;
            enforceArenaBounds();
            return;
        }

        chooseNextAttack();
        enforceArenaBounds();
    }

    private void startPhaseTransition(ServerLevel level) {
        this.entityData.set(DATA_PHASE, 2);
        this.bossEvent.setName(Component.translatable("entity.remielle.remielle_boss.phase2"));
        this.bossEvent.setColor(BossEvent.BossBarColor.PURPLE);
        this.attackState = AttackState.PHASE_TRANSITION;
        this.entityData.set(DATA_ATTACK_STATE, AttackState.PHASE_TRANSITION.ordinal());
        this.attackTick = 0;
        this.entityData.set(DATA_CHANNELING, true);
        this.setNoGravity(true);
        this.setDeltaMovement(0, 0.35, 0);
        level.playSound(null, this.blockPosition(), SoundEvents.TRIDENT_THUNDER, SoundSource.HOSTILE, 1.3F, 0.9F);
    }

    private void chooseNextAttack() {
        this.attackTick = 0;
        this.markers.clear();
        this.wavePos.clear();
        this.waveDir.clear();

        int choice = this.attackIndex % 4;
        this.attackIndex++;
        if (getPhase() == 1) {
            this.attackState = switch (choice) {
                case 0 -> AttackState.P1_CRESCENT_DASH;
                case 1 -> AttackState.P1_LUMEN_PILLARS;
                case 2 -> AttackState.P1_WING_WAVES;
                default -> AttackState.P1_REFRACTION_RING;
            };
        } else {
            this.attackState = switch (choice) {
                case 0 -> AttackState.P2_CROSS_BLADES;
                case 1 -> AttackState.P2_LUMINIZE_TEMPEST;
                case 2 -> AttackState.P2_SOAR_ENTRY_SLAM;
                default -> AttackState.P2_VOID_BLOOM;
            };
        }
        this.entityData.set(DATA_ATTACK_STATE, this.attackState.ordinal());
    }

    private void endAttack() {
        this.attackState = AttackState.NONE;
        this.entityData.set(DATA_ATTACK_STATE, 0);
        this.attackTick = 0;
        this.entityData.set(DATA_CHANNELING, false);
        this.setNoGravity(false);
        this.actionCooldown = getPhase() == 1 ? 24 : 18;
    }

    private void tickCurrentAttack(ServerLevel level, LivingEntity target) {
        this.attackTick++;
        switch (this.attackState) {
            case PHASE_TRANSITION -> tickPhaseTransition(level);
            case P1_CRESCENT_DASH -> tickP1CrescentDash(level, target);
            case P1_LUMEN_PILLARS -> tickP1LumenPillars(level, target);
            case P1_WING_WAVES -> tickP1WingWaves(level, target);
            case P1_REFRACTION_RING -> tickP1RefractionRing(level);
            case P2_CROSS_BLADES -> tickP2CrossBlades(level, target);
            case P2_LUMINIZE_TEMPEST -> tickP2LuminizeTempest(level, target);
            case P2_SOAR_ENTRY_SLAM -> tickP2SoarEntrySlam(level, target);
            case P2_VOID_BLOOM -> tickP2VoidBloom(level);
            default -> endAttack();
        }
    }

    private void tickPhaseTransition(ServerLevel level) {
        if (this.attackTick < 22) {
            this.setDeltaMovement(0, this.attackTick < 10 ? 0.14 : 0.0, 0);
            if (this.attackTick % 2 == 0) {
                RemielleAbilities.spawnRing(level, this.position().add(0, 0.3, 0), 2.5 + attackTick * 0.2, 24, LUMEN_PINK);
            }
        } else if (this.attackTick == 22) {
            this.setNoGravity(false);
            Vec3 c = this.position();
            level.sendParticles(ParticleTypes.FLASH, c.x, c.y + 1.2, c.z, 3, 0.25, 0.25, 0.25, 0);
            RemielleAbilities.spawnLuminizePillar(level, c, 2.8);
            damageLumenArea(level, c, 7.5, 9.5F, 1.0, false);
            endAttack();
        }
    }

    private void tickP1CrescentDash(ServerLevel level, LivingEntity target) {
        if (this.attackTick == 1 || this.attackTick == 18) {
            Vec3 dir = target.position().subtract(this.position()).normalize();
            this.setDeltaMovement(dir.x * 1.45, 0.14, dir.z * 1.45);
            level.playSound(null, this.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.HOSTILE, 0.9F, 1.3F);
        } else if (this.attackTick == 8 || this.attackTick == 25) {
            this.swing(InteractionHand.MAIN_HAND, true);
            this.swing(InteractionHand.OFF_HAND, true);
            RemielleAbilities.spawnXSlash(level, this.position().add(0, 1.1, 0));
            damageLumenArea(level, this.position(), 3.6, 8.0F, 0.45, false);
        } else if (this.attackTick >= 32) {
            endAttack();
        }
    }

    private void tickP1LumenPillars(ServerLevel level, LivingEntity target) {
        if (this.attackTick == 1 || this.attackTick == 13 || this.attackTick == 25) {
            this.markers.add(target.position());
        }
        if (this.attackTick % 3 == 0) {
            for (Vec3 m : this.markers) {
                RemielleAbilities.spawnRing(level, m.add(0, 0.15, 0), 2.2, 16, LUMEN_VIOLET);
            }
        }
        if (this.attackTick == 12 && !this.markers.isEmpty()) {
            eruptPillarAt(level, this.markers.get(0), 8.5F);
        } else if (this.attackTick == 24 && this.markers.size() >= 2) {
            eruptPillarAt(level, this.markers.get(1), 8.5F);
        } else if (this.attackTick == 36 && this.markers.size() >= 3) {
            eruptPillarAt(level, this.markers.get(2), 9.0F);
            endAttack();
        } else if (this.attackTick > 40) {
            endAttack();
        }
    }

    private void tickP1WingWaves(ServerLevel level, LivingEntity target) {
        if (this.attackTick == 1) {
            this.entityData.set(DATA_CHANNELING, true);
            for (int i = -1; i <= 1; i++) {
                Vec3 dir = target.position().subtract(this.position()).normalize()
                        .yRot((float) (i * 0.35));
                this.wavePos.add(this.position().add(0, 1.1, 0));
                this.waveDir.add(new Vec3(dir.x, 0, dir.z).normalize());
            }
        }
        if (this.attackTick >= 4 && this.attackTick <= 26) {
            for (int i = 0; i < this.wavePos.size(); i++) {
                Vec3 p = this.wavePos.get(i).add(this.waveDir.get(i).scale(0.65));
                this.wavePos.set(i, p);
                level.sendParticles(LUMEN_PINK, p.x, p.y, p.z, 3, 0.12, 0.25, 0.12, 0.01);
                damageLumenArea(level, p, 1.8, 7.5F, 0.3, false);
            }
        }
        if (this.attackTick >= 28) {
            endAttack();
        }
    }

    private void tickP1RefractionRing(ServerLevel level) {
        if (this.attackTick < 15) {
            RemielleAbilities.spawnRing(level, this.position().add(0, 0.25, 0), 1.5 + attackTick * 0.3, 24, LUMEN_ICE);
        } else if (this.attackTick == 15) {
            RemielleAbilities.spawnRing(level, this.position().add(0, 0.3, 0), 6.2, 40, LUMEN_PINK);
            damageLumenArea(level, this.position(), 6.2, 8.5F, 0.7, true);
            endAttack();
        }
    }

    private void tickP2CrossBlades(ServerLevel level, LivingEntity target) {
        if (this.attackTick == 1 || this.attackTick == 12 || this.attackTick == 23) {
            Vec3 dir = target.position().subtract(this.position()).normalize();
            this.setDeltaMovement(dir.x * 1.65, 0.18, dir.z * 1.65);
        } else if (this.attackTick == 7 || this.attackTick == 18 || this.attackTick == 29) {
            this.swing(InteractionHand.MAIN_HAND, true);
            this.swing(InteractionHand.OFF_HAND, true);
            RemielleAbilities.spawnXSlash(level, this.position().add(0, 1.15, 0));
            damageLumenArea(level, this.position(), 4.2, 9.5F, 0.55, false);
        } else if (this.attackTick >= 34) {
            endAttack();
        }
    }

    private void tickP2LuminizeTempest(ServerLevel level, LivingEntity target) {
        if (this.attackTick % 7 == 1 && this.markers.size() < 5) {
            this.markers.add(target.position());
        }
        if (this.attackTick % 7 == 0 && !this.markers.isEmpty()) {
            Vec3 p = this.markers.remove(0);
            eruptPillarAt(level, p, 10.0F);
        }
        if (this.attackTick >= 42) {
            endAttack();
        }
    }

    private void tickP2SoarEntrySlam(ServerLevel level, LivingEntity target) {
        if (this.attackTick == 1) {
            this.entityData.set(DATA_CHANNELING, true);
            this.setNoGravity(true);
            this.setDeltaMovement(0, 0.65, 0);
        } else if (this.attackTick < 22) {
            this.setDeltaMovement(0, this.attackTick < 9 ? 0.18 : 0.0, 0);
            RemielleAbilities.spawnRing(level, target.position().add(0, 0.15, 0), 4.5, 24, LUMEN_PINK);
        } else if (this.attackTick == 22) {
            this.setNoGravity(false);
            Vec3 delta = target.position().subtract(this.position());
            double len = Math.max(0.1, delta.length());
            this.setDeltaMovement(delta.scale(Math.min(2.2, len * 0.45) / len));
        } else if (this.attackTick == 29 || this.onGround()) {
            Vec3 c = this.position();
            RemielleAbilities.spawnRing(level, c.add(0, 0.35, 0), 6.2, 42, LUMEN_PINK);
            RemielleAbilities.spawnLuminizePillar(level, c, 2.8);
            damageLumenArea(level, c, 6.2, 12.5F, 1.1, true);
            endAttack();
        } else if (this.attackTick > 38) {
            endAttack();
        }
    }

    private void tickP2VoidBloom(ServerLevel level) {
        if (this.attackTick < 18) {
            RemielleAbilities.spawnRing(level, this.position().add(0, 0.4, 0), 1.8 + attackTick * 0.32, 28, LUMEN_VIOLET);
        } else if (this.attackTick == 18) {
            Vec3 c = this.position();
            RemielleAbilities.spawnRing(level, c.add(0, 0.35, 0), 7.5, 48, LUMEN_ICE);
            level.sendParticles(ParticleTypes.FLASH, c.x, c.y + 1.2, c.z, 2, 0.25, 0.25, 0.25, 0);
            damageLumenArea(level, c, 7.5, 10.5F, 1.2, true);
            endAttack();
        }
    }

    private void eruptPillarAt(ServerLevel level, Vec3 pos, float damage) {
        RemielleAbilities.spawnLuminizePillar(level, pos, 2.0);
        level.playSound(null, BlockPos.containing(pos), SoundEvents.AMETHYST_BLOCK_CHIME,
                SoundSource.HOSTILE, 1.0F, 1.25F);
        damageLumenArea(level, pos, 2.6, damage, 0.35, false);
    }

    private void damageLumenArea(ServerLevel level, Vec3 center, double radius, float damage,
                                 double knockback, boolean applyStun) {
        List<LivingEntity> hits = level.getEntitiesOfClass(LivingEntity.class,
                new AABB(center, center).inflate(radius, 3.0, radius),
                e -> e != this && e.isAlive() && !e.isAlliedTo(this));
        for (LivingEntity e : hits) {
            e.hurt(this.damageSources().indirectMagic(this, this), damage);
            if (knockback > 0) {
                Vec3 kb = e.position().subtract(center);
                if (kb.lengthSqr() > 1e-4) {
                    kb = kb.normalize();
                    e.push(kb.x * knockback, 0.25, kb.z * knockback);
                }
            }
            if (applyStun) {
                RemielleAbilities.applyStun(e, 30); // 1.5s stun
            }
        }
    }

    private boolean isWithinArena(Vec3 pos) {
        if (this.arenaCenter == null) return true;
        double dx = pos.x - (this.arenaCenter.getX() + 0.5);
        double dz = pos.z - (this.arenaCenter.getZ() + 0.5);
        return dx * dx + dz * dz <= ARENA_TARGET_RADIUS * ARENA_TARGET_RADIUS;
    }

    private void enforceArenaBounds() {
        if (this.arenaCenter == null) return;
        double cx = this.arenaCenter.getX() + 0.5;
        double cz = this.arenaCenter.getZ() + 0.5;
        double dx = this.getX() - cx;
        double dz = this.getZ() - cz;
        if (dx * dx + dz * dz > ARENA_BOSS_RADIUS * ARENA_BOSS_RADIUS) {
            this.teleportTo(cx, this.arenaCenter.getY() + 1.0, cz);
            this.setDeltaMovement(Vec3.ZERO);
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Phase", getPhase());
        if (this.arenaCenter != null) {
            tag.putInt("ACX", this.arenaCenter.getX());
            tag.putInt("ACY", this.arenaCenter.getY());
            tag.putInt("ACZ", this.arenaCenter.getZ());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Phase")) {
            this.entityData.set(DATA_PHASE, tag.getInt("Phase"));
        }
        if (tag.contains("ACX")) {
            this.arenaCenter = new BlockPos(tag.getInt("ACX"), tag.getInt("ACY"), tag.getInt("ACZ"));
            this.restrictTo(this.arenaCenter, 15);
        }
    }
}
