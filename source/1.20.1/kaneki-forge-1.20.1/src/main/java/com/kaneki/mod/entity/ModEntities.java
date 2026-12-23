package com.kaneki.mod.entity;

import com.kaneki.mod.KanekiMod;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, KanekiMod.MODID);

    public static final RegistryObject<EntityType<TrainingDummyEntity>> TRAINING_DUMMY =
            ENTITY_TYPES.register("training_dummy",
                    () -> EntityType.Builder.<TrainingDummyEntity>of(TrainingDummyEntity::new, MobCategory.MISC)
                            .sized(0.6F, 1.975F)
                            .clientTrackingRange(10)
                            .build("training_dummy"));

    public static final RegistryObject<EntityType<KanekiBossEntity>> KANEKI_BOSS =
            ENTITY_TYPES.register("kaneki_boss",
                    () -> EntityType.Builder.<KanekiBossEntity>of(KanekiBossEntity::new, MobCategory.MONSTER)
                            .sized(0.68F, 1.98F)
                            .fireImmune()
                            .clientTrackingRange(16)
                            .build("kaneki_boss"));
}
