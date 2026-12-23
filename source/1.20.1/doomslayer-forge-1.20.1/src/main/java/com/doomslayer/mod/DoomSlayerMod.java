package com.doomslayer.mod;

import com.doomslayer.mod.block.ModBlockEntities;
import com.doomslayer.mod.block.ModBlocks;
import com.doomslayer.mod.entity.DoomBossEntity;
import com.doomslayer.mod.entity.ModEntities;
import com.doomslayer.mod.epicfight.DoomEpicFightBridge;
import com.doomslayer.mod.item.ModItems;
import com.doomslayer.mod.network.ModMessages;
import com.doomslayer.mod.worldgen.ModStructures;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(DoomSlayerMod.MODID)
public class DoomSlayerMod {
    public static final String MODID = "doomslayer";

    public DoomSlayerMod() {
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
        DoomEpicFightBridge.register(modEventBus);
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        event.enqueueWork(ModMessages::register);
    }

    private void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.COMBAT) {
            event.accept(ModItems.CRUCIBLE.get());
            event.accept(ModItems.DOOM_HELMET.get());
            event.accept(ModItems.DOOM_CHESTPLATE.get());
            event.accept(ModItems.DOOM_LEGGINGS.get());
            event.accept(ModItems.DOOM_BOOTS.get());
        } else if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            event.accept(ModItems.ARGENT_CORE.get());
            event.accept(ModItems.HELL_KEY.get());
        } else if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(ModItems.HELL_BOSS_CHEST.get());
        } else if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(ModItems.HELL_TELEPORTER.get());
        } else if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            event.accept(ModItems.DOOM_BOSS_SPAWN_EGG.get());
        }
    }

    private void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(ModEntities.DOOM_BOSS.get(), DoomBossEntity.createAttributes().build());
    }
}
