package com.ronova.mod;

import com.ronova.mod.block.ModBlockEntities;
import com.ronova.mod.block.ModBlocks;
import com.ronova.mod.entity.ModEntities;
import com.ronova.mod.entity.RonovaBossEntity;
import com.ronova.mod.entity.TrainingDummyEntity;
import com.ronova.mod.epicfight.RonovaEpicFightBridge;
import com.ronova.mod.epicfight.RonovaEpicFightClientBridge;
import com.ronova.mod.item.ModItems;
import com.ronova.mod.network.ModMessages;
import com.ronova.mod.worldgen.ModStructures;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(RonovaMod.MODID)
public class RonovaMod {
    public static final String MODID = "ronova";

    public RonovaMod() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModBlocks.BLOCKS.register(modEventBus);
        ModBlockEntities.BLOCK_ENTITIES.register(modEventBus);
        ModItems.ITEMS.register(modEventBus);
        ModEntities.ENTITY_TYPES.register(modEventBus);
        ModStructures.STRUCTURE_TYPES.register(modEventBus);
        ModStructures.STRUCTURE_PIECES.register(modEventBus);
        modEventBus.addListener(this::commonSetup);
        modEventBus.addListener(this::addCreative);
        modEventBus.addListener(this::registerAttributes);
        RonovaEpicFightBridge.register(modEventBus);
        RonovaEpicFightClientBridge.registerIfLoaded(modEventBus);
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        event.enqueueWork(ModMessages::register);
    }

    private void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.COMBAT) {
            event.accept(ModItems.RONOVA_HELMET.get());
            event.accept(ModItems.RONOVA_CHESTPLATE.get());
            event.accept(ModItems.RONOVA_LEGGINGS.get());
            event.accept(ModItems.RONOVA_BOOTS.get());
            event.accept(ModItems.TRAINING_DUMMY.get());
        } else if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            event.accept(ModItems.TUONETAR_ASH.get());
            event.accept(ModItems.DEATH_REALM_KEY.get());
        } else if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(ModItems.DEATH_BOSS_CHEST.get());
        } else if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(ModItems.SANCTUM_TELEPORTER.get());
        } else if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            event.accept(ModItems.RONOVA_BOSS_SPAWN_EGG.get());
        }
    }

    private void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(ModEntities.TRAINING_DUMMY.get(), TrainingDummyEntity.createAttributes());
        event.put(ModEntities.RONOVA_BOSS.get(), RonovaBossEntity.createAttributes().build());
    }
}
