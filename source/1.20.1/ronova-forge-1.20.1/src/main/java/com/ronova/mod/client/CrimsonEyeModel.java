package com.ronova.mod.client;

import com.ronova.mod.RonovaMod;
import com.ronova.mod.entity.CrimsonEyeProjectileEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class CrimsonEyeModel extends GeoModel<CrimsonEyeProjectileEntity> {
    private static final ResourceLocation MODEL =
            new ResourceLocation(RonovaMod.MODID, "geo/entity/crimson_eye.geo.json");
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(RonovaMod.MODID, "textures/entity/crimson_eye.png");
    private static final ResourceLocation ANIMATIONS =
            new ResourceLocation(RonovaMod.MODID, "animations/entity/crimson_eye.animation.json");

    @Override
    public ResourceLocation getModelResource(CrimsonEyeProjectileEntity animatable) {
        return MODEL;
    }

    @Override
    public ResourceLocation getTextureResource(CrimsonEyeProjectileEntity animatable) {
        return TEXTURE;
    }

    @Override
    public ResourceLocation getAnimationResource(CrimsonEyeProjectileEntity animatable) {
        return ANIMATIONS;
    }
}
