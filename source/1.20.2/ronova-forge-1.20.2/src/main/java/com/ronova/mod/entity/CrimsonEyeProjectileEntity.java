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

public class CrimsonEyeProjectileEntity extends ThrowableProjectile {
    private static final EntityDataAccessor<Float> DATA_DAMAGE =
            SynchedEntityData.defineId(CrimsonEyeProjectileEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> DATA_FROM_BOSS =
            SynchedEntityData.defineId(CrimsonEyeProjectileEntity.class, EntityDataSerializers.BOOLEAN);

    private static final DustParticleOptions EYE_CRIMSON =
            new DustParticleOptions(new Vector3f(0.92F, 0.08F, 0.18F), 1.35F);
    private static final DustParticleOptions EYE_GOLD =
            new DustParticleOptions(new Vector3f(1.0F, 0.78F, 0.28F), 1.10F);

    private int lifeTicks = 0;

    public CrimsonEyeProjectileEntity(EntityType<? extends ThrowableProjectile> type, Level level) {
        super(type, level);
    }

    public CrimsonEyeProjectileEntity(Level level, LivingEntity owner, float damage, boolean fromBoss) {
        super(ModEntities.CRIMSON_EYE_PROJECTILE.get(), owner, level);
        this.entityData.set(DATA_DAMAGE, damage);
        this.entityData.set(DATA_FROM_BOSS, fromBoss);
        this.setNoGravity(true);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_DAMAGE, 4.5F);
        this.entityData.define(DATA_FROM_BOSS, false);
    }

    @Override
    protected float getGravity() {
        return 0.0F;
    }

    public boolean isFromBoss() {
        return this.entityData.get(DATA_FROM_BOSS);
    }

    @Override
    public void tick() {
        super.tick();
        this.lifeTicks++;
        if (!this.level().isClientSide) {
            if (this.lifeTicks >= 34) {
                this.discard();
                return;
            }
            if (this.level() instanceof ServerLevel sl && this.tickCount % 2 == 0) {
                sl.sendParticles(EYE_CRIMSON, this.getX(), this.getY(), this.getZ(),
                        2, 0.06, 0.06, 0.06, 0.0);
                sl.sendParticles(EYE_GOLD, this.getX(), this.getY(), this.getZ(),
                        1, 0.02, 0.02, 0.02, 0.0);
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
            if (owner instanceof LivingEntity livingOwner) {
                target.hurt(this.damageSources().indirectMagic(this, livingOwner), dmg);
            } else {
                target.hurt(this.damageSources().magic(), dmg);
            }

            if (owner instanceof ServerPlayer sp && this.level() instanceof ServerLevel sl) {
                RonovaAbilities.applyWitherSeal(sp, sl, target, 1);
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 1));
                target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 80, 0, false, false));
                RonovaAbilities.tryThresholdExecution(sp, target);
            } else if (isFromBoss()) {
                target.addEffect(new MobEffectInstance(MobEffects.WITHER, 50, 0));
            }

            if (this.level() instanceof ServerLevel sl) {
                Vec3 pos = target.position().add(0, target.getBbHeight() * 0.5, 0);
                sl.sendParticles(EYE_CRIMSON, pos.x, pos.y, pos.z, 16, 0.35, 0.35, 0.35, 0.04);
                sl.sendParticles(EYE_GOLD, pos.x, pos.y, pos.z, 8, 0.25, 0.25, 0.25, 0.03);
            }
            this.level().playSound(null, this.blockPosition(), SoundEvents.ENDER_EYE_DEATH,
                    SoundSource.NEUTRAL, 0.85F, 0.78F);
            this.discard();
        }
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        if (!this.level().isClientSide) {
            if (this.level() instanceof ServerLevel sl) {
                Vec3 p = result.getLocation();
                sl.sendParticles(EYE_CRIMSON, p.x, p.y, p.z, 10, 0.2, 0.2, 0.2, 0.02);
            }
            this.discard();
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putFloat("Damage", this.entityData.get(DATA_DAMAGE));
        tag.putBoolean("FromBoss", this.entityData.get(DATA_FROM_BOSS));
        tag.putInt("Life", this.lifeTicks);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Damage")) this.entityData.set(DATA_DAMAGE, tag.getFloat("Damage"));
        if (tag.contains("FromBoss")) this.entityData.set(DATA_FROM_BOSS, tag.getBoolean("FromBoss"));
        this.lifeTicks = tag.getInt("Life");
    }
}
