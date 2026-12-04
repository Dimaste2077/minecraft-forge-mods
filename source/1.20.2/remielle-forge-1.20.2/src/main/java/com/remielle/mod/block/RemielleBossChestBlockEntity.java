package com.remielle.mod.block;

import com.remielle.mod.item.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

public class RemielleBossChestBlockEntity extends BlockEntity {
    private static final DustParticleOptions LUMEN_DUST =
            new DustParticleOptions(new Vector3f(0.95F, 0.45F, 0.88F), 1.3F);
    private static final DustParticleOptions LUMEN_CYAN =
            new DustParticleOptions(new Vector3f(0.84F, 0.93F, 1.0F), 1.4F);

    private int spinTicks = 0;
    private int displayIndex = 0;
    private int winningIndex = 0;

    public RemielleBossChestBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.REMIELLE_BOSS_CHEST.get(), pos, state);
    }

    public int getSpinTicks() {
        return spinTicks;
    }

    public int getDisplayIndex() {
        return displayIndex;
    }

    public static ItemStack getRewardByIndex(int idx) {
        return switch (Math.floorMod(idx, 5)) {
            case 0 -> new ItemStack(ModItems.MOONLIGHT_WHISPER.get());
            case 1 -> new ItemStack(ModItems.REMIELLE_HELMET.get());
            case 2 -> new ItemStack(ModItems.REMIELLE_CHESTPLATE.get());
            case 3 -> new ItemStack(ModItems.REMIELLE_LEGGINGS.get());
            default -> new ItemStack(ModItems.REMIELLE_BOOTS.get());
        };
    }

    public void startRoulette(Level level, BlockPos pos, BlockState state, Player opener) {
        this.spinTicks = 1;
        this.displayIndex = 0;
        this.winningIndex = rollRewardWithPity(opener);
        BlockState spinning = state.setValue(RemielleBossChestBlock.STATE, 1);
        level.setBlock(pos, spinning, 3);
        setChanged();
        level.sendBlockUpdated(pos, spinning, spinning, 3);
        level.playSound(null, pos, SoundEvents.CHEST_OPEN, SoundSource.BLOCKS, 1.0F, 1.1F);
    }

    private static int rollRewardWithPity(Player player) {
        boolean hasHead = player.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.REMIELLE_HELMET.get());
        boolean hasChest = player.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.REMIELLE_CHESTPLATE.get());
        boolean hasLegs = player.getItemBySlot(EquipmentSlot.LEGS).is(ModItems.REMIELLE_LEGGINGS.get());
        boolean hasFeet = player.getItemBySlot(EquipmentSlot.FEET).is(ModItems.REMIELLE_BOOTS.get());
        if (hasHead && hasChest && hasLegs && hasFeet) {
            return 0;
        }
        return player.getRandom().nextInt(5);
    }

    public static void tick(Level level, BlockPos pos, BlockState state, RemielleBossChestBlockEntity be) {
        if (state.getValue(RemielleBossChestBlock.STATE) != 1) {
            return;
        }
        if (level.isClientSide) {
            be.spinTicks++;
            return;
        }
        if (!(level instanceof ServerLevel sl)) {
            return;
        }

        be.spinTicks++;
        int t = be.spinTicks;

        if (t % 2 == 0) {
            double a = t * 0.35;
            double cx = pos.getX() + 0.5 + Math.cos(a) * 0.7;
            double cy = pos.getY() + 1.25 + Math.sin(t * 0.2) * 0.12;
            double cz = pos.getZ() + 0.5 + Math.sin(a) * 0.7;
            sl.sendParticles(t < 64 ? LUMEN_DUST : LUMEN_CYAN, cx, cy, cz, 1, 0, 0, 0, 0);
        }

        boolean advance = (t <= 30 && t % 2 == 0) || (t > 30 && t <= 50 && t % 4 == 0) || (t > 50 && t < 64 && t % 6 == 0);
        if (advance) {
            be.displayIndex = (be.displayIndex + 1) % 5;
            sl.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.95F, 0.9F + (t * 0.012F));
            be.setChanged();
            sl.sendBlockUpdated(pos, state, state, 3);
        } else if (t == 64) {
            be.displayIndex = be.winningIndex;
            sl.playSound(null, pos, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.BLOCKS, 1.0F, 1.3F);
            sl.sendParticles(ParticleTypes.FLASH, pos.getX() + 0.5, pos.getY() + 1.35, pos.getZ() + 0.5, 1, 0, 0, 0, 0);
            be.setChanged();
            sl.sendBlockUpdated(pos, state, state, 3);
        } else if (t >= 80) {
            ItemStack reward = getRewardByIndex(be.winningIndex);
            ItemEntity drop = new ItemEntity(sl, pos.getX() + 0.5, pos.getY() + 1.25, pos.getZ() + 0.5, reward);
            drop.setDeltaMovement(0.0, 0.26, 0.0);
            drop.setPickUpDelay(10);
            sl.addFreshEntity(drop);

            // Weapon reward grants BOTH twin blades!
            if (be.winningIndex == 0) {
                ItemEntity twinDrop = new ItemEntity(sl, pos.getX() + 0.5, pos.getY() + 1.30, pos.getZ() + 0.5,
                        new ItemStack(ModItems.VOID_RADIANCE.get()));
                twinDrop.setDeltaMovement(0.04, 0.28, -0.04);
                twinDrop.setPickUpDelay(10);
                sl.addFreshEntity(twinDrop);
            }

            sl.playSound(null, pos, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.BLOCKS, 1.0F, 1.1F);
            sl.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5,
                    28, 0.4, 0.4, 0.4, 0.08);
            sl.sendParticles(ParticleTypes.FLASH, pos.getX() + 0.5, pos.getY() + 1.3, pos.getZ() + 0.5,
                    2, 0.2, 0.2, 0.2, 0);

            Component msg = be.winningIndex == 0
                    ? Component.literal("§dПолучены парные клинки: §fШёпот луны + Сияние пустоты!")
                    : Component.literal("§dНаграда Святилища: §f").append(reward.getHoverName());
            for (Player p : sl.getEntitiesOfClass(Player.class, new AABB(pos).inflate(16.0))) {
                p.displayClientMessage(msg, true);
            }

            be.spinTicks = 0;
            BlockState opened = state.setValue(RemielleBossChestBlock.STATE, 2);
            sl.setBlock(pos, opened, 3);
            be.setChanged();
            sl.sendBlockUpdated(pos, opened, opened, 3);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("SpinTicks", this.spinTicks);
        tag.putInt("DisplayIdx", this.displayIndex);
        tag.putInt("WinIdx", this.winningIndex);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        this.spinTicks = tag.getInt("SpinTicks");
        this.displayIndex = tag.getInt("DisplayIdx");
        this.winningIndex = tag.getInt("WinIdx");
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = super.getUpdateTag();
        tag.putInt("SpinTicks", this.spinTicks);
        tag.putInt("DisplayIdx", this.displayIndex);
        tag.putInt("WinIdx", this.winningIndex);
        return tag;
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
