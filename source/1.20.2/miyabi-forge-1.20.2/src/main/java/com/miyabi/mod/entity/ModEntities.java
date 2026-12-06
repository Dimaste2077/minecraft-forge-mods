package com.miyabi.mod.entity;

import com.miyabi.mod.MiyabiMod;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, MiyabiMod.MODID);

    public static final RegistryObject<EntityType<TrainingDummyEntity>> TRAINING_DUMMY =
            ENTITY_TYPES.register("training_dummy", () -> EntityType.Builder.<TrainingDummyEntity>of(
                            TrainingDummyEntity::new, MobCategory.MISC)
                    .sized(0.6F, 1.975F)
                    .clientTrackingRange(10)
                    .build("training_dummy"));

    public static final RegistryObject<EntityType<MiyabiBossEntity>> MIYABI_BOSS =
            ENTITY_TYPES.register("miyabi_boss", () -> EntityType.Builder.<MiyabiBossEntity>of(
                            MiyabiBossEntity::new, MobCategory.MONSTER)
                    .sized(0.65F, 1.95F)
                    .fireImmune()
                    .clientTrackingRange(64)
                    .build("miyabi_boss"));
}
