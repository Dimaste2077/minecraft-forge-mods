package com.juggernaut.mod.worldgen;

import com.juggernaut.mod.JuggernautMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public class ModStructures {
    public static final DeferredRegister<StructureType<?>> STRUCTURE_TYPES =
            DeferredRegister.create(Registries.STRUCTURE_TYPE, JuggernautMod.MODID);

    public static final DeferredRegister<StructurePieceType> STRUCTURE_PIECES =
            DeferredRegister.create(Registries.STRUCTURE_PIECE, JuggernautMod.MODID);

    public static final RegistryObject<StructureType<IsleTempleStructure>> ISLE_TEMPLE =
            STRUCTURE_TYPES.register("isle_temple", () -> () -> IsleTempleStructure.CODEC);

    public static final RegistryObject<StructurePieceType> ISLE_TEMPLE_PIECE =
            STRUCTURE_PIECES.register("isle_temple_piece", () -> IsleTemplePiece::new);
}
