package com.arlecchino.mod.event;

import com.arlecchino.mod.ArlecchinoMod;
import com.arlecchino.mod.ability.ArlecchinoAbilities;
import com.arlecchino.mod.item.ArlecchinoArmorItem;
import com.arlecchino.mod.item.CrimsonMoonScytheItem;
import com.arlecchino.mod.item.ModItems;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.AnvilUpdateEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;

@Mod.EventBusSubscriber(modid = ArlecchinoMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class ServerEvents {
    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && !event.player.level().isClientSide
                && event.player instanceof ServerPlayer serverPlayer) {
            ArlecchinoAbilities.onPlayerTick(serverPlayer);
        }
    }

    @SubscribeEvent
    public static void onLivingTick(LivingEvent.LivingTickEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide) return;
        if (ArlecchinoAbilities.isStunned(entity)) {
            Vec3 vel = entity.getDeltaMovement();
            entity.setDeltaMovement(0.0, Math.min(vel.y, 0.0), 0.0);
            if (entity instanceof Mob mob) {
                mob.getNavigation().stop();
                mob.setTarget(null);
            }
            ArlecchinoAbilities.tickStunVisuals(entity);
        }
    }

    @SubscribeEvent
    public static void onLivingAttack(LivingAttackEvent event) {
        if (!event.getEntity().level().isClientSide
                && event.getSource().getEntity() instanceof LivingEntity attacker
                && ArlecchinoAbilities.isStunned(attacker)) {
            event.setCanceled(true);
        }
    }

    // Allow Q (Shift + Right-Click) even when another stun mod cancels RightClickItem
    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public static void onStunnedRightClickForBurst(PlayerInteractEvent.RightClickItem event) {
        if (!event.isCanceled() || event.getEntity().level().isClientSide) {
            return;
        }
        if (event.getEntity() instanceof ServerPlayer player
                && player.isShiftKeyDown()
                && event.getItemStack().is(ModItems.CRIMSON_MOON_SCYTHE.get())) {
            ArlecchinoAbilities.activateBalemoonRising(player);
        }
    }

    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            if (ArlecchinoAbilities.isHoldingScythe(player)
                    && (event.getSource().is(DamageTypes.IN_FIRE)
                    || event.getSource().is(DamageTypes.ON_FIRE)
                    || event.getSource().is(DamageTypes.LAVA))) {
                event.setAmount(event.getAmount() * 0.25F);
            }
            if (!event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
                int pieces = countArlecchinoArmorPieces(player);
                if (pieces > 0) {
                    event.setAmount(event.getAmount() * (1.0F - pieces * 0.0625F)); // -6.25%/piece (-25% at 4/4)
                }
            }
            if (!event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
                player.server.execute(() -> {
                    if (player.isAlive() && player.getHealth() <= player.getMaxHealth() * 0.20F) {
                        ArlecchinoAbilities.tryTriggerDebtDeferral(player);
                    }
                });
            }
        }
        if (event.getSource().getEntity() instanceof ServerPlayer attacker
                && ArlecchinoAbilities.isHoldingScythe(attacker)
                && event.getSource().is(DamageTypes.PLAYER_ATTACK)
                && !event.getSource().isIndirect()) {
            event.setAmount(event.getAmount() * ArlecchinoAbilities.getRiskDamageMultiplier(attacker));
        }
    }

    @SubscribeEvent
    public static void onAnvilUpdate(AnvilUpdateEvent event) {
        ItemStack left = event.getLeft();
        ItemStack right = event.getRight();
        boolean leftIsBossGear = isArlecchinoGear(left);
        boolean rightIsBossGear = isArlecchinoGear(right);
        if (!leftIsBossGear && !rightIsBossGear) {
            return;
        }
        if (!leftIsBossGear) {
            event.setCanceled(true);
            return;
        }

        // Allow repairing with Crimson Moon Ash without touching enchantments
        if (right.is(ModItems.CRIMSON_MOON_ASH.get())) {
            return;
        }

        // Only allow Mending (1) at a fixed cost of 30 XP levels; block all other enchantments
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

        if (!right.isEmpty()) {
            event.setCanceled(true);
        }
    }

    private static boolean isArlecchinoGear(ItemStack stack) {
        return stack.getItem() instanceof CrimsonMoonScytheItem || stack.getItem() instanceof ArlecchinoArmorItem;
    }

    private static int countArlecchinoArmorPieces(Player player) {
        int count = 0;
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            if (player.getItemBySlot(slot).getItem() instanceof ArlecchinoArmorItem) {
                count++;
            }
        }
        return count;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onLivingDamage(LivingDamageEvent event) {
        if (event.getEntity().level().isClientSide) return;
        if (event.getEntity() instanceof ServerPlayer player) {
            float effectiveHealth = player.getHealth() + player.getAbsorptionAmount();
            if (event.getAmount() >= effectiveHealth && ArlecchinoAbilities.tryTriggerDebtDeferral(player)) {
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity().level().isClientSide) return;
        if (event.getEntity() instanceof ServerPlayer player
                && ArlecchinoAbilities.tryTriggerDebtDeferral(player)) {
            event.setCanceled(true);
        }
    }
}
