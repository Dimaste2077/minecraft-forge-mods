package com.kaneki.mod.worldgen;

import com.kaneki.mod.KanekiMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public class ModStructures {
    public static final DeferredRegister<StructureType<?>> STRUCTURE_TYPES =
            DeferredRegister.create(Registries.STRUCTURE_TYPE, KanekiMod.MODID);

    public static final DeferredRegister<StructurePieceType> STRUCTURE_PIECES =
            DeferredRegister.create(Registries.STRUCTURE_PIECE, KanekiMod.MODID);

    public static final RegistryObject<StructureType<AogiriArenaStructure>> AOGIRI_ARENA =
            STRUCTURE_TYPES.register("aogiri_arena", () -> () -> AogiriArenaStructure.CODEC);

    public static final RegistryObject<StructurePieceType> AOGIRI_ARENA_PIECE =
            STRUCTURE_PIECES.register("aogiri_arena_piece", () -> AogiriArenaPiece::new);
}
