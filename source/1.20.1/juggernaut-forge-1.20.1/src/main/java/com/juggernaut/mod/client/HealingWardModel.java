package com.juggernaut.mod.client;

import com.juggernaut.mod.JuggernautMod;
import com.juggernaut.mod.entity.HealingWardEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class HealingWardModel extends GeoModel<HealingWardEntity> {
    private static final ResourceLocation MODEL =
            new ResourceLocation(JuggernautMod.MODID, "geo/entity/healing_ward.geo.json");
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(JuggernautMod.MODID, "textures/entity/healing_ward.png");
    private static final ResourceLocation ANIMATIONS =
            new ResourceLocation(JuggernautMod.MODID, "animations/entity/healing_ward.animation.json");

    @Override
    public ResourceLocation getModelResource(HealingWardEntity animatable) {
        return MODEL;
    }

    @Override
    public ResourceLocation getTextureResource(HealingWardEntity animatable) {
        return TEXTURE;
    }

    @Override
    public ResourceLocation getAnimationResource(HealingWardEntity animatable) {
        return ANIMATIONS;
    }
}
