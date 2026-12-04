package com.raiden.mod.block;

import com.raiden.mod.RaidenMod;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, RaidenMod.MODID);

    public static final RegistryObject<Block> ETERNITY_BOSS_CHEST = BLOCKS.register("eternity_boss_chest",
            () -> new EternityBossChestBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.COLOR_PURPLE)
                            .strength(50.0F, 1200.0F)
                            .sound(SoundType.AMETHYST)
                            .lightLevel(state -> state.getValue(EternityBossChestBlock.STATE) == 1 ? 12 : 7)
                            .noOcclusion()
            ));
}
