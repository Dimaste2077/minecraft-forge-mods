package com.juggernaut.mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.juggernaut.mod.block.JuggernautBossChestBlock;
import com.juggernaut.mod.block.JuggernautBossChestBlockEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

public class JuggernautBossChestRenderer implements BlockEntityRenderer<JuggernautBossChestBlockEntity> {
    private final ItemRenderer itemRenderer;

    public JuggernautBossChestRenderer(BlockEntityRendererProvider.Context context) {
        this.itemRenderer = context.getItemRenderer();
    }

    @Override
    public void render(JuggernautBossChestBlockEntity be, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {
        BlockState state = be.getBlockState();
        if (state.getValue(JuggernautBossChestBlock.STATE) != 1) {
            return;
        }

        ItemStack shown = JuggernautBossChestBlockEntity.getRewardByIndex(be.getDisplayIndex());
        float time = be.getSpinTicks() + partialTick;
        float bob = (float) Math.sin(time * 0.18F) * 0.08F;

        poseStack.pushPose();
        poseStack.translate(0.5D, 1.38D + bob, 0.5D);
        float scale = be.getSpinTicks() >= 64 ? 1.15F : 0.92F;
        poseStack.scale(scale, scale, scale);
        float spinSpeed = be.getSpinTicks() >= 64 ? 4.5F : 14.0F;
        poseStack.mulPose(Axis.YP.rotationDegrees(time * spinSpeed));

        this.itemRenderer.renderStatic(
                shown,
                ItemDisplayContext.GROUND,
                LightTexture.FULL_BRIGHT,
                packedOverlay,
                poseStack,
                buffer,
                be.getLevel(),
                0
        );
        poseStack.popPose();
    }
}
