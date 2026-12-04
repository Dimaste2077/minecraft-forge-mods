package com.raiden.mod.worldgen;

import com.raiden.mod.RaidenMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public class ModStructures {
    public static final DeferredRegister<StructureType<?>> STRUCTURE_TYPES =
            DeferredRegister.create(Registries.STRUCTURE_TYPE, RaidenMod.MODID);

    public static final DeferredRegister<StructurePieceType> STRUCTURE_PIECES =
            DeferredRegister.create(Registries.STRUCTURE_PIECE, RaidenMod.MODID);

    public static final RegistryObject<StructureType<EternityShrineStructure>> ETERNITY_SHRINE =
            STRUCTURE_TYPES.register("eternity_shrine", () -> () -> EternityShrineStructure.CODEC);

    public static final RegistryObject<StructurePieceType> ETERNITY_SHRINE_PIECE =
            STRUCTURE_PIECES.register("eternity_shrine_piece", () -> EternityShrinePiece::new);
}
