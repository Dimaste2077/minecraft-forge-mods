package com.arlecchino.mod.client;

import com.arlecchino.mod.ArlecchinoMod;
import com.arlecchino.mod.entity.ThrownScytheEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class ThrownScytheModel extends GeoModel<ThrownScytheEntity> {
    private static final ResourceLocation MODEL =
            new ResourceLocation(ArlecchinoMod.MODID, "geo/entity/thrown_scythe.geo.json");
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(ArlecchinoMod.MODID, "textures/entity/arlecchino_boss.png");
    private static final ResourceLocation ANIMATIONS =
            new ResourceLocation(ArlecchinoMod.MODID, "animations/entity/thrown_scythe.animation.json");

    @Override
    public ResourceLocation getModelResource(ThrownScytheEntity animatable) {
        return MODEL;
    }

    @Override
    public ResourceLocation getTextureResource(ThrownScytheEntity animatable) {
        return TEXTURE;
    }

    @Override
    public ResourceLocation getAnimationResource(ThrownScytheEntity animatable) {
        return ANIMATIONS;
    }
}
