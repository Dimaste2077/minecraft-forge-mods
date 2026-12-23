package com.doomslayer.mod.ability;

import com.doomslayer.mod.entity.CrucibleChainEntity;
import com.doomslayer.mod.item.ModItems;
import com.doomslayer.mod.network.HudSyncPacket;
import com.doomslayer.mod.network.ModMessages;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.Tags;
import net.minecraftforge.registries.ForgeRegistries;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

public class DoomAbilities {
    private static final String TAG_SLAM_CD_UNTIL = "doomslayer_slam_cd_until";
    private static final String TAG_HOOK_CD_UNTIL = "doomslayer_hook_cd_until";
    private static final String TAG_CHARGE_CD_UNTIL = "doomslayer_charge_cd_until";

    private static final String TAG_SLAM_ACTIVE = "doomslayer_slam_active";
    private static final String TAG_SLAM_TICKS = "doomslayer_slam_ticks";

    private static final String TAG_AIMING = "doomslayer_aiming";
    private static final String TAG_AIM_TICKS = "doomslayer_aim_ticks";
    private static final String TAG_STATUS_IMMUNE = "doomslayer_status_immune";

    private static final String TAG_DASH_ACTIVE = "doomslayer_dash_active";
    private static final String TAG_DASH_TICKS = "doomslayer_dash_ticks";
    private static final String TAG_DASH_REMAINING = "doomslayer_dash_remaining";
    private static final String TAG_DASH_DX = "doomslayer_dash_dx";
    private static final String TAG_DASH_DY = "doomslayer_dash_dy";
    private static final String TAG_DASH_DZ = "doomslayer_dash_dz";

    private static final String TAG_FALL_IMMUNE_UNTIL = "doomslayer_fall_immune_until";
    private static final String TAG_STUN_UNTIL = "doomslayer_stun_until";
    public static final String TAG_STUN_FREEZE_AT = "doomslayer_stun_freeze_at";

    // Hellish Fury (Адская ярость)
    public static final int HIT_SLAM = 1;
    public static final int HIT_HOOK = 2;
    public static final int HIT_CHARGE = 4;
    private static final String TAG_FURY_HIT_MASK = "doomslayer_fury_hit_mask";
    private static final String TAG_FURY_WINDOW_UNTIL = "doomslayer_fury_window_until";
    private static final String TAG_FURY_ACTIVE_UNTIL = "doomslayer_fury_active_until";
    private static final String TAG_FURY_CD_UNTIL = "doomslayer_fury_cd_until";

    private static final int SLAM_COOLDOWN_TICKS = 170;   // 8.5s
    private static final int HOOK_COOLDOWN_TICKS = 170;   // 8.5s
    private static final int CHARGE_COOLDOWN_TICKS = 400; // 20s
    private static final int FURY_WINDOW_TICKS = 200;     // 10s activation window
    private static final int FURY_DURATION_TICKS = 300;   // 15s active
    private static final int FURY_COOLDOWN_TICKS = 1200;  // 1 minute cooldown

    private static final DustParticleOptions HELL_DUST =
            new DustParticleOptions(new Vector3f(1.0F, 0.22F, 0.12F), 1.4F);
    private static final DustParticleOptions GOLD_EMBER =
            new DustParticleOptions(new Vector3f(1.0F, 0.62F, 0.14F), 1.3F);

    public static boolean isHoldingCrucible(Player player) {
        return player.getMainHandItem().is(ModItems.CRUCIBLE.get())
                || player.getOffhandItem().is(ModItems.CRUCIBLE.get());
    }

