package com.zombiesiege.mod.block;

import com.zombiesiege.mod.ZombieSiegeMod;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, ZombieSiegeMod.MODID);

    /**
     * Compressed Stone: crafted from 9 regular stone blocks.
     * Immune to zombie hand-mining, but vulnerable to player pickaxes and explosions (such as zombie dynamite).
     */
    public static final RegistryObject<Block> COMPRESSED_STONE = BLOCKS.register("compressed_stone",
            () -> new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_GRAY)
                    .instrument(NoteBlockInstrument.BASEDRUM)
                    .requiresCorrectToolForDrops()
                    .strength(3.0F, 4.0F)
                    .sound(SoundType.STONE)));
}
