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
 * Pure skillshot mage kit for Ronova: ZERO melee attacks, 100% spell-driven PvP combat
 * gated strictly behind equipping the full 4/4 Ronova armor set.
 */
public class RonovaAbilities {
    private static final String TAG_STANCE_UNTIL = "ronova_stance_until";
    private static final String TAG_POWER_UNTIL = "ronova_power_until";
    private static final String TAG_SKILL_CD_UNTIL = "ronova_skill_cd_until";
    private static final String TAG_BURST_CD_UNTIL = "ronova_burst_cd_until";
    private static final String TAG_RIFT_CD_UNTIL = "ronova_rift_cd_until";
    private static final String TAG_BOLT_CD_UNTIL = "ronova_bolt_cd_until";
    private static final String TAG_DENIAL_CD_UNTIL = "ronova_denial_cd_until";
    private static final String TAG_RIFT_EVADE_UNTIL = "ronova_rift_evade_until";

    // Eye Trap left behind on Shift + P blink
    private static final String TAG_TRAP_EXP = "ronova_trap_exp";
    private static final String TAG_TRAP_X = "ronova_trap_x";
    private static final String TAG_TRAP_Y = "ronova_trap_y";
    private static final String TAG_TRAP_Z = "ronova_trap_z";

    // Delayed Q Burst (0.55s telegraph for skill-dependent PvP placement)
    private static final String TAG_EDICT_AT = "ronova_edict_at";
    private static final String TAG_EDICT_X = "ronova_edict_x";
    private static final String TAG_EDICT_Y = "ronova_edict_y";
    private static final String TAG_EDICT_Z = "ronova_edict_z";

    // Target debuffs & Sentence Marks
    private static final String TAG_SENTENCE_MARKS = "ronova_wither_marks";
    private static final String TAG_SENTENCE_EXPIRY = "ronova_wither_until";
    private static final String TAG_EXECUTION_CD_UNTIL = "ronova_exec_cd_until";
    public static final String TAG_EROSION_UNTIL = "ronova_erosion_until";
    private static final String TAG_MELEE_HINT_CD = "ronova_melee_hint_cd";

    // Cross-mod stun compatibility tags
    public static final String TAG_STUN_UNTIL = "ronova_stun_until";
    public static final String TAG_STUN_CHAIN_START = "kursach_stun_chain_start";
    public static final String TAG_STUN_IMMUNE_UNTIL = "kursach_stun_immune_until";

    private static final int SKILL_CD_TICKS = 8 * 20;    // 8s
    private static final int BURST_CD_TICKS = 20 * 20;   // 20s
    private static final int RIFT_CD_TICKS = 7 * 20;     // 7s
    private static final int BLINK_CD_TICKS = 12 * 20;   // 12s (Shift+P blink)
    private static final int DENIAL_CD_TICKS = 50 * 20;  // 50s

    private static final DustParticleOptions CRIMSON_DUST =
            new DustParticleOptions(new Vector3f(0.90F, 0.08F, 0.18F), 1.40F);
    private static final DustParticleOptions PALE_ROSE_DUST =
            new DustParticleOptions(new Vector3f(0.95F, 0.72F, 0.74F), 1.30F);
    private static final DustParticleOptions VOID_BLACK_DUST =
            new DustParticleOptions(new Vector3f(0.12F, 0.03F, 0.07F), 1.50F);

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

    /**
     * Pure Mage Passive ("Eye of the Horizon"):
     * -30% damage penalty below 6 blocks; rewards kiting (+20% >= 8 blocks, +30% >= 14 blocks).
     */
    public static float applyDistanceSpellBonus(ServerPlayer caster, LivingEntity target, float baseDmg) {
        double dist = caster.distanceTo(target);
        if (dist < 6.0D) {
            return baseDmg * 0.70F;
        } else if (dist >= 14.0D) {
            return baseDmg * 1.30F;
        } else if (dist >= 8.0D) {
            return baseDmg * 1.20F;
        }
        return baseDmg;
    }

    public static void notifyNoMeleeAllowed(ServerPlayer player) {
        long now = player.level().getGameTime();
        CompoundTag data = player.getPersistentData();
        if (now >= data.getLong(TAG_MELEE_HINT_CD)) {
            data.putLong(TAG_MELEE_HINT_CD, now + 60L);
            player.displayClientMessage(Component.translatable("message.ronova.no_melee"), true);
        }
    }

