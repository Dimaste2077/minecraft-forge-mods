package com.ronova.mod.worldgen;

import com.ronova.mod.RonovaMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public class ModStructures {
    public static final DeferredRegister<StructureType<?>> STRUCTURE_TYPES =
            DeferredRegister.create(Registries.STRUCTURE_TYPE, RonovaMod.MODID);

    public static final DeferredRegister<StructurePieceType> STRUCTURE_PIECES =
            DeferredRegister.create(Registries.STRUCTURE_PIECE, RonovaMod.MODID);

    public static final RegistryObject<StructureType<DeathSanctumStructure>> DEATH_SANCTUM =
            STRUCTURE_TYPES.register("death_sanctum", () -> () -> DeathSanctumStructure.CODEC);

    public static final RegistryObject<StructurePieceType> DEATH_SANCTUM_PIECE =
            STRUCTURE_PIECES.register("death_sanctum_piece", () -> DeathSanctumPiece::new);
}
