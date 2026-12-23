package com.doomslayer.mod.client;

import com.doomslayer.mod.DoomSlayerMod;
import com.doomslayer.mod.entity.DoomBossEntity;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.model.data.EntityModelData;

public class DoomBossModel extends GeoModel<DoomBossEntity> {
    private static final ResourceLocation MODEL =
            new ResourceLocation(DoomSlayerMod.MODID, "geo/entity/doom_boss.geo.json");
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(DoomSlayerMod.MODID, "textures/entity/doom_boss.png");
    private static final ResourceLocation ANIMATIONS =
            new ResourceLocation(DoomSlayerMod.MODID, "animations/entity/doom_boss.animation.json");

    @Override
    public ResourceLocation getModelResource(DoomBossEntity animatable) {
        return MODEL;
    }

    @Override
    public ResourceLocation getTextureResource(DoomBossEntity animatable) {
        return TEXTURE;
    }

    @Override
    public ResourceLocation getAnimationResource(DoomBossEntity animatable) {
        return ANIMATIONS;
    }

    @Override
    public void setCustomAnimations(DoomBossEntity animatable, long instanceId,
                                    AnimationState<DoomBossEntity> animationState) {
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