    /**
     * Basic Mage Cast (LMB with empty hand, 0.70s CD or 0.45s during Ultimate):
     * Pure aimed skillshot projectile — no homing, narrow hitbox, rewards accurate aim.
     */
    public static void activateBasicEyeBolt(ServerPlayer player) {
        if (!hasFullArmorSet(player) || !player.getMainHandItem().isEmpty()) {
            return;
        }
        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        CompoundTag data = player.getPersistentData();
        if (now < data.getLong(TAG_BOLT_CD_UNTIL)) {
            return;
        }

        boolean ultActive = now < data.getLong(TAG_POWER_UNTIL);
        data.putLong(TAG_BOLT_CD_UNTIL, now + (ultActive ? 11L : 17L)); // 0.55s or 0.85s
        com.ronova.mod.epicfight.RonovaEpicFightBridge.playSkill(player, com.ronova.mod.epicfight.RonovaEpicFightBridge.SkillAnim.CAST_SPARK);

        Vec3 look = player.getLookAngle().normalize();
        CrimsonEyeProjectileEntity bolt = new CrimsonEyeProjectileEntity(level, player, 3.0F, false, false);
        bolt.setPos(player.getX() + look.x * 0.65, player.getEyeY() - 0.12, player.getZ() + look.z * 0.65);
        bolt.shoot(look.x, look.y, look.z, 2.25F, 0.08F); // High speed, pin-point aim
        level.addFreshEntity(bolt);

        level.playSound(null, player.blockPosition(), SoundEvents.BLAZE_SHOOT,
                SoundSource.PLAYERS, 0.55F, ultActive ? 1.55F : 1.35F);
    }

