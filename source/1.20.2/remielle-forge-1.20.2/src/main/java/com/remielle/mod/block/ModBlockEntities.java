package com.remielle.mod.block;

import com.remielle.mod.RemielleMod;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, RemielleMod.MODID);

    public static final RegistryObject<BlockEntityType<RemielleBossChestBlockEntity>> REMIELLE_BOSS_CHEST =
            BLOCK_ENTITIES.register("remielle_boss_chest",
                    () -> BlockEntityType.Builder.of(RemielleBossChestBlockEntity::new, ModBlocks.REMIELLE_BOSS_CHEST.get()).build(null));
}
