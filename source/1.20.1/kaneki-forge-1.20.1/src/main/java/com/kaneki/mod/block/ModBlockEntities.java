package com.kaneki.mod.block;

import com.kaneki.mod.KanekiMod;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, KanekiMod.MODID);

    public static final RegistryObject<BlockEntityType<AogiriBossChestBlockEntity>> AOGIRI_BOSS_CHEST =
            BLOCK_ENTITIES.register("aogiri_boss_chest",
                    () -> BlockEntityType.Builder.of(AogiriBossChestBlockEntity::new, ModBlocks.AOGIRI_BOSS_CHEST.get()).build(null));
}
