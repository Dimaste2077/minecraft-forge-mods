package com.doomslayer.mod.client;

import com.doomslayer.mod.entity.CrucibleChainEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class CrucibleChainRenderer extends GeoEntityRenderer<CrucibleChainEntity> {
    private static final ResourceLocation CHAIN_TEXTURE =
            new ResourceLocation("minecraft", "textures/block/iron_block.png");

    public CrucibleChainRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new CrucibleChainModel());
    }

    @Override
    public void preRender(PoseStack poseStack, CrucibleChainEntity entity, BakedGeoModel model,
                          MultiBufferSource bufferSource, VertexConsumer buffer, boolean isReRender,
                          float partialTick, int packedLight, int packedOverlay,
                          float red, float green, float blue, float alpha) {
        super.preRender(poseStack, entity, model, bufferSource, buffer, isReRender,
                partialTick, LightTexture.FULL_BRIGHT, packedOverlay, red, green, blue, alpha);
        poseStack.mulPose(Axis.YP.rotationDegrees(entity.getYRot()));
        poseStack.mulPose(Axis.XP.rotationDegrees(-entity.getXRot()));
    }

    @Override
    public void render(CrucibleChainEntity entity, float entityYaw, float partialTicks,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        super.render(entity, entityYaw, partialTicks, poseStack, buffer, LightTexture.FULL_BRIGHT);

        Entity owner = entity.level().getEntity(entity.getOwnerEntityId());
        if (owner == null) return;

        double hookX = Mth.lerp(partialTicks, entity.xo, entity.getX());
        double hookY = Mth.lerp(partialTicks, entity.yo, entity.getY());
        double hookZ = Mth.lerp(partialTicks, entity.zo, entity.getZ());

        double ownerX = Mth.lerp(partialTicks, owner.xo, owner.getX());
        double ownerY = Mth.lerp(partialTicks, owner.yo, owner.getY()) + owner.getBbHeight() * 0.68;
        double ownerZ = Mth.lerp(partialTicks, owner.zo, owner.getZ());

        Vec3 relStart = new Vec3(ownerX - hookX, ownerY - hookY, ownerZ - hookZ);
        float len = (float) relStart.length();
        if (len < 0.05F) return;

        VertexConsumer vc = buffer.getBuffer(RenderType.entityCutoutNoCull(CHAIN_TEXTURE));
        poseStack.pushPose();
        Matrix4f mat = poseStack.last().pose();
        Matrix3f norm = poseStack.last().normal();

        Vec3 dir = relStart.normalize();
        Vec3 up = Math.abs(dir.y) > 0.9 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 side1 = dir.cross(up).normalize().scale(0.06);
        Vec3 side2 = dir.cross(side1).normalize().scale(0.06);

        drawRibbon(vc, mat, norm, Vec3.ZERO, relStart, side1, 255, 110, 60);
        drawRibbon(vc, mat, norm, Vec3.ZERO, relStart, side2, 230, 65, 35);

        poseStack.popPose();
    }

    private static void drawRibbon(VertexConsumer vc, Matrix4f mat, Matrix3f norm,
                                   Vec3 a, Vec3 b, Vec3 halfWidth, int r, int g, int bl) {
        int light = LightTexture.FULL_BRIGHT;
        addVert(vc, mat, norm, a.subtract(halfWidth), 0, 0, r, g, bl, light);
        addVert(vc, mat, norm, a.add(halfWidth), 1, 0, r, g, bl, light);
        addVert(vc, mat, norm, b.add(halfWidth), 1, 1, r, g, bl, light);
        addVert(vc, mat, norm, b.subtract(halfWidth), 0, 1, r, g, bl, light);
    }

    private static void addVert(VertexConsumer vc, Matrix4f mat, Matrix3f norm,
                                Vec3 p, float u, float v, int r, int g, int b, int light) {
        vc.vertex(mat, (float) p.x, (float) p.y, (float) p.z)
                .color(r, g, b, 255)
                .uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(light)
                .normal(norm, 0, 1, 0)
                .endVertex();
    }
}
