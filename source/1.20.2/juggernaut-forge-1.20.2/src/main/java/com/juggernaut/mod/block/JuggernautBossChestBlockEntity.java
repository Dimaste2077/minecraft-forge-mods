package com.juggernaut.mod.block;

import com.juggernaut.mod.item.ModItems;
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

public class JuggernautBossChestBlockEntity extends BlockEntity {
    private static final DustParticleOptions BLADE_GOLD =
            new DustParticleOptions(new Vector3f(1.0F, 0.72F, 0.18F), 1.35F);
    private static final DustParticleOptions CRIMSON_SPARK =
            new DustParticleOptions(new Vector3f(0.92F, 0.22F, 0.16F), 1.35F);

    private int spinTicks = 0;
    private int displayIndex = 0;
    private int winningIndex = 0;

    public JuggernautBossChestBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.JUGGERNAUT_BOSS_CHEST.get(), pos, state);
    }

    public int getSpinTicks() {
        return spinTicks;
    }

    public int getDisplayIndex() {
        return displayIndex;
    }

    public static ItemStack getRewardByIndex(int idx) {
        return switch (Math.floorMod(idx, 5)) {
            case 0 -> new ItemStack(ModItems.JUGGERNAUT_BLADE.get());
            case 1 -> new ItemStack(ModItems.JUGGERNAUT_HELMET.get());
            case 2 -> new ItemStack(ModItems.JUGGERNAUT_CHESTPLATE.get());
            case 3 -> new ItemStack(ModItems.JUGGERNAUT_LEGGINGS.get());
            default -> new ItemStack(ModItems.JUGGERNAUT_BOOTS.get());
        };
    }

    public void startRoulette(Level level, BlockPos pos, BlockState state, Player opener) {
        this.spinTicks = 1;
        this.displayIndex = 0;
        this.winningIndex = rollRewardWithPity(opener);
        BlockState spinning = state.setValue(JuggernautBossChestBlock.STATE, 1);
        level.setBlock(pos, spinning, 3);
        setChanged();
        level.sendBlockUpdated(pos, spinning, spinning, 3);
        level.playSound(null, pos, SoundEvents.CHEST_OPEN, SoundSource.BLOCKS, 1.0F, 1.05F);
    }

    private static int rollRewardWithPity(Player player) {
        boolean hasHead = player.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.JUGGERNAUT_HELMET.get());
        boolean hasChest = player.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.JUGGERNAUT_CHESTPLATE.get());
        boolean hasLegs = player.getItemBySlot(EquipmentSlot.LEGS).is(ModItems.JUGGERNAUT_LEGGINGS.get());
        boolean hasFeet = player.getItemBySlot(EquipmentSlot.FEET).is(ModItems.JUGGERNAUT_BOOTS.get());
        if (hasHead && hasChest && hasLegs && hasFeet) {
            return 0;
        }
        return player.getRandom().nextInt(5);
    }

    public static void tick(Level level, BlockPos pos, BlockState state, JuggernautBossChestBlockEntity be) {
        if (state.getValue(JuggernautBossChestBlock.STATE) != 1) {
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
            sl.sendParticles(t < 64 ? BLADE_GOLD : CRIMSON_SPARK, cx, cy, cz, 1, 0, 0, 0, 0);
        }

        boolean advance = (t <= 30 && t % 2 == 0) || (t > 30 && t <= 50 && t % 4 == 0) || (t > 50 && t < 64 && t % 6 == 0);
        if (advance) {
            be.displayIndex = (be.displayIndex + 1) % 5;
            sl.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.9F, 0.85F + (t * 0.01F));
            be.setChanged();
            sl.sendBlockUpdated(pos, state, state, 3);
        } else if (t == 64) {
            be.displayIndex = be.winningIndex;
            sl.playSound(null, pos, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.BLOCKS, 1.0F, 1.25F);
            sl.sendParticles(ParticleTypes.FLASH, pos.getX() + 0.5, pos.getY() + 1.35, pos.getZ() + 0.5, 1, 0, 0, 0, 0);
            be.setChanged();
            sl.sendBlockUpdated(pos, state, state, 3);
        } else if (t >= 80) {
            ItemStack reward = getRewardByIndex(be.winningIndex);
            ItemEntity drop = new ItemEntity(sl, pos.getX() + 0.5, pos.getY() + 1.25, pos.getZ() + 0.5, reward);
            drop.setDeltaMovement(0.0, 0.26, 0.0);
            drop.setPickUpDelay(10);
            sl.addFreshEntity(drop);

            sl.playSound(null, pos, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.BLOCKS, 1.0F, 1.05F);
            sl.sendParticles(ParticleTypes.FLAME, pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5,
                    24, 0.35, 0.35, 0.35, 0.06);

            Component msg = Component.literal("§6Награда Острова Масок: §f").append(reward.getHoverName());
            for (Player p : sl.getEntitiesOfClass(Player.class, new AABB(pos).inflate(16.0))) {
                p.displayClientMessage(msg, true);
            }

            be.spinTicks = 0;
            BlockState opened = state.setValue(JuggernautBossChestBlock.STATE, 2);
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
