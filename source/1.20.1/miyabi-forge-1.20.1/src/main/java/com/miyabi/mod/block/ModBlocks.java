package com.miyabi.mod.block;

import com.miyabi.mod.MiyabiMod;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, MiyabiMod.MODID);

    public static final RegistryObject<Block> HOSHIMI_BOSS_CHEST = BLOCKS.register("hoshimi_boss_chest",
            () -> new HoshimiBossChestBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BLACK)
                    .strength(-1.0F, 3600000.0F)
                    .sound(SoundType.METAL)
                    .lightLevel(state -> state.getValue(HoshimiBossChestBlock.STATE) == 1 ? 12 : 7)
                    .noOcclusion()));
}
