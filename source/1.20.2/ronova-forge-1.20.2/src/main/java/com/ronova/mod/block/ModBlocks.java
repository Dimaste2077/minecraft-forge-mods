package com.ronova.mod.block;

import com.ronova.mod.RonovaMod;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, RonovaMod.MODID);

    public static final RegistryObject<Block> DEATH_BOSS_CHEST = BLOCKS.register("death_boss_chest",
            () -> new DeathBossChestBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BLACK)
                    .strength(-1.0F, 3600000.0F)
                    .sound(SoundType.METAL)
                    .lightLevel(state -> state.getValue(DeathBossChestBlock.STATE) == 1 ? 12 : 7)
                    .noOcclusion()));
}
