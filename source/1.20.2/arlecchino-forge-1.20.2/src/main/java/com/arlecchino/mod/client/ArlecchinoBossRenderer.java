package com.arlecchino.mod.client;

import com.arlecchino.mod.ArlecchinoMod;
import com.arlecchino.mod.entity.ArlecchinoBossEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

public class ArlecchinoBossRenderer extends HumanoidMobRenderer<ArlecchinoBossEntity, PlayerModel<ArlecchinoBossEntity>> {
    private static final ResourceLocation BOSS_TEXTURE =
            new ResourceLocation(ArlecchinoMod.MODID, "textures/entity/arlecchino_boss.png");

    private static final double AURA_LOD_DIST_SQR = 2304.0D; // 48 blocks

    public ArlecchinoBossRenderer(EntityRendererProvider.Context context) {
        super(context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false), 0.55F);
        this.addLayer(new ItemInHandLayer<>(this, context.getItemInHandRenderer()));
    }

    @Override
    public ResourceLocation getTextureLocation(ArlecchinoBossEntity entity) {
        return BOSS_TEXTURE;
    }

    @Override
    public void render(ArlecchinoBossEntity entity, float entityYaw, float partialTicks,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);

        if ((entity.getPhase() == 2 || entity.isBlockingStance())
                && this.entityRenderDispatcher.distanceToSqr(entity) <= AURA_LOD_DIST_SQR) {
            renderBalemoonWings(entity, partialTicks, poseStack, buffer);
        }
    }

    private void renderBalemoonWings(ArlecchinoBossEntity entity, float partialTicks,
                                     PoseStack poseStack, MultiBufferSource buffer) {
        poseStack.pushPose();
        float bodyYaw = entity.yBodyRotO + (entity.yBodyRot - entity.yBodyRotO) * partialTicks;
        poseStack.translate(0.0, 1.32, 0.0);
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - bodyYaw));
        poseStack.translate(0.0, 0.0, -0.22);

        float flap = (float) Math.sin((entity.tickCount + partialTicks) * 0.16F) * 6.0F;
        VertexConsumer vc = buffer.getBuffer(RenderType.lightning());

        int pairs = entity.getPhase() == 2 ? 3 : 1;
        for (int p = 0; p < pairs; p++) {
            float yOffset = (1 - p) * 0.18F;
            float baseAngleZ = (p == 0 ? 32.0F : p == 1 ? 6.0F : -22.0F) + flap * (p == 0 ? 1.0F : 0.6F);
            float length = p == 1 ? 2.15F : 1.75F;

            for (int side = -1; side <= 1; side += 2) {
                poseStack.pushPose();
                poseStack.translate(side * 0.14, yOffset, 0.0);
                poseStack.mulPose(Axis.YP.rotationDegrees(side * -22.0F));
                poseStack.mulPose(Axis.ZP.rotationDegrees(side * baseAngleZ));
                drawWingBlade(poseStack.last().pose(), vc, side, length);
                poseStack.popPose();
            }
        }

        poseStack.popPose();
    }

    private static void drawWingBlade(Matrix4f mat, VertexConsumer vc, int side, float len) {
        float x0 = 0.0F;
        float x1 = side * len * 0.45F;
        float x2 = side * len;
        float yTop = 0.22F;
        float yMid = 0.34F;
        float yBot = -0.14F;

        // Glowing crimson inner web + dark crimson edge
        vc.vertex(mat, x0, yTop, 0.0F).color(210, 22, 42, 200).endVertex();
        vc.vertex(mat, x1, yMid, -0.04F).color(255, 68, 76, 220).endVertex();
        vc.vertex(mat, x2, 0.04F, -0.06F).color(140, 12, 24, 175).endVertex();
        vc.vertex(mat, x1, yBot, -0.02F).color(45, 6, 12, 210).endVertex();
    }
}
