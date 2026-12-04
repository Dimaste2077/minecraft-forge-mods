package com.remielle.mod.worldgen;

import com.remielle.mod.block.ModBlocks;
import com.remielle.mod.block.RemielleBossChestBlock;
import com.remielle.mod.entity.ModEntities;
import com.remielle.mod.entity.RemielleBossEntity;
import com.remielle.mod.item.ModItems;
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

public class MoonlightSanctumPiece extends StructurePiece {
    private static final int RADIUS = 17;

    private final BlockPos center;
    private boolean bossSpawned = false;

    public MoonlightSanctumPiece(BlockPos center) {
        super(ModStructures.MOONLIGHT_SANCTUM_PIECE.get(), 0, makeBox(center));
        this.center = center.immutable();
    }

    public MoonlightSanctumPiece(StructurePieceSerializationContext context, CompoundTag tag) {
        super(ModStructures.MOONLIGHT_SANCTUM_PIECE.get(), tag);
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

        // 1. Circular Gothic Moonlight Arena & Foundations + Clear Sky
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
                                ? Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState()
                                : Blocks.DEEPSLATE_BRICKS.defaultBlockState();
                        level.setBlock(below, f, 2);
                    } else {
                        break;
                    }
                }

                BlockState floorState = chooseFloorBlock(dx, dz, dist, random);
                level.setBlock(new BlockPos(wx, cy, wz), floorState, 2);

                if (floorState.is(Blocks.MAGENTA_STAINED_GLASS)) {
                    level.setBlock(new BlockPos(wx, cy - 1, wz), Blocks.SHROOMLIGHT.defaultBlockState(), 2);
                }

                if (dist >= RADIUS - 1.2 && dist <= RADIUS + 0.5) {
                    if (Math.abs(dx) <= 2 || Math.abs(dz) <= 2) continue;
                    BlockPos rim = new BlockPos(wx, cy + 1, wz);
                    if (Math.abs(dx) == 9 || Math.abs(dz) == 9) {
                        level.setBlock(rim, Blocks.POLISHED_BLACKSTONE_WALL.defaultBlockState(), 2);
                    }
                }
            }
        }

        // 2. Four Obsidian & Amethyst Spires around the arena
        int[][] spires = {{-10, -10}, {10, -10}, {-10, 10}, {10, 10}};
        for (int[] sp : spires) {
            int px = cx + sp[0];
            int pz = cz + sp[1];
            for (int dy = 1; dy <= 6; dy++) {
                BlockPos b = new BlockPos(px, cy + dy, pz);
                if (chunkBox.isInside(b)) {
                    BlockState blk = dy == 6
                            ? Blocks.END_ROD.defaultBlockState()
                            : (dy == 5 ? Blocks.AMETHYST_BLOCK.defaultBlockState() : Blocks.OBSIDIAN.defaultBlockState());
                    level.setBlock(b, blk, 2);
                }
            }
        }

        // 3. Entrance Stairs (South)
        buildSideStair(level, chunkBox, cx, cy, cz + RADIUS, Direction.SOUTH);

        // 4. North Moon Altar + Trophy Chest
        buildMoonAltarAndChest(level, chunkBox, cx, cy, cz - 11);

        // 5. Spawn Remielle Dan Boss in the center (with BOTH twin swords)
        if (!this.bossSpawned && chunkBox.isInside(cx, cy + 1, cz)) {
            this.bossSpawned = true;
            RemielleBossEntity boss = ModEntities.REMIELLE_BOSS.get().create(level.getLevel());
            if (boss != null) {
                boss.moveTo(cx + 0.5, cy + 1.0, cz + 0.5, 0.0F, 0.0F);
                boss.setArenaCenter(this.center);
                boss.finalizeSpawn(level, level.getCurrentDifficultyAt(this.center), MobSpawnType.STRUCTURE, null, null);
                boss.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.MOONLIGHT_WHISPER.get()));
                boss.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(ModItems.VOID_RADIANCE.get()));
                level.addFreshEntityWithPassengers(boss);
            }
        }
    }

    private BlockState chooseFloorBlock(int dx, int dz, double dist, RandomSource random) {
        if (Math.abs(dist - 5.5) < 0.7 || Math.abs(dist - 11.5) < 0.7) {
            return Blocks.MAGENTA_STAINED_GLASS.defaultBlockState();
        }
        if (Math.abs(dx) <= 1 || Math.abs(dz) <= 1) {
            return (dx == 0 && dz == 0)
                    ? Blocks.AMETHYST_BLOCK.defaultBlockState()
                    : Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
        }
        return random.nextInt(6) == 0
                ? Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS.defaultBlockState()
                : Blocks.DEEPSLATE_TILES.defaultBlockState();
    }

    private void buildSideStair(WorldGenLevel level, BoundingBox box, int sx, int cy, int sz, Direction outward) {
        BlockState stair = Blocks.POLISHED_BLACKSTONE_STAIRS.defaultBlockState()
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

    private void buildMoonAltarAndChest(WorldGenLevel level, BoundingBox box, int cx, int cy, int az) {
        for (int ox = -2; ox <= 2; ox++) {
            for (int oz = -1; oz <= 2; oz++) {
                BlockPos base = new BlockPos(cx + ox, cy + 1, az + oz);
                if (!box.isInside(base)) continue;
                boolean edge = Math.abs(ox) == 2 || oz == -1 || oz == 2;
                level.setBlock(base, edge
                        ? Blocks.POLISHED_BLACKSTONE.defaultBlockState()
                        : Blocks.AMETHYST_BLOCK.defaultBlockState(), 2);
            }
        }
        BlockPos ped = new BlockPos(cx, cy + 2, az);
        if (box.isInside(ped)) {
            level.setBlock(ped, Blocks.CRYING_OBSIDIAN.defaultBlockState(), 2);
        }
        BlockPos chestPos = new BlockPos(cx, cy + 3, az);
        if (box.isInside(chestPos)) {
            level.setBlock(chestPos, ModBlocks.REMIELLE_BOSS_CHEST.get().defaultBlockState()
                    .setValue(RemielleBossChestBlock.FACING, Direction.SOUTH)
                    .setValue(RemielleBossChestBlock.STATE, 0), 2);
        }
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
                        : Blocks.POLISHED_BLACKSTONE.defaultBlockState(), 2);
            }
        }
    }
}
