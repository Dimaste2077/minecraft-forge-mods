package com.miyabi.mod;

import com.miyabi.mod.block.ModBlockEntities;
import com.miyabi.mod.block.ModBlocks;
import com.miyabi.mod.entity.MiyabiBossEntity;
import com.miyabi.mod.entity.ModEntities;
import com.miyabi.mod.entity.TrainingDummyEntity;
import com.miyabi.mod.epicfight.MiyabiEpicFightBridge;
import com.miyabi.mod.item.ModItems;
import com.miyabi.mod.network.ModMessages;
import com.miyabi.mod.worldgen.ModStructures;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(MiyabiMod.MODID)
public class MiyabiMod {
    public static final String MODID = "miyabi";

    public MiyabiMod() {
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
        MiyabiEpicFightBridge.register(modEventBus);
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        event.enqueueWork(ModMessages::register);
    }

    private void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.COMBAT) {
            event.accept(ModItems.TAILLESS.get());
            event.accept(ModItems.MIYABI_HELMET.get());
            event.accept(ModItems.MIYABI_CHESTPLATE.get());
            event.accept(ModItems.MIYABI_LEGGINGS.get());
            event.accept(ModItems.MIYABI_BOOTS.get());
            event.accept(ModItems.TRAINING_DUMMY.get());
        } else if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            event.accept(ModItems.FROSTBURN_CRYSTAL.get());
            event.accept(ModItems.HOLLOW_KEY.get());
        } else if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(ModItems.HOSHIMI_BOSS_CHEST.get());
        } else if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(ModItems.DOJO_TELEPORTER.get());
        } else if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            event.accept(ModItems.MIYABI_BOSS_SPAWN_EGG.get());
        }
    }

    private void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(ModEntities.TRAINING_DUMMY.get(), TrainingDummyEntity.createAttributes());
        event.put(ModEntities.MIYABI_BOSS.get(), MiyabiBossEntity.createAttributes().build());
    }
}
