package com.ronova.mod.entity;

import com.ronova.mod.ability.RonovaAbilities;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

public class CrimsonEyeProjectileEntity extends ThrowableProjectile implements GeoEntity {
    private static final RawAnimation ANIM_SPIN = RawAnimation.begin().thenLoop("spin");
    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private static final EntityDataAccessor<Float> DATA_DAMAGE =
            SynchedEntityData.defineId(CrimsonEyeProjectileEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> DATA_FROM_BOSS =
            SynchedEntityData.defineId(CrimsonEyeProjectileEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_HEAVY =
            SynchedEntityData.defineId(CrimsonEyeProjectileEntity.class, EntityDataSerializers.BOOLEAN);

    private static final DustParticleOptions EYE_CRIMSON =
            new DustParticleOptions(new Vector3f(0.92F, 0.08F, 0.18F), 1.30F);
    private static final DustParticleOptions EYE_ROSE =
            new DustParticleOptions(new Vector3f(0.95F, 0.72F, 0.74F), 1.10F);

    private int lifeTicks = 0;
    private long castId = 0L;

    public void setCastId(long castId) {
        this.castId = castId;
    }

    public CrimsonEyeProjectileEntity(EntityType<? extends ThrowableProjectile> type, Level level) {
        super(type, level);
    }

    public CrimsonEyeProjectileEntity(Level level, LivingEntity owner, float damage, boolean fromBoss) {
        this(level, owner, damage, fromBoss, fromBoss);
    }

    public CrimsonEyeProjectileEntity(Level level, LivingEntity owner, float damage, boolean fromBoss, boolean heavy) {
        super(ModEntities.CRIMSON_EYE_PROJECTILE.get(), owner, level);
        this.entityData.set(DATA_DAMAGE, damage);
        this.entityData.set(DATA_FROM_BOSS, fromBoss);
        this.entityData.set(DATA_HEAVY, heavy);
        this.setNoGravity(true);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_DAMAGE, 3.0F);
        this.entityData.define(DATA_FROM_BOSS, false);
        this.entityData.define(DATA_HEAVY, false);
    }

    @Override
    protected float getGravity() {
        return 0.0F;
    }

    public boolean isFromBoss() {
        return this.entityData.get(DATA_FROM_BOSS);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 4, state -> state.setAndContinue(ANIM_SPIN)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }

    public boolean isHeavy() {
        return this.entityData.get(DATA_HEAVY);
    }

    @Override
    public void tick() {
        super.tick();
        this.lifeTicks++;
        if (!this.level().isClientSide) {
            if (this.lifeTicks >= 40) {
                this.discard();
                return;
            }
            if (this.level() instanceof ServerLevel sl && this.tickCount % 2 == 0) {
                sl.sendParticles(EYE_CRIMSON, this.getX(), this.getY(), this.getZ(),
                        1, 0.04, 0.04, 0.04, 0.0);
                if (this.isHeavy()) {
                    sl.sendParticles(EYE_ROSE, this.getX(), this.getY(), this.getZ(),
                            1, 0.02, 0.02, 0.02, 0.0);
                }
            }
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        if (this.level().isClientSide) {
            return;
        }
        Entity hit = result.getEntity();
        Entity owner = this.getOwner();
        if (hit == owner) {
            return;
        }

        if (hit instanceof LivingEntity target && target.isAlive()) {
            float dmg = this.entityData.get(DATA_DAMAGE);

            if (owner instanceof ServerPlayer sp && this.level() instanceof ServerLevel sl) {
                // Synergy bonus if target is already slowed or eroded
                if (!this.isHeavy() && (RonovaAbilities.isEroded(target) || target.hasEffect(MobEffects.MOVEMENT_SLOWDOWN))) {
                    dmg += 0.8F;
                }
                // Crossfire Gaze dual-eye X focal point bonus (+3.0 -> 9.0 before distance mod) + Slowness III
                boolean crossfireDoubleHit = false;
                if (this.isHeavy() && this.castId > 0L) {
                    CompoundTag td = target.getPersistentData();
                    long now = sl.getGameTime();
                    if (td.getLong("ronova_xfire_id") == this.castId && now - td.getLong("ronova_xfire_tick") <= 6L) {
                        dmg += 3.0F;
                        crossfireDoubleHit = true;
                        td.remove("ronova_xfire_id");
                        sl.sendParticles(EYE_ROSE, target.getX(), target.getY() + target.getBbHeight() * 0.65, target.getZ(),
                                14, 0.35, 0.35, 0.35, 0.04);
                    } else {
                        td.putLong("ronova_xfire_id", this.castId);
                        td.putLong("ronova_xfire_tick", now);
                    }
                }
                dmg = RonovaAbilities.applyDistanceSpellBonus(sp, target, dmg);
                target.invulnerableTime = 0;
                target.hurt(this.damageSources().indirectMagic(this, sp), dmg);

                RonovaAbilities.applySentenceMark(sp, sl, target, 1);
                if (this.isHeavy()) {
                    if (crossfireDoubleHit) {
                        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 2));
                    }
                    target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 100, 0, false, false));
                }
                RonovaAbilities.tryThresholdExecution(sp, target);
            } else if (owner instanceof LivingEntity livingOwner) {
                target.hurt(this.damageSources().indirectMagic(this, livingOwner), dmg);
                if (isFromBoss()) {
                    target.addEffect(new MobEffectInstance(MobEffects.WITHER, 50, 0));
                }
            } else {
                target.hurt(this.damageSources().magic(), dmg);
            }

            if (this.level() instanceof ServerLevel sl) {
                Vec3 pos = target.position().add(0, target.getBbHeight() * 0.5, 0);
                sl.sendParticles(EYE_CRIMSON, pos.x, pos.y, pos.z, 12, 0.28, 0.28, 0.28, 0.03);
                sl.sendParticles(EYE_ROSE, pos.x, pos.y, pos.z, 6, 0.2, 0.2, 0.2, 0.02);
            }
            this.level().playSound(null, this.blockPosition(), SoundEvents.ENDER_EYE_DEATH,
                    SoundSource.NEUTRAL, 0.75F, this.isHeavy() ? 0.72F : 1.15F);
            this.discard();
        }
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        if (!this.level().isClientSide) {
            if (this.level() instanceof ServerLevel sl) {
                Vec3 p = result.getLocation();
                sl.sendParticles(EYE_CRIMSON, p.x, p.y, p.z, 8, 0.16, 0.16, 0.16, 0.02);
            }
            this.discard();
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putFloat("Damage", this.entityData.get(DATA_DAMAGE));
        tag.putBoolean("FromBoss", this.entityData.get(DATA_FROM_BOSS));
        tag.putBoolean("Heavy", this.entityData.get(DATA_HEAVY));
        tag.putInt("Life", this.lifeTicks);
        tag.putLong("CastId", this.castId);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Damage")) this.entityData.set(DATA_DAMAGE, tag.getFloat("Damage"));
        if (tag.contains("FromBoss")) this.entityData.set(DATA_FROM_BOSS, tag.getBoolean("FromBoss"));
        if (tag.contains("Heavy")) this.entityData.set(DATA_HEAVY, tag.getBoolean("Heavy"));
        this.lifeTicks = tag.getInt("Life");
        this.castId = tag.getLong("CastId");
    }
}
