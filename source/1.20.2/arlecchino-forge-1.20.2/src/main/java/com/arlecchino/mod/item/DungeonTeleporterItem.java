package com.arlecchino.mod.item;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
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
import net.minecraftforge.fml.ModList;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.List;
import java.util.Optional;

public class DungeonTeleporterItem extends Item {
    private static final String TAG_TARGET = "TargetDungeon";
    private static final String TARGET_ARLECCHINO = "arlecchino:crimson_sanctum";
    private static final String TARGET_RAIDEN = "raidenshogun:eternity_shrine";

    private static final DustParticleOptions CRIMSON_DUST =
            new DustParticleOptions(new Vector3f(0.92F, 0.08F, 0.18F), 1.6F);

    public DungeonTeleporterItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    private static String getTargetId(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag != null && tag.contains(TAG_TARGET)) {
            String val = tag.getString(TAG_TARGET);
            if (TARGET_RAIDEN.equals(val) && ModList.get().isLoaded("raidenshogun")) {
                return TARGET_RAIDEN;
            }
        }
        return TARGET_ARLECCHINO;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) {
            return InteractionResultHolder.sidedSuccess(stack, true);
        }

        if (player.isShiftKeyDown()) {
            if (ModList.get().isLoaded("raidenshogun")) {
                String current = getTargetId(stack);
                String next = TARGET_ARLECCHINO.equals(current) ? TARGET_RAIDEN : TARGET_ARLECCHINO;
                stack.getOrCreateTag().putString(TAG_TARGET, next);
                String labelKey = TARGET_RAIDEN.equals(next)
                        ? "message.arlecchino.tp_mode_raiden"
                        : "message.arlecchino.tp_mode_arlecchino";
                player.displayClientMessage(Component.translatable(labelKey), true);
                level.playSound(null, player.blockPosition(), SoundEvents.UI_BUTTON_CLICK.value(),
                        SoundSource.PLAYERS, 0.8F, 1.2F);
                return InteractionResultHolder.consume(stack);
            }
        }

        if (!(level instanceof ServerLevel serverLevel) || !(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResultHolder.pass(stack);
        }

        if (!serverLevel.dimension().equals(Level.OVERWORLD)) {
            serverPlayer.displayClientMessage(Component.translatable("message.arlecchino.tp_overworld_only"), true);
            return InteractionResultHolder.fail(stack);
        }

        String targetIdStr = getTargetId(stack);
        ResourceLocation rl = new ResourceLocation(targetIdStr);
        ResourceKey<Structure> key = ResourceKey.create(Registries.STRUCTURE, rl);
        Registry<Structure> registry = serverLevel.registryAccess().registryOrThrow(Registries.STRUCTURE);
        Optional<Holder.Reference<Structure>> holderOpt = registry.getHolder(key);

        if (holderOpt.isEmpty()) {
            serverPlayer.displayClientMessage(Component.translatable("message.arlecchino.tp_not_found"), true);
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
            serverPlayer.displayClientMessage(Component.translatable("message.arlecchino.tp_not_found"), true);
            return InteractionResultHolder.fail(stack);
        }

        BlockPos center = found.getFirst();
        int destX = center.getX();
        int destZ = center.getZ() + 9; // Stand cleanly at the Southern side of the arena

        // Force chunk generation at the structure center & landing spot before sampling surface Y
        serverLevel.getChunk(center.getX() >> 4, center.getZ() >> 4);
        serverLevel.getChunk(destX >> 4, destZ >> 4);

        int safeY = serverLevel.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, destX, destZ);
        if (safeY < serverLevel.getMinBuildHeight() + 5) {
            safeY = Math.max(serverLevel.getSeaLevel() + 2, 70);
        }

        serverPlayer.getCooldowns().addCooldown(this, 20);
        serverPlayer.teleportTo(serverLevel, destX + 0.5D, safeY + 0.2D, destZ + 0.5D, 180.0F, 0.0F);
        serverPlayer.resetFallDistance();

        serverLevel.playSound(null, destX, safeY, destZ, SoundEvents.ENDERMAN_TELEPORT,
                SoundSource.PLAYERS, 1.0F, 1.0F);
        serverLevel.sendParticles(ParticleTypes.FLASH, destX + 0.5, safeY + 1.0, destZ + 0.5, 1, 0, 0, 0, 0);
        serverLevel.sendParticles(CRIMSON_DUST, destX + 0.5, safeY + 1.0, destZ + 0.5, 22, 0.6, 0.8, 0.6, 0);

        String targetNameKey = TARGET_RAIDEN.equals(targetIdStr)
                ? "message.arlecchino.tp_success_raiden"
                : "message.arlecchino.tp_success_arlecchino";
        serverPlayer.displayClientMessage(Component.translatable(targetNameKey, center.getX(), safeY, center.getZ()), true);
        return InteractionResultHolder.success(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        String target = getTargetId(stack);
        String modeKey = TARGET_RAIDEN.equals(target)
                ? "tooltip.arlecchino.tp_target_raiden"
                : "tooltip.arlecchino.tp_target_arlecchino";
        tooltip.add(Component.translatable("tooltip.arlecchino.tp_creative_only").withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltip.add(Component.translatable(modeKey).withStyle(ChatFormatting.RED));
        tooltip.add(Component.translatable("tooltip.arlecchino.tp_usage").withStyle(ChatFormatting.GRAY));
    }
}
