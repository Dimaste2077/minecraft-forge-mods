package com.raiden.mod.worldgen;

import com.raiden.mod.block.EternityBossChestBlock;
import com.raiden.mod.block.ModBlocks;
import com.raiden.mod.entity.ModEntities;
import com.raiden.mod.entity.RaidenBossEntity;
import com.raiden.mod.item.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

public class EternityShrinePiece extends StructurePiece {
    private static final int RADIUS = 17;

    private final BlockPos center;
    private boolean bossSpawned = false;

    public EternityShrinePiece(BlockPos center) {
        super(ModStructures.ETERNITY_SHRINE_PIECE.get(), 0, makeBox(center));
        this.center = center.immutable();
    }

    public EternityShrinePiece(StructurePieceSerializationContext context, CompoundTag tag) {
        super(ModStructures.ETERNITY_SHRINE_PIECE.get(), tag);
        this.center = new BlockPos(tag.getInt("CX"), tag.getInt("CY"), tag.getInt("CZ"));
        this.bossSpawned = tag.getBoolean("BossSpawned");
    }

    private static BoundingBox makeBox(BlockPos c) {
        return new BoundingBox(
                c.getX() - 19, c.getY() - 12, c.getZ() - 19,
                c.getX() + 19, c.getY() + 20, c.getZ() + 19
        );
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putInt("CX", this.center.getX());
        tag.putInt("CY", this.center.getY());
        tag.putInt("CZ", this.center.getZ());
        tag.putBoolean("BossSpawned", this.bossSpawned);
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structureManager, ChunkGenerator generator,
                            RandomSource random, BoundingBox chunkBox, ChunkPos chunkPos, BlockPos pivot) {
        int cx = this.center.getX();
        int cy = this.center.getY();
        int cz = this.center.getZ();

        // 1. Circular Inazuma / Euthymia Stone Platform & Foundations + Clear Sky
        for (int dx = -RADIUS - 1; dx <= RADIUS + 1; dx++) {
            for (int dz = -RADIUS - 1; dz <= RADIUS + 1; dz++) {
                double dist = Math.sqrt(dx * dx + dz * dz);
                if (dist > RADIUS + 0.5) continue;

                int wx = cx + dx;
                int wz = cz + dz;
                if (!chunkBox.isInside(wx, cy, wz)) continue;

                for (int dy = 1; dy <= 14; dy++) {
                    level.setBlock(new BlockPos(wx, cy + dy, wz), Blocks.AIR.defaultBlockState(), 2);
                }

                for (int dy = -1; dy >= -10; dy--) {
                    BlockPos below = new BlockPos(wx, cy + dy, wz);
                    BlockState existing = level.getBlockState(below);
                    if (existing.isAir() || !existing.getFluidState().isEmpty() || existing.canBeReplaced()) {
                        BlockState f = ((dx + dz) & 3) == 0
                                ? Blocks.CRACKED_STONE_BRICKS.defaultBlockState()
                                : Blocks.DEEPSLATE_BRICKS.defaultBlockState();
                        level.setBlock(below, f, 2);
                    } else {
                        break;
                    }
                }

                BlockState floorState = chooseFloorBlock(dx, dz, dist, random);
                level.setBlock(new BlockPos(wx, cy, wz), floorState, 2);

                if (floorState.is(Blocks.PURPLE_STAINED_GLASS)) {
                    level.setBlock(new BlockPos(wx, cy - 1, wz), Blocks.SHROOMLIGHT.defaultBlockState(), 2);
                }

                // Stone shrine curb border
                if (dist >= RADIUS - 1.2 && dist <= RADIUS + 0.5) {
                    boolean gateGap = (Math.abs(dx) <= 2 && dz > 0) || (Math.abs(dz) <= 2);
                    if (!gateGap) {
                        level.setBlock(new BlockPos(wx, cy + 1, wz),
                                Blocks.POLISHED_DEEPSLATE.defaultBlockState(), 2);
                    }
                }
            }
        }

        // 2. Electro Perimeter Pillars & Lanterns (8 radial anchors)
        for (int i = 0; i < 8; i++) {
            double angle = (2.0 * Math.PI * i) / 8.0;
            int px = cx + (int) Math.round(Math.cos(angle) * 14.5);
            int pz = cz + (int) Math.round(Math.sin(angle) * 14.5);
            buildElectroPillar(level, chunkBox, px, cy, pz, i % 2 == 0 ? 7 : 5);
        }

        // 3. Southern Vermilion Torii Gate + Stairs & Side Stairs
        buildSouthernToriiAndStair(level, chunkBox, cx, cy, cz + 16);
        buildSideStair(level, chunkBox, cx + 17, cy, cz, Direction.EAST);
        buildSideStair(level, chunkBox, cx - 17, cy, cz, Direction.WEST);

        // 4. Two Stylized Sakura Trees flanking the Shrine
        buildSakuraTree(level, chunkBox, cx - 11, cy + 1, cz - 8);
        buildSakuraTree(level, chunkBox, cx + 11, cy + 1, cz - 8);

        // 5. Northern Eternity Altar & Boss Chest (at z = cz - 13)
        buildEternityAltarAndChest(level, chunkBox, cx, cy, cz - 13);

        // 6. Spawn Raiden Boss in the center once
        if (!this.bossSpawned && chunkBox.isInside(cx, cy + 1, cz)) {
            this.bossSpawned = true;
            RaidenBossEntity boss = ModEntities.RAIDEN_BOSS.get().create(level.getLevel());
            if (boss != null) {
                boss.moveTo(cx + 0.5, cy + 1.0, cz + 0.5, 0.0F, 0.0F);
                boss.setArenaCenter(this.center);
                boss.finalizeSpawn(level, level.getCurrentDifficultyAt(new BlockPos(cx, cy + 1, cz)),
                        MobSpawnType.STRUCTURE, null, null);
                boss.setPersistenceRequired();
                boss.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.MUSOU_ISSHIN.get()));
                level.addFreshEntityWithPassengers(boss);
            }
        }
    }

    private BlockState chooseFloorBlock(int dx, int dz, double dist, RandomSource random) {
        if (dist >= RADIUS - 1.2) {
            return Blocks.POLISHED_DEEPSLATE.defaultBlockState();
        }
        // Central Mitsudomoe / Electro Ring emblem
        if (dist <= 2.3) {
            return dist <= 1.2 ? Blocks.PURPLE_STAINED_GLASS.defaultBlockState()
                    : Blocks.AMETHYST_BLOCK.defaultBlockState();
        }
        if (Math.abs(dist - 5.8) < 0.7 || Math.abs(dist - 11.2) < 0.7) {
            return ((Math.abs(dx) + Math.abs(dz)) % 3 == 0)
                    ? Blocks.PURPLE_STAINED_GLASS.defaultBlockState()
                    : Blocks.CRYING_OBSIDIAN.defaultBlockState();
        }
        boolean radialLine = (Math.abs(dx) == 0 && dist <= 11.5) || (Math.abs(dz) == 0 && dist <= 11.5);
        if (radialLine) {
            return Blocks.PURPUR_PILLAR.defaultBlockState();
        }
        if (random.nextInt(8) == 0) {
            return Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
        }
        return (Math.abs(dx + dz) & 1) == 0
                ? Blocks.POLISHED_ANDESITE.defaultBlockState()
                : Blocks.SMOOTH_STONE.defaultBlockState();
    }

    private void buildElectroPillar(WorldGenLevel level, BoundingBox box, int px, int cy, int pz, int height) {
        BlockPos base = new BlockPos(px, cy + 1, pz);
        if (box.isInside(base)) {
            level.setBlock(base, Blocks.POLISHED_DEEPSLATE.defaultBlockState(), 2);
        }
        for (int dy = 2; dy <= height; dy++) {
            BlockPos p = new BlockPos(px, cy + dy, pz);
            if (!box.isInside(p)) continue;
            BlockState s = (dy == height)
                    ? Blocks.AMETHYST_BLOCK.defaultBlockState()
                    : (dy % 2 == 0 ? Blocks.PURPUR_PILLAR.defaultBlockState() : Blocks.DEEPSLATE_BRICKS.defaultBlockState());
            level.setBlock(p, s, 2);
        }
        BlockPos top = new BlockPos(px, cy + height + 1, pz);
        if (box.isInside(top)) {
            level.setBlock(top, Blocks.END_ROD.defaultBlockState(), 2);
        }
    }

    private void buildSouthernToriiAndStair(WorldGenLevel level, BoundingBox box, int cx, int cy, int sz) {
        // Classic vermilion Inazuma Torii Gate
        for (int dy = 1; dy <= 7; dy++) {
            for (int ox : new int[]{-3, 3}) {
                BlockPos col = new BlockPos(cx + ox, cy + dy, sz);
                if (box.isInside(col)) {
                    level.setBlock(col, dy == 1
                            ? Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState()
                            : Blocks.RED_NETHER_BRICKS.defaultBlockState(), 2);
                }
            }
        }
        // Lower crossbeam & upper kasagi beam
        for (int ox = -4; ox <= 4; ox++) {
            BlockPos mid = new BlockPos(cx + ox, cy + 5, sz);
            BlockPos top = new BlockPos(cx + ox, cy + 7, sz);
            if (box.isInside(mid) && Math.abs(ox) <= 3) {
                level.setBlock(mid, Blocks.RED_NETHER_BRICKS.defaultBlockState(), 2);
            }
            if (box.isInside(top)) {
                level.setBlock(top, ox == 0
                        ? Blocks.GOLD_BLOCK.defaultBlockState()
                        : Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState(), 2);
            }
        }
        // Hanging Soul Lanterns on Torii
        for (int ox : new int[]{-2, 2}) {
            BlockPos lantern = new BlockPos(cx + ox, cy + 4, sz);
            if (box.isInside(lantern)) {
                level.setBlock(lantern, Blocks.SOUL_LANTERN.defaultBlockState(), 2);
            }
        }
        buildSideStair(level, box, cx, cy, sz + 1, Direction.SOUTH);
    }

    private void buildSideStair(WorldGenLevel level, BoundingBox box, int sx, int cy, int sz, Direction outward) {
        BlockState stair = Blocks.POLISHED_ANDESITE_STAIRS.defaultBlockState()
                .setValue(StairBlock.FACING, outward.getOpposite());
        Direction side = outward.getClockWise();
        for (int step = 0; step < 3; step++) {
            for (int w = -1; w <= 1; w++) {
                BlockPos p = new BlockPos(
                        sx + outward.getStepX() * step + side.getStepX() * w,
                        cy - step,
                        sz + outward.getStepZ() * step + side.getStepZ() * w
                );
                if (box.isInside(p)) {
                    level.setBlock(p, stair, 2);
                    level.setBlock(p.below(), Blocks.DEEPSLATE_BRICKS.defaultBlockState(), 2);
                }
            }
        }
    }

    private void buildSakuraTree(WorldGenLevel level, BoundingBox box, int tx, int by, int tz) {
        for (int dy = 0; dy <= 4; dy++) {
            BlockPos trunk = new BlockPos(tx, by + dy, tz);
            if (box.isInside(trunk)) {
                level.setBlock(trunk, Blocks.CHERRY_LOG.defaultBlockState(), 2);
            }
        }
        for (int ox = -2; ox <= 2; ox++) {
            for (int oz = -2; oz <= 2; oz++) {
                for (int oy = 3; oy <= 5; oy++) {
                    if (Math.abs(ox) == 2 && Math.abs(oz) == 2 && oy != 4) continue;
                    BlockPos leaf = new BlockPos(tx + ox, by + oy, tz + oz);
                    if (box.isInside(leaf) && !(ox == 0 && oz == 0 && oy <= 4)) {
                        level.setBlock(leaf, Blocks.CHERRY_LEAVES.defaultBlockState(), 2);
                    }
                }
            }
        }
    }

    private void buildEternityAltarAndChest(WorldGenLevel level, BoundingBox box, int cx, int cy, int az) {
        for (int ox = -2; ox <= 2; ox++) {
            for (int oz = -1; oz <= 2; oz++) {
                BlockPos base = new BlockPos(cx + ox, cy + 1, az + oz);
                if (!box.isInside(base)) continue;
                boolean edge = Math.abs(ox) == 2 || oz == -1 || oz == 2;
                level.setBlock(base, edge
                        ? Blocks.POLISHED_DEEPSLATE.defaultBlockState()
                        : Blocks.AMETHYST_BLOCK.defaultBlockState(), 2);
            }
        }
        BlockPos ped = new BlockPos(cx, cy + 2, az);
        if (box.isInside(ped)) {
            level.setBlock(ped, Blocks.CRYING_OBSIDIAN.defaultBlockState(), 2);
        }
        BlockPos chestPos = new BlockPos(cx, cy + 3, az);
        if (box.isInside(chestPos)) {
            level.setBlock(chestPos, ModBlocks.ETERNITY_BOSS_CHEST.get().defaultBlockState()
                    .setValue(EternityBossChestBlock.FACING, Direction.SOUTH)
                    .setValue(EternityBossChestBlock.STATE, 0), 2);
        }
        // Electro Euthymia Ring Arch behind Boss Chest
        for (int dy = 2; dy <= 7; dy++) {
            for (int ox : new int[]{-2, 2}) {
                BlockPos p = new BlockPos(cx + ox, cy + dy, az - 1);
                if (box.isInside(p)) {
                    level.setBlock(p, dy == 7
                            ? Blocks.AMETHYST_BLOCK.defaultBlockState()
                            : Blocks.PURPUR_PILLAR.defaultBlockState(), 2);
                }
            }
        }
        for (int ox = -1; ox <= 1; ox++) {
            BlockPos top = new BlockPos(cx + ox, cy + 7, az - 1);
            if (box.isInside(top)) {
                level.setBlock(top, ox == 0
                        ? Blocks.END_ROD.defaultBlockState()
                        : Blocks.POLISHED_DEEPSLATE.defaultBlockState(), 2);
            }
        }
    }
}
