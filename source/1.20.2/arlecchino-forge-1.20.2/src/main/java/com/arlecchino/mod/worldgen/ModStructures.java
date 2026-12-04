package com.arlecchino.mod.worldgen;

import com.arlecchino.mod.ArlecchinoMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public class ModStructures {
    public static final DeferredRegister<StructureType<?>> STRUCTURE_TYPES =
            DeferredRegister.create(Registries.STRUCTURE_TYPE, ArlecchinoMod.MODID);

    public static final DeferredRegister<StructurePieceType> STRUCTURE_PIECES =
            DeferredRegister.create(Registries.STRUCTURE_PIECE, ArlecchinoMod.MODID);

    public static final RegistryObject<StructureType<CrimsonSanctumStructure>> CRIMSON_SANCTUM =
            STRUCTURE_TYPES.register("crimson_sanctum", () -> () -> CrimsonSanctumStructure.CODEC);

    public static final RegistryObject<StructurePieceType> CRIMSON_SANCTUM_PIECE =
            STRUCTURE_PIECES.register("crimson_sanctum_piece", () -> CrimsonSanctumPiece::new);
}
