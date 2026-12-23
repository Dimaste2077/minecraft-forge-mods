package com.kaneki.mod.client;

import com.kaneki.mod.ability.KaguneAnimState;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoObjectRenderer;

/**
 * Renders Kaneki's sculpted 3D Rinkaku Kagune (Red Scales texture + smooth multi-bone LBS skinning)
 * driven by GeckoLib bone animations in both 3rd person (PlayerModel.body / Epic Fight chest)
 * and semi-transparent peripheral 1st person view so strikes and skills are always vivid and clear.
 */
public final class KaguneTentacleRenderer {
    private static final double LOD_DIST_SQR = 2304.0D; // 48 blocks
    private static final Int2ObjectOpenHashMap<KaguneGeoModel.KaguneAnimatable> INSTANCES =
            new Int2ObjectOpenHashMap<>();
    private static KaguneGeoRenderer RENDERER;

    private KaguneTentacleRenderer() {}

    public static void renderFromBodyOrigin(PoseStack poseStack, MultiBufferSource buffer, int packedLight,
                                            LivingEntity entity, float partialTicks,
                                            boolean kaguneActive, boolean enragedActive,
                                            KaguneAnimState state, float animProgress,
                                            boolean hasTarget, Vec3 targetPos,
                                            float deployFactor, int actionSeq) {
        boolean isRetracting = (state == KaguneAnimState.RETRACT && animProgress < 1.0F);
        if (!kaguneActive && !enragedActive && !isRetracting && deployFactor <= 0.02F) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (entity == mc.player && mc.options.getCameraType().isFirstPerson()) {
            return;
        }
        if (mc.player != null && mc.player != entity && mc.player.distanceToSqr(entity) > LOD_DIST_SQR) {
            return;
        }

        if (RENDERER == null) {
            RENDERER = new KaguneGeoRenderer();
        }
        KaguneGeoModel.KaguneAnimatable animatable = populateAnimatable(
                entity, partialTicks, kaguneActive, enragedActive, state, animProgress,
                hasTarget, targetPos, actionSeq, false);

        float sizeFactor = resolveSizeFactor(state, animProgress, deployFactor, isRetracting);
        float globalScale = (enragedActive ? 1.14F : 1.0F) * sizeFactor;

        poseStack.pushPose();
        // Move from PlayerModel.body origin (shoulders) down to lower lumbar spine & flip +Y up cleanly (det=+1)
        poseStack.translate(0.0D, 0.54D, 0.13D);
        poseStack.mulPose(Axis.ZP.rotationDegrees(180.0F));
        poseStack.scale(globalScale, globalScale, globalScale);

        RENDERER.nextAlpha = 255;
        RenderType rt = RenderType.entityCutoutNoCull(KaguneGeoModel.TEXTURE);
        int light = enragedActive ? LightTexture.FULL_BRIGHT : packedLight;
        RENDERER.render(poseStack, animatable, buffer, rt, buffer.getBuffer(rt), light);
        poseStack.popPose();
    }

    public static void renderFirstPerson(PoseStack poseStack, MultiBufferSource buffer, int packedLight,
                                         AbstractClientPlayer player, float partialTicks) {
        if (player.isInvisible()) {
            return;
        }
        KaguneVanillaLayer.RenderParams params = KaguneVanillaLayer.resolveParams(player, partialTicks);
        boolean isRetracting = (params.state() == KaguneAnimState.RETRACT && params.animProgress() < 1.0F);
        if (!params.kaguneActive() && !params.enragedActive() && !isRetracting && params.deployFactor() <= 0.02F) {
            return;
        }
        if (RENDERER == null) {
            RENDERER = new KaguneGeoRenderer();
        }

        KaguneGeoModel.KaguneAnimatable animatable = populateAnimatable(
                player, partialTicks, params.kaguneActive(), params.enragedActive(),
                params.state(), params.animProgress(), params.hasTarget(), params.targetPos(),
                params.actionSeq(), true);

        float sizeFactor = resolveSizeFactor(params.state(), params.animProgress(), params.deployFactor(), isRetracting);
        float globalScale = (params.enragedActive() ? 1.08F : 0.96F) * sizeFactor;
        boolean striking = params.state().isActionPriority();

        poseStack.pushPose();
        // In camera space: +Y is UP, -Z is FORWARD. Anchor slightly below & behind eye plane.
        poseStack.translate(0.0D, -0.58D, 0.44D);
        poseStack.scale(globalScale, globalScale, globalScale);

        RENDERER.nextAlpha = striking ? 225 : 125;
        RenderType rt = RenderType.entityTranslucent(KaguneGeoModel.TEXTURE);
        int light = params.enragedActive() ? LightTexture.FULL_BRIGHT : packedLight;
        RENDERER.render(poseStack, animatable, buffer, rt, buffer.getBuffer(rt), light);
        poseStack.popPose();
    }

