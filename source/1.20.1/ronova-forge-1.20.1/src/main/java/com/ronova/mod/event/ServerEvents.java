package com.ronova.mod.event;

import com.ronova.mod.RonovaMod;
import com.ronova.mod.ability.RonovaAbilities;
import com.ronova.mod.item.ModItems;
import com.ronova.mod.item.RonovaArmorItem;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageTypes;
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
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;

@Mod.EventBusSubscriber(modid = RonovaMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class ServerEvents {
    /**
     * Pure Mage rule: Ronova does NOT melee attack at all when wearing full 4/4 armor.
     * Left-clicking an entity with an empty hand fires a skillshot Eye Bolt instead of punching.
     */
    @SubscribeEvent
    public static void onAttackEntity(AttackEntityEvent event) {
        if (RonovaAbilities.hasFullArmorSet(event.getEntity())) {
            event.setCanceled(true);
            if (!event.getEntity().level().isClientSide && event.getEntity() instanceof ServerPlayer sp) {
                if (sp.getMainHandItem().isEmpty()) {
                    RonovaAbilities.activateBasicEyeBolt(sp);
                } else {
                    RonovaAbilities.notifyNoMeleeAllowed(sp);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && !event.player.level().isClientSide
                && event.player instanceof ServerPlayer serverPlayer) {
            RonovaAbilities.onPlayerTick(serverPlayer);
        }
    }

    @SubscribeEvent
    public static void onLivingTick(LivingEvent.LivingTickEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide) return;
        if (RonovaAbilities.isStunned(entity)) {
            Vec3 vel = entity.getDeltaMovement();
            entity.setDeltaMovement(0.0, Math.min(vel.y, 0.0), 0.0);
            if (entity instanceof Mob mob) {
                mob.getNavigation().stop();
                mob.setTarget(null);
            }
            RonovaAbilities.tickStunVisuals(entity);
        }
    }

    @SubscribeEvent
    public static void onLivingAttack(LivingAttackEvent event) {
        if (event.getEntity().level().isClientSide) return;

        if (event.getSource().getEntity() instanceof LivingEntity attacker && RonovaAbilities.isStunned(attacker)) {
            event.setCanceled(true);
            return;
        }
        // Block any direct melee attack while wearing full 4/4 Ronova armor
        if (event.getSource().is(DamageTypes.PLAYER_ATTACK)
                && event.getSource().getDirectEntity() instanceof ServerPlayer attacker
                && RonovaAbilities.hasFullArmorSet(attacker)) {
            event.setCanceled(true);
            return;
        }
        if (!event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                && RonovaAbilities.isRiftEvading(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLivingHeal(LivingHealEvent event) {
        LivingEntity entity = event.getEntity();
        if (!entity.level().isClientSide && RonovaAbilities.isEroded(entity)) {
            event.setAmount(event.getAmount() * 0.55F); // -45% healing
        }
    }

    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent event) {
        if (event.getEntity().level().isClientSide) return;

        if (event.getEntity() instanceof ServerPlayer player) {
            if (!event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
                int pieces = RonovaAbilities.countRonovaArmorPieces(player);
                if (pieces > 0) {
                    event.setAmount(event.getAmount() * (1.0F - pieces * 0.0375F)); // -3.75%/piece (-15% at 4/4)
                }
            }
        }
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity().level().isClientSide) return;
        if (event.getSource().getEntity() instanceof ServerPlayer killer) {
            RonovaAbilities.onKillWithFullSet(killer, event.getEntity());
        }
    }

    @SubscribeEvent
    public static void onAnvilUpdate(AnvilUpdateEvent event) {
        ItemStack left = event.getLeft();
        ItemStack right = event.getRight();
        boolean leftIsBossGear = isRonovaGear(left);
        boolean rightIsBossGear = isRonovaGear(right);
        if (!leftIsBossGear && !rightIsBossGear) return;
        if (!leftIsBossGear) {
            event.setCanceled(true);
            return;
        }
        if (right.is(ModItems.TUONETAR_ASH.get())) {
            return;
        }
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

    private static boolean isRonovaGear(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() instanceof RonovaArmorItem;
    }
}
