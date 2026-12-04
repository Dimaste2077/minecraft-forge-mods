package com.arlecchino.mod.client;

import com.arlecchino.mod.entity.ThrownScytheEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemDisplayContext;

public class ThrownScytheRenderer extends EntityRenderer<ThrownScytheEntity> {
    private final ItemRenderer itemRenderer;

    public ThrownScytheRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.itemRenderer = context.getItemRenderer();
    }

    @Override
    public void render(ThrownScytheEntity entity, float entityYaw, float partialTicks,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        poseStack.pushPose();
        poseStack.scale(1.75F, 1.75F, 1.75F);

        if (entity.isSpinning()) {
            float spin = (entity.tickCount + partialTicks) * 42.0F;
            poseStack.mulPose(Axis.YP.rotationDegrees(entityYaw));
            poseStack.mulPose(Axis.ZP.rotationDegrees(72.0F));
            poseStack.mulPose(Axis.XP.rotationDegrees(-spin));
            poseStack.translate(0.0, -0.32, 0.0);
        } else {
            poseStack.translate(0.0, 0.25, 0.0);
            poseStack.mulPose(Axis.YP.rotationDegrees(entityYaw));
            poseStack.mulPose(Axis.XP.rotationDegrees(155.0F));
        }

        this.itemRenderer.renderStatic(
                entity.getItem(),
                ItemDisplayContext.NONE,
                15728880,
                OverlayTexture.NO_OVERLAY,
                poseStack,
                buffer,
                entity.level(),
                entity.getId()
        );
        poseStack.popPose();
        super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(ThrownScytheEntity entity) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}
