package com.arlecchino.mod.entity;

import com.arlecchino.mod.ArlecchinoMod;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, ArlecchinoMod.MODID);

    public static final RegistryObject<EntityType<TrainingDummyEntity>> TRAINING_DUMMY =
            ENTITY_TYPES.register("training_dummy",
                    () -> EntityType.Builder.<TrainingDummyEntity>of(TrainingDummyEntity::new, MobCategory.MISC)
                            .sized(0.6F, 1.975F)
                            .clientTrackingRange(10)
                            .build("training_dummy"));

    public static final RegistryObject<EntityType<ThrownScytheEntity>> THROWN_SCYTHE =
            ENTITY_TYPES.register("thrown_scythe",
                    () -> EntityType.Builder.<ThrownScytheEntity>of(ThrownScytheEntity::new, MobCategory.MISC)
                            .sized(0.65F, 0.65F)
                            .clientTrackingRange(8)
                            .updateInterval(1)
                            .build("thrown_scythe"));

    public static final RegistryObject<EntityType<ArlecchinoBossEntity>> ARLECCHINO_BOSS =
            ENTITY_TYPES.register("arlecchino_boss",
                    () -> EntityType.Builder.<ArlecchinoBossEntity>of(ArlecchinoBossEntity::new, MobCategory.MONSTER)
                            .sized(0.68F, 1.98F)
                            .fireImmune()
                            .clientTrackingRange(16)
                            .build("arlecchino_boss"));
}
