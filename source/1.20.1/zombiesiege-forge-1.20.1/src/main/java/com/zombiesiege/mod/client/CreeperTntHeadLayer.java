package com.zombiesiege.mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.CreeperModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

public class CreeperTntHeadLayer extends RenderLayer<Creeper, CreeperModel<Creeper>> {
    public CreeperTntHeadLayer(RenderLayerParent<Creeper, CreeperModel<Creeper>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, Creeper creeper,
                       float limbSwing, float limbSwingAmount, float partialTicks,
                       float ageInTicks, float netHeadYaw, float headPitch) {
        ItemStack headItem = creeper.getItemBySlot(EquipmentSlot.HEAD);
        if (!headItem.is(Items.TNT)) {
            return;
        }

        poseStack.pushPose();
        ModelPart head = this.getParentModel().root().getChild("head");
        head.translateAndRotate(poseStack);

        // Sit flush on top of the creeper's 8x8x8 head (top of head is at y = -0.5 in ModelPart space)
        poseStack.translate(0.0D, -0.5D, 0.0D);
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
        poseStack.scale(0.55F, -0.55F, -0.55F);
        poseStack.translate(-0.5D, 0.0D, -0.5D);

        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(
                Blocks.TNT.defaultBlockState(),
                poseStack,
                buffer,
                packedLight,
                OverlayTexture.NO_OVERLAY
        );
        poseStack.popPose();
    }
}
