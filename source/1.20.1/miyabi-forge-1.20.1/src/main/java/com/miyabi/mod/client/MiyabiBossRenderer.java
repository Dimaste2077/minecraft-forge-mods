package com.miyabi.mod.client;

import com.miyabi.mod.MiyabiMod;
import com.miyabi.mod.entity.MiyabiBossEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

public class MiyabiBossRenderer extends HumanoidMobRenderer<MiyabiBossEntity, PlayerModel<MiyabiBossEntity>> {
    private static final ResourceLocation BOSS_TEXTURE =
            new ResourceLocation(MiyabiMod.MODID, "textures/entity/miyabi_boss.png");
    private static final ResourceLocation EARS_TEXTURE =
            new ResourceLocation(MiyabiMod.MODID, "textures/models/armor/miyabi_helmet_layer.png");
    private static final ResourceLocation SPIRIT_TEXTURE =
            new ResourceLocation(MiyabiMod.MODID, "textures/entity/tailless_spirit.png");
    private static final double LOD_DIST_SQR = 2304.0D; // 48 blocks

    public MiyabiBossRenderer(EntityRendererProvider.Context context) {
        super(context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM), true), 0.55F);
        this.addLayer(new ItemInHandLayer<>(this, context.getItemInHandRenderer()));
        this.addLayer(new BossEarsLayer(this, new MiyabiHelmetModel(context.bakeLayer(MiyabiHelmetModel.LAYER_LOCATION))));
    }

    private static class BossEarsLayer extends RenderLayer<MiyabiBossEntity, PlayerModel<MiyabiBossEntity>> {
        private final MiyabiHelmetModel earModel;

        BossEarsLayer(MiyabiBossRenderer parent, MiyabiHelmetModel earModel) {
            super(parent);
            this.earModel = earModel;
        }

        @Override
        public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight,
                           MiyabiBossEntity entity, float limbSwing, float limbSwingAmount,
                           float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            if (entity.isInvisible()) return;
            VertexConsumer vc = buffer.getBuffer(RenderType.entityCutoutNoCull(EARS_TEXTURE));
            int overlay = LivingEntityRenderer.getOverlayCoords(entity, 0.0F);
            this.earModel.renderEarsOnly(this.getParentModel().head, poseStack, vc, packedLight, overlay);
        }
    }

    @Override
    public ResourceLocation getTextureLocation(MiyabiBossEntity entity) {
        return BOSS_TEXTURE;
    }

    @Override
    public void render(MiyabiBossEntity entity, float entityYaw, float partialTicks,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);

        if (!entity.isInvisible() && this.entityRenderDispatcher.distanceToSqr(entity) <= LOD_DIST_SQR) {
            renderTaillessSpirit(entity, partialTicks, poseStack, buffer);
        }
    }

    private void renderTaillessSpirit(MiyabiBossEntity entity, float partialTicks,
                                      PoseStack poseStack, MultiBufferSource buffer) {
        float time = entity.tickCount + partialTicks;
        float bob = (float) Math.sin(time * 0.12F) * 0.12F;
        float bodyYaw = entity.yBodyRotO + (entity.yBodyRot - entity.yBodyRotO) * partialTicks;

        poseStack.pushPose();
        poseStack.translate(0.0D, 1.95D + bob, 0.0D);
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - bodyYaw));
        poseStack.translate(0.65D, 0.0D, 0.20D);
        poseStack.mulPose(Axis.YP.rotationDegrees(bodyYaw - 180.0F));
        poseStack.mulPose(this.entityRenderDispatcher.cameraOrientation());
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
        float scale = entity.getPhase() == 2 ? 0.62F : 0.48F;
        poseStack.scale(scale, scale, scale);

        VertexConsumer vc = buffer.getBuffer(RenderType.entityCutoutNoCull(SPIRIT_TEXTURE));
        Matrix4f mat = poseStack.last().pose();
        Matrix3f norm = poseStack.last().normal();

        vc.vertex(mat, -0.5F, -0.5F, 0.0F).color(255, 255, 255, 255).uv(0, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(norm, 0, 1, 0).endVertex();
        vc.vertex(mat, 0.5F, -0.5F, 0.0F).color(255, 255, 255, 255).uv(1, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(norm, 0, 1, 0).endVertex();
        vc.vertex(mat, 0.5F, 0.5F, 0.0F).color(255, 255, 255, 255).uv(1, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(norm, 0, 1, 0).endVertex();
        vc.vertex(mat, -0.5F, 0.5F, 0.0F).color(255, 255, 255, 255).uv(0, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(norm, 0, 1, 0).endVertex();

        poseStack.popPose();
    }
}
