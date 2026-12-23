package com.raiden.mod;

import com.raiden.mod.block.ModBlockEntities;
import com.raiden.mod.block.ModBlocks;
import com.raiden.mod.entity.ModEntities;
import com.raiden.mod.entity.RaidenBossEntity;
import com.raiden.mod.entity.TrainingDummyEntity;
import com.raiden.mod.epicfight.RaidenEpicFightBridge;
import com.raiden.mod.item.ModItems;
import com.raiden.mod.network.ModMessages;
import com.raiden.mod.worldgen.ModStructures;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(RaidenMod.MODID)
public class RaidenMod {
    public static final String MODID = "raidenshogun";

    public RaidenMod() {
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
        RaidenEpicFightBridge.register(modEventBus);
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        event.enqueueWork(ModMessages::register);
    }

    private void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.COMBAT) {
            event.accept(ModItems.MUSOU_ISSHIN.get());
            event.accept(ModItems.RAIDEN_HELMET.get());
            event.accept(ModItems.RAIDEN_CHESTPLATE.get());
            event.accept(ModItems.RAIDEN_LEGGINGS.get());
            event.accept(ModItems.RAIDEN_BOOTS.get());
            event.accept(ModItems.TRAINING_DUMMY.get());
        } else if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            event.accept(ModItems.ELECTRO_CORE.get());
            event.accept(ModItems.ETERNITY_KEY.get());
        } else if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(ModItems.ETERNITY_BOSS_CHEST.get());
        } else if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(ModItems.DUNGEON_TELEPORTER.get());
        } else if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            event.accept(ModItems.RAIDEN_BOSS_SPAWN_EGG.get());
        }
    }

    private void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(ModEntities.TRAINING_DUMMY.get(), TrainingDummyEntity.createAttributes());
        event.put(ModEntities.RAIDEN_BOSS.get(), RaidenBossEntity.createAttributes().build());
    }
}
