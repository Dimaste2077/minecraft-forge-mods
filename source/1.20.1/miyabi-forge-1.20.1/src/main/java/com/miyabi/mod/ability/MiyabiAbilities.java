package com.miyabi.mod.ability;

import com.miyabi.mod.epicfight.MiyabiEpicFightBridge;
import com.miyabi.mod.item.ModItems;
import com.miyabi.mod.network.HudSyncPacket;
import com.miyabi.mod.network.ModMessages;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class MiyabiAbilities {
    private static final String TAG_FROST_STACKS = "miyabi_frost_stacks";
    private static final String TAG_COMBO_STEP = "miyabi_combo_step";
    private static final String TAG_COMBO_EXP = "miyabi_combo_exp";
    private static final String TAG_DEFLECT_UNTIL = "miyabi_deflect_until";
    private static final String TAG_DEFENSIVE_PARRY_CD = "miyabi_defensive_parry_cd";
    private static final String TAG_AURA_UNTIL = "miyabi_aura_until";
    private static final String TAG_SKILL_CD = "miyabi_skill_cd_until";
    private static final String TAG_SHIMOTSUKI_CD = "miyabi_shimotsuki_cd_until";
    private static final String TAG_BURST_CD = "miyabi_burst_cd_until";
    private static final String TAG_EVADE_UNTIL = "miyabi_evade_until";

    // Shimotsuki delayed slash sequence
    private static final String TAG_SHIMO_AT = "miyabi_shimo_at";
    private static final String TAG_SHIMO_TICKS_LEFT = "miyabi_shimo_left";
    private static final String TAG_SHIMO_TIER = "miyabi_shimo_tier"; // 1 (3 stacks) or 2 (6 stacks)

    // Lingering Snow delayed burst
    private static final String TAG_SNOW_AT = "miyabi_snow_at";
    private static final String TAG_SNOW_X = "miyabi_snow_x";
    private static final String TAG_SNOW_Y = "miyabi_snow_y";
    private static final String TAG_SNOW_Z = "miyabi_snow_z";

    // Target Frostburn debuffs
    private static final String TAG_ICEFIRE_UNTIL = "miyabi_icefire_until";
    private static final String TAG_FROSTBURN_CD = "miyabi_frostburn_cd_until";
    private static final String TAG_ATK_SCALE = "miyabi_atk_scale";
    private static final String TAG_ATK_TICK = "miyabi_atk_tick";

    // Cross-mod stun tags
    public static final String TAG_STUN_UNTIL = "miyabi_stun_until";
    public static final String TAG_STUN_CHAIN_START = "kursach_stun_chain_start";
    public static final String TAG_STUN_IMMUNE_UNTIL = "kursach_stun_immune_until";

    private static final int MAX_FROST = 6;
    private static final int SKILL_CD_TICKS = 8 * 20;          // 8s
    private static final int SHIMO_CD_TICKS = 4 * 20;          // 4s
    private static final int DEFENSIVE_PARRY_CD_TICKS = 6 * 20;// 6s
    private static final int BURST_CD_TICKS = 22 * 20;         // 22s

    public static final DustParticleOptions FROST_CYAN =
            new DustParticleOptions(new Vector3f(0.32F, 0.88F, 1.00F), 1.40F);
    public static final DustParticleOptions ICEFIRE_BLUE =
            new DustParticleOptions(new Vector3f(0.14F, 0.42F, 0.98F), 1.55F);
    public static final DustParticleOptions SNOW_WHITE =
            new DustParticleOptions(new Vector3f(0.90F, 0.97F, 1.00F), 1.25F);

    public static boolean isHoldingKatana(Player player) {
        return player.getMainHandItem().is(ModItems.TAILLESS.get())
                || player.getOffhandItem().is(ModItems.TAILLESS.get());
    }

    public static boolean hasFullArmorSet(LivingEntity entity) {
        return entity.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.MIYABI_HELMET.get())
                && entity.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.MIYABI_CHESTPLATE.get())
                && entity.getItemBySlot(EquipmentSlot.LEGS).is(ModItems.MIYABI_LEGGINGS.get())
                && entity.getItemBySlot(EquipmentSlot.FEET).is(ModItems.MIYABI_BOOTS.get());
    }

    public static int countMiyabiArmorPieces(LivingEntity entity) {
        int c = 0;
        if (entity.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.MIYABI_HELMET.get())) c++;
        if (entity.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.MIYABI_CHESTPLATE.get())) c++;
        if (entity.getItemBySlot(EquipmentSlot.LEGS).is(ModItems.MIYABI_LEGGINGS.get())) c++;
        if (entity.getItemBySlot(EquipmentSlot.FEET).is(ModItems.MIYABI_BOOTS.get())) c++;
        return c;
    }

    public static boolean isEvading(LivingEntity entity) {
        return entity.level().getGameTime() < entity.getPersistentData().getLong(TAG_EVADE_UNTIL);
    }

    public static boolean isDeflectActive(LivingEntity entity) {
        return hasFullArmorSet(entity) && entity.level().getGameTime() < entity.getPersistentData().getLong(TAG_DEFLECT_UNTIL);
    }

    public static void consumeDeflect(LivingEntity entity) {
        entity.getPersistentData().remove(TAG_DEFLECT_UNTIL);
    }

    public static void onSuccessfulIaidoParry(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        CompoundTag data = player.getPersistentData();
        // Cleanse any stun tags and grant stun immunity briefly so no mod's stun lands through the parry
        data.remove(TAG_STUN_UNTIL);
        data.remove("arlecchino_stun_until");
        data.remove("raiden_stun_until");
        data.remove("remielle_stun_until");
        data.remove("ronova_stun_until");
        data.remove("juggernaut_stun_until");
        data.remove("kaneki_stun_until");
        data.remove("doomslayer_stun_until");
        data.putLong(TAG_STUN_IMMUNE_UNTIL, Math.max(data.getLong(TAG_STUN_IMMUNE_UNTIL), now + 20L));

        addFrostStacks(player, 3);
        Vec3 pos = player.position().add(0, 0.9, 0);
        spawnFrostRing(level, pos, 3.5, 28);
        level.sendParticles(SNOW_WHITE, pos.x, pos.y, pos.z, 18, 0.6, 0.4, 0.6, 0.05);
        level.playSound(null, player.blockPosition(), SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 1.0F, 1.45F);
        level.playSound(null, player.blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 0.8F, 1.25F);

        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(3.6, 2.5, 3.6))) {
            if (target == player || !target.isAlive() || target.distanceTo(player) > 3.6D) continue;
            target.invulnerableTime = 0;
            target.hurt(player.damageSources().indirectMagic(player, player), 4.5F);
        }

        player.displayClientMessage(Component.translatable("message.miyabi.iaido_deflect"), true);
        syncHud(player);
    }

    public static int getFrostStacks(Player player) {
        return Math.min(MAX_FROST, Math.max(0, player.getPersistentData().getInt(TAG_FROST_STACKS)));
    }

    public static void addFrostStacks(Player player, int amount) {
        int next = Math.min(MAX_FROST, Math.max(0, getFrostStacks(player) + amount));
        player.getPersistentData().putInt(TAG_FROST_STACKS, next);
    }

    public static void captureAttackScale(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        data.putFloat(TAG_ATK_SCALE, player.getAttackStrengthScale(0.5F));
        data.putLong(TAG_ATK_TICK, player.level().getGameTime());
    }

    public static float getCapturedAttackScale(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        long now = player.level().getGameTime();
        return (now - data.getLong(TAG_ATK_TICK) <= 1L)
                ? data.getFloat(TAG_ATK_SCALE)
                : player.getAttackStrengthScale(0.5F);
    }

    /**
     * Katana basic hit: builds Fallen Frost, applies Icefire, triggers Frostburn - Break,
     * and on every 4th strike (with 4/4 armor) activates Iaido Deflect!
     */
    public static void onKatanaHit(ServerPlayer player, LivingEntity target) {
        if (target == null || !target.isAlive() || !(player.level() instanceof ServerLevel level)) {
            return;
        }
        if (getCapturedAttackScale(player) < 0.75F) {
            return;
        }

        long now = level.getGameTime();
        CompoundTag pdata = player.getPersistentData();
        addFrostStacks(player, 1);

        // Section 6 Aura bonus (+15% magic follow-up)
        if (pdata.getLong(TAG_AURA_UNTIL) > now) {
            target.invulnerableTime = 0;
            target.hurt(player.damageSources().indirectMagic(player, player), 1.8F);
        }

        // 4-hit combo -> triggers Frostburn Break (if Icefire)
        int step = pdata.getLong(TAG_COMBO_EXP) > now ? pdata.getInt(TAG_COMBO_STEP) : 0;
        step++;
        pdata.putLong(TAG_COMBO_EXP, now + 90L);
        if (step >= 4) {
            pdata.putInt(TAG_COMBO_STEP, 0);
            applyOrTriggerFrostburn(player, level, target, true);
        } else {
            pdata.putInt(TAG_COMBO_STEP, step);
            applyOrTriggerFrostburn(player, level, target, false);
        }

        Vec3 tp = target.position().add(0, target.getBbHeight() * 0.55, 0);
        level.sendParticles(FROST_CYAN, tp.x, tp.y, tp.z, 7, 0.25, 0.25, 0.25, 0.02);
        syncHud(player);
    }

    private static void applyOrTriggerFrostburn(ServerPlayer player, ServerLevel level, LivingEntity target, boolean triggerBreak) {
        long now = level.getGameTime();
        CompoundTag td = target.getPersistentData();
        boolean hasIcefire = td.getLong(TAG_ICEFIRE_UNTIL) > now;
        if (hasIcefire && triggerBreak && now >= td.getLong(TAG_FROSTBURN_CD)) {
            td.putLong(TAG_FROSTBURN_CD, now + 120L); // 6s per-target CD
            td.remove(TAG_ICEFIRE_UNTIL);

            Vec3 pos = target.position().add(0, target.getBbHeight() * 0.5, 0);
            spawnFrostRing(level, pos, 2.5, 22);
            level.sendParticles(ParticleTypes.SNOWFLAKE, pos.x, pos.y, pos.z, 18, 0.4, 0.4, 0.4, 0.06);
            level.playSound(null, target.blockPosition(), SoundEvents.GLASS_BREAK,
                    SoundSource.PLAYERS, 0.9F, 1.35F);

            target.invulnerableTime = 0;
            target.hurt(player.damageSources().indirectMagic(player, player), 3.0F);
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 1));
            addFrostStacks(player, 2);
            player.displayClientMessage(Component.translatable("message.miyabi.frostburn_break"), true);
        } else {
            td.putLong(TAG_ICEFIRE_UNTIL, now + 200L); // 10s Icefire mark
        }
    }

    /**
     * E Skill (RMB or Key L, 8s CD): Hisetsu — Frost Dash
     * Dashes 6.5 blocks forward with twin frost slashes (6.5 magic dmg), triggers Frostburn Break if marked,
     * grants +2 Fallen Frost and Speed I (3s).
     */
    public static void activateHisetsu(ServerPlayer player) {
        if (!isHoldingKatana(player)) return;
        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        CompoundTag data = player.getPersistentData();
        if (now < data.getLong(TAG_SKILL_CD)) return;

        data.putLong(TAG_SKILL_CD, now + SKILL_CD_TICKS);
        MiyabiEpicFightBridge.playSkill(player, MiyabiEpicFightBridge.SkillAnim.HISETSU);
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 60, 0, false, false));

        Vec3 start = player.position();
        Vec3 look = player.getLookAngle().normalize();
        Vec3 horiz = new Vec3(look.x, 0.0, look.z);
        horiz = horiz.lengthSqr() < 0.001 ? new Vec3(0, 0, 1) : horiz.normalize();

        double dist = 6.5;
        HitResult hit = level.clip(new ClipContext(player.getEyePosition(),
                player.getEyePosition().add(horiz.scale(dist)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        Vec3 end = hit.getType() != HitResult.Type.MISS
                ? hit.getLocation().subtract(horiz.scale(0.6))
                : start.add(horiz.scale(dist));

        double actualDist = Math.min(dist, start.distanceTo(end));
        if (level.noCollision(player, player.getBoundingBox().move(end.subtract(start)))) {
            player.teleportTo(end.x, end.y + 0.05, end.z);
        } else {
            player.setDeltaMovement(horiz.scale(1.45).add(0.0, 0.16, 0.0));
            player.hurtMarked = true;
            actualDist = 3.5;
        }
        player.fallDistance = 0.0F;

        Set<UUID> hitIds = new HashSet<>();
        for (double d = 0.5; d <= actualDist + 1.5; d += 0.8) {
            Vec3 p = start.add(horiz.scale(d)).add(0, 1.0, 0);
            level.sendParticles(FROST_CYAN, p.x, p.y, p.z, 3, 0.25, 0.2, 0.25, 0.02);
            level.sendParticles(ICEFIRE_BLUE, p.x, p.y, p.z, 2, 0.2, 0.2, 0.2, 0.01);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(p, p).inflate(1.5))) {
                if (e != player && e.isAlive() && hitIds.add(e.getUUID())) {
                    e.invulnerableTime = 0;
                    e.hurt(player.damageSources().indirectMagic(player, player), 6.5F);
                    applyOrTriggerFrostburn(player, level, e, true);
                }
            }
        }

        addFrostStacks(player, 2);
        spawnFrostRing(level, player.position().add(0, 0.4, 0), 2.4, 20);
        level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP,
                SoundSource.PLAYERS, 1.0F, 1.25F);
        level.playSound(null, player.blockPosition(), SoundEvents.GLASS_BREAK,
                SoundSource.PLAYERS, 0.6F, 1.55F);
        syncHud(player);
    }

    /**
     * Special (Key ;): Shimotsuki Stance & Skillful Iaido Parry!
     * - >= 3 Fallen Frost (4s CD): activates 0.45s (9 ticks) Iaido Parry at start, then unleashes 3 or 6 AoE slashes.
     * - < 3 Fallen Frost (6s CD, requires 4/4 armor): purely defensive Iaido Parry stance (0.45s / 9 ticks window).
     */
    public static void activateShimotsuki(ServerPlayer player) {
        if (!isHoldingKatana(player)) return;
        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        CompoundTag data = player.getPersistentData();

        int stacks = getFrostStacks(player);
        if (stacks < 3) {
            if (!hasFullArmorSet(player)) {
                player.displayClientMessage(Component.translatable("message.miyabi.need_frost"), true);
                return;
            }
            if (now < data.getLong(TAG_DEFENSIVE_PARRY_CD)) {
                return;
            }
            data.putLong(TAG_DEFENSIVE_PARRY_CD, now + DEFENSIVE_PARRY_CD_TICKS); // 6s CD
            data.putLong(TAG_DEFLECT_UNTIL, now + 9L); // 0.45s active parry window
            data.putLong(TAG_STUN_IMMUNE_UNTIL, Math.max(data.getLong(TAG_STUN_IMMUNE_UNTIL), now + 9L));
            MiyabiEpicFightBridge.playSkill(player, MiyabiEpicFightBridge.SkillAnim.PARRY);

            Vec3 pos = player.position().add(0, 1.1, 0);
            level.sendParticles(SNOW_WHITE, pos.x, pos.y, pos.z, 12, 0.35, 0.35, 0.35, 0.03);
            level.playSound(null, player.blockPosition(), SoundEvents.ANVIL_LAND,
                    SoundSource.PLAYERS, 0.45F, 1.85F);
            syncHud(player);
            return;
        }

        if (now < data.getLong(TAG_SHIMOTSUKI_CD)) return;

        int tier = stacks >= 6 ? 2 : 1;
        int cost = tier == 2 ? 6 : 3;
        data.putInt(TAG_FROST_STACKS, stacks - cost);
        data.putLong(TAG_SHIMOTSUKI_CD, now + SHIMO_CD_TICKS);
        if (hasFullArmorSet(player)) {
            data.putLong(TAG_DEFLECT_UNTIL, now + 9L); // 0.45s Iaido Parry window at start of Shimotsuki
            data.putLong(TAG_STUN_IMMUNE_UNTIL, Math.max(data.getLong(TAG_STUN_IMMUNE_UNTIL), now + 9L));
        }

        data.putLong(TAG_SHIMO_AT, now + 7L); // 0.35s windup
        data.putInt(TAG_SHIMO_TICKS_LEFT, tier == 2 ? 6 : 3);
        data.putInt(TAG_SHIMO_TIER, tier);
        MiyabiEpicFightBridge.playSkill(player, MiyabiEpicFightBridge.SkillAnim.SHIMOTSUKI);

        // Sheathing glint & sound
        Vec3 pos = player.position().add(0, 1.1, 0);
        level.sendParticles(SNOW_WHITE, pos.x, pos.y, pos.z, 14, 0.35, 0.35, 0.35, 0.04);
        level.playSound(null, player.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP,
                SoundSource.PLAYERS, 0.9F, 1.65F);
        syncHud(player);
    }

    private static void tickShimotsukiSlash(ServerPlayer player, ServerLevel level, CompoundTag data) {
        int left = data.getInt(TAG_SHIMO_TICKS_LEFT);
        if (left <= 0) return;

        int tier = data.getInt(TAG_SHIMO_TIER);
        boolean finalSlash = (left == 1);
        double range = tier == 2 ? 8.0 : 6.2;

        Vec3 look = player.getLookAngle().normalize();
        Vec3 horiz = new Vec3(look.x, 0.0, look.z);
        horiz = horiz.lengthSqr() < 0.001 ? new Vec3(0, 0, 1) : horiz.normalize();
        Vec3 center = player.position().add(horiz.scale(range * 0.48)).add(0, 0.8, 0);

        // Sweeping frost slash arc
        double r = tier == 2 ? 4.2 : 3.2;
        for (int i = 0; i < 18; i++) {
            double ang = (2.0 * Math.PI * i) / 18.0;
            Vec3 sp = center.add(Math.cos(ang) * r, ((i % 3) - 1) * 0.35, Math.sin(ang) * r);
            level.sendParticles(finalSlash ? ICEFIRE_BLUE : FROST_CYAN, sp.x, sp.y, sp.z, 1, 0.05, 0.05, 0.05, 0.01);
        }
        level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP,
                SoundSource.PLAYERS, 0.85F, finalSlash ? 0.72F : 1.45F);

        float dmg = tier == 2 ? (finalSlash ? 4.0F : 1.9F) : 3.0F;
        AABB area = new AABB(center, center).inflate(r, 2.5, r);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area)) {
            if (target == player || !target.isAlive()) continue;
            target.invulnerableTime = 0;
            target.hurt(player.damageSources().indirectMagic(player, player), dmg);
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1));
            if (finalSlash && tier == 2) {
                applyStun(target, 24L); // 1.2s stun on max Shimotsuki finisher
                applyOrTriggerFrostburn(player, level, target, true);
            }
        }

        if (left > 1) {
            data.putInt(TAG_SHIMO_TICKS_LEFT, left - 1);
            data.putLong(TAG_SHIMO_AT, level.getGameTime() + 2L);
        } else {
            data.remove(TAG_SHIMO_TICKS_LEFT);
            data.remove(TAG_SHIMO_AT);
        }
    }

    /**
     * Q Burst (Shift+RMB or Key ', 22s CD): Lingering Snow
     * 0.45s telegraph -> 7-block frost vortex deals 10.5 magic dmg, 1.4s stun, grants +3 Fallen Frost
     * and Section 6 Aura (6s Speed I + +1.8 magic bonus on hits).
     */
    public static void activateLingeringSnow(ServerPlayer player) {
        if (!isHoldingKatana(player)) return;
        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        CompoundTag data = player.getPersistentData();
        if (now < data.getLong(TAG_BURST_CD)) return;

        data.putLong(TAG_BURST_CD, now + BURST_CD_TICKS);
        data.putLong(TAG_AURA_UNTIL, now + 120L); // 6s Section 6 Aura
        MiyabiEpicFightBridge.playSkill(player, MiyabiEpicFightBridge.SkillAnim.LINGERING_SNOW);
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 120, 0, false, false));

        Vec3 center = player.position();
        data.putLong(TAG_SNOW_AT, now + 9L); // 0.45s telegraph
        data.putDouble(TAG_SNOW_X, center.x);
        data.putDouble(TAG_SNOW_Y, center.y);
        data.putDouble(TAG_SNOW_Z, center.z);

        spawnFrostRing(level, center.add(0, 0.3, 0), 6.5, 42);
        level.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE,
                SoundSource.PLAYERS, 0.9F, 1.35F);
        syncHud(player);
    }

    private static void executeLingeringSnow(ServerPlayer player, ServerLevel level, Vec3 center) {
        spawnFrostRing(level, center.add(0, 0.5, 0), 7.0, 48);
        spawnFrostRing(level, center.add(0, 1.8, 0), 4.5, 32);
        level.sendParticles(ParticleTypes.SNOWFLAKE, center.x, center.y + 1.5, center.z, 60, 3.2, 1.2, 3.2, 0.08);
        level.playSound(null, center.x, center.y, center.z, SoundEvents.GENERIC_EXPLODE,
                SoundSource.PLAYERS, 0.9F, 1.15F);
        level.playSound(null, center.x, center.y, center.z, SoundEvents.GLASS_BREAK,
                SoundSource.PLAYERS, 1.0F, 0.85F);

        AABB area = new AABB(center, center).inflate(7.0, 4.0, 7.0);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area)) {
            if (target == player || !target.isAlive()) continue;
            if (target.position().distanceToSqr(center) > 49.0) continue;
            target.invulnerableTime = 0;
            target.hurt(player.damageSources().indirectMagic(player, player), 10.5F);
            applyStun(target, 28L); // 1.4s stun
            applyOrTriggerFrostburn(player, level, target, true);
        }

        addFrostStacks(player, 3);
        syncHud(player);
    }

    public static void onPlayerTick(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        CompoundTag data = player.getPersistentData();

        long shimoAt = data.getLong(TAG_SHIMO_AT);
        if (shimoAt > 0 && now >= shimoAt) {
            tickShimotsukiSlash(player, level, data);
        }

        long snowAt = data.getLong(TAG_SNOW_AT);
        if (snowAt > 0 && now >= snowAt) {
            data.remove(TAG_SNOW_AT);
            executeLingeringSnow(player, level,
                    new Vec3(data.getDouble(TAG_SNOW_X), data.getDouble(TAG_SNOW_Y), data.getDouble(TAG_SNOW_Z)));
        }

        // Full armor passive speed (+10%) & powder snow freeze immunity
        if (now % 10 == 0 && hasFullArmorSet(player)) {
            player.setTicksFrozen(0);
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 30, 0, false, false, false));
        }

        if (data.getLong(TAG_AURA_UNTIL) > now && now % 3 == 0) {
            Vec3 pos = player.position();
            level.sendParticles(FROST_CYAN, pos.x, pos.y + 1.0, pos.z, 3, 0.35, 0.25, 0.35, 0.01);
        }

        if (now % 4 == 0) {
            syncHud(player);
        }
    }

    public static void syncHud(ServerPlayer player) {
        long now = player.serverLevel().getGameTime();
        CompoundTag data = player.getPersistentData();

        boolean fullSet = hasFullArmorSet(player);
        int frost = getFrostStacks(player);
        boolean deflect = isDeflectActive(player);
        float auraSec = Math.max(0.0F, (data.getLong(TAG_AURA_UNTIL) - now) / 20.0F);
        int skillCd = (int) Math.max(0L, (data.getLong(TAG_SKILL_CD) - now + 19L) / 20L);
        int shimoCd = (int) Math.max(0L, (data.getLong(TAG_SHIMOTSUKI_CD) - now + 19L) / 20L);
        int parryCd = (int) Math.max(0L, (data.getLong(TAG_DEFENSIVE_PARRY_CD) - now + 19L) / 20L);
        int displayShimoCd = frost < 3 ? parryCd : shimoCd;
        int burstCd = (int) Math.max(0L, (data.getLong(TAG_BURST_CD) - now + 19L) / 20L);
        boolean holding = isHoldingKatana(player);
        float stunSec = getOwnStunSec(player);

        ModMessages.sendToPlayer(new HudSyncPacket(
                fullSet, frost, deflect, auraSec, skillCd, displayShimoCd, burstCd, holding, stunSec
        ), player);
    }

    // --- Cross-Mod Stun Helpers ---
    public static boolean isStunned(LivingEntity entity) {
        long now = entity.level().getGameTime();
        CompoundTag data = entity.getPersistentData();
        long until = Math.max(data.getLong(TAG_STUN_UNTIL), data.getLong("arlecchino_stun_until"));
        until = Math.max(until, data.getLong("raiden_stun_until"));
        until = Math.max(until, data.getLong("remielle_stun_until"));
        until = Math.max(until, data.getLong("ronova_stun_until"));
        boolean doomImmune = data.getBoolean("doomslayer_aiming") || data.getBoolean("doomslayer_status_immune");
        if (!doomImmune) {
            until = Math.max(until, data.getLong("doomslayer_stun_until"));
        }
        return now < until;
    }

    public static float getOwnStunSec(LivingEntity entity) {
        long now = entity.level().getGameTime();
        return Math.max(0.0F, (entity.getPersistentData().getLong(TAG_STUN_UNTIL) - now) / 20.0F);
    }

    public static boolean hasFullDoomArmorSet(LivingEntity entity) {
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ResourceLocation id = ForgeRegistries.ITEMS.getKey(entity.getItemBySlot(slot).getItem());
            if (id == null || !"doomslayer".equals(id.getNamespace())) return false;
        }
        return true;
    }

    public static void applyStun(LivingEntity target, long durationTicks) {
        if (target == null || target.level().isClientSide || !target.isAlive() || durationTicks <= 0) return;
        if (isDeflectActive(target)) return; // Iaido Parry blocks any stun!
        long now = target.level().getGameTime();
        CompoundTag data = target.getPersistentData();
        if (data.getBoolean("doomslayer_aiming") || data.getBoolean("doomslayer_status_immune")) return;

        boolean hasDoom = hasFullDoomArmorSet(target);
        long finalTicks = hasDoom ? Math.max(10L, Math.round(durationTicks * 0.5D)) : durationTicks;
        long maxChainTicks = hasDoom ? 40L : 80L;

        long activeMax = Math.max(data.getLong(TAG_STUN_UNTIL),
                Math.max(data.getLong("arlecchino_stun_until"),
                        Math.max(data.getLong("raiden_stun_until"),
                                Math.max(data.getLong("remielle_stun_until"),
                                        Math.max(data.getLong("ronova_stun_until"), data.getLong("doomslayer_stun_until"))))));
        boolean currentlyStunned = now < activeMax;
        if (!currentlyStunned && now < data.getLong(TAG_STUN_IMMUNE_UNTIL)) return;

        long chainStart = (currentlyStunned && data.contains(TAG_STUN_CHAIN_START))
                ? data.getLong(TAG_STUN_CHAIN_START) : now;
        if (!currentlyStunned) data.putLong(TAG_STUN_CHAIN_START, now);

        long cappedUntil = Math.min(now + finalTicks, chainStart + maxChainTicks);
        long finalUntil = Math.max(activeMax, cappedUntil);
        if (finalUntil <= now) return;

        data.putLong(TAG_STUN_UNTIL, finalUntil);
        data.putLong(TAG_STUN_IMMUNE_UNTIL, Math.max(data.getLong(TAG_STUN_IMMUNE_UNTIL), finalUntil + 50L));
        int dur = (int) Math.max(1L, finalUntil - now);
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, dur, 9, false, false, false));
        target.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, dur, 9, false, false, false));
    }

    public static void tickStunVisuals(LivingEntity entity) {
        if (entity.level() instanceof ServerLevel sl && entity.tickCount % 4 == 0) {
            sl.sendParticles(ICEFIRE_BLUE, entity.getX(), entity.getY() + entity.getBbHeight() + 0.15,
                    entity.getZ(), 2, 0.2, 0.05, 0.2, 0.0);
        }
    }

    public static void spawnFrostRing(ServerLevel level, Vec3 center, double radius, int points) {
        for (int i = 0; i < points; i++) {
            double ang = (2.0 * Math.PI * i) / points;
            double px = center.x + Math.cos(ang) * radius;
            double pz = center.z + Math.sin(ang) * radius;
            level.sendParticles(FROST_CYAN, px, center.y, pz, 1, 0.0, 0.0, 0.0, 0.0);
            if (i % 3 == 0) {
                level.sendParticles(ICEFIRE_BLUE, px, center.y + 0.08, pz, 1, 0.0, 0.0, 0.0, 0.0);
            }
        }
    }
}
