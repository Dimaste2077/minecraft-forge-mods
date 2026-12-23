package com.kaneki.mod.event;

import com.kaneki.mod.KanekiMod;
import com.kaneki.mod.ability.KanekiAbilities;
import com.kaneki.mod.epicfight.EpicFightAnimBridge;
import com.kaneki.mod.item.KanekiArmorItem;
import com.kaneki.mod.item.ModItems;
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
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;

@Mod.EventBusSubscriber(modid = KanekiMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class ServerEvents {
    /**
     * Pure Kagune rule (like Ronova):
     * When wearing 4/4 Kaneki armor with Kagune active, vanilla/weapon melee is blocked
     * and LMB with an empty hand attacks with back Rinkaku tentacles.
     */
    @SubscribeEvent
    public static void onAttackEntity(AttackEntityEvent event) {
        if (KanekiAbilities.isEmptyHandKaguneMode(event.getEntity())) {
            event.setCanceled(true);
            if (!event.getEntity().level().isClientSide && event.getEntity() instanceof ServerPlayer sp) {
                if (sp.getMainHandItem().isEmpty()) {
                    KanekiAbilities.performBasicTentacleStrike(sp);
                } else {
                    KanekiAbilities.notifyEmptyHandRequired(sp);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (KanekiAbilities.isEmptyHandKaguneMode(event.getEntity()) && event.getEntity().getMainHandItem().isEmpty()) {
            if (!event.getLevel().isClientSide && event.getEntity() instanceof ServerPlayer sp) {
                KanekiAbilities.performBasicTentacleStrike(sp);
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && !event.player.level().isClientSide
                && event.player instanceof ServerPlayer serverPlayer) {
            KanekiAbilities.onPlayerTick(serverPlayer);
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            EpicFightAnimBridge.attachPlayerListeners(sp);
            KanekiAbilities.syncVisuals(sp);
            KanekiAbilities.syncHud(sp);
        }
    }

    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            EpicFightAnimBridge.attachPlayerListeners(sp);
            KanekiAbilities.syncVisuals(sp);
            KanekiAbilities.syncHud(sp);
        }
    }

    @SubscribeEvent
    public static void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            EpicFightAnimBridge.attachPlayerListeners(sp);
            KanekiAbilities.syncVisuals(sp);
            KanekiAbilities.syncHud(sp);
        }
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getEntity() instanceof ServerPlayer viewer && event.getTarget() instanceof ServerPlayer subject) {
            KanekiAbilities.syncVisualsToViewer(subject, viewer);
        }
    }

    @SubscribeEvent
    public static void onLivingTick(LivingEvent.LivingTickEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide) return;
        if (KanekiAbilities.isStunned(entity)) {
            Vec3 vel = entity.getDeltaMovement();
            entity.setDeltaMovement(0.0, Math.min(vel.y, 0.0), 0.0);
            if (entity instanceof Mob mob) {
                mob.getNavigation().stop();
                mob.setTarget(null);
            }
            KanekiAbilities.tickStunVisuals(entity);
        }
    }

    @SubscribeEvent
    public static void onLivingAttack(LivingAttackEvent event) {
        if (event.getEntity().level().isClientSide) return;

        if (event.getSource().getEntity() instanceof LivingEntity attacker
                && KanekiAbilities.isStunned(attacker)) {
            event.setCanceled(true);
            return;
        }

        // Cancel any weapon/vanilla/EpicFight unarmed attack while 4/4 + Kagune active (only our tentacle hits pass)
        if (event.getSource().is(DamageTypes.PLAYER_ATTACK)
                && event.getSource().getDirectEntity() instanceof ServerPlayer attacker
                && KanekiAbilities.isEmptyHandKaguneMode(attacker)
                && !KanekiAbilities.ALLOW_TENTACLE_DAMAGE.get()) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLivingFall(LivingFallEvent event) {
        if (!event.getEntity().level().isClientSide
                && event.getEntity() instanceof ServerPlayer player
                && KanekiAbilities.isFallImmune(player)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent event) {
        if (event.getEntity().level().isClientSide) return;

        if (event.getEntity() instanceof ServerPlayer player
                && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            int pieces = KanekiAbilities.countKanekiArmorPieces(player);
            if (pieces > 0) {
                // -5% DR per piece (-20% at 4/4); Enraged adds +10% incoming damage (effective DR -10%)
                float dmgMult = 1.0F - (pieces * 0.05F);
                if (KanekiAbilities.isKakujaActive(player)) {
                    dmgMult += 0.10F;
                }
                event.setAmount(event.getAmount() * dmgMult);
            }
        }
    }

    @SubscribeEvent
    public static void onAnvilUpdate(AnvilUpdateEvent event) {
        ItemStack left = event.getLeft();
        ItemStack right = event.getRight();
        boolean leftIsKaneki = isKanekiGear(left);
        boolean rightIsKaneki = isKanekiGear(right);
        if (!leftIsKaneki && !rightIsKaneki) return;
        if (!leftIsKaneki) {
            event.setCanceled(true);
            return;
        }

        if (right.is(ModItems.RC_CELL_CORE.get())) {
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

        if (!right.isEmpty()) {
            event.setCanceled(true);
        }
    }

    private static boolean isKanekiGear(ItemStack stack) {
        return stack.getItem() instanceof KanekiArmorItem;
    }
}
