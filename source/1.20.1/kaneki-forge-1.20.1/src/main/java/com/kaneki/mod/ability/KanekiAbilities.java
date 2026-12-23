package com.kaneki.mod.ability;

import com.kaneki.mod.entity.TrainingDummyEntity;
import com.kaneki.mod.epicfight.EpicFightAnimBridge;
import com.kaneki.mod.item.ModItems;
import com.kaneki.mod.network.HudSyncPacket;
import com.kaneki.mod.network.KaguneVisualSyncPacket;
import com.kaneki.mod.network.ModMessages;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public class KanekiAbilities {
    public static final String TAG_KAGUNE_ACTIVE = "kaneki_kagune_active";
    public static final String TAG_RC_CELLS = "kaneki_rc_cells";
    public static final String TAG_ENRAGED_UNTIL = "kaneki_enraged_until";
    public static final String TAG_TOGGLE_CD_UNTIL = "kaneki_toggle_cd_until";
    public static final String TAG_BASIC_CD_UNTIL = "kaneki_basic_cd_until";
    public static final String TAG_COMBO_STEP = "kaneki_combo_step";
    public static final String TAG_COMBO_EXP = "kaneki_combo_exp";

    // Kagune Leap (Hold-to-Aim -> Release for instant 100% Leap, RMB cancels)
    public static final String TAG_LEAP_CHARGES = "kaneki_leap_charges";
    public static final String TAG_LEAP_ACC = "kaneki_leap_recharge_acc";
    public static final String TAG_LEAP_CHAIN_UNTIL = "kaneki_leap_chain_until";
    public static final String TAG_LEAP_CHAIN_STEP = "kaneki_leap_chain_step";
    public static final String TAG_BONUS_LEAP_UNTIL = "kaneki_bonus_leap_until";
    public static final String TAG_MARK_UNLOCK_UNTIL = "kaneki_mark_unlock_until";
    public static final String TAG_TARGET_MARK_UNTIL = "kaneki_kagune_mark_until";
    public static final String TAG_LEAP_AIMING = "kaneki_leap_aiming";
    public static final double LEAP_AIM_RANGE = 15.0D;

    // Forever Entwined stacks (max 6, decay after 12s out of combat)
    public static final String TAG_ENTWINED_STACKS = "kaneki_entwined_stacks";
    public static final String TAG_ENTWINED_EXP_AT = "kaneki_entwined_exp_at";

    public static final String TAG_WHIP_CD_UNTIL = "kaneki_whip_cd_until";
    public static final String TAG_ENRAGED_CD_UNTIL = "kaneki_enraged_cd_until";
    public static final String TAG_PASSIVE_CD_UNTIL = "kaneki_passive_cd_until";
    public static final String TAG_LIFESTEAL_CD_UNTIL = "kaneki_lifesteal_cd_until";
    public static final String TAG_LAST_COMBAT_TICK = "kaneki_last_combat_tick";
    public static final String TAG_NO_FALL_UNTIL = "kaneki_nofall_until";
    public static final String TAG_HINT_CD_UNTIL = "kaneki_hint_cd_until";

    // Cross-mod stun tags
    public static final String TAG_STUN_UNTIL = "kaneki_stun_until";
    public static final String TAG_STUN_CHAIN_START = "kursach_stun_chain_start";
    public static final String TAG_STUN_IMMUNE_UNTIL = "kursach_stun_immune_until";

    // Allows our own tentacle physical damage inside ServerEvents.onLivingAttack while blocking vanilla/weapon hits
    public static final ThreadLocal<Boolean> ALLOW_TENTACLE_DAMAGE = ThreadLocal.withInitial(() -> false);

    private static final int MAX_RC = 100;
    private static final int ENRAGED_RC_COST = 60;
    private static final int TOGGLE_CD_TICKS = 30;            // 1.5s
    private static final int BASIC_ATK_CD_TICKS = 12;         // ~1.7 atk/s (11.5 dmg, 4.0m reach)
    private static final double LEAP_RECHARGE_TICKS = 200.0;  // 10.0s base per charge
    private static final int LEAP_CHAIN_WINDOW_TICKS = 50;    // 2.5s chain window
    private static final int LEAP_NO_FALL_TICKS = 50;         // 2.5s fall immunity
    private static final int WHIP_CD_TICKS = 14 * 20;         // 14s ("None Are Free")
    private static final int ENRAGED_CD_TICKS = 26 * 20;      // 26s ("Centipede")
    private static final int ENRAGED_DUR_TICKS = 8 * 20;      // 8s
    private static final int PASSIVE_CD_TICKS = 50 * 20;      // 50s
    private static final int ENTWINED_MAX_STACKS = 6;
    private static final int ENTWINED_EXPIRE_TICKS = 12 * 20; // 12s out of combat

    public static final DustParticleOptions RINKAKU_CRIMSON =
            new DustParticleOptions(new Vector3f(0.90F, 0.08F, 0.18F), 1.50F);
    public static final DustParticleOptions KAKUJA_SCARLET =
            new DustParticleOptions(new Vector3f(1.0F, 0.22F, 0.32F), 1.75F);
    public static final DustParticleOptions DARK_RC_DUST =
            new DustParticleOptions(new Vector3f(0.10F, 0.02F, 0.04F), 1.50F);

    public static boolean hasFullArmorSet(LivingEntity entity) {
        return entity.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.KANEKI_HELMET.get())
                && entity.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.KANEKI_CHESTPLATE.get())
                && entity.getItemBySlot(EquipmentSlot.LEGS).is(ModItems.KANEKI_LEGGINGS.get())
                && entity.getItemBySlot(EquipmentSlot.FEET).is(ModItems.KANEKI_BOOTS.get());
    }

    public static int countKanekiArmorPieces(LivingEntity entity) {
        int c = 0;
        if (entity.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.KANEKI_HELMET.get())) c++;
        if (entity.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.KANEKI_CHESTPLATE.get())) c++;
        if (entity.getItemBySlot(EquipmentSlot.LEGS).is(ModItems.KANEKI_LEGGINGS.get())) c++;
        if (entity.getItemBySlot(EquipmentSlot.FEET).is(ModItems.KANEKI_BOOTS.get())) c++;
        return c;
    }

    public static boolean isKaguneActive(Player player) {
        return hasFullArmorSet(player) && player.getPersistentData().getBoolean(TAG_KAGUNE_ACTIVE);
    }

    public static boolean isEmptyHandKaguneMode(Player player) {
        return isKaguneActive(player);
    }

    public static boolean isKakujaActive(Player player) {
        return isEnragedActive(player);
    }

    public static boolean isEnragedActive(Player player) {
        return hasFullArmorSet(player) && player.level().getGameTime() < player.getPersistentData().getLong(TAG_ENRAGED_UNTIL);
    }

    public static boolean isFallImmune(ServerPlayer player) {
        return player.level().getGameTime() < player.getPersistentData().getLong(TAG_NO_FALL_UNTIL);
    }

    public static int getRcCells(Player player) {
        return Math.min(MAX_RC, Math.max(0, player.getPersistentData().getInt(TAG_RC_CELLS)));
    }

    public static void addRcCells(Player player, int amount) {
        int next = Math.min(MAX_RC, Math.max(0, getRcCells(player) + amount));
        player.getPersistentData().putInt(TAG_RC_CELLS, next);
    }

    public static void markCombat(Player player) {
        player.getPersistentData().putLong(TAG_LAST_COMBAT_TICK, player.level().getGameTime());
    }

    public static void notifyEmptyHandRequired(ServerPlayer player) {
        long now = player.level().getGameTime();
        CompoundTag data = player.getPersistentData();
        if (now >= data.getLong(TAG_HINT_CD_UNTIL)) {
            data.putLong(TAG_HINT_CD_UNTIL, now + 50L);
            player.displayClientMessage(Component.translatable("message.kaneki.use_empty_hand"), true);
        }
    }

    private static int getMaxLeapCharges(ServerPlayer player, long now) {
        CompoundTag data = player.getPersistentData();
        boolean bonusActive = isEnragedActive(player) || now < data.getLong(TAG_BONUS_LEAP_UNTIL);
        return bonusActive ? 3 : 2;
    }

    private static int getLeapCharges(ServerPlayer player, long now) {
        CompoundTag data = player.getPersistentData();
        if (!data.contains(TAG_LEAP_CHARGES)) {
            data.putInt(TAG_LEAP_CHARGES, 2);
        }
        int maxC = getMaxLeapCharges(player, now);
        return Mth.clamp(data.getInt(TAG_LEAP_CHARGES), 0, maxC);
    }

    private static void grantEntwinedStack(ServerPlayer player, long now) {
        CompoundTag data = player.getPersistentData();
        int cur = Math.min(ENTWINED_MAX_STACKS, data.getInt(TAG_ENTWINED_STACKS) + 1);
        data.putInt(TAG_ENTWINED_STACKS, cur);
        data.putLong(TAG_ENTWINED_EXP_AT, now + ENTWINED_EXPIRE_TICKS);
    }

    /**
     * R Skill: Toggle Rinkaku Kagune (requires 4/4 Kaneki armor, 1.5s CD).
     * Triggers DEPLOY / RETRACT 3D tentacle animations.
     */
    public static void toggleKagune(ServerPlayer player) {
        if (isStunned(player)) return;
        if (!hasFullArmorSet(player)) {
            player.displayClientMessage(Component.translatable("message.kaneki.need_gear"), true);
            return;
        }
        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        CompoundTag data = player.getPersistentData();
        if (now < data.getLong(TAG_TOGGLE_CD_UNTIL)) {
            return;
        }
        data.putLong(TAG_TOGGLE_CD_UNTIL, now + TOGGLE_CD_TICKS); // 1.5s CD

        boolean next = !data.getBoolean(TAG_KAGUNE_ACTIVE);
        data.putBoolean(TAG_KAGUNE_ACTIVE, next);
        if (!data.contains(TAG_LEAP_CHARGES)) {
            data.putInt(TAG_LEAP_CHARGES, 2);
        }

        Vec3 p = player.position().add(0, 1.0, 0);
        if (next) {
            level.sendParticles(RINKAKU_CRIMSON, p.x, p.y, p.z, 22, 0.5, 0.5, 0.5, 0.03);
            level.sendParticles(DARK_RC_DUST, p.x, p.y, p.z, 14, 0.45, 0.45, 0.45, 0.02);
            level.playSound(null, player.blockPosition(), SoundEvents.WITHER_SHOOT, SoundSource.PLAYERS, 0.45F, 1.45F);
            player.displayClientMessage(Component.translatable("message.kaneki.kagune_on"), true);
            syncVisuals(player, KaguneAnimState.DEPLOY, 13);
        } else {
            data.remove(TAG_ENRAGED_UNTIL);
            level.sendParticles(DARK_RC_DUST, p.x, p.y, p.z, 12, 0.35, 0.35, 0.35, 0.01);
            level.playSound(null, player.blockPosition(), SoundEvents.ARMOR_EQUIP_LEATHER, SoundSource.PLAYERS, 0.8F, 0.7F);
            player.displayClientMessage(Component.translatable("message.kaneki.kagune_off"), true);
            syncVisuals(player, KaguneAnimState.RETRACT, 10);
        }

        syncHud(player);
    }

    /**
     * LMB Empty Hand (4/4 + Active Kagune):
     * 4-hit combo (11.5 dmg phys with 22% armor_negation, 1.7 spd, 4.0m reach, max_strikes 3, impact 2.6).
     * "Hex: Nothing But Misery": every 3rd strong LMB hit on a target deals +3.0 magic dmg & Slowness I (2.0s), 4s target CD.
     */
    public static void performBasicTentacleStrike(ServerPlayer player) {
        if (isStunned(player) || !isEmptyHandKaguneMode(player)) {
            return;
        }
        if (!player.getMainHandItem().isEmpty()) {
            notifyEmptyHandRequired(player);
            return;
        }

        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        CompoundTag data = player.getPersistentData();
        if (now < data.getLong(TAG_BASIC_CD_UNTIL)) {
            return;
        }
        data.putLong(TAG_BASIC_CD_UNTIL, now + BASIC_ATK_CD_TICKS);
        markCombat(player);

        int step = (now < data.getLong(TAG_COMBO_EXP)) ? (data.getInt(TAG_COMBO_STEP) % 4) : 0;
        data.putInt(TAG_COMBO_STEP, (step + 1) % 4);
        data.putLong(TAG_COMBO_EXP, now + 50L);

        KaguneAnimState animState = switch (step) {
            case 0 -> KaguneAnimState.LMB_COMBO_1;
            case 1 -> KaguneAnimState.LMB_COMBO_2;
            case 2 -> KaguneAnimState.LMB_COMBO_3;
            default -> KaguneAnimState.LMB_COMBO_4;
        };
        int animTicks = (step == 3) ? 10 : 9;

        player.swing(InteractionHand.MAIN_HAND, true);
        EpicFightAnimBridge.playCombatAnimation(player, animState);

        boolean enraged = isEnragedActive(player);
        float mult = enraged ? 1.20F : 1.0F;
        float totalDmg = 9.8F * mult;
        // 85% physical + 15% magic split
        float physDmg = totalDmg * 0.85F;
        float pierceDmg = totalDmg * 0.15F;

        double maxReach = enraged ? 3.8D : 3.4D;
        double closeProximity = enraged ? 1.9D : 1.7D;

        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();

        spawnTentacleSlashTrail(level, eye, look, step, enraged);
        level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP,
                SoundSource.PLAYERS, 0.95F, step == 3 ? 0.72F : (step == 2 ? 0.85F : 1.12F));

        List<LivingEntity> candidates = level.getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(4.1),
                e -> e != player && e.isAlive() && (!(e instanceof ArmorStand) || e instanceof TrainingDummyEntity));

        List<LivingEntity> struck = candidates.stream()
                .filter(e -> {
                    Vec3 center = e.position().add(0, e.getBbHeight() * 0.5, 0);
                    Vec3 to = center.subtract(eye);
                    double dist = to.length();
                    if (dist > maxReach) return false;
                    double dot = dist > 0.001 ? to.normalize().dot(look) : 1.0;
                    return dist <= closeProximity || dot > 0.35D;
                })
                .sorted(Comparator.comparingDouble(e -> e.distanceToSqr(player)))
                .limit(3) // max_strikes: 3
                .toList();

        if (!struck.isEmpty()) {
            addRcCells(player, 6);
            triggerTentacleLifesteal(player, now, enraged);

            String atkKey = "kaneki_misery_hits_" + player.getUUID();
            String cdKey = "kaneki_misery_cd_" + player.getUUID();

            for (LivingEntity target : struck) {
                dealTentacleHit(player, target, physDmg, pierceDmg);

                // Hex: Nothing But Misery (every 3rd strong LMB hit on target -> +3.0 magic + Slowness I 2.0s, 4s target CD)
                CompoundTag tData = target.getPersistentData();
                if (now >= tData.getLong(cdKey)) {
                    int hCount = tData.getInt(atkKey) + 1;
                    if (hCount >= 3) {
                        tData.putInt(atkKey, 0);
                        tData.putLong(cdKey, now + 80L); // 4s CD on target
                        target.invulnerableTime = 0;
                        target.hurt(player.damageSources().indirectMagic(player, player), 3.0F);
                        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 0));
                        Vec3 mp = target.position().add(0, target.getBbHeight() * 0.65, 0);
                        level.sendParticles(KAKUJA_SCARLET, mp.x, mp.y, mp.z, 16, 0.35, 0.35, 0.35, 0.05);
                        level.sendParticles(DARK_RC_DUST, mp.x, mp.y, mp.z, 10, 0.25, 0.25, 0.25, 0.02);
                        level.playSound(null, target.blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 0.6F, 1.35F);
                    } else {
                        tData.putInt(atkKey, hCount);
                    }
                }

                // Impact 2.6 stagger / knockback
                Vec3 push = target.position().subtract(player.position());
                Vec3 horiz = new Vec3(push.x, 0.0, push.z);
                horiz = horiz.lengthSqr() < 0.001 ? look : horiz.normalize();
                target.setDeltaMovement(horiz.scale(0.42).add(0.0, 0.14, 0.0));
                target.hurtMarked = true;

                Vec3 tp = target.position().add(0, target.getBbHeight() * 0.55, 0);
                level.sendParticles(ParticleTypes.SWEEP_ATTACK, tp.x, tp.y, tp.z, 1, 0, 0, 0, 0);
                level.sendParticles(enraged ? KAKUJA_SCARLET : RINKAKU_CRIMSON, tp.x, tp.y, tp.z, 14, 0.30, 0.30, 0.30, 0.04);
                level.sendParticles(DARK_RC_DUST, tp.x, tp.y, tp.z, 9, 0.22, 0.22, 0.22, 0.02);
            }
        }

        syncVisuals(player, animState, animTicks);
        syncHud(player);
    }

    public record AimResult(Vec3 targetPos, HitResult.Type hitType, LivingEntity enemyHit) {}

    public static AimResult resolveAimTarget(net.minecraft.world.level.Level level, Player player, double maxRange) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        Vec3 rayEnd = eye.add(look.scale(maxRange));

        HitResult blockClip = level.clip(new ClipContext(
                eye, rayEnd, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        double bestDist = blockClip.getType() == HitResult.Type.BLOCK
                ? eye.distanceTo(blockClip.getLocation())
                : maxRange;
        Vec3 bestPos = blockClip.getType() == HitResult.Type.BLOCK ? blockClip.getLocation() : rayEnd;
        HitResult.Type hitType = blockClip.getType();
        LivingEntity bestEnemy = null;

        AABB searchBox = new AABB(eye, eye.add(look.scale(bestDist))).inflate(1.35D);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, searchBox)) {
            if (e == player || !e.isAlive() || (e instanceof ArmorStand && !(e instanceof TrainingDummyEntity))) {
                continue;
            }
            AABB bb = e.getBoundingBox().inflate(0.55D);
            Optional<Vec3> opt = bb.clip(eye, eye.add(look.scale(bestDist + 0.35D)));
            if (opt.isPresent()) {
                double d = eye.distanceTo(opt.get());
                if (d < bestDist + 0.15D) {
                    bestDist = d;
                    bestPos = e.position().add(0.0D, e.getBbHeight() * 0.5D, 0.0D);
                    bestEnemy = e;
                    hitType = HitResult.Type.ENTITY;
                }
            }
        }
        return new AimResult(bestPos, hitType, bestEnemy);
    }

    /**
     * E Skill / RMB Empty Hand: Hold to Aim (no slowness, live crimson trajectory) -> Release to Leap at 100% power.
     */
    public static void startLeapAim(ServerPlayer player) {
        if (isStunned(player) || !canCastKaguneSkills(player)) {
            return;
        }
        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        if (getLeapCharges(player, now) <= 0) {
            return;
        }
        CompoundTag data = player.getPersistentData();
        data.putBoolean(TAG_LEAP_AIMING, true);
        AimResult aim = resolveAimTarget(level, player, LEAP_AIM_RANGE);
        syncVisualsWithTarget(player, KaguneAnimState.LEAP_AIM, 0, aim.targetPos());
        syncHud(player);
    }

    public static void cancelLeapAim(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        if (!data.getBoolean(TAG_LEAP_AIMING)) {
            return;
        }
        data.putBoolean(TAG_LEAP_AIMING, false);
        EpicFightAnimBridge.stopLeapCharge(player);
        syncVisuals(player);
        syncHud(player);
    }

    public static void releaseLeapAim(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        data.putBoolean(TAG_LEAP_AIMING, false);
        if (isStunned(player) || !canCastKaguneSkills(player)) {
            syncVisuals(player);
            syncHud(player);
            return;
        }
        activateKaguneLeap(player);
    }

    public static void activateKaguneLeap(ServerPlayer player) {
        if (isStunned(player) || !canCastKaguneSkills(player)) {
            return;
        }
        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        CompoundTag data = player.getPersistentData();

        int charges = getLeapCharges(player, now);
        if (charges <= 0) {
            syncVisuals(player);
            syncHud(player);
            return;
        }

        boolean inChain = now <= data.getLong(TAG_LEAP_CHAIN_UNTIL);
        int chainStep = inChain ? (data.getInt(TAG_LEAP_CHAIN_STEP) + 1) : 1;

        AimResult aim = resolveAimTarget(level, player, LEAP_AIM_RANGE);

        // On 2nd or 3rd leap in chain, execute Chain Grab if enemy targeted & traveled >= 4.5 blocks
        if (chainStep >= 2 && aim.enemyHit() != null) {
            Vec3 prevStart = new Vec3(data.getDouble("kaneki_grapple_start_x"),
                    data.getDouble("kaneki_grapple_start_y"),
                    data.getDouble("kaneki_grapple_start_z"));
            boolean movedEnough = data.getBoolean("kaneki_grapple_has_start")
                    && player.position().distanceTo(prevStart) >= 4.5D;
            LivingEntity grabTarget = aim.enemyHit();
            if (movedEnough && now >= grabTarget.getPersistentData().getLong(TAG_TARGET_MARK_UNTIL)) {
                performLeapGrabAttack(player, level, data, now, charges, chainStep, grabTarget);
                return;
            }
            if (!movedEnough) {
                player.displayClientMessage(Component.translatable("message.kaneki.need_leap_distance"), true);
            } else {
                player.displayClientMessage(Component.translatable("message.kaneki.already_marked"), true);
            }
        }

        // Record start position before leap for >= 4.5m travel validation
        data.putBoolean("kaneki_grapple_has_start", true);
        data.putDouble("kaneki_grapple_start_x", player.getX());
        data.putDouble("kaneki_grapple_start_y", player.getY());
        data.putDouble("kaneki_grapple_start_z", player.getZ());

        data.putInt(TAG_LEAP_CHARGES, charges - 1);
        data.putLong(TAG_LEAP_CHAIN_UNTIL, now + LEAP_CHAIN_WINDOW_TICKS);
        data.putInt(TAG_LEAP_CHAIN_STEP, chainStep);
        data.putLong(TAG_NO_FALL_UNTIL, now + LEAP_NO_FALL_TICKS);
        markCombat(player);

        Vec3 dest = aim.targetPos();
        Vec3 origin = player.position().add(0, 0.45, 0);
        Vec3 pullDir = dest.subtract(origin);
        double dist = Math.max(1.0, pullDir.length());
        Vec3 dirNorm = pullDir.normalize();
        double speed = Mth.clamp(1.18 + dist * 0.085, 1.30, 2.25);
        double vy = dirNorm.y * speed + Math.min(0.42, 0.16 + dist * 0.016);

        player.setDeltaMovement(dirNorm.x * speed, vy, dirNorm.z * speed);
        player.hurtMarked = true;
        player.fallDistance = 0.0F;

        EpicFightAnimBridge.playCombatAnimation(player, KaguneAnimState.LEAP_GRAPPLE);

        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        spawnLineParticles(level, eye.add(look.scale(0.5)), dest, isEnragedActive(player));
        spawnCrimsonRing(level, player.position().add(0, 0.4, 0), 1.6, 18, isEnragedActive(player));
        level.playSound(null, player.blockPosition(), SoundEvents.WITHER_SHOOT, SoundSource.PLAYERS, 0.65F, 1.35F);
        level.playSound(null, player.blockPosition(), SoundEvents.CHAIN_PLACE, SoundSource.PLAYERS, 0.85F, 1.15F);

        syncVisualsWithTarget(player, KaguneAnimState.LEAP_GRAPPLE, 14, dest);
        syncHud(player);
    }

    private static LivingEntity findGrabTargetAlongRay(ServerLevel level, ServerPlayer player, Vec3 eye, Vec3 look, double limitDist, long now) {
        Vec3 rayEnd = eye.add(look.scale(limitDist));
        AABB searchBox = new AABB(eye, rayEnd).inflate(1.5D);
        LivingEntity best = null;
        double bestDist = limitDist;

        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, searchBox)) {
            if (e == player || !e.isAlive() || (e instanceof ArmorStand && !(e instanceof TrainingDummyEntity))) {
                continue;
            }
            AABB bb = e.getBoundingBox().inflate(0.55D);
            Optional<Vec3> opt = bb.clip(eye, rayEnd);
            if (opt.isPresent()) {
                double d = eye.distanceTo(opt.get());
                if (d < bestDist) {
                    bestDist = d;
                    best = e;
                }
            }
        }
        return best;
    }

    private static void performLeapGrabAttack(ServerPlayer player, ServerLevel level, CompoundTag data, long now,
                                              int charges, int chainStep, LivingEntity target) {
        Vec3 start = player.position();
        Vec3 toTarget = target.position().subtract(start);
        Vec3 horiz = new Vec3(toTarget.x, 0.0, toTarget.z);
        horiz = horiz.lengthSqr() < 0.001 ? player.getLookAngle() : horiz.normalize();

        double dist = toTarget.length();
        Vec3 dest = target.position().subtract(horiz.scale(Math.min(1.4, dist * 0.5)));
        if (level.noCollision(player, player.getBoundingBox().move(dest.subtract(start)))) {
            player.teleportTo(dest.x, target.getY() + 0.05, dest.z);
        } else {
            player.setDeltaMovement(horiz.scale(1.65).add(0.0, 0.22, 0.0));
            player.hurtMarked = true;
        }
        player.fallDistance = 0.0F;

        boolean enraged = isEnragedActive(player);
        float mult = enraged ? 1.20F : 1.0F;
        if (target instanceof Player tp && tp.isBlocking()) {
            tp.disableShield(true);
        }
        dealTentacleHit(player, target, 6.5F * mult, 3.5F * mult);

        // Deep Wound (Wither I, 4s) + Kagune Mark (10s)
        target.addEffect(new MobEffectInstance(MobEffects.WITHER, 80, 0));
        target.getPersistentData().putLong(TAG_TARGET_MARK_UNTIL, now + 200L);

        // Grant +15 RC, Forever Entwined stack, Lifesteal, Enraged unlock (10s) & bonus 3rd leap charge!
        addRcCells(player, 15);
        grantEntwinedStack(player, now);
        triggerTentacleLifesteal(player, now, enraged);
        data.putLong(TAG_MARK_UNLOCK_UNTIL, now + 200L);
        data.putLong(TAG_BONUS_LEAP_UNTIL, now + 200L);

        int remaining = Math.max(0, charges - 1);
        int nextCharges = Math.min(3, remaining + 1); // Bonus 3rd leap charge reward!
        data.putInt(TAG_LEAP_CHARGES, nextCharges);
        data.putLong(TAG_LEAP_CHAIN_UNTIL, now + LEAP_CHAIN_WINDOW_TICKS);
        data.putInt(TAG_LEAP_CHAIN_STEP, chainStep);
        data.putLong(TAG_NO_FALL_UNTIL, now + LEAP_NO_FALL_TICKS);
        markCombat(player);

        EpicFightAnimBridge.playCombatAnimation(player, KaguneAnimState.LEAP_GRAB_ATTACK);

        Vec3 targetCenter = target.position().add(0, target.getBbHeight() * 0.55, 0);
        spawnLineParticles(level, player.getEyePosition(), targetCenter, true);
        spawnCrimsonRing(level, targetCenter, 1.8, 22, true);
        level.playSound(null, target.blockPosition(), SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 1.0F, 0.72F);
        level.playSound(null, target.blockPosition(), SoundEvents.TRIDENT_THROW, SoundSource.PLAYERS, 0.9F, 1.25F);
        player.displayClientMessage(Component.translatable("message.kaneki.grab_attack"), true);

        syncVisualsWithTarget(player, KaguneAnimState.LEAP_GRAB_ATTACK, 15, targetCenter);
        syncHud(player);
    }

    /**
     * H Skill (14s CD): "None Are Free" (Свободных нет)
     * 5.5 block cone sweep: 6.0 phys + 3.0 magic (+20% in Enraged),
     * pulls target closer, applies 1.1s (22 ticks) stun + Slowness II (2.0s), +12 RC, Forever Entwined stack.
     */
    public static void activateNoneAreFree(ServerPlayer player) {
        if (isStunned(player) || !canCastKaguneSkills(player)) {
            return;
        }
        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        CompoundTag data = player.getPersistentData();
        if (now < data.getLong(TAG_WHIP_CD_UNTIL)) {
            return;
        }

        data.putLong(TAG_WHIP_CD_UNTIL, now + WHIP_CD_TICKS);
        markCombat(player);

        EpicFightAnimBridge.playCombatAnimation(player, KaguneAnimState.WHIP_SWEEP);

        boolean enraged = isEnragedActive(player);
        float mult = enraged ? 1.20F : 1.0F;
        float physDmg = 6.0F * mult;
        float magDmg = 3.0F * mult;

        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        spawnConeWhipParticles(level, eye, look, 5.5, enraged);
        level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.0F, 0.65F);
        level.playSound(null, player.blockPosition(), SoundEvents.WITHER_SHOOT, SoundSource.PLAYERS, 0.45F, 0.72F);

        int hits = 0;
        AABB area = player.getBoundingBox().inflate(5.6, 2.8, 5.6);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area)) {
            if (target == player || (target instanceof ArmorStand && !(target instanceof TrainingDummyEntity)) || !target.isAlive()) continue;
            Vec3 toTarget = target.position().subtract(player.position());
            double dist = toTarget.length();
            double dot = dist > 0.001 ? toTarget.normalize().dot(look) : 1.0;
            if (dist > 5.5D || (dist > 2.6D && dot < 0.15D)) continue;

            if (target instanceof Player tp && tp.isBlocking()) {
                tp.disableShield(true);
            }
            dealTentacleHit(player, target, physDmg, magDmg);

            applyStun(target, 22L); // 1.1s (22 ticks) stun
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1)); // Slowness II (2.0s)

            Vec3 delta = player.position().subtract(target.position());
            Vec3 horiz = new Vec3(delta.x, 0.0, delta.z);
            horiz = horiz.lengthSqr() < 0.001 ? Vec3.ZERO : horiz.normalize();
            double pullStrength = Math.min(0.68, Math.max(0.20, (dist - 1.6) * 0.25));
            target.setDeltaMovement(horiz.scale(pullStrength).add(0.0, 0.18, 0.0));
            target.hurtMarked = true;
            hits++;
        }

        if (hits > 0) {
            addRcCells(player, 12);
            grantEntwinedStack(player, now);
            triggerTentacleLifesteal(player, now, enraged);
        }

        player.displayClientMessage(Component.translatable("message.kaneki.slam"), true);
        syncVisuals(player, KaguneAnimState.WHIP_SWEEP, 15);
        syncHud(player);
    }

    /**
     * Q Ultimate / Shift+RMB (26s CD | >= 60 RC OR active Kagune Mark): "Enraged Mode: Centipede"
     * Usable while stunned (cleanses stuns & negative effects).
     * 5.0m burst for 8.0 magic dmg with ENRAGED_TRANSFORM animation.
     * For 8s (ENRAGED_IDLE): 3rd Leap charge, Speed II, +20% kagune damage, +1.3 HP lifesteal (1.0s ICD),
     * +10% incoming damage (effective DR drops -20% -> -10%).
     */
    public static void activateEnragedMode(ServerPlayer player) {
        if (!hasFullArmorSet(player)) {
            player.displayClientMessage(Component.translatable("message.kaneki.need_gear"), true);
            return;
        }
        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        CompoundTag data = player.getPersistentData();
        if (now < data.getLong(TAG_ENRAGED_CD_UNTIL)) {
            return;
        }

        int rc = getRcCells(player);
        boolean hasMarkUnlock = now < data.getLong(TAG_MARK_UNLOCK_UNTIL);
        if (rc < ENRAGED_RC_COST && !hasMarkUnlock) {
            player.displayClientMessage(Component.translatable("message.kaneki.need_rc"), true);
            return;
        }

        if (rc >= ENRAGED_RC_COST) {
            data.putInt(TAG_RC_CELLS, rc - ENRAGED_RC_COST);
        } else {
            data.remove(TAG_MARK_UNLOCK_UNTIL);
        }

        data.putLong(TAG_ENRAGED_CD_UNTIL, now + ENRAGED_CD_TICKS);
        data.putLong(TAG_ENRAGED_UNTIL, now + ENRAGED_DUR_TICKS);
        data.putLong(TAG_BONUS_LEAP_UNTIL, Math.max(data.getLong(TAG_BONUS_LEAP_UNTIL), now + ENRAGED_DUR_TICKS));
        data.putBoolean(TAG_KAGUNE_ACTIVE, true);
        int curCharges = getLeapCharges(player, now);
        data.putInt(TAG_LEAP_CHARGES, Math.min(3, curCharges + 1));
        markCombat(player);

        clearNegativeEffectsAndStuns(player);
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, ENRAGED_DUR_TICKS, 1, false, false));

        EpicFightAnimBridge.playCombatAnimation(player, KaguneAnimState.ENRAGED_TRANSFORM);

        Vec3 c = player.position().add(0, 1.0, 0);
        level.sendParticles(ParticleTypes.FLASH, c.x, c.y + 0.4, c.z, 2, 0.2, 0.2, 0.2, 0);
        spawnCrimsonRing(level, c, 2.8, 28, true);
        spawnCrimsonRing(level, c.add(0, 0.4, 0), 5.0, 40, true);
        level.playSound(null, player.blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.PLAYERS, 0.65F, 1.35F);
        level.playSound(null, player.blockPosition(), SoundEvents.TRIDENT_THUNDER, SoundSource.PLAYERS, 0.7F, 0.75F);

        int hits = 0;
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(5.2, 3.0, 5.2))) {
            if (target == player || (target instanceof ArmorStand && !(target instanceof TrainingDummyEntity)) || !target.isAlive()) continue;
            if (target.distanceTo(player) <= 5.2F) {
                target.invulnerableTime = 0;
                target.hurt(player.damageSources().indirectMagic(player, player), 8.0F);
                hits++;
            }
        }
        if (hits > 0) {
            grantEntwinedStack(player, now);
        }

        player.displayClientMessage(Component.translatable("message.kaneki.kakuja_activated"), true);
        syncVisuals(player, KaguneAnimState.ENRAGED_TRANSFORM, 17);
        syncHud(player);
    }

    /**
     * Full 4/4 Armor Passive ("Ghoul Regeneration"):
     * - On kagune hit: +0.8 HP (1.2s ICD), or +1.3 HP (1.0s ICD) in Enraged Mode.
     * - At <= 35% HP (50s CD): cleanses stuns & slownesses, heals +3.0 HP, grants +25 RC,
     *   and knocks enemies back 3.5 blocks (NO damage and NO shield) with PASSIVE_BURST 360 animation.
     */
    public static void tryTriggerGhoulRegenPassive(ServerPlayer player) {
        if (!hasFullArmorSet(player) || !player.isAlive() || player.getHealth() > player.getMaxHealth() * 0.35F) {
            return;
        }
        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        CompoundTag data = player.getPersistentData();
        if (now < data.getLong(TAG_PASSIVE_CD_UNTIL)) {
            return;
        }

        data.putLong(TAG_PASSIVE_CD_UNTIL, now + PASSIVE_CD_TICKS);
        clearStunsAndSlows(player);
        player.heal(3.0F);
        addRcCells(player, 25);
        markCombat(player);

        EpicFightAnimBridge.playCombatAnimation(player, KaguneAnimState.PASSIVE_BURST);

        Vec3 c = player.position();
        spawnCrimsonRing(level, c.add(0, 0.5, 0), 3.5, 26, true);
        level.playSound(null, player.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.70F, 1.15F);

        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(3.6))) {
            if (target == player || !target.isAlive() || target.distanceTo(player) > 3.7F) continue;
            Vec3 push = target.position().subtract(c);
            Vec3 horiz = new Vec3(push.x, 0.0, push.z);
            horiz = horiz.lengthSqr() < 0.001 ? new Vec3(1.0, 0.0, 0.0) : horiz.normalize();
            target.setDeltaMovement(horiz.scale(1.15).add(0.0, 0.32, 0.0));
            target.hurtMarked = true;
        }

        player.displayClientMessage(Component.translatable("message.kaneki.ghoul_regen"), true);
        syncVisuals(player, KaguneAnimState.PASSIVE_BURST, 14);
        syncHud(player);
    }

    private static void dealTentacleHit(ServerPlayer player, LivingEntity target, float physDmg, float magDmg) {
        ALLOW_TENTACLE_DAMAGE.set(true);
        try {
            target.invulnerableTime = 0;
            target.hurt(player.damageSources().playerAttack(player), physDmg);
            target.invulnerableTime = 0;
            target.hurt(player.damageSources().indirectMagic(player, player), magDmg);
        } finally {
            ALLOW_TENTACLE_DAMAGE.set(false);
        }
    }

    private static void triggerTentacleLifesteal(ServerPlayer player, long now, boolean enraged) {
        CompoundTag data = player.getPersistentData();
        long cd = enraged ? 20L : 24L; // 1.0s ICD in Enraged, 1.2s ICD normal
        if (now >= data.getLong(TAG_LIFESTEAL_CD_UNTIL)) {
            data.putLong(TAG_LIFESTEAL_CD_UNTIL, now + cd);
            player.heal(enraged ? 1.3F : 0.8F);
        }
    }

    private static boolean canCastKaguneSkills(ServerPlayer player) {
        if (!hasFullArmorSet(player)) {
            player.displayClientMessage(Component.translatable("message.kaneki.need_gear"), true);
            return false;
        }
        if (!isKaguneActive(player)) {
            player.displayClientMessage(Component.translatable("message.kaneki.need_kagune"), true);
            return false;
        }
        return true;
    }

    public static void onPlayerTick(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        CompoundTag data = player.getPersistentData();

        boolean fullSet = hasFullArmorSet(player);
        boolean active = isKaguneActive(player);
        boolean enraged = isEnragedActive(player);

        if (!fullSet && data.getBoolean(TAG_KAGUNE_ACTIVE)) {
            data.putBoolean(TAG_KAGUNE_ACTIVE, false);
            data.remove(TAG_ENRAGED_UNTIL);
            active = false;
            enraged = false;
            syncVisuals(player, KaguneAnimState.RETRACT, 10);
        }

        boolean wasEnraged = data.getBoolean("kaneki_was_enraged");
        if (enraged != wasEnraged) {
            data.putBoolean("kaneki_was_enraged", enraged);
            syncVisuals(player, enraged ? KaguneAnimState.ENRAGED_IDLE : (active ? KaguneAnimState.IDLE : KaguneAnimState.RETRACTED), 0);
        }

        // Expire Forever Entwined stacks after 12s out of combat
        int stacks = data.getInt(TAG_ENTWINED_STACKS);
        if (stacks > 0 && now >= data.getLong(TAG_ENTWINED_EXP_AT)) {
            data.putInt(TAG_ENTWINED_STACKS, 0);
            stacks = 0;
        }

        // Tick Kagune Leap charge regeneration (+3% speed per Forever Entwined stack, max +18%)
        int maxCharges = getMaxLeapCharges(player, now);
        int curCharges = getLeapCharges(player, now);
        if (curCharges > maxCharges) {
            data.putInt(TAG_LEAP_CHARGES, maxCharges);
        } else if (curCharges < maxCharges) {
            double rate = 1.0 + 0.03 * Math.min(ENTWINED_MAX_STACKS, stacks);
            double acc = data.getDouble(TAG_LEAP_ACC) + rate;
            if (acc >= LEAP_RECHARGE_TICKS) {
                acc -= LEAP_RECHARGE_TICKS;
                data.putInt(TAG_LEAP_CHARGES, Math.min(maxCharges, curCharges + 1));
                if (curCharges + 1 >= maxCharges) {
                    acc = 0.0;
                }
            }
            data.putDouble(TAG_LEAP_ACC, acc);
        } else if (data.getDouble(TAG_LEAP_ACC) > 0.0) {
            data.putDouble(TAG_LEAP_ACC, 0.0);
        }

        // Speed I (+10%) while 4/4 + active Kagune (Speed II applied for Enraged)
        if (now % 20 == 0 && active && !enraged) {
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 30, 0, false, false));
        }

        // Slow RC cell decay when out of combat (>6s idle) and not Enraged
        if (now % 20 == 0 && !enraged && getRcCells(player) > 0) {
            long lastCombat = data.getLong(TAG_LAST_COMBAT_TICK);
            if (now - lastCombat > 120L) {
                addRcCells(player, -1);
            }
        }

        // Centipede ambient dark-crimson aura particles
        if (enraged && now % 3 == 0) {
            Vec3 p = player.position().add(0, 1.0, 0);
            level.sendParticles(KAKUJA_SCARLET, p.x, p.y, p.z, 2, 0.5, 0.55, 0.5, 0.0);
            level.sendParticles(DARK_RC_DUST, p.x, p.y, p.z, 3, 0.5, 0.55, 0.5, 0.0);
        }

        if (player.getHealth() <= player.getMaxHealth() * 0.35F) {
            tryTriggerGhoulRegenPassive(player);
        }

        boolean stunnedNow = getRemainingStunSec(player) > 0.0F;
        boolean wasStunned = data.getBoolean("kaneki_was_stunned");
        if (stunnedNow) {
            data.putBoolean("kaneki_was_stunned", true);
        } else if (wasStunned) {
            data.putBoolean("kaneki_was_stunned", false);
        }

        // Active Hold-to-Aim tracking (zero slowness; cancels automatically if stunned/unequipped/0 charges)
        boolean leapAiming = data.getBoolean(TAG_LEAP_AIMING);
        if (leapAiming) {
            if (isStunned(player) || !active || !fullSet || getLeapCharges(player, now) <= 0) {
                data.putBoolean(TAG_LEAP_AIMING, false);
                leapAiming = false;
                syncVisuals(player);
            } else if (now % 2 == 0) {
                AimResult aim = resolveAimTarget(level, player, LEAP_AIM_RANGE);
                syncVisualsWithTarget(player, KaguneAnimState.LEAP_AIM, 0, aim.targetPos());
            }
        }

        if (now % 4 == 0 || leapAiming && now % 2 == 0 || (stunnedNow && now % 2 == 0) || (!stunnedNow && wasStunned)) {
            syncHud(player);
        }
    }

    public static void syncVisuals(ServerPlayer player) {
        KaguneAnimState idleState = isEnragedActive(player)
                ? KaguneAnimState.ENRAGED_IDLE
                : (isKaguneActive(player) ? KaguneAnimState.IDLE : KaguneAnimState.RETRACTED);
        syncVisuals(player, idleState, 0);
    }

    public static void syncVisuals(ServerPlayer player, KaguneAnimState state, int durationTicks) {
        ModMessages.sendToTrackingAndSelf(new KaguneVisualSyncPacket(
                player.getId(),
                isKaguneActive(player),
                isEnragedActive(player),
                state,
                durationTicks,
                false, 0.0, 0.0, 0.0
        ), player);
    }

    public static void syncVisualsWithTarget(ServerPlayer player, KaguneAnimState state, int durationTicks, Vec3 targetPos) {
        ModMessages.sendToTrackingAndSelf(new KaguneVisualSyncPacket(
                player.getId(),
                isKaguneActive(player),
                isEnragedActive(player),
                state,
                durationTicks,
                true, targetPos.x, targetPos.y, targetPos.z
        ), player);
    }

    public static void syncVisualsToViewer(ServerPlayer subject, ServerPlayer viewer) {
        boolean active = isKaguneActive(subject);
        boolean enraged = isEnragedActive(subject);
        KaguneAnimState state = enraged ? KaguneAnimState.ENRAGED_IDLE
                : (active ? KaguneAnimState.IDLE : KaguneAnimState.RETRACTED);
        ModMessages.sendToPlayer(new KaguneVisualSyncPacket(
                subject.getId(), active, enraged, state, 0, false, 0.0, 0.0, 0.0
        ), viewer);
    }

    public static void syncHud(ServerPlayer player) {
        long now = player.serverLevel().getGameTime();
        CompoundTag data = player.getPersistentData();

        boolean fullSet = hasFullArmorSet(player);
        boolean active = isKaguneActive(player);
        boolean holding = active && player.getMainHandItem().isEmpty();
        float enragedSec = Math.max(0.0F, (data.getLong(TAG_ENRAGED_UNTIL) - now) / 20.0F);
        int rc = getRcCells(player);
        int passiveCd = (int) Math.max(0L, (data.getLong(TAG_PASSIVE_CD_UNTIL) - now + 19L) / 20L);

        int maxCharges = getMaxLeapCharges(player, now);
        int curCharges = getLeapCharges(player, now);
        int stacks = Math.min(ENTWINED_MAX_STACKS, data.getInt(TAG_ENTWINED_STACKS));
        int leapCdSec = 0;
        if (curCharges < maxCharges) {
            double rate = 1.0 + 0.03 * stacks;
            double remTicks = Math.max(0.0, LEAP_RECHARGE_TICKS - data.getDouble(TAG_LEAP_ACC));
            leapCdSec = (int) Math.ceil((remTicks / rate) / 20.0);
        }
        float chainSec = Math.max(0.0F, (data.getLong(TAG_LEAP_CHAIN_UNTIL) - now) / 20.0F);
        boolean hasMark = now < data.getLong(TAG_MARK_UNLOCK_UNTIL);

        int whipCd = (int) Math.max(0L, (data.getLong(TAG_WHIP_CD_UNTIL) - now + 19L) / 20L);
        int enragedCd = (int) Math.max(0L, (data.getLong(TAG_ENRAGED_CD_UNTIL) - now + 19L) / 20L);
        boolean leapAiming = data.getBoolean(TAG_LEAP_AIMING);

        ModMessages.sendToPlayer(new HudSyncPacket(
                fullSet, holding, active, enragedSec, rc, passiveCd,
                curCharges, maxCharges, leapCdSec, chainSec,
                stacks, hasMark, whipCd, enragedCd, getRemainingStunSec(player),
                leapAiming
        ), player);
    }

    // --- Cross-Mod Stun Helpers ---
    public static boolean isStunned(LivingEntity entity) {
        long now = entity.level().getGameTime();
        CompoundTag data = entity.getPersistentData();
        long until = data.getLong(TAG_STUN_UNTIL);
        until = Math.max(until, data.getLong("arlecchino_stun_until"));
        until = Math.max(until, data.getLong("raiden_stun_until"));
        until = Math.max(until, data.getLong("juggernaut_stun_until"));
        until = Math.max(until, data.getLong("miyabi_stun_until"));
        until = Math.max(until, data.getLong("remielle_stun_until"));
        until = Math.max(until, data.getLong("ronova_stun_until"));
        boolean doomImmune = data.getBoolean("doomslayer_aiming") || data.getBoolean("doomslayer_status_immune");
        if (!doomImmune) {
            until = Math.max(until, data.getLong("doomslayer_stun_until"));
        }
        return now < until;
    }

    public static float getRemainingStunSec(ServerPlayer player) {
        long now = player.serverLevel().getGameTime();
        CompoundTag data = player.getPersistentData();
        long until = Math.max(data.getLong(TAG_STUN_UNTIL),
                Math.max(data.getLong("arlecchino_stun_until"),
                        Math.max(data.getLong("raiden_stun_until"),
                                Math.max(data.getLong("juggernaut_stun_until"),
                                        Math.max(data.getLong("miyabi_stun_until"),
                                                Math.max(data.getLong("remielle_stun_until"), data.getLong("ronova_stun_until")))))));
        boolean doomImmune = data.getBoolean("doomslayer_aiming") || data.getBoolean("doomslayer_status_immune");
        if (!doomImmune) {
            until = Math.max(until, data.getLong("doomslayer_stun_until"));
        }
        return Math.max(0.0F, (until - now) / 20.0F);
    }

    private static boolean hasFullDoomArmorSet(LivingEntity entity) {
        if (!(entity instanceof Player player)) return false;
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ResourceLocation id = ForgeRegistries.ITEMS.getKey(player.getItemBySlot(slot).getItem());
            if (id == null || !"doomslayer".equals(id.getNamespace())) return false;
        }
        return true;
    }

    public static void applyStun(LivingEntity target, long ticks) {
        if (target == null || target.level().isClientSide || !target.isAlive() || ticks <= 0) return;
        long now = target.level().getGameTime();
        CompoundTag data = target.getPersistentData();
        if (data.getBoolean("doomslayer_aiming") || data.getBoolean("doomslayer_status_immune")) return;

        boolean hasDoom = hasFullDoomArmorSet(target);
        long finalTicks = hasDoom ? Math.max(10L, Math.round(ticks * 0.5D)) : ticks;
        long maxChainTicks = hasDoom ? 40L : 80L;

        long activeMax = Math.max(data.getLong(TAG_STUN_UNTIL),
                Math.max(data.getLong("arlecchino_stun_until"),
                        Math.max(data.getLong("raiden_stun_until"),
                                Math.max(data.getLong("juggernaut_stun_until"),
                                        Math.max(data.getLong("miyabi_stun_until"),
                                                Math.max(data.getLong("remielle_stun_until"),
                                                        Math.max(data.getLong("ronova_stun_until"), data.getLong("doomslayer_stun_until"))))))));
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
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, dur, 9, false, false));
        target.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, dur, 9, false, false));
        target.setDeltaMovement(0, Math.min(target.getDeltaMovement().y, 0.0), 0);
        if (target instanceof ServerPlayer sp) {
            syncHud(sp);
        }
    }

    public static void clearStunsAndSlows(ServerPlayer player) {
        player.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
        player.removeEffect(MobEffects.DIG_SLOWDOWN);
        clearStunTags(player);
    }

    public static void clearNegativeEffectsAndStuns(ServerPlayer player) {
        List<MobEffect> harmful = new ArrayList<>();
        for (MobEffectInstance inst : player.getActiveEffects()) {
            if (!inst.getEffect().isBeneficial()) {
                harmful.add(inst.getEffect());
            }
        }
        for (MobEffect eff : harmful) {
            player.removeEffect(eff);
        }
        player.clearFire();
        clearStunTags(player);
    }

    private static void clearStunTags(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        long now = player.serverLevel().getGameTime();
        boolean wasStunned = data.contains(TAG_STUN_UNTIL)
                || data.contains("arlecchino_stun_until")
                || data.contains("raiden_stun_until")
                || data.contains("juggernaut_stun_until")
                || data.contains("miyabi_stun_until")
                || data.contains("remielle_stun_until")
                || data.contains("ronova_stun_until")
                || data.contains("doomslayer_stun_until");
        data.remove(TAG_STUN_UNTIL);
        data.remove("arlecchino_stun_until");
        data.remove("raiden_stun_until");
        data.remove("juggernaut_stun_until");
        data.remove("miyabi_stun_until");
        data.remove("remielle_stun_until");
        data.remove("ronova_stun_until");
        data.remove("doomslayer_stun_until");
        data.remove("doomslayer_stun_freeze_at");
        data.remove(TAG_STUN_CHAIN_START);
        if (wasStunned) {
            data.putLong(TAG_STUN_IMMUNE_UNTIL, Math.max(data.getLong(TAG_STUN_IMMUNE_UNTIL), now + 50L));
        }
    }

    public static void tickStunVisuals(LivingEntity entity) {
        if (entity.level() instanceof ServerLevel sl && entity.tickCount % 4 == 0) {
            sl.sendParticles(RINKAKU_CRIMSON, entity.getX(), entity.getY() + entity.getBbHeight() + 0.18,
                    entity.getZ(), 2, 0.2, 0.05, 0.2, 0.0);
        }
    }

    private static void spawnLineParticles(ServerLevel level, Vec3 from, Vec3 to, boolean enraged) {
        Vec3 diff = to.subtract(from);
        int steps = Math.max(6, Math.min(24, (int) (diff.length() * 2.2)));
        for (int i = 0; i <= steps; i++) {
            double t = (double) i / steps;
            Vec3 p = from.add(diff.scale(t));
            level.sendParticles(enraged ? KAKUJA_SCARLET : RINKAKU_CRIMSON, p.x, p.y, p.z, 1, 0.04, 0.04, 0.04, 0);
            if (i % 2 == 0) {
                level.sendParticles(DARK_RC_DUST, p.x, p.y, p.z, 1, 0.04, 0.04, 0.04, 0);
            }
        }
    }

    private static void spawnTentacleSlashTrail(ServerLevel level, Vec3 eye, Vec3 look, int step, boolean enraged) {
        Vec3 right = new Vec3(-look.z, 0, look.x);
        right = right.lengthSqr() < 0.001 ? new Vec3(1, 0, 0) : right.normalize();
        double tilt = switch (step) {
            case 0 -> 0.42;
            case 1 -> -0.42;
            case 2 -> 0.12;
            default -> 0.0;
        };
        int passes = (step == 3) ? 2 : 1;
        for (int pass = 0; pass < passes; pass++) {
            double passTilt = (step == 3) ? (pass == 0 ? 0.36 : -0.36) : tilt;
            for (int i = -10; i <= 10; i++) {
                double ang = Math.toRadians(i * 6.5);
                double sin = Math.sin(ang);
                double cos = Math.cos(ang);
                for (double r = 1.3; r <= 3.6; r += 0.55) {
                    Vec3 p = eye.add(look.scale(r * cos)).add(right.scale(r * sin))
                            .add(0, -0.32 + sin * r * passTilt, 0);
                    // Dense dark-crimson arc + black core
                    level.sendParticles(enraged ? KAKUJA_SCARLET : RINKAKU_CRIMSON, p.x, p.y, p.z, 1, 0.02, 0.02, 0.02, 0);
                    if (r >= 2.1) {
                        level.sendParticles(DARK_RC_DUST, p.x, p.y, p.z, 1, 0.015, 0.015, 0.015, 0);
                    }
                }
            }
        }
        Vec3 flash = eye.add(look.scale(2.4)).add(0, -0.25, 0);
        level.sendParticles(ParticleTypes.SWEEP_ATTACK, flash.x, flash.y, flash.z, 1, 0, 0, 0, 0);
    }

    private static void spawnConeWhipParticles(ServerLevel level, Vec3 eye, Vec3 look, double maxRange, boolean enraged) {
        Vec3 right = new Vec3(-look.z, 0, look.x);
        right = right.lengthSqr() < 0.001 ? new Vec3(1, 0, 0) : right.normalize();
        for (int i = -12; i <= 12; i++) {
            double ang = Math.toRadians(i * 7.5);
            double sin = Math.sin(ang);
            double cos = Math.cos(ang);
            for (double r = 1.5; r <= maxRange; r += 0.65) {
                Vec3 p = eye.add(look.scale(r * cos)).add(right.scale(r * sin)).add(0, -0.38, 0);
                level.sendParticles(enraged ? KAKUJA_SCARLET : RINKAKU_CRIMSON, p.x, p.y, p.z, 1, 0.03, 0.03, 0.03, 0);
                if (i % 2 == 0) {
                    level.sendParticles(DARK_RC_DUST, p.x, p.y, p.z, 1, 0.02, 0.02, 0.02, 0);
                }
            }
        }
        Vec3 flash = eye.add(look.scale(2.8)).add(0, -0.3, 0);
        level.sendParticles(ParticleTypes.SWEEP_ATTACK, flash.x, flash.y, flash.z, 2, 0.4, 0.1, 0.4, 0);
    }

    private static void spawnCrimsonRing(ServerLevel level, Vec3 center, double radius, int points, boolean enraged) {
        for (int i = 0; i < points; i++) {
            double ang = (2.0 * Math.PI * i) / points;
            double x = center.x + Math.cos(ang) * radius;
            double z = center.z + Math.sin(ang) * radius;
            level.sendParticles(enraged && i % 2 == 0 ? KAKUJA_SCARLET : RINKAKU_CRIMSON, x, center.y, z, 1, 0, 0, 0, 0);
            if (i % 3 == 0) {
                level.sendParticles(DARK_RC_DUST, x, center.y + 0.08, z, 1, 0, 0, 0, 0);
            }
        }
    }
}
