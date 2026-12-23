package com.kaneki.mod.client;

import com.kaneki.mod.KanekiMod;
import com.kaneki.mod.item.KanekiArmorItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;

/**
 * Renders Kaneki's full uncropped 64x64 skin (including hat, jacket, sleeves, pants 2nd layers)
 * over the player in Vanilla rendering for any equipped Kaneki armor pieces.
 */
public class KanekiSkinVanillaLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    public static final ResourceLocation KANEKI_SKIN =
            new ResourceLocation(KanekiMod.MODID, "textures/entity/kaneki_skin.png");
    public static final ResourceLocation KANEKI_SKIN_LEGS =
            new ResourceLocation(KanekiMod.MODID, "textures/entity/kaneki_skin_legs.png");
    public static final ResourceLocation KANEKI_SKIN_BOOTS =
            new ResourceLocation(KanekiMod.MODID, "textures/entity/kaneki_skin_boots.png");

    private final PlayerModel<AbstractClientPlayer> skinModel;

    public KanekiSkinVanillaLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent,
                                  EntityModelSet modelSet) {
        super(parent);
        // Classic 4px wide arms matching 1723f4acfce17aa4.png UVs
        this.skinModel = new PlayerModel<>(modelSet.bakeLayer(ModelLayers.PLAYER), false);
    }

    public static ArmorMask getArmorMask(Player player) {
        boolean head = player.getItemBySlot(EquipmentSlot.HEAD).getItem() instanceof KanekiArmorItem;
        boolean chest = player.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof KanekiArmorItem;
        boolean legs = player.getItemBySlot(EquipmentSlot.LEGS).getItem() instanceof KanekiArmorItem;
        boolean feet = player.getItemBySlot(EquipmentSlot.FEET).getItem() instanceof KanekiArmorItem;
        return new ArmorMask(head, chest, legs, feet);
    }

    public record ArmorMask(boolean head, boolean chest, boolean legs, boolean feet) {
        public boolean any() {
            return head || chest || legs || feet;
        }
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight,
                       AbstractClientPlayer player, float limbSwing, float limbSwingAmount,
                       float partialTicks, float ageInTicks, float netHeadYaw, float headPitch) {
        if (player.isInvisible()) {
            return;
        }
        ArmorMask mask = getArmorMask(player);
        if (!mask.any()) {
            return;
        }

        PlayerModel<AbstractClientPlayer> parent = this.getParentModel();
        parent.copyPropertiesTo(this.skinModel);
        this.skinModel.young = player.isBaby();

        int overlay = LivingEntityRenderer.getOverlayCoords(player, 0.0F);
        boolean fullLegs = mask.legs() && mask.feet();

        if (mask.head() || mask.chest() || fullLegs) {
            this.skinModel.setAllVisible(false);
            if (mask.head()) {
                this.skinModel.head.visible = true;
                this.skinModel.hat.visible = true;
            }
            if (mask.chest()) {
                this.skinModel.body.visible = true;
                this.skinModel.jacket.visible = true;
                this.skinModel.leftArm.visible = true;
                this.skinModel.leftSleeve.visible = true;
                this.skinModel.rightArm.visible = true;
                this.skinModel.rightSleeve.visible = true;
            }
            if (fullLegs) {
                this.skinModel.leftLeg.visible = true;
                this.skinModel.leftPants.visible = true;
                this.skinModel.rightLeg.visible = true;
                this.skinModel.rightPants.visible = true;
            }
            VertexConsumer vc = buffer.getBuffer(RenderType.entityTranslucent(KANEKI_SKIN));
            this.skinModel.renderToBuffer(poseStack, vc, packedLight, overlay, 1.0F, 1.0F, 1.0F, 1.0F);
        }

        // Partial leg-only or boot-only pass with minimal inflation to avoid z-fighting with base leg
        if (mask.legs() ^ mask.feet()) {
            this.skinModel.setAllVisible(false);
            this.skinModel.leftLeg.visible = true;
            this.skinModel.leftPants.visible = true;
            this.skinModel.rightLeg.visible = true;
            this.skinModel.rightPants.visible = true;

            poseStack.pushPose();
            poseStack.scale(1.003F, 1.003F, 1.003F);
            ResourceLocation partialTex = mask.legs() ? KANEKI_SKIN_LEGS : KANEKI_SKIN_BOOTS;
            VertexConsumer vc = buffer.getBuffer(RenderType.entityTranslucent(partialTex));
            this.skinModel.renderToBuffer(poseStack, vc, packedLight, overlay, 1.0F, 1.0F, 1.0F, 1.0F);
            poseStack.popPose();
        }
    }
}
