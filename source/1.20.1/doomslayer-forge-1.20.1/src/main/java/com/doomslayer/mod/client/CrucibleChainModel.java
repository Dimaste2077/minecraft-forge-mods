package com.doomslayer.mod.client;

import com.doomslayer.mod.DoomSlayerMod;
import com.doomslayer.mod.entity.CrucibleChainEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class CrucibleChainModel extends GeoModel<CrucibleChainEntity> {
    private static final ResourceLocation MODEL =
            new ResourceLocation(DoomSlayerMod.MODID, "geo/entity/crucible_chain.geo.json");
    private static final ResourceLocation TEXTURE =
            new ResourceLocation("minecraft", "textures/block/iron_block.png");
    private static final ResourceLocation ANIMATIONS =
            new ResourceLocation(DoomSlayerMod.MODID, "animations/entity/crucible_chain.animation.json");

    @Override
    public ResourceLocation getModelResource(CrucibleChainEntity animatable) {
        return MODEL;
    }

    @Override
    public ResourceLocation getTextureResource(CrucibleChainEntity animatable) {
        return TEXTURE;
    }

    @Override
    public ResourceLocation getAnimationResource(CrucibleChainEntity animatable) {
        return ANIMATIONS;
    }
}
