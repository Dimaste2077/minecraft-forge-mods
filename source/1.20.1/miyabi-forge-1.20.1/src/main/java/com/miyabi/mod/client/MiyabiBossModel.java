package com.miyabi.mod.client;

import com.miyabi.mod.MiyabiMod;
import com.miyabi.mod.entity.MiyabiBossEntity;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.model.data.EntityModelData;

public class MiyabiBossModel extends GeoModel<MiyabiBossEntity> {
    private static final ResourceLocation MODEL =
            new ResourceLocation(MiyabiMod.MODID, "geo/entity/miyabi_boss.geo.json");
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(MiyabiMod.MODID, "textures/entity/miyabi_boss.png");
    private static final ResourceLocation ANIMATIONS =
            new ResourceLocation(MiyabiMod.MODID, "animations/entity/miyabi_boss.animation.json");

    @Override
    public ResourceLocation getModelResource(MiyabiBossEntity animatable) {
        return MODEL;
    }

    @Override
    public ResourceLocation getTextureResource(MiyabiBossEntity animatable) {
        return TEXTURE;
    }

    @Override
    public ResourceLocation getAnimationResource(MiyabiBossEntity animatable) {
        return ANIMATIONS;
    }

    @Override
    public void setCustomAnimations(MiyabiBossEntity animatable, long instanceId,
                                    AnimationState<MiyabiBossEntity> animationState) {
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
