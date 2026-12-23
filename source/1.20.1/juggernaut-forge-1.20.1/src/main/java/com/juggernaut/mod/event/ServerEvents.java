package com.juggernaut.mod.event;

import com.juggernaut.mod.JuggernautMod;
import com.juggernaut.mod.ability.JuggernautAbilities;
import com.juggernaut.mod.item.JuggernautArmorItem;
import com.juggernaut.mod.item.ModItems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraftforge.event.AnvilUpdateEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Map;

@Mod.EventBusSubscriber(modid = JuggernautMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class ServerEvents {
    @SubscribeEvent
    public static void onAttackEntity(AttackEntityEvent event) {
        if (!event.getEntity().level().isClientSide && event.getEntity() instanceof ServerPlayer sp) {
            JuggernautAbilities.captureAttackScale(sp);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide) {
            return;
        }
        if (event.player instanceof ServerPlayer serverPlayer) {
            JuggernautAbilities.tickPlayer(serverPlayer);
        }
    }

    @SubscribeEvent
    public static void onLivingTick(LivingEvent.LivingTickEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide) return;

        CompoundTag data = entity.getPersistentData();
        long stunUntil = data.getLong(JuggernautAbilities.TAG_STUN_UNTIL);
        long now = entity.level().getGameTime();
        if (stunUntil > now) {
            var vel = entity.getDeltaMovement();
            entity.setDeltaMovement(0.0, Math.min(0.0, vel.y), 0.0);
            if (entity instanceof ServerPlayer sp) {
                sp.hurtMarked = true;
            }
        }
    }

    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent event) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide || event.getSource().is(DamageTypes.FELL_OUT_OF_WORLD)) {
            return;
        }

        // Omnislash invulnerability during active slash dash
        if (JuggernautAbilities.isOmnislashInvulnerable(target)) {
            event.setCanceled(true);
            return;
        }

        // Blade Fury grants 85% magic damage immunity
        if (JuggernautAbilities.isBladeFuryActive(target)
                && (event.getSource().is(DamageTypes.MAGIC)
                || event.getSource().is(DamageTypes.INDIRECT_MAGIC)
                || event.getSource().is(DamageTypes.WITHER))) {
            event.setAmount(event.getAmount() * 0.15F);
        }

        // Armor set reduction: -6.25% per piece (-25% full set, Duelist class)
        int pieces = JuggernautAbilities.getArmorPieceCount(target);
        if (pieces > 0) {
            event.setAmount(event.getAmount() * (1.0F - 0.0625F * pieces));
        }

        if (target instanceof ServerPlayer serverPlayer) {
            serverPlayer.server.execute(() -> {
                if (serverPlayer.isAlive()) {
                    JuggernautAbilities.tryTriggerArmorPassive(serverPlayer);
                }
            });
        }
    }

    @SubscribeEvent
    public static void onAnvilUpdate(AnvilUpdateEvent event) {
        ItemStack left = event.getLeft();
        ItemStack right = event.getRight();
        boolean isJuggGear = left.is(ModItems.JUGGERNAUT_BLADE.get())
                || left.getItem() instanceof JuggernautArmorItem;
        if (!isJuggGear) return;

        if (right.is(ModItems.JUGGERNAUT_ESSENCE.get()) && left.isDamaged()) {
            ItemStack out = left.copy();
            int repair = Math.min(out.getDamageValue(), out.getMaxDamage() / 2);
            out.setDamageValue(out.getDamageValue() - repair);
            event.setOutput(out);
            event.setCost(3);
            event.setMaterialCost(1);
            return;
        }

        if (right.is(Items.ENCHANTED_BOOK)) {
            Map<?, ?> enchants = EnchantmentHelper.getEnchantments(right);
            if (enchants.size() == 1 && enchants.containsKey(Enchantments.MENDING)) {
                return;
            }
        }
        event.setCanceled(true);
    }
}
