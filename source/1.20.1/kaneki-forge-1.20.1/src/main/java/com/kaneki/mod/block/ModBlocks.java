package com.kaneki.mod.block;

import com.kaneki.mod.KanekiMod;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, KanekiMod.MODID);

    public static final RegistryObject<Block> AOGIRI_BOSS_CHEST = BLOCKS.register("aogiri_boss_chest",
            () -> new AogiriBossChestBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.COLOR_BLACK)
                            .strength(50.0F, 1200.0F)
                            .sound(SoundType.DEEPSLATE_BRICKS)
                            .lightLevel(state -> state.getValue(AogiriBossChestBlock.STATE) == 1 ? 12 : 6)
                            .noOcclusion()
            ));
}
