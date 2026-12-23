package com.juggernaut.mod.client;

import com.juggernaut.mod.JuggernautMod;
import com.juggernaut.mod.entity.JuggernautBossEntity;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.model.data.EntityModelData;

public class JuggernautBossModel extends GeoModel<JuggernautBossEntity> {
    private static final ResourceLocation MODEL =
            new ResourceLocation(JuggernautMod.MODID, "geo/entity/juggernaut_boss.geo.json");
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(JuggernautMod.MODID, "textures/entity/juggernaut_boss.png");
    private static final ResourceLocation ANIMATIONS =
            new ResourceLocation(JuggernautMod.MODID, "animations/entity/juggernaut_boss.animation.json");

    @Override
    public ResourceLocation getModelResource(JuggernautBossEntity animatable) {
        return MODEL;
    }

    @Override
    public ResourceLocation getTextureResource(JuggernautBossEntity animatable) {
        return TEXTURE;
    }

    @Override
    public ResourceLocation getAnimationResource(JuggernautBossEntity animatable) {
        return ANIMATIONS;
    }

    @Override
    public void setCustomAnimations(JuggernautBossEntity animatable, long instanceId,
                                    AnimationState<JuggernautBossEntity> animationState) {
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
