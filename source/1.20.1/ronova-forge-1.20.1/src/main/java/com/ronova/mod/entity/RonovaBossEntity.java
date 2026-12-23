package com.ronova.mod.entity;

import com.ronova.mod.ability.RonovaAbilities;
import com.ronova.mod.item.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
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
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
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

/**
 * Ronova, Ruler of Death — fights unarmed using Crimson Sky Rifts, Death Eyes, and Curses.
 * Drops only Death Realm Key + Tuonetar Ash on death (chest remains solely on the Sanctum altar).
 */
public class RonovaBossEntity extends Monster implements GeoEntity {
    private static final EntityDataAccessor<Integer> DATA_PHASE =
            SynchedEntityData.defineId(RonovaBossEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_CHANNELING =
            SynchedEntityData.defineId(RonovaBossEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_ATTACK_STATE =
            SynchedEntityData.defineId(RonovaBossEntity.class, EntityDataSerializers.INT);

    private static final RawAnimation ANIM_IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation ANIM_WALK = RawAnimation.begin().thenLoop("walk");
    private static final RawAnimation ANIM_PHASE = RawAnimation.begin().thenPlay("phase_transition");
    private static final RawAnimation ANIM_SHADOW_DASH = RawAnimation.begin().thenPlay("shadow_dash");
    private static final RawAnimation ANIM_EYE_VOLLEY = RawAnimation.begin().thenPlay("eye_volley");
    private static final RawAnimation ANIM_RIFT_BEAM = RawAnimation.begin().thenPlay("rift_beam");
    private static final RawAnimation ANIM_SKY_EDICT = RawAnimation.begin().thenPlay("sky_edict");

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

    private static final DustParticleOptions CRIMSON_DUST =
            new DustParticleOptions(new Vector3f(0.90F, 0.06F, 0.16F), 1.65F);
    private static final DustParticleOptions GOLD_EYE_DUST =
            new DustParticleOptions(new Vector3f(1.0F, 0.76F, 0.25F), 1.45F);
    private static final DustParticleOptions VOID_DUST =
            new DustParticleOptions(new Vector3f(0.10F, 0.03F, 0.07F), 1.55F);

    private enum AttackState {
        NONE,
        PHASE_TRANSITION,
        P1_SHADOW_DASH,
        P1_EYE_VOLLEY,
        P1_TUONELA_RING,
        P2_RIFT_BEAM,
        P2_SKY_EDICT,
        P2_FIVE_EYE_FAN
    }

    private final ServerBossEvent bossEvent = new ServerBossEvent(
            Component.translatable("entity.ronova.ronova_boss"),
            BossEvent.BossBarColor.RED,
            BossEvent.BossBarOverlay.NOTCHED_10
    );

    private AttackState attackState = AttackState.NONE;
    private int attackTick = 0;
    private int actionCooldown = 36;
    private int attackIndex = 0;
    private int ticksOutOfCombat = 0;

    private static final double ARENA_BOSS_RADIUS = 15.5D;
    private static final double ARENA_TARGET_RADIUS = 18.0D;

    private Vec3 beamTargetPos = Vec3.ZERO;
    private final List<Vec3> edictZones = new ArrayList<>();
    @Nullable
    private BlockPos arenaCenter = null;

    public RonovaBossEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 9000;
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 200.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.34D)
                .add(Attributes.ATTACK_DAMAGE, 8.5D)
                .add(Attributes.ARMOR, 8.0D)
                .add(Attributes.ARMOR_TOUGHNESS, 4.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.70D)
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
            if (atk == AttackState.P1_SHADOW_DASH.ordinal()) return state.setAndContinue(ANIM_SHADOW_DASH);
            if (atk == AttackState.P1_EYE_VOLLEY.ordinal() || atk == AttackState.P2_FIVE_EYE_FAN.ordinal()) {
                return state.setAndContinue(ANIM_EYE_VOLLEY);
            }
            if (atk == AttackState.P1_TUONELA_RING.ordinal() || atk == AttackState.P2_RIFT_BEAM.ordinal()) {
                return state.setAndContinue(ANIM_RIFT_BEAM);
            }
            if (atk == AttackState.P2_SKY_EDICT.ordinal()) return state.setAndContinue(ANIM_SKY_EDICT);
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
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.12D, true));
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8D));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 16.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false,
                target -> this.isWithinArena(target.position())));
    }

    private boolean isWithinArena(Vec3 pos) {
        if (this.arenaCenter == null) {
            return true;
        }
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
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!(this.level() instanceof ServerLevel sl)) return;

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
            this.entityData.set(DATA_ATTACK_STATE, AttackState.PHASE_TRANSITION.ordinal());
            this.attackTick = 0;
            this.entityData.set(DATA_CHANNELING, true);
            sl.addFreshEntity(new CrimsonRiftEntity(sl, this.getX(), this.getY() + 6.5, this.getZ(),
                    7.5F, true, this.getYRot(), 46));
            for (ServerPlayer sp : this.bossEvent.getPlayers()) {
                sp.displayClientMessage(Component.translatable("message.ronova.boss_phase2"), true);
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
            chooseNextAttack(sl, target);
        }
    }

    private void chooseNextAttack(ServerLevel sl, LivingEntity target) {
        double dist = this.distanceTo(target);
        this.attackTick = 0;
        this.attackIndex++;

        if (this.getPhase() == 1) {
            int roll = this.attackIndex % 3;
            if (roll == 0 && dist < 11.0) {
                this.attackState = AttackState.P1_SHADOW_DASH;
            } else if (roll == 1) {
                this.attackState = AttackState.P1_EYE_VOLLEY;
            } else {
                this.attackState = AttackState.P1_TUONELA_RING;
            }
            this.actionCooldown = 48;
        } else {
            int roll = this.attackIndex % 3;
            if (roll == 0) {
                this.attackState = AttackState.P2_RIFT_BEAM;
                this.beamTargetPos = target.position().add(0, target.getBbHeight() * 0.5, 0);
            } else if (roll == 1) {
                this.attackState = AttackState.P2_SKY_EDICT;
                this.edictZones.clear();
                Vec3 tp = target.position();
                this.edictZones.add(tp);
                this.edictZones.add(tp.add(3.5, 0, 0));
                this.edictZones.add(tp.add(-2.5, 0, 3.0));
                sl.addFreshEntity(new CrimsonRiftEntity(sl, tp.x, tp.y + 6.0, tp.z,
                        6.5F, true, this.getYRot(), 40));
            } else {
                this.attackState = AttackState.P2_FIVE_EYE_FAN;
            }
            this.actionCooldown = 42;
        }
        this.entityData.set(DATA_CHANNELING, true);
        this.entityData.set(DATA_ATTACK_STATE, this.attackState.ordinal());
    }

    private void tickSpecialAttack(ServerLevel sl) {
        this.attackTick++;
        LivingEntity target = this.getTarget();
        if (target != null) {
            this.getLookControl().setLookAt(target, 30.0F, 30.0F);
        }

        switch (this.attackState) {
            case PHASE_TRANSITION -> {
                this.setDeltaMovement(0.0, 0.04, 0.0);
                if (this.attackTick % 3 == 0) {
                    RonovaAbilities.spawnCrimsonRing(sl, this.position().add(0, 0.5, 0),
                            1.5 + this.attackTick * 0.25, 28);
                }
                if (this.attackTick == 20) {
                    sl.playSound(null, this.blockPosition(), SoundEvents.WITHER_SPAWN,
                            SoundSource.HOSTILE, 1.0F, 0.72F);
                    for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(6.0))) {
                        if (e != this && e instanceof Player p) {
                            Vec3 push = p.position().subtract(this.position()).normalize();
                            p.setDeltaMovement(push.x * 1.1, 0.4, push.z * 1.1);
                            p.hurtMarked = true;
                            p.hurt(this.damageSources().mobAttack(this), 6.0F);
                        }
                    }
                    finishAttack();
                }
            }
            case P1_SHADOW_DASH -> {
                if (this.attackTick == 10 && target != null) {
                    Vec3 dir = target.position().subtract(this.position());
                    Vec3 horiz = new Vec3(dir.x, 0, dir.z).normalize();
                    this.setDeltaMovement(horiz.scale(1.45).add(0, 0.2, 0));
                    sl.playSound(null, this.blockPosition(), SoundEvents.ENDERMAN_TELEPORT,
                            SoundSource.HOSTILE, 0.9F, 0.8F);
                }
                if (this.attackTick >= 10 && this.attackTick <= 16) {
                    sl.sendParticles(CRIMSON_DUST, this.getX(), this.getY() + 1.0, this.getZ(), 6, 0.3, 0.4, 0.3, 0.02);
                    if (this.attackTick == 15) {
                        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(2.6))) {
                            if (e != this && e instanceof Player) {
                                e.hurt(this.damageSources().mobAttack(this), 9.0F);
                                e.addEffect(new MobEffectInstance(MobEffects.WITHER, 40, 0));
                            }
                        }
                    }
                }
                if (this.attackTick >= 20) finishAttack();
            }
            case P1_EYE_VOLLEY -> {
                if ((this.attackTick == 8 || this.attackTick == 14 || this.attackTick == 20) && target != null) {
                    fireEyeAt(sl, target, 6.0F, 0.0F);
                }
                if (this.attackTick >= 26) finishAttack();
            }
            case P1_TUONELA_RING -> {
                double radius = 1.5 + this.attackTick * 0.35;
                if (this.attackTick <= 22 && this.attackTick % 2 == 0) {
                    RonovaAbilities.spawnCrimsonRing(sl, this.position().add(0, 0.35, 0), radius, 26);
                }
                if (this.attackTick == 16) {
                    sl.playSound(null, this.blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.HOSTILE, 1.0F, 0.65F);
                    for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(6.5))) {
                        if (e != this && e instanceof Player && e.onGround()) {
                            e.hurt(this.damageSources().indirectMagic(this, this), 7.5F);
                            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1));
                        }
                    }
                }
                if (this.attackTick >= 24) finishAttack();
            }
            case P2_RIFT_BEAM -> {
                Vec3 start = this.getEyePosition();
                if (this.attackTick <= 20) {
                    if (target != null && this.attackTick < 14) {
                        this.beamTargetPos = this.beamTargetPos.lerp(
                                target.position().add(0, target.getBbHeight() * 0.5, 0), 0.25);
                    }
                    Vec3 dir = this.beamTargetPos.subtract(start).normalize();
                    for (double d = 1.5; d <= 16.0; d += 1.4) {
                        Vec3 p = start.add(dir.scale(d));
                        sl.sendParticles(GOLD_EYE_DUST, p.x, p.y, p.z, 1, 0.02, 0.02, 0.02, 0.0);
                    }
                } else if (this.attackTick == 22) {
                    Vec3 dir = this.beamTargetPos.subtract(start).normalize();
                    sl.playSound(null, this.blockPosition(), SoundEvents.TRIDENT_THUNDER,
                            SoundSource.HOSTILE, 1.0F, 0.72F);
                    for (double d = 1.0; d <= 16.0; d += 0.8) {
                        Vec3 p = start.add(dir.scale(d));
                        sl.sendParticles(CRIMSON_DUST, p.x, p.y, p.z, 3, 0.14, 0.14, 0.14, 0.01);
                        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, new AABB(p, p).inflate(1.25))) {
                            if (e != this && e instanceof Player) {
                                e.hurt(this.damageSources().indirectMagic(this, this), 10.0F);
                                e.getPersistentData().putLong(RonovaAbilities.TAG_EROSION_UNTIL, sl.getGameTime() + 60L);
                            }
                        }
                    }
                }
                if (this.attackTick >= 28) finishAttack();
            }
            case P2_SKY_EDICT -> {
                this.setDeltaMovement(0.0, 0.03, 0.0);
                if (this.attackTick <= 20 && this.attackTick % 4 == 0) {
                    for (Vec3 z : this.edictZones) {
                        RonovaAbilities.spawnCrimsonRing(sl, z.add(0, 0.25, 0), 2.8, 20);
                    }
                }
                if (this.attackTick == 22) {
                    sl.playSound(null, this.blockPosition(), SoundEvents.GENERIC_EXPLODE,
                            SoundSource.HOSTILE, 0.9F, 0.78F);
                    for (Vec3 z : this.edictZones) {
                        for (double y = 0.2; y <= 5.0; y += 0.6) {
                            sl.sendParticles(CRIMSON_DUST, z.x, z.y + y, z.z, 2, 0.3, 0.1, 0.3, 0.0);
                        }
                        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, new AABB(z, z).inflate(3.0, 4.0, 3.0))) {
                            if (e != this && e instanceof Player) {
                                e.hurt(this.damageSources().indirectMagic(this, this), 8.5F);
                                RonovaAbilities.applyStun(e, 20L);
                            }
                        }
                    }
                }
                if (this.attackTick >= 28) finishAttack();
            }
            case P2_FIVE_EYE_FAN -> {
                if (this.attackTick == 12 && target != null) {
                    for (int i = -2; i <= 2; i++) {
                        fireEyeAt(sl, target, 5.5F, i * 14.0F);
                    }
                }
                if (this.attackTick >= 20) finishAttack();
            }
            default -> finishAttack();
        }
    }

    private void fireEyeAt(ServerLevel sl, LivingEntity target, float damage, float yawOffsetDeg) {
        CrimsonEyeProjectileEntity eye = new CrimsonEyeProjectileEntity(sl, this, damage, true);
        Vec3 dir = target.position().add(0, target.getBbHeight() * 0.5, 0)
                .subtract(this.getEyePosition()).normalize();
        float rad = yawOffsetDeg * Mth.DEG_TO_RAD;
        double cos = Math.cos(rad);
        double sin = Math.sin(rad);
        Vec3 rotated = new Vec3(dir.x * cos - dir.z * sin, dir.y, dir.x * sin + dir.z * cos).normalize();
        eye.setPos(this.getX() + rotated.x * 0.8, this.getEyeY() - 0.1, this.getZ() + rotated.z * 0.8);
        eye.shoot(rotated.x, rotated.y, rotated.z, 1.35F, 0.5F);
        sl.addFreshEntity(eye);
        sl.playSound(null, this.blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.HOSTILE, 0.7F, 0.72F);
    }

    private void finishAttack() {
        this.attackState = AttackState.NONE;
        this.entityData.set(DATA_ATTACK_STATE, 0);
        this.attackTick = 0;
        this.entityData.set(DATA_CHANNELING, false);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypes.IN_WALL) || source.is(DamageTypes.FALL) || source.is(DamageTypes.WITHER)) {
            return false;
        }
        return super.hurt(source, amount);
    }

    @Override
    public boolean doHurtTarget(net.minecraft.world.entity.Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit && target instanceof LivingEntity le && this.level() instanceof ServerLevel sl) {
            le.addEffect(new MobEffectInstance(MobEffects.WITHER, 40, 0));
            sl.sendParticles(VOID_DUST, le.getX(), le.getY() + 1.0, le.getZ(), 8, 0.25, 0.25, 0.25, 0.02);
        }
        return hit;
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        // Only Key + Ash drop on death (chest remains solely on the Sanctum altar)
        this.spawnAtLocation(new ItemStack(ModItems.DEATH_REALM_KEY.get(), 1));
        int ashCount = 4 + this.random.nextInt(4);
        this.spawnAtLocation(new ItemStack(ModItems.TUONETAR_ASH.get(), ashCount));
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
        if (tag.contains("Phase")) {
            this.entityData.set(DATA_PHASE, Math.max(1, tag.getInt("Phase")));
        }
        if (tag.contains("ArenaX")) {
            this.setArenaCenter(new BlockPos(tag.getInt("ArenaX"), tag.getInt("ArenaY"), tag.getInt("ArenaZ")));
        }
    }
}
