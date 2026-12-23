package com.remielle.mod;

import com.remielle.mod.block.ModBlockEntities;
import com.remielle.mod.block.ModBlocks;
import com.remielle.mod.entity.ModEntities;
import com.remielle.mod.entity.RemielleBossEntity;
import com.remielle.mod.entity.TrainingDummyEntity;
import com.remielle.mod.epicfight.RemielleEpicFightBridge;
import com.remielle.mod.epicfight.RemielleEpicFightClientBridge;
import com.remielle.mod.item.ModItems;
import com.remielle.mod.network.ModMessages;
import com.remielle.mod.worldgen.ModStructures;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(RemielleMod.MODID)
public class RemielleMod {
    public static final String MODID = "remielle";

    public RemielleMod() {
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
        RemielleEpicFightBridge.register(modEventBus);
        RemielleEpicFightClientBridge.registerIfLoaded(modEventBus);
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        event.enqueueWork(ModMessages::register);
    }

    private void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.COMBAT) {
            event.accept(ModItems.MOONLIGHT_WHISPER.get());
            event.accept(ModItems.VOID_RADIANCE.get());
            event.accept(ModItems.REMIELLE_HELMET.get());
            event.accept(ModItems.REMIELLE_CHESTPLATE.get());
            event.accept(ModItems.REMIELLE_LEGGINGS.get());
            event.accept(ModItems.REMIELLE_BOOTS.get());
            event.accept(ModItems.TRAINING_DUMMY.get());
        } else if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            event.accept(ModItems.LUMEN_CORE.get());
            event.accept(ModItems.MOONLIGHT_KEY.get());
        } else if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(ModItems.REMIELLE_BOSS_CHEST.get());
        } else if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(ModItems.DUNGEON_TELEPORTER.get());
        } else if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            event.accept(ModItems.REMIELLE_BOSS_SPAWN_EGG.get());
        }
    }

    private void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(ModEntities.TRAINING_DUMMY.get(), TrainingDummyEntity.createAttributes());
        event.put(ModEntities.REMIELLE_BOSS.get(), RemielleBossEntity.createAttributes().build());
    }
}