    public static boolean hasFullDoomArmor(Player player) {
        return player.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.DOOM_HELMET.get())
                && player.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.DOOM_CHESTPLATE.get())
                && player.getItemBySlot(EquipmentSlot.LEGS).is(ModItems.DOOM_LEGGINGS.get())
                && player.getItemBySlot(EquipmentSlot.FEET).is(ModItems.DOOM_BOOTS.get());
    }

    public static boolean isExcludedBoss(LivingEntity target) {
        if (target instanceof WitherBoss || target instanceof EnderDragon) {
            return true;
        }
        if (target.getType().is(Tags.EntityTypes.BOSSES)) {
            return true;
        }
        if (!target.canChangeDimensions()) {
            return true;
        }
        ResourceLocation key = ForgeRegistries.ENTITY_TYPES.getKey(target.getType());
        return key != null && key.getPath().contains("boss");
    }

    public static boolean isFuryActive(Player player) {
        return player.level().getGameTime() < player.getPersistentData().getLong(TAG_FURY_ACTIVE_UNTIL);
    }

    public static boolean isAiming(LivingEntity entity) {
        return entity.getPersistentData().getBoolean(TAG_AIMING)
                || entity.getPersistentData().getBoolean(TAG_STATUS_IMMUNE);
    }

    public static boolean isFallImmune(ServerPlayer player) {
        return player.getPersistentData().getBoolean(TAG_SLAM_ACTIVE)
                || player.getPersistentData().getBoolean(TAG_DASH_ACTIVE)
                || player.level().getGameTime() <= player.getPersistentData().getLong(TAG_FALL_IMMUNE_UNTIL);
    }

    public static void grantFallImmunity(ServerPlayer player, int ticks) {
        long until = player.level().getGameTime() + ticks;
        CompoundTag tag = player.getPersistentData();
        if (until > tag.getLong(TAG_FALL_IMMUNE_UNTIL)) {
            tag.putLong(TAG_FALL_IMMUNE_UNTIL, until);
        }
    }

    // ==================== HELLISH FURY COMBO & ACTIVATION ====================
    public static void recordAbilityHit(ServerPlayer player, int abilityBit) {
        if (!hasFullDoomArmor(player)) return;
        CompoundTag tag = player.getPersistentData();
        long now = player.level().getGameTime();
        if (now < tag.getLong(TAG_FURY_ACTIVE_UNTIL) || now < tag.getLong(TAG_FURY_CD_UNTIL)) {
            return;
        }
        if (now < tag.getLong(TAG_FURY_WINDOW_UNTIL)) {
            return;
        }

        int mask = tag.getInt(TAG_FURY_HIT_MASK) | abilityBit;
        tag.putInt(TAG_FURY_HIT_MASK, mask);
        if (Integer.bitCount(mask & 7) >= 2) {
            tag.putInt(TAG_FURY_HIT_MASK, 0);
            tag.putLong(TAG_FURY_WINDOW_UNTIL, now + FURY_WINDOW_TICKS);
            player.level().playSound(null, player.blockPosition(), SoundEvents.BEACON_POWER_SELECT,
                    SoundSource.PLAYERS, 1.0F, 1.4F);
            player.displayClientMessage(Component.translatable("message.doomslayer.fury_ready"), true);
        }
        syncHud(player);
    }

    public static void activateHellishFury(ServerPlayer player) {
        if (!hasFullDoomArmor(player)) return;
        CompoundTag tag = player.getPersistentData();
        long now = player.level().getGameTime();
        if (now >= tag.getLong(TAG_FURY_WINDOW_UNTIL)) {
            return;
        }
        if (now < tag.getLong(TAG_FURY_CD_UNTIL) || now < tag.getLong(TAG_FURY_ACTIVE_UNTIL)) {
            return;
        }

        tag.putLong(TAG_FURY_WINDOW_UNTIL, 0L);
        tag.putLong(TAG_FURY_ACTIVE_UNTIL, now + FURY_DURATION_TICKS);
        tag.putLong(TAG_FURY_CD_UNTIL, now + FURY_COOLDOWN_TICKS);
        com.doomslayer.mod.epicfight.DoomEpicFightBridge.playSkill(player, com.doomslayer.mod.epicfight.DoomEpicFightBridge.SkillAnim.HELLISH_FURY);
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, FURY_DURATION_TICKS, 1, false, false));

        if (player.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.FLAME, player.getX(), player.getY() + 1.0, player.getZ(),
                    32, 0.6, 0.7, 0.6, 0.1);
            sl.sendParticles(HELL_DUST, player.getX(), player.getY() + 1.0, player.getZ(),
                    24, 0.7, 0.6, 0.7, 0.0);
        }
        player.level().playSound(null, player.blockPosition(), SoundEvents.WITHER_AMBIENT,
                SoundSource.PLAYERS, 0.85F, 1.25F);
        player.displayClientMessage(Component.translatable("message.doomslayer.fury_activated"), true);
        syncHud(player);
    }

    // ==================== ABILITY 1 (E): Кара преисподней ====================
    public static void activateHellfireSlam(ServerPlayer player) {
        if (!isHoldingCrucible(player)) return;
        CompoundTag tag = player.getPersistentData();
        long now = player.level().getGameTime();
        if (now < tag.getLong(TAG_SLAM_CD_UNTIL)) {
            return;
        }
        if (tag.getBoolean(TAG_SLAM_ACTIVE) || tag.getBoolean(TAG_AIMING) || tag.getBoolean(TAG_DASH_ACTIVE)) {
            return;
        }

        tag.putLong(TAG_SLAM_CD_UNTIL, now + SLAM_COOLDOWN_TICKS);
        tag.putBoolean(TAG_SLAM_ACTIVE, true);
        com.doomslayer.mod.epicfight.DoomEpicFightBridge.playSkill(player, com.doomslayer.mod.epicfight.DoomEpicFightBridge.SkillAnim.HELLFIRE_SLAM);
        tag.putInt(TAG_SLAM_TICKS, 0);
        grantFallImmunity(player, 100);

        Vec3 vel = player.getDeltaMovement();
        player.setDeltaMovement(vel.x * 0.6, 0.80, vel.z * 0.6); // 0.80 vy -> ~4.0 block jump height
        player.hurtMarked = true;
        player.fallDistance = 0.0F;

        player.level().playSound(null, player.blockPosition(), SoundEvents.BLAZE_SHOOT,
                SoundSource.PLAYERS, 1.0F, 0.75F);
        if (player.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.FLAME, player.getX(), player.getY() + 0.2, player.getZ(),
                    18, 0.35, 0.15, 0.35, 0.08);
        }
        syncHud(player);
    }

    // ==================== ABILITY 2 (H): Мясной крюк (10 blocks) ====================
    public static void activateChainHook(ServerPlayer player) {
        if (!isHoldingCrucible(player)) return;
        CompoundTag tag = player.getPersistentData();
        long now = player.level().getGameTime();
        if (now < tag.getLong(TAG_HOOK_CD_UNTIL)) {
            return;
        }
        if (tag.getBoolean(TAG_AIMING) || tag.getBoolean(TAG_DASH_ACTIVE)) {
            return;
        }

        tag.putLong(TAG_HOOK_CD_UNTIL, now + HOOK_COOLDOWN_TICKS);
        com.doomslayer.mod.epicfight.DoomEpicFightBridge.playSkill(player, com.doomslayer.mod.epicfight.DoomEpicFightBridge.SkillAnim.MEAT_HOOK);
        Level level = player.level();
        CrucibleChainEntity chain = new CrucibleChainEntity(level, player);
        Vec3 dir = player.getLookAngle().normalize();
        Vec3 spawnPos = player.getEyePosition().add(dir.scale(0.6));
        chain.setPos(spawnPos.x, spawnPos.y, spawnPos.z);
        chain.shoot(dir.x, dir.y, dir.z, 2.4F, 0.0F);
        level.addFreshEntity(chain);

        level.playSound(null, player.blockPosition(), SoundEvents.CHAIN_STEP,
                SoundSource.PLAYERS, 1.0F, 0.8F);
        level.playSound(null, player.blockPosition(), SoundEvents.TRIDENT_THROW,
                SoundSource.PLAYERS, 0.85F, 1.15F);
        syncHud(player);
    }

    // ==================== ABILITY 3 (Q): Прорыв рока (Hold to Aim, 30m Charge) ====================
    public static void startChargeAim(ServerPlayer player) {
        if (!isHoldingCrucible(player) || isStunned(player)) return;
        CompoundTag tag = player.getPersistentData();
        long now = player.level().getGameTime();
        if (now < tag.getLong(TAG_CHARGE_CD_UNTIL)) {
            return;
        }
        if (tag.getBoolean(TAG_AIMING) || tag.getBoolean(TAG_DASH_ACTIVE) || tag.getBoolean(TAG_SLAM_ACTIVE)) {
            return;
        }

        tag.putBoolean(TAG_AIMING, true);
        tag.putBoolean(TAG_STATUS_IMMUNE, true);
        tag.putInt(TAG_AIM_TICKS, 0);
        com.doomslayer.mod.epicfight.DoomEpicFightBridge.playSkill(player, com.doomslayer.mod.epicfight.DoomEpicFightBridge.SkillAnim.CHARGE_AIM);

        player.setNoGravity(true);
        player.setDeltaMovement(0.0, 0.02, 0.0);
        player.hurtMarked = true;
        player.clearFire();
        player.setTicksFrozen(0);

        player.level().playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE,
                SoundSource.PLAYERS, 0.8F, 1.35F);
        player.displayClientMessage(Component.translatable("message.doomslayer.aiming"), true);
        syncHud(player);
    }

    public static void releaseChargeDash(ServerPlayer player) {
        CompoundTag tag = player.getPersistentData();
        if (!tag.getBoolean(TAG_AIMING)) {
            return;
        }

        tag.putBoolean(TAG_AIMING, false);
        tag.putInt(TAG_AIM_TICKS, 0);
        player.setNoGravity(false);

        if (!isHoldingCrucible(player)) {
            tag.putBoolean(TAG_STATUS_IMMUNE, false);
            syncHud(player);
            return;
        }

        long now = player.level().getGameTime();
        tag.putLong(TAG_CHARGE_CD_UNTIL, now + CHARGE_COOLDOWN_TICKS);
        com.doomslayer.mod.epicfight.DoomEpicFightBridge.playSkill(player, com.doomslayer.mod.epicfight.DoomEpicFightBridge.SkillAnim.CHARGE_RUSH);

        Vec3 dir = player.getLookAngle().normalize();
        tag.putBoolean(TAG_DASH_ACTIVE, true);
        tag.putInt(TAG_DASH_TICKS, 0);
        tag.putDouble(TAG_DASH_REMAINING, 30.0);
        tag.putDouble(TAG_DASH_DX, dir.x);
        tag.putDouble(TAG_DASH_DY, dir.y);
        tag.putDouble(TAG_DASH_DZ, dir.z);
        grantFallImmunity(player, 80);

        player.setDeltaMovement(dir.scale(2.0));
        player.hurtMarked = true;
        player.fallDistance = 0.0F;

        player.level().playSound(null, player.blockPosition(), SoundEvents.ENDER_DRAGON_FLAP,
                SoundSource.PLAYERS, 1.0F, 0.7F);
        player.level().playSound(null, player.blockPosition(), SoundEvents.BLAZE_SHOOT,
                SoundSource.PLAYERS, 1.0F, 0.65F);
        syncHud(player);
    }

    // ==================== TICK PROCESSING ====================
    public static void onPlayerTick(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel level)) return;
        CompoundTag tag = player.getPersistentData();

        // Full Praetor armor passive: constant Strength I
        if (hasFullDoomArmor(player)) {
            if (player.tickCount % 20 == 0) {
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 30, 0, false, false));
            }
        } else if (tag.getInt(TAG_FURY_HIT_MASK) != 0) {
            tag.putInt(TAG_FURY_HIT_MASK, 0);
        }

        // Ambient Hellish Fury particles
        if (isFuryActive(player) && player.tickCount % 3 == 0) {
            level.sendParticles(ParticleTypes.FLAME,
                    player.getX(), player.getY() + 1.0, player.getZ(),
                    2, 0.4, 0.5, 0.4, 0.02);
            level.sendParticles(HELL_DUST,
                    player.getX(), player.getY() + 1.1, player.getZ(),
                    2, 0.45, 0.45, 0.45, 0.0);
        }

        // 1. Slam tick
        if (tag.getBoolean(TAG_SLAM_ACTIVE)) {
            int st = tag.getInt(TAG_SLAM_TICKS) + 1;
            tag.putInt(TAG_SLAM_TICKS, st);
            player.fallDistance = 0.0F;
            if (st % 2 == 0) {
                level.sendParticles(ParticleTypes.FLAME, player.getX(), player.getY() + 0.3, player.getZ(),
                        3, 0.25, 0.15, 0.25, 0.02);
            }
            boolean landed = st >= 6 && (player.onGround() || (player.isInWater() && st >= 10));
            if (landed || st >= 80) {
                tag.putBoolean(TAG_SLAM_ACTIVE, false);
                tag.putInt(TAG_SLAM_TICKS, 0);
                triggerSlamExplosion(player, level);
            }
        }

        // 2. Aiming tick (hover, status/stun immunity, HP damage still allowed)
        if (tag.getBoolean(TAG_AIMING)) {
            if (!isHoldingCrucible(player) || !player.isAlive()) {
                cancelAiming(player);
            } else {
                int at = tag.getInt(TAG_AIM_TICKS) + 1;
                tag.putInt(TAG_AIM_TICKS, at);

                player.setNoGravity(true);
                player.setDeltaMovement(0.0, 0.01, 0.0);
                player.hurtMarked = true;
                player.fallDistance = 0.0F;
                clearNegativeEffects(player);
                player.clearFire();
                player.setTicksFrozen(0);

                if (at % 2 == 0) {
                    drawAimLine(player, level);
                }
                if (at >= 50) { // Max 2.5s aim hold with stun immunity
                    releaseChargeDash(player);
                }
            }
        }

        // 3. 30m Charge flight tick
        if (tag.getBoolean(TAG_DASH_ACTIVE)) {
            tickChargeDash(player, level, tag);
        }

        boolean stunnedNow = getRemainingStunSec(player) > 0.0F;
        boolean wasStunned = tag.getBoolean("doomslayer_was_stunned");
        if (stunnedNow) {
            tag.putBoolean("doomslayer_was_stunned", true);
        } else if (wasStunned) {
            tag.putBoolean("doomslayer_was_stunned", false);
        }

        if (player.tickCount % 4 == 0
                || tag.getBoolean(TAG_AIMING)
                || tag.getBoolean(TAG_DASH_ACTIVE)
                || isFuryActive(player)
                || level.getGameTime() < tag.getLong(TAG_FURY_WINDOW_UNTIL)
                || (stunnedNow && player.tickCount % 2 == 0)
                || (!stunnedNow && wasStunned)) {
            syncHud(player);
        }
    }

    private static void triggerSlamExplosion(ServerPlayer player, ServerLevel level) {
        level.explode(player, player.getX(), player.getY() + 0.2, player.getZ(),
                2.0F, Level.ExplosionInteraction.NONE);
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, player.getX(), player.getY() + 0.4, player.getZ(),
                1, 0.0, 0.0, 0.0, 0.0);
        level.sendParticles(ParticleTypes.FLAME, player.getX(), player.getY() + 0.3, player.getZ(),
                40, 1.8, 0.4, 1.8, 0.12);
        level.sendParticles(HELL_DUST, player.getX(), player.getY() + 0.35, player.getZ(),
                36, 2.0, 0.35, 2.0, 0.0);
        level.playSound(null, player.blockPosition(), SoundEvents.GENERIC_EXPLODE,
                SoundSource.PLAYERS, 1.2F, 0.85F);

        boolean hitAny = false;
        AABB area = player.getBoundingBox().inflate(4.0);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area)) {
            if (target == player || target instanceof ArmorStand || !target.isAlive()) continue;
            if (target.distanceTo(player) <= 4.35) {
                target.hurt(player.damageSources().playerAttack(player), 14.0F);
                stunEntity(target, 25); // 1.25s stun
                target.setSecondsOnFire(5);
                Vec3 push = target.position().subtract(player.position()).normalize().scale(0.30).add(0, 0.25, 0);
                target.setDeltaMovement(push);
                target.hurtMarked = true;
                hitAny = true;
            }
        }
        if (hitAny) {
            recordAbilityHit(player, HIT_SLAM);
        }
    }

    private static void drawAimLine(ServerPlayer player, ServerLevel level) {
        Vec3 eye = player.getEyePosition();
        Vec3 dir = player.getLookAngle().normalize();
        Vec3 end = eye.add(dir.scale(30.0));
        BlockHitResult hit = level.clip(new ClipContext(
                eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        double maxDist = hit.getType() == HitResult.Type.BLOCK
                ? hit.getLocation().distanceTo(eye)
                : 30.0;

        for (double d = 2.0; d <= maxDist; d += 2.0) {
            Vec3 p = eye.add(dir.scale(d));
            level.sendParticles(d > maxDist - 2.0 ? GOLD_EMBER : HELL_DUST,
                    p.x, p.y, p.z, 1, 0.0, 0.0, 0.0, 0.0);
        }
    }

    private static void tickChargeDash(ServerPlayer player, ServerLevel level, CompoundTag tag) {
        int dt = tag.getInt(TAG_DASH_TICKS) + 1;
        double remaining = tag.getDouble(TAG_DASH_REMAINING);
        Vec3 dir = new Vec3(
                tag.getDouble(TAG_DASH_DX),
                tag.getDouble(TAG_DASH_DY),
                tag.getDouble(TAG_DASH_DZ)
        );
        if (dir.lengthSqr() < 1.0E-4) {
            dir = player.getLookAngle().normalize();
        } else {
            dir = dir.normalize();
        }

        double step = Math.min(2.0, remaining);
        player.setDeltaMovement(dir.scale(step));
        player.hurtMarked = true;
        player.fallDistance = 0.0F;
        tag.putInt(TAG_DASH_TICKS, dt);
        tag.putDouble(TAG_DASH_REMAINING, remaining - step);

        level.sendParticles(ParticleTypes.FLAME, player.getX(), player.getY() + 1.0, player.getZ(),
                8, 0.3, 0.4, 0.3, 0.04);
        level.sendParticles(HELL_DUST, player.getX(), player.getY() + 1.0, player.getZ(),
                6, 0.25, 0.35, 0.25, 0.0);

        // Check entity crash collision
        AABB hitBox = player.getBoundingBox().inflate(1.65);
        List<LivingEntity> victims = level.getEntitiesOfClass(LivingEntity.class, hitBox,
                e -> e != player && !(e instanceof ArmorStand) && e.isAlive());
        if (!victims.isEmpty()) {
            for (LivingEntity target : victims) {
                target.hurt(player.damageSources().playerAttack(player), 20.0F);
                stunEntity(target, 40); // 2.0s stun
                target.setSecondsOnFire(4);
                Vec3 knock = dir.scale(0.35).add(0.0, 0.25, 0.0);
                target.setDeltaMovement(knock);
                target.hurtMarked = true;
            }
            player.heal(6.0F); // Restore 3 hearts on Slayer Charge hit
            recordAbilityHit(player, HIT_CHARGE);

            level.sendParticles(ParticleTypes.EXPLOSION_EMITTER,
                    player.getX(), player.getY() + 1.0, player.getZ(), 1, 0, 0, 0, 0);
            level.sendParticles(ParticleTypes.FLAME,
                    player.getX(), player.getY() + 1.0, player.getZ(), 28, 0.6, 0.6, 0.6, 0.12);
            level.playSound(null, player.blockPosition(), SoundEvents.GENERIC_EXPLODE,
                    SoundSource.PLAYERS, 1.1F, 0.75F);
            level.playSound(null, player.blockPosition(), SoundEvents.TOTEM_USE,
                    SoundSource.PLAYERS, 0.75F, 1.35F);

            stopDash(player, dir.scale(0.15));
            return;
        }

        if (remaining - step <= 0.0 || ((player.horizontalCollision || player.verticalCollision) && dt >= 2)) {
            stopDash(player, dir.scale(0.3));
        }
    }

    private static void stopDash(ServerPlayer player, Vec3 finalVel) {
        CompoundTag tag = player.getPersistentData();
        tag.putBoolean(TAG_DASH_ACTIVE, false);
        tag.putBoolean(TAG_STATUS_IMMUNE, false);
        tag.putInt(TAG_DASH_TICKS, 0);
        tag.putDouble(TAG_DASH_REMAINING, 0.0);
        player.setDeltaMovement(finalVel);
        player.hurtMarked = true;
        grantFallImmunity(player, 40);
    }

    public static void cancelAiming(ServerPlayer player) {
        CompoundTag tag = player.getPersistentData();
        tag.putBoolean(TAG_AIMING, false);
        tag.putBoolean(TAG_STATUS_IMMUNE, false);
        tag.putInt(TAG_AIM_TICKS, 0);
        player.setNoGravity(false);
    }

    private static void clearNegativeEffects(ServerPlayer player) {
        List<MobEffectInstance> toRemove = new ArrayList<>();
        for (MobEffectInstance eff : player.getActiveEffects()) {
            if (!eff.getEffect().isBeneficial()) {
                toRemove.add(eff);
            }
        }
        for (MobEffectInstance eff : toRemove) {
            player.removeEffect(eff.getEffect());
        }
    }

    // ==================== STUN SYSTEM ====================
    public static void stunEntity(LivingEntity entity, int ticks) {
        if (isAiming(entity)) return; // Aiming Doom Slayer is immune to all stuns!
        if (entity instanceof Player p && (p.isCreative() || p.isSpectator())) return;

        boolean hasFullSet = entity instanceof Player p && hasFullDoomArmor(p);
        long effectiveTicks = hasFullSet ? Math.max(10L, ticks / 2L) : ticks;
        long maxChainTicks = hasFullSet ? 40L : 80L;

        long now = entity.level().getGameTime();
        CompoundTag tag = entity.getPersistentData();
        long activeMaxUntil = Math.max(tag.getLong(TAG_STUN_UNTIL),
                Math.max(tag.getLong("arlecchino_stun_until"), tag.getLong("raiden_stun_until")));
        boolean currentlyStunned = now < activeMaxUntil;
        if (!currentlyStunned && now < tag.getLong("kursach_stun_immune_until")) {
            return;
        }
        long chainStart = (currentlyStunned && tag.contains("kursach_stun_chain_start"))
                ? tag.getLong("kursach_stun_chain_start") : now;
        if (!currentlyStunned) {
            tag.putLong("kursach_stun_chain_start", now);
        }
        long cappedUntil = Math.min(now + effectiveTicks, chainStart + maxChainTicks);
        long until = Math.max(activeMaxUntil, cappedUntil);
        if (until <= now) {
            return;
        }
        tag.putLong(TAG_STUN_UNTIL, until);
        tag.putLong("kursach_stun_immune_until", until + 50L);
        tag.putLong(TAG_STUN_FREEZE_AT, now + 3L);

        int dur = (int) Math.max(1L, until - now);
        entity.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, dur, 10, false, false));
        entity.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, dur, 10, false, false));
        entity.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, dur, 10, false, false));

        if (entity instanceof Mob mob) {
            mob.getNavigation().stop();
            mob.setTarget(null);
        }
        if (entity.level() instanceof ServerLevel sl) {
            sl.sendParticles(GOLD_EMBER,
                    entity.getX(), entity.getY() + entity.getBbHeight() + 0.15, entity.getZ(),
                    8, 0.3, 0.1, 0.3, 0.0);
        }
        if (entity instanceof ServerPlayer sp) {
            syncHud(sp);
        }
    }

    public static float getRemainingStunSec(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        long now = player.level().getGameTime();
        long maxUntil = Math.max(data.getLong("arlecchino_stun_until"), data.getLong("raiden_stun_until"));
        if (!isAiming(player)) {
            maxUntil = Math.max(maxUntil, data.getLong(TAG_STUN_UNTIL));
        }
        return maxUntil > now ? (maxUntil - now) / 20.0F : 0.0F;
    }

    public static boolean isStunned(LivingEntity entity) {
        if (isAiming(entity)) return false;
        long until = entity.getPersistentData().getLong(TAG_STUN_UNTIL);
        return until > entity.level().getGameTime();
    }

    public static void tickStunVisuals(LivingEntity entity) {
        if (entity.tickCount % 4 == 0 && entity.level() instanceof ServerLevel sl) {
            sl.sendParticles(GOLD_EMBER,
                    entity.getX(), entity.getY() + entity.getBbHeight() + 0.15, entity.getZ(),
                    2, 0.25, 0.1, 0.25, 0);
        }
    }

    // ==================== HUD SYNC ====================
    public static void syncHud(ServerPlayer player) {
        CompoundTag tag = player.getPersistentData();
        long now = player.level().getGameTime();

        int slamCdSec = (int) Math.ceil(Math.max(0L, tag.getLong(TAG_SLAM_CD_UNTIL) - now) / 20.0);
        int hookCdSec = (int) Math.ceil(Math.max(0L, tag.getLong(TAG_HOOK_CD_UNTIL) - now) / 20.0);
        int chargeCdSec = (int) Math.ceil(Math.max(0L, tag.getLong(TAG_CHARGE_CD_UNTIL) - now) / 20.0);

        float furyWindowSec = Math.max(0L, tag.getLong(TAG_FURY_WINDOW_UNTIL) - now) / 20.0F;
        float furyActiveSec = Math.max(0L, tag.getLong(TAG_FURY_ACTIVE_UNTIL) - now) / 20.0F;
        int furyCdSec = (int) Math.ceil(Math.max(0L, tag.getLong(TAG_FURY_CD_UNTIL) - now) / 20.0);
        int furyHitMask = tag.getInt(TAG_FURY_HIT_MASK);

        ModMessages.sendToPlayer(new HudSyncPacket(
                isHoldingCrucible(player),
                tag.getBoolean(TAG_SLAM_ACTIVE),
                tag.getBoolean(TAG_AIMING),
                tag.getBoolean(TAG_DASH_ACTIVE),
                slamCdSec,
                hookCdSec,
                chargeCdSec,
                furyHitMask,
                furyWindowSec,
                furyActiveSec,
                furyCdSec,
                getRemainingStunSec(player)
        ), player);
    }
}
