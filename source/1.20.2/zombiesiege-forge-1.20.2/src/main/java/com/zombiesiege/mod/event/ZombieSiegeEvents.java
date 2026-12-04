package com.zombiesiege.mod.event;

import com.zombiesiege.mod.ZombieSiegeMod;
import com.zombiesiege.mod.ai.CreeperBomberGoal;
import com.zombiesiege.mod.ai.CreeperLeapGoal;
import com.zombiesiege.mod.ai.SkeletonAirstrikeGoal;
import com.zombiesiege.mod.ai.SpiderWebSpitGoal;
import com.zombiesiege.mod.ai.ZombieGroupGoal;
import com.zombiesiege.mod.ai.ZombiePackRallyGoal;
import com.zombiesiege.mod.ai.ZombieSiegeGoal;
import com.zombiesiege.mod.item.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.SwellGoal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.animal.SnowGolem;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

@Mod.EventBusSubscriber(modid = ZombieSiegeMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class ZombieSiegeEvents {
    public static final String TAG_INIT = "zombiesiege_init";
    public static final String TAG_DYNAMITE = "zombiesiege_dynamite";
    public static final String TAG_GROUP_MEMBER = "zombiesiege_group_member";
    private static final String TAG_CREEPER_INIT = "zombiesiege_creeper_init";
    public static final String TAG_BOMBER_CREEPER = "zombiesiege_bomber_creeper";
    private static final String TAG_SKELETON_INIT = "zombiesiege_skeleton_init";
    public static final String TAG_SKELETON_AIRSTRIKE = "zombiesiege_skeleton_airstrike";

    private static final float BOMBER_CHANCE = 0.05F;
    private static final float AIRSTRIKE_SKELETON_CHANCE = 0.05F;

    @SubscribeEvent
    public static void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide) return;
        if (!(event.getLevel() instanceof ServerLevel serverLevel)) return;

        if (event.getEntity() instanceof Creeper creeper) {
            initCreeper(creeper);
            return;
        }

        if (event.getEntity() instanceof AbstractSkeleton skeleton) {
            initSkeleton(skeleton);
            return;
        }

        if (event.getEntity() instanceof Spider spider) {
            initSpider(spider);
            return;
        }

        if (!(event.getEntity() instanceof Zombie zombie)) return;

        CompoundTag data = zombie.getPersistentData();
        boolean firstInit = !data.getBoolean(TAG_INIT);
        if (firstInit) {
            data.putBoolean(TAG_INIT, true);
            boolean isBomber = zombie.getRandom().nextFloat() < BOMBER_CHANCE;
            data.putInt(TAG_DYNAMITE, isBomber ? 1 : 0);
            if (isBomber && zombie.getOffhandItem().isEmpty()) {
                zombie.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(ModItems.DYNAMITE.get()));
                zombie.setDropChance(EquipmentSlot.OFFHAND, 0.0F);
            }

            if (!data.getBoolean(TAG_GROUP_MEMBER) && isGroupEligible(zombie.getType())) {
                data.putBoolean(TAG_GROUP_MEMBER, true);
                spawnZombiePack(serverLevel, zombie);
            }
        }

        boolean hasRallyGoal = zombie.goalSelector.getAvailableGoals().stream()
                .anyMatch(wrapped -> wrapped.getGoal() instanceof ZombiePackRallyGoal);
        if (!hasRallyGoal) {
            zombie.goalSelector.addGoal(0, new ZombiePackRallyGoal(zombie));
        }

        boolean hasSiegeGoal = zombie.goalSelector.getAvailableGoals().stream()
                .anyMatch(wrapped -> wrapped.getGoal() instanceof ZombieSiegeGoal);
        if (!hasSiegeGoal) {
            zombie.goalSelector.addGoal(1, new ZombieSiegeGoal(zombie));
        }

        boolean hasGroupGoal = zombie.goalSelector.getAvailableGoals().stream()
                .anyMatch(wrapped -> wrapped.getGoal() instanceof ZombieGroupGoal);
        if (!hasGroupGoal) {
            zombie.goalSelector.addGoal(5, new ZombieGroupGoal(zombie));
        }

        // Zombies are hostile to all living entities (except other zombies and armor stands/dummies)
        boolean hasAllHostileTargetGoal = zombie.targetSelector.getAvailableGoals().stream()
                .anyMatch(wrapped -> wrapped.getGoal() instanceof AllEntitiesTargetGoal);
        if (!hasAllHostileTargetGoal) {
            zombie.targetSelector.addGoal(3, new AllEntitiesTargetGoal(zombie));
        }
    }

    private static void initCreeper(Creeper creeper) {
        CompoundTag data = creeper.getPersistentData();
        if (!data.getBoolean(TAG_CREEPER_INIT)) {
            data.putBoolean(TAG_CREEPER_INIT, true);
            boolean isBomber = creeper.getRandom().nextFloat() < BOMBER_CHANCE;
            data.putBoolean(TAG_BOMBER_CREEPER, isBomber);
            if (isBomber) {
                creeper.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.TNT));
                creeper.setDropChance(EquipmentSlot.HEAD, 0.0F);
            }
        }

        if (isBomberCreeper(creeper)) {
            if (!creeper.getItemBySlot(EquipmentSlot.HEAD).is(Items.TNT)) {
                creeper.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.TNT));
                creeper.setDropChance(EquipmentSlot.HEAD, 0.0F);
            }
            creeper.setSwellDir(-1);

            List<Goal> toRemove = new ArrayList<>();
            for (WrappedGoal wrapped : creeper.goalSelector.getAvailableGoals()) {
                Goal goal = wrapped.getGoal();
                if (goal instanceof SwellGoal || goal instanceof MeleeAttackGoal) {
                    toRemove.add(goal);
                }
            }
            for (Goal goal : toRemove) {
                creeper.goalSelector.removeGoal(goal);
            }

            boolean hasBomberGoal = creeper.goalSelector.getAvailableGoals().stream()
                    .anyMatch(wrapped -> wrapped.getGoal() instanceof CreeperBomberGoal);
            if (!hasBomberGoal) {
                creeper.goalSelector.addGoal(2, new CreeperBomberGoal(creeper));
            }
        } else {
            boolean hasLeapGoal = creeper.goalSelector.getAvailableGoals().stream()
                    .anyMatch(wrapped -> wrapped.getGoal() instanceof CreeperLeapGoal);
            if (!hasLeapGoal) {
                creeper.goalSelector.addGoal(1, new CreeperLeapGoal(creeper));
            }
        }
    }

    private static boolean isBomberCreeper(Creeper creeper) {
        return creeper.getPersistentData().getBoolean(TAG_BOMBER_CREEPER)
                || creeper.getItemBySlot(EquipmentSlot.HEAD).is(Items.TNT);
    }

    @SubscribeEvent
    public static void onExplosionStart(ExplosionEvent.Start event) {
        if (event.getExplosion().getExploder() instanceof Creeper creeper && isBomberCreeper(creeper)) {
            event.setCanceled(true);
            creeper.setSwellDir(-1);
        }
    }

    private static void initSkeleton(AbstractSkeleton skeleton) {
        CompoundTag data = skeleton.getPersistentData();
        if (!data.getBoolean(TAG_SKELETON_INIT)) {
            data.putBoolean(TAG_SKELETON_INIT, true);
            boolean canAirstrike = skeleton.getRandom().nextFloat() < AIRSTRIKE_SKELETON_CHANCE;
            data.putBoolean(TAG_SKELETON_AIRSTRIKE, canAirstrike);
        }

        if (data.getBoolean(TAG_SKELETON_AIRSTRIKE)) {
            boolean hasGoal = skeleton.goalSelector.getAvailableGoals().stream()
                    .anyMatch(wrapped -> wrapped.getGoal() instanceof SkeletonAirstrikeGoal);
            if (!hasGoal) {
                skeleton.goalSelector.addGoal(1, new SkeletonAirstrikeGoal(skeleton));
            }
        }
    }

    private static void initSpider(Spider spider) {
        boolean hasWebGoal = spider.goalSelector.getAvailableGoals().stream()
                .anyMatch(wrapped -> wrapped.getGoal() instanceof SpiderWebSpitGoal);
        if (!hasWebGoal) {
            spider.goalSelector.addGoal(2, new SpiderWebSpitGoal(spider));
        }
    }

    private static class AllEntitiesTargetGoal extends NearestAttackableTargetGoal<LivingEntity> {
        public AllEntitiesTargetGoal(Zombie zombie) {
            super(zombie, LivingEntity.class, 35, true, false,
                    target -> isValidSiegeTarget(zombie, target));
        }

        private static boolean isValidSiegeTarget(Zombie zombie, LivingEntity target) {
            if (!target.isAlive() || target instanceof Zombie || target instanceof ArmorStand) {
                return false;
            }
            if (target instanceof Player p) {
                return !p.isCreative() && !p.isSpectator();
            }
            // Only engage non-player mobs when a player is nearby to avoid cave AI lag
            boolean isCombatOrTownMob = target instanceof Enemy
                    || target instanceof AbstractVillager
                    || target instanceof IronGolem
                    || target instanceof SnowGolem;
            return isCombatOrTownMob
                    && zombie.level().hasNearbyAlivePlayer(zombie.getX(), zombie.getY(), zombie.getZ(), 64.0D);
        }
    }

    private static boolean isGroupEligible(EntityType<?> type) {
        return type == EntityType.ZOMBIE
                || type == EntityType.HUSK
                || type == EntityType.DROWNED
                || type == EntityType.ZOMBIE_VILLAGER;
    }

    private static void spawnZombiePack(ServerLevel level, Zombie leader) {
        if (!level.hasNearbyAlivePlayer(leader.getX(), leader.getY(), leader.getZ(), 96.0D)) {
            return;
        }
        int existingNearby = level.getEntitiesOfClass(Zombie.class,
                leader.getBoundingBox().inflate(28.0)).size();
        if (existingNearby >= 14) {
            return;
        }

        // Guaranteed group of 3 (leader + 2 companions), randomly up to 6 (leader + 5)
        int extraCount = 2;
        if (leader.getRandom().nextFloat() < 0.45F) {
            extraCount += 1 + leader.getRandom().nextInt(3);
        }

        for (int i = 0; i < extraCount; i++) {
            BlockPos spawnPos = findCompanionPos(level, leader.blockPosition(), leader);
            if (spawnPos == null) {
                spawnPos = leader.blockPosition();
            }

            Entity created = leader.getType().create(level);
            if (!(created instanceof Zombie companion)) continue;

            // Mark as group member BEFORE addFreshEntity so it never chains recursively
            companion.getPersistentData().putBoolean(TAG_GROUP_MEMBER, true);
            companion.moveTo(
                    spawnPos.getX() + 0.5,
                    spawnPos.getY(),
                    spawnPos.getZ() + 0.5,
                    leader.getRandom().nextFloat() * 360.0F,
                    0.0F
            );
            companion.finalizeSpawn(level, level.getCurrentDifficultyAt(spawnPos),
                    MobSpawnType.REINFORCEMENT, null, null);
            level.addFreshEntity(companion);
        }
    }

    @Nullable
    private static BlockPos findCompanionPos(ServerLevel level, BlockPos center, Zombie leader) {
        for (int attempt = 0; attempt < 8; attempt++) {
            double angle = leader.getRandom().nextDouble() * Math.PI * 2.0;
            double dist = 1.5 + leader.getRandom().nextDouble() * 2.8;
            int x = center.getX() + (int) Math.round(Math.cos(angle) * dist);
            int z = center.getZ() + (int) Math.round(Math.sin(angle) * dist);
            for (int dy = 2; dy >= -2; dy--) {
                BlockPos pos = new BlockPos(x, center.getY() + dy, z);
                boolean feetFree = level.getBlockState(pos).getCollisionShape(level, pos) == Shapes.empty();
                boolean headFree = level.getBlockState(pos.above()).getCollisionShape(level, pos.above()) == Shapes.empty();
                boolean floorSolid = level.getBlockState(pos.below()).getCollisionShape(level, pos.below()) != Shapes.empty();
                if (feetFree && headFree && floorSolid) {
                    return pos;
                }
            }
        }
        return null;
    }
}
