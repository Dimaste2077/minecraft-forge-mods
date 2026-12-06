package com.ronova.mod.entity;

import com.ronova.mod.RonovaMod;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, RonovaMod.MODID);

    public static final RegistryObject<EntityType<TrainingDummyEntity>> TRAINING_DUMMY =
            ENTITY_TYPES.register("training_dummy", () -> EntityType.Builder.<TrainingDummyEntity>of(
                            TrainingDummyEntity::new, MobCategory.MISC)
                    .sized(0.6F, 1.975F)
                    .clientTrackingRange(10)
                    .build("training_dummy"));

    public static final RegistryObject<EntityType<CrimsonEyeProjectileEntity>> CRIMSON_EYE_PROJECTILE =
            ENTITY_TYPES.register("crimson_eye_projectile", () -> EntityType.Builder.<CrimsonEyeProjectileEntity>of(
                            CrimsonEyeProjectileEntity::new, MobCategory.MISC)
                    .sized(0.45F, 0.45F)
                    .clientTrackingRange(16)
                    .updateInterval(2)
                    .build("crimson_eye_projectile"));

    public static final RegistryObject<EntityType<CrimsonRiftEntity>> CRIMSON_RIFT =
            ENTITY_TYPES.register("crimson_rift", () -> EntityType.Builder.<CrimsonRiftEntity>of(
                            CrimsonRiftEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F)
                    .clientTrackingRange(64)
                    .updateInterval(10)
                    .build("crimson_rift"));

    public static final RegistryObject<EntityType<RonovaBossEntity>> RONOVA_BOSS =
            ENTITY_TYPES.register("ronova_boss", () -> EntityType.Builder.<RonovaBossEntity>of(
                            RonovaBossEntity::new, MobCategory.MONSTER)
                    .sized(0.65F, 1.95F)
                    .fireImmune()
                    .clientTrackingRange(64)
                    .build("ronova_boss"));
}
