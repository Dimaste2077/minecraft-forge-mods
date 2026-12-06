package com.ronova.mod.item;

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
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.List;
import java.util.Optional;

public class DungeonTeleporterItem extends Item {
    private static final DustParticleOptions CRIMSON_DUST =
            new DustParticleOptions(new Vector3f(0.88F, 0.08F, 0.20F), 1.55F);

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

        if (!serverLevel.dimension().equals(Level.OVERWORLD)) {
            serverPlayer.displayClientMessage(Component.translatable("message.ronova.tp_overworld_only"), true);
            return InteractionResultHolder.fail(stack);
        }

        ResourceKey<Structure> key = ResourceKey.create(Registries.STRUCTURE,
                new ResourceLocation("ronova", "death_sanctum"));
        Registry<Structure> registry = serverLevel.registryAccess().registryOrThrow(Registries.STRUCTURE);
        Optional<Holder.Reference<Structure>> holderOpt = registry.getHolder(key);

        if (holderOpt.isEmpty()) {
            serverPlayer.displayClientMessage(Component.translatable("message.ronova.tp_not_found"), true);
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
            serverPlayer.displayClientMessage(Component.translatable("message.ronova.tp_not_found"), true);
            return InteractionResultHolder.fail(stack);
        }

        BlockPos center = found.getFirst();
        int destX = center.getX();
        int destZ = center.getZ() + 9;
        serverLevel.getChunkAt(new BlockPos(destX, 64, destZ));
        int destY = serverLevel.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, destX, destZ);
        if (destY < serverLevel.getSeaLevel()) {
            destY = serverLevel.getSeaLevel() + 2;
        }

        serverPlayer.teleportTo(serverLevel, destX + 0.5D, destY + 0.5D, destZ + 0.5D, 180.0F, 0.0F);
        serverPlayer.fallDistance = 0.0F;
        serverPlayer.getCooldowns().addCooldown(this, 60);

        serverLevel.playSound(null, destX, destY, destZ, SoundEvents.ENDERMAN_TELEPORT,
                SoundSource.PLAYERS, 1.0F, 0.72F);
        serverLevel.sendParticles(CRIMSON_DUST, destX + 0.5, destY + 1.0, destZ + 0.5, 32, 0.6, 0.9, 0.6, 0.05);
        serverLevel.sendParticles(ParticleTypes.PORTAL, destX + 0.5, destY + 1.0, destZ + 0.5, 25, 0.5, 0.8, 0.5, 0.1);
        serverPlayer.displayClientMessage(Component.translatable("message.ronova.tp_success"), true);

        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.ronova.tp").withStyle(ChatFormatting.RED));
        super.appendHoverText(stack, level, tooltip, flag);
    }
}
