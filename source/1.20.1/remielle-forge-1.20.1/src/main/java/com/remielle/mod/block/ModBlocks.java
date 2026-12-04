package com.remielle.mod.block;

import com.remielle.mod.RemielleMod;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, RemielleMod.MODID);

    public static final RegistryObject<Block> REMIELLE_BOSS_CHEST = BLOCKS.register("remielle_boss_chest",
            () -> new RemielleBossChestBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.COLOR_MAGENTA)
                            .strength(50.0F, 1200.0F)
                            .sound(SoundType.AMETHYST)
                            .lightLevel(state -> state.getValue(RemielleBossChestBlock.STATE) == 1 ? 12 : 7)
                            .noOcclusion()
            ));
}
