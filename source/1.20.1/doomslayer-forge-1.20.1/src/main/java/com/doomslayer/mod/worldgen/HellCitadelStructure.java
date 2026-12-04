package com.doomslayer.mod.worldgen;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

import java.util.Optional;

public class HellCitadelStructure extends Structure {
    public static final Codec<HellCitadelStructure> CODEC = simpleCodec(HellCitadelStructure::new);

    public HellCitadelStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        // 30% spawn chance across any Nether biome
        if (context.random().nextFloat() >= 0.30F) {
            return Optional.empty();
        }

        int centerX = context.chunkPos().getMiddleBlockX();
        int centerZ = context.chunkPos().getMiddleBlockZ();

        NoiseColumn column = context.chunkGenerator().getBaseColumn(
                centerX, centerZ, context.heightAccessor(), context.randomState());

        // Scan Nether cavern column above lava sea (y=31) and well below bedrock ceiling (y=127)
        int chosenY = 38;
        for (int y = 34; y <= 92; y++) {
            BlockState floor = column.getBlock(y);
            if (!floor.isAir() && floor.getFluidState().isEmpty()) {
                boolean openSpace = true;
                for (int dy = 1; dy <= 8; dy++) {
                    if (!column.getBlock(y + dy).isAir()) {
                        openSpace = false;
                        break;
                    }
                }
                if (openSpace) {
                    chosenY = y;
                    break;
                }
            }
        }

        BlockPos center = new BlockPos(centerX, chosenY, centerZ);
        return Optional.of(new GenerationStub(center, builder ->
                builder.addPiece(new HellCitadelPiece(center))));
    }

    @Override
    public StructureType<?> type() {
        return ModStructures.HELL_CITADEL.get();
    }
}
