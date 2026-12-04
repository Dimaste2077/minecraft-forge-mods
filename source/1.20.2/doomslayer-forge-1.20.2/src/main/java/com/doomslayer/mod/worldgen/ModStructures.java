package com.doomslayer.mod.worldgen;

import com.doomslayer.mod.DoomSlayerMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public class ModStructures {
    public static final DeferredRegister<StructureType<?>> STRUCTURE_TYPES =
            DeferredRegister.create(Registries.STRUCTURE_TYPE, DoomSlayerMod.MODID);

    public static final DeferredRegister<StructurePieceType> STRUCTURE_PIECES =
            DeferredRegister.create(Registries.STRUCTURE_PIECE, DoomSlayerMod.MODID);

    public static final RegistryObject<StructureType<HellCitadelStructure>> HELL_CITADEL =
            STRUCTURE_TYPES.register("hell_citadel", () -> () -> HellCitadelStructure.CODEC);

    public static final RegistryObject<StructurePieceType> HELL_CITADEL_PIECE =
            STRUCTURE_PIECES.register("hell_citadel_piece", () -> HellCitadelPiece::new);
}
