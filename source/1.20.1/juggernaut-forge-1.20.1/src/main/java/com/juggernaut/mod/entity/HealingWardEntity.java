package com.juggernaut.mod.entity;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.List;
import java.util.UUID;

public class HealingWardEntity extends Mob implements GeoEntity {
    private static final RawAnimation ANIM_HOVER = RawAnimation.begin().thenLoop("hover");
    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private static final DustParticleOptions JADE_GREEN =
            new DustParticleOptions(new Vector3f(0.22F, 0.92F, 0.48F), 1.35F);

    @Nullable
    private UUID ownerUuid;
    private boolean bossWard = false;
    private int ageTicks = 0;
    private int maxLifeTicks = 120; // 6s player default

    public HealingWardEntity(EntityType<? extends Mob> type, Level level) {
        super(type, level);
        this.setNoGravity(true);
        this.setNoAi(true);
        this.setCustomName(Component.literal("§aЦелебный тотем"));
        this.setCustomNameVisible(true);
    }

    public static AttributeSupplier createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 2.0D) // 1 hit destroys it just like in Dota 2
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D)
                .build();
    }

    public void configure(@Nullable UUID ownerUuid, boolean bossWard, int maxLifeTicks) {
        this.ownerUuid = ownerUuid;
        this.bossWard = bossWard;
        this.maxLifeTicks = maxLifeTicks;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 6, state -> state.setAndContinue(ANIM_HOVER)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity entity) {
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        // Owner and allies don't accidentally destroy their own ward
        if (!this.level().isClientSide && source.getEntity() != null && this.ownerUuid != null) {
            if (source.getEntity().getUUID().equals(this.ownerUuid)) {
                return false;
            }
            if (!this.bossWard && source.getEntity() instanceof Player p) {
                Entity owner = ((ServerLevel) this.level()).getEntity(this.ownerUuid);
                if (owner != null && p.isAlliedTo(owner)) {
                    return false;
                }
            }
        }
        // Immune to indirect / AoE ability damage: breaks in 1 hit ONLY from direct LMB melee or direct enemy projectile
        boolean isDirectMelee = (source.is(DamageTypes.PLAYER_ATTACK) || source.is(DamageTypes.MOB_ATTACK))
                && source.getDirectEntity() != null
                && source.getDirectEntity() == source.getEntity();
        boolean isDirectProjectile = source.getDirectEntity() instanceof Projectile
                || source.is(DamageTypeTags.IS_PROJECTILE);
        if (!isDirectMelee && !isDirectProjectile) {
            return false;
        }
        // Any valid direct enemy hit destroys the Healing Ward immediately (Dota 2 rule)
        boolean res = super.hurt(source, this.getMaxHealth() + 10.0F);
        if (res && !this.level().isClientSide) {
            this.level().playSound(null, this.blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.NEUTRAL, 0.85F, 1.35F);
            this.discard();
        }
        return res;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            return;
        }
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }

        this.ageTicks++;
        if (this.ageTicks >= this.maxLifeTicks) {
            level.sendParticles(JADE_GREEN, this.getX(), this.getY() + 0.5, this.getZ(), 10, 0.25, 0.25, 0.25, 0.03);
            this.discard();
            return;
        }

        this.setDeltaMovement(0.0, Math.sin(this.ageTicks * 0.16) * 0.015, 0.0);

        if (this.ageTicks % 5 == 0) {
            int count = 20;
            double r = 5.5D;
            for (int i = 0; i < count; i++) {
                double ang = (2.0 * Math.PI * i) / count + this.ageTicks * 0.05;
                level.sendParticles(JADE_GREEN,
                        this.getX() + Math.cos(ang) * r,
                        this.getY() + 0.2,
                        this.getZ() + Math.sin(ang) * r,
                        1, 0, 0, 0, 0);
            }
        }

        if (this.ageTicks % 10 == 0) {
            if (this.bossWard) {
                List<JuggernautBossEntity> bosses = level.getEntitiesOfClass(
                        JuggernautBossEntity.class, this.getBoundingBox().inflate(5.5, 3.0, 5.5),
                        b -> b.isAlive() && (this.ownerUuid == null || b.getUUID().equals(this.ownerUuid)));
                for (JuggernautBossEntity boss : bosses) {
                    boss.heal(3.0F);
                    level.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                            boss.getX(), boss.getY() + 1.2, boss.getZ(), 5, 0.3, 0.4, 0.3, 0.02);
                }
            } else if (this.ownerUuid != null) {
                Entity owner = level.getEntity(this.ownerUuid);
                List<Player> players = level.getEntitiesOfClass(
                        Player.class, this.getBoundingBox().inflate(5.5, 3.0, 5.5),
                        p -> p.isAlive() && (p.getUUID().equals(this.ownerUuid)
                                || (owner != null && p.isAlliedTo(owner))));
                for (Player ally : players) {
                    ally.heal(0.75F); // 1.5 HP/s -> max +9.0 HP over 6s
                    level.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                            ally.getX(), ally.getY() + 1.1, ally.getZ(), 4, 0.25, 0.35, 0.25, 0.02);
                }
            }
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (this.ownerUuid != null) {
            tag.putUUID("OwnerUuid", this.ownerUuid);
        }
        tag.putBoolean("BossWard", this.bossWard);
        tag.putInt("AgeTicks", this.ageTicks);
        tag.putInt("MaxLife", this.maxLifeTicks);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.ownerUuid = tag.hasUUID("OwnerUuid") ? tag.getUUID("OwnerUuid") : null;
        this.bossWard = tag.getBoolean("BossWard");
        this.ageTicks = tag.getInt("AgeTicks");
        if (tag.contains("MaxLife")) {
            this.maxLifeTicks = tag.getInt("MaxLife");
        }
    }
}
