package com.juggernaut.mod.block;

import com.juggernaut.mod.JuggernautMod;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, JuggernautMod.MODID);

    public static final RegistryObject<BlockEntityType<JuggernautBossChestBlockEntity>> JUGGERNAUT_BOSS_CHEST =
            BLOCK_ENTITIES.register("juggernaut_boss_chest",
                    () -> BlockEntityType.Builder.of(
                            JuggernautBossChestBlockEntity::new,
                            ModBlocks.JUGGERNAUT_BOSS_CHEST.get()
                    ).build(null));
}
