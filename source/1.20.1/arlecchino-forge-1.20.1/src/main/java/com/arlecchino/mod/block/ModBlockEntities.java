package com.arlecchino.mod.block;

import com.arlecchino.mod.ArlecchinoMod;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, ArlecchinoMod.MODID);

    public static final RegistryObject<BlockEntityType<CrimsonBossChestBlockEntity>> CRIMSON_BOSS_CHEST =
            BLOCK_ENTITIES.register("crimson_boss_chest",
                    () -> BlockEntityType.Builder.of(CrimsonBossChestBlockEntity::new, ModBlocks.CRIMSON_BOSS_CHEST.get()).build(null));
}
