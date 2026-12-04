package com.raiden.mod.entity;

import com.raiden.mod.RaidenMod;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, RaidenMod.MODID);

    public static final RegistryObject<EntityType<TrainingDummyEntity>> TRAINING_DUMMY =
            ENTITY_TYPES.register("training_dummy",
                    () -> EntityType.Builder.<TrainingDummyEntity>of(TrainingDummyEntity::new, MobCategory.MISC)
                            .sized(0.6F, 1.975F)
                            .clientTrackingRange(10)
                            .build("training_dummy"));

    public static final RegistryObject<EntityType<RaidenBossEntity>> RAIDEN_BOSS =
            ENTITY_TYPES.register("raiden_boss",
                    () -> EntityType.Builder.<RaidenBossEntity>of(RaidenBossEntity::new, MobCategory.MONSTER)
                            .sized(0.68F, 1.98F)
                            .fireImmune()
                            .clientTrackingRange(16)
                            .build("raiden_boss"));
}
