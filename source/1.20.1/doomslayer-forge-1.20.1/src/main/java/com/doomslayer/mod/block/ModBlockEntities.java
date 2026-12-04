package com.doomslayer.mod.block;

import com.doomslayer.mod.DoomSlayerMod;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, DoomSlayerMod.MODID);

    public static final RegistryObject<BlockEntityType<HellBossChestBlockEntity>> HELL_BOSS_CHEST =
            BLOCK_ENTITIES.register("hell_boss_chest",
                    () -> BlockEntityType.Builder.of(
                            HellBossChestBlockEntity::new,
                            ModBlocks.HELL_BOSS_CHEST.get()
                    ).build(null));
}
