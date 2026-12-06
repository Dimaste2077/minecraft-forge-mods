package com.ronova.mod.block;

import com.ronova.mod.item.ModItems;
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

import java.util.ArrayList;
import java.util.List;

public class DeathBossChestBlockEntity extends BlockEntity {
    private static final DustParticleOptions CRIMSON_DUST =
            new DustParticleOptions(new Vector3f(0.92F, 0.10F, 0.22F), 1.5F);
    private static final DustParticleOptions GOLD_DUST =
            new DustParticleOptions(new Vector3f(1.0F, 0.72F, 0.28F), 1.4F);

    private static final String TAG_LAST_DROP = "ronova_last_drop";
    private static final String TAG_REPEAT_COUNT = "ronova_repeat_count";

    private int spinTicks = 0;
    private int displayIndex = 0;
    private int winningIndex = 0;

    public DeathBossChestBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.DEATH_BOSS_CHEST.get(), pos, state);
    }

    public static ItemStack getRewardByIndex(int index) {
        Item item = switch (Math.floorMod(index, 4)) {
            case 0 -> ModItems.RONOVA_HELMET.get();
            case 1 -> ModItems.RONOVA_CHESTPLATE.get();
            case 2 -> ModItems.RONOVA_LEGGINGS.get();
            default -> ModItems.RONOVA_BOOTS.get();
        };
        return new ItemStack(item);
    }

    public int getDisplayIndex() {
        return this.displayIndex;
    }

    public int getSpinTicks() {
        return this.spinTicks;
    }

    public void startRoulette(Level level, BlockPos pos, BlockState state, @Nullable Player player) {
        this.spinTicks = 1;
        this.winningIndex = rollRewardWithPity(level, player);
        this.displayIndex = level.random.nextInt(4);
        level.setBlock(pos, state.setValue(DeathBossChestBlock.STATE, 1), 3);
        level.playSound(null, pos, SoundEvents.CHEST_OPEN, SoundSource.BLOCKS, 1.0F, 0.72F);
        level.playSound(null, pos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.85F, 1.25F);
        syncToClients(level, pos, state.setValue(DeathBossChestBlock.STATE, 1));
    }

    private static int rollRewardWithPity(Level level, @Nullable Player player) {
        if (player == null) {
            return level.random.nextInt(4);
        }

        // Prioritize armor pieces the player does not currently wear or carry
        List<Integer> missing = new ArrayList<>();
        Item[] armorOrder = new Item[]{
                ModItems.RONOVA_HELMET.get(),
                ModItems.RONOVA_CHESTPLATE.get(),
                ModItems.RONOVA_LEGGINGS.get(),
                ModItems.RONOVA_BOOTS.get()
        };
        EquipmentSlot[] slots = new EquipmentSlot[]{
                EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
        };
        for (int i = 0; i < 4; i++) {
            boolean hasEquipped = player.getItemBySlot(slots[i]).is(armorOrder[i]);
            boolean hasInInv = false;
            for (int s = 0; s < player.getInventory().getContainerSize(); s++) {
                if (player.getInventory().getItem(s).is(armorOrder[i])) {
                    hasInInv = true;
                    break;
                }
            }
            if (!hasEquipped && !hasInInv) {
                missing.add(i);
            }
        }

        CompoundTag persisted = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        int lastDrop = persisted.contains(TAG_LAST_DROP) ? persisted.getInt(TAG_LAST_DROP) : -1;
        int repeatCount = persisted.getInt(TAG_REPEAT_COUNT);

        int chosen;
        if (!missing.isEmpty()) {
            chosen = missing.get(level.random.nextInt(missing.size()));
        } else if (lastDrop >= 0 && lastDrop < 4 && repeatCount >= 1) {
            int pick = level.random.nextInt(3);
            chosen = (pick >= lastDrop) ? pick + 1 : pick;
        } else {
            chosen = level.random.nextInt(4);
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

    public static void tick(Level level, BlockPos pos, BlockState state, DeathBossChestBlockEntity be) {
        if (state.getValue(DeathBossChestBlock.STATE) != 1) {
            return;
        }

        if (level.isClientSide) {
            be.spinTicks++;
            return;
        }

        be.spinTicks++;
        if (be.spinTicks < 64) {
            int step = be.spinTicks < 30 ? 3 : (be.spinTicks < 50 ? 5 : 8);
            if (be.spinTicks % step == 0) {
                be.displayIndex = (be.displayIndex + 1) % 4;
                level.playSound(null, pos, SoundEvents.NOTE_BLOCK_HAT.value(), SoundSource.BLOCKS,
                        0.6F, 1.15F + (be.spinTicks * 0.01F));
                be.syncToClients(level, pos, state);
            }
            if (level instanceof ServerLevel sl && be.spinTicks % 2 == 0) {
                double a = be.spinTicks * 0.35;
                sl.sendParticles(CRIMSON_DUST,
                        pos.getX() + 0.5 + Math.cos(a) * 0.75,
                        pos.getY() + 1.15,
                        pos.getZ() + 0.5 + Math.sin(a) * 0.75,
                        1, 0.02, 0.05, 0.02, 0.0);
            }
        } else if (be.spinTicks == 64) {
            be.displayIndex = be.winningIndex;
            level.playSound(null, pos, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 0.9F, 1.35F);
            be.syncToClients(level, pos, state);
        } else if (be.spinTicks >= 80) {
            ItemStack reward = getRewardByIndex(be.winningIndex);
            ItemEntity drop = new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 1.25, pos.getZ() + 0.5, reward);
            drop.setDeltaMovement(0.0, 0.22, 0.0);
            drop.setPickUpDelay(5);
            level.addFreshEntity(drop);

            if (level instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 1.35, pos.getZ() + 0.5,
                        24, 0.4, 0.4, 0.4, 0.08);
                sl.sendParticles(GOLD_DUST, pos.getX() + 0.5, pos.getY() + 1.25, pos.getZ() + 0.5,
                        18, 0.35, 0.35, 0.35, 0.02);
            }

            level.playSound(null, pos, SoundEvents.TOTEM_USE, SoundSource.BLOCKS, 0.7F, 1.05F);
            for (Player p : level.getEntitiesOfClass(Player.class, new AABB(pos).inflate(10.0))) {
                p.displayClientMessage(Component.translatable("message.ronova.chest_reward", reward.getHoverName()), true);
            }

            be.spinTicks = 0;
            BlockState opened = state.setValue(DeathBossChestBlock.STATE, 2);
            level.setBlock(pos, opened, 3);
            be.syncToClients(level, pos, opened);
        }
    }

    private void syncToClients(Level level, BlockPos pos, BlockState state) {
        this.setChanged();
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
        this.saveAdditional(tag);
        return tag;
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
