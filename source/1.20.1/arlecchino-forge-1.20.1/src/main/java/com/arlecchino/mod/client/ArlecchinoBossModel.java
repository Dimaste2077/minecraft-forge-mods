package com.arlecchino.mod.client;

import com.arlecchino.mod.ArlecchinoMod;
import com.arlecchino.mod.entity.ArlecchinoBossEntity;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.model.data.EntityModelData;

public class ArlecchinoBossModel extends GeoModel<ArlecchinoBossEntity> {
    private static final ResourceLocation MODEL =
            new ResourceLocation(ArlecchinoMod.MODID, "geo/entity/arlecchino_boss.geo.json");
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(ArlecchinoMod.MODID, "textures/entity/arlecchino_boss.png");
    private static final ResourceLocation ANIMATIONS =
            new ResourceLocation(ArlecchinoMod.MODID, "animations/entity/arlecchino_boss.animation.json");

    @Override
    public ResourceLocation getModelResource(ArlecchinoBossEntity animatable) {
        return MODEL;
    }

    @Override
    public ResourceLocation getTextureResource(ArlecchinoBossEntity animatable) {
        return TEXTURE;
    }

    @Override
    public ResourceLocation getAnimationResource(ArlecchinoBossEntity animatable) {
        return ANIMATIONS;
    }

    @Override
    public void setCustomAnimations(ArlecchinoBossEntity animatable, long instanceId,
                                    AnimationState<ArlecchinoBossEntity> animationState) {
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
