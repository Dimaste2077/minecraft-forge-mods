package com.doomslayer.mod.item;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.Structure;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.List;
import java.util.Optional;

public class DungeonTeleporterItem extends Item {
    private static final String TARGET_CITADEL = "doomslayer:hell_citadel";

    private static final DustParticleOptions HELL_DUST =
            new DustParticleOptions(new Vector3f(1.0F, 0.22F, 0.12F), 1.6F);

    public DungeonTeleporterItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) {
            return InteractionResultHolder.sidedSuccess(stack, true);
        }

        if (!(level instanceof ServerLevel serverLevel) || !(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResultHolder.pass(stack);
        }

        if (!serverLevel.dimension().equals(Level.NETHER)) {
            serverPlayer.displayClientMessage(Component.translatable("message.doomslayer.tp_nether_only"), true);
            return InteractionResultHolder.fail(stack);
        }

        ResourceKey<Structure> key = ResourceKey.create(Registries.STRUCTURE, new ResourceLocation(TARGET_CITADEL));
        Registry<Structure> registry = serverLevel.registryAccess().registryOrThrow(Registries.STRUCTURE);
        Optional<Holder.Reference<Structure>> holderOpt = registry.getHolder(key);

        if (holderOpt.isEmpty()) {
            serverPlayer.displayClientMessage(Component.translatable("message.doomslayer.tp_not_found"), true);
            return InteractionResultHolder.fail(stack);
        }

        var found = serverLevel.getChunkSource().getGenerator().findNearestMapStructure(
                serverLevel,
                HolderSet.direct(holderOpt.get()),
                serverPlayer.blockPosition(),
                220,
                false
        );

        if (found == null) {
            serverPlayer.displayClientMessage(Component.translatable("message.doomslayer.tp_not_found"), true);
            return InteractionResultHolder.fail(stack);
        }

        BlockPos center = found.getFirst();
        int destX = center.getX();
        int destZ = center.getZ() + 9; // Stand cleanly at the Southern side of the citadel arena

        serverLevel.getChunk(center.getX() >> 4, center.getZ() >> 4);
        serverLevel.getChunk(destX >> 4, destZ >> 4);

        // Scan Nether cavern column below bedrock roof (y=30..115) for arena floor
        int safeY = findNetherArenaFloorY(serverLevel, destX, destZ);

        serverPlayer.getCooldowns().addCooldown(this, 20);
        serverPlayer.teleportTo(serverLevel, destX + 0.5D, safeY + 0.2D, destZ + 0.5D, 180.0F, 0.0F);
        serverPlayer.resetFallDistance();

        serverLevel.playSound(null, destX, safeY, destZ, SoundEvents.ENDERMAN_TELEPORT,
                SoundSource.PLAYERS, 1.0F, 0.9F);
        serverLevel.sendParticles(ParticleTypes.FLASH, destX + 0.5, safeY + 1.0, destZ + 0.5, 1, 0, 0, 0, 0);
        serverLevel.sendParticles(HELL_DUST, destX + 0.5, safeY + 1.0, destZ + 0.5, 22, 0.6, 0.8, 0.6, 0);

        serverPlayer.displayClientMessage(
                Component.translatable("message.doomslayer.tp_success", destX, safeY, destZ), true);
        return InteractionResultHolder.success(stack);
    }

    private static int findNetherArenaFloorY(ServerLevel level, int x, int z) {
        for (int y = 32; y <= 112; y++) {
            BlockPos pos = new BlockPos(x, y, z);
            BlockState floor = level.getBlockState(pos);
            if (!floor.isAir() && floor.getFluidState().isEmpty()) {
                boolean open = true;
                for (int dy = 1; dy <= 5; dy++) {
                    if (!level.getBlockState(pos.above(dy)).isAir()) {
                        open = false;
                        break;
                    }
                }
                if (open) {
                    return y + 1;
                }
            }
        }
        return 40;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.doomslayer.tp_creative_only").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("tooltip.doomslayer.tp_usage").withStyle(ChatFormatting.GRAY));
        super.appendHoverText(stack, level, tooltip, flag);
    }
}
