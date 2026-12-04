package com.arlecchino.mod.block;

import com.arlecchino.mod.item.ModItems;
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
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

public class CrimsonBossChestBlockEntity extends BlockEntity {
    private static final DustParticleOptions CRIMSON_DUST =
            new DustParticleOptions(new Vector3f(0.95F, 0.12F, 0.22F), 1.5F);
    private static final DustParticleOptions GOLD_CRIMSON_DUST =
            new DustParticleOptions(new Vector3f(1.0F, 0.55F, 0.25F), 1.4F);

    private int spinTicks = 0;
    private int displayIndex = 0;
    private int winningIndex = 0;

    public CrimsonBossChestBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CRIMSON_BOSS_CHEST.get(), pos, state);
    }

    public static ItemStack getRewardByIndex(int index) {
        Item item = switch (Math.floorMod(index, 5)) {
            case 0 -> ModItems.CRIMSON_MOON_SCYTHE.get();
            case 1 -> ModItems.ARLECCHINO_HELMET.get();
            case 2 -> ModItems.ARLECCHINO_CHESTPLATE.get();
            case 3 -> ModItems.ARLECCHINO_LEGGINGS.get();
            default -> ModItems.ARLECCHINO_BOOTS.get();
        };
        return new ItemStack(item);
    }

    public int getDisplayIndex() {
        return this.displayIndex;
    }

    public int getSpinTicks() {
        return this.spinTicks;
    }

    private static final String TAG_LAST_DROP = "arlecchino_last_drop";
    private static final String TAG_REPEAT_COUNT = "arlecchino_repeat_count";

    public void startRoulette(Level level, BlockPos pos, BlockState state, @Nullable Player player) {
        this.spinTicks = 1;
        this.winningIndex = rollRewardWithPity(level, player);
        this.displayIndex = level.random.nextInt(5);
        level.setBlock(pos, state.setValue(CrimsonBossChestBlock.STATE, 1), 3);
        level.playSound(null, pos, SoundEvents.CHEST_OPEN, SoundSource.BLOCKS, 1.0F, 0.75F);
        level.playSound(null, pos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.8F, 1.35F);
        syncToClients(level, pos, state.setValue(CrimsonBossChestBlock.STATE, 1));
    }

    private static boolean isWearingFullArlecchinoArmor(@Nullable Player player) {
        if (player == null) return false;
        return player.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.ARLECCHINO_HELMET.get())
                && player.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.ARLECCHINO_CHESTPLATE.get())
                && player.getItemBySlot(EquipmentSlot.LEGS).is(ModItems.ARLECCHINO_LEGGINGS.get())
                && player.getItemBySlot(EquipmentSlot.FEET).is(ModItems.ARLECCHINO_BOOTS.get());
    }

    private static int rollRewardWithPity(Level level, @Nullable Player player) {
        if (player == null) {
            return level.random.nextInt(5);
        }

        CompoundTag persisted = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        int lastDrop = persisted.contains(TAG_LAST_DROP) ? persisted.getInt(TAG_LAST_DROP) : -1;
        int repeatCount = persisted.getInt(TAG_REPEAT_COUNT);

        int chosen;
        if (isWearingFullArlecchinoArmor(player)) {
            // Wearing all 4 armor pieces guarantees the boss weapon (index 0)
            chosen = 0;
        } else if (lastDrop >= 0 && lastDrop < 5 && repeatCount >= 2) {
            // Same item dropped twice in a row -> guarantee a different reward
            int pick = level.random.nextInt(4);
            chosen = (pick >= lastDrop) ? pick + 1 : pick;
        } else {
            chosen = level.random.nextInt(5);
        }

        if (chosen == lastDrop) {
            persisted.putInt(TAG_REPEAT_COUNT, repeatCount + 1);
        } else {
            persisted.putInt(TAG_LAST_DROP, chosen);
            persisted.putInt(TAG_REPEAT_COUNT, 1);
        }
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, persisted);
        return chosen;
    }

    public static void tick(Level level, BlockPos pos, BlockState state, CrimsonBossChestBlockEntity be) {
        if (state.getValue(CrimsonBossChestBlock.STATE) != 1) {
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

        // Ambient swirling particles while roulette is active
        if (t % 2 == 0) {
            double a = t * 0.35;
            double cx = pos.getX() + 0.5 + Math.cos(a) * 0.7;
            double cy = pos.getY() + 1.25 + Math.sin(t * 0.2) * 0.12;
            double cz = pos.getZ() + 0.5 + Math.sin(a) * 0.7;
            sl.sendParticles(t < 64 ? CRIMSON_DUST : GOLD_CRIMSON_DUST, cx, cy, cz, 1, 0, 0, 0, 0);
        }

        boolean advance = false;
        if (t <= 30 && t % 2 == 0) {
            advance = true;
        } else if (t > 30 && t <= 50 && t % 4 == 0) {
            advance = true;
        } else if (t > 50 && t < 64 && t % 6 == 0) {
            advance = true;
        }

        if (advance) {
            be.displayIndex = (be.displayIndex + 1) % 5;
            sl.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS,
                    0.95F, 0.85F + (t * 0.012F));
            be.setChanged();
            syncToClients(sl, pos, state);
        } else if (t == 64) {
            // Lock cleanly onto the chosen winning item!
            be.displayIndex = be.winningIndex;
            sl.playSound(null, pos, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.BLOCKS, 1.0F, 1.25F);
            sl.sendParticles(ParticleTypes.FLASH, pos.getX() + 0.5, pos.getY() + 1.35, pos.getZ() + 0.5,
                    1, 0, 0, 0, 0);
            be.setChanged();
            syncToClients(sl, pos, state);
        } else if (t >= 80) {
            // Drop guaranteed 100% reward & finish!
            ItemStack reward = getRewardByIndex(be.winningIndex);
            ItemEntity drop = new ItemEntity(sl, pos.getX() + 0.5, pos.getY() + 1.25, pos.getZ() + 0.5, reward);
            drop.setDeltaMovement(0.0, 0.26, 0.0);
            drop.setPickUpDelay(10);
            sl.addFreshEntity(drop);

            sl.playSound(null, pos, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.BLOCKS, 1.0F, 1.05F);
            sl.sendParticles(ParticleTypes.FLAME, pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5,
                    28, 0.4, 0.4, 0.4, 0.06);
            sl.sendParticles(ParticleTypes.FLASH, pos.getX() + 0.5, pos.getY() + 1.3, pos.getZ() + 0.5,
                    2, 0.2, 0.2, 0.2, 0);

            Component rewardMsg = Component.translatable("message.arlecchino.chest_reward", reward.getHoverName());
            for (Player p : sl.getEntitiesOfClass(Player.class, new AABB(pos).inflate(16.0))) {
                p.displayClientMessage(rewardMsg, true);
            }

            be.spinTicks = 0;
            BlockState opened = state.setValue(CrimsonBossChestBlock.STATE, 2);
            sl.setBlock(pos, opened, 3);
            be.setChanged();
            syncToClients(sl, pos, opened);
        }
    }

    private static void syncToClients(Level level, BlockPos pos, BlockState state) {
        level.sendBlockUpdated(pos, state, state, 3);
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
