package com.remielle.mod.ability;

import com.remielle.mod.item.ModItems;
import com.remielle.mod.item.MoonlightBladeItem;
import com.remielle.mod.network.HudSyncPacket;
import com.remielle.mod.network.ModMessages;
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
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;
import org.joml.Vector3f;

import java.util.List;

public class RemielleAbilities {
    public static final String TAG_STEP_CD = "remielle_step_cd_until";
    public static final String TAG_BURST_CD = "remielle_burst_cd_until";
    public static final String TAG_AIR_DASH_UNTIL = "remielle_air_dash_until";
    public static final String TAG_AIR_DASH_READY = "remielle_air_dash_ready";
    public static final String TAG_LUNAR_SHIELD_UNTIL = "remielle_lunar_shield_until";
    public static final String TAG_LUNAR_GLIDE_CD = "remielle_lunar_glide_cd_until";
    public static final String TAG_RADIANCE = "remielle_radiance_stacks";
    public static final String TAG_WING_UNTIL = "remielle_wing_until";
    public static final String TAG_FLIGHT_UNTIL = "remielle_flight_until";
    public static final String TAG_FLIGHT_DIVE = "remielle_flight_dive";
    public static final String TAG_NOFALL_UNTIL = "remielle_nofall_until";
    public static final String TAG_LUMEN_MARKS = "remielle_lumen_marks";
    public static final String TAG_LUMEN_EXP = "remielle_lumen_exp";
    public static final String TAG_LAST_PILLAR_TICK = "remielle_last_pillar_tick";
    public static final String TAG_ATK_SCALE = "remielle_atk_scale";
    public static final String TAG_ATK_TICK = "remielle_atk_tick";
    public static final String TAG_OFFHAND_TARGET = "remielle_offhand_target";
    public static final String TAG_OFFHAND_AT = "remielle_offhand_at";

    public static final String TAG_STUN_UNTIL = "remielle_stun_until";
    public static final String TAG_STUN_CHAIN_START = "kursach_stun_chain_start";
    public static final String TAG_STUN_IMMUNE_UNTIL = "kursach_stun_immune_until";

    private static final int STEP_CD_TICKS = 10 * 20;    // 10s
    private static final int BURST_CD_TICKS = 20 * 20;   // 20s
    private static final int WING_DURATION = 7 * 20;     // 7s
    private static final int FLIGHT_DURATION = 70;       // 3.5s aerial glide
    private static final int LUNAR_GLIDE_CD_TICKS = 90;  // 4.5s internal CD for Lunar Glide buff/shield/reset
    private static final int MAX_RADIANCE = 3;

    public static final DustParticleOptions LUMEN_PINK =
            new DustParticleOptions(new Vector3f(0.95F, 0.45F, 0.88F), 1.35F);
    public static final DustParticleOptions LUMEN_VIOLET =
            new DustParticleOptions(new Vector3f(0.70F, 0.28F, 0.96F), 1.35F);
    public static final DustParticleOptions LUMEN_ICE =
            new DustParticleOptions(new Vector3f(0.84F, 0.93F, 1.00F), 1.25F);

    public static boolean isHoldingRemielleBlade(Player player) {
        return player.getMainHandItem().getItem() instanceof MoonlightBladeItem
                || player.getOffhandItem().getItem() instanceof MoonlightBladeItem;
    }

    public static boolean hasDualBlades(Player player) {
        return player.getMainHandItem().getItem() instanceof MoonlightBladeItem
                && player.getOffhandItem().getItem() instanceof MoonlightBladeItem;
    }

