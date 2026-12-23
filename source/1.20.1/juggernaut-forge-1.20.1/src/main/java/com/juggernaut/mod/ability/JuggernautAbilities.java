package com.juggernaut.mod.ability;

import com.juggernaut.mod.entity.HealingWardEntity;
import com.juggernaut.mod.entity.ModEntities;
import com.juggernaut.mod.item.JuggernautBladeItem;
import com.juggernaut.mod.item.ModItems;
import com.juggernaut.mod.network.HudSyncPacket;
import com.juggernaut.mod.network.ModMessages;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

public class JuggernautAbilities {
    public static final String TAG_FURY_CD = "juggernaut_fury_cd_until";
    public static final String TAG_WARD_CD = "juggernaut_ward_cd_until";
    public static final String TAG_OMNI_CD = "juggernaut_omni_cd_until";
    public static final String TAG_PASSIVE_CD = "juggernaut_passive_cd_until";

    public static final String TAG_FURY_UNTIL = "juggernaut_fury_until";
    public static final String TAG_WARD_UNTIL = "juggernaut_ward_until";
    public static final String TAG_OMNI_SLASHES = "juggernaut_omni_slashes";
    public static final String TAG_OMNI_NEXT = "juggernaut_omni_next";
    public static final String TAG_OMNI_TARGET = "juggernaut_omni_target";
    public static final String TAG_OMNI_INVULN = "juggernaut_omni_invuln";

    public static final String TAG_CRIT_COUNT = "juggernaut_crit_count";
    public static final String TAG_CRIT_EXP = "juggernaut_crit_exp";
    public static final String TAG_LAST_LIFESTEAL = "juggernaut_last_lifesteal";
    public static final String TAG_ATK_SCALE = "juggernaut_atk_scale";
    public static final String TAG_ATK_TICK = "juggernaut_atk_tick";

    public static final String TAG_STUN_UNTIL = "juggernaut_stun_until";
    public static final String TAG_STUN_CHAIN_START = "kursach_stun_chain_start";
    public static final String TAG_STUN_IMMUNE_UNTIL = "kursach_stun_immune_until";

    private static final int FURY_CD_TICKS = 12 * 20;     // 12s
    private static final int FURY_DUR_TICKS = 4 * 20;     // 4s
    private static final int WARD_CD_TICKS = 22 * 20;     // 22s
    private static final int WARD_DUR_TICKS = 6 * 20;     // 6s
    private static final int OMNI_CD_TICKS = 26 * 20;     // 26s
    private static final int PASSIVE_CD_TICKS = 45 * 20;  // 45s

    public static final DustParticleOptions BLADE_GOLD =
            new DustParticleOptions(new Vector3f(1.0F, 0.74F, 0.18F), 1.35F);
    public static final DustParticleOptions CRIMSON_SPARK =
            new DustParticleOptions(new Vector3f(0.95F, 0.22F, 0.16F), 1.35F);
    public static final DustParticleOptions JADE_MIST =
            new DustParticleOptions(new Vector3f(0.24F, 0.92F, 0.50F), 1.25F);

    public static boolean isHoldingBlade(Player player) {
        return player.getMainHandItem().getItem() instanceof JuggernautBladeItem
                || player.getOffhandItem().getItem() instanceof JuggernautBladeItem;
    }

