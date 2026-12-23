package com.juggernaut.mod.client;

import com.juggernaut.mod.entity.HealingWardEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class HealingWardRenderer extends GeoEntityRenderer<HealingWardEntity> {
    public HealingWardRenderer(EntityRendererProvider.Context context) {
        super(context, new HealingWardModel());
    }

    @Override
    public RenderType getRenderType(HealingWardEntity animatable, ResourceLocation texture,
                                    @Nullable MultiBufferSource bufferSource, float partialTick) {
        return RenderType.entityTranslucent(texture);
    }
}
