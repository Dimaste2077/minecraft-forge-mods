package com.arlecchino.mod.ability;

import com.arlecchino.mod.entity.ThrownScytheEntity;
import com.arlecchino.mod.item.ModItems;
import com.arlecchino.mod.network.HudSyncPacket;
import com.arlecchino.mod.network.ModMessages;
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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

public class ArlecchinoAbilities {
    private static final String TAG_MASQUE_UNTIL = "arlecchino_masque_until";
    private static final String TAG_SKILL_CD_UNTIL = "arlecchino_skill_cd_until";
    private static final String TAG_BURST_CD_UNTIL = "arlecchino_burst_cd_until";
    private static final String TAG_THROW_CD_UNTIL = "arlecchino_throw_cd_until";
    private static final String TAG_PASSIVE_CD_UNTIL = "arlecchino_bond_passive_cd_until";
    private static final String TAG_TARGET_BLOOD_DEBT = "arlecchino_blood_debt_marks";
    private static final String TAG_TARGET_BLOOD_EXPIRY = "arlecchino_blood_debt_until";
    private static final String TAG_STUN_UNTIL = "arlecchino_stun_until";
    private static final String TAG_LIFESTEAL_CD_UNTIL = "arlecchino_lifesteal_cd_until";

    private static final DustParticleOptions CRIMSON_DUST =
            new DustParticleOptions(new Vector3f(0.90F, 0.07F, 0.16F), 1.55F);
    private static final DustParticleOptions SCARLET_GLOW_DUST =
            new DustParticleOptions(new Vector3f(1.0F, 0.35F, 0.40F), 1.75F);
    private static final DustParticleOptions DARK_ASH_DUST =
            new DustParticleOptions(new Vector3f(0.14F, 0.03F, 0.06F), 1.45F);

    public static boolean isHoldingScythe(ServerPlayer player) {
        ItemStack main = player.getMainHandItem();
        ItemStack off = player.getOffhandItem();
        return main.is(ModItems.CRIMSON_MOON_SCYTHE.get()) || off.is(ModItems.CRIMSON_MOON_SCYTHE.get());
    }

