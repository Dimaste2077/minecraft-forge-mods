package com.zombiesiege.mod.entity;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;

public class ThrownWebEntity extends ThrowableItemProjectile {
    private static final int SLOWNESS_TICKS = 100; // 5 seconds
    private static final int SLOWNESS_AMPLIFIER = 1; // Slowness II
    private static final int MAX_LIFETIME_TICKS = 60;

    public ThrownWebEntity(EntityType<? extends ThrownWebEntity> type, Level level) {
        super(type, level);
    }

    public ThrownWebEntity(Level level, LivingEntity shooter) {
        super(ModEntities.THROWN_WEB.get(), shooter, level);
    }

    public ThrownWebEntity(Level level, double x, double y, double z) {
        super(ModEntities.THROWN_WEB.get(), x, y, z, level);
    }

    @Override
    protected Item getDefaultItem() {
        return Items.COBWEB;
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide) {
            if (this.tickCount >= MAX_LIFETIME_TICKS) {
                this.discard();
            }
        } else if (this.tickCount % 3 == 0) {
            this.level().addParticle(ParticleTypes.CLOUD, this.getX(), this.getY(), this.getZ(), 0.0, 0.0, 0.0);
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        if (this.level().isClientSide) {
            return;
        }

        Entity hit = result.getEntity();
        if (hit != this.getOwner() && hit instanceof LivingEntity living) {
            if (!living.hasEffect(MobEffects.MOVEMENT_SLOWDOWN)) {
                living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, SLOWNESS_TICKS, SLOWNESS_AMPLIFIER));
            }
            this.level().playSound(null, living.getX(), living.getY(), living.getZ(),
                    SoundEvents.SLIME_SQUISH_SMALL, SoundSource.HOSTILE, 0.8F, 1.3F);
        }
        this.discard();
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        if (!this.level().isClientSide) {
            this.discard();
        }
    }
}
