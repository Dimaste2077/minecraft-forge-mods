package com.doomslayer.mod.entity;

import com.doomslayer.mod.ability.DoomAbilities;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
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
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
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

public class CrucibleChainEntity extends ThrowableProjectile implements GeoEntity {
    private static final RawAnimation ANIM_FLYING = RawAnimation.begin().thenLoop("flying");
    private static final RawAnimation ANIM_HOOKED = RawAnimation.begin().thenPlayAndHold("hooked");
    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private static final EntityDataAccessor<Integer> DATA_OWNER_ID =
            SynchedEntityData.defineId(CrucibleChainEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_HOOKED =
            SynchedEntityData.defineId(CrucibleChainEntity.class, EntityDataSerializers.BOOLEAN);

    private static final DustParticleOptions CHAIN_SPARK =
            new DustParticleOptions(new Vector3f(1.0F, 0.25F, 0.12F), 1.2F);

    private static final double MAX_RANGE = 10.0;
    private Vec3 startOrigin = Vec3.ZERO;
    private int hookedTicksRemaining = 0;

    public CrucibleChainEntity(EntityType<? extends CrucibleChainEntity> type, Level level) {
        super(type, level);
        this.setNoGravity(true);
    }

    public CrucibleChainEntity(Level level, LivingEntity owner) {
        super(ModEntities.CRUCIBLE_CHAIN.get(), owner, level);
        this.setNoGravity(true);
        this.entityData.set(DATA_OWNER_ID, owner.getId());
        this.startOrigin = owner.getEyePosition();
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_OWNER_ID, -1);
        this.entityData.define(DATA_HOOKED, false);
    }

    public int getOwnerEntityId() {
        return this.entityData.get(DATA_OWNER_ID);
    }

    public boolean isHooked() {
        return this.entityData.get(DATA_HOOKED);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 4,
                state -> state.setAndContinue(this.isHooked() ? ANIM_HOOKED : ANIM_FLYING)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }

    @Override
    public void tick() {
        if (!this.level().isClientSide && this.isHooked()) {
            this.setDeltaMovement(Vec3.ZERO);
            hookedTicksRemaining--;
            if (hookedTicksRemaining <= 0) {
                this.discard();
            }
            return;
        }

        super.tick();

        if (!this.level().isClientSide) {
            Entity owner = this.getOwner();
            if (owner == null || !owner.isAlive()) {
                this.discard();
                return;
            }
            if (this.startOrigin == Vec3.ZERO) {
                this.startOrigin = owner.getEyePosition();
            }
            if (this.position().distanceTo(this.startOrigin) > MAX_RANGE) {
                this.discard();
                return;
            }
            if (this.level() instanceof ServerLevel sl) {
                sl.sendParticles(CHAIN_SPARK, this.getX(), this.getY(), this.getZ(), 1, 0.02, 0.02, 0.02, 0);
            }
        }
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        if (!super.canHitEntity(target)) return false;
        return !(target instanceof ArmorStand);
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        if (this.level().isClientSide || this.isHooked()) return;
        Vec3 hitPos = result.getLocation();
        this.setPos(hitPos.x, hitPos.y, hitPos.z);
        this.setDeltaMovement(Vec3.ZERO);
        this.entityData.set(DATA_HOOKED, true);
        this.hookedTicksRemaining = 8;

        if (this.getOwner() instanceof ServerPlayer player) {
            pullPlayerTo(player, hitPos, 1.55, 0.28);
            this.level().playSound(null, player.blockPosition(), SoundEvents.CHAIN_PLACE,
                    SoundSource.PLAYERS, 1.0F, 1.2F);
            this.level().playSound(null, result.getBlockPos(), SoundEvents.ANVIL_LAND,
                    SoundSource.PLAYERS, 0.45F, 1.7F);
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        if (this.level().isClientSide || this.isHooked()) return;
        Entity hitEntity = result.getEntity();
        Entity owner = this.getOwner();
        if (hitEntity == owner) return;

        Vec3 hitPos = result.getLocation();
        this.setPos(hitPos.x, hitPos.y, hitPos.z);
        this.setDeltaMovement(Vec3.ZERO);
        this.entityData.set(DATA_HOOKED, true);
        this.hookedTicksRemaining = 8;

        if (owner instanceof ServerPlayer player) {
            pullPlayerTo(player, hitEntity.getEyePosition(), 1.65, 0.22);
            if (hitEntity instanceof LivingEntity living) {
                if (living instanceof Player targetPlayer && targetPlayer.isBlocking()) {
                    targetPlayer.disableShield(true);
                }
                living.hurt(player.damageSources().playerAttack(player), 10.0F);
                living.setSecondsOnFire(2);
                living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 1)); // 1.5s Slowness II
                living.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 50, 0));         // 2.5s Weakness I
                DoomAbilities.recordAbilityHit(player, DoomAbilities.HIT_HOOK);
            }
            if (this.level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.FLAME, hitPos.x, hitPos.y, hitPos.z, 14, 0.25, 0.25, 0.25, 0.06);
                sl.sendParticles(CHAIN_SPARK, hitPos.x, hitPos.y, hitPos.z, 12, 0.25, 0.25, 0.25, 0.04);
            }
            this.level().playSound(null, hitEntity.blockPosition(), SoundEvents.TRIDENT_HIT,
                    SoundSource.PLAYERS, 1.0F, 1.1F);
            this.level().playSound(null, player.blockPosition(), SoundEvents.CHAIN_BREAK,
                    SoundSource.PLAYERS, 0.9F, 1.1F);
        }
    }

    private static void pullPlayerTo(ServerPlayer player, Vec3 targetPos, double speed, double extraLift) {
        Vec3 dir = targetPos.subtract(player.position());
        double len = dir.length();
        if (len > 0.05) {
            Vec3 vel = dir.normalize().scale(speed).add(0.0, extraLift, 0.0);
            player.setDeltaMovement(vel);
            player.hurtMarked = true;
            player.fallDistance = 0.0F;
            DoomAbilities.grantFallImmunity(player, 45);
        }
    }
}
