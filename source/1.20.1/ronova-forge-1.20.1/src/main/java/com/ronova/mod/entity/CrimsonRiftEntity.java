package com.ronova.mod.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * Visual 3D Crimson Rift with Ronova's glowing seven-petaled Eyes (Natlan sky rift motif).
 */
public class CrimsonRiftEntity extends Entity implements GeoEntity {
    private static final RawAnimation ANIM_PULSE = RawAnimation.begin().thenLoop("rift_pulse");
    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private static final EntityDataAccessor<Float> DATA_SCALE =
            SynchedEntityData.defineId(CrimsonRiftEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> DATA_SKY_MODE =
            SynchedEntityData.defineId(CrimsonRiftEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> DATA_YAW =
            SynchedEntityData.defineId(CrimsonRiftEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DATA_MAX_LIFE =
            SynchedEntityData.defineId(CrimsonRiftEntity.class, EntityDataSerializers.INT);

    public CrimsonRiftEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public CrimsonRiftEntity(Level level, double x, double y, double z, float scale, boolean skyMode, float yaw, int maxLife) {
        this(ModEntities.CRIMSON_RIFT.get(), level);
        this.setPos(x, y, z);
        this.entityData.set(DATA_SCALE, scale);
        this.entityData.set(DATA_SKY_MODE, skyMode);
        this.entityData.set(DATA_YAW, yaw);
        this.entityData.set(DATA_MAX_LIFE, maxLife);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_SCALE, 3.0F);
        this.entityData.define(DATA_SKY_MODE, true);
        this.entityData.define(DATA_YAW, 0.0F);
        this.entityData.define(DATA_MAX_LIFE, 40);
    }

    public float getRiftScale() {
        return this.entityData.get(DATA_SCALE);
    }

    public boolean isSkyMode() {
        return this.entityData.get(DATA_SKY_MODE);
    }

    public float getRiftYaw() {
        return this.entityData.get(DATA_YAW);
    }

    public int getMaxLife() {
        return this.entityData.get(DATA_MAX_LIFE);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 4, state -> state.setAndContinue(ANIM_PULSE)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide && this.tickCount >= this.getMaxLife()) {
            this.discard();
        }
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 9216.0D; // 96 blocks
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.contains("Scale")) this.entityData.set(DATA_SCALE, tag.getFloat("Scale"));
        if (tag.contains("SkyMode")) this.entityData.set(DATA_SKY_MODE, tag.getBoolean("SkyMode"));
        if (tag.contains("Yaw")) this.entityData.set(DATA_YAW, tag.getFloat("Yaw"));
        if (tag.contains("MaxLife")) this.entityData.set(DATA_MAX_LIFE, tag.getInt("MaxLife"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putFloat("Scale", this.getRiftScale());
        tag.putBoolean("SkyMode", this.isSkyMode());
        tag.putFloat("Yaw", this.getRiftYaw());
        tag.putInt("MaxLife", this.getMaxLife());
    }
}
