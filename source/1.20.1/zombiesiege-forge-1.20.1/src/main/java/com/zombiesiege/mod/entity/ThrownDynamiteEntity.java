package com.zombiesiege.mod.entity;

import com.zombiesiege.mod.item.ModItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;

public class ThrownDynamiteEntity extends ThrowableItemProjectile {
    public static final float EXPLOSION_POWER = 3.5F;

    public ThrownDynamiteEntity(EntityType<? extends ThrownDynamiteEntity> type, Level level) {
        super(type, level);
    }

    public ThrownDynamiteEntity(Level level, LivingEntity shooter) {
        super(ModEntities.THROWN_DYNAMITE.get(), shooter, level);
    }

    public ThrownDynamiteEntity(Level level, double x, double y, double z) {
        super(ModEntities.THROWN_DYNAMITE.get(), x, y, z, level);
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.DYNAMITE.get();
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            this.level().addParticle(ParticleTypes.SMOKE, this.getX(), this.getY() + 0.1, this.getZ(), 0.0, 0.02, 0.0);
            if (this.tickCount % 2 == 0) {
                this.level().addParticle(ParticleTypes.FLAME, this.getX(), this.getY() + 0.1, this.getZ(), 0.0, 0.01, 0.0);
            }
        }
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (!this.level().isClientSide) {
            this.level().explode(this, this.getX(), this.getY(), this.getZ(),
                    EXPLOSION_POWER, Level.ExplosionInteraction.TNT);
            this.discard();
        }
    }
}
