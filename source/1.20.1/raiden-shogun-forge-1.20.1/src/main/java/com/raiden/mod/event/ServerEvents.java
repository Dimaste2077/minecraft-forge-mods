package com.raiden.mod.event;

import com.raiden.mod.RaidenMod;
import com.raiden.mod.ability.RaidenAbilities;
import com.raiden.mod.item.ModItems;
import com.raiden.mod.item.MusouIsshinItem;
import com.raiden.mod.item.RaidenArmorItem;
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
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.ShieldBlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;

@Mod.EventBusSubscriber(modid = RaidenMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class ServerEvents {
    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && !event.player.level().isClientSide
                && event.player instanceof ServerPlayer serverPlayer) {
            RaidenAbilities.onPlayerTick(serverPlayer);
        }
    }

    @SubscribeEvent
    public static void onLivingTick(LivingEvent.LivingTickEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide) return;
        if (RaidenAbilities.isStunned(entity)) {
            Vec3 vel = entity.getDeltaMovement();
            entity.setDeltaMovement(0.0, Math.min(vel.y, 0.0), 0.0);
            if (entity instanceof Mob mob) {
                mob.getNavigation().stop();
                mob.setTarget(null);
            }
            RaidenAbilities.tickStunVisuals(entity);
        }
    }

    @SubscribeEvent
    public static void onLivingAttack(LivingAttackEvent event) {
        if (event.getEntity().level().isClientSide) return;
        if (event.getSource().getEntity() instanceof LivingEntity attacker
                && RaidenAbilities.isStunned(attacker)) {
            event.setCanceled(true);
            return;
        }
        if (event.getEntity() instanceof ServerPlayer player) {
            if (RaidenAbilities.tryStormDodgeOrTrigger(player, event.getSource())) {
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public static void onLivingFall(LivingFallEvent event) {
        if (!event.getEntity().level().isClientSide
                && event.getEntity() instanceof ServerPlayer player
                && RaidenAbilities.isFallImmune(player)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onShieldBlock(ShieldBlockEvent event) {
        if (event.getEntity().level().isClientSide) return;
        if (event.getDamageSource().getEntity() instanceof ServerPlayer attacker
                && RaidenAbilities.isHoldingMusouIsshin(attacker)
                && RaidenAbilities.isBurstActive(attacker)) {
            event.setBlockedDamage(0.0F);
            if (event.getEntity() instanceof Player targetPlayer) {
                targetPlayer.disableShield(true);
            }
            RaidenAbilities.strikeMiniLightning(attacker, event.getEntity());
        }
    }

    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            if (RaidenAbilities.isFallImmune(player) && event.getSource().is(DamageTypes.FALL)) {
                event.setCanceled(true);
                return;
            }
            if (RaidenAbilities.isHoldingMusouIsshin(player) && event.getSource().is(DamageTypes.LIGHTNING_BOLT)) {
                event.setCanceled(true);
                return;
            }
            if (!event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
                int pieces = countRaidenArmorPieces(player);
                if (pieces > 0) {
                    event.setAmount(event.getAmount() * (1.0F - pieces * 0.10F));
                }
            }
        }
        if (event.getSource().getEntity() instanceof ServerPlayer attacker
                && RaidenAbilities.isBurstActive(attacker)
                && event.getSource().is(DamageTypes.PLAYER_ATTACK)
                && !event.getSource().isIndirect()) {
            event.setAmount(event.getAmount() * 1.5F);
        }
    }

    @SubscribeEvent
    public static void onAnvilUpdate(AnvilUpdateEvent event) {
        ItemStack left = event.getLeft();
        ItemStack right = event.getRight();
        boolean leftIsBossGear = isRaidenGear(left);
        boolean rightIsBossGear = isRaidenGear(right);
        if (!leftIsBossGear && !rightIsBossGear) {
            return;
        }
        if (!leftIsBossGear) {
            event.setCanceled(true);
            return;
        }

        // Allow repairing with Electro Core without touching enchantments
        if (right.is(ModItems.ELECTRO_CORE.get())) {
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

    private static boolean isRaidenGear(ItemStack stack) {
        return stack.getItem() instanceof MusouIsshinItem || stack.getItem() instanceof RaidenArmorItem;
    }

    private static int countRaidenArmorPieces(Player player) {
        int count = 0;
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            if (player.getItemBySlot(slot).getItem() instanceof RaidenArmorItem) {
                count++;
            }
        }
        return count;
    }
}
