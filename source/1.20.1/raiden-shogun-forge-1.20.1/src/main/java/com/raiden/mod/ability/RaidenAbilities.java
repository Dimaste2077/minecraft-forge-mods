package com.raiden.mod.ability;

import com.raiden.mod.item.ModItems;
import com.raiden.mod.network.HudSyncPacket;
import com.raiden.mod.network.ModMessages;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class RaidenAbilities {
    private static final String TAG_EYE_UNTIL = "raiden_eye_until";
    private static final String TAG_EYE_CD_UNTIL = "raiden_eye_cd_until";
    private static final String TAG_BURST_UNTIL = "raiden_burst_until";
    private static final String TAG_BURST_CD_UNTIL = "raiden_burst_cd_until";
    private static final String TAG_STORM_UNTIL = "raiden_storm_until";
    private static final String TAG_STORM_CD_UNTIL = "raiden_storm_cd_until";
    private static final String TAG_CHAKRA_STACKS = "raiden_chakra_stacks";
    private static final String TAG_COMBO_COUNT = "raiden_combo_count";
    private static final String TAG_LAST_BOLT_TICK = "raiden_last_bolt_tick";

    private static final String TAG_SKY_STACKS = "raiden_sky_stacks";
    private static final String TAG_DIVE_STATE = "raiden_dive_state";
    private static final String TAG_DIVE_START = "raiden_dive_start";
    private static final String TAG_NO_FALL_UNTIL = "raiden_no_fall_until";
    private static final String TAG_DIVE_TX = "raiden_dive_tx";
    private static final String TAG_DIVE_TY = "raiden_dive_ty";
    private static final String TAG_DIVE_TZ = "raiden_dive_tz";
    private static final String TAG_STUN_UNTIL = "raiden_stun_until";

    private static final int DIVE_NONE = 0;
    private static final int DIVE_SOARING = 1;
    private static final int DIVE_DIVING = 2;

    private static final DustParticleOptions ELECTRO_DUST =
            new DustParticleOptions(new Vector3f(0.62F, 0.22F, 1.0F), 1.4F);
    private static final DustParticleOptions ELECTRO_BRIGHT_DUST =
            new DustParticleOptions(new Vector3f(0.88F, 0.72F, 1.0F), 1.85F);
    private static final DustParticleOptions ELECTRO_DEEP_DUST =
            new DustParticleOptions(new Vector3f(0.28F, 0.06F, 0.58F), 1.6F);

    public static boolean isHoldingMusouIsshin(ServerPlayer player) {
        ItemStack main = player.getMainHandItem();
        ItemStack off = player.getOffhandItem();
        return main.is(ModItems.MUSOU_ISSHIN.get()) || off.is(ModItems.MUSOU_ISSHIN.get());
    }

    public static boolean hasFullArmorSet(ServerPlayer player) {
        return player.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.RAIDEN_HELMET.get())
                && player.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.RAIDEN_CHESTPLATE.get())
                && player.getItemBySlot(EquipmentSlot.LEGS).is(ModItems.RAIDEN_LEGGINGS.get())
                && player.getItemBySlot(EquipmentSlot.FEET).is(ModItems.RAIDEN_BOOTS.get());
    }

    /**
     * Full-set passive "Storm of Eternity" (triggers when HP drops to <= 50%, 45s CD):
     * - Chains lightning across up to 5 nearby enemies (12 dmg each)
     * - Cleanses stuns & debuffs, grants +4 Absorption, +2 Sky Stacks, Speed II, Haste II
     * - Accelerates E/Q cooldowns by +30% during 10s Storm Shroud (no RNG dodge).
     */
    public static void tryTriggerStormOfEternity(ServerPlayer player) {
        if (!hasFullArmorSet(player) || !player.isAlive() || player.getHealth() > player.getMaxHealth() * 0.50F) {
            return;
        }

        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        CompoundTag data = player.getPersistentData();

        if (now >= data.getLong(TAG_STORM_CD_UNTIL)) {
            data.putLong(TAG_STORM_UNTIL, now + 200L);    // 10 seconds Storm Shroud
            data.putLong(TAG_STORM_CD_UNTIL, now + 900L); // 45 seconds cooldown
            data.putInt(TAG_SKY_STACKS, Math.min(5, data.getInt(TAG_SKY_STACKS) + 2));

            clearNegativeEffectsAndStuns(player);
            player.setAbsorptionAmount(Math.max(player.getAbsorptionAmount(), 4.0F));
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 200, 1, false, false)); // Speed II
            player.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 200, 1, false, false));

            Vec3 origin = player.position().add(0, 1.0, 0);
            level.playSound(null, player.blockPosition(), SoundEvents.TRIDENT_THUNDER,
                    SoundSource.PLAYERS, 0.9F, 1.45F);
            level.sendParticles(ParticleTypes.FLASH, origin.x, origin.y, origin.z, 1, 0, 0, 0, 0);
            spawnElectroRing(level, origin, 2.8, 24);

            // Chain lightning jumping across up to 5 enemies
            AABB area = player.getBoundingBox().inflate(7.5);
            List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, area).stream()
                    .filter(e -> e != player && e.isAlive())
                    .sorted(Comparator.comparingDouble(e -> e.distanceToSqr(player)))
                    .limit(5)
                    .toList();

            Vec3 prev = origin;
            for (LivingEntity target : targets) {
                Vec3 next = target.position().add(0, target.getBbHeight() * 0.55, 0);
                spawnChainArc(level, prev, next);
                spawnVisualLightning(level, target.position());
                target.hurt(level.damageSources().lightningBolt(), 8.0F);
                prev = next;
            }

            player.displayClientMessage(Component.translatable("message.raidenshogun.storm_triggered"), true);
            syncHud(player);
        }
    }

    public static boolean isBurstActive(ServerPlayer player) {
        return player.serverLevel().getGameTime() < player.getPersistentData().getLong(TAG_BURST_UNTIL);
    }

    public static boolean isSoaring(ServerPlayer player) {
        return player.getPersistentData().getInt(TAG_DIVE_STATE) == DIVE_SOARING;
    }

    public static boolean isFallImmune(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        int state = data.getInt(TAG_DIVE_STATE);
        return state != DIVE_NONE || player.serverLevel().getGameTime() < data.getLong(TAG_NO_FALL_UNTIL);
    }

    public static boolean isStunned(LivingEntity entity) {
        return entity.level().getGameTime() < entity.getPersistentData().getLong(TAG_STUN_UNTIL);
    }

    public static void clearNegativeEffectsAndStuns(ServerPlayer player) {
        List<MobEffectInstance> toRemove = new ArrayList<>();
        for (MobEffectInstance eff : player.getActiveEffects()) {
            if (!eff.getEffect().isBeneficial()) {
                toRemove.add(eff);
            }
        }
        for (MobEffectInstance eff : toRemove) {
            player.removeEffect(eff.getEffect());
        }
        CompoundTag data = player.getPersistentData();
        long now = player.serverLevel().getGameTime();
        boolean wasStunned = data.contains(TAG_STUN_UNTIL)
                || data.contains("arlecchino_stun_until")
                || data.contains("doomslayer_stun_until");
        data.remove(TAG_STUN_UNTIL);
        data.remove("arlecchino_stun_until");
        data.remove("doomslayer_stun_until");
        data.remove("doomslayer_stun_freeze_at");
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
                Math.max(data.getLong("arlecchino_stun_until"), data.getLong("doomslayer_stun_until")));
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
        spawnElectroRing(level, target.position().add(0, target.getBbHeight() + 0.25, 0), 0.75, 12);
        if (target instanceof ServerPlayer sp) {
            syncHud(sp);
        }
    }

    public static void tickStunVisuals(LivingEntity entity) {
        if (entity.level() instanceof ServerLevel sl && sl.getGameTime() % 4 == 0) {
            Vec3 head = entity.position().add(0, entity.getBbHeight() + 0.25, 0);
            double a = (sl.getGameTime() * 0.4) % (Math.PI * 2);
            sl.sendParticles(ELECTRO_BRIGHT_DUST,
                    head.x + Math.cos(a) * 0.45, head.y, head.z + Math.sin(a) * 0.45,
                    1, 0, 0, 0, 0);
        }
    }

    public static void activateStormyJudgment(ServerPlayer player) {
        if (!isHoldingMusouIsshin(player)) return;

        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        CompoundTag data = player.getPersistentData();
        long cdUntil = data.getLong(TAG_EYE_CD_UNTIL);

        if (now < cdUntil) {
            return;
        }

        data.putLong(TAG_EYE_UNTIL, now + 300L);
        data.putLong(TAG_EYE_CD_UNTIL, now + 160L);
        com.raiden.mod.epicfight.RaidenEpicFightBridge.playSkill(player, com.raiden.mod.epicfight.RaidenEpicFightBridge.SkillAnim.EYE);

        level.playSound(null, player.blockPosition(), SoundEvents.LIGHTNING_BOLT_THUNDER,
                SoundSource.PLAYERS, 0.65F, 1.55F);
        level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME,
                SoundSource.PLAYERS, 1.0F, 1.2F);

        Vec3 center = player.position().add(0, 1.0, 0);
        level.sendParticles(ParticleTypes.FLASH, center.x, center.y, center.z, 1, 0, 0, 0, 0);
        spawnElectroRing(level, center, 2.0, 24);
        spawnElectroRing(level, center.add(0, 0.3, 0), 3.6, 32);

        AABB box = player.getBoundingBox().inflate(4.2);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, box)) {
            if (target != player && target.isAlive()) {
                target.hurt(level.damageSources().indirectMagic(player, player), 5.5F);
                spawnDiagonalSlash(level, target.position().add(0, target.getBbHeight() * 0.5, 0),
                        player.getLookAngle(), 1.6, true);
            }
        }

        player.displayClientMessage(Component.translatable("message.raidenshogun.skill_activated"), true);
        syncHud(player);
    }

    public static void activateMusouShinsetsu(ServerPlayer player) {
        if (!isHoldingMusouIsshin(player)) return;

        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        CompoundTag data = player.getPersistentData();
        long cdUntil = data.getLong(TAG_BURST_CD_UNTIL);

        if (now < cdUntil) {
            return;
        }

        int stacks = Math.min(5, Math.max(0, data.getInt(TAG_CHAKRA_STACKS)));
        data.putInt(TAG_CHAKRA_STACKS, 0);
        data.putLong(TAG_BURST_UNTIL, now + 160L);
        data.putLong(TAG_BURST_CD_UNTIL, now + 320L);
        com.raiden.mod.epicfight.RaidenEpicFightBridge.playSkill(player, com.raiden.mod.epicfight.RaidenEpicFightBridge.SkillAnim.SHINSETSU);

        int skyStacks = Math.min(5, data.getInt(TAG_SKY_STACKS) + 1);
        data.putInt(TAG_SKY_STACKS, skyStacks);

        float burstDamage = 12.5F * (1.0F + stacks * 0.15F);

        Vec3 look = player.getLookAngle();
        Vec3 dash = new Vec3(look.x, 0.15, look.z).normalize().scale(1.4);
        player.setDeltaMovement(player.getDeltaMovement().add(dash));
        player.hurtMarked = true;

        player.heal(4.0F);
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 160, 1, false, false));
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 160, 0, false, false));

        level.playSound(null, player.blockPosition(), SoundEvents.LIGHTNING_BOLT_IMPACT,
                SoundSource.PLAYERS, 1.0F, 1.1F);
        level.playSound(null, player.blockPosition(), SoundEvents.TRIDENT_THUNDER,
                SoundSource.PLAYERS, 1.0F, 1.35F);

        Vec3 eye = player.getEyePosition();
        Vec3 flashPos = eye.add(look.scale(2.8));
        level.sendParticles(ParticleTypes.FLASH, flashPos.x, flashPos.y, flashPos.z, 2, 0.2, 0.2, 0.2, 0);

        for (int i = -9; i <= 9; i++) {
            double angleOffset = Math.toRadians(i * 6.5);
            double cos = Math.cos(angleOffset);
            double sin = Math.sin(angleOffset);
            double rx = look.x * cos - look.z * sin;
            double rz = look.x * sin + look.z * cos;
            double tilt = i * 0.11;
            for (double r = 1.6; r <= 7.2; r += 0.75) {
                Vec3 p = eye.add(rx * r, -0.35 + look.y * r * 0.45 + tilt, rz * r);
                level.sendParticles(ELECTRO_BRIGHT_DUST, p.x, p.y, p.z, 1, 0.05, 0.08, 0.05, 0.0);
                if (r > 4.5) {
                    level.sendParticles(ELECTRO_DEEP_DUST, p.x, p.y + 0.25, p.z, 1, 0.08, 0.1, 0.08, 0.0);
                }
                if (((int) r + i) % 2 == 0) {
                    level.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.x, p.y, p.z, 1, 0.1, 0.1, 0.1, 0.06);
                }
            }
        }
        spawnElectroRing(level, player.position().add(0, 0.4, 0), 3.4, 30);

        AABB hitArea = player.getBoundingBox().inflate(7.8);
        List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, hitArea);
        for (LivingEntity target : targets) {
            if (target == player || !target.isAlive()) continue;
            Vec3 toTarget = target.position().subtract(player.position());
            double dist = toTarget.length();
            double dot = dist > 0.001 ? toTarget.normalize().dot(look) : 1.0;
            if (dist <= 3.5 || (dist <= 7.8 && dot > 0.12)) {
                if (target instanceof Player targetPlayer && targetPlayer.isBlocking()) {
                    targetPlayer.disableShield(true);
                }
                target.hurt(level.damageSources().lightningBolt(), burstDamage);
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 2));
                spawnVisualLightning(level, target.position());
                level.sendParticles(ParticleTypes.END_ROD, target.getX(), target.getY() + 1.0, target.getZ(),
                        10, 0.3, 0.6, 0.3, 0.08);
            }
        }

        player.displayClientMessage(Component.translatable("message.raidenshogun.burst_activated"), true);
        syncHud(player);
    }

    public static void triggerHeavenlyDescent(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        int state = data.getInt(TAG_DIVE_STATE);
        long now = player.serverLevel().getGameTime();

        if (state == DIVE_SOARING) {
            if (now - data.getLong(TAG_DIVE_START) >= 6L) {
                launchDiveToTarget(player);
            }
            return;
        }
        if (state == DIVE_DIVING) {
            return;
        }
        if (!isHoldingMusouIsshin(player)) return;

        int skyStacks = data.getInt(TAG_SKY_STACKS);
        if (skyStacks < 5) {
            return;
        }

        data.putInt(TAG_SKY_STACKS, 0);
        data.putInt(TAG_DIVE_STATE, DIVE_SOARING);
        data.putLong(TAG_DIVE_START, now);
        data.putLong(TAG_NO_FALL_UNTIL, now + 260L);
        com.raiden.mod.epicfight.RaidenEpicFightBridge.playSkill(player, com.raiden.mod.epicfight.RaidenEpicFightBridge.SkillAnim.HEAVENLY_SOAR);

        Vec3 look = player.getLookAngle();
        player.setDeltaMovement(look.x * 0.25, 1.75, look.z * 0.25);
        player.hurtMarked = true;
        player.fallDistance = 0.0F;

        ServerLevel level = player.serverLevel();
        spawnElectroRing(level, player.position().add(0, 0.3, 0), 3.0, 24);
        level.playSound(null, player.blockPosition(), SoundEvents.TRIDENT_THUNDER,
                SoundSource.PLAYERS, 1.0F, 1.55F);
        player.displayClientMessage(Component.translatable("message.raidenshogun.soaring"), true);
        syncHud(player);
    }

    public static void launchDiveToTarget(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        if (data.getInt(TAG_DIVE_STATE) != DIVE_SOARING) return;

        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        Vec3 target = raycastDiveTarget(player);

        data.putDouble(TAG_DIVE_TX, target.x);
        data.putDouble(TAG_DIVE_TY, target.y);
        data.putDouble(TAG_DIVE_TZ, target.z);
        data.putInt(TAG_DIVE_STATE, DIVE_DIVING);
        data.putLong(TAG_DIVE_START, now);
        data.putLong(TAG_NO_FALL_UNTIL, now + 160L);
        com.raiden.mod.epicfight.RaidenEpicFightBridge.playSkill(player, com.raiden.mod.epicfight.RaidenEpicFightBridge.SkillAnim.HEAVENLY_DIVE);

        Vec3 dir = target.subtract(player.position());
        if (dir.lengthSqr() > 0.001) {
            Vec3 vel = dir.normalize().scale(2.35);
            player.setDeltaMovement(vel);
            player.hurtMarked = true;
        }
        player.fallDistance = 0.0F;
        level.playSound(null, player.blockPosition(), SoundEvents.TRIDENT_RIPTIDE_3,
                SoundSource.PLAYERS, 1.0F, 0.9F);
    }

    private static Vec3 raycastDiveTarget(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Vec3 start = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Vec3 end = start.add(look.scale(45.0));

        HitResult hit = level.clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (hit.getType() != HitResult.Type.MISS) {
            return hit.getLocation();
        }
        Vec3 fwd = start.add(look.x * 22.0, 0, look.z * 22.0);
        int surfaceY = level.getHeight(Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(fwd.x), (int) Math.floor(fwd.z));
        return new Vec3(fwd.x, surfaceY, fwd.z);
    }

    private static void executeCataclysmicImpact(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Vec3 pos = player.position();

        level.playSound(null, player.blockPosition(), SoundEvents.LIGHTNING_BOLT_IMPACT,
                SoundSource.PLAYERS, 1.2F, 0.85F);
        level.playSound(null, player.blockPosition(), SoundEvents.GENERIC_EXPLODE,
                SoundSource.PLAYERS, 1.0F, 1.1F);

        level.sendParticles(ParticleTypes.FLASH, pos.x, pos.y + 0.8, pos.z, 3, 0.3, 0.3, 0.3, 0);
        spawnElectroRing(level, pos.add(0, 0.25, 0), 2.5, 24);
        spawnElectroRing(level, pos.add(0, 0.5, 0), 4.5, 34);
        spawnElectroRing(level, pos.add(0, 0.75, 0), 6.0, 44);

        spawnVisualLightning(level, pos);
        for (int i = 0; i < 4; i++) {
            double a = (Math.PI * 0.5) * i;
            spawnVisualLightning(level, pos.add(Math.cos(a) * 3.5, 0, Math.sin(a) * 3.5));
        }

        AABB impactBox = player.getBoundingBox().inflate(6.0);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, impactBox)) {
            if (target == player || !target.isAlive()) continue;
            if (target.position().distanceTo(pos) <= 6.0) {
                if (target instanceof Player targetPlayer && targetPlayer.isBlocking()) {
                    targetPlayer.disableShield(true);
                }
                target.invulnerableTime = 0;
                target.hurt(level.damageSources().lightningBolt(), 17.0F);
                applyStun(target, 35L); // 1.75s stun
                level.sendParticles(ParticleTypes.END_ROD, target.getX(), target.getY() + 1.0, target.getZ(),
                        12, 0.35, 0.55, 0.35, 0.08);
            }
        }

        player.displayClientMessage(Component.translatable("message.raidenshogun.descent_impact"), true);
        syncHud(player);
    }

    public static void onMusouHit(ServerPlayer player, LivingEntity target) {
        if (player.getAttackStrengthScale(0.5F) < 0.75F) {
            return;
        }
        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        CompoundTag data = player.getPersistentData();

        boolean eyeActive = now < data.getLong(TAG_EYE_UNTIL);
        boolean burstActive = now < data.getLong(TAG_BURST_UNTIL);
        Vec3 hitCenter = target.position().add(0, target.getBbHeight() * 0.55, 0);

        if (eyeActive) {
            int stacks = Math.min(5, data.getInt(TAG_CHAKRA_STACKS) + 1);
            data.putInt(TAG_CHAKRA_STACKS, stacks);

            spawnDiagonalSlash(level, hitCenter, player.getLookAngle(), 2.1, false);
            spawnElectroRing(level, hitCenter, 2.2, 18);
            level.playSound(null, target.blockPosition(), SoundEvents.TRIDENT_HIT,
                    SoundSource.PLAYERS, 0.65F, 1.65F);

            AABB aoe = target.getBoundingBox().inflate(3.3);
            for (LivingEntity nearby : level.getEntitiesOfClass(LivingEntity.class, aoe)) {
                if (nearby != player && nearby.isAlive()) {
                    nearby.invulnerableTime = 0;
                    nearby.hurt(level.damageSources().indirectMagic(player, player), 2.5F);
                }
            }
        }

        if (burstActive) {
            strikeMiniLightning(player, target);
        }
    }

    public static void strikeMiniLightning(ServerPlayer player, LivingEntity target) {
        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        CompoundTag tData = target.getPersistentData();
        if (now - tData.getLong(TAG_LAST_BOLT_TICK) < 16L) { // 0.8s ICD per target
            return;
        }
        tData.putLong(TAG_LAST_BOLT_TICK, now);

        if (target instanceof Player targetPlayer && targetPlayer.isBlocking()) {
            targetPlayer.disableShield(true);
        }

        CompoundTag pData = player.getPersistentData();
        int combo = pData.getInt(TAG_COMBO_COUNT) + 1;
        pData.putInt(TAG_COMBO_COUNT, combo);
        if (combo % 3 == 0) {
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 1));
        }

        int skyStacks = Math.min(5, pData.getInt(TAG_SKY_STACKS) + 1);
        pData.putInt(TAG_SKY_STACKS, skyStacks);

        player.getFoodData().eat(1, 0.6F);
        player.giveExperiencePoints(2);

        Vec3 hitCenter = target.position().add(0, target.getBbHeight() * 0.55, 0);
        spawnDiagonalSlash(level, hitCenter, player.getLookAngle(), 2.8, true);
        spawnVisualLightning(level, target.position());
        level.playSound(null, target.blockPosition(), SoundEvents.LIGHTNING_BOLT_IMPACT,
                SoundSource.PLAYERS, 0.45F, 1.75F);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, hitCenter.x, hitCenter.y, hitCenter.z,
                16, 0.45, 0.55, 0.45, 0.12);
        level.sendParticles(ParticleTypes.END_ROD, hitCenter.x, hitCenter.y, hitCenter.z,
                8, 0.35, 0.45, 0.35, 0.06);

        target.invulnerableTime = 0;
        target.hurt(level.damageSources().lightningBolt(), 5.8F);
    }

    public static void onPlayerTick(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        CompoundTag data = player.getPersistentData();

        boolean fullSet = hasFullArmorSet(player);
        boolean stormActive = fullSet && now < data.getLong(TAG_STORM_UNTIL);

        // Passive continuous tempo buff while wearing full Raiden set
        if (fullSet && now % 20 == 0 && !stormActive) {
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 30, 0, false, false));
            player.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 30, 0, false, false));
        }

        // +30% faster E & Q cooldown recovery during Storm Shroud!
        if (stormActive) {
            int acc = data.getInt("raiden_storm_cd_acc") + 3;
            long extraTicks = 0L;
            if (acc >= 10) {
                extraTicks = acc / 10L;
                acc %= 10;
            }
            data.putInt("raiden_storm_cd_acc", acc);
            if (extraTicks > 0L) {
                long eyeCd = data.getLong(TAG_EYE_CD_UNTIL);
                if (eyeCd > now) {
                    data.putLong(TAG_EYE_CD_UNTIL, Math.max(now, eyeCd - extraTicks));
                }
                long burstCd = data.getLong(TAG_BURST_CD_UNTIL);
                if (burstCd > now) {
                    data.putLong(TAG_BURST_CD_UNTIL, Math.max(now, burstCd - extraTicks));
                }
            }
            if (now % 2 == 0) {
                Vec3 sp = player.position().add(0, 1.0, 0);
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, sp.x, sp.y, sp.z, 2, 0.4, 0.55, 0.4, 0.04);
            }
        } else if (data.getInt("raiden_storm_cd_acc") != 0) {
            data.putInt("raiden_storm_cd_acc", 0);
        }

        if (fullSet && player.getHealth() <= player.getMaxHealth() * 0.50F) {
            tryTriggerStormOfEternity(player);
        }

        int diveState = data.getInt(TAG_DIVE_STATE);
        if (diveState == DIVE_SOARING) {
            player.fallDistance = 0.0F;
            long elapsed = now - data.getLong(TAG_DIVE_START);
            if (elapsed >= 11L) {
                Vec3 look = player.getLookAngle();
                player.setDeltaMovement(look.x * 0.12, 0.035, look.z * 0.12);
                player.hurtMarked = true;
            }
            if (elapsed % 2 == 0) {
                Vec3 aim = raycastDiveTarget(player);
                data.putDouble(TAG_DIVE_TX, aim.x);
                data.putDouble(TAG_DIVE_TY, aim.y);
                data.putDouble(TAG_DIVE_TZ, aim.z);
                spawnElectroRing(level, aim.add(0, 0.2, 0), 7.2, 26);
                level.sendParticles(ParticleTypes.END_ROD, aim.x, aim.y + 0.8, aim.z, 3, 0.1, 0.6, 0.1, 0.01);
            }
            if (elapsed >= 80L) {
                launchDiveToTarget(player);
            }
        } else if (diveState == DIVE_DIVING) {
            player.fallDistance = 0.0F;
            long elapsed = now - data.getLong(TAG_DIVE_START);
            double tx = data.getDouble(TAG_DIVE_TX);
            double ty = data.getDouble(TAG_DIVE_TY);
            double tz = data.getDouble(TAG_DIVE_TZ);
            Vec3 target = new Vec3(tx, ty, tz);

            Vec3 p = player.position();
            level.sendParticles(ELECTRO_BRIGHT_DUST, p.x, p.y + 0.8, p.z, 4, 0.25, 0.25, 0.25, 0);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.x, p.y + 0.8, p.z, 4, 0.2, 0.2, 0.2, 0.05);

            double distSq = p.distanceToSqr(target);
            if (player.onGround() || distSq < 3.5 || elapsed > 36L) {
                data.putInt(TAG_DIVE_STATE, DIVE_NONE);
                data.putLong(TAG_NO_FALL_UNTIL, now + 60L);
                executeCataclysmicImpact(player);
            } else if (elapsed < 30L) {
                Vec3 dir = target.subtract(p).normalize().scale(2.35);
                player.setDeltaMovement(dir);
                player.hurtMarked = true;
            }
        }

        long eyeUntil = data.getLong(TAG_EYE_UNTIL);
        long burstUntil = data.getLong(TAG_BURST_UNTIL);

        boolean eyeActive = now < eyeUntil;
        boolean burstActive = now < burstUntil;

        if (now % 20 == 0 && isHoldingMusouIsshin(player) && (level.isRaining() || level.isThundering())) {
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 40, 1, false, false));
            player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 240, 0, false, false));
        }

        if (eyeActive && now % 4 == 0) {
            Vec3 horizLook = new Vec3(player.getLookAngle().x, 0, player.getLookAngle().z);
            if (horizLook.lengthSqr() < 0.001) {
                horizLook = new Vec3(0, 0, 1);
            } else {
                horizLook = horizLook.normalize();
            }
            Vec3 right = new Vec3(-horizLook.z, 0, horizLook.x);
            Vec3 haloCenter = player.position().add(-horizLook.x * 0.68, 1.52, -horizLook.z * 0.68);
            double radius = 0.72;

            for (int k = 0; k < 10; k++) {
                double a = (2.0 * Math.PI * k) / 10.0 + (now * 0.06);
                double ox = Math.cos(a) * radius;
                double oy = Math.sin(a) * radius;
                Vec3 pt = haloCenter.add(right.scale(ox)).add(0, oy, 0);
                level.sendParticles(k % 2 == 0 ? ELECTRO_DUST : ELECTRO_BRIGHT_DUST,
                        pt.x, pt.y, pt.z, 1, 0, 0, 0, 0);
            }
        }

        if (burstActive && now % 2 == 0) {
            Vec3 p = player.position().add(0, 1.0, 0);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.x, p.y, p.z, 3, 0.45, 0.65, 0.45, 0.03);
            level.sendParticles(ELECTRO_BRIGHT_DUST, p.x, p.y, p.z, 1, 0.35, 0.45, 0.35, 0.0);
        }

        boolean stunnedNow = getRemainingStunSec(player) > 0.0F;
        boolean wasStunned = data.getBoolean("raiden_was_stunned");
        if (stunnedNow) {
            data.putBoolean("raiden_was_stunned", true);
        } else if (wasStunned) {
            data.putBoolean("raiden_was_stunned", false);
        }

        if (now % 5 == 0 || (stunnedNow && now % 2 == 0) || (!stunnedNow && wasStunned)) {
            syncHud(player);
        }
    }

    public static float getRemainingStunSec(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        long now = player.serverLevel().getGameTime();
        long maxUntil = Math.max(data.getLong(TAG_STUN_UNTIL), data.getLong("arlecchino_stun_until"));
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
        long stormUntil = data.getLong(TAG_STORM_UNTIL);
        long stormCd = data.getLong(TAG_STORM_CD_UNTIL);
        long eyeUntil = data.getLong(TAG_EYE_UNTIL);
        long burstUntil = data.getLong(TAG_BURST_UNTIL);
        long eyeCd = data.getLong(TAG_EYE_CD_UNTIL);
        long burstCd = data.getLong(TAG_BURST_CD_UNTIL);

        float stormSec = (fullSet && now < stormUntil) ? (stormUntil - now) / 20.0F : 0.0F;
        int passiveSec = now < stormCd ? (int) Math.ceil((stormCd - now) / 20.0) : 0;
        float eyeSec = now < eyeUntil ? (eyeUntil - now) / 20.0F : 0.0F;
        float burstSec = now < burstUntil ? (burstUntil - now) / 20.0F : 0.0F;
        int eyeCdSec = now < eyeCd ? (int) Math.ceil((eyeCd - now) / 20.0) : 0;
        int burstCdSec = now < burstCd ? (int) Math.ceil((burstCd - now) / 20.0) : 0;

        ModMessages.sendToPlayer(new HudSyncPacket(
                fullSet,
                passiveSec,
                stormSec,
                eyeSec,
                burstSec,
                eyeCdSec,
                burstCdSec,
                data.getInt(TAG_CHAKRA_STACKS),
                data.getInt(TAG_SKY_STACKS),
                isHoldingMusouIsshin(player),
                getRemainingStunSec(player)
        ), player);
    }

    private static void spawnChainArc(ServerLevel level, Vec3 a, Vec3 b) {
        int steps = 10;
        for (int i = 0; i <= steps; i++) {
            double t = i / (double) steps;
            Vec3 p = a.lerp(b, t);
            level.sendParticles(ELECTRO_BRIGHT_DUST, p.x, p.y, p.z, 1, 0.05, 0.05, 0.05, 0);
            if (i % 2 == 0) {
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.x, p.y, p.z, 1, 0.04, 0.04, 0.04, 0.02);
            }
        }
    }

    private static void spawnDiagonalSlash(ServerLevel level, Vec3 center, Vec3 look, double length, boolean bright) {
        Vec3 right = new Vec3(-look.z, 0, look.x);
        if (right.lengthSqr() < 0.001) right = new Vec3(1, 0, 0);
        else right = right.normalize();

        for (int i = -6; i <= 6; i++) {
            double t = i / 6.0;
            Vec3 p = center.add(right.scale(t * length)).add(0, t * length * 0.55, 0);
            level.sendParticles(bright ? ELECTRO_BRIGHT_DUST : ELECTRO_DUST, p.x, p.y, p.z, 1, 0.03, 0.03, 0.03, 0.0);
            if (i % 2 == 0) {
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.x, p.y, p.z, 1, 0.05, 0.05, 0.05, 0.03);
            }
        }
    }

    private static void spawnElectroRing(ServerLevel level, Vec3 center, double radius, int points) {
        for (int i = 0; i < points; i++) {
            double a = (2.0 * Math.PI * i) / points;
            double x = center.x + Math.cos(a) * radius;
            double z = center.z + Math.sin(a) * radius;
            level.sendParticles(i % 2 == 0 ? ELECTRO_DUST : ELECTRO_BRIGHT_DUST,
                    x, center.y, z, 1, 0.04, 0.06, 0.04, 0.0);
            if (i % 3 == 0) {
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, x, center.y, z, 1, 0.04, 0.04, 0.04, 0.03);
            }
        }
    }

    private static void spawnVisualLightning(ServerLevel level, Vec3 pos) {
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        if (bolt != null) {
            bolt.moveTo(pos.x, pos.y, pos.z);
            bolt.setVisualOnly(true);
            level.addFreshEntity(bolt);
        }
    }
}
