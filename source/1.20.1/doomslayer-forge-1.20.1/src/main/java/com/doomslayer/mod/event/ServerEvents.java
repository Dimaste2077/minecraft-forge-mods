package com.doomslayer.mod.event;

import com.doomslayer.mod.DoomSlayerMod;
import com.doomslayer.mod.ability.DoomAbilities;
import com.doomslayer.mod.item.CrucibleItem;
import com.doomslayer.mod.item.DoomArmorItem;
import com.doomslayer.mod.item.ModItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.AnvilUpdateEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;

@Mod.EventBusSubscriber(modid = DoomSlayerMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class ServerEvents {
    private static boolean processingFuryAoe = false;

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && !event.player.level().isClientSide
                && event.player instanceof ServerPlayer serverPlayer) {
            DoomAbilities.onPlayerTick(serverPlayer);
        }
    }

    @SubscribeEvent
    public static void onLivingTick(LivingEvent.LivingTickEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide) return;
        if (DoomAbilities.isStunned(entity)) {
            if (entity.level().getGameTime() >= entity.getPersistentData().getLong(DoomAbilities.TAG_STUN_FREEZE_AT)) {
                Vec3 vel = entity.getDeltaMovement();
                entity.setDeltaMovement(0.0, Math.min(vel.y, 0.0), 0.0);
                if (entity instanceof ServerPlayer && (Math.abs(vel.x) > 0.005 || Math.abs(vel.z) > 0.005 || vel.y > 0.005)) {
                    entity.hurtMarked = true;
                }
            }
            if (entity instanceof Mob mob) {
                mob.getNavigation().stop();
                mob.setTarget(null);
            }
            DoomAbilities.tickStunVisuals(entity);
        }
    }

    @SubscribeEvent
    public static void onLivingAttack(LivingAttackEvent event) {
        if (event.getEntity().level().isClientSide) return;
        if (event.getSource().getEntity() instanceof LivingEntity attacker
                && DoomAbilities.isStunned(attacker)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onStunnedPlayerRightClick(PlayerInteractEvent.RightClickItem event) {
        if (!event.getEntity().level().isClientSide && DoomAbilities.isStunned(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onStunnedPlayerLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (!event.getEntity().level().isClientSide && DoomAbilities.isStunned(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onMobEffectApplicable(MobEffectEvent.Applicable event) {
        if (event.getEntity().level().isClientSide) return;
        if (DoomAbilities.isAiming(event.getEntity()) && !event.getEffectInstance().getEffect().isBeneficial()) {
            event.setResult(Event.Result.DENY);
        }
    }

    @SubscribeEvent
    public static void onLivingFall(LivingFallEvent event) {
        if (!event.getEntity().level().isClientSide
                && event.getEntity() instanceof ServerPlayer player
                && DoomAbilities.isFallImmune(player)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent event) {
        if (event.getEntity().level().isClientSide) return;

        if (event.getEntity() instanceof ServerPlayer player) {
            if (DoomAbilities.isFallImmune(player) && event.getSource().is(DamageTypes.FALL)) {
                event.setCanceled(true);
                return;
            }
            if (!event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
                int pieces = countDoomArmorPieces(player);
                if (pieces > 0) {
                    event.setAmount(event.getAmount() * (1.0F - pieces * 0.0875F)); // -8.75%/piece (-35% at 4/4)
                }
            }
        }

        if (!(event.getSource().getEntity() instanceof ServerPlayer attacker)) {
            return;
        }
        if (!DoomAbilities.hasFullDoomArmor(attacker)) {
            return;
        }

        LivingEntity target = event.getEntity();
        float baseDamage = event.getAmount();
        float damage = baseDamage;

        // Full Praetor armor passive: +50% damage against all hostile mobs (excluding bosses, Wither, Ender Dragon)
        if (target instanceof Enemy && !DoomAbilities.isExcludedBoss(target)) {
            damage *= 1.5F;
        }

        // Hellish Fury active (15s): +50% hand/melee damage and AoE cleave around hit target
        boolean directPlayerMelee = event.getSource().is(DamageTypes.PLAYER_ATTACK)
                && !event.getSource().isIndirect();
        if (!processingFuryAoe && directPlayerMelee && DoomAbilities.isFuryActive(attacker)) {
            damage *= 1.5F;
            event.setAmount(damage);

            if (attacker.getAttackStrengthScale(0.5F) >= 0.75F && attacker.level() instanceof ServerLevel sl) {
                long now = sl.getGameTime();
                if (now >= attacker.getPersistentData().getLong("doomslayer_fury_heal_cd_until")) {
                    attacker.heal(2.5F);
                    attacker.getPersistentData().putLong("doomslayer_fury_heal_cd_until", now + 20L);
                }
                sl.sendParticles(ParticleTypes.SWEEP_ATTACK,
                        target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(),
                        1, 0, 0, 0, 0);
                sl.sendParticles(ParticleTypes.FLAME,
                        target.getX(), target.getY() + 0.8, target.getZ(),
                        14, 0.9, 0.35, 0.9, 0.05);
                sl.playSound(null, target.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP,
                        SoundSource.PLAYERS, 0.9F, 0.8F);

                processingFuryAoe = true;
                try {
                    AABB aoeBox = target.getBoundingBox().inflate(3.5);
                    for (LivingEntity nearby : sl.getEntitiesOfClass(LivingEntity.class, aoeBox)) {
                        if (nearby == attacker || nearby == target || nearby instanceof ArmorStand || !nearby.isAlive()) {
                            continue;
                        }
                        if (nearby.distanceTo(target) <= 3.75) {
                            nearby.hurt(attacker.damageSources().playerAttack(attacker), baseDamage * 1.5F);
                        }
                    }
                } finally {
                    processingFuryAoe = false;
                }
            }
            return;
        }

        event.setAmount(damage);
    }

    @SubscribeEvent
    public static void onAnvilUpdate(AnvilUpdateEvent event) {
        ItemStack left = event.getLeft();
        ItemStack right = event.getRight();
        boolean leftIsBossGear = isDoomGear(left);
        boolean rightIsBossGear = isDoomGear(right);
        if (!leftIsBossGear && !rightIsBossGear) {
            return;
        }
        if (!leftIsBossGear) {
            event.setCanceled(true);
            return;
        }

        if (right.is(ModItems.ARGENT_CORE.get())) {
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

    private static boolean isDoomGear(ItemStack stack) {
        return stack.getItem() instanceof CrucibleItem || stack.getItem() instanceof DoomArmorItem;
    }

    private static int countDoomArmorPieces(Player player) {
        int count = 0;
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            if (player.getItemBySlot(slot).getItem() instanceof DoomArmorItem) {
                count++;
            }
        }
        return count;
    }
}
