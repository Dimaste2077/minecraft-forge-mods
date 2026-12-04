package com.zombiesiege.mod.entity;

import com.zombiesiege.mod.ZombieSiegeMod;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, ZombieSiegeMod.MODID);

    public static final RegistryObject<EntityType<ThrownDynamiteEntity>> THROWN_DYNAMITE =
            ENTITY_TYPES.register("thrown_dynamite",
                    () -> EntityType.Builder.<ThrownDynamiteEntity>of(ThrownDynamiteEntity::new, MobCategory.MISC)
                            .sized(0.28F, 0.28F)
                            .clientTrackingRange(8)
                            .updateInterval(10)
                            .build("thrown_dynamite"));

    public static final RegistryObject<EntityType<ThrownWebEntity>> THROWN_WEB =
            ENTITY_TYPES.register("thrown_web",
                    () -> EntityType.Builder.<ThrownWebEntity>of(ThrownWebEntity::new, MobCategory.MISC)
                            .sized(0.28F, 0.28F)
                            .clientTrackingRange(6)
                            .updateInterval(10)
                            .build("thrown_web"));
}
