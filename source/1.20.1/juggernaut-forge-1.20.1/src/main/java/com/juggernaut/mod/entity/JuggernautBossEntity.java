package com.juggernaut.mod.entity;

import com.juggernaut.mod.block.JuggernautBossChestBlock;
import com.juggernaut.mod.block.ModBlocks;
import com.juggernaut.mod.item.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.List;

public class JuggernautBossEntity extends Monster implements GeoEntity {
    private static final EntityDataAccessor<Integer> DATA_PHASE =
            SynchedEntityData.defineId(JuggernautBossEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_SPINNING =
            SynchedEntityData.defineId(JuggernautBossEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_ATTACK_STATE =
            SynchedEntityData.defineId(JuggernautBossEntity.class, EntityDataSerializers.INT);

    private static final RawAnimation ANIM_IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation ANIM_WALK = RawAnimation.begin().thenLoop("walk");
    private static final RawAnimation ANIM_PHASE = RawAnimation.begin().thenPlay("phase_transition");
    private static final RawAnimation ANIM_BLADE_FURY = RawAnimation.begin().thenLoop("blade_fury");
    private static final RawAnimation ANIM_SWIFT_SLASH = RawAnimation.begin().thenPlay("swift_slash");
    private static final RawAnimation ANIM_BLADE_WAVE = RawAnimation.begin().thenPlay("blade_wave");
    private static final RawAnimation ANIM_OMNISLASH = RawAnimation.begin().thenPlay("omnislash");
    private static final RawAnimation ANIM_SUMMON_WARD = RawAnimation.begin().thenPlay("summon_ward");

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

    private static final DustParticleOptions BLADE_GOLD =
            new DustParticleOptions(new Vector3f(1.0F, 0.72F, 0.16F), 1.6F);
    private static final DustParticleOptions CRIMSON_ARC =
            new DustParticleOptions(new Vector3f(0.92F, 0.20F, 0.15F), 1.7F);
    private static final DustParticleOptions WHITE_FLASH =
            new DustParticleOptions(new Vector3f(1.0F, 0.96F, 0.88F), 1.5F);

    private enum AttackState {
        NONE,
        PHASE_TRANSITION,
        P1_BLADE_FURY,
        P1_SWIFT_SLASH,
        P1_BLADE_WAVE,
        P2_OMNISLASH,
        P2_SUMMON_WARD,
        P2_TEMPEST_FURY
    }

    private final ServerBossEvent bossEvent = new ServerBossEvent(
            Component.translatable("entity.juggernaut.juggernaut_boss"),
            BossEvent.BossBarColor.RED,
            BossEvent.BossBarOverlay.NOTCHED_10
    );

    private AttackState attackState = AttackState.NONE;
    private int attackTick = 0;
    private int actionCooldown = 35;
    private int attackIndex = 0;
    private int ticksSinceAttacked = 0;
    private int wardCooldownTicks = 0;

    private static final int PASSIVE_HEAL_DELAY_TICKS = 600;
    private static final double ARENA_BOSS_RADIUS = 15.5D;
    private static final double ARENA_TARGET_RADIUS = 17.5D;

    @Nullable
    private BlockPos arenaCenter = null;

    public JuggernautBossEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 8670;
        this.setPersistenceRequired();
        this.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.JUGGERNAUT_BLADE.get()));
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 180.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.37D)
                .add(Attributes.ATTACK_DAMAGE, 8.5D)
                .add(Attributes.ARMOR, 8.0D)
                .add(Attributes.ARMOR_TOUGHNESS, 4.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.65D)
                .add(Attributes.FOLLOW_RANGE, 44.0D);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_PHASE, 1);
        this.entityData.define(DATA_SPINNING, false);
        this.entityData.define(DATA_ATTACK_STATE, 0);
    }

    public int getSyncedAttackState() {
        return this.entityData.get(DATA_ATTACK_STATE);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 5, state -> {
            int atk = this.getSyncedAttackState();
            if (atk == AttackState.PHASE_TRANSITION.ordinal()) return state.setAndContinue(ANIM_PHASE);
            if (atk == AttackState.P1_BLADE_FURY.ordinal() || atk == AttackState.P2_TEMPEST_FURY.ordinal()) {
                return state.setAndContinue(ANIM_BLADE_FURY);
            }
            if (atk == AttackState.P1_SWIFT_SLASH.ordinal()) return state.setAndContinue(ANIM_SWIFT_SLASH);
            if (atk == AttackState.P1_BLADE_WAVE.ordinal()) return state.setAndContinue(ANIM_BLADE_WAVE);
            if (atk == AttackState.P2_OMNISLASH.ordinal()) return state.setAndContinue(ANIM_OMNISLASH);
            if (atk == AttackState.P2_SUMMON_WARD.ordinal()) return state.setAndContinue(ANIM_SUMMON_WARD);
            return state.isMoving() ? state.setAndContinue(ANIM_WALK) : state.setAndContinue(ANIM_IDLE);
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }

    public int getPhase() {
        return this.entityData.get(DATA_PHASE);
    }

    public boolean isSpinning() {
        return this.entityData.get(DATA_SPINNING);
    }

    public void setArenaCenter(BlockPos center) {
        this.arenaCenter = center.immutable();
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.15D, true));
        this.goalSelector.addGoal(2, new WaterAvoidingRandomStrollGoal(this, 0.8D));
        this.goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 12.0F));
        this.goalSelector.addGoal(4, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
                                        @Nullable SpawnGroupData spawnData, @Nullable CompoundTag dataTag) {
        SpawnGroupData out = super.finalizeSpawn(level, difficulty, reason, spawnData, dataTag);
        this.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.JUGGERNAUT_BLADE.get()));
        if (this.arenaCenter == null) {
            this.arenaCenter = this.blockPosition();
        }
        return out;
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        this.bossEvent.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        this.bossEvent.removePlayer(player);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (this.attackState == AttackState.PHASE_TRANSITION) {
            return false;
        }
        if (this.isSpinning() && source.is(DamageTypes.MAGIC) || this.isSpinning() && source.is(DamageTypes.INDIRECT_MAGIC)) {
            amount *= 0.25F;
        }
        boolean res = super.hurt(source, amount);
        if (res && !source.is(DamageTypes.FELL_OUT_OF_WORLD)) {
            this.ticksSinceAttacked = 0;
        }
        return res;
    }

    @Override
    public void customServerAiStep() {
        super.customServerAiStep();
        if (!(this.level() instanceof ServerLevel level)) return;

        this.bossEvent.setProgress(this.getHealth() / this.getMaxHealth());

        if (this.arenaCenter == null) {
            this.arenaCenter = this.blockPosition();
        }
        if (this.wardCooldownTicks > 0) {
            this.wardCooldownTicks--;
        }

        // Arena tether
        Vec3 c = Vec3.atCenterOf(this.arenaCenter);
        double dx = this.getX() - c.x;
        double dz = this.getZ() - c.z;
        double distSq = dx * dx + dz * dz;
        if (distSq > ARENA_BOSS_RADIUS * ARENA_BOSS_RADIUS) {
            double dist = Math.sqrt(distSq);
            double clamped = ARENA_BOSS_RADIUS - 1.0;
            this.teleportTo(c.x + dx / dist * clamped, c.y + 0.5, c.z + dz / dist * clamped);
            this.setDeltaMovement(Vec3.ZERO);
        }

        if (this.getTarget() != null && this.getTarget().isAlive()) {
            Vec3 tc = this.getTarget().position();
            double tdistSq = (tc.x - c.x) * (tc.x - c.x) + (tc.z - c.z) * (tc.z - c.z);
            if (tdistSq > ARENA_TARGET_RADIUS * ARENA_TARGET_RADIUS) {
                this.setTarget(null);
            }
        }

        // Out-of-combat passive regeneration after 30s
        this.ticksSinceAttacked++;
        if (this.ticksSinceAttacked >= PASSIVE_HEAL_DELAY_TICKS && this.getHealth() < this.getMaxHealth()) {
            if (this.ticksSinceAttacked % 20 == 0) {
                this.heal(4.0F);
            }
        }

        // Phase 2 transition at 50% HP
        if (this.getPhase() == 1 && this.getHealth() <= this.getMaxHealth() * 0.5F && this.attackState != AttackState.PHASE_TRANSITION) {
            this.entityData.set(DATA_PHASE, 2);
            this.attackState = AttackState.PHASE_TRANSITION;
            this.entityData.set(DATA_ATTACK_STATE, AttackState.PHASE_TRANSITION.ordinal());
            this.attackTick = 0;
            this.entityData.set(DATA_SPINNING, true);
            this.bossEvent.setColor(BossEvent.BossBarColor.YELLOW);
            level.playSound(null, this.blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 1.0F, 1.15F);
            for (Player p : level.getEntitiesOfClass(Player.class, this.getBoundingBox().inflate(24.0))) {
                p.displayClientMessage(Component.literal("§6[Джаггернаут] §c«Моя маска расколота... готовься к Всеобщему разрезу!»"), true);
            }
        }

        if (this.attackState != AttackState.NONE) {
            tickSpecialAttack(level);
            return;
        }

        if (this.actionCooldown > 0) {
            this.actionCooldown--;
            return;
        }

        LivingEntity target = this.getTarget();
        if (target == null || !target.isAlive()) {
            return;
        }

        startNextAttack(target);
    }

    private void startNextAttack(LivingEntity target) {
        this.attackTick = 0;
        if (this.getPhase() == 1) {
            int mod = this.attackIndex % 3;
            this.attackState = switch (mod) {
                case 0 -> AttackState.P1_BLADE_FURY;
                case 1 -> AttackState.P1_SWIFT_SLASH;
                default -> AttackState.P1_BLADE_WAVE;
            };
        } else {
            if (this.wardCooldownTicks <= 0 && this.getHealth() < this.getMaxHealth() * 0.45F) {
                this.attackState = AttackState.P2_SUMMON_WARD;
                this.wardCooldownTicks = 320;
            } else {
                int mod = this.attackIndex % 3;
                this.attackState = switch (mod) {
                    case 0 -> AttackState.P2_OMNISLASH;
                    case 1 -> AttackState.P2_TEMPEST_FURY;
                    default -> AttackState.P1_SWIFT_SLASH;
                };
            }
        }
        this.attackIndex++;
        this.entityData.set(DATA_ATTACK_STATE, this.attackState.ordinal());
    }

    private void tickSpecialAttack(ServerLevel level) {
        this.attackTick++;
        LivingEntity target = this.getTarget();

        switch (this.attackState) {
            case PHASE_TRANSITION -> {
                spawnRing(level, this.position().add(0, 0.4, 0), 3.5 + (this.attackTick * 0.12), 24, BLADE_GOLD);
                if (this.attackTick == 30) {
                    for (LivingEntity e : getArenaFoes(level, 6.0)) {
                        e.hurt(this.damageSources().mobAttack(this), 9.0F);
                        Vec3 push = e.position().subtract(this.position()).normalize().scale(0.95);
                        e.setDeltaMovement(push.x, 0.35, push.z);
                        e.hurtMarked = true;
                    }
                    level.sendParticles(ParticleTypes.EXPLOSION, this.getX(), this.getY() + 1.0, this.getZ(), 2, 0.3, 0.3, 0.3, 0);
                    spawnBossWard(level);
                    endAttack(35);
                }
            }
            case P1_BLADE_FURY, P2_TEMPEST_FURY -> {
                boolean p2 = this.attackState == AttackState.P2_TEMPEST_FURY;
                this.entityData.set(DATA_SPINNING, true);
                double radius = p2 ? 4.2 : 3.5;
                if (target != null && target.isAlive()) {
                    this.getNavigation().moveTo(target, p2 ? 1.45 : 1.3);
                }
                if (this.attackTick % 2 == 0) {
                    spawnRing(level, this.position().add(0, 0.9, 0), radius, 16, p2 ? CRIMSON_ARC : BLADE_GOLD);
                }
                if (this.attackTick % 8 == 0) {
                    level.playSound(null, this.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 0.9F, 1.35F);
                    for (LivingEntity e : getArenaFoes(level, radius)) {
                        e.hurt(this.damageSources().mobAttack(this), p2 ? 2.4F : 1.8F);
                    }
                }
                if (this.attackTick >= 56) {
                    endAttack(38);
                }
            }
            case P1_SWIFT_SLASH -> {
                if (this.attackTick == 1 && target != null) {
                    Vec3 dir = target.position().subtract(this.position());
                    Vec3 flat = new Vec3(dir.x, 0, dir.z).normalize();
                    this.setDeltaMovement(flat.x * 1.1, 0.25, flat.z * 1.1);
                    this.hurtMarked = true;
                    level.playSound(null, this.blockPosition(), SoundEvents.TRIDENT_RIPTIDE_2, SoundSource.HOSTILE, 1.0F, 1.2F);
                }
                if (this.attackTick == 10) {
                    this.swing(InteractionHand.MAIN_HAND);
                    spawnRing(level, this.position().add(0, 1.0, 0), 3.2, 22, CRIMSON_ARC);
                    level.playSound(null, this.blockPosition(), SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.HOSTILE, 1.1F, 0.95F);
                    for (LivingEntity e : getArenaFoes(level, 3.6)) {
                        e.hurt(this.damageSources().mobAttack(this), 8.5F);
                    }
                    endAttack(32);
                }
            }
            case P1_BLADE_WAVE -> {
                if (this.attackTick == 12 && target != null) {
                    Vec3 look = target.position().subtract(this.position()).normalize();
                    for (int a = -1; a <= 1; a++) {
                        double yaw = Math.atan2(look.z, look.x) + a * 0.34;
                        Vec3 dir = new Vec3(Math.cos(yaw), 0, Math.sin(yaw));
                        for (int step = 1; step <= 8; step++) {
                            Vec3 p = this.position().add(dir.scale(step * 1.1)).add(0, 1.0, 0);
                            level.sendParticles(BLADE_GOLD, p.x, p.y, p.z, 3, 0.15, 0.2, 0.15, 0.01);
                            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(p, p).inflate(1.2),
                                    ent -> ent != this && ent.isAlive() && !(ent instanceof JuggernautBossEntity))) {
                                e.hurt(this.damageSources().indirectMagic(this, this), 6.0F);
                            }
                        }
                    }
                    level.playSound(null, this.blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.HOSTILE, 0.9F, 1.3F);
                    endAttack(34);
                }
            }
            case P2_SUMMON_WARD -> {
                if (this.attackTick == 15) {
                    spawnBossWard(level);
                    endAttack(30);
                }
            }
            case P2_OMNISLASH -> {
                if (this.attackTick <= 14) {
                    if (this.attackTick % 3 == 0) {
                        level.sendParticles(WHITE_FLASH, this.getX(), this.getY() + 1.1, this.getZ(), 8, 0.4, 0.5, 0.4, 0.03);
                    }
                    if (this.attackTick == 1) {
                        level.playSound(null, this.blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 0.7F, 1.6F);
                    }
                } else {
                    int slashStep = this.attackTick - 15;
                    if (slashStep % 5 == 0 && slashStep <= 15) {
                        if (target != null && target.isAlive()) {
                            double ang = (slashStep / 5.0) * 1.8;
                            Vec3 dest = target.position().add(Math.cos(ang) * 1.7, 0.1, Math.sin(ang) * 1.7);
                            this.teleportTo(dest.x, dest.y, dest.z);
                            this.swing(InteractionHand.MAIN_HAND);
                            target.hurt(this.damageSources().mobAttack(this), 4.0F);
                            level.sendParticles(CRIMSON_ARC, target.getX(), target.getY() + 1.0, target.getZ(), 10, 0.4, 0.4, 0.4, 0.03);
                            level.playSound(null, this.blockPosition(), SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.HOSTILE, 1.0F, 1.35F);
                        }
                    }
                    if (slashStep >= 18) {
                        endAttack(44);
                    }
                }
            }
            default -> endAttack(25);
        }
    }

    private void spawnBossWard(ServerLevel level) {
        HealingWardEntity ward = ModEntities.HEALING_WARD.get().create(level);
        if (ward != null) {
            ward.moveTo(this.getX() + 1.6, this.getY() + 0.9, this.getZ() + 1.6, 0.0F, 0.0F);
            ward.configure(this.getUUID(), true, 100);
            level.addFreshEntity(ward);
            level.playSound(null, this.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 1.0F, 1.3F);
            for (Player p : level.getEntitiesOfClass(Player.class, this.getBoundingBox().inflate(22.0))) {
                p.displayClientMessage(Component.literal("§aДжаггернаут призвал Целебный тотем — сломайте его!"), true);
            }
        }
    }

    private List<LivingEntity> getArenaFoes(ServerLevel level, double radius) {
        return level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(radius, 2.5, radius),
                e -> e != this && e.isAlive() && !(e instanceof JuggernautBossEntity) && !(e instanceof HealingWardEntity));
    }

    private void endAttack(int nextCd) {
        this.entityData.set(DATA_SPINNING, false);
        this.entityData.set(DATA_ATTACK_STATE, 0);
        this.attackState = AttackState.NONE;
        this.attackTick = 0;
        this.actionCooldown = nextCd;
    }

    private static void spawnRing(ServerLevel level, Vec3 c, double r, int count, DustParticleOptions opt) {
        for (int i = 0; i < count; i++) {
            double a = (2.0 * Math.PI * i) / count;
            level.sendParticles(opt, c.x + Math.cos(a) * r, c.y, c.z + Math.sin(a) * r, 1, 0, 0, 0, 0);
        }
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        if (this.level() instanceof ServerLevel level) {
            int shards = 3 + this.random.nextInt(3);
            this.spawnAtLocation(new ItemStack(ModItems.JUGGERNAUT_ESSENCE.get(), shards));
            this.spawnAtLocation(new ItemStack(ModItems.JUGGERNAUT_KEY.get(), 1));
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Phase", this.getPhase());
        if (this.arenaCenter != null) {
            tag.putInt("ArenaX", this.arenaCenter.getX());
            tag.putInt("ArenaY", this.arenaCenter.getY());
            tag.putInt("ArenaZ", this.arenaCenter.getZ());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Phase")) {
            this.entityData.set(DATA_PHASE, Math.max(1, Math.min(2, tag.getInt("Phase"))));
            if (this.getPhase() == 2) {
                this.bossEvent.setColor(BossEvent.BossBarColor.YELLOW);
            }
        }
        if (tag.contains("ArenaX")) {
            this.arenaCenter = new BlockPos(tag.getInt("ArenaX"), tag.getInt("ArenaY"), tag.getInt("ArenaZ"));
        }
    }
}
