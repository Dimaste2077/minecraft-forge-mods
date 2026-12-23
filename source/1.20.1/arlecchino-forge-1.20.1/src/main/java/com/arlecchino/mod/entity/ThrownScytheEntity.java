package com.arlecchino.mod.entity;

import com.arlecchino.mod.ability.ArlecchinoAbilities;
import com.arlecchino.mod.item.ModItems;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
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
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

public class ThrownScytheEntity extends ThrowableItemProjectile implements GeoEntity {
    private static final RawAnimation ANIM_SPIN = RawAnimation.begin().thenLoop("spin");
    private static final RawAnimation ANIM_LANDED = RawAnimation.begin().thenLoop("landed");
    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private static final int STATE_OUT = 0;
    private static final int STATE_LANDED = 1;
    private static final int STATE_RETURNING = 2;

    private static final EntityDataAccessor<Boolean> DATA_SPINNING =
            SynchedEntityData.defineId(ThrownScytheEntity.class, EntityDataSerializers.BOOLEAN);

    private static final DustParticleOptions CRIMSON_DUST =
            new DustParticleOptions(new Vector3f(0.92F, 0.08F, 0.16F), 1.6F);
    private static final DustParticleOptions SCARLET_GLOW_DUST =
            new DustParticleOptions(new Vector3f(1.0F, 0.35F, 0.40F), 1.85F);

    private int state = STATE_OUT;
    private int stateTicks = 0;
    private boolean bossThrown = false;
    private ItemStack storedScythe = ItemStack.EMPTY;

    public ThrownScytheEntity(EntityType<? extends ThrowableItemProjectile> type, Level level) {
        super(type, level);
    }

    public ThrownScytheEntity(LivingEntity owner, Level level, ItemStack scytheStack) {
        this(owner, level, scytheStack, false);
    }

