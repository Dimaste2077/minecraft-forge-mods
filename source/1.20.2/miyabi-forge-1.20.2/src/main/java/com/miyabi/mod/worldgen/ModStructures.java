package com.miyabi.mod.worldgen;

import com.miyabi.mod.MiyabiMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public class ModStructures {
    public static final DeferredRegister<StructureType<?>> STRUCTURE_TYPES =
            DeferredRegister.create(Registries.STRUCTURE_TYPE, MiyabiMod.MODID);

    public static final DeferredRegister<StructurePieceType> STRUCTURE_PIECES =
            DeferredRegister.create(Registries.STRUCTURE_PIECE, MiyabiMod.MODID);

    public static final RegistryObject<StructureType<HoshimiDojoStructure>> HOSHIMI_DOJO =
            STRUCTURE_TYPES.register("hoshimi_dojo", () -> () -> HoshimiDojoStructure.CODEC);

    public static final RegistryObject<StructurePieceType> HOSHIMI_DOJO_PIECE =
            STRUCTURE_PIECES.register("hoshimi_dojo_piece", () -> HoshimiDojoPiece::new);
}
