package com.ronova.mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.ronova.mod.RonovaMod;
import com.ronova.mod.entity.RonovaBossEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

public class RonovaBossRenderer extends GeoEntityRenderer<RonovaBossEntity> {
    private static final ResourceLocation WINGS_TEXTURE =
            new ResourceLocation(RonovaMod.MODID, "textures/entity/ronova_wings.png");
    private static final double LOD_DIST_SQR = 4096.0D;

    public RonovaBossRenderer(EntityRendererProvider.Context context) {
        super(context, new RonovaBossModel());
        this.shadowRadius = 0.55F;
        this.addRenderLayer(new CrimsonCrescentWingsLayer(this));
    }

    private class CrimsonCrescentWingsLayer extends GeoRenderLayer<RonovaBossEntity> {
        CrimsonCrescentWingsLayer(RonovaBossRenderer parent) {
            super(parent);
        }

        @Override
        public void renderForBone(PoseStack poseStack, RonovaBossEntity entity, GeoBone bone,
                                  RenderType renderType, MultiBufferSource bufferSource,
                                  VertexConsumer buffer, float partialTick, int packedLight, int packedOverlay) {
            if (entity.isInvisible() || RonovaBossRenderer.this.entityRenderDispatcher.distanceToSqr(entity) > LOD_DIST_SQR) {
                return;
            }
            String name = bone.getName();
            int side;
            if ("wing_r".equals(name)) {
                side = -1;
            } else if ("wing_l".equals(name)) {
                side = 1;
            } else {
                return;
            }

            boolean p2 = entity.getPhase() == 2;
            boolean chan = entity.isChanneling();
            float width = (p2 || chan) ? 1.32F : 1.20F;
            // In GeckoLib bone space +Y is UP, -Y is DOWN
            float yTop = (p2 || chan) ? 1.62F : 1.48F;
            float yBot = -0.36F;

            VertexConsumer vc = bufferSource.getBuffer(RenderType.entityCutoutNoCull(WINGS_TEXTURE));
            Matrix4f mat = poseStack.last().pose();
            Matrix3f norm = poseStack.last().normal();

            float x0 = side * 0.04F;
            float x1 = side * width;
            int light = LightTexture.FULL_BRIGHT;

            vc.vertex(mat, x0, yTop, 0.0F).color(255, 255, 255, 255).uv(0.0F, 0.0F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(norm, 0, 0, 1).endVertex();
            vc.vertex(mat, x1, yTop, 0.0F).color(255, 255, 255, 255).uv(1.0F, 0.0F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(norm, 0, 0, 1).endVertex();
            vc.vertex(mat, x1, yBot, 0.0F).color(255, 255, 255, 255).uv(1.0F, 1.0F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(norm, 0, 0, 1).endVertex();
            vc.vertex(mat, x0, yBot, 0.0F).color(255, 255, 255, 255).uv(0.0F, 1.0F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(norm, 0, 0, 1).endVertex();
        }
    }
}
