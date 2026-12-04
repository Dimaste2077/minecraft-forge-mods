package com.doomslayer.mod.block;

import com.doomslayer.mod.DoomSlayerMod;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, DoomSlayerMod.MODID);

    public static final RegistryObject<Block> HELL_BOSS_CHEST = BLOCKS.register("hell_boss_chest",
            () -> new HellBossChestBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.COLOR_RED)
                            .strength(50.0F, 1200.0F)
                            .sound(SoundType.NETHERITE_BLOCK)
                            .lightLevel(state -> state.getValue(HellBossChestBlock.STATE) == 1 ? 13 : 8)
                            .noOcclusion()
            ));
}
