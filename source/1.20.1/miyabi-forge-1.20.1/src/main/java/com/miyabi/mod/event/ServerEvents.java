package com.miyabi.mod.event;

import com.miyabi.mod.MiyabiMod;
import com.miyabi.mod.ability.MiyabiAbilities;
import com.miyabi.mod.item.MiyabiArmorItem;
import com.miyabi.mod.item.ModItems;
import com.miyabi.mod.item.TaillessKatanaItem;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.AnvilUpdateEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;

@Mod.EventBusSubscriber(modid = MiyabiMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class ServerEvents {
    @SubscribeEvent
    public static void onAttackEntity(AttackEntityEvent event) {
        if (!event.getEntity().level().isClientSide && event.getEntity() instanceof ServerPlayer sp) {
            MiyabiAbilities.captureAttackScale(sp);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && !event.player.level().isClientSide
                && event.player instanceof ServerPlayer serverPlayer) {
            MiyabiAbilities.onPlayerTick(serverPlayer);
        }
    }

    @SubscribeEvent
    public static void onLivingTick(LivingEvent.LivingTickEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide) return;
        if (MiyabiAbilities.isStunned(entity)) {
            Vec3 vel = entity.getDeltaMovement();
            entity.setDeltaMovement(0.0, Math.min(vel.y, 0.0), 0.0);
            if (entity instanceof Mob mob) {
                mob.getNavigation().stop();
                mob.setTarget(null);
            }
            MiyabiAbilities.tickStunVisuals(entity);
        }
    }

    @SubscribeEvent
    public static void onLivingAttack(LivingAttackEvent event) {
        if (event.getEntity().level().isClientSide) return;
        if (event.getSource().getEntity() instanceof LivingEntity attacker && MiyabiAbilities.isStunned(attacker)) {
            event.setCanceled(true);
            return;
        }
        if (!event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                && MiyabiAbilities.isEvading(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public static void onStunnedRightClickForBurst(PlayerInteractEvent.RightClickItem event) {
        if (!event.isCanceled() || event.getEntity().level().isClientSide) return;
        if (event.getEntity() instanceof ServerPlayer player
                && player.isShiftKeyDown()
                && event.getItemStack().is(ModItems.TAILLESS.get())) {
            MiyabiAbilities.activateLingeringSnow(player);
        }
    }

    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent event) {
        if (event.getEntity().level().isClientSide) return;
        if (event.getEntity() instanceof ServerPlayer player
                && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {

            int pieces = MiyabiAbilities.countMiyabiArmorPieces(player);
            if (pieces > 0) {
                event.setAmount(event.getAmount() * (1.0F - pieces * 0.08F));
            }

            // Iaido Deflect unique passive: halves next hit + counters attacker for 3.0 frost damage!
            if (MiyabiAbilities.isDeflectActive(player)) {
                MiyabiAbilities.consumeDeflect(player);
                event.setAmount(event.getAmount() * 0.50F);
                player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.SHIELD_BLOCK,
                        SoundSource.PLAYERS, 1.0F, 1.45F);
                if (event.getSource().getEntity() instanceof LivingEntity attacker && attacker != player && attacker.isAlive()) {
                    attacker.invulnerableTime = 0;
                    attacker.hurt(player.damageSources().indirectMagic(player, player), 3.0F);
                }
                player.displayClientMessage(Component.translatable("message.miyabi.iaido_deflect"), true);
                MiyabiAbilities.syncHud(player);
            }
        }
    }

    @SubscribeEvent
    public static void onAnvilUpdate(AnvilUpdateEvent event) {
        ItemStack left = event.getLeft();
        ItemStack right = event.getRight();
        boolean leftIsBossGear = isMiyabiGear(left);
        boolean rightIsBossGear = isMiyabiGear(right);
        if (!leftIsBossGear && !rightIsBossGear) return;
        if (!leftIsBossGear) { event.setCanceled(true); return; }
        if (right.is(ModItems.FROSTBURN_CRYSTAL.get())) return;

        if (right.is(Items.ENCHANTED_BOOK)) {
            Map<Enchantment, Integer> bookEnchants = EnchantmentHelper.getEnchantments(right);
            if (bookEnchants.size() == 1 && bookEnchants.containsKey(Enchantments.MENDING)
                    && left.getEnchantmentLevel(Enchantments.MENDING) == 0) {
                ItemStack out = left.copy();
                Map<Enchantment, Integer> merged = new HashMap<>(EnchantmentHelper.getEnchantments(out));
                merged.put(Enchantments.MENDING, 1);
                EnchantmentHelper.setEnchantments(merged, out);
                if (event.getName() != null && !event.getName().isBlank()) {
                    out.setHoverName(Component.literal(event.getName()));
                }
                event.setOutput(out);
                event.setCost(30);
                event.setMaterialCost(1);
            } else {
                event.setCanceled(true);
            }
            return;
        }

        if (right.is(left.getItem()) && right.getEnchantmentLevel(Enchantments.MENDING) > 0
                && left.getEnchantmentLevel(Enchantments.MENDING) == 0) {
            Map<Enchantment, Integer> rightEnchants = EnchantmentHelper.getEnchantments(right);
            if (rightEnchants.size() == 1) {
                ItemStack out = left.copy();
                out.setDamageValue(Math.max(0, Math.min(left.getDamageValue(), right.getDamageValue())));
                Map<Enchantment, Integer> merged = new HashMap<>(EnchantmentHelper.getEnchantments(out));
                merged.put(Enchantments.MENDING, 1);
                EnchantmentHelper.setEnchantments(merged, out);
                if (event.getName() != null && !event.getName().isBlank()) {
                    out.setHoverName(Component.literal(event.getName()));
                }
                event.setOutput(out);
                event.setCost(30);
                event.setMaterialCost(1);
                return;
            }
        }
        event.setCanceled(true);
    }

    private static boolean isMiyabiGear(ItemStack stack) {
        return !stack.isEmpty()
                && (stack.getItem() instanceof TaillessKatanaItem || stack.getItem() instanceof MiyabiArmorItem);
    }
}
