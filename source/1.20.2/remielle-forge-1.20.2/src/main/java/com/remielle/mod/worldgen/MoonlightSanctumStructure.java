package com.remielle.mod.worldgen;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

import java.util.Optional;

public class MoonlightSanctumStructure extends Structure {
    public static final Codec<MoonlightSanctumStructure> CODEC = simpleCodec(MoonlightSanctumStructure::new);

    public MoonlightSanctumStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        int centerX = context.chunkPos().getMiddleBlockX();
        int centerZ = context.chunkPos().getMiddleBlockZ();

        int surfaceY = context.chunkGenerator().getFirstOccupiedHeight(
                centerX,
                centerZ,
                Heightmap.Types.WORLD_SURFACE_WG,
                context.heightAccessor(),
                context.randomState()
        );

        int y = Math.max(surfaceY, context.chunkGenerator().getSeaLevel() + 1);
        Holder<Biome> biome = context.biomeSource().getNoiseBiome(
                centerX >> 2, y >> 2, centerZ >> 2, context.randomState().sampler());
        if (isCaveBiome(biome)) {
            return Optional.empty();
        }
        if (context.random().nextFloat() >= 0.20F) {
            return Optional.empty();
        }

        BlockPos center = new BlockPos(centerX, y, centerZ);
        return Optional.of(new GenerationStub(center, builder ->
                builder.addPiece(new MoonlightSanctumPiece(center))));
    }

    private static boolean isCaveBiome(Holder<Biome> biome) {
        if (biome.is(Biomes.DRIPSTONE_CAVES) || biome.is(Biomes.LUSH_CAVES) || biome.is(Biomes.DEEP_DARK)) {
            return true;
        }
        return biome.unwrapKey()
                .map(k -> k.location().getPath().contains("cave") || k.location().getPath().contains("deep_dark"))
                .orElse(false);
    }

    @Override
    public StructureType<?> type() {
        return ModStructures.MOONLIGHT_SANCTUM.get();
    }
}
