package com.remielle.mod.client;

import com.remielle.mod.RemielleMod;
import com.remielle.mod.entity.RemielleBossEntity;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.model.data.EntityModelData;

public class RemielleBossModel extends GeoModel<RemielleBossEntity> {
    private static final ResourceLocation MODEL =
            new ResourceLocation(RemielleMod.MODID, "geo/entity/remielle_boss.geo.json");
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(RemielleMod.MODID, "textures/entity/remielle_boss.png");
    private static final ResourceLocation ANIMATIONS =
            new ResourceLocation(RemielleMod.MODID, "animations/entity/remielle_boss.animation.json");

    @Override
    public ResourceLocation getModelResource(RemielleBossEntity animatable) {
        return MODEL;
    }

    @Override
    public ResourceLocation getTextureResource(RemielleBossEntity animatable) {
        return TEXTURE;
    }

    @Override
    public ResourceLocation getAnimationResource(RemielleBossEntity animatable) {
        return ANIMATIONS;
    }

    @Override
    public void setCustomAnimations(RemielleBossEntity animatable, long instanceId,
                                    AnimationState<RemielleBossEntity> animationState) {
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
