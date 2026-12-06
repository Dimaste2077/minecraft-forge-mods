package com.ronova.mod.ability;

import com.ronova.mod.entity.CrimsonEyeProjectileEntity;
import com.ronova.mod.entity.CrimsonRiftEntity;
import com.ronova.mod.item.ModItems;
import com.ronova.mod.network.HudSyncPacket;
import com.ronova.mod.network.ModMessages;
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
import net.minecraft.world.level.Level;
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

/**
 * Ronova's unarmed Shade of Death combat & abilities — all abilities require the full 4/4 Ronova armor set.
 */
public class RonovaAbilities {
    private static final String TAG_SHADOW_UNTIL = "ronova_shadow_until";
    private static final String TAG_WINGS_UNTIL = "ronova_wings_until";
    private static final String TAG_SKILL_CD_UNTIL = "ronova_skill_cd_until";
    private static final String TAG_BURST_CD_UNTIL = "ronova_burst_cd_until";
    private static final String TAG_RIFT_CD_UNTIL = "ronova_rift_cd_until";
    private static final String TAG_DENIAL_CD_UNTIL = "ronova_denial_cd_until";
    private static final String TAG_LIFESTEAL_CD_UNTIL = "ronova_lifesteal_cd_until";
    private static final String TAG_RIFT_EVADE_UNTIL = "ronova_rift_evade_until";

    // Delayed Q Burst (0.5s telegraph for fair PvP counterplay)
    private static final String TAG_EDICT_AT = "ronova_edict_at";
    private static final String TAG_EDICT_X = "ronova_edict_x";
    private static final String TAG_EDICT_Y = "ronova_edict_y";
    private static final String TAG_EDICT_Z = "ronova_edict_z";

    // Target debuffs & seals
    private static final String TAG_WITHER_MARKS = "ronova_wither_marks";
    private static final String TAG_WITHER_EXPIRY = "ronova_wither_until";
    private static final String TAG_EXECUTION_CD_UNTIL = "ronova_exec_cd_until";
    public static final String TAG_EROSION_UNTIL = "ronova_erosion_until";
    private static final String TAG_ATK_SCALE = "ronova_atk_scale";
    private static final String TAG_ATK_TICK = "ronova_atk_tick";

    // Cross-mod stun compatibility tags
    public static final String TAG_STUN_UNTIL = "ronova_stun_until";
    public static final String TAG_STUN_CHAIN_START = "kursach_stun_chain_start";
    public static final String TAG_STUN_IMMUNE_UNTIL = "kursach_stun_immune_until";

    private static final int SKILL_CD_TICKS = 10 * 20;   // 10s
    private static final int BURST_CD_TICKS = 22 * 20;   // 22s
    private static final int RIFT_CD_TICKS = 8 * 20;     // 8s
    private static final int DENIAL_CD_TICKS = 35 * 20;  // 35s

    private static final DustParticleOptions CRIMSON_DUST =
            new DustParticleOptions(new Vector3f(0.88F, 0.06F, 0.16F), 1.45F);
    private static final DustParticleOptions GOLD_EYE_DUST =
            new DustParticleOptions(new Vector3f(1.0F, 0.78F, 0.25F), 1.35F);
    private static final DustParticleOptions VOID_BLACK_DUST =
            new DustParticleOptions(new Vector3f(0.10F, 0.04F, 0.08F), 1.55F);

