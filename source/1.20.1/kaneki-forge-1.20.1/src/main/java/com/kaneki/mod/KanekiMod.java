package com.kaneki.mod;

import com.kaneki.mod.block.ModBlockEntities;
import com.kaneki.mod.block.ModBlocks;
import com.kaneki.mod.client.epicfight.EpicFightBridge;
import com.kaneki.mod.entity.KanekiBossEntity;
import com.kaneki.mod.entity.ModEntities;
import com.kaneki.mod.entity.TrainingDummyEntity;
import com.kaneki.mod.item.ModItems;
import com.kaneki.mod.network.ModMessages;
import com.kaneki.mod.worldgen.ModStructures;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(KanekiMod.MODID)
public class KanekiMod {
    public static final String MODID = "kaneki";

    public KanekiMod() {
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

        if (ModList.get().isLoaded("epicfight")) {
            DistExecutor.safeRunWhenOn(Dist.CLIENT, () -> EpicFightBridge::registerIfLoaded);
        }
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        event.enqueueWork(ModMessages::register);
    }

    private void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.COMBAT) {
            event.accept(ModItems.KANEKI_HELMET.get());
            event.accept(ModItems.KANEKI_CHESTPLATE.get());
            event.accept(ModItems.KANEKI_LEGGINGS.get());
            event.accept(ModItems.KANEKI_BOOTS.get());
            event.accept(ModItems.TRAINING_DUMMY.get());
        } else if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            event.accept(ModItems.RC_CELL_CORE.get());
            event.accept(ModItems.AOGIRI_KEY.get());
        } else if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(ModItems.AOGIRI_BOSS_CHEST.get());
        } else if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(ModItems.AOGIRI_TELEPORTER.get());
        } else if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            event.accept(ModItems.KANEKI_BOSS_SPAWN_EGG.get());
        }
    }

    private void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(ModEntities.TRAINING_DUMMY.get(), TrainingDummyEntity.createAttributes());
        event.put(ModEntities.KANEKI_BOSS.get(), KanekiBossEntity.createAttributes().build());
    }
}
