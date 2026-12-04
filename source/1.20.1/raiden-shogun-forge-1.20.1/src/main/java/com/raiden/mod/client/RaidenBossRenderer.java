package com.raiden.mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.raiden.mod.RaidenMod;
import com.raiden.mod.entity.RaidenBossEntity;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

public class RaidenBossRenderer extends HumanoidMobRenderer<RaidenBossEntity, PlayerModel<RaidenBossEntity>> {
    private static final ResourceLocation BOSS_TEXTURE =
            new ResourceLocation(RaidenMod.MODID, "textures/entity/raiden_boss.png");

    private static final int HALO_SEGS = 24;
    private static final double AURA_LOD_DIST_SQR = 2304.0D; // 48 blocks
    private static final double WEAPON_LOD_DIST_SQR = 1296.0D; // 36 blocks
    private static final float[] HALO_COS = new float[HALO_SEGS + 1];
    private static final float[] HALO_SIN = new float[HALO_SEGS + 1];
    private static final float[] SPIKE_COS = {1.0F, 0.0F, -1.0F, 0.0F};
    private static final float[] SPIKE_SIN = {0.0F, 1.0F, 0.0F, -1.0F};

    static {
        for (int i = 0; i <= HALO_SEGS; i++) {
            double a = (2.0 * Math.PI * i) / HALO_SEGS;
            HALO_COS[i] = (float) Math.cos(a);
            HALO_SIN[i] = (float) Math.sin(a);
        }
    }

    public RaidenBossRenderer(EntityRendererProvider.Context context) {
        super(context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false), 0.55F);
        this.addLayer(new ItemInHandLayer<>(this, context.getItemInHandRenderer()) {
            @Override
            public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight,
                               RaidenBossEntity entity, float limbSwing, float limbSwingAmount,
                               float partialTicks, float ageInTicks, float netHeadYaw, float headPitch) {
                if (RaidenBossRenderer.this.entityRenderDispatcher.distanceToSqr(entity) <= WEAPON_LOD_DIST_SQR) {
                    super.render(poseStack, buffer, packedLight, entity, limbSwing, limbSwingAmount,
                            partialTicks, ageInTicks, netHeadYaw, headPitch);
                }
            }
        });
    }

    @Override
    public ResourceLocation getTextureLocation(RaidenBossEntity entity) {
        return BOSS_TEXTURE;
    }

    @Override
    public void render(RaidenBossEntity entity, float entityYaw, float partialTicks,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);

        if ((entity.getPhase() == 2 || entity.isChanneling())
                && this.entityRenderDispatcher.distanceToSqr(entity) <= AURA_LOD_DIST_SQR) {
            renderChakraHalo(entity, partialTicks, poseStack, buffer);
        }
    }

    private void renderChakraHalo(RaidenBossEntity entity, float partialTicks,
                                  PoseStack poseStack, MultiBufferSource buffer) {
        poseStack.pushPose();
        float bodyYaw = entity.yBodyRotO + (entity.yBodyRot - entity.yBodyRotO) * partialTicks;
        poseStack.translate(0.0, 1.38, 0.0);
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - bodyYaw));
        poseStack.translate(0.0, 0.0, -0.32);

        float rot = (entity.tickCount + partialTicks) * 1.4F;
        poseStack.mulPose(Axis.ZP.rotationDegrees(rot));

        VertexConsumer vc = buffer.getBuffer(RenderType.lightning());
        Matrix4f mat = poseStack.last().pose();

        float rInner = entity.getPhase() == 2 ? 1.15F : 0.85F;
        float rOuter = rInner + 0.14F;

        for (int i = 0; i < HALO_SEGS; i++) {
            float c0 = HALO_COS[i];
            float s0 = HALO_SIN[i];
            float c1 = HALO_COS[i + 1];
            float s1 = HALO_SIN[i + 1];

            vc.vertex(mat, c0 * rInner, s0 * rInner, 0).color(165, 65, 255, 220).endVertex();
            vc.vertex(mat, c0 * rOuter, s0 * rOuter, 0).color(220, 165, 255, 240).endVertex();
            vc.vertex(mat, c1 * rOuter, s1 * rOuter, 0).color(220, 165, 255, 240).endVertex();
            vc.vertex(mat, c1 * rInner, s1 * rInner, 0).color(165, 65, 255, 220).endVertex();
        }

        // 4 glowing Electro Magatsu spikes extending outward in Phase 2 (no inner pose allocations)
        if (entity.getPhase() == 2) {
            float tip = rOuter + 0.72F;
            float baseIn = rOuter - 0.1F;
            for (int k = 0; k < 4; k++) {
                float cos = SPIKE_COS[k];
                float sin = SPIKE_SIN[k];
                // Local (x, y) rotated by k*90: rx = x*cos - y*sin, ry = x*sin + y*cos
                vc.vertex(mat, -0.09F * cos - rOuter * sin, -0.09F * sin + rOuter * cos, 0).color(185, 95, 255, 230).endVertex();
                vc.vertex(mat, -tip * sin, tip * cos, 0).color(245, 210, 255, 255).endVertex();
                vc.vertex(mat, 0.09F * cos - rOuter * sin, 0.09F * sin + rOuter * cos, 0).color(185, 95, 255, 230).endVertex();
                vc.vertex(mat, -baseIn * sin, baseIn * cos, 0).color(130, 40, 210, 200).endVertex();
            }
        }

        poseStack.popPose();
    }
}