    public ThrownScytheEntity(LivingEntity owner, Level level, ItemStack scytheStack, boolean bossThrown) {
        super(ModEntities.THROWN_SCYTHE.get(), owner, level);
        this.bossThrown = bossThrown;
        this.storedScythe = bossThrown ? ItemStack.EMPTY : scytheStack.copy();
        this.setItem(scytheStack.copy());
        this.setSpinning(true);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_SPINNING, true);
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.CRIMSON_MOON_SCYTHE.get();
    }

    public boolean isSpinning() {
        return this.entityData.get(DATA_SPINNING);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 4,
                state -> state.setAndContinue(this.isSpinning() ? ANIM_SPIN : ANIM_LANDED)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }

    private void setSpinning(boolean spinning) {
        this.entityData.set(DATA_SPINNING, spinning);
    }

    @Override
    protected float getGravity() {
        return 0.025F;
    }

    @Override
    protected void onHit(HitResult result) {
        if (this.level().isClientSide || this.state != STATE_OUT) {
            return;
        }
        boolean stunnedEnemy = false;
        if (result instanceof EntityHitResult ehr) {
            if (ehr.getEntity() == this.getOwner()) {
                return;
            }
            if (ehr.getEntity() instanceof LivingEntity hitEntity && hitEntity.isAlive()) {
                if (!this.bossThrown) {
                    ArlecchinoAbilities.applyStun(hitEntity, 40L); // 2 seconds stun
                } else {
                    ArlecchinoAbilities.applyStun(hitEntity, 12L); // brief stagger on boss scythe hit
                }
                stunnedEnemy = true;
            }
        }
        detonateAndLand(result.getLocation(), stunnedEnemy);
    }

    private void detonateAndLand(Vec3 pos, boolean returnImmediately) {
        this.state = returnImmediately ? STATE_RETURNING : STATE_LANDED;
        this.stateTicks = 0;
        this.setDeltaMovement(Vec3.ZERO);
        this.setNoGravity(true);
        this.noPhysics = true;
        this.setSpinning(returnImmediately);
        this.setPos(pos.x, pos.y + 0.15, pos.z);
        if (returnImmediately && this.level() instanceof ServerLevel sl) {
            sl.playSound(null, this.blockPosition(), SoundEvents.TRIDENT_RETURN,
                    SoundSource.PLAYERS, 0.9F, 0.85F);
        }

        if (this.level() instanceof ServerLevel serverLevel) {
            Entity owner = this.getOwner();
            serverLevel.explode(owner, pos.x, pos.y, pos.z, 2.5F, Level.ExplosionInteraction.NONE);

            serverLevel.sendParticles(ParticleTypes.FLASH, pos.x, pos.y + 0.4, pos.z, 2, 0.15, 0.15, 0.15, 0);
            serverLevel.sendParticles(ParticleTypes.FLAME, pos.x, pos.y + 0.2, pos.z, 30, 1.2, 0.5, 1.2, 0.08);
            for (int i = 0; i < 28; i++) {
                double a = (2.0 * Math.PI * i) / 28.0;
                double r = 2.6;
                serverLevel.sendParticles(i % 2 == 0 ? CRIMSON_DUST : SCARLET_GLOW_DUST,
                        pos.x + Math.cos(a) * r, pos.y + 0.35, pos.z + Math.sin(a) * r,
                        1, 0.06, 0.08, 0.06, 0);
            }

            float riskMult = owner instanceof LivingEntity le
                    ? ArlecchinoAbilities.getRiskDamageMultiplier(le)
                    : 1.0F;
            AABB blastBox = new AABB(pos, pos).inflate(4.5);
            for (LivingEntity target : serverLevel.getEntitiesOfClass(LivingEntity.class, blastBox)) {
                if (target == owner || !target.isAlive()) continue;
                target.hurt(serverLevel.damageSources().inFire(), 10.0F * riskMult);
                target.setSecondsOnFire(5);
                target.addEffect(new MobEffectInstance(MobEffects.WITHER, 100, 1));
            }
        }
    }

    @Override
    public void tick() {
        this.stateTicks++;

        if (this.state == STATE_OUT) {
            super.tick();
            if (!this.level().isClientSide && this.level() instanceof ServerLevel sl) {
                sl.sendParticles(CRIMSON_DUST, this.getX(), this.getY(), this.getZ(), 2, 0.1, 0.1, 0.1, 0.0);
                sl.sendParticles(ParticleTypes.FLAME, this.getX(), this.getY(), this.getZ(), 1, 0.05, 0.05, 0.05, 0.01);
                if (this.stateTicks >= 40) {
                    detonateAndLand(this.position(), false);
                }
            }
            return;
        }

        // Manual smooth physics for LANDED and RETURNING states
        this.xo = this.getX();
        this.yo = this.getY();
        this.zo = this.getZ();
        this.tickCount++;

        if (this.level().isClientSide) {
            if (this.state == STATE_RETURNING) {
                Vec3 v = this.getDeltaMovement();
                this.setPos(this.getX() + v.x, this.getY() + v.y, this.getZ() + v.z);
            }
            return;
        }

        ServerLevel sl = (ServerLevel) this.level();

        if (this.state == STATE_LANDED) {
            if (this.stateTicks % 3 == 0) {
                sl.sendParticles(SCARLET_GLOW_DUST, this.getX(), this.getY() + 0.3, this.getZ(),
                        2, 0.25, 0.25, 0.25, 0.0);
            }
            if (this.stateTicks >= (this.bossThrown ? 18 : 60)) {
                this.state = STATE_RETURNING;
                this.stateTicks = 0;
                this.setSpinning(true);
                sl.playSound(null, this.blockPosition(), SoundEvents.TRIDENT_RETURN,
                        SoundSource.PLAYERS, 0.9F, 0.85F);
            }
            return;
        }

        if (this.state == STATE_RETURNING) {
            Entity owner = this.getOwner();
            if (this.bossThrown) {
                if (!(owner instanceof LivingEntity bossOwner) || !bossOwner.isAlive() || bossOwner.level() != this.level()) {
                    this.discard();
                    return;
                }
                Vec3 targetPos = bossOwner.getEyePosition().subtract(0, 0.45, 0);
                Vec3 toOwner = targetPos.subtract(this.position());
                if (toOwner.length() < 1.8 || this.stateTicks > 60) {
                    this.discard();
                    return;
                }
                Vec3 vel = toOwner.normalize().scale(1.85);
                this.setDeltaMovement(vel);
                this.setPos(this.getX() + vel.x, this.getY() + vel.y, this.getZ() + vel.z);
                sl.sendParticles(CRIMSON_DUST, this.getX(), this.getY(), this.getZ(), 2, 0.08, 0.08, 0.08, 0.0);
                return;
            }

            if (!(owner instanceof ServerPlayer player) || !player.isAlive() || player.level() != this.level()) {
                dropStoredScythe();
                this.discard();
                return;
            }

            Vec3 targetPos = player.getEyePosition().subtract(0, 0.35, 0);
            Vec3 toOwner = targetPos.subtract(this.position());
            double dist = toOwner.length();

            if (dist < 1.8 || this.stateTicks > 80) {
                returnToPlayer(player);
                this.discard();
                return;
            }

            Vec3 vel = toOwner.normalize().scale(1.75);
            this.setDeltaMovement(vel);
            this.setPos(this.getX() + vel.x, this.getY() + vel.y, this.getZ() + vel.z);
            sl.sendParticles(CRIMSON_DUST, this.getX(), this.getY(), this.getZ(), 2, 0.08, 0.08, 0.08, 0.0);
        }
    }

    private void returnToPlayer(ServerPlayer player) {
        ItemStack toGive = this.storedScythe.isEmpty()
                ? new ItemStack(ModItems.CRIMSON_MOON_SCYTHE.get())
                : this.storedScythe.copy();
        if (!player.getInventory().add(toGive)) {
            player.drop(toGive, false);
        }
        player.level().playSound(null, player.blockPosition(), SoundEvents.ITEM_PICKUP,
                SoundSource.PLAYERS, 0.8F, 1.15F);
    }

    private void dropStoredScythe() {
        if (!this.level().isClientSide) {
            ItemStack toDrop = this.storedScythe.isEmpty()
                    ? new ItemStack(ModItems.CRIMSON_MOON_SCYTHE.get())
                    : this.storedScythe.copy();
            this.spawnAtLocation(toDrop);
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("ScytheState", this.state);
        tag.putInt("ScytheTicks", this.stateTicks);
        tag.putBoolean("BossThrown", this.bossThrown);
        if (!this.storedScythe.isEmpty()) {
            tag.put("StoredScythe", this.storedScythe.save(new CompoundTag()));
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.state = tag.getInt("ScytheState");
        this.stateTicks = tag.getInt("ScytheTicks");
        this.bossThrown = tag.getBoolean("BossThrown");
        if (tag.contains("StoredScythe")) {
            this.storedScythe = ItemStack.of(tag.getCompound("StoredScythe"));
            this.setItem(this.storedScythe);
        }
        if (this.state != STATE_OUT) {
            this.setNoGravity(true);
            this.noPhysics = true;
        }
    }
}