    private static KaguneGeoModel.KaguneAnimatable populateAnimatable(
            LivingEntity entity, float partialTicks,
            boolean kaguneActive, boolean enragedActive,
            KaguneAnimState state, float animProgress,
            boolean hasTarget, Vec3 targetPos, int actionSeq, boolean firstPerson) {
        KaguneGeoModel.KaguneAnimatable animatable =
                INSTANCES.computeIfAbsent(entity.getId(), KaguneGeoModel.KaguneAnimatable::new);
        long nowNs = System.nanoTime();
        ClientKaguneVisualState.VisualEntry entry = ClientKaguneVisualState.get(entity.getId());
        animatable.tick = entry != null
                ? ((nowNs - entry.idleOriginNs) / 1_000_000_000.0D) * 20.0D
                : (entity.tickCount + partialTicks);
        animatable.kaguneActive = kaguneActive;
        animatable.enragedActive = enragedActive;
        animatable.state = state != null ? state : KaguneAnimState.IDLE;
        animatable.actionSeq = actionSeq;
        animatable.animProgress = animProgress;
        animatable.isFirstPerson = firstPerson;
        if (entry != null && entry.prevStrikeState != null && entry.prevStrikeEndNs > nowNs && entry.prevStrikeEndNs > entry.prevStrikeStartNs) {
            animatable.prevStrikeState = entry.prevStrikeState;
            animatable.prevStrikeFrac = Mth.clamp((float) ((double) (entry.prevStrikeEndNs - nowNs) / (entry.prevStrikeEndNs - entry.prevStrikeStartNs)), 0.0F, 1.0F);
        } else {
            animatable.prevStrikeState = null;
            animatable.prevStrikeFrac = 0.0F;
        }

        double dx = entity.getX() - entity.xo;
        double dz = entity.getZ() - entity.zo;
        animatable.horizSpeed = (float) Math.sqrt(dx * dx + dz * dz);
        animatable.sprinting = entity.isSprinting();

        if (hasTarget && (animatable.state == KaguneAnimState.LEAP_AIM
                || animatable.state == KaguneAnimState.LEAP_GRAPPLE
                || animatable.state == KaguneAnimState.LEAP_GRAB_ATTACK)) {
            Vec3 origin = entity.getPosition(partialTicks).add(0.0D, entity.getBbHeight() * 0.62D, 0.0D);
            Vec3 delta = targetPos.subtract(origin);
            float bodyYawDeg = Mth.lerp(partialTicks, entity.yBodyRotO, entity.yBodyRot);
            double rad = Math.toRadians(bodyYawDeg);
            double sin = Math.sin(rad);
            double cos = Math.cos(rad);
            double forward = -delta.x * sin + delta.z * cos;
            double right = -delta.x * cos - delta.z * sin;
            double horizLen = Math.sqrt(right * right + forward * forward);
            animatable.hasTarget = true;
            animatable.targetYawDeg = (float) Math.toDegrees(Math.atan2(right, Math.max(0.05D, Math.abs(forward))));
            animatable.targetPitchDeg = (float) Math.toDegrees(Math.atan2(delta.y, Math.max(0.05D, horizLen)));
        } else {
            animatable.hasTarget = false;
        }
        return animatable;
    }

    private static float resolveSizeFactor(KaguneAnimState state, float animProgress, float deployFactor, boolean isRetracting) {
        if (isRetracting) {
            return Math.max(0.05F, 1.0F - animProgress);
        }
        if (state == KaguneAnimState.DEPLOY && animProgress < 1.0F) {
            return Mth.clamp(animProgress * 1.15F, 0.12F, 1.0F);
        }
        return Mth.clamp(deployFactor, 0.05F, 1.0F);
    }

