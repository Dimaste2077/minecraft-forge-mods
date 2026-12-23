package com.ronova.mod.client;

import com.ronova.mod.RonovaMod;
import com.ronova.mod.entity.CrimsonRiftEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class CrimsonRiftModel extends GeoModel<CrimsonRiftEntity> {
    private static final ResourceLocation MODEL =
            new ResourceLocation(RonovaMod.MODID, "geo/entity/crimson_rift.geo.json");
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(RonovaMod.MODID, "textures/entity/crimson_rift_eye.png");
    private static final ResourceLocation ANIMATIONS =
            new ResourceLocation(RonovaMod.MODID, "animations/entity/crimson_rift.animation.json");

    @Override
    public ResourceLocation getModelResource(CrimsonRiftEntity animatable) {
        return MODEL;
    }

    @Override
    public ResourceLocation getTextureResource(CrimsonRiftEntity animatable) {
        return TEXTURE;
    }

    @Override
    public ResourceLocation getAnimationResource(CrimsonRiftEntity animatable) {
        return ANIMATIONS;
    }
}