    public static boolean hasFullArmorSet(LivingEntity player) {
        return player.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.ARLECCHINO_HELMET.get())
                && player.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.ARLECCHINO_CHESTPLATE.get())
                && player.getItemBySlot(EquipmentSlot.LEGS).is(ModItems.ARLECCHINO_LEGGINGS.get())
                && player.getItemBySlot(EquipmentSlot.FEET).is(ModItems.ARLECCHINO_BOOTS.get());
    }

    /**
     * Risk Scaling: +1% scythe & ability damage per 2% missing HP (max +25% at <= 50% HP).
     */
    public static float getRiskDamageMultiplier(LivingEntity entity) {
        if (!hasFullArmorSet(entity)) return 1.0F;
        float maxHp = entity.getMaxHealth();
        if (maxHp <= 0.0F) return 1.0F;
        float missingPct = Math.max(0.0F, Math.min(100.0F, ((maxHp - entity.getHealth()) / maxHp) * 100.0F));
        float bonusPct = Math.min(25.0F, missingPct * 0.5F);
        return 1.0F + bonusPct / 100.0F;
    }

    /**
     * Full-set passive "Debt Deferral" (75s CD):
     * On lethal hit or HP <= 20% -> prevents death (keeps min 2.0 HP), cleanses stuns & debuffs,
     * grants +6.0 HP Absorption shield (4s) and a 4.5-block shockwave stunning enemies for 1.2s.
     */
    public static boolean tryTriggerDebtDeferral(ServerPlayer player) {
        if (!hasFullArmorSet(player)) {
            return false;
        }
        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        CompoundTag data = player.getPersistentData();
        long cdUntil = data.getLong(TAG_PASSIVE_CD_UNTIL);
        if (now < cdUntil) {
            return false;
        }

        data.putLong(TAG_PASSIVE_CD_UNTIL, now + 1500L); // 75s cooldown
        data.putLong("arlecchino_debt_shield_until", now + 80L); // 4s Absorption window

        clearNegativeEffectsAndStuns(player);
        player.setHealth(Math.max(2.0F, player.getHealth()));
        player.setAbsorptionAmount(Math.max(player.getAbsorptionAmount(), 6.0F));

        Vec3 pos = player.position();
        level.playSound(null, player.blockPosition(), SoundEvents.TOTEM_USE,
                SoundSource.PLAYERS, 1.0F, 0.85F);
        level.playSound(null, player.blockPosition(), SoundEvents.GENERIC_EXPLODE,
                SoundSource.PLAYERS, 0.9F, 1.05F);

        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, pos.x, pos.y + 0.6, pos.z, 1, 0, 0, 0, 0);
        level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, pos.x, pos.y + 1.0, pos.z, 30, 0.6, 0.8, 0.6, 0.30);
        spawnCrimsonRing(level, pos.add(0, 0.4, 0), 2.2, 24);
        spawnCrimsonRing(level, pos.add(0, 0.7, 0), 4.5, 34);

        AABB area = player.getBoundingBox().inflate(4.5);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area)) {
            if (target == player || !target.isAlive() || target.distanceTo(player) > 4.6F) continue;
            Vec3 push = target.position().subtract(pos);
            Vec3 horiz = new Vec3(push.x, 0.0, push.z);
            horiz = horiz.lengthSqr() < 0.001 ? new Vec3(1.0, 0.0, 0.0) : horiz.normalize();
            target.setDeltaMovement(horiz.scale(1.25).add(0.0, 0.38, 0.0));
            target.hurtMarked = true;
            applyStun(target, 24L); // 1.2s stun
        }

        player.displayClientMessage(Component.translatable("message.arlecchino.bond_revive"), true);
        syncHud(player);
        return true;
    }

    /**
     * E Skill: All Is Ash (Applies 3 Blood-Debt marks + activates Masque of the Red Death)
     */
    public static void activateAllIsAsh(ServerPlayer player) {
        if (!isHoldingScythe(player)) return;

        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        CompoundTag data = player.getPersistentData();
        long cdUntil = data.getLong(TAG_SKILL_CD_UNTIL);

        if (now < cdUntil) {
            return;
        }

        data.putLong(TAG_MASQUE_UNTIL, now + 180L);   // 9s Masque stance
        data.putLong(TAG_SKILL_CD_UNTIL, now + 220L); // 11s cooldown
        com.arlecchino.mod.epicfight.ArlecchinoEpicFightBridge.playSkill(player, com.arlecchino.mod.epicfight.ArlecchinoEpicFightBridge.SkillAnim.ALL_IS_ASH);

        player.heal(2.0F); // Reduced instant E heal (+1 heart); sustain shifted to combat lifesteal

        Vec3 look = player.getLookAngle();
        Vec3 dash = new Vec3(look.x, 0.12, look.z).normalize().scale(1.3);
        player.setDeltaMovement(player.getDeltaMovement().add(dash));
        player.hurtMarked = true;

        player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 280, 0, false, false));

        level.playSound(null, player.blockPosition(), SoundEvents.BLAZE_SHOOT,
                SoundSource.PLAYERS, 1.0F, 0.72F);
        level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP,
                SoundSource.PLAYERS, 1.0F, 0.8F);

        Vec3 eye = player.getEyePosition();
        for (int i = -6; i <= 6; i++) {
            double angleOffset = Math.toRadians(i * 9.0);
            double cos = Math.cos(angleOffset);
            double sin = Math.sin(angleOffset);
            double rx = look.x * cos - look.z * sin;
            double rz = look.x * sin + look.z * cos;
            for (double r = 1.3; r <= 5.4; r += 0.75) {
                Vec3 p1 = eye.add(rx * r, -0.35 + look.y * r * 0.45 + i * 0.08, rz * r);
                Vec3 p2 = eye.add(rx * r, -0.35 + look.y * r * 0.45 - i * 0.08, rz * r);
                level.sendParticles(CRIMSON_DUST, p1.x, p1.y, p1.z, 1, 0.05, 0.06, 0.05, 0.0);
                level.sendParticles(DARK_ASH_DUST, p2.x, p2.y, p2.z, 1, 0.05, 0.06, 0.05, 0.0);
                if (((int) r + i) % 2 == 0) {
                    level.sendParticles(ParticleTypes.FLAME, p1.x, p1.y, p1.z, 1, 0.05, 0.05, 0.05, 0.02);
                }
            }
        }

        float riskMult = getRiskDamageMultiplier(player);
        AABB box = player.getBoundingBox().inflate(5.5);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, box)) {
            if (target == player || !target.isAlive()) continue;
            Vec3 toTarget = target.position().subtract(player.position());
            double dist = toTarget.length();
            double dot = dist > 0.001 ? toTarget.normalize().dot(look) : 1.0;
            if (dist <= 3.0 || (dist <= 5.5 && dot > 0.1)) {
                target.hurt(level.damageSources().inFire(), 8.5F * riskMult);
                target.setSecondsOnFire(5);
                target.addEffect(new MobEffectInstance(MobEffects.WITHER, 120, 0));

                CompoundTag tData = target.getPersistentData();
                tData.putInt(TAG_TARGET_BLOOD_DEBT, 3);
                tData.putLong(TAG_TARGET_BLOOD_EXPIRY, now + 240L);
                spawnCrimsonCrossMark(level, target.position().add(0, target.getBbHeight() * 0.55, 0), look);
            }
        }

        player.displayClientMessage(Component.translatable("message.arlecchino.skill_activated"), true);
        syncHud(player);
    }

    /**
     * Q Burst: Balemoon Rising (Wings AoE + Knockback + Full Cleanse + Usable in Stun + 4 HP Heal)
     */
    public static void activateBalemoonRising(ServerPlayer player) {
        if (!isHoldingScythe(player)) return;

        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        CompoundTag data = player.getPersistentData();
        long cdUntil = data.getLong(TAG_BURST_CD_UNTIL);

        if (now < cdUntil) {
            return;
        }

        data.putLong(TAG_BURST_CD_UNTIL, now + 400L); // 20s cooldown
        data.putLong(TAG_MASQUE_UNTIL, now + 200L);   // 10s Masque stance
        com.arlecchino.mod.epicfight.ArlecchinoEpicFightBridge.playSkill(player, com.arlecchino.mod.epicfight.ArlecchinoEpicFightBridge.SkillAnim.BALEMOON_RISING);

        clearNegativeEffectsAndStuns(player);
        player.heal(2.0F); // Reduced instant Q heal
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 0, false, false));

        level.playSound(null, player.blockPosition(), SoundEvents.WITHER_SHOOT,
                SoundSource.PLAYERS, 0.9F, 0.72F);
        level.playSound(null, player.blockPosition(), SoundEvents.GENERIC_EXPLODE,
                SoundSource.PLAYERS, 0.75F, 1.1F);

        Vec3 center = player.position().add(0, 0.85, 0);
        level.sendParticles(ParticleTypes.FLASH, center.x, center.y + 0.6, center.z, 2, 0.2, 0.2, 0.2, 0);

        spawnCrimsonRing(level, center, 2.2, 24);
        spawnCrimsonRing(level, center.add(0, 0.35, 0), 4.2, 34);
        spawnCrimsonRing(level, center.add(0, 0.7, 0), 6.2, 44);
        for (int h = 0; h < 18; h++) {
            double a = h * 0.65;
            double r = 0.8 + (h * 0.14);
            Vec3 vp = center.add(Math.cos(a) * r, h * 0.18, Math.sin(a) * r);
            level.sendParticles(SCARLET_GLOW_DUST, vp.x, vp.y, vp.z, 1, 0.04, 0.04, 0.04, 0.0);
            level.sendParticles(ParticleTypes.FLAME, vp.x, vp.y, vp.z, 1, 0.04, 0.04, 0.04, 0.02);
        }
        spawnBalemoonWings(level, player);

        float riskMult = getRiskDamageMultiplier(player);
        AABB area = player.getBoundingBox().inflate(6.8);
        List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, area);
        for (LivingEntity target : targets) {
            if (target == player || !target.isAlive()) continue;
            target.hurt(level.damageSources().magic(), 10.0F * riskMult);
            target.setSecondsOnFire(6);
            target.addEffect(new MobEffectInstance(MobEffects.WITHER, 100, 1));
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 1));

            Vec3 push = target.position().subtract(player.position());
            if (push.lengthSqr() > 0.001) {
                Vec3 knock = push.normalize().scale(1.0).add(0, 0.38, 0);
                target.setDeltaMovement(target.getDeltaMovement().add(knock));
            }
        }

        player.displayClientMessage(Component.translatable("message.arlecchino.burst_activated"), true);
        syncHud(player);
    }

    /**
     * Triggered on melee hit: Blood-Debt 1v1 pierce + Bond of Life shield + AoE cleave & lifesteal.
     */
    public static void onScytheHit(ServerPlayer player, LivingEntity target) {
        if (player.getAttackStrengthScale(0.5F) < 0.75F) {
            return;
        }
        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        boolean masqueActive = now < player.getPersistentData().getLong(TAG_MASQUE_UNTIL);

        Vec3 hitPos = target.position().add(0, target.getBbHeight() * 0.55, 0);

        float riskMult = getRiskDamageMultiplier(player);
        CompoundTag tData = target.getPersistentData();
        int marks = tData.getInt(TAG_TARGET_BLOOD_DEBT);
        long expiry = tData.getLong(TAG_TARGET_BLOOD_EXPIRY);
        if (marks > 0 && now < expiry) {
            tData.putInt(TAG_TARGET_BLOOD_DEBT, marks - 1);
            target.hurt(level.damageSources().magic(), 3.5F * riskMult);
            target.addEffect(new MobEffectInstance(MobEffects.WITHER, 60, 1));
            float newAbs = Math.min(4.0F, player.getAbsorptionAmount() + 1.0F);
            player.setAbsorptionAmount(newAbs);
            spawnCrimsonCrossMark(level, hitPos, player.getLookAngle());
        }

        if (masqueActive) {
            CompoundTag pData = player.getPersistentData();
            if (now >= pData.getLong(TAG_LIFESTEAL_CD_UNTIL)) {
                player.heal(1.2F);
                pData.putLong(TAG_LIFESTEAL_CD_UNTIL, now + 10L);
            }
            spawnScytheCrescent(level, hitPos, player.getLookAngle(), 2.5);
            spawnCrimsonRing(level, hitPos, 2.2, 18);
            level.sendParticles(ParticleTypes.FLAME, hitPos.x, hitPos.y, hitPos.z, 12, 0.55, 0.3, 0.55, 0.05);
            level.sendParticles(ParticleTypes.LAVA, hitPos.x, hitPos.y, hitPos.z, 4, 0.3, 0.2, 0.3, 0.0);
            level.playSound(null, target.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP,
                    SoundSource.PLAYERS, 0.75F, 0.72F);

            AABB cleaveBox = target.getBoundingBox().inflate(3.6);
            for (LivingEntity nearby : level.getEntitiesOfClass(LivingEntity.class, cleaveBox)) {
                if (nearby != player && nearby.isAlive()) {
                    nearby.hurt(level.damageSources().inFire(), 3.5F * riskMult);
                    nearby.setSecondsOnFire(4);
                }
            }
        }
    }

    /**
     * Syncs Left HUD timers + emits dark-crimson embers during Masque of the Red Death.
     */
    public static void onPlayerTick(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        long shieldUntil = player.getPersistentData().getLong("arlecchino_debt_shield_until");
        if (shieldUntil > 0L && now >= shieldUntil) {
            player.getPersistentData().remove("arlecchino_debt_shield_until");
            if (!player.hasEffect(MobEffects.ABSORPTION) && player.getAbsorptionAmount() > 0.0F) {
                player.setAbsorptionAmount(Math.max(0.0F, player.getAbsorptionAmount() - 6.0F));
            }
        }

        long masqueUntil = player.getPersistentData().getLong(TAG_MASQUE_UNTIL);
        boolean masqueActive = now < masqueUntil;

        if (masqueActive && now % 3 == 0) {
            double a = (now * 0.25) % (Math.PI * 2);
            Vec3 p = player.position().add(Math.cos(a) * 0.65, 1.05, Math.sin(a) * 0.65);
            level.sendParticles(CRIMSON_DUST, p.x, p.y, p.z, 1, 0.15, 0.35, 0.15, 0.0);
            level.sendParticles(DARK_ASH_DUST, p.x, p.y + 0.15, p.z, 1, 0.18, 0.35, 0.18, 0.0);
            if (now % 6 == 0) {
                level.sendParticles(ParticleTypes.FLAME, p.x, p.y, p.z, 1, 0.1, 0.1, 0.1, 0.01);
            }
        }

        if (now < player.getPersistentData().getLong("arlecchino_boss_mark_until") && now % 5 == 0) {
            double a = (now * 0.35) % (Math.PI * 2);
            level.sendParticles(SCARLET_GLOW_DUST,
                    player.getX() + Math.cos(a) * 0.55, player.getY() + 2.05, player.getZ() + Math.sin(a) * 0.55,
                    1, 0, 0, 0, 0);
        }

        boolean stunnedNow = getRemainingStunSec(player) > 0.0F;
        boolean wasStunned = player.getPersistentData().getBoolean("arlecchino_was_stunned");
        if (stunnedNow) {
            player.getPersistentData().putBoolean("arlecchino_was_stunned", true);
        } else if (wasStunned) {
            player.getPersistentData().putBoolean("arlecchino_was_stunned", false);
        }

        if (now % 5 == 0 || (stunnedNow && now % 2 == 0) || (!stunnedNow && wasStunned)) {
            syncHud(player);
        }
    }

    public static float getRemainingStunSec(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        long now = player.serverLevel().getGameTime();
        long maxUntil = Math.max(data.getLong(TAG_STUN_UNTIL), data.getLong("raiden_stun_until"));
        boolean doomImmune = data.getBoolean("doomslayer_aiming") || data.getBoolean("doomslayer_status_immune");
        if (!doomImmune) {
            maxUntil = Math.max(maxUntil, data.getLong("doomslayer_stun_until"));
        }
        return maxUntil > now ? (maxUntil - now) / 20.0F : 0.0F;
    }

    public static void syncHud(ServerPlayer player) {
        long now = player.serverLevel().getGameTime();
        CompoundTag data = player.getPersistentData();

        boolean fullSet = hasFullArmorSet(player);
        long passiveCd = data.getLong(TAG_PASSIVE_CD_UNTIL);
        long masqueUntil = data.getLong(TAG_MASQUE_UNTIL);
        long skillCd = data.getLong(TAG_SKILL_CD_UNTIL);
        long burstCd = data.getLong(TAG_BURST_CD_UNTIL);
        long throwCd = data.getLong(TAG_THROW_CD_UNTIL);

        int passiveSec = now < passiveCd ? (int) Math.ceil((passiveCd - now) / 20.0) : 0;
        float masqueSec = now < masqueUntil ? (masqueUntil - now) / 20.0F : 0.0F;
        int skillSec = now < skillCd ? (int) Math.ceil((skillCd - now) / 20.0) : 0;
        int burstSec = now < burstCd ? (int) Math.ceil((burstCd - now) / 20.0) : 0;
        int throwSec = now < throwCd ? (int) Math.ceil((throwCd - now) / 20.0) : 0;

        ModMessages.sendToPlayer(new HudSyncPacket(
                fullSet, passiveSec, masqueSec, skillSec, burstSec, throwSec, isHoldingScythe(player),
                getRemainingStunSec(player)
        ), player);
    }

    /**
     * Throws Arlecchino's 3D scythe (30s cooldown), explodes on impact and boomerangs back!
     */
    public static void throwScythe(ServerPlayer player) {
        ItemStack main = player.getMainHandItem();
        ItemStack off = player.getOffhandItem();
        ItemStack held = main.is(ModItems.CRIMSON_MOON_SCYTHE.get()) ? main
                : (off.is(ModItems.CRIMSON_MOON_SCYTHE.get()) ? off : ItemStack.EMPTY);
        if (held.isEmpty()) return;

        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        CompoundTag data = player.getPersistentData();
        long cdUntil = data.getLong(TAG_THROW_CD_UNTIL);

        if (now < cdUntil) {
            return;
        }

        data.putLong(TAG_THROW_CD_UNTIL, now + 600L); // 30 seconds cooldown
        com.arlecchino.mod.epicfight.ArlecchinoEpicFightBridge.playSkill(player, com.arlecchino.mod.epicfight.ArlecchinoEpicFightBridge.SkillAnim.THROW_SCYTHE);

        ItemStack copy = held.copy();
        copy.setCount(1);
        held.shrink(1);

        ThrownScytheEntity projectile = new ThrownScytheEntity(player, level, copy);
        projectile.setPos(player.getX(), player.getEyeY() - 0.15, player.getZ());
        projectile.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, 2.2F, 0.5F);
        level.addFreshEntity(projectile);

        level.playSound(null, player.blockPosition(), SoundEvents.TRIDENT_THROW,
                SoundSource.PLAYERS, 1.0F, 0.8F);
        player.displayClientMessage(Component.translatable("message.arlecchino.scythe_thrown"), true);
        syncHud(player);
    }

    public static void clearNegativeEffectsAndStuns(ServerPlayer player) {
        List<MobEffectInstance> toRemove = new ArrayList<>();
        for (MobEffectInstance effect : player.getActiveEffects()) {
            if (!effect.getEffect().isBeneficial()) {
                toRemove.add(effect);
            }
        }
        for (MobEffectInstance effect : toRemove) {
            player.removeEffect(effect.getEffect());
        }
        player.clearFire();

        CompoundTag data = player.getPersistentData();
        long now = player.serverLevel().getGameTime();
        boolean wasStunned = data.contains(TAG_STUN_UNTIL)
                || data.contains("doomslayer_stun_until")
                || data.contains("raiden_stun_until");
        data.remove(TAG_STUN_UNTIL);
        data.remove("doomslayer_stun_until");
        data.remove("doomslayer_stun_freeze_at");
        data.remove("raiden_stun_until");
        data.remove("kursach_stun_chain_start");
        if (wasStunned) {
            data.putLong("kursach_stun_immune_until",
                    Math.max(data.getLong("kursach_stun_immune_until"), now + 50L));
        }
    }

    private static boolean hasFullDoomArmorSet(LivingEntity entity) {
        if (!(entity instanceof Player player)) return false;
        return isItemId(player.getItemBySlot(EquipmentSlot.HEAD), "doomslayer:doom_helmet")
                && isItemId(player.getItemBySlot(EquipmentSlot.CHEST), "doomslayer:doom_chestplate")
                && isItemId(player.getItemBySlot(EquipmentSlot.LEGS), "doomslayer:doom_leggings")
                && isItemId(player.getItemBySlot(EquipmentSlot.FEET), "doomslayer:doom_boots");
    }

    private static boolean isItemId(ItemStack stack, String id) {
        if (stack.isEmpty()) return false;
        ResourceLocation key = ForgeRegistries.ITEMS.getKey(stack.getItem());
        return key != null && id.equals(key.toString());
    }

    public static void applyStun(LivingEntity target, long ticks) {
        if (!(target.level() instanceof ServerLevel level)) return;
        boolean hasDoomSet = hasFullDoomArmorSet(target);
        long effectiveTicks = hasDoomSet ? Math.max(10L, ticks / 2L) : ticks;
        long maxChainTicks = hasDoomSet ? 40L : 80L;

        long now = level.getGameTime();
        CompoundTag data = target.getPersistentData();
        long activeMaxUntil = Math.max(data.getLong(TAG_STUN_UNTIL),
                Math.max(data.getLong("raiden_stun_until"), data.getLong("doomslayer_stun_until")));
        boolean currentlyStunned = now < activeMaxUntil;
        if (!currentlyStunned && now < data.getLong("kursach_stun_immune_until")) {
            return;
        }
        long chainStart = (currentlyStunned && data.contains("kursach_stun_chain_start"))
                ? data.getLong("kursach_stun_chain_start") : now;
        if (!currentlyStunned) {
            data.putLong("kursach_stun_chain_start", now);
        }
        long cappedUntil = Math.min(now + effectiveTicks, chainStart + maxChainTicks);
        long finalUntil = Math.max(activeMaxUntil, cappedUntil);
        if (finalUntil <= now) {
            return;
        }
        data.putLong(TAG_STUN_UNTIL, finalUntil);
        data.putLong("kursach_stun_immune_until", finalUntil + 50L);
        int dur = (int) Math.max(1L, finalUntil - now);
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, dur, 10, false, false));
        target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, dur, 10, false, false));
        target.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, dur, 10, false, false));
        target.setDeltaMovement(0, Math.min(target.getDeltaMovement().y, 0.0), 0);
        spawnCrimsonRing(level, target.position().add(0, target.getBbHeight() + 0.25, 0), 0.75, 12);
        if (target instanceof ServerPlayer sp) {
            syncHud(sp);
        }
    }

    public static boolean isStunned(LivingEntity entity) {
        return entity.level().getGameTime() < entity.getPersistentData().getLong(TAG_STUN_UNTIL);
    }

    public static void tickStunVisuals(LivingEntity entity) {
        if (entity.level() instanceof ServerLevel sl && sl.getGameTime() % 4 == 0) {
            Vec3 head = entity.position().add(0, entity.getBbHeight() + 0.25, 0);
            double a = (sl.getGameTime() * 0.4) % (Math.PI * 2);
            sl.sendParticles(SCARLET_GLOW_DUST, head.x + Math.cos(a) * 0.45, head.y, head.z + Math.sin(a) * 0.45,
                    1, 0, 0, 0, 0);
        }
    }

    private static void spawnScytheCrescent(ServerLevel level, Vec3 center, Vec3 look, double radius) {
        Vec3 right = new Vec3(-look.z, 0, look.x);
        if (right.lengthSqr() < 0.001) right = new Vec3(1, 0, 0);
        else right = right.normalize();
        Vec3 fwd = new Vec3(look.x, 0, look.z);
        if (fwd.lengthSqr() < 0.001) fwd = new Vec3(0, 0, 1);
        else fwd = fwd.normalize();

        for (int i = -6; i <= 6; i++) {
            double ang = Math.toRadians(i * 12.0);
            Vec3 p = center.add(right.scale(Math.sin(ang) * radius)).add(fwd.scale((Math.cos(ang) - 0.5) * radius * 0.7));
            level.sendParticles(i % 2 == 0 ? SCARLET_GLOW_DUST : CRIMSON_DUST, p.x, p.y, p.z, 1, 0.03, 0.03, 0.03, 0.0);
        }
    }

    private static void spawnCrimsonCrossMark(ServerLevel level, Vec3 center, Vec3 look) {
        Vec3 right = new Vec3(-look.z, 0, look.x);
        if (right.lengthSqr() < 0.001) right = new Vec3(1, 0, 0);
        else right = right.normalize();

        for (int i = -4; i <= 4; i++) {
            double t = i * 0.22;
            Vec3 p1 = center.add(right.scale(t)).add(0, t, 0);
            Vec3 p2 = center.add(right.scale(t)).add(0, -t, 0);
            level.sendParticles(SCARLET_GLOW_DUST, p1.x, p1.y, p1.z, 1, 0.02, 0.02, 0.02, 0.0);
            level.sendParticles(CRIMSON_DUST, p2.x, p2.y, p2.z, 1, 0.02, 0.02, 0.02, 0.0);
        }
    }

    private static void spawnCrimsonRing(ServerLevel level, Vec3 center, double radius, int points) {
        for (int i = 0; i < points; i++) {
            double a = (2.0 * Math.PI * i) / points;
            double x = center.x + Math.cos(a) * radius;
            double z = center.z + Math.sin(a) * radius;
            level.sendParticles(i % 2 == 0 ? CRIMSON_DUST : SCARLET_GLOW_DUST,
                    x, center.y, z, 1, 0.04, 0.05, 0.04, 0.0);
            if (i % 3 == 0) {
                level.sendParticles(DARK_ASH_DUST, x, center.y, z, 1, 0.04, 0.06, 0.04, 0.0);
            }
        }
    }

    private static void spawnBalemoonWings(ServerLevel level, ServerPlayer player) {
        Vec3 look = player.getLookAngle();
        Vec3 right = new Vec3(-look.z, 0, look.x);
        if (right.lengthSqr() < 0.001) right = new Vec3(1, 0, 0);
        else right = right.normalize();
        Vec3 backBase = player.position().add(-look.x * 0.55, 1.35, -look.z * 0.55);

        for (int side : new int[]{-1, 1}) {
            for (int feather = 0; feather < 3; feather++) {
                double yOffset = feather * 0.38 - 0.25;
                for (int step = 1; step <= 11; step++) {
                    double frac = step / 11.0;
                    double spread = side * (0.45 + frac * (2.6 - feather * 0.35));
                    double lift = yOffset + Math.sin(frac * Math.PI) * 1.55 + frac * (0.7 - feather * 0.22);
                    Vec3 wp = backBase.add(right.scale(spread)).add(-look.x * frac * 0.85, lift, -look.z * frac * 0.85);
                    level.sendParticles(feather == 1 ? SCARLET_GLOW_DUST : CRIMSON_DUST,
                            wp.x, wp.y, wp.z, 1, 0.03, 0.03, 0.03, 0.0);
                    if (step % 2 == 0) {
                        level.sendParticles(DARK_ASH_DUST, wp.x, wp.y - 0.1, wp.z, 1, 0.03, 0.03, 0.03, 0.0);
                    }
                    if (feather == 0 && step % 3 == 0) {
                        level.sendParticles(ParticleTypes.FLAME, wp.x, wp.y, wp.z, 1, 0.02, 0.02, 0.02, 0.01);
                    }
                }
            }
        }
    }
}
