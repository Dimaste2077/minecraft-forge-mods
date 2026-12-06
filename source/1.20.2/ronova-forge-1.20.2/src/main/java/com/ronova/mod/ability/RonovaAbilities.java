package com.ronova.mod.ability;

import com.ronova.mod.entity.CrimsonEyeProjectileEntity;
import com.ronova.mod.entity.CrimsonRiftEntity;
import com.ronova.mod.item.ModItems;
import com.ronova.mod.network.HudSyncPacket;
import com.ronova.mod.network.ModMessages;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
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

/**
 * Ronova's melee-eye hybrid combat — requires full 4/4 Ronova armor set, no weapon needed.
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
    private static final String TAG_CLAW_COMBO = "ronova_claw_combo";
    private static final String TAG_CLAW_COMBO_EXP = "ronova_claw_combo_exp";

    // Delayed Q Burst (0.45s telegraph for fair PvP counterplay)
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

    private static final int SKILL_CD_TICKS = 9 * 20;    // 9s
    private static final int BURST_CD_TICKS = 20 * 20;   // 20s
    private static final int RIFT_CD_TICKS = 8 * 20;     // 8s
    private static final int DENIAL_CD_TICKS = 30 * 20;  // 30s

    private static final DustParticleOptions CRIMSON_DUST =
            new DustParticleOptions(new Vector3f(0.90F, 0.08F, 0.18F), 1.45F);
    private static final DustParticleOptions PALE_ROSE_DUST =
            new DustParticleOptions(new Vector3f(0.95F, 0.72F, 0.74F), 1.35F);
    private static final DustParticleOptions VOID_BLACK_DUST =
            new DustParticleOptions(new Vector3f(0.12F, 0.03F, 0.07F), 1.55F);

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
     * Passive (4/4 Armor): Eye of Denial
     * Triggers when HP drops to <= 40% (30s CD): +8 Absorption (4 golden hearts) for 6s, Speed II (3s),
     * clears Slowness/Wither/Weakness, opens overhead eye flash, and pushes enemies back 4 blocks.
     */
    public static void tryTriggerEyeOfDenial(ServerPlayer player) {
        if (!hasFullArmorSet(player) || !player.isAlive()) {
            return;
        }
        if (player.getHealth() > player.getMaxHealth() * 0.40F) {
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
        player.removeEffect(MobEffects.WEAKNESS);
        player.setAbsorptionAmount(Math.max(player.getAbsorptionAmount(), 8.0F));
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 60, 1, false, false));

        Vec3 pos = player.position();
        CrimsonRiftEntity rift = new CrimsonRiftEntity(level, pos.x, pos.y + 3.4, pos.z,
                3.6F, true, player.getYRot(), 24);
        level.addFreshEntity(rift);

        spawnCrimsonRing(level, pos.add(0, 0.6, 0), 3.8, 30);
        level.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE,
                SoundSource.PLAYERS, 0.9F, 0.72F);

        AABB area = player.getBoundingBox().inflate(4.0);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area)) {
            if (target == player || !target.isAlive()) continue;
            Vec3 push = target.position().subtract(pos);
            Vec3 horiz = new Vec3(push.x, 0.0, push.z);
            horiz = horiz.lengthSqr() < 0.001 ? new Vec3(1.0, 0.0, 0.0) : horiz.normalize();
            target.setDeltaMovement(horiz.scale(1.25).add(0.0, 0.34, 0.0));
            target.hurtMarked = true;
            target.getPersistentData().putLong(TAG_EROSION_UNTIL, now + 80L);
        }

        player.displayClientMessage(Component.translatable("message.ronova.eye_denial"), true);
        syncHud(player);
    }

    /**
     * Passive (4/4 Armor): Threshold Harvest — Execution (<40% HP, +4.0 magic dmg, 3.5s per-target CD) & Kill Soul Drain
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
        td.putLong(TAG_EXECUTION_CD_UNTIL, now + 70L); // 3.5s per-target CD

        Vec3 p = target.position().add(0, target.getBbHeight() * 0.5, 0);
        level.sendParticles(PALE_ROSE_DUST, p.x, p.y, p.z, 14, 0.3, 0.3, 0.3, 0.03);
        level.sendParticles(CRIMSON_DUST, p.x, p.y, p.z, 12, 0.25, 0.25, 0.25, 0.02);
        level.playSound(null, target.blockPosition(), SoundEvents.PLAYER_ATTACK_CRIT,
                SoundSource.PLAYERS, 0.85F, 0.72F);

        target.invulnerableTime = 0;
        target.hurt(player.damageSources().indirectMagic(player, player), 4.0F);
    }

    public static void onKillWithFullSet(ServerPlayer player, LivingEntity victim) {
        if (!hasFullArmorSet(player) || victim == player) {
            return;
        }
        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        CompoundTag data = player.getPersistentData();

        player.heal(6.0F);
        reduceCooldown(data, TAG_SKILL_CD_UNTIL, now, 100L); // -5s CD
        reduceCooldown(data, TAG_BURST_CD_UNTIL, now, 100L);
        reduceCooldown(data, TAG_RIFT_CD_UNTIL, now, 100L);

        Vec3 vp = victim.position().add(0, 0.8, 0);
        level.sendParticles(CRIMSON_DUST, vp.x, vp.y, vp.z, 16, 0.35, 0.4, 0.35, 0.04);
        level.sendParticles(PALE_ROSE_DUST, player.getX(), player.getY() + 1.1, player.getZ(),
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
     * Skill 1 (Key [, 9s CD): Claw Dash: Spatial Rend — aggressive melee gap-closer!
     * Dashes up to 8 blocks forward, opens an Eye Rift at arrival, slashes enemies along the path
     * for 5.5 physical + 4.5 magic damage, applies 2 Wither Seals + Erosion, and grants Shadow Stance (8s + Haste I).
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
        data.putLong(TAG_SHADOW_UNTIL, now + 160L); // 8s Shadow Claw Stance
        player.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 160, 0, false, false)); // +20% attack speed

        Vec3 start = player.position();
        Vec3 look = player.getLookAngle().normalize();
        Vec3 horiz = new Vec3(look.x, 0.0, look.z);
        horiz = horiz.lengthSqr() < 0.001 ? new Vec3(0, 0, 1) : horiz.normalize();

        double dashDist = 8.0;
        HitResult blockHit = level.clip(new ClipContext(player.getEyePosition(),
                player.getEyePosition().add(horiz.scale(dashDist)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        Vec3 end = blockHit.getType() != HitResult.Type.MISS
                ? blockHit.getLocation().subtract(horiz.scale(0.65))
                : start.add(horiz.scale(dashDist));

        double actualDist = Math.min(dashDist, start.distanceTo(end));
        if (level.noCollision(player, player.getBoundingBox().move(end.subtract(start)))) {
            player.teleportTo(end.x, end.y + 0.05, end.z);
        } else {
            player.setDeltaMovement(horiz.scale(1.55).add(0.0, 0.18, 0.0));
            player.hurtMarked = true;
            end = start.add(horiz.scale(4.0));
            actualDist = 4.0;
        }
        player.fallDistance = 0.0F;

        // Open vertical Eye Rift in front of the arrival point
        Vec3 riftPos = player.getEyePosition().add(horiz.scale(1.6));
        level.addFreshEntity(new CrimsonRiftEntity(level, riftPos.x, riftPos.y, riftPos.z,
                2.7F, false, player.getYRot(), 24));

        Set<UUID> hitIds = new HashSet<>();
        List<LivingEntity> victims = new ArrayList<>();
        for (double d = 0.5; d <= actualDist + 1.5; d += 0.9) {
            Vec3 p = start.add(horiz.scale(d)).add(0, 1.0, 0);
            level.sendParticles(CRIMSON_DUST, p.x, p.y, p.z, 3, 0.25, 0.25, 0.25, 0.01);
            level.sendParticles(VOID_BLACK_DUST, p.x, p.y, p.z, 2, 0.2, 0.2, 0.2, 0.01);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(p, p).inflate(1.6))) {
                if (e != player && e.isAlive() && hitIds.add(e.getUUID())) {
                    victims.add(e);
                }
            }
        }

        spawnCrimsonRing(level, player.position().add(0, 0.4, 0), 2.8, 24);
        for (LivingEntity target : victims) {
            target.hurt(player.damageSources().playerAttack(player), 5.5F);
            target.invulnerableTime = 0;
            target.hurt(player.damageSources().indirectMagic(player, player), 4.5F);
            target.getPersistentData().putLong(TAG_EROSION_UNTIL, now + 80L);
            applyWitherSeal(player, level, target, 2);
            tryThresholdExecution(player, target);
        }

        level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP,
                SoundSource.PLAYERS, 1.0F, 0.65F);
        level.playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_STARE,
                SoundSource.PLAYERS, 0.7F, 0.75F);
        syncHud(player);
    }

    /**
     * Ultimate (Key ], 20s CD): Gaze of Supreme Death
     * Opens the giant multi-eyed Crimson Sky Rift overhead (6 blocks up).
     * After 0.45s telegraph: 9.0 + 2.0*seals magic damage (up to 15.0), 1.5s stun, Erosion,
     * AND empowers Ronova for 8s (Speed II, Strength I, Resistance I, Crimson Wings, +2.0 HP on hit).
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
        data.putLong(TAG_WINGS_UNTIL, now + 160L); // 8s Supreme Death Battle Form

        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 160, 1, false, false));
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 160, 0, false, false));
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 160, 0, false, false));

        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        Vec3 end = eye.add(look.scale(8.5));
        HitResult hit = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        Vec3 center = hit.getType() != HitResult.Type.MISS ? hit.getLocation() : player.position().add(look.x * 4.0, 0.0, look.z * 4.0);

        // Giant Sky Eye Rift from artwork overhead!
        CrimsonRiftEntity skyRift = new CrimsonRiftEntity(level, center.x, center.y + 5.8, center.z,
                7.6F, true, player.getYRot(), 52);
        level.addFreshEntity(skyRift);

        data.putLong(TAG_EDICT_AT, now + 9L); // 0.45s fair PvP telegraph
        data.putDouble(TAG_EDICT_X, center.x);
        data.putDouble(TAG_EDICT_Y, center.y);
        data.putDouble(TAG_EDICT_Z, center.z);

        spawnCrimsonRing(level, center.add(0, 0.25, 0), 6.2, 40);
        level.playSound(null, player.blockPosition(), SoundEvents.WITHER_AMBIENT,
                SoundSource.PLAYERS, 0.9F, 0.62F);
        syncHud(player);
    }

    private static void executeDeathEdict(ServerPlayer player, ServerLevel level, Vec3 center) {
        long now = level.getGameTime();
        for (int i = 0; i < 6; i++) {
            double ang = (2.0 * Math.PI * i) / 6.0;
            double r = i == 0 ? 0.0 : 2.9;
            Vec3 pillar = center.add(Math.cos(ang) * r, 0.0, Math.sin(ang) * r);
            for (double y = 0.2; y <= 5.6; y += 0.45) {
                level.sendParticles(CRIMSON_DUST, pillar.x, pillar.y + y, pillar.z, 2, 0.12, 0.04, 0.12, 0.0);
                if (((int) (y * 2)) % 2 == 0) {
                    level.sendParticles(PALE_ROSE_DUST, pillar.x, pillar.y + y, pillar.z, 1, 0.06, 0.04, 0.06, 0.0);
                }
            }
        }
        spawnCrimsonRing(level, center.add(0, 0.4, 0), 6.4, 46);
        level.sendParticles(VOID_BLACK_DUST, center.x, center.y + 1.2, center.z, 35, 2.4, 0.8, 2.4, 0.02);

        level.playSound(null, center.x, center.y, center.z, SoundEvents.GENERIC_EXPLODE,
                SoundSource.PLAYERS, 0.95F, 0.72F);
        level.playSound(null, center.x, center.y, center.z, SoundEvents.TRIDENT_THUNDER,
                SoundSource.PLAYERS, 0.75F, 0.65F);

        AABB area = new AABB(center, center).inflate(6.5, 4.0, 6.5);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area)) {
            if (target == player || !target.isAlive()) continue;
            if (target.position().distanceToSqr(center) > 42.25) continue;

            CompoundTag td = target.getPersistentData();
            int seals = td.getLong(TAG_WITHER_EXPIRY) > now ? Math.min(3, td.getInt(TAG_WITHER_MARKS)) : 0;
            float dmg = 9.0F + seals * 2.0F; // up to 15.0
            td.putInt(TAG_WITHER_MARKS, 0);

            target.hurt(player.damageSources().indirectMagic(player, player), dmg);
            target.getPersistentData().putLong(TAG_EROSION_UNTIL, now + 80L);
            applyStun(target, 30L); // 1.5s stun
            tryThresholdExecution(player, target);
        }
    }

    /**
     * Skill 2 (Key P, 8s CD): Eyes' Judgment / Threshold Step
     * Normal P: launches a 3-Eye spread (-12, 0, +12 deg) dealing 4.0 magic each, +1 Seal, Slowness II & Glowing.
     * Shift + P: 7.5-block rift blink with 0.35s evasion + claw shockwave (4.0 magic dmg) at origin & arrival.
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
            Vec3 dest = start.add(horiz.scale(7.5));

            HitResult clip = level.clip(new ClipContext(player.getEyePosition(),
                    player.getEyePosition().add(horiz.scale(7.5)),
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
            if (clip.getType() != HitResult.Type.MISS) {
                dest = clip.getLocation().subtract(horiz.scale(0.6));
            }
            if (level.noCollision(player, player.getBoundingBox().move(dest.subtract(start)))) {
                player.teleportTo(dest.x, dest.y + 0.05, dest.z);
            } else {
                player.setDeltaMovement(horiz.scale(1.5).add(0.0, 0.22, 0.0));
                player.hurtMarked = true;
                dest = player.position();
            }
            player.fallDistance = 0.0F;
            data.putLong(TAG_RIFT_EVADE_UNTIL, now + 7L); // 0.35s rift evasion

            for (Vec3 point : new Vec3[]{start, dest}) {
                spawnCrimsonRing(level, point.add(0, 0.5, 0), 2.8, 22);
                level.sendParticles(VOID_BLACK_DUST, point.x, point.y + 1.0, point.z, 18, 0.4, 0.6, 0.4, 0.03);
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(point, point).inflate(3.0))) {
                    if (e != player && e.isAlive()) {
                        e.hurt(player.damageSources().indirectMagic(player, player), 4.0F);
                        e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 1));
                    }
                }
            }
            level.playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_TELEPORT,
                    SoundSource.PLAYERS, 0.9F, 1.15F);
        } else {
            Vec3 look = player.getLookAngle().normalize();
            for (float yawOff : new float[]{-12.0F, 0.0F, 12.0F}) {
                CrimsonEyeProjectileEntity eye = new CrimsonEyeProjectileEntity(level, player, 4.0F, false);
                float rad = yawOff * Mth.DEG_TO_RAD;
                double cos = Math.cos(rad);
                double sin = Math.sin(rad);
                Vec3 dir = new Vec3(look.x * cos - look.z * sin, look.y, look.x * sin + look.z * cos).normalize();
                eye.setPos(player.getX() + dir.x * 0.7, player.getEyeY() - 0.12, player.getZ() + dir.z * 0.7);
                eye.shoot(dir.x, dir.y, dir.z, 1.70F, 0.25F);
                level.addFreshEntity(eye);
            }
            level.playSound(null, player.blockPosition(), SoundEvents.BLAZE_SHOOT,
                    SoundSource.PLAYERS, 0.85F, 1.25F);
        }
        syncHud(player);
    }

    /**
     * Unarmed Claw Combat (requires 4/4 armor & empty hand):
     * +9.0 physical + 2.5 piercing magic damage, and every 3rd hit triggers Claw Rend AoE (+3.5 magic + 1.5 heal).
     */
    public static float getUnarmedBonusDamage(ServerPlayer player, LivingEntity target) {
        if (!hasFullArmorSet(player) || !player.getMainHandItem().isEmpty() || target == null || !target.isAlive()) {
            return 0.0F;
        }
        float scale = getCapturedAttackScale(player);
        if (scale < 0.70F) {
            return 0.0F;
        }

        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        CompoundTag pdata = player.getPersistentData();

        Vec3 hitPos = target.position().add(0, target.getBbHeight() * 0.55, 0);
        level.sendParticles(CRIMSON_DUST, hitPos.x, hitPos.y, hitPos.z, 9, 0.25, 0.25, 0.25, 0.02);
        level.sendParticles(PALE_ROSE_DUST, hitPos.x, hitPos.y, hitPos.z, 4, 0.18, 0.18, 0.18, 0.01);

        // Piercing magic claw damage (+2.5) so she cuts through heavy armor
        target.invulnerableTime = 0;
        target.hurt(player.damageSources().indirectMagic(player, player), 2.5F);

        // 3-Hit Claw Rend combo
        int combo = pdata.getLong(TAG_CLAW_COMBO_EXP) > now ? pdata.getInt(TAG_CLAW_COMBO) : 0;
        combo++;
        pdata.putLong(TAG_CLAW_COMBO_EXP, now + 100L);
        if (combo >= 3) {
            pdata.putInt(TAG_CLAW_COMBO, 0);
            spawnCrimsonRing(level, hitPos, 2.6, 20);
            level.playSound(null, target.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP,
                    SoundSource.PLAYERS, 0.9F, 0.72F);
            player.heal(1.5F);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().inflate(2.6))) {
                if (e != player && e.isAlive()) {
                    e.invulnerableTime = 0;
                    e.hurt(player.damageSources().indirectMagic(player, player), 3.5F);
                }
            }
        } else {
            pdata.putInt(TAG_CLAW_COMBO, combo);
        }

        if (pdata.getLong(TAG_SHADOW_UNTIL) > now) {
            target.getPersistentData().putLong(TAG_EROSION_UNTIL, now + 80L);
        }

        applyWitherSeal(player, level, target, 1);
        tryThresholdExecution(player, target);

        if (pdata.getLong(TAG_WINGS_UNTIL) > now && now >= pdata.getLong(TAG_LIFESTEAL_CD_UNTIL)) {
            pdata.putLong(TAG_LIFESTEAL_CD_UNTIL, now + 10L);
            player.heal(2.0F);
        }

        return 9.0F; // Total 10.0 physical + 2.5 magic (+3.5 AoE every 3rd hit)
    }

    public static void applyWitherSeal(ServerPlayer player, ServerLevel level, LivingEntity target, int amount) {
        CompoundTag td = target.getPersistentData();
        long now = level.getGameTime();
        int seals = td.getLong(TAG_WITHER_EXPIRY) > now ? td.getInt(TAG_WITHER_MARKS) : 0;
        seals += amount;
        td.putLong(TAG_WITHER_EXPIRY, now + 160L);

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
        spawnCrimsonRing(level, pos, 2.2, 22);
        level.sendParticles(PALE_ROSE_DUST, pos.x, pos.y, pos.z, 12, 0.3, 0.3, 0.3, 0.03);
        level.playSound(null, target.blockPosition(), SoundEvents.GLASS_BREAK,
                SoundSource.PLAYERS, 0.9F, 0.68F);

        target.invulnerableTime = 0;
        target.hurt(player.damageSources().indirectMagic(player, player), 5.5F);
        applyStun(target, 16L); // 0.8s micro-stun

        long now = level.getGameTime();
        CompoundTag pdata = player.getPersistentData();
        if (now >= pdata.getLong(TAG_LIFESTEAL_CD_UNTIL)) {
            pdata.putLong(TAG_LIFESTEAL_CD_UNTIL, now + 14L);
            player.heal(2.5F);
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

        if (player.getHealth() <= player.getMaxHealth() * 0.40F) {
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
                level.sendParticles(PALE_ROSE_DUST, px, center.y + 0.08, pz, 1, 0.0, 0.0, 0.0, 0.0);
            }
        }
    }
}
