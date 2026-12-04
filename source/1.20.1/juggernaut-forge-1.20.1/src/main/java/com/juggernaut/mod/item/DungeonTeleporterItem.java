package com.juggernaut.mod.item;

import com.juggernaut.mod.JuggernautMod;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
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

import java.util.List;

public class DungeonTeleporterItem extends Item {
    private static final ResourceKey<Structure> TEMPLE_KEY = ResourceKey.create(
            Registries.STRUCTURE, new ResourceLocation(JuggernautMod.MODID, "isle_temple"));

    public DungeonTeleporterItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide || !(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
        }

        if (player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.fail(stack);
        }

        ServerLevel overworld = serverPlayer.server.getLevel(Level.OVERWORLD);
        if (overworld == null) {
            return InteractionResultHolder.fail(stack);
        }

        var registry = overworld.registryAccess().registryOrThrow(Registries.STRUCTURE);
        var holderOpt = registry.getHolder(TEMPLE_KEY);
        if (holderOpt.isEmpty()) {
            serverPlayer.displayClientMessage(Component.literal("§cСвятилище Острова Масок не найдено в реестре."), true);
            return InteractionResultHolder.fail(stack);
        }

        var holderSet = HolderSet.direct(holderOpt.get());
        var found = overworld.getChunkSource().getGenerator().findNearestMapStructure(
                overworld, holderSet, serverPlayer.blockPosition(), 120, false);

        if (found == null) {
            serverPlayer.displayClientMessage(Component.literal("§cПоблизости не найдено Додзё Острова Масок."), true);
            return InteractionResultHolder.fail(stack);
        }

        BlockPos p = found.getFirst();
        overworld.getChunk(p.getX() >> 4, p.getZ() >> 4);
        int surfaceY = overworld.getHeight(Heightmap.Types.MOTION_BLOCKING, p.getX(), p.getZ() + 12);
        double tx = p.getX() + 0.5;
        double ty = Math.max(surfaceY, overworld.getSeaLevel() + 2);
        double tz = p.getZ() + 12.5;

        serverPlayer.teleportTo(overworld, tx, ty, tz, 180.0F, 0.0F);
        overworld.playSound(null, tx, ty, tz, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0F, 1.1F);
        overworld.sendParticles(ParticleTypes.FLAME, tx, ty + 1.0, tz, 28, 0.4, 0.7, 0.4, 0.08);
        player.getCooldowns().addCooldown(this, 200);
        return InteractionResultHolder.success(stack);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.juggernaut.teleporter").withStyle(ChatFormatting.GOLD));
        super.appendHoverText(stack, level, tooltip, flag);
    }
}
