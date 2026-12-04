package com.juggernaut.mod.entity;

import com.juggernaut.mod.JuggernautMod;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, JuggernautMod.MODID);

    public static final RegistryObject<EntityType<TrainingDummyEntity>> TRAINING_DUMMY =
            ENTITY_TYPES.register("training_dummy",
                    () -> EntityType.Builder.of(TrainingDummyEntity::new, MobCategory.MISC)
                            .sized(0.6F, 1.95F)
                            .clientTrackingRange(10)
                            .build("training_dummy"));

    public static final RegistryObject<EntityType<HealingWardEntity>> HEALING_WARD =
            ENTITY_TYPES.register("healing_ward",
                    () -> EntityType.Builder.of(HealingWardEntity::new, MobCategory.MISC)
                            .sized(0.55F, 0.85F)
                            .clientTrackingRange(12)
                            .build("healing_ward"));

    public static final RegistryObject<EntityType<JuggernautBossEntity>> JUGGERNAUT_BOSS =
            ENTITY_TYPES.register("juggernaut_boss",
                    () -> EntityType.Builder.of(JuggernautBossEntity::new, MobCategory.MONSTER)
                            .sized(0.65F, 1.95F)
                            .clientTrackingRange(16)
                            .build("juggernaut_boss"));
}
