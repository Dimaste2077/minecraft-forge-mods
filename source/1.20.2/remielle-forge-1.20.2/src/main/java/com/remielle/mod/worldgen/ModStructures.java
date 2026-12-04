package com.remielle.mod.worldgen;

import com.remielle.mod.RemielleMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public class ModStructures {
    public static final DeferredRegister<StructureType<?>> STRUCTURE_TYPES =
            DeferredRegister.create(Registries.STRUCTURE_TYPE, RemielleMod.MODID);

    public static final DeferredRegister<StructurePieceType> STRUCTURE_PIECES =
            DeferredRegister.create(Registries.STRUCTURE_PIECE, RemielleMod.MODID);

    public static final RegistryObject<StructureType<MoonlightSanctumStructure>> MOONLIGHT_SANCTUM =
            STRUCTURE_TYPES.register("moonlight_sanctum", () -> () -> MoonlightSanctumStructure.CODEC);

    public static final RegistryObject<StructurePieceType> MOONLIGHT_SANCTUM_PIECE =
            STRUCTURE_PIECES.register("moonlight_sanctum_piece", () -> MoonlightSanctumPiece::new);
}
