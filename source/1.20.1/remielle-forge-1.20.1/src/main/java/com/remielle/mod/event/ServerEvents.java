package com.remielle.mod.event;

import com.remielle.mod.RemielleMod;
import com.remielle.mod.ability.RemielleAbilities;
import com.remielle.mod.item.ModItems;
import com.remielle.mod.item.RemielleArmorItem;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraftforge.event.AnvilUpdateEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Map;

@Mod.EventBusSubscriber(modid = RemielleMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class ServerEvents {
    @SubscribeEvent
    public static void onAttackEntity(AttackEntityEvent event) {
        if (!event.getEntity().level().isClientSide && event.getEntity() instanceof ServerPlayer sp) {
            RemielleAbilities.captureAttackScale(sp);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide) {
            return;
        }
        if (event.player instanceof ServerPlayer serverPlayer) {
            RemielleAbilities.tickPlayer(serverPlayer);
        }
    }

    @SubscribeEvent
    public static void onLivingTick(LivingEvent.LivingTickEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide) return;

        CompoundTag data = entity.getPersistentData();
        long stunUntil = data.getLong(RemielleAbilities.TAG_STUN_UNTIL);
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
    public static void onLivingFall(LivingFallEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && RemielleAbilities.hasFallImmunity(player)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent event) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide || event.getSource().is(DamageTypes.FELL_OUT_OF_WORLD)) {
            return;
        }
        int pieces = RemielleAbilities.getArmorPieceCount(target);
        if (pieces > 0) {
            event.setAmount(event.getAmount() * (1.0F - 0.10F * pieces));
        }

        if (target instanceof ServerPlayer serverPlayer) {
            serverPlayer.server.execute(() -> {
                if (serverPlayer.isAlive()) {
                    RemielleAbilities.tryTriggerArmorPassive(serverPlayer);
                }
            });
        }
    }

    @SubscribeEvent
    public static void onAnvilUpdate(AnvilUpdateEvent event) {
        ItemStack left = event.getLeft();
        ItemStack right = event.getRight();
        boolean isRemielleGear = left.is(ModItems.MOONLIGHT_WHISPER.get())
                || left.is(ModItems.VOID_RADIANCE.get())
                || left.getItem() instanceof RemielleArmorItem;
        if (!isRemielleGear) return;

        if (right.is(ModItems.LUMEN_CORE.get()) && left.isDamaged()) {
            ItemStack out = left.copy();
            int repair = Math.min(out.getDamageValue(), out.getMaxDamage() / 2);
            out.setDamageValue(out.getDamageValue() - repair);
            event.setOutput(out);
            event.setCost(3);
            event.setMaterialCost(1);
            return;
        }

        if (right.is(net.minecraft.world.item.Items.ENCHANTED_BOOK)) {
            Map<?, ?> enchants = EnchantmentHelper.getEnchantments(right);
            if (enchants.size() == 1 && enchants.containsKey(Enchantments.MENDING)) {
                return;
            }
        }
        event.setCanceled(true);
    }
}
