package com.zombiesiege.mod.event;

import com.zombiesiege.mod.ZombieSiegeMod;
import com.zombiesiege.mod.client.CreeperTntHeadLayer;
import com.zombiesiege.mod.entity.ModEntities;
import net.minecraft.client.model.CreeperModel;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ZombieSiegeMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientEvents {
    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.THROWN_DYNAMITE.get(), ThrownItemRenderer::new);
        event.registerEntityRenderer(ModEntities.THROWN_WEB.get(), ThrownItemRenderer::new);
    }

    @SubscribeEvent
    public static void onAddLayers(EntityRenderersEvent.AddLayers event) {
        LivingEntityRenderer<Creeper, CreeperModel<Creeper>> creeperRenderer = event.getRenderer(EntityType.CREEPER);
        if (creeperRenderer != null) {
            creeperRenderer.addLayer(new CreeperTntHeadLayer(creeperRenderer));
        }
    }
}
