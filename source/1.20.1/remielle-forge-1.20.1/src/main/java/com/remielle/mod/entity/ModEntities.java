package com.remielle.mod.entity;

import com.remielle.mod.RemielleMod;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, RemielleMod.MODID);

    public static final RegistryObject<EntityType<TrainingDummyEntity>> TRAINING_DUMMY =
            ENTITY_TYPES.register("training_dummy",
                    () -> EntityType.Builder.<TrainingDummyEntity>of(TrainingDummyEntity::new, MobCategory.MISC)
                            .sized(0.6F, 1.975F)
                            .clientTrackingRange(10)
                            .build("training_dummy"));

    public static final RegistryObject<EntityType<RemielleBossEntity>> REMIELLE_BOSS =
            ENTITY_TYPES.register("remielle_boss",
                    () -> EntityType.Builder.<RemielleBossEntity>of(RemielleBossEntity::new, MobCategory.MONSTER)
                            .sized(0.68F, 1.98F)
                            .fireImmune()
                            .clientTrackingRange(16)
                            .build("remielle_boss"));
}
