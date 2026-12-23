package com.ronova.mod.client;

import com.ronova.mod.RonovaMod;
import com.ronova.mod.entity.RonovaBossEntity;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.model.data.EntityModelData;

public class RonovaBossModel extends GeoModel<RonovaBossEntity> {
    private static final ResourceLocation MODEL =
            new ResourceLocation(RonovaMod.MODID, "geo/entity/ronova_boss.geo.json");
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(RonovaMod.MODID, "textures/entity/ronova_boss.png");
    private static final ResourceLocation ANIMATIONS =
            new ResourceLocation(RonovaMod.MODID, "animations/entity/ronova_boss.animation.json");

    @Override
    public ResourceLocation getModelResource(RonovaBossEntity animatable) {
        return MODEL;
    }

    @Override
    public ResourceLocation getTextureResource(RonovaBossEntity animatable) {
        return TEXTURE;
    }

    @Override
    public ResourceLocation getAnimationResource(RonovaBossEntity animatable) {
        return ANIMATIONS;
    }

    @Override
    public void setCustomAnimations(RonovaBossEntity animatable, long instanceId,
                                    AnimationState<RonovaBossEntity> animationState) {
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