    public static void clearCache() {
        INSTANCES.clear();
    }

    private static final class KaguneGeoRenderer extends GeoObjectRenderer<KaguneGeoModel.KaguneAnimatable> {
        private final Matrix4f scratchLocal = new Matrix4f();
        int nextAlpha = 255;

        KaguneGeoRenderer() {
            super(new KaguneGeoModel());
        }

        @Override
        public long getInstanceId(KaguneGeoModel.KaguneAnimatable animatable) {
            return animatable.entityId;
        }

        @Override
        public void preRender(PoseStack poseStack, KaguneGeoModel.KaguneAnimatable animatable,
                              BakedGeoModel model, MultiBufferSource bufferSource, VertexConsumer buffer,
                              boolean isReRender, float partialTick, int packedLight, int packedOverlay,
                              float red, float green, float blue, float alpha) {
            this.objectRenderTranslations = new Matrix4f(poseStack.last().pose());
        }

        @Override
        public void actuallyRender(PoseStack poseStack, KaguneGeoModel.KaguneAnimatable animatable,
                                   BakedGeoModel model, RenderType renderType, MultiBufferSource bufferSource,
                                   VertexConsumer buffer, boolean isReRender, float partialTick,
                                   int packedLight, int packedOverlay,
                                   float red, float green, float blue, float alpha) {
            super.actuallyRender(poseStack, animatable, model, renderType, bufferSource, buffer,
                    isReRender, partialTick, packedLight, packedOverlay, red, green, blue, alpha);

            if (isReRender) {
                return;
            }
            KaguneMeshLoader mesh = KaguneMeshLoader.getOrLoad();
            if (mesh == null) {
                return;
            }

            Matrix4f[] boneMats = mesh.getBoneMatrixScratch();
            Matrix4f identity = new Matrix4f();
            for (GeoBone top : model.topLevelBones()) {
                collectBoneMatrices(top, identity, mesh, boneMats);
            }

            RenderType rt = this.nextAlpha < 255
                    ? RenderType.entityTranslucent(KaguneGeoModel.TEXTURE)
                    : RenderType.entityCutoutNoCull(KaguneGeoModel.TEXTURE);
            VertexConsumer vc = bufferSource.getBuffer(rt);
            int r = animatable.enragedActive ? 255 : 245;
            int g = animatable.enragedActive ? 210 : 240;
            int b = animatable.enragedActive ? 215 : 240;
            mesh.renderSkinned(poseStack, vc, packedLight, r, g, b, this.nextAlpha);
        }

        @Override
        public void renderRecursively(PoseStack poseStack, KaguneGeoModel.KaguneAnimatable animatable,
                                      GeoBone bone, RenderType renderType, MultiBufferSource bufferSource,
                                      VertexConsumer buffer, boolean isReRender, float partialTick,
                                      int packedLight, int packedOverlay,
                                      float red, float green, float blue, float alpha) {
        }

        private void collectBoneMatrices(GeoBone bone, Matrix4f parentMat, KaguneMeshLoader mesh, Matrix4f[] out) {
            this.scratchLocal.identity()
                    .translate(-bone.getPosX() / 16.0F, bone.getPosY() / 16.0F, bone.getPosZ() / 16.0F)
                    .translate(bone.getPivotX() / 16.0F, bone.getPivotY() / 16.0F, bone.getPivotZ() / 16.0F)
                    .rotateZ(bone.getRotZ())
                    .rotateY(bone.getRotY())
                    .rotateX(bone.getRotX())
                    .scale(bone.getScaleX(), bone.getScaleY(), bone.getScaleZ())
                    .translate(-bone.getPivotX() / 16.0F, -bone.getPivotY() / 16.0F, -bone.getPivotZ() / 16.0F);

            Matrix4f current = new Matrix4f(parentMat).mul(this.scratchLocal);
            Integer idx = mesh.boneIndexMap.get(bone.getName());
            if (idx != null) {
                out[idx].set(current);
            }
            for (GeoBone child : bone.getChildBones()) {
                collectBoneMatrices(child, current, mesh, out);
            }
        }
    }
}
