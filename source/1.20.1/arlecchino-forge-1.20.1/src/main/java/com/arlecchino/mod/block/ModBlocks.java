package com.arlecchino.mod.block;

import com.arlecchino.mod.ArlecchinoMod;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, ArlecchinoMod.MODID);

    public static final RegistryObject<Block> CRIMSON_BOSS_CHEST = BLOCKS.register("crimson_boss_chest",
            () -> new CrimsonBossChestBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.COLOR_BLACK)
                            .strength(50.0F, 1200.0F)
                            .sound(SoundType.DEEPSLATE_BRICKS)
                            .lightLevel(state -> state.getValue(CrimsonBossChestBlock.STATE) == 1 ? 12 : 6)
                            .noOcclusion()
            ));
}
