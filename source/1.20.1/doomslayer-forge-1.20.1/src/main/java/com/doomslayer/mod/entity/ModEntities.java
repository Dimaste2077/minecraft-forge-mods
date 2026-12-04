package com.doomslayer.mod.entity;

import com.doomslayer.mod.DoomSlayerMod;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, DoomSlayerMod.MODID);

    public static final RegistryObject<EntityType<CrucibleChainEntity>> CRUCIBLE_CHAIN =
            ENTITY_TYPES.register("crucible_chain",
                    () -> EntityType.Builder.<CrucibleChainEntity>of(CrucibleChainEntity::new, MobCategory.MISC)
                            .sized(0.35F, 0.35F)
                            .clientTrackingRange(12)
                            .updateInterval(1)
                            .build("crucible_chain"));

    public static final RegistryObject<EntityType<DoomBossEntity>> DOOM_BOSS =
            ENTITY_TYPES.register("doom_boss",
                    () -> EntityType.Builder.<DoomBossEntity>of(DoomBossEntity::new, MobCategory.MONSTER)
                            .sized(0.68F, 1.98F)
                            .fireImmune()
                            .clientTrackingRange(16)
                            .build("doom_boss"));
}