    public static boolean hasFullArmorSet(LivingEntity entity) {
        return entity.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.REMIELLE_HELMET.get())
                && entity.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.REMIELLE_CHESTPLATE.get())
                && entity.getItemBySlot(EquipmentSlot.LEGS).is(ModItems.REMIELLE_LEGGINGS.get())
                && entity.getItemBySlot(EquipmentSlot.FEET).is(ModItems.REMIELLE_BOOTS.get());
    }

    public static int getArmorPieceCount(LivingEntity entity) {
        int c = 0;
        if (entity.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.REMIELLE_HELMET.get())) c++;
        if (entity.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.REMIELLE_CHESTPLATE.get())) c++;
        if (entity.getItemBySlot(EquipmentSlot.LEGS).is(ModItems.REMIELLE_LEGGINGS.get())) c++;
        if (entity.getItemBySlot(EquipmentSlot.FEET).is(ModItems.REMIELLE_BOOTS.get())) c++;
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

    public static boolean isFlightActive(Player player) {
        long now = player.level().getGameTime();
        return player.getPersistentData().getLong(TAG_FLIGHT_UNTIL) > now;
    }

    public static boolean hasFallImmunity(Player player) {
        long now = player.level().getGameTime();
        return player.getPersistentData().getLong(TAG_NOFALL_UNTIL) > now
                || player.getPersistentData().getLong(TAG_FLIGHT_UNTIL) > now
                || player.getPersistentData().getBoolean(TAG_FLIGHT_DIVE);
    }

    public static int getRadianceStacks(Player player) {
        return Math.min(MAX_RADIANCE, Math.max(0, player.getPersistentData().getInt(TAG_RADIANCE)));
    }

    public static void addRadianceStacks(Player player, int amount) {
        int cur = getRadianceStacks(player);
        int next = Math.min(MAX_RADIANCE, Math.max(0, cur + amount));
        player.getPersistentData().putInt(TAG_RADIANCE, next);
    }

    public static void applyStun(LivingEntity target, int durationTicks) {
        if (target == null || target.level().isClientSide || !target.isAlive() || durationTicks <= 0) {
            return;
        }
        long now = target.level().getGameTime();
        CompoundTag data = target.getPersistentData();

        boolean hasDoom = hasFullDoomArmorSet(target);
        int finalTicks = hasDoom ? Math.max(10, (int) Math.round(durationTicks * 0.5D)) : durationTicks;
        long maxChainTicks = hasDoom ? 40L : 80L;

        long activeMaxUntil = Math.max(data.getLong(TAG_STUN_UNTIL),
                Math.max(data.getLong("arlecchino_stun_until"),
                        Math.max(data.getLong("raiden_stun_until"), data.getLong("doomslayer_stun_until"))));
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
        if (finalUntil <= now) {
            return;
        }

        data.putLong(TAG_STUN_UNTIL, finalUntil);
        data.putLong(TAG_STUN_IMMUNE_UNTIL, Math.max(data.getLong(TAG_STUN_IMMUNE_UNTIL), finalUntil + 50L));
        int dur = (int) Math.max(1L, finalUntil - now);
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, dur, 9, false, false, false));
        target.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, dur, 9, false, false, false));
    }

    public static float getRemainingStunSec(LivingEntity entity) {
        long now = entity.level().getGameTime();
        CompoundTag data = entity.getPersistentData();
        long until = Math.max(data.getLong(TAG_STUN_UNTIL), data.getLong("arlecchino_stun_until"));
        until = Math.max(until, data.getLong("raiden_stun_until"));
        until = Math.max(until, data.getLong("doomslayer_stun_until"));
        return Math.max(0.0F, (until - now) / 20.0F);
    }

    public static float getOwnStunSec(LivingEntity entity) {
        long now = entity.level().getGameTime();
        long until = entity.getPersistentData().getLong(TAG_STUN_UNTIL);
        return Math.max(0.0F, (until - now) / 20.0F);
    }

    public static void clearNegativeEffectsAndStuns(LivingEntity entity) {
        var harmful = new java.util.ArrayList<net.minecraft.world.effect.MobEffect>();
        for (MobEffectInstance inst : entity.getActiveEffects()) {
            if (!inst.getEffect().isBeneficial()) {
                harmful.add(inst.getEffect());
            }
        }
        for (var eff : harmful) {
            entity.removeEffect(eff);
        }
        entity.clearFire();
        CompoundTag data = entity.getPersistentData();
        long now = entity.level().getGameTime();
        boolean wasStunned = data.contains(TAG_STUN_UNTIL)
                || data.contains("arlecchino_stun_until")
                || data.contains("raiden_stun_until")
                || data.contains("doomslayer_stun_until");
        data.remove(TAG_STUN_UNTIL);
        data.remove("arlecchino_stun_until");
        data.remove("raiden_stun_until");
        data.remove("doomslayer_stun_until");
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

    // --- MELEE DUAL-BLADE HIT & LUMEN REFRACTION ---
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

        boolean dual = hasDualBlades(player);
        applyLumenMark(player, level, target, 1);

        if (dual) {
            // Schedule visible offhand follow-up swing + X-slash 3 ticks (0.15s) after main hand
            pdata.putUUID(TAG_OFFHAND_TARGET, target.getUUID());
            pdata.putLong(TAG_OFFHAND_AT, now + 3L);
        }

        // Winged Grace follow-up pillar after Q Burst (0.5s internal CD)
        CompoundTag td = target.getPersistentData();
        if (pdata.getLong(TAG_WING_UNTIL) > now
                && now - td.getLong(TAG_LAST_PILLAR_TICK) >= 10L) {
            td.putLong(TAG_LAST_PILLAR_TICK, now);
            spawnLuminizePillar(level, target.position(), 1.35);
            target.invulnerableTime = 0;
            target.hurt(player.damageSources().indirectMagic(player, player), 2.0F);
        }
    }

    private static void applyLumenMark(ServerPlayer player, ServerLevel level, LivingEntity target, int amount) {
        CompoundTag td = target.getPersistentData();
        long now = level.getGameTime();
        int marks = td.getLong(TAG_LUMEN_EXP) > now ? td.getInt(TAG_LUMEN_MARKS) : 0;
        marks += amount;
        td.putLong(TAG_LUMEN_EXP, now + 160L);

        if (marks >= 3) {
            td.putInt(TAG_LUMEN_MARKS, 0);
            triggerLumenRefraction(player, level, target);
        } else {
            td.putInt(TAG_LUMEN_MARKS, marks);
            level.sendParticles(LUMEN_PINK, target.getX(), target.getY() + target.getBbHeight() * 0.6, target.getZ(),
                    5, 0.25, 0.25, 0.25, 0.02);
        }
    }

    private static void executeOffhandStrike(ServerPlayer player, ServerLevel level) {
        CompoundTag pdata = player.getPersistentData();
        if (!pdata.hasUUID(TAG_OFFHAND_TARGET)) return;
        var uuid = pdata.getUUID(TAG_OFFHAND_TARGET);
        pdata.remove(TAG_OFFHAND_TARGET);
        pdata.remove(TAG_OFFHAND_AT);

        if (!hasDualBlades(player)) return;
        if (!(level.getEntity(uuid) instanceof LivingEntity target) || !target.isAlive()) return;
        if (target.distanceToSqr(player) > 42.25D) return; // max 6.5 blocks

        // Force visible left-hand swing animation on BOTH 1st-person client & 3rd-person observers
        player.swinging = false;
        player.swingTime = 0;
        player.swing(InteractionHand.OFF_HAND, true);
        level.getChunkSource().broadcastAndSend(player,
                new net.minecraft.network.protocol.game.ClientboundAnimatePacket(player, 3));

        // 2.5 physical + 1.5 magic (= 4.0 total) bypassing i-frames
        target.invulnerableTime = 0;
        target.hurt(player.damageSources().playerAttack(player), 2.5F);
        target.invulnerableTime = 0;
        target.hurt(player.damageSources().indirectMagic(player, player), 1.5F);
        spawnXSlash(level, target.position().add(0, target.getBbHeight() * 0.55, 0));
        level.playSound(null, target.blockPosition(), SoundEvents.AMETHYST_BLOCK_BREAK,
                SoundSource.PLAYERS, 0.85F, 1.45F);
        level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP,
                SoundSource.PLAYERS, 0.75F, 1.35F);

        applyLumenMark(player, level, target, 1);
    }

    private static void triggerLumenRefraction(ServerPlayer player, ServerLevel level, LivingEntity target) {
        target.invulnerableTime = 0;
        target.hurt(player.damageSources().indirectMagic(player, player), 3.0F);
        addRadianceStacks(player, 1);

        // Full 4/4 Passive "Lunar Glide" (4.5s ICD): Speed II (2.5s), +2.0 HP shield (3s), resets 1 air-dash / double-jump (4s window)
        if (hasFullArmorSet(player)) {
            long now = level.getGameTime();
            CompoundTag data = player.getPersistentData();
            if (now >= data.getLong(TAG_LUNAR_GLIDE_CD)) {
                data.putLong(TAG_LUNAR_GLIDE_CD, now + LUNAR_GLIDE_CD_TICKS);
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 50, 1, false, false, true));
                player.setAbsorptionAmount(Math.max(player.getAbsorptionAmount(), 2.0F));
                data.putLong(TAG_LUNAR_SHIELD_UNTIL, now + 60L); // 3s shield
                data.putBoolean(TAG_AIR_DASH_READY, true);
                data.putLong(TAG_AIR_DASH_UNTIL, now + 80L); // 4s window
            }
        }

        Vec3 p = target.position().add(0, target.getBbHeight() * 0.6, 0);
        level.sendParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 10, 0.25, 0.35, 0.25, 0.05);
        level.sendParticles(LUMEN_ICE, p.x, p.y, p.z, 12, 0.35, 0.35, 0.35, 0.04);
        level.playSound(null, target.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME,
                SoundSource.PLAYERS, 1.0F, 1.35F);
    }

    public static void performLunarAirDash(ServerPlayer player) {
        if (!hasFullArmorSet(player) || player.onGround() || !(player.level() instanceof ServerLevel level)) {
            return;
        }
        long now = level.getGameTime();
        CompoundTag data = player.getPersistentData();
        if (!data.getBoolean(TAG_AIR_DASH_READY) || now > data.getLong(TAG_AIR_DASH_UNTIL)) {
            return;
        }
        data.putBoolean(TAG_AIR_DASH_READY, false);
        data.remove(TAG_AIR_DASH_UNTIL);
        data.putLong(TAG_NOFALL_UNTIL, now + 45L);
        com.remielle.mod.epicfight.RemielleEpicFightBridge.playSkill(player, com.remielle.mod.epicfight.RemielleEpicFightBridge.SkillAnim.AIR_DASH);

        Vec3 look = player.getLookAngle();
        Vec3 horiz = new Vec3(look.x, 0.0, look.z);
        horiz = horiz.lengthSqr() > 1e-4 ? horiz.normalize() : new Vec3(0, 0, 1);
        player.setDeltaMovement(horiz.x * 0.90D, Math.max(0.54D, look.y * 0.35D + 0.50D), horiz.z * 0.90D);
        player.hurtMarked = true;
        player.fallDistance = 0.0F;

        Vec3 p = player.position();
        spawnRing(level, p.add(0, 0.25, 0), 1.6, 16, LUMEN_ICE);
        level.sendParticles(ParticleTypes.END_ROD, p.x, p.y + 0.5, p.z, 12, 0.3, 0.2, 0.3, 0.05);
        level.playSound(null, player.blockPosition(), SoundEvents.ENDER_DRAGON_FLAP, SoundSource.PLAYERS, 0.75F, 1.45F);
    }

    // --- E SKILL: CRESCENT STEP (CD 10s) ---
    public static void activateCrescentStep(ServerPlayer player) {
        if (!isHoldingRemielleBlade(player) || !(player.level() instanceof ServerLevel level)) {
            return;
        }
        long now = level.getGameTime();
        CompoundTag data = player.getPersistentData();
        long cdUntil = data.getLong(TAG_STEP_CD);
        if (cdUntil > now) {
            if (!player.onGround() && data.getBoolean(TAG_AIR_DASH_READY) && now <= data.getLong(TAG_AIR_DASH_UNTIL)) {
                performLunarAirDash(player);
                return;
            }
            int rem = (int) Math.ceil((cdUntil - now) / 20.0D);
            player.displayClientMessage(Component.literal("§dТанец Полумесяца: §7КД " + rem + "с"), true);
            return;
        }

        data.putLong(TAG_STEP_CD, now + STEP_CD_TICKS);
        data.putLong(TAG_NOFALL_UNTIL, now + 35L);
        com.remielle.mod.epicfight.RemielleEpicFightBridge.playSkill(player, com.remielle.mod.epicfight.RemielleEpicFightBridge.SkillAnim.CRESCENT_STEP);

        Vec3 look = player.getLookAngle();
        Vec3 horiz = new Vec3(look.x, 0, look.z);
        if (horiz.lengthSqr() > 1e-4) {
            horiz = horiz.normalize();
        } else {
            horiz = new Vec3(0, 0, 1);
        }
        player.setDeltaMovement(horiz.x * 0.95D, Math.max(0.24D, look.y * 0.45D + 0.22D), horiz.z * 0.95D);
        player.hurtMarked = true;

        if (hasDualBlades(player)) {
            player.swing(InteractionHand.MAIN_HAND, true);
            player.swing(InteractionHand.OFF_HAND, true);
        } else {
            player.swing(InteractionHand.MAIN_HAND, true);
        }

        Vec3 center = player.position().add(horiz.scale(1.8)).add(0, 1.0, 0);
        spawnCrescentArc(level, center, look);
        level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP,
                SoundSource.PLAYERS, 1.0F, 1.25F);
        level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME,
                SoundSource.PLAYERS, 0.9F, 1.15F);

        List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class,
                new AABB(center, center).inflate(4.5, 2.8, 4.5),
                e -> e != player && e.isAlive() && !e.isAlliedTo(player));

        for (LivingEntity target : targets) {
            target.invulnerableTime = 0;
            target.hurt(player.damageSources().playerAttack(player), 7.5F);
            target.invulnerableTime = 0;
            target.hurt(player.damageSources().indirectMagic(player, player), 3.0F);
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1));
            CompoundTag td = target.getPersistentData();
            if (td.getLong(TAG_LUMEN_EXP) > now && td.getInt(TAG_LUMEN_MARKS) > 0) {
                td.putInt(TAG_LUMEN_MARKS, 0);
                triggerLumenRefraction(player, level, target);
            } else {
                td.putInt(TAG_LUMEN_MARKS, Math.min(2, td.getInt(TAG_LUMEN_MARKS) + 1));
                td.putLong(TAG_LUMEN_EXP, now + 160L);
            }
        }

        addRadianceStacks(player, 1);
        player.heal(2.0F); // +1 heart
    }

    // --- Q ULTIMATE: LUMINIZE BURST (CD 20s) ---
    public static void activateLuminizeBurst(ServerPlayer player) {
        if (!isHoldingRemielleBlade(player) || !(player.level() instanceof ServerLevel level)) {
            return;
        }
        long now = level.getGameTime();
        CompoundTag data = player.getPersistentData();
        long cdUntil = data.getLong(TAG_BURST_CD);
        if (cdUntil > now) {
            int rem = (int) Math.ceil((cdUntil - now) / 20.0D);
            player.displayClientMessage(Component.literal("§dБлеск Луны: §7КД " + rem + "с"), true);
            return;
        }

        int stacks = getRadianceStacks(player);
        data.putInt(TAG_RADIANCE, 0);
        data.putLong(TAG_BURST_CD, now + BURST_CD_TICKS);
        data.putLong(TAG_WING_UNTIL, now + WING_DURATION);
        com.remielle.mod.epicfight.RemielleEpicFightBridge.playSkill(player, com.remielle.mod.epicfight.RemielleEpicFightBridge.SkillAnim.LUMINIZE_BURST);

        // Usable while stunned: cleanses all stuns and negative effects!
        clearNegativeEffectsAndStuns(player);

        float damage = 8.5F + 2.0F * stacks; // 8.5 .. 14.5 magic (aligned with Arlecchino/Raiden)
        player.heal(3.0F); // +1.5 hearts
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, WING_DURATION, 1, false, false, true));

        Vec3 center = player.position();
        for (int i = 0; i < 6; i++) {
            double ang = (Math.PI * 2.0 * i) / 6.0;
            Vec3 pillarPos = center.add(Math.cos(ang) * 3.2, 0, Math.sin(ang) * 3.2);
            spawnLuminizePillar(level, pillarPos, 2.2);
        }
        spawnRing(level, center.add(0, 0.35, 0), 6.2, 42, LUMEN_PINK);
        level.sendParticles(ParticleTypes.FLASH, center.x, center.y + 1.4, center.z, 2, 0.3, 0.3, 0.3, 0);
        level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME,
                SoundSource.PLAYERS, 1.3F, 0.75F);
        level.playSound(null, player.blockPosition(), SoundEvents.TRIDENT_THUNDER,
                SoundSource.PLAYERS, 0.9F, 1.35F);

        List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(6.5, 3.5, 6.5),
                e -> e != player && e.isAlive() && !e.isAlliedTo(player));

        for (LivingEntity target : targets) {
            target.invulnerableTime = 0;
            target.hurt(player.damageSources().indirectMagic(player, player), damage);
            spawnLuminizePillar(level, target.position(), 1.8);
            if (stacks >= 2) {
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 35, 1));
            }
        }
    }

    // --- [O] WINGED FLIGHT -> ENTRY IMPACT (REQUIRES 3/3 RADIANCE) ---
    public static void triggerWingedFlight(ServerPlayer player) {
        if (!isHoldingRemielleBlade(player) || !(player.level() instanceof ServerLevel level)) {
            return;
        }
        if (isFlightActive(player)) {
            launchEntryDive(player);
            return;
        }
        int stacks = getRadianceStacks(player);
        if (stacks < MAX_RADIANCE) {
            player.displayClientMessage(Component.literal("§dПолёт Крыльев: §7нужно 3/3 Сияния (" + stacks + "/3)"), true);
            return;
        }

        long now = level.getGameTime();
        CompoundTag data = player.getPersistentData();
        data.putInt(TAG_RADIANCE, 0);
        data.putLong(TAG_FLIGHT_UNTIL, now + FLIGHT_DURATION);
        data.putLong(TAG_NOFALL_UNTIL, now + FLIGHT_DURATION + 80L);
        data.putBoolean(TAG_FLIGHT_DIVE, false);
        com.remielle.mod.epicfight.RemielleEpicFightBridge.playSkill(player, com.remielle.mod.epicfight.RemielleEpicFightBridge.SkillAnim.WING_SOAR);

        player.setDeltaMovement(player.getDeltaMovement().x * 0.4, 0.92D, player.getDeltaMovement().z * 0.4);
        player.hurtMarked = true;
        player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, FLIGHT_DURATION, 0, false, false, false));

        Vec3 p = player.position();
        spawnRing(level, p.add(0, 0.4, 0), 2.8, 28, LUMEN_VIOLET);
        level.sendParticles(ParticleTypes.END_ROD, p.x, p.y + 1.0, p.z, 24, 0.7, 0.5, 0.7, 0.08);
        level.playSound(null, player.blockPosition(), SoundEvents.ENDER_DRAGON_FLAP,
                SoundSource.PLAYERS, 1.0F, 1.2F);
        player.displayClientMessage(Component.literal("§dНажмите ПКМ или [O] для Атаки при входе!"), true);
    }

    public static void launchEntryDive(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        CompoundTag data = player.getPersistentData();
        data.remove(TAG_FLIGHT_UNTIL);
        data.putBoolean(TAG_FLIGHT_DIVE, true);
        data.putLong(TAG_NOFALL_UNTIL, level.getGameTime() + 80L);
        com.remielle.mod.epicfight.RemielleEpicFightBridge.playSkill(player, com.remielle.mod.epicfight.RemielleEpicFightBridge.SkillAnim.WING_DIVE);
        player.removeEffect(MobEffects.SLOW_FALLING);

        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        HitResult hit = level.clip(new ClipContext(
                eye, eye.add(look.scale(26.0D)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        Vec3 dest = hit.getLocation();
        Vec3 delta = dest.subtract(player.position());
        double len = Math.max(0.1D, delta.length());
        Vec3 vel = delta.scale(Math.min(2.4D, len * 0.45D) / len);

        player.setDeltaMovement(vel.x, Math.min(-0.65D, vel.y), vel.z);
        player.hurtMarked = true;
        level.playSound(null, player.blockPosition(), SoundEvents.TRIDENT_RIPTIDE_3,
                SoundSource.PLAYERS, 1.0F, 1.35F);
    }

    public static void executeEntryImpact(ServerPlayer player, ServerLevel level) {
        CompoundTag data = player.getPersistentData();
        data.remove(TAG_FLIGHT_DIVE);
        data.remove(TAG_FLIGHT_UNTIL);
        data.putLong(TAG_NOFALL_UNTIL, level.getGameTime() + 30L);

        Vec3 c = player.position();
        spawnRing(level, c.add(0, 0.3, 0), 4.0, 36, LUMEN_PINK);
        spawnRing(level, c.add(0, 0.6, 0), 2.5, 24, LUMEN_ICE);
        spawnLuminizePillar(level, c, 3.0);
        for (int i = 0; i < 4; i++) {
            double ang = (Math.PI * 0.5) * i + 0.4;
            spawnLuminizePillar(level, c.add(Math.cos(ang) * 2.5, 0, Math.sin(ang) * 2.5), 2.2);
        }
        level.sendParticles(ParticleTypes.FLASH, c.x, c.y + 1.0, c.z, 3, 0.3, 0.3, 0.3, 0);
        level.playSound(null, player.blockPosition(), SoundEvents.TRIDENT_THUNDER, SoundSource.PLAYERS, 1.2F, 1.05F);
        level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.3F, 0.8F);

        long now = level.getGameTime();
        boolean resetStep = false;
        List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(4.0, 3.0, 4.0),
                e -> e != player && e.isAlive() && !e.isAlliedTo(player));

        for (LivingEntity target : targets) {
            if (target.distanceTo(player) > 4.1F) continue;
            if (target instanceof Player tp && tp.isBlocking()) {
                tp.disableShield(true);
            }
            target.invulnerableTime = 0;
            target.hurt(player.damageSources().playerAttack(player), 12.0F);
            target.invulnerableTime = 0;
            target.hurt(player.damageSources().indirectMagic(player, player), 6.0F);
            applyStun(target, 25); // 1.25s stun

            CompoundTag td = target.getPersistentData();
            if (td.getLong(TAG_LUMEN_EXP) > now && td.getInt(TAG_LUMEN_MARKS) > 0) {
                td.putInt(TAG_LUMEN_MARKS, 0);
                triggerLumenRefraction(player, level, target);
                resetStep = true;
            }
        }

        if (resetStep) {
            data.remove(TAG_STEP_CD);
        }
    }

    // --- ARMOR PASSIVE TICK & LUNAR GLIDE ---
    public static void tickPlayer(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel level)) return;

        long now = level.getGameTime();
        CompoundTag data = player.getPersistentData();

        boolean fullSet = hasFullArmorSet(player);
        if (fullSet) {
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 45, 0, false, false, false));
        }

        long shieldUntil = data.getLong(TAG_LUNAR_SHIELD_UNTIL);
        if (shieldUntil > 0L && now >= shieldUntil) {
            data.remove(TAG_LUNAR_SHIELD_UNTIL);
            if (!player.hasEffect(MobEffects.ABSORPTION) && player.getAbsorptionAmount() > 0.0F) {
                player.setAbsorptionAmount(Math.max(0.0F, player.getAbsorptionAmount() - 2.0F));
            }
        }

        if (data.getBoolean(TAG_AIR_DASH_READY) && now > data.getLong(TAG_AIR_DASH_UNTIL)) {
            data.putBoolean(TAG_AIR_DASH_READY, false);
        }

        long offhandAt = data.getLong(TAG_OFFHAND_AT);
        if (offhandAt > 0L && now >= offhandAt) {
            executeOffhandStrike(player, level);
        }

        long flightUntil = data.getLong(TAG_FLIGHT_UNTIL);
        if (flightUntil > 0L) {
            if (now >= flightUntil) {
                launchEntryDive(player);
            } else if (now % 2 == 0) {
                Vec3 p = player.position();
                level.sendParticles(LUMEN_VIOLET, p.x, p.y + 0.9, p.z, 4, 0.45, 0.2, 0.45, 0.02);
            }
        }

        if (data.getBoolean(TAG_FLIGHT_DIVE)) {
            Vec3 p = player.position();
            level.sendParticles(LUMEN_PINK, p.x, p.y + 0.8, p.z, 5, 0.25, 0.25, 0.25, 0.02);
            if (player.onGround() || player.isInWater()) {
                executeEntryImpact(player, level);
            }
        }

        if (now % 2 == 0) {
            float airDashSec = (fullSet && data.getBoolean(TAG_AIR_DASH_READY))
                    ? Math.max(0.0F, (data.getLong(TAG_AIR_DASH_UNTIL) - now) / 20.0F)
                    : 0.0F;
            float wingSec = Math.max(0.0F, (data.getLong(TAG_WING_UNTIL) - now) / 20.0F);
            int stepCd = (int) Math.max(0L, (data.getLong(TAG_STEP_CD) - now + 19L) / 20L);
            int burstCd = (int) Math.max(0L, (data.getLong(TAG_BURST_CD) - now + 19L) / 20L);
            int radiance = getRadianceStacks(player);
            boolean soaring = isFlightActive(player) || data.getBoolean(TAG_FLIGHT_DIVE);
            boolean dual = hasDualBlades(player);
            boolean holding = isHoldingRemielleBlade(player);
            float stunSec = getRemainingStunSec(player);
            float ownStunSec = getOwnStunSec(player);

            ModMessages.sendToPlayer(new HudSyncPacket(
                    fullSet, airDashSec, wingSec, stepCd, burstCd,
                    radiance, soaring, dual, holding, stunSec, ownStunSec
            ), player);
        }
    }

    // --- PARTICLE HELPERS ---
    public static void spawnLuminizePillar(ServerLevel level, Vec3 pos, double scale) {
        for (int y = 0; y < 9; y++) {
            double py = pos.y + y * 0.65;
            level.sendParticles(y % 2 == 0 ? LUMEN_PINK : LUMEN_ICE, pos.x, py, pos.z,
                    3, 0.14 * scale, 0.15, 0.14 * scale, 0.01);
        }
        level.sendParticles(ParticleTypes.END_ROD, pos.x, pos.y + 1.2, pos.z, 6, 0.15 * scale, 0.8, 0.15 * scale, 0.02);
    }

    public static void spawnXSlash(ServerLevel level, Vec3 c) {
        for (int i = -4; i <= 4; i++) {
            double o = i * 0.18;
            level.sendParticles(LUMEN_PINK, c.x + o, c.y + o, c.z - o * 0.4, 1, 0, 0, 0, 0);
            level.sendParticles(LUMEN_ICE, c.x - o, c.y + o, c.z + o * 0.4, 1, 0, 0, 0, 0);
        }
    }

    public static void spawnCrescentArc(ServerLevel level, Vec3 center, Vec3 look) {
        Vec3 right = new Vec3(-look.z, 0, look.x);
        if (right.lengthSqr() > 1e-4) right = right.normalize();
        for (int i = -6; i <= 6; i++) {
            double t = i / 6.0;
            Vec3 p = center.add(right.scale(t * 2.1)).add(look.scale((1.0 - Math.abs(t)) * 1.1));
            level.sendParticles(i % 2 == 0 ? LUMEN_PINK : LUMEN_VIOLET, p.x, p.y + t * 0.35, p.z, 2, 0.04, 0.04, 0.04, 0.01);
            level.sendParticles(LUMEN_ICE, p.x, p.y - t * 0.35, p.z, 1, 0.04, 0.04, 0.04, 0.01);
        }
    }

    public static void spawnRing(ServerLevel level, Vec3 center, double radius, int count, DustParticleOptions opt) {
        for (int i = 0; i < count; i++) {
            double ang = (2.0 * Math.PI * i) / count;
            double x = center.x + Math.cos(ang) * radius;
            double z = center.z + Math.sin(ang) * radius;
            level.sendParticles(opt, x, center.y, z, 1, 0, 0, 0, 0);
        }
    }
}
