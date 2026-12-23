package com.remielle.mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;

/**
 * Vanilla RenderLayer attaching Remielle's 4 Lumen Refraction wings behind PlayerModel.body.
 */
public class RemielleWingsVanillaLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    public RemielleWingsVanillaLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight,
                       AbstractClientPlayer player, float limbSwing, float limbSwingAmount,
                       float partialTicks, float ageInTicks, float netHeadYaw, float headPitch) {
        poseStack.pushPose();
        this.getParentModel().body.translateAndRotate(poseStack);
        RemiellePlayerWingsRenderer.renderFromBodyOrigin(poseStack, buffer, player, partialTicks);
        poseStack.popPose();
    }
}
