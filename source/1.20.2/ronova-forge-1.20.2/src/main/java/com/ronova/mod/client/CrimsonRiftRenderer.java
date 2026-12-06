package com.ronova.mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.ronova.mod.RonovaMod;
import com.ronova.mod.entity.CrimsonRiftEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

public class CrimsonRiftRenderer extends EntityRenderer<CrimsonRiftEntity> {
    private static final ResourceLocation RIFT_TEXTURE =
            new ResourceLocation(RonovaMod.MODID, "textures/entity/crimson_rift_eye.png");

    public CrimsonRiftRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(CrimsonRiftEntity entity, float entityYaw, float partialTicks,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        float age = entity.tickCount + partialTicks;
        float maxLife = Math.max(1.0F, entity.getMaxLife());
        float openProgress = Math.min(1.0F, age / 5.0F);
        float closeProgress = age > maxLife - 7.0F ? Math.max(0.0F, (maxLife - age) / 7.0F) : 1.0F;
        float scale = entity.getRiftScale() * openProgress * closeProgress;
        if (scale <= 0.02F) return;

        poseStack.pushPose();
        if (entity.isSkyMode()) {
            // Wide overhead sky tear with 7 watching Ronova eyes angled toward the battlefield
            poseStack.mulPose(Axis.YP.rotationDegrees(-entity.getRiftYaw()));
            poseStack.mulPose(Axis.XP.rotationDegrees(62.0F));
            float pulse = 1.0F + (float) Math.sin(age * 0.22F) * 0.035F;
            poseStack.scale(scale * 1.30F * pulse, scale * 0.92F * pulse, 1.0F);
        } else {
            poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - entity.getRiftYaw()));
            poseStack.scale(scale * 1.25F, scale * 0.95F, 1.0F);
        }

        VertexConsumer vc = buffer.getBuffer(RenderType.entityCutoutNoCull(RIFT_TEXTURE));
        Matrix4f mat = poseStack.last().pose();
        Matrix3f norm = poseStack.last().normal();
        int light = LightTexture.FULL_BRIGHT;

        vc.vertex(mat, -0.5F, -0.5F, 0.0F).color(255, 255, 255, 255).uv(0, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(norm, 0, 0, 1).endVertex();
        vc.vertex(mat, 0.5F, -0.5F, 0.0F).color(255, 255, 255, 255).uv(1, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(norm, 0, 0, 1).endVertex();
        vc.vertex(mat, 0.5F, 0.5F, 0.0F).color(255, 255, 255, 255).uv(1, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(norm, 0, 0, 1).endVertex();
        vc.vertex(mat, -0.5F, 0.5F, 0.0F).color(255, 255, 255, 255).uv(0, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(norm, 0, 0, 1).endVertex();

        poseStack.popPose();
        super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(CrimsonRiftEntity entity) {
        return RIFT_TEXTURE;
    }
}
