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
        float openProgress = Math.min(1.0F, age / 6.0F);
        float closeProgress = age > maxLife - 7.0F ? Math.max(0.0F, (maxLife - age) / 7.0F) : 1.0F;
        float scale = entity.getRiftScale() * openProgress * closeProgress;
        if (scale <= 0.02F) return;

        poseStack.pushPose();
        if (entity.isSkyMode()) {
            // Overhead sky fracture tilted slightly toward camera/south, facing downward
            poseStack.mulPose(Axis.YP.rotationDegrees(-entity.getRiftYaw()));
            poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
            float pulse = 1.0F + (float) Math.sin(age * 0.25F) * 0.04F;
            poseStack.scale(scale * pulse, scale * pulse, 1.0F);
        } else {
            // Vertical eye rift opening in front of the caster
            poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - entity.getRiftYaw()));
            poseStack.scale(scale, scale, 1.0F);
        }

        VertexConsumer vc = buffer.getBuffer(RenderType.entityCutoutNoCull(RIFT_TEXTURE));
        Matrix4f mat = poseStack.last().pose();
        Matrix3f norm = poseStack.last().normal();
        int light = LightTexture.FULL_BRIGHT;

        vc.vertex(mat, -0.5F, -0.5F, 0.0F).color(255, 255, 255, 255).uv(0, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(norm, 0, 0, 1).endVertex();
        vc.vertex(mat, 0.5F, -0.5F, 0.0F).color(255, 255, 255, 255).uv(1, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(norm, 0, 0, 1).endVertex();
        vc.vertex(mat, 0.5F, 0.5F, 0.0F).color(255, 255, 255, 255).uv(1, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(norm, 0, 0, 1).endVertex();
        vc.vertex(mat, -0.5F, 0.5F, 0.0F).color(255, 255, 255, 255).uv(0, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(norm, 0, 0, 1).endVertex();

        // Glowing crimson judgment rays descending from sky rift
        if (entity.isSkyMode() && age >= 8.0F) {
            VertexConsumer rays = buffer.getBuffer(RenderType.lightning());
            int alpha = (int) (145 * closeProgress);
            for (int i = 0; i < 4; i++) {
                float rx = (i - 1.5F) * 0.22F;
                float ry = ((i & 1) == 0 ? 0.05F : -0.05F);
                rays.vertex(mat, rx - 0.04F, ry, 0.02F).color(235, 34, 52, alpha).endVertex();
                rays.vertex(mat, rx + 0.04F, ry, 0.02F).color(255, 195, 78, alpha).endVertex();
                rays.vertex(mat, rx + 0.09F, ry, 1.35F).color(180, 14, 28, 15).endVertex();
                rays.vertex(mat, rx - 0.09F, ry, 1.35F).color(180, 14, 28, 15).endVertex();
            }
        }

        poseStack.popPose();
        super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(CrimsonRiftEntity entity) {
        return RIFT_TEXTURE;
    }
}
