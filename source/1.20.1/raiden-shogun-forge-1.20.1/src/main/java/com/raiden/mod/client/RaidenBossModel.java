package com.raiden.mod.client;

import com.raiden.mod.RaidenMod;
import com.raiden.mod.entity.RaidenBossEntity;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.model.data.EntityModelData;

public class RaidenBossModel extends GeoModel<RaidenBossEntity> {
    private static final ResourceLocation MODEL =
            new ResourceLocation(RaidenMod.MODID, "geo/entity/raiden_boss.geo.json");
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(RaidenMod.MODID, "textures/entity/raiden_boss.png");
    private static final ResourceLocation ANIMATIONS =
            new ResourceLocation(RaidenMod.MODID, "animations/entity/raiden_boss.animation.json");

    @Override
    public ResourceLocation getModelResource(RaidenBossEntity animatable) {
        return MODEL;
    }

    @Override
    public ResourceLocation getTextureResource(RaidenBossEntity animatable) {
        return TEXTURE;
    }

    @Override
    public ResourceLocation getAnimationResource(RaidenBossEntity animatable) {
        return ANIMATIONS;
    }

    @Override
    public void setCustomAnimations(RaidenBossEntity animatable, long instanceId,
                                    AnimationState<RaidenBossEntity> animationState) {
        CoreGeoBone head = getAnimationProcessor().getBone("head");
        if (head != null) {
            EntityModelData data = animationState.getData(DataTickets.ENTITY_MODEL_DATA);
            if (data != null) {
                head.setRotX(data.headPitch() * Mth.DEG_TO_RAD);
                head.setRotY(data.netHeadYaw() * Mth.DEG_TO_RAD);
            }
        }
    }
}
