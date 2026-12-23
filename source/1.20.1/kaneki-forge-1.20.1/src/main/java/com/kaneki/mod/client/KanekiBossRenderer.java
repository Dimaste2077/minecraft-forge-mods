package com.kaneki.mod.client;

import com.kaneki.mod.KanekiMod;
import com.kaneki.mod.ability.KaguneAnimState;
import com.kaneki.mod.entity.KanekiBossEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

public class KanekiBossRenderer extends HumanoidMobRenderer<KanekiBossEntity, PlayerModel<KanekiBossEntity>> {
    private static final ResourceLocation BOSS_TEXTURE =
            new ResourceLocation(KanekiMod.MODID, "textures/entity/kaneki_boss.png");

    public KanekiBossRenderer(EntityRendererProvider.Context context) {
        super(context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false), 0.55F);
        this.addLayer(new ItemInHandLayer<>(this, context.getItemInHandRenderer()));
        this.addLayer(new BossKaguneLayer(this));
    }

    @Override
    public ResourceLocation getTextureLocation(KanekiBossEntity entity) {
        return BOSS_TEXTURE;
    }

    private static final class BossKaguneLayer extends RenderLayer<KanekiBossEntity, PlayerModel<KanekiBossEntity>> {
        public BossKaguneLayer(RenderLayerParent<KanekiBossEntity, PlayerModel<KanekiBossEntity>> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight,
                           KanekiBossEntity entity, float limbSwing, float limbSwingAmount,
                           float partialTicks, float ageInTicks, float netHeadYaw, float headPitch) {
            if (entity.isInvisible()) {
                return;
            }
            boolean enraged = entity.getPhase() >= 2;
            KaguneAnimState state = entity.isAttackingTentacles()
                    ? KaguneAnimState.WHIP_SWEEP
                    : (enraged ? KaguneAnimState.ENRAGED_IDLE : KaguneAnimState.IDLE);
            float animProgress = entity.isAttackingTentacles()
                    ? ((entity.tickCount % 16) + partialTicks) / 16.0F
                    : 0.0F;

            poseStack.pushPose();
            this.getParentModel().body.translateAndRotate(poseStack);
            KaguneTentacleRenderer.renderFromBodyOrigin(
                    poseStack, buffer, packedLight, entity, partialTicks,
                    true, enraged, state, animProgress, false, Vec3.ZERO, 1.0F,
                    entity.isAttackingTentacles() ? (entity.tickCount / 16) : 0
            );
            poseStack.popPose();
        }
    }
}