    /**
     * Skill 1 (Key [, 8s CD): Focused Crimson Gaze — Narrow 24-block Sniper Beam
     * Opens a vertical Ronova Eye Rift and fires a precise 0.75-block wide beam (no wide cone).
     * Deals 8.5 (+distance bonus) magic dmg, applies 2 Sentence Marks & Erosion (-45% healing, 5s),
     * and activates Sky Eye Stance (7s): 3 Sentence Marks detonate for 6.5 dmg + 0.9s stun + -2s CDs!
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
        data.putLong(TAG_STANCE_UNTIL, now + 140L); // 7s Sky Eye Stance
        com.ronova.mod.epicfight.RonovaEpicFightBridge.playSkill(player, com.ronova.mod.epicfight.RonovaEpicFightBridge.SkillAnim.CAST_GAZE);

        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();

        Vec3 riftPos = eye.add(look.scale(1.6));
        level.addFreshEntity(new CrimsonRiftEntity(level, riftPos.x, riftPos.y, riftPos.z,
                2.5F, false, player.getYRot(), 24));

        Vec3 end = eye.add(look.scale(24.0));
        HitResult blockHit = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (blockHit.getType() != HitResult.Type.MISS) {
            end = blockHit.getLocation();
        }

        double maxDist = eye.distanceTo(end);
        Set<UUID> hitIds = new HashSet<>();
        List<LivingEntity> victims = new ArrayList<>();

        for (double d = 1.5; d <= maxDist; d += 0.65) {
            Vec3 p = eye.add(look.scale(d));
            level.sendParticles(CRIMSON_DUST, p.x, p.y, p.z, 2, 0.04, 0.04, 0.04, 0.0);
            if (((int) (d * 2)) % 2 == 0) {
                level.sendParticles(PALE_ROSE_DUST, p.x, p.y, p.z, 1, 0.02, 0.02, 0.02, 0.0);
            }
            // Narrow 0.75-block beam hitbox -> requires true aim!
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(p, p).inflate(0.60))) {
                if (e != player && e.isAlive() && hitIds.add(e.getUUID())) {
                    victims.add(e);
                }
            }
        }

        spawnCrimsonRing(level, end, 1.4, 16);
        for (LivingEntity target : victims) {
            float dmg = applyDistanceSpellBonus(player, target, 7.0F);
            target.invulnerableTime = 0;
            target.hurt(player.damageSources().indirectMagic(player, player), dmg);
            target.getPersistentData().putLong(TAG_EROSION_UNTIL, now + 100L); // 5s -45% healing
            applySentenceMark(player, level, target, 2);
            tryThresholdExecution(player, target);
        }

        level.playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_STARE,
                SoundSource.PLAYERS, 0.85F, 0.65F);
        level.playSound(null, player.blockPosition(), SoundEvents.BEACON_DEACTIVATE,
                SoundSource.PLAYERS, 0.9F, 1.45F);
        syncHud(player);
    }

    /**
     * Skill 2 (Key P, 7s CD): Crossfire Gaze / Spatial Blink with Eye Trap
     * Normal P: spawns 2 flanking Eyes that converge in an X at 12 blocks ahead (4.5 each -> 9.0 if sweet-spotted!).
     * Shift + P: 9-block mage blink (0.35s phase evasion) + leaves a glowing Crimson Eye Trap at origin (3s)
     * that explodes on pursuing enemies for 5.5 magic dmg + Slowness III (2s).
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

        if (player.isShiftKeyDown()) {
            data.putLong(TAG_RIFT_CD_UNTIL, now + BLINK_CD_TICKS);
            com.ronova.mod.epicfight.RonovaEpicFightBridge.playSkill(player, com.ronova.mod.epicfight.RonovaEpicFightBridge.SkillAnim.CAST_BLINK);
            Vec3 look = player.getLookAngle();
            Vec3 horiz = new Vec3(look.x, 0.0, look.z);
            horiz = horiz.lengthSqr() < 0.001 ? new Vec3(0, 0, 1) : horiz.normalize();
            Vec3 start = player.position();
            Vec3 dest = start.add(horiz.scale(9.0));

            HitResult clip = level.clip(new ClipContext(player.getEyePosition(),
                    player.getEyePosition().add(horiz.scale(9.0)),
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
            if (clip.getType() != HitResult.Type.MISS) {
                dest = clip.getLocation().subtract(horiz.scale(0.65));
            }
            if (level.noCollision(player, player.getBoundingBox().move(dest.subtract(start)))) {
                player.teleportTo(dest.x, dest.y + 0.05, dest.z);
            } else {
                player.setDeltaMovement(horiz.scale(1.6).add(0.0, 0.22, 0.0));
                player.hurtMarked = true;
            }
            player.fallDistance = 0.0F;
            data.putLong(TAG_RIFT_EVADE_UNTIL, now + 7L); // 0.35s phase evasion

            // Leave visible Crimson Eye Trap at blink origin (activates after 0.5s / 10 ticks, lasts 3s after activation)
            data.putLong(TAG_TRAP_EXP, now + 70L);
            data.putLong("ronova_trap_ready_at", now + 10L);
            data.putDouble(TAG_TRAP_X, start.x);
            data.putDouble(TAG_TRAP_Y, start.y);
            data.putDouble(TAG_TRAP_Z, start.z);

            level.addFreshEntity(new CrimsonRiftEntity(level, start.x, start.y + 0.25, start.z,
                    2.1F, true, player.getYRot(), 60));
            level.sendParticles(VOID_BLACK_DUST, start.x, start.y + 1.0, start.z, 18, 0.35, 0.6, 0.35, 0.02);
            level.sendParticles(CRIMSON_DUST, player.getX(), player.getY() + 1.0, player.getZ(), 18, 0.35, 0.6, 0.35, 0.02);
            level.playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_TELEPORT,
                    SoundSource.PLAYERS, 0.9F, 1.15F);
        } else {
            data.putLong(TAG_RIFT_CD_UNTIL, now + RIFT_CD_TICKS);
            com.ronova.mod.epicfight.RonovaEpicFightBridge.playSkill(player, com.ronova.mod.epicfight.RonovaEpicFightBridge.SkillAnim.CAST_CROSSFIRE);
            Vec3 look = player.getLookAngle().normalize();
            Vec3 right = look.cross(new Vec3(0, 1, 0));
            right = right.lengthSqr() < 0.001 ? new Vec3(1, 0, 0) : right.normalize();
            Vec3 eyeOrigin = new Vec3(player.getX(), player.getEyeY() - 0.12, player.getZ());
            Vec3 focalPoint = eyeOrigin.add(look.scale(12.0));
            long castId = data.getLong("ronova_next_cast_id") + 1L;
            data.putLong("ronova_next_cast_id", castId);

            // 2 flanking Eyes converging in an X at 12 blocks -> 3.0 + 3.0 + 3.0 = 9.0 sweetspot!
            for (int side : new int[]{-1, 1}) {
                Vec3 spawnPos = eyeOrigin.add(look.scale(0.5)).add(right.scale(side * 1.45));
                Vec3 dir = focalPoint.subtract(spawnPos).normalize();
                CrimsonEyeProjectileEntity eye = new CrimsonEyeProjectileEntity(level, player, 3.0F, false, true);
                eye.setCastId(castId);
                eye.setPos(spawnPos.x, spawnPos.y, spawnPos.z);
                eye.shoot(dir.x, dir.y, dir.z, 1.85F, 0.05F);
                level.addFreshEntity(eye);
            }
            level.playSound(null, player.blockPosition(), SoundEvents.BLAZE_SHOOT,
                    SoundSource.PLAYERS, 0.85F, 1.15F);
        }
        syncHud(player);
    }

    /**
     * Ultimate (Key ], 20s CD): Celestial Judgment — All-Seeing Rift
     * Casts up to 22 blocks at crosshair. Opens the giant artwork Sky Eye overhead (0.55s warning):
     * - Epicenter (<= 2.6 blocks): 14.0 + 2.5*Marks magic dmg (up to 21.5!) + 1.6s stun.
     * - Outer edge (2.6 - 5.5 blocks): 8.0 magic dmg + Slowness II (2s).
     * Grants 6s "Shadow Authority" (Speed I + rapid 0.45s LMB casts).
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
        data.putLong(TAG_POWER_UNTIL, now + 120L); // 6s rapid-cast & kiting aura
        com.ronova.mod.epicfight.RonovaEpicFightBridge.playSkill(player, com.ronova.mod.epicfight.RonovaEpicFightBridge.SkillAnim.CAST_EDICT);
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 120, 0, false, false));

        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        Vec3 end = eye.add(look.scale(22.0));
        HitResult hit = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        Vec3 center = hit.getType() != HitResult.Type.MISS ? hit.getLocation() : player.position().add(look.x * 10.0, 0.0, look.z * 10.0);

        CrimsonRiftEntity skyRift = new CrimsonRiftEntity(level, center.x, center.y + 6.0, center.z,
                7.8F, true, player.getYRot(), 54);
        level.addFreshEntity(skyRift);

        data.putLong(TAG_EDICT_AT, now + 19L); // 0.95s skill-dependent telegraph
        data.putDouble(TAG_EDICT_X, center.x);
        data.putDouble(TAG_EDICT_Y, center.y);
        data.putDouble(TAG_EDICT_Z, center.z);

        // Inner epicenter ring + outer edge ring telegraph
        spawnCrimsonRing(level, center.add(0, 0.25, 0), 2.6, 22);
        spawnCrimsonRing(level, center.add(0, 0.25, 0), 5.5, 40);
        level.playSound(null, player.blockPosition(), SoundEvents.WITHER_AMBIENT,
                SoundSource.PLAYERS, 0.9F, 0.62F);
        syncHud(player);
    }

    private static void executeDeathEdict(ServerPlayer player, ServerLevel level, Vec3 center) {
        long now = level.getGameTime();
        for (int i = 0; i < 6; i++) {
            double ang = (2.0 * Math.PI * i) / 6.0;
            double r = i == 0 ? 0.0 : 2.3;
            Vec3 pillar = center.add(Math.cos(ang) * r, 0.0, Math.sin(ang) * r);
            for (double y = 0.2; y <= 5.8; y += 0.45) {
                level.sendParticles(CRIMSON_DUST, pillar.x, pillar.y + y, pillar.z, 2, 0.1, 0.04, 0.1, 0.0);
                if (((int) (y * 2)) % 2 == 0) {
                    level.sendParticles(PALE_ROSE_DUST, pillar.x, pillar.y + y, pillar.z, 1, 0.05, 0.04, 0.05, 0.0);
                }
            }
        }
        spawnCrimsonRing(level, center.add(0, 0.4, 0), 5.5, 44);
        level.sendParticles(VOID_BLACK_DUST, center.x, center.y + 1.2, center.z, 32, 2.2, 0.8, 2.2, 0.02);

        level.playSound(null, center.x, center.y, center.z, SoundEvents.GENERIC_EXPLODE,
                SoundSource.PLAYERS, 0.95F, 0.70F);
        level.playSound(null, center.x, center.y, center.z, SoundEvents.TRIDENT_THUNDER,
                SoundSource.PLAYERS, 0.75F, 0.65F);

        AABB area = new AABB(center, center).inflate(5.8, 4.0, 5.8);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area)) {
            if (target == player || !target.isAlive()) continue;
            double distSq = target.position().distanceToSqr(center);
            if (distSq > 30.25) continue; // 5.5 blocks radius

            CompoundTag td = target.getPersistentData();
            int marks = td.getLong(TAG_SENTENCE_EXPIRY) > now ? Math.min(3, td.getInt(TAG_SENTENCE_MARKS)) : 0;
            boolean epicenter = distSq <= 6.76; // 2.6 blocks inner sweetspot!

            float dmg = epicenter ? (7.0F + marks * 3.0F) : 5.5F;
            if (epicenter) {
                td.putInt(TAG_SENTENCE_MARKS, 0);
                applyStun(target, 32L); // 1.6s stun in epicenter
            } else {
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1));
            }
            target.getPersistentData().putLong(TAG_EROSION_UNTIL, now + 100L);
            target.invulnerableTime = 0;
            target.hurt(player.damageSources().indirectMagic(player, player), dmg);
            tryThresholdExecution(player, target);
        }
    }

    /**
     * Passive (4/4 Armor): Eye of Denial
     * When HP <= 40% (30s CD): +8 Absorption (6s), Speed II (3.5s), clears Slow/Wither/Weakness,
     * and blasts enemies away 5.5 blocks to create casting space.
     */
    public static void tryTriggerEyeOfDenial(ServerPlayer player) {
        if (!hasFullArmorSet(player) || !player.isAlive() || player.getHealth() > player.getMaxHealth() * 0.40F) {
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
        player.setAbsorptionAmount(Math.max(player.getAbsorptionAmount(), 4.0F));
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 50, 1, false, false));

