package com.juggernaut.mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.juggernaut.mod.JuggernautMod;
import com.juggernaut.mod.entity.HealingWardEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

public class HealingWardRenderer extends EntityRenderer<HealingWardEntity> {
    private static final ResourceLocation WARD_TEX =
            new ResourceLocation(JuggernautMod.MODID, "textures/entity/healing_ward.png");

    public HealingWardRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(HealingWardEntity entity) {
        return WARD_TEX;
    }

    @Override
    public void render(HealingWardEntity entity, float entityYaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight) {
        float time = entity.tickCount + partialTick;
        float bob = (float) Math.sin(time * 0.16F) * 0.12F;

        poseStack.pushPose();
        poseStack.translate(0.0D, 0.45D + bob, 0.0D);
        poseStack.mulPose(Axis.YP.rotationDegrees((time * 4.5F) % 360.0F));

        VertexConsumer vc = buffer.getBuffer(RenderType.entityTranslucent(WARD_TEX));
        Matrix4f mat = poseStack.last().pose();
        Matrix3f norm = poseStack.last().normal();

        float s = 0.28F;
        float h = 0.36F;
        drawBox(vc, mat, norm, -s, -h, -s, s, h, s);

        poseStack.popPose();
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    private static void drawBox(VertexConsumer vc, Matrix4f mat, Matrix3f norm,
                                float x0, float y0, float z0, float x1, float y1, float z1) {
        quad(vc, mat, norm, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, 0, 0, 1);
        quad(vc, mat, norm, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, 0, 0, -1);
        quad(vc, mat, norm, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, -1, 0, 0);
        quad(vc, mat, norm, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, 1, 0, 0);
        quad(vc, mat, norm, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, 0, 1, 0);
        quad(vc, mat, norm, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, 0, -1, 0);
    }

    private static void quad(VertexConsumer vc, Matrix4f mat, Matrix3f norm,
                             float x1, float y1, float z1,
                             float x2, float y2, float z2,
                             float x3, float y3, float z3,
                             float x4, float y4, float z4,
                             float nx, float ny, float nz) {
        int light = LightTexture.FULL_BRIGHT;
        int ov = OverlayTexture.NO_OVERLAY;
        vc.vertex(mat, x1, y1, z1).color(255, 255, 255, 235).uv(0, 1).overlayCoords(ov).uv2(light).normal(norm, nx, ny, nz).endVertex();
        vc.vertex(mat, x2, y2, z2).color(255, 255, 255, 235).uv(1, 1).overlayCoords(ov).uv2(light).normal(norm, nx, ny, nz).endVertex();
        vc.vertex(mat, x3, y3, z3).color(255, 255, 255, 235).uv(1, 0).overlayCoords(ov).uv2(light).normal(norm, nx, ny, nz).endVertex();
        vc.vertex(mat, x4, y4, z4).color(255, 255, 255, 235).uv(0, 0).overlayCoords(ov).uv2(light).normal(norm, nx, ny, nz).endVertex();
    }
}
