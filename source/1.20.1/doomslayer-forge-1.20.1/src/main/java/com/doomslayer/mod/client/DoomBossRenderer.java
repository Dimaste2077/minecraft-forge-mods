package com.doomslayer.mod.client;

import com.doomslayer.mod.DoomSlayerMod;
import com.doomslayer.mod.entity.DoomBossEntity;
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

public class DoomBossRenderer extends HumanoidMobRenderer<DoomBossEntity, PlayerModel<DoomBossEntity>> {
    private static final ResourceLocation BOSS_TEXTURE =
            new ResourceLocation(DoomSlayerMod.MODID, "textures/entity/doom_boss.png");

    private static final double AURA_LOD_DIST_SQR = 2304.0D; // 48 blocks
    private static final float[] COS_4 = new float[4];
    private static final float[] SIN_4 = new float[4];
    private static final float[] COS_6 = new float[6];
    private static final float[] SIN_6 = new float[6];

    static {
        for (int i = 0; i < 4; i++) {
            double a = (2.0 * Math.PI * i) / 4.0;
            COS_4[i] = (float) Math.cos(a);
            SIN_4[i] = (float) Math.sin(a);
        }
        for (int i = 0; i < 6; i++) {
            double a = (2.0 * Math.PI * i) / 6.0;
            COS_6[i] = (float) Math.cos(a);
            SIN_6[i] = (float) Math.sin(a);
        }
    }

    public DoomBossRenderer(EntityRendererProvider.Context context) {
        super(context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false), 0.55F);
        this.addLayer(new ItemInHandLayer<>(this, context.getItemInHandRenderer()));
    }

    @Override
    public ResourceLocation getTextureLocation(DoomBossEntity entity) {
        return BOSS_TEXTURE;
    }

    @Override
    public void render(DoomBossEntity entity, float entityYaw, float partialTicks,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);

        if ((entity.getPhase() == 2 || entity.isAirborneState())
                && this.entityRenderDispatcher.distanceToSqr(entity) <= AURA_LOD_DIST_SQR) {
            renderHellAuraRing(entity, partialTicks, poseStack, buffer);
        }
    }

    private void renderHellAuraRing(DoomBossEntity entity, float partialTicks,
                                    PoseStack poseStack, MultiBufferSource buffer) {
        poseStack.pushPose();
        float bodyYaw = entity.yBodyRotO + (entity.yBodyRot - entity.yBodyRotO) * partialTicks;
        poseStack.translate(0.0, 1.38, 0.0);
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - bodyYaw));
        poseStack.translate(0.0, 0.0, -0.28);
        poseStack.mulPose(Axis.ZP.rotationDegrees((entity.tickCount + partialTicks) * 1.4F));

        VertexConsumer vc = buffer.getBuffer(RenderType.lightning());
        Matrix4f mat = poseStack.last().pose();
        boolean p2 = entity.getPhase() == 2;
        float[] cosArr = p2 ? COS_6 : COS_4;
        float[] sinArr = p2 ? SIN_6 : SIN_4;
        for (int i = 0; i < cosArr.length; i++) {
            float cos = cosArr[i];
            float sin = sinArr[i];
            vc.vertex(mat, -0.08F * cos - 0.72F * sin, -0.08F * sin + 0.72F * cos, 0.0F).color(255, 70, 30, 210).endVertex();
            vc.vertex(mat, -1.15F * sin, 1.15F * cos, -0.02F).color(255, 190, 60, 230).endVertex();
            vc.vertex(mat, 0.08F * cos - 0.72F * sin, 0.08F * sin + 0.72F * cos, 0.0F).color(255, 70, 30, 210).endVertex();
            vc.vertex(mat, -0.56F * sin, 0.56F * cos, 0.0F).color(160, 20, 15, 180).endVertex();
        }
        poseStack.popPose();
    }
}