        Vec3 pos = player.position();
        level.addFreshEntity(new CrimsonRiftEntity(level, pos.x, pos.y + 3.4, pos.z,
                3.6F, true, player.getYRot(), 24));
        spawnCrimsonRing(level, pos.add(0, 0.6, 0), 4.8, 32);
        level.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE,
                SoundSource.PLAYERS, 0.9F, 0.72F);

        player.displayClientMessage(Component.translatable("message.ronova.eye_denial"), true);
        syncHud(player);
    }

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
        td.putLong(TAG_EXECUTION_CD_UNTIL, now + 70L);

        Vec3 p = target.position().add(0, target.getBbHeight() * 0.5, 0);
        level.sendParticles(PALE_ROSE_DUST, p.x, p.y, p.z, 14, 0.3, 0.3, 0.3, 0.03);
        level.sendParticles(CRIMSON_DUST, p.x, p.y, p.z, 12, 0.25, 0.25, 0.25, 0.02);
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
        reduceCooldown(data, TAG_SKILL_CD_UNTIL, now, 100L);
        reduceCooldown(data, TAG_BURST_CD_UNTIL, now, 100L);
        reduceCooldown(data, TAG_RIFT_CD_UNTIL, now, 100L);

        Vec3 vp = victim.position().add(0, 0.8, 0);
        level.sendParticles(CRIMSON_DUST, vp.x, vp.y, vp.z, 16, 0.35, 0.4, 0.35, 0.04);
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

    public static void applySentenceMark(ServerPlayer player, ServerLevel level, LivingEntity target, int amount) {
        CompoundTag td = target.getPersistentData();
        long now = level.getGameTime();
        int marks = td.getLong(TAG_SENTENCE_EXPIRY) > now ? td.getInt(TAG_SENTENCE_MARKS) : 0;
        marks += amount;
        td.putLong(TAG_SENTENCE_EXPIRY, now + 160L);

        boolean stanceActive = player.getPersistentData().getLong(TAG_STANCE_UNTIL) > now;
        if (marks >= 3 && stanceActive) {
            td.putInt(TAG_SENTENCE_MARKS, 0);
            triggerDeathResonance(player, level, target);
        } else {
            td.putInt(TAG_SENTENCE_MARKS, Math.min(3, marks));
            level.sendParticles(CRIMSON_DUST, target.getX(), target.getY() + target.getBbHeight() * 0.65, target.getZ(),
                    5, 0.22, 0.22, 0.22, 0.01);
        }
    }

    private static void triggerDeathResonance(ServerPlayer player, ServerLevel level, LivingEntity target) {
        Vec3 pos = target.position().add(0, target.getBbHeight() * 0.5, 0);
        spawnCrimsonRing(level, pos, 2.3, 22);
        level.sendParticles(PALE_ROSE_DUST, pos.x, pos.y, pos.z, 14, 0.3, 0.3, 0.3, 0.03);
        level.playSound(null, target.blockPosition(), SoundEvents.GLASS_BREAK,
                SoundSource.PLAYERS, 0.9F, 0.68F);

        target.invulnerableTime = 0;
        target.hurt(player.damageSources().indirectMagic(player, player), 5.5F);
        applyStun(target, 11L); // 0.55s stun

        // Skillful mark detonation refunds 2s (40 ticks) on active cooldowns!
        long now = level.getGameTime();
        CompoundTag pdata = player.getPersistentData();
        reduceCooldown(pdata, TAG_SKILL_CD_UNTIL, now, 40L);
        reduceCooldown(pdata, TAG_RIFT_CD_UNTIL, now, 40L);
        reduceCooldown(pdata, TAG_BURST_CD_UNTIL, now, 40L);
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

        // Tick Eye Trap placed by Shift + P (0.5s activation delay)
        long trapExp = data.getLong(TAG_TRAP_EXP);
        if (trapExp > 0) {
            if (now >= trapExp) {
                data.remove(TAG_TRAP_EXP);
                data.remove("ronova_trap_ready_at");
            } else if (now >= data.getLong("ronova_trap_ready_at") && now % 2 == 0) {
                Vec3 tp = new Vec3(data.getDouble(TAG_TRAP_X), data.getDouble(TAG_TRAP_Y), data.getDouble(TAG_TRAP_Z));
                List<LivingEntity> victims = level.getEntitiesOfClass(LivingEntity.class,
                        new AABB(tp, tp).inflate(2.6, 2.0, 2.6),
                        e -> e != player && e.isAlive());
                if (!victims.isEmpty()) {
                    data.remove(TAG_TRAP_EXP);
                    data.remove("ronova_trap_ready_at");
                    spawnCrimsonRing(level, tp.add(0, 0.4, 0), 3.0, 26);
                    level.playSound(null, tp.x, tp.y, tp.z, SoundEvents.GENERIC_EXPLODE,
                            SoundSource.PLAYERS, 0.8F, 0.85F);
                    for (LivingEntity v : victims) {
                        v.invulnerableTime = 0;
                        v.hurt(player.damageSources().indirectMagic(player, player), 5.5F);
                        v.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 2));
                        applySentenceMark(player, level, v, 1);
                    }
                }
            }
        }

        if (now % 10 == 0 && hasFullArmorSet(player) && player.hasEffect(MobEffects.WITHER)) {
            player.removeEffect(MobEffects.WITHER);
        }

        if (player.getHealth() <= player.getMaxHealth() * 0.40F) {
            tryTriggerEyeOfDenial(player);
        }

        if (data.getLong(TAG_POWER_UNTIL) > now && now % 3 == 0) {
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
        float stanceSec = Math.max(0.0F, (data.getLong(TAG_STANCE_UNTIL) - now) / 20.0F);
        float powerSec = Math.max(0.0F, (data.getLong(TAG_POWER_UNTIL) - now) / 20.0F);
        int skillCd = (int) Math.max(0L, (data.getLong(TAG_SKILL_CD_UNTIL) - now + 19L) / 20L);
        int burstCd = (int) Math.max(0L, (data.getLong(TAG_BURST_CD_UNTIL) - now + 19L) / 20L);
        int riftCd = (int) Math.max(0L, (data.getLong(TAG_RIFT_CD_UNTIL) - now + 19L) / 20L);
        float stunSec = getOwnStunSec(player);

        ModMessages.sendToPlayer(new HudSyncPacket(
                fullSet, denialCd, stanceSec, powerSec, skillCd, burstCd, riftCd, stunSec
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
