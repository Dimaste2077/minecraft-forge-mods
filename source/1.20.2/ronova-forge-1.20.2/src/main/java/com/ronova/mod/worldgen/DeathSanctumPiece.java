package com.ronova.mod.worldgen;

import com.ronova.mod.block.DeathBossChestBlock;
import com.ronova.mod.block.ModBlocks;
import com.ronova.mod.entity.ModEntities;
import com.ronova.mod.entity.RonovaBossEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobSpawnType;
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

public class DeathSanctumPiece extends StructurePiece {
    private static final int RADIUS = 17;

    private final BlockPos center;
    private boolean bossSpawned = false;

    public DeathSanctumPiece(BlockPos center) {
        super(ModStructures.DEATH_SANCTUM_PIECE.get(), 0, makeBox(center));
        this.center = center.immutable();
    }

    public DeathSanctumPiece(StructurePieceSerializationContext context, CompoundTag tag) {
        super(ModStructures.DEATH_SANCTUM_PIECE.get(), tag);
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
                                ? Blocks.CRACKED_DEEPSLATE_BRICKS.defaultBlockState()
                                : Blocks.DEEPSLATE_BRICKS.defaultBlockState();
                        level.setBlock(below, f, 2);
                    } else {
                        break;
                    }
                }

                BlockState floorState = chooseFloorBlock(dx, dz, dist, random);
                level.setBlock(new BlockPos(wx, cy, wz), floorState, 2);

                if (floorState.is(Blocks.RED_STAINED_GLASS)) {
                    level.setBlock(new BlockPos(wx, cy - 1, wz), Blocks.SHROOMLIGHT.defaultBlockState(), 2);
                }

                if (dist >= RADIUS - 1.2 && dist <= RADIUS + 0.5) {
                    boolean cardinalGap = (Math.abs(dx) <= 2 && dz > 0) || (Math.abs(dz) <= 2);
                    if (!cardinalGap) {
                        level.setBlock(new BlockPos(wx, cy + 1, wz),
                                Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState(), 2);
                    }
                }
            }
        }

        for (int i = 0; i < 8; i++) {
            double angle = (2.0 * Math.PI * i) / 8.0;
            int px = cx + (int) Math.round(Math.cos(angle) * 14.5);
            int pz = cz + (int) Math.round(Math.sin(angle) * 14.5);
            int height = (i % 2 == 0) ? 7 : 5;
            buildSanctumPillar(level, chunkBox, px, cy, pz, height, i % 2 == 0);
        }

        buildEntranceStair(level, chunkBox, cx, cy, cz + 17, Direction.SOUTH);
        buildEntranceStair(level, chunkBox, cx + 17, cy, cz, Direction.EAST);
        buildEntranceStair(level, chunkBox, cx - 17, cy, cz, Direction.WEST);

        buildBossAltarAndChest(level, chunkBox, cx, cy, cz - 13);

        if (!this.bossSpawned && chunkBox.isInside(cx, cy + 1, cz)) {
            this.bossSpawned = true;
            RonovaBossEntity boss = ModEntities.RONOVA_BOSS.get().create(level.getLevel());
            if (boss != null) {
                boss.moveTo(cx + 0.5, cy + 1.0, cz + 0.5, 0.0F, 0.0F);
                boss.setArenaCenter(this.center);
                boss.finalizeSpawn(level, level.getCurrentDifficultyAt(new BlockPos(cx, cy + 1, cz)),
                        MobSpawnType.STRUCTURE, null, null);
                boss.setPersistenceRequired();
                level.addFreshEntityWithPassengers(boss);
            }
        }
    }

    private BlockState chooseFloorBlock(int dx, int dz, double dist, RandomSource random) {
        if (dist >= RADIUS - 1.2) {
            return Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
        }
        // Ronova Crimson Eye & Triquetra floor motif
        boolean onCross = (Math.abs(dx) == 0 && Math.abs(dz) <= 9) || (Math.abs(dz) == 0 && Math.abs(dx) <= 9);
        boolean onDiag = Math.abs(Math.abs(dx) - Math.abs(dz)) == 0 && dist <= 7.0;
        if (dist <= 2.3) {
            return dist <= 1.2 ? Blocks.RED_STAINED_GLASS.defaultBlockState()
                    : Blocks.CRYING_OBSIDIAN.defaultBlockState();
        }
        if (onCross || onDiag) {
            return ((Math.abs(dx) + Math.abs(dz)) % 3 == 0)
                    ? Blocks.RED_STAINED_GLASS.defaultBlockState()
                    : Blocks.RED_NETHER_BRICKS.defaultBlockState();
        }
        if (Math.abs(dist - 6.0) < 0.65 || Math.abs(dist - 11.5) < 0.65) {
            return Blocks.GILDED_BLACKSTONE.defaultBlockState();
        }
        if (random.nextInt(8) == 0) {
            return Blocks.OBSIDIAN.defaultBlockState();
        }
        return (Math.abs(dx + dz) & 1) == 0
                ? Blocks.POLISHED_BLACKSTONE.defaultBlockState()
                : Blocks.DEEPSLATE_TILES.defaultBlockState();
    }

    private void buildSanctumPillar(WorldGenLevel level, BoundingBox box, int px, int cy, int pz,
                                    int height, boolean withSoulFire) {
        for (int ox = -1; ox <= 1; ox++) {
            for (int oz = -1; oz <= 1; oz++) {
                boolean corner = Math.abs(ox) == 1 && Math.abs(oz) == 1;
                int maxY = corner ? 1 : (ox == 0 && oz == 0 ? height : height - 2);
                for (int dy = 1; dy <= maxY; dy++) {
                    BlockPos pos = new BlockPos(px + ox, cy + dy, pz + oz);
                    if (!box.isInside(pos)) continue;
                    BlockState state;
                    if (dy == 1) {
                        state = Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
                    } else if (ox == 0 && oz == 0) {
                        state = dy == height
                                ? Blocks.GILDED_BLACKSTONE.defaultBlockState()
                                : (dy % 2 == 0 ? Blocks.CRYING_OBSIDIAN.defaultBlockState() : Blocks.BLACKSTONE.defaultBlockState());
                    } else {
                        state = Blocks.POLISHED_BLACKSTONE_BRICK_WALL.defaultBlockState();
                    }
                    level.setBlock(pos, state, 2);
                }
            }
        }
        if (withSoulFire) {
            BlockPos fireBase = new BlockPos(px, cy + height + 1, pz);
            BlockPos firePos = fireBase.above();
            if (box.isInside(fireBase)) level.setBlock(fireBase, Blocks.SOUL_SOIL.defaultBlockState(), 2);
            if (box.isInside(firePos)) level.setBlock(firePos, Blocks.SOUL_FIRE.defaultBlockState(), 2);
        } else {
            BlockPos lanternPos = new BlockPos(px, cy + height + 1, pz);
            if (box.isInside(lanternPos)) level.setBlock(lanternPos, Blocks.SOUL_LANTERN.defaultBlockState(), 2);
        }
    }

    private void buildEntranceStair(WorldGenLevel level, BoundingBox box, int sx, int cy, int sz, Direction outward) {
        BlockState stair = Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS.defaultBlockState()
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

    private void buildBossAltarAndChest(WorldGenLevel level, BoundingBox box, int cx, int cy, int az) {
        for (int ox = -2; ox <= 2; ox++) {
            for (int oz = -1; oz <= 2; oz++) {
                BlockPos base = new BlockPos(cx + ox, cy + 1, az + oz);
                if (!box.isInside(base)) continue;
                boolean edge = Math.abs(ox) == 2 || oz == -1 || oz == 2;
                level.setBlock(base, edge
                        ? Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState()
                        : Blocks.RED_NETHER_BRICKS.defaultBlockState(), 2);
            }
        }
        BlockPos ped = new BlockPos(cx, cy + 2, az);
        if (box.isInside(ped)) {
            level.setBlock(ped, Blocks.GILDED_BLACKSTONE.defaultBlockState(), 2);
        }
        BlockPos chestPos = new BlockPos(cx, cy + 3, az);
        if (box.isInside(chestPos)) {
            level.setBlock(chestPos, ModBlocks.DEATH_BOSS_CHEST.get().defaultBlockState()
                    .setValue(DeathBossChestBlock.FACING, Direction.SOUTH)
                    .setValue(DeathBossChestBlock.STATE, 0), 2);
        }
        for (int dy = 2; dy <= 7; dy++) {
            for (int ox : new int[]{-2, 2}) {
                BlockPos p = new BlockPos(cx + ox, cy + dy, az - 1);
                if (box.isInside(p)) {
                    level.setBlock(p, dy == 7
                            ? Blocks.CRYING_OBSIDIAN.defaultBlockState()
                            : Blocks.RED_NETHER_BRICKS.defaultBlockState(), 2);
                }
            }
        }
        for (int ox = -1; ox <= 1; ox++) {
            BlockPos top = new BlockPos(cx + ox, cy + 7, az - 1);
            if (box.isInside(top)) {
                level.setBlock(top, ox == 0
                        ? Blocks.REDSTONE_BLOCK.defaultBlockState()
                        : Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState(), 2);
            }
        }
    }
}
