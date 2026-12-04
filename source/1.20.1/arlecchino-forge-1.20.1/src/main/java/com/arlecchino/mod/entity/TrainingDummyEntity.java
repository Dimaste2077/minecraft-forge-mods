package com.arlecchino.mod.entity;

import com.arlecchino.mod.item.ModItems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.Locale;

public class TrainingDummyEntity extends ArmorStand {
    private float totalDamage = 0.0F;
    private float lastHit = 0.0F;
    private int hitCount = 0;

    public TrainingDummyEntity(EntityType<? extends ArmorStand> type, Level level) {
        super(type, level);
        this.setShowArms(true);
        this.setCustomNameVisible(true);
        updateDisplay();
    }

    public static AttributeSupplier createAttributes() {
        return LivingEntity.createLivingAttributes()
                .add(Attributes.MAX_HEALTH, 1000.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D)
                .build();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (this.level().isClientSide || this.isRemoved()) {
            return false;
        }
        if (source.is(DamageTypes.FELL_OUT_OF_WORLD)) {
            this.discard();
            return true;
        }
        if (source.getEntity() instanceof Player player && player.isShiftKeyDown()) {
            if (!player.getAbilities().instabuild) {
                this.spawnAtLocation(new ItemStack(ModItems.TRAINING_DUMMY.get()));
            }
            this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.ARMOR_STAND_BREAK, SoundSource.NEUTRAL, 0.8F, 1.0F);
            this.discard();
            return true;
        }

        if (amount <= 0.0F) {
            return false;
        }

        this.lastHit = amount;
        this.totalDamage += amount;
        this.hitCount += 1;
        this.setHealth(this.getMaxHealth());
        this.invulnerableTime = 0;
        this.clearFire();

        this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.ARMOR_STAND_HIT, SoundSource.NEUTRAL, 0.8F, 1.05F);
        this.level().broadcastEntityEvent(this, (byte) 32);
        updateDisplay();
        return true;
    }

    @Override
    public InteractionResult interactAt(Player player, Vec3 vec, InteractionHand hand) {
        if (!this.level().isClientSide) {
            this.totalDamage = 0.0F;
            this.lastHit = 0.0F;
            this.hitCount = 0;
            updateDisplay();
            player.displayClientMessage(Component.literal("§cМанекен сброшен"), true);
        }
        return InteractionResult.sidedSuccess(this.level().isClientSide);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putFloat("DummyTotal", this.totalDamage);
        tag.putFloat("DummyLast", this.lastHit);
        tag.putInt("DummyHits", this.hitCount);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.totalDamage = tag.getFloat("DummyTotal");
        this.lastHit = tag.getFloat("DummyLast");
        this.hitCount = tag.getInt("DummyHits");
        this.setCustomNameVisible(true);
        updateDisplay();
    }

    private void updateDisplay() {
        if (this.hitCount <= 0) {
            this.setCustomName(Component.literal("§cМанекен §8| §7Ударь для замера (ПКМ: сброс, Shift+ЛКМ: забрать)"));
        } else {
            float avg = this.totalDamage / this.hitCount;
            String text = String.format(Locale.US,
                    "§eС тычки: §f%.1f §8| §bСредний: §f%.1f §8| §cВсего: §f%.1f §7(%d)",
                    this.lastHit, avg, this.totalDamage, this.hitCount);
            this.setCustomName(Component.literal(text));
        }
    }
}
