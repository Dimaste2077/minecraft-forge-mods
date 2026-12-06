package com.ronova.mod.block;

import com.ronova.mod.RonovaMod;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, RonovaMod.MODID);

    public static final RegistryObject<BlockEntityType<DeathBossChestBlockEntity>> DEATH_BOSS_CHEST =
            BLOCK_ENTITIES.register("death_boss_chest", () -> BlockEntityType.Builder
                    .of(DeathBossChestBlockEntity::new, ModBlocks.DEATH_BOSS_CHEST.get())
                    .build(null));
}
