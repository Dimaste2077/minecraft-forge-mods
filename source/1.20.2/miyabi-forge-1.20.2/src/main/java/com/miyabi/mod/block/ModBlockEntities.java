package com.miyabi.mod.block;

import com.miyabi.mod.MiyabiMod;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, MiyabiMod.MODID);

    public static final RegistryObject<BlockEntityType<HoshimiBossChestBlockEntity>> HOSHIMI_BOSS_CHEST =
            BLOCK_ENTITIES.register("hoshimi_boss_chest", () -> BlockEntityType.Builder
                    .of(HoshimiBossChestBlockEntity::new, ModBlocks.HOSHIMI_BOSS_CHEST.get())
                    .build(null));
}
