package com.juggernaut.mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.juggernaut.mod.JuggernautMod;
import com.juggernaut.mod.entity.JuggernautBossEntity;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

public class JuggernautBossRenderer extends HumanoidMobRenderer<JuggernautBossEntity, PlayerModel<JuggernautBossEntity>> {
    private static final ResourceLocation BOSS_TEXTURE =
            new ResourceLocation(JuggernautMod.MODID, "textures/entity/juggernaut_boss.png");

    private static final double LOD_DIST_SQR = 4096.0D;

    public JuggernautBossRenderer(EntityRendererProvider.Context context) {
        super(context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM), true), 0.55F);
        this.addLayer(new ItemInHandLayer<>(this, context.getItemInHandRenderer()) {
            @Override
            public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight,
                               JuggernautBossEntity entity, float limbSwing, float limbSwingAmount,
                               float partialTicks, float ageInTicks, float netHeadYaw, float headPitch) {
                if (JuggernautBossRenderer.this.entityRenderDispatcher.distanceToSqr(entity) <= LOD_DIST_SQR) {
                    if (entity.isSpinning()) {
                        poseStack.pushPose();
                        poseStack.mulPose(Axis.YP.rotationDegrees((ageInTicks * 38.0F) % 360.0F));
                        super.render(poseStack, buffer, packedLight, entity, limbSwing, limbSwingAmount,
                                partialTicks, ageInTicks, netHeadYaw, headPitch);
                        poseStack.popPose();
                    } else {
                        super.render(poseStack, buffer, packedLight, entity, limbSwing, limbSwingAmount,
                                partialTicks, ageInTicks, netHeadYaw, headPitch);
                    }
                }
            }
        });
        this.addLayer(new WarAuraLayer(this));
    }

    @Override
    public ResourceLocation getTextureLocation(JuggernautBossEntity entity) {
        return BOSS_TEXTURE;
    }

    private class WarAuraLayer extends RenderLayer<JuggernautBossEntity, PlayerModel<JuggernautBossEntity>> {
        public WarAuraLayer(RenderLayerParent<JuggernautBossEntity, PlayerModel<JuggernautBossEntity>> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight,
                           JuggernautBossEntity entity, float limbSwing, float limbSwingAmount,
                           float partialTicks, float ageInTicks, float netHeadYaw, float headPitch) {
            if (entity.isInvisible() || JuggernautBossRenderer.this.entityRenderDispatcher.distanceToSqr(entity) > LOD_DIST_SQR) {
                return;
            }
            boolean p2 = entity.getPhase() == 2;
            boolean spinning = entity.isSpinning();
            if (!p2 && !spinning) {
                return;
            }

            poseStack.pushPose();
            if (spinning) {
                poseStack.mulPose(Axis.YP.rotationDegrees(ageInTicks * 42.0F));
            }
            VertexConsumer glow = buffer.getBuffer(RenderType.lightning());
            Matrix4f mat = poseStack.last().pose();
            float r = spinning ? 1.85F : 1.15F;
            int cr = p2 ? 245 : 255;
            int cg = p2 ? 90 : 175;
            int cb = 35;

            for (int i = 0; i < 4; i++) {
                double a0 = (Math.PI * 0.5) * i;
                double a1 = a0 + 0.9;
                glow.vertex(mat, (float) Math.cos(a0) * r, 0.95F, (float) Math.sin(a0) * r).color(cr, cg, cb, 210).endVertex();
                glow.vertex(mat, (float) Math.cos(a1) * r, 1.08F, (float) Math.sin(a1) * r).color(255, 225, 110, 235).endVertex();
                glow.vertex(mat, (float) Math.cos(a1) * (r * 0.72F), 1.02F, (float) Math.sin(a1) * (r * 0.72F)).color(210, 50, 30, 175).endVertex();
                glow.vertex(mat, (float) Math.cos(a0) * (r * 0.72F), 0.88F, (float) Math.sin(a0) * (r * 0.72F)).color(cr, cg, cb, 160).endVertex();
            }
            poseStack.popPose();
        }
    }
}
