package com.raiden.mod.block;

import com.raiden.mod.RaidenMod;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, RaidenMod.MODID);

    public static final RegistryObject<BlockEntityType<EternityBossChestBlockEntity>> ETERNITY_BOSS_CHEST =
            BLOCK_ENTITIES.register("eternity_boss_chest",
                    () -> BlockEntityType.Builder.of(EternityBossChestBlockEntity::new, ModBlocks.ETERNITY_BOSS_CHEST.get()).build(null));
}