    public static boolean hasFullArmorSet(LivingEntity entity) {
        return entity.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.RONOVA_HELMET.get())
                && entity.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.RONOVA_CHESTPLATE.get())
                && entity.getItemBySlot(EquipmentSlot.LEGS).is(ModItems.RONOVA_LEGGINGS.get())
                && entity.getItemBySlot(EquipmentSlot.FEET).is(ModItems.RONOVA_BOOTS.get());
    }

    public static int countRonovaArmorPieces(LivingEntity entity) {
        int count = 0;
        if (entity.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.RONOVA_HELMET.get())) count++;
        if (entity.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.RONOVA_CHESTPLATE.get())) count++;
        if (entity.getItemBySlot(EquipmentSlot.LEGS).is(ModItems.RONOVA_LEGGINGS.get())) count++;
        if (entity.getItemBySlot(EquipmentSlot.FEET).is(ModItems.RONOVA_BOOTS.get())) count++;
        return count;
    }

    public static boolean isRiftEvading(LivingEntity entity) {
        return entity.level().getGameTime() < entity.getPersistentData().getLong(TAG_RIFT_EVADE_UNTIL);
    }

    public static boolean isEroded(LivingEntity entity) {
        return entity.level().getGameTime() < entity.getPersistentData().getLong(TAG_EROSION_UNTIL);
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
     * Unique Passive (4/4 Armor): "Law of Inevitability" — Eye of Denial
     * When HP drops below 35% (and wearer survives), grants +6 Absorption (6s), Speed II (3s),
     * clears Slowness/Wither, and pushes enemies away without acting as a totem revive clone.
     */
    public static void tryTriggerEyeOfDenial(ServerPlayer player) {
        if (!hasFullArmorSet(player) || !player.isAlive()) {
            return;
        }
        if (player.getHealth() > player.getMaxHealth() * 0.35F) {
            return;
        }
        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        CompoundTag data = player.getPersistentData();
        if (now < data.getLong(TAG_DENIAL_CD_UNTIL)) {
            return;
        }

        data.putLong(TAG_DENIAL_CD_UNTIL, now + DENIAL_CD_TICKS);
        player.removeEffect(MobEffects.WITHER);
        player.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
        player.setAbsorptionAmount(Math.max(player.getAbsorptionAmount(), 6.0F));
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 60, 1, false, false));

        Vec3 pos = player.position();
        CrimsonRiftEntity rift = new CrimsonRiftEntity(level, pos.x, pos.y + 3.2, pos.z,
                3.2F, true, player.getYRot(), 24);
        level.addFreshEntity(rift);

        spawnCrimsonRing(level, pos.add(0, 0.6, 0), 3.4, 28);
        level.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE,
                SoundSource.PLAYERS, 0.9F, 0.72F);

        AABB area = player.getBoundingBox().inflate(3.5);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area)) {
            if (target == player || !target.isAlive()) continue;
            Vec3 push = target.position().subtract(pos);
            Vec3 horiz = new Vec3(push.x, 0.0, push.z);
            horiz = horiz.lengthSqr() < 0.001 ? new Vec3(1.0, 0.0, 0.0) : horiz.normalize();
            target.setDeltaMovement(horiz.scale(1.15).add(0.0, 0.32, 0.0));
            target.hurtMarked = true;
            target.getPersistentData().putLong(TAG_EROSION_UNTIL, now + 80L);
        }

        player.displayClientMessage(Component.translatable("message.ronova.eye_denial"), true);
        syncHud(player);
    }

    /**
     * Unique Passive (4/4 Armor): Threshold Harvest — Execution (<40% HP) & Soul Drain on Kill
     */
    public static void tryThresholdExecution(ServerPlayer player, LivingEntity target) {
        if (!hasFullArmorSet(player) || target == null || !target.isAlive() || target == player) {
            return;
        }
        if (target.getHealth() > target.getMaxHealth() * 0.40F) {
            return;
        }
        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        CompoundTag td = target.getPersistentData();
        if (now < td.getLong(TAG_EXECUTION_CD_UNTIL)) {
            return;
        }
        td.putLong(TAG_EXECUTION_CD_UNTIL, now + 80L); // 4s per-target CD

        Vec3 p = target.position().add(0, target.getBbHeight() * 0.5, 0);
        level.sendParticles(GOLD_EYE_DUST, p.x, p.y, p.z, 14, 0.3, 0.3, 0.3, 0.03);
        level.sendParticles(CRIMSON_DUST, p.x, p.y, p.z, 10, 0.25, 0.25, 0.25, 0.02);
        level.playSound(null, target.blockPosition(), SoundEvents.PLAYER_ATTACK_CRIT,
                SoundSource.PLAYERS, 0.85F, 0.72F);

        target.invulnerableTime = 0;
        target.hurt(player.damageSources().indirectMagic(player, player), 3.5F);
    }

    public static void onKillWithFullSet(ServerPlayer player, LivingEntity victim) {
        if (!hasFullArmorSet(player) || victim == player) {
            return;
        }
        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        CompoundTag data = player.getPersistentData();

        player.heal(6.0F);
        // Reduce active ability cooldowns by 4s (80 ticks)
        reduceCooldown(data, TAG_SKILL_CD_UNTIL, now, 80L);
        reduceCooldown(data, TAG_BURST_CD_UNTIL, now, 80L);
        reduceCooldown(data, TAG_RIFT_CD_UNTIL, now, 80L);

        Vec3 vp = victim.position().add(0, 0.8, 0);
        level.sendParticles(CRIMSON_DUST, vp.x, vp.y, vp.z, 16, 0.35, 0.4, 0.35, 0.04);
        level.sendParticles(GOLD_EYE_DUST, player.getX(), player.getY() + 1.1, player.getZ(),
                10, 0.3, 0.4, 0.3, 0.02);
        level.playSound(null, player.blockPosition(), SoundEvents.SOUL_ESCAPE,
                SoundSource.PLAYERS, 1.0F, 0.85F);
        syncHud(player);
    }

    private static void reduceCooldown(CompoundTag data, String key, long now, long ticks) {
        long until = data.getLong(key);
        if (until > now) {
            data.putLong(key, Math.max(now, until - ticks));
        }
    }

    /**
     * Ability 1 (Key [, 10s CD): Gaze of the Crimson Rift — requires 4/4 armor, NO weapon needed.
     * Opens a vertical Crimson Eye Rift in front of Ronova and fires a 16-block piercing gaze beam.
     */
    public static void activateCrimsonRiftGaze(ServerPlayer player) {
        if (!hasFullArmorSet(player)) {
            player.displayClientMessage(Component.translatable("message.ronova.need_armor"), true);
            return;
        }
        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        CompoundTag data = player.getPersistentData();
        if (now < data.getLong(TAG_SKILL_CD_UNTIL)) {
            return;
        }

        data.putLong(TAG_SKILL_CD_UNTIL, now + SKILL_CD_TICKS);
        data.putLong(TAG_SHADOW_UNTIL, now + 140L); // 7s Shadow Stance

        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();

        // Spawn vertical Crimson Eye Rift right in front of the caster
        Vec3 riftPos = eye.add(look.scale(1.65));
        CrimsonRiftEntity rift = new CrimsonRiftEntity(level, riftPos.x, riftPos.y, riftPos.z,
                2.3F, false, player.getYRot(), 24);
        level.addFreshEntity(rift);

        Vec3 end = eye.add(look.scale(16.0));
        HitResult blockHit = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (blockHit.getType() != HitResult.Type.MISS) {
            end = blockHit.getLocation();
        }

        double maxDist = eye.distanceTo(end);
        Set<UUID> hitIds = new HashSet<>();
        List<LivingEntity> victims = new ArrayList<>();

        for (double d = 1.4; d <= maxDist; d += 0.75) {
            Vec3 p = eye.add(look.scale(d));
            level.sendParticles(CRIMSON_DUST, p.x, p.y, p.z, 2, 0.09, 0.09, 0.09, 0.0);
            if (((int) (d * 2)) % 2 == 0) {
                level.sendParticles(GOLD_EYE_DUST, p.x, p.y, p.z, 1, 0.03, 0.03, 0.03, 0.0);
            }
            AABB box = new AABB(p, p).inflate(1.35);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box)) {
                if (e != player && e.isAlive() && hitIds.add(e.getUUID())) {
                    victims.add(e);
                }
            }
        }

        spawnCrimsonRing(level, end, 2.5, 22);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(end, end).inflate(3.2))) {
            if (e != player && e.isAlive() && hitIds.add(e.getUUID())) {
                victims.add(e);
            }
        }

        for (LivingEntity target : victims) {
            target.hurt(player.damageSources().indirectMagic(player, player), 7.0F);
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1));
            target.getPersistentData().putLong(TAG_EROSION_UNTIL, now + 80L); // 4s -40% healing
            applyWitherSeal(player, level, target, 2);
            tryThresholdExecution(player, target);
        }

        level.playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_STARE,
                SoundSource.PLAYERS, 0.8F, 0.65F);
        level.playSound(null, player.blockPosition(), SoundEvents.BEACON_DEACTIVATE,
                SoundSource.PLAYERS, 0.9F, 1.35F);
        syncHud(player);
    }

    /**
     * Ability 3 (Key ], 22s CD): Crimson Sky Rift — Edict of the Ruler of Death (requires 4/4 armor).
     * Tears open a giant Crimson Sky Rift overhead with 3 watching Ronova Eyes, then executes after 0.5s telegraph.
     */
    public static void activateDeathEdict(ServerPlayer player) {
        if (!hasFullArmorSet(player)) {
            player.displayClientMessage(Component.translatable("message.ronova.need_armor"), true);
            return;
        }
        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        CompoundTag data = player.getPersistentData();
        if (now < data.getLong(TAG_BURST_CD_UNTIL)) {
            return;
        }

        data.putLong(TAG_BURST_CD_UNTIL, now + BURST_CD_TICKS);
        data.putLong(TAG_WINGS_UNTIL, now + 120L); // 6s Crimson Eye Wings
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 120, 0, false, false));

        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        Vec3 end = eye.add(look.scale(10.0));
        HitResult hit = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        Vec3 center = hit.getType() != HitResult.Type.MISS ? hit.getLocation() : player.position().add(look.x * 5.0, 0.0, look.z * 5.0);

        // Giant Natlan-style Crimson Sky Rift overhead
        CrimsonRiftEntity skyRift = new CrimsonRiftEntity(level, center.x, center.y + 5.6, center.z,
                6.2F, true, player.getYRot(), 48);
        level.addFreshEntity(skyRift);

        data.putLong(TAG_EDICT_AT, now + 10L); // 0.5s fair PvP warning telegraph
        data.putDouble(TAG_EDICT_X, center.x);
        data.putDouble(TAG_EDICT_Y, center.y);
        data.putDouble(TAG_EDICT_Z, center.z);

        spawnCrimsonRing(level, center.add(0, 0.25, 0), 5.6, 38);
        level.playSound(null, player.blockPosition(), SoundEvents.WITHER_AMBIENT,
                SoundSource.PLAYERS, 0.9F, 0.62F);
        syncHud(player);
    }

    private static void executeDeathEdict(ServerPlayer player, ServerLevel level, Vec3 center) {
        long now = level.getGameTime();
        for (int i = 0; i < 5; i++) {
            double ang = (2.0 * Math.PI * i) / 5.0;
            double r = i == 0 ? 0.0 : 2.6;
            Vec3 pillar = center.add(Math.cos(ang) * r, 0.0, Math.sin(ang) * r);
            for (double y = 0.2; y <= 5.5; y += 0.45) {
                level.sendParticles(CRIMSON_DUST, pillar.x, pillar.y + y, pillar.z, 2, 0.12, 0.04, 0.12, 0.0);
                if (((int) (y * 2)) % 2 == 0) {
                    level.sendParticles(GOLD_EYE_DUST, pillar.x, pillar.y + y, pillar.z, 1, 0.06, 0.04, 0.06, 0.0);
                }
            }
        }
        spawnCrimsonRing(level, center.add(0, 0.4, 0), 5.8, 44);
        level.sendParticles(VOID_BLACK_DUST, center.x, center.y + 1.2, center.z, 35, 2.2, 0.8, 2.2, 0.02);

        level.playSound(null, center.x, center.y, center.z, SoundEvents.GENERIC_EXPLODE,
                SoundSource.PLAYERS, 0.9F, 0.72F);
        level.playSound(null, center.x, center.y, center.z, SoundEvents.TRIDENT_THUNDER,
                SoundSource.PLAYERS, 0.75F, 0.65F);

        AABB area = new AABB(center, center).inflate(6.0, 4.0, 6.0);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area)) {
            if (target == player || !target.isAlive()) continue;
            if (target.position().distanceToSqr(center) > 36.0) continue;

            CompoundTag td = target.getPersistentData();
            int seals = td.getLong(TAG_WITHER_EXPIRY) > now ? Math.min(3, td.getInt(TAG_WITHER_MARKS)) : 0;
            float dmg = 9.5F + seals * 1.5F;
            td.putInt(TAG_WITHER_MARKS, 0);

            target.hurt(player.damageSources().indirectMagic(player, player), dmg);
            target.getPersistentData().putLong(TAG_EROSION_UNTIL, now + 80L);
            applyStun(target, 30L); // 1.5s stun
            tryThresholdExecution(player, target);
        }
    }

    /**
     * Ability 2 (Key P, 8s CD): Eyes' Verdict / Threshold Step — requires 4/4 armor, NO weapon needed.
     * Normal P: launches twin Crimson Eyes from left and right hands (3.5 dmg each, +1 seal, 4s Glowing).
     * Shift + P: 7-block spatial rift dash with 0.3s phase evasion and origin feather-eye burst.
     */
    public static void activateWatchersRift(ServerPlayer player) {
        if (!hasFullArmorSet(player)) {
            player.displayClientMessage(Component.translatable("message.ronova.need_armor"), true);
            return;
        }
        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        CompoundTag data = player.getPersistentData();
        if (now < data.getLong(TAG_RIFT_CD_UNTIL)) {
            return;
        }

        data.putLong(TAG_RIFT_CD_UNTIL, now + RIFT_CD_TICKS);

        if (player.isShiftKeyDown()) {
            Vec3 look = player.getLookAngle();
            Vec3 horiz = new Vec3(look.x, 0.0, look.z);
            horiz = horiz.lengthSqr() < 0.001 ? new Vec3(0, 0, 1) : horiz.normalize();
            Vec3 start = player.position();
            Vec3 dest = start.add(horiz.scale(7.0));

            HitResult clip = level.clip(new ClipContext(player.getEyePosition(),
                    player.getEyePosition().add(horiz.scale(7.0)),
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
            if (clip.getType() != HitResult.Type.MISS) {
                dest = clip.getLocation().subtract(horiz.scale(0.6));
            }
            if (level.noCollision(player, player.getBoundingBox().move(dest.subtract(start)))) {
                player.teleportTo(dest.x, dest.y + 0.05, dest.z);
            } else {
                player.setDeltaMovement(horiz.scale(1.45).add(0.0, 0.22, 0.0));
                player.hurtMarked = true;
            }
            player.fallDistance = 0.0F;
            data.putLong(TAG_RIFT_EVADE_UNTIL, now + 6L); // 0.3s rift phase evasion

            // Origin crimson-black burst
            spawnCrimsonRing(level, start.add(0, 0.6, 0), 2.5, 22);
            level.sendParticles(VOID_BLACK_DUST, start.x, start.y + 1.0, start.z, 20, 0.4, 0.6, 0.4, 0.03);
            level.sendParticles(CRIMSON_DUST, dest.x, dest.y + 1.0, dest.z, 20, 0.35, 0.6, 0.35, 0.02);
            level.playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_TELEPORT,
                    SoundSource.PLAYERS, 0.9F, 1.15F);

            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(start, start).inflate(3.0))) {
                if (e != player && e.isAlive()) {
                    e.hurt(player.damageSources().indirectMagic(player, player), 3.0F);
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 0));
                }
            }
        } else {
            Vec3 look = player.getLookAngle().normalize();
            Vec3 right = look.cross(new Vec3(0, 1, 0));
            right = right.lengthSqr() < 0.001 ? new Vec3(1, 0, 0) : right.normalize();
            for (int side : new int[]{-1, 1}) {
                CrimsonEyeProjectileEntity eye = new CrimsonEyeProjectileEntity(level, player, 3.5F, false);
                Vec3 spawn = new Vec3(player.getX(), player.getEyeY() - 0.12, player.getZ())
                        .add(look.scale(0.6)).add(right.scale(side * 0.45));
                Vec3 dir = look.add(right.scale(-side * 0.04)).normalize();
                eye.setPos(spawn.x, spawn.y, spawn.z);
                eye.shoot(dir.x, dir.y, dir.z, 1.65F, 0.35F);
                level.addFreshEntity(eye);
            }
            level.playSound(null, player.blockPosition(), SoundEvents.BLAZE_SHOOT,
                    SoundSource.PLAYERS, 0.8F, 1.32F);
        }
        syncHud(player);
    }

    /**
     * Unarmed melee bonus when wearing 4/4 Ronova Armor and hitting with empty hand.
     */
    public static float getUnarmedBonusDamage(ServerPlayer player, LivingEntity target) {
        if (!hasFullArmorSet(player) || !player.getMainHandItem().isEmpty() || target == null || !target.isAlive()) {
            return 0.0F;
        }
        float scale = getCapturedAttackScale(player);
        if (scale < 0.75F) {
            return 0.0F;
        }

        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        CompoundTag pdata = player.getPersistentData();

        Vec3 hitPos = target.position().add(0, target.getBbHeight() * 0.55, 0);
        level.sendParticles(CRIMSON_DUST, hitPos.x, hitPos.y, hitPos.z, 8, 0.25, 0.25, 0.25, 0.02);
        level.sendParticles(GOLD_EYE_DUST, hitPos.x, hitPos.y, hitPos.z, 3, 0.15, 0.15, 0.15, 0.01);

        applyWitherSeal(player, level, target, 1);
        tryThresholdExecution(player, target);

        if (pdata.getLong(TAG_WINGS_UNTIL) > now && now >= pdata.getLong(TAG_LIFESTEAL_CD_UNTIL)) {
            pdata.putLong(TAG_LIFESTEAL_CD_UNTIL, now + 10L);
            player.heal(1.5F);
        }

        // Total ~9.5 damage with empty fist (vanilla fist 1.0 + 8.5)
        return 8.5F;
    }

    public static void applyWitherSeal(ServerPlayer player, ServerLevel level, LivingEntity target, int amount) {
        CompoundTag td = target.getPersistentData();
        long now = level.getGameTime();
        int seals = td.getLong(TAG_WITHER_EXPIRY) > now ? td.getInt(TAG_WITHER_MARKS) : 0;
        seals += amount;
        td.putLong(TAG_WITHER_EXPIRY, now + 160L); // 8s duration

        boolean shadowActive = player.getPersistentData().getLong(TAG_SHADOW_UNTIL) > now;
        if (seals >= 3 && shadowActive) {
            td.putInt(TAG_WITHER_MARKS, 0);
            triggerWitherDetonation(player, level, target);
        } else {
            td.putInt(TAG_WITHER_MARKS, Math.min(3, seals));
            level.sendParticles(CRIMSON_DUST, target.getX(), target.getY() + target.getBbHeight() * 0.65, target.getZ(),
                    5, 0.22, 0.22, 0.22, 0.01);
        }
    }

    private static void triggerWitherDetonation(ServerPlayer player, ServerLevel level, LivingEntity target) {
        Vec3 pos = target.position().add(0, target.getBbHeight() * 0.5, 0);
        spawnCrimsonRing(level, pos, 2.0, 20);
        level.sendParticles(GOLD_EYE_DUST, pos.x, pos.y, pos.z, 12, 0.3, 0.3, 0.3, 0.03);
        level.playSound(null, target.blockPosition(), SoundEvents.GLASS_BREAK,
                SoundSource.PLAYERS, 0.85F, 0.68F);

        target.invulnerableTime = 0;
        target.hurt(player.damageSources().indirectMagic(player, player), 4.5F);
        applyStun(target, 16L); // 0.8s micro-stun

        long now = level.getGameTime();
        CompoundTag pdata = player.getPersistentData();
        if (now >= pdata.getLong(TAG_LIFESTEAL_CD_UNTIL)) {
            pdata.putLong(TAG_LIFESTEAL_CD_UNTIL, now + 14L);
            player.heal(2.0F);
        }
    }

    public static void onPlayerTick(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        CompoundTag data = player.getPersistentData();

        long edictAt = data.getLong(TAG_EDICT_AT);
        if (edictAt > 0 && now >= edictAt) {
            data.remove(TAG_EDICT_AT);
            Vec3 center = new Vec3(data.getDouble(TAG_EDICT_X), data.getDouble(TAG_EDICT_Y), data.getDouble(TAG_EDICT_Z));
            executeDeathEdict(player, level, center);
        }

        if (now % 10 == 0 && hasFullArmorSet(player) && player.hasEffect(MobEffects.WITHER)) {
            player.removeEffect(MobEffects.WITHER);
        }

        if (player.getHealth() <= player.getMaxHealth() * 0.35F) {
            tryTriggerEyeOfDenial(player);
        }

        if (data.getLong(TAG_WINGS_UNTIL) > now && now % 3 == 0) {
            Vec3 pos = player.position();
            level.sendParticles(CRIMSON_DUST, pos.x, pos.y + 1.1, pos.z, 3, 0.35, 0.25, 0.35, 0.01);
        }

        if (now % 4 == 0) {
            syncHud(player);
        }
    }

    public static void syncHud(ServerPlayer player) {
        long now = player.serverLevel().getGameTime();
        CompoundTag data = player.getPersistentData();

        boolean fullSet = hasFullArmorSet(player);
        int denialCd = (int) Math.max(0L, (data.getLong(TAG_DENIAL_CD_UNTIL) - now + 19L) / 20L);
        float shadowSec = Math.max(0.0F, (data.getLong(TAG_SHADOW_UNTIL) - now) / 20.0F);
        float wingsSec = Math.max(0.0F, (data.getLong(TAG_WINGS_UNTIL) - now) / 20.0F);
        int skillCd = (int) Math.max(0L, (data.getLong(TAG_SKILL_CD_UNTIL) - now + 19L) / 20L);
        int burstCd = (int) Math.max(0L, (data.getLong(TAG_BURST_CD_UNTIL) - now + 19L) / 20L);
        int riftCd = (int) Math.max(0L, (data.getLong(TAG_RIFT_CD_UNTIL) - now + 19L) / 20L);
        float stunSec = getOwnStunSec(player);

        ModMessages.sendToPlayer(new HudSyncPacket(
                fullSet, denialCd, shadowSec, wingsSec, skillCd, burstCd, riftCd, stunSec
        ), player);
    }

    // --- Cross-Mod Stun Helpers ---
    public static boolean isStunned(LivingEntity entity) {
        long now = entity.level().getGameTime();
        CompoundTag data = entity.getPersistentData();
        long until = Math.max(data.getLong(TAG_STUN_UNTIL), data.getLong("arlecchino_stun_until"));
        until = Math.max(until, data.getLong("raiden_stun_until"));
        until = Math.max(until, data.getLong("remielle_stun_until"));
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
        if (target == null || target.level().isClientSide || !target.isAlive() || durationTicks <= 0) {
            return;
        }
        long now = target.level().getGameTime();
        CompoundTag data = target.getPersistentData();
        if (data.getBoolean("doomslayer_aiming") || data.getBoolean("doomslayer_status_immune")) {
            return;
        }

        boolean hasDoom = hasFullDoomArmorSet(target);
        long finalTicks = hasDoom ? Math.max(10L, Math.round(durationTicks * 0.5D)) : durationTicks;
        long maxChainTicks = hasDoom ? 40L : 80L;

        long activeMax = Math.max(data.getLong(TAG_STUN_UNTIL),
                Math.max(data.getLong("arlecchino_stun_until"),
                        Math.max(data.getLong("raiden_stun_until"),
                                Math.max(data.getLong("remielle_stun_until"), data.getLong("doomslayer_stun_until")))));
        boolean currentlyStunned = now < activeMax;
        if (!currentlyStunned && now < data.getLong(TAG_STUN_IMMUNE_UNTIL)) {
            return;
        }

        long chainStart = (currentlyStunned && data.contains(TAG_STUN_CHAIN_START))
                ? data.getLong(TAG_STUN_CHAIN_START) : now;
        if (!currentlyStunned) {
            data.putLong(TAG_STUN_CHAIN_START, now);
        }

        long cappedUntil = Math.min(now + finalTicks, chainStart + maxChainTicks);
        long finalUntil = Math.max(activeMax, cappedUntil);
        if (finalUntil <= now) {
            return;
        }

        data.putLong(TAG_STUN_UNTIL, finalUntil);
        data.putLong(TAG_STUN_IMMUNE_UNTIL, Math.max(data.getLong(TAG_STUN_IMMUNE_UNTIL), finalUntil + 50L));
        int dur = (int) Math.max(1L, finalUntil - now);
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, dur, 9, false, false, false));
        target.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, dur, 9, false, false, false));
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
                || data.contains("remielle_stun_until")
                || data.contains("doomslayer_stun_until");
        data.remove(TAG_STUN_UNTIL);
        data.remove("arlecchino_stun_until");
        data.remove("raiden_stun_until");
        data.remove("remielle_stun_until");
        data.remove("doomslayer_stun_until");
        data.remove(TAG_STUN_CHAIN_START);
        data.remove(TAG_EROSION_UNTIL);
        if (wasStunned) {
            data.putLong(TAG_STUN_IMMUNE_UNTIL, Math.max(data.getLong(TAG_STUN_IMMUNE_UNTIL), now + 50L));
        }
    }

    public static void tickStunVisuals(LivingEntity entity) {
        if (entity.level() instanceof ServerLevel sl && entity.tickCount % 4 == 0) {
            sl.sendParticles(VOID_BLACK_DUST, entity.getX(), entity.getY() + entity.getBbHeight() + 0.15,
                    entity.getZ(), 2, 0.2, 0.05, 0.2, 0.0);
        }
    }

    public static void spawnCrimsonRing(ServerLevel level, Vec3 center, double radius, int points) {
        for (int i = 0; i < points; i++) {
            double ang = (2.0 * Math.PI * i) / points;
            double px = center.x + Math.cos(ang) * radius;
            double pz = center.z + Math.sin(ang) * radius;
            level.sendParticles(CRIMSON_DUST, px, center.y, pz, 1, 0.0, 0.0, 0.0, 0.0);
            if (i % 3 == 0) {
                level.sendParticles(GOLD_EYE_DUST, px, center.y + 0.08, pz, 1, 0.0, 0.0, 0.0, 0.0);
            }
        }
    }
}