    public static boolean hasFullArmorSet(LivingEntity entity) {
        return entity.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.JUGGERNAUT_HELMET.get())
                && entity.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.JUGGERNAUT_CHESTPLATE.get())
                && entity.getItemBySlot(EquipmentSlot.LEGS).is(ModItems.JUGGERNAUT_LEGGINGS.get())
                && entity.getItemBySlot(EquipmentSlot.FEET).is(ModItems.JUGGERNAUT_BOOTS.get());
    }

    public static int getArmorPieceCount(LivingEntity entity) {
        int c = 0;
        if (entity.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.JUGGERNAUT_HELMET.get())) c++;
        if (entity.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.JUGGERNAUT_CHESTPLATE.get())) c++;
        if (entity.getItemBySlot(EquipmentSlot.LEGS).is(ModItems.JUGGERNAUT_LEGGINGS.get())) c++;
        if (entity.getItemBySlot(EquipmentSlot.FEET).is(ModItems.JUGGERNAUT_BOOTS.get())) c++;
        return c;
    }

    public static boolean hasFullDoomArmorSet(LivingEntity entity) {
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            Item item = entity.getItemBySlot(slot).getItem();
            if (!(item instanceof ArmorItem armor)) return false;
            ResourceLocation id = ForgeRegistries.ITEMS.getKey(armor);
            if (id == null || !"doomslayer".equals(id.getNamespace())) return false;
        }
        return true;
    }

    public static boolean isBladeFuryActive(LivingEntity entity) {
        return entity.getPersistentData().getLong(TAG_FURY_UNTIL) > entity.level().getGameTime();
    }

    public static boolean isOmnislashInvulnerable(LivingEntity entity) {
        return entity.getPersistentData().getLong(TAG_OMNI_INVULN) > entity.level().getGameTime();
    }

    public static void applyStun(LivingEntity target, int durationTicks) {
        if (target == null || target.level().isClientSide || !target.isAlive() || durationTicks <= 0) {
            return;
        }
        // Blade Fury grants stun immunity!
        if (isBladeFuryActive(target)) {
            return;
        }
        long now = target.level().getGameTime();
        CompoundTag data = target.getPersistentData();

        boolean hasDoom = hasFullDoomArmorSet(target);
        int finalTicks = hasDoom ? Math.max(10, (int) Math.round(durationTicks * 0.5D)) : durationTicks;
        long maxChainTicks = hasDoom ? 40L : 80L;

        long activeMaxUntil = Math.max(data.getLong(TAG_STUN_UNTIL),
                Math.max(data.getLong("arlecchino_stun_until"),
                        Math.max(data.getLong("raiden_stun_until"),
                                Math.max(data.getLong("doomslayer_stun_until"), data.getLong("remielle_stun_until")))));
        boolean currentlyStunned = now < activeMaxUntil;
        if (!currentlyStunned && now < data.getLong(TAG_STUN_IMMUNE_UNTIL)) {
            return;
        }

        long chainStart = (currentlyStunned && data.contains(TAG_STUN_CHAIN_START))
                ? data.getLong(TAG_STUN_CHAIN_START) : now;
        if (!currentlyStunned) {
            data.putLong(TAG_STUN_CHAIN_START, now);
        }

        long cappedUntil = Math.min(now + finalTicks, chainStart + maxChainTicks);
        long finalUntil = Math.max(activeMaxUntil, cappedUntil);
        if (finalUntil <= now) return;

        data.putLong(TAG_STUN_UNTIL, finalUntil);
        data.putLong(TAG_STUN_IMMUNE_UNTIL, Math.max(data.getLong(TAG_STUN_IMMUNE_UNTIL), finalUntil + 50L));
        int dur = (int) Math.max(1L, finalUntil - now);
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, dur, 9, false, false, false));
        target.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, dur, 9, false, false, false));
    }

    public static float getRemainingStunSec(LivingEntity entity) {
        long now = entity.level().getGameTime();
        CompoundTag data = entity.getPersistentData();
        long until = Math.max(data.getLong(TAG_STUN_UNTIL),
                Math.max(data.getLong("arlecchino_stun_until"),
                        Math.max(data.getLong("raiden_stun_until"),
                                Math.max(data.getLong("doomslayer_stun_until"), data.getLong("remielle_stun_until")))));
        return Math.max(0.0F, (until - now) / 20.0F);
    }

    public static float getOwnStunSec(LivingEntity entity) {
        long now = entity.level().getGameTime();
        return Math.max(0.0F, (entity.getPersistentData().getLong(TAG_STUN_UNTIL) - now) / 20.0F);
    }

    public static void clearNegativeEffectsAndStuns(LivingEntity entity) {
        List<MobEffect> harmful = new ArrayList<>();
        for (MobEffectInstance inst : entity.getActiveEffects()) {
            if (!inst.getEffect().isBeneficial()) {
                harmful.add(inst.getEffect());
            }
        }
        for (MobEffect eff : harmful) {
            entity.removeEffect(eff);
        }
        entity.clearFire();
        CompoundTag data = entity.getPersistentData();
        long now = entity.level().getGameTime();
        boolean wasStunned = data.contains(TAG_STUN_UNTIL)
                || data.contains("arlecchino_stun_until")
                || data.contains("raiden_stun_until")
                || data.contains("doomslayer_stun_until")
                || data.contains("remielle_stun_until");
        data.remove(TAG_STUN_UNTIL);
        data.remove("arlecchino_stun_until");
        data.remove("raiden_stun_until");
        data.remove("doomslayer_stun_until");
        data.remove("remielle_stun_until");
        data.remove(TAG_STUN_CHAIN_START);
        if (wasStunned) {
            data.putLong(TAG_STUN_IMMUNE_UNTIL, Math.max(data.getLong(TAG_STUN_IMMUNE_UNTIL), now + 50L));
        }
    }

    public static void captureAttackScale(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        data.putFloat(TAG_ATK_SCALE, player.getAttackStrengthScale(0.5F));
        data.putLong(TAG_ATK_TICK, player.level().getGameTime());
    }

    // --- SWORD PASSIVE: BLADE DANCE (Every 3rd strong strike crits + heals 1.5 HP) ---
    public static void onBladeHit(ServerPlayer player, LivingEntity target) {
        if (target == null || !target.isAlive() || !(player.level() instanceof ServerLevel level)) {
            return;
        }
        long now = level.getGameTime();
        CompoundTag pdata = player.getPersistentData();
        float scale = (now - pdata.getLong(TAG_ATK_TICK) <= 1L)
                ? pdata.getFloat(TAG_ATK_SCALE)
                : player.getAttackStrengthScale(0.5F);
        if (scale < 0.75F) {
            return;
        }

        int count = pdata.getLong(TAG_CRIT_EXP) > now ? pdata.getInt(TAG_CRIT_COUNT) : 0;
        count++;
        pdata.putLong(TAG_CRIT_EXP, now + 160L);

        if (count >= 3) {
            pdata.putInt(TAG_CRIT_COUNT, 0);
            target.invulnerableTime = 0;
            target.hurt(player.damageSources().playerAttack(player), 5.0F);
            if (now - pdata.getLong(TAG_LAST_LIFESTEAL) >= 16L) {
                pdata.putLong(TAG_LAST_LIFESTEAL, now);
                player.heal(1.5F);
            }
            spawnCritArc(level, target.position().add(0, target.getBbHeight() * 0.55, 0), player.getLookAngle());
            level.playSound(null, target.blockPosition(), SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 1.1F, 1.15F);
        } else {
            pdata.putInt(TAG_CRIT_COUNT, count);
        }
    }

    // --- SKILL 1 [Y / RMB]: BLADE FURY (CD 12s, 4s spin, 85% magic resist + AoE slashes) ---
    public static void activateBladeFury(ServerPlayer player) {
        if (!isHoldingBlade(player) || !(player.level() instanceof ServerLevel level)) {
            return;
        }
        long now = level.getGameTime();
        CompoundTag data = player.getPersistentData();
        long cdUntil = data.getLong(TAG_FURY_CD);
        if (cdUntil > now) {
            int rem = (int) Math.ceil((cdUntil - now) / 20.0D);
            player.displayClientMessage(Component.literal("§6Вихрь клинков: §7КД " + rem + "с"), true);
            return;
        }

        data.putLong(TAG_FURY_CD, now + FURY_CD_TICKS);
        data.putLong(TAG_FURY_UNTIL, now + FURY_DUR_TICKS);
        com.juggernaut.mod.epicfight.JuggernautEpicFightBridge.playSkill(player, com.juggernaut.mod.epicfight.JuggernautEpicFightBridge.SkillAnim.BLADE_FURY);
        clearNegativeEffectsAndStuns(player);
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, FURY_DUR_TICKS, 0, false, false, true));

        spawnRing(level, player.position().add(0, 0.8, 0), 3.6, 28, BLADE_GOLD);
        level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.1F, 0.85F);
    }

    // --- SKILL 2 [K / Shift+RMB]: HEALING WARD (CD 22s, 6s breakable 1-hit ward) ---
    public static void summonHealingWard(ServerPlayer player) {
        if (!isHoldingBlade(player) || !(player.level() instanceof ServerLevel level)) {
            return;
        }
        long now = level.getGameTime();
        CompoundTag data = player.getPersistentData();
        long cdUntil = data.getLong(TAG_WARD_CD);
        if (cdUntil > now) {
            int rem = (int) Math.ceil((cdUntil - now) / 20.0D);
            player.displayClientMessage(Component.literal("§aЦелебный тотем: §7КД " + rem + "с"), true);
            return;
        }

        data.putLong(TAG_WARD_CD, now + WARD_CD_TICKS);
        data.putLong(TAG_WARD_UNTIL, now + WARD_DUR_TICKS);
        com.juggernaut.mod.epicfight.JuggernautEpicFightBridge.playSkill(player, com.juggernaut.mod.epicfight.JuggernautEpicFightBridge.SkillAnim.HEALING_WARD);

        Vec3 look = player.getLookAngle();
        Vec3 horiz = new Vec3(look.x, 0, look.z);
        horiz = horiz.lengthSqr() > 1e-4 ? horiz.normalize() : new Vec3(0, 0, 1);
        Vec3 spawn = player.position().add(horiz.scale(1.6)).add(0, 0.85, 0);

        HealingWardEntity ward = ModEntities.HEALING_WARD.get().create(level);
        if (ward != null) {
            ward.moveTo(spawn.x, spawn.y, spawn.z, player.getYRot(), 0.0F);
            ward.configure(player.getUUID(), false, WARD_DUR_TICKS);
            level.addFreshEntity(ward);
            level.sendParticles(JADE_MIST, spawn.x, spawn.y + 0.4, spawn.z, 18, 0.4, 0.4, 0.4, 0.03);
            level.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.9F, 1.4F);
        }
    }

    // --- ULTIMATE [N]: OMNISLASH (CD 24s, 5 invincible blitz slashes over 1s) ---
    public static void activateOmnislash(ServerPlayer player) {
        if (!isHoldingBlade(player) || !(player.level() instanceof ServerLevel level)) {
            return;
        }
        long now = level.getGameTime();
        CompoundTag data = player.getPersistentData();
        long cdUntil = data.getLong(TAG_OMNI_CD);
        if (cdUntil > now) {
            int rem = (int) Math.ceil((cdUntil - now) / 20.0D);
            player.displayClientMessage(Component.literal("§cВсеобщий разрез: §7КД " + rem + "с"), true);
            return;
        }

        LivingEntity initial = findOmnislashTarget(player, level, 14.0D);
        if (initial == null) {
            player.displayClientMessage(Component.literal("§eOmnislash: §7нет цели в радиусе 14 блоков"), true);
            return;
        }

        data.putLong(TAG_OMNI_CD, now + OMNI_CD_TICKS);
        data.putInt(TAG_OMNI_SLASHES, 5);
        com.juggernaut.mod.epicfight.JuggernautEpicFightBridge.playSkill(player, com.juggernaut.mod.epicfight.JuggernautEpicFightBridge.SkillAnim.OMNISLASH);
        data.putLong(TAG_OMNI_NEXT, now); // First slash immediately
        data.putUUID(TAG_OMNI_TARGET, initial.getUUID());
        data.putLong(TAG_OMNI_INVULN, now + 22L);
        clearNegativeEffectsAndStuns(player);

        level.playSound(null, player.blockPosition(), SoundEvents.TRIDENT_THUNDER, SoundSource.PLAYERS, 0.85F, 1.55F);
    }

    private static LivingEntity findOmnislashTarget(ServerPlayer player, ServerLevel level, double maxDist) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        List<LivingEntity> candidates = level.getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(maxDist, 6.0, maxDist),
                e -> e != player && e.isAlive() && !e.isAlliedTo(player) && e.distanceToSqr(player) <= maxDist * maxDist);

        // Prefer target near player's crosshair within range
        LivingEntity aimed = null;
        double bestScore = -1.0D;
        for (LivingEntity c : candidates) {
            Vec3 to = c.position().add(0, c.getBbHeight() * 0.5, 0).subtract(eye).normalize();
            double align = look.dot(to);
            if (align > 0.78 && align > bestScore) {
                bestScore = align;
                aimed = c;
            }
        }
        if (aimed != null) return aimed;

        return candidates.stream()
                .filter(c -> c.distanceToSqr(player) <= 49.0D) // 7 blocks fallback
                .min(Comparator.comparingDouble(c -> c.distanceToSqr(player)))
                .orElse(null);
    }

    private static void stepOmnislash(ServerPlayer player, ServerLevel level) {
        CompoundTag data = player.getPersistentData();
        int rem = data.getInt(TAG_OMNI_SLASHES);
        if (rem <= 0) {
            data.remove(TAG_OMNI_NEXT);
            data.remove(TAG_OMNI_TARGET);
            return;
        }

        long now = level.getGameTime();
        if (now < data.getLong(TAG_OMNI_NEXT)) {
            return;
        }

        LivingEntity target = null;
        if (data.hasUUID(TAG_OMNI_TARGET)) {
            UUID id = data.getUUID(TAG_OMNI_TARGET);
            if (level.getEntity(id) instanceof LivingEntity le && le.isAlive()) {
                target = le;
            }
        }
        if (target == null) {
            List<LivingEntity> nearby = level.getEntitiesOfClass(LivingEntity.class,
                    player.getBoundingBox().inflate(6.0, 3.5, 6.0),
                    e -> e != player && e.isAlive() && !e.isAlliedTo(player));
            if (!nearby.isEmpty()) {
                target = nearby.get(level.random.nextInt(nearby.size()));
                data.putUUID(TAG_OMNI_TARGET, target.getUUID());
            }
        } else if (rem < 5) {
            // Hop to nearby targets like Dota 2 Omnislash bounce
            List<LivingEntity> nearby = level.getEntitiesOfClass(LivingEntity.class,
                    target.getBoundingBox().inflate(5.0, 3.0, 5.0),
                    e -> e != player && e.isAlive() && !e.isAlliedTo(player));
            if (nearby.size() > 1) {
                target = nearby.get(level.random.nextInt(nearby.size()));
                data.putUUID(TAG_OMNI_TARGET, target.getUUID());
            }
        }

        if (target == null) {
            data.putInt(TAG_OMNI_SLASHES, 0);
            data.remove(TAG_OMNI_NEXT);
            data.remove(TAG_OMNI_TARGET);
            data.remove(TAG_OMNI_INVULN);
            return;
        }

        double ang = (5 - rem) * 1.9;
        Vec3 behind = target.position().add(Math.cos(ang) * 1.55, 0.05, Math.sin(ang) * 1.55);
        Vec3 lookVec = target.position().subtract(behind);
        float yaw = (float) (Math.atan2(lookVec.z, lookVec.x) * (180.0 / Math.PI)) - 90.0F;
        player.teleportTo(level, behind.x, behind.y, behind.z, yaw, 8.0F);
        player.swing(InteractionHand.MAIN_HAND, true);

        if (rem == 5 && target instanceof Player tp && tp.isBlocking()) {
            tp.disableShield(true);
        }

        // Split 4.8F per slash into 60% physical (2.88F) + 40% magic (1.92F) = 24.0 total over 5 slashes
        target.invulnerableTime = 0;
        target.hurt(player.damageSources().playerAttack(player), 2.88F);
        target.invulnerableTime = 0;
        target.hurt(player.damageSources().indirectMagic(player, player), 1.92F);

        Vec3 hitPos = target.position().add(0, target.getBbHeight() * 0.55, 0);
        spawnCritArc(level, hitPos, player.getLookAngle());
        level.sendParticles(ParticleTypes.SWEEP_ATTACK, hitPos.x, hitPos.y, hitPos.z, 1, 0, 0, 0, 0);
        level.playSound(null, target.blockPosition(), SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 0.95F, 1.35F);

        rem--;
        data.putInt(TAG_OMNI_SLASHES, rem);
        if (rem > 0) {
            data.putLong(TAG_OMNI_NEXT, now + 4L);
        } else {
            data.remove(TAG_OMNI_NEXT);
            data.remove(TAG_OMNI_TARGET);
        }
    }

    // --- PLAYER TICK & ARMOR PASSIVE (<50% HP, 45s CD) ---
    public static void tickPlayer(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel level)) return;

        long now = level.getGameTime();
        CompoundTag data = player.getPersistentData();

        boolean fullSet = hasFullArmorSet(player);
        if (fullSet) {
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 45, 0, false, false, false));
        }

        if (data.getInt(TAG_OMNI_SLASHES) > 0) {
            stepOmnislash(player, level);
        }

        long furyUntil = data.getLong(TAG_FURY_UNTIL);
        if (furyUntil > now) {
            if (now % 2 == 0) {
                spawnRing(level, player.position().add(0, 0.95, 0), 3.6, 14, now % 4 == 0 ? BLADE_GOLD : CRIMSON_SPARK);
            }
            if (now % 8 == 0) {
                player.swing(InteractionHand.MAIN_HAND, true);
                level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.75F, 1.4F);
                List<LivingEntity> foes = level.getEntitiesOfClass(LivingEntity.class,
                        player.getBoundingBox().inflate(3.6, 2.2, 3.6),
                        e -> e != player && e.isAlive() && !e.isAlliedTo(player));
                for (LivingEntity foe : foes) {
                    foe.invulnerableTime = 0;
                    foe.hurt(player.damageSources().indirectMagic(player, player), 1.6F); // 10 pulses -> 16.0 total over 4s
                }
            }
        }

        if (now % 2 == 0) {
            int passiveCd = (int) Math.max(0L, (data.getLong(TAG_PASSIVE_CD) - now + 19L) / 20L);
            float furySec = Math.max(0.0F, (furyUntil - now) / 20.0F);
            int furyCd = (int) Math.max(0L, (data.getLong(TAG_FURY_CD) - now + 19L) / 20L);
            int wardCd = (int) Math.max(0L, (data.getLong(TAG_WARD_CD) - now + 19L) / 20L);
            int omniCd = (int) Math.max(0L, (data.getLong(TAG_OMNI_CD) - now + 19L) / 20L);
            int critCount = data.getLong(TAG_CRIT_EXP) > now ? data.getInt(TAG_CRIT_COUNT) : 0;
            boolean holding = isHoldingBlade(player);
            float stunSec = getRemainingStunSec(player);
            float ownStunSec = getOwnStunSec(player);

            ModMessages.sendToPlayer(new HudSyncPacket(
                    fullSet, passiveCd, furySec, furyCd, wardCd, omniCd,
                    critCount, holding, stunSec, ownStunSec
            ), player);
        }
    }

    public static void tryTriggerArmorPassive(ServerPlayer player) {
        if (!hasFullArmorSet(player) || !(player.level() instanceof ServerLevel level)) {
            return;
        }
        if (player.getHealth() > player.getMaxHealth() * 0.5F) {
            return;
        }
        long now = level.getGameTime();
        CompoundTag data = player.getPersistentData();
        if (data.getLong(TAG_PASSIVE_CD) > now) {
            return;
        }

        data.putLong(TAG_PASSIVE_CD, now + PASSIVE_CD_TICKS);
        clearNegativeEffectsAndStuns(player);
        player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 100, 0, false, false, true)); // +4 HP shield
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 80, 1, false, false, true)); // +6.4 HP over 4s
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 100, 0, false, false, true)); // Strength I
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 100, 1, false, false, true)); // Speed II

        Vec3 c = player.position();
        spawnRing(level, c.add(0, 0.4, 0), 4.0, 28, BLADE_GOLD);
        level.playSound(null, player.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.7F, 1.25F);

        List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(4.0, 2.5, 4.0),
                e -> e != player && e.isAlive() && !e.isAlliedTo(player));
        for (LivingEntity target : targets) {
            applyStun(target, 20); // 1.0s defensive wave stun
            Vec3 push = target.position().subtract(c).normalize().scale(0.65);
            target.setDeltaMovement(push.x, 0.22, push.z);
            target.hurtMarked = true;
        }
    }

    public static void spawnCritArc(ServerLevel level, Vec3 center, Vec3 look) {
        Vec3 right = new Vec3(-look.z, 0, look.x);
        if (right.lengthSqr() > 1e-4) right = right.normalize();
        for (int i = -4; i <= 4; i++) {
            double t = i / 4.0;
            Vec3 p = center.add(right.scale(t * 1.4)).add(0, t * 0.45, 0);
            level.sendParticles(i % 2 == 0 ? BLADE_GOLD : CRIMSON_SPARK, p.x, p.y, p.z, 2, 0.04, 0.04, 0.04, 0.01);
        }
    }

    public static void spawnRing(ServerLevel level, Vec3 center, double radius, int count, DustParticleOptions opt) {
        for (int i = 0; i < count; i++) {
            double ang = (2.0 * Math.PI * i) / count;
            level.sendParticles(opt, center.x + Math.cos(ang) * radius, center.y, center.z + Math.sin(ang) * radius, 1, 0, 0, 0, 0);
        }
    }
}
