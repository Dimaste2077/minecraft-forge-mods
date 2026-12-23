package com.arlecchino.mod;

import com.arlecchino.mod.block.ModBlockEntities;
import com.arlecchino.mod.block.ModBlocks;
import com.arlecchino.mod.entity.ArlecchinoBossEntity;
import com.arlecchino.mod.entity.ModEntities;
import com.arlecchino.mod.entity.TrainingDummyEntity;
import com.arlecchino.mod.epicfight.ArlecchinoEpicFightBridge;
import com.arlecchino.mod.item.ModItems;
import com.arlecchino.mod.network.ModMessages;
import com.arlecchino.mod.worldgen.ModStructures;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(ArlecchinoMod.MODID)
public class ArlecchinoMod {
    public static final String MODID = "arlecchino";

    public ArlecchinoMod() {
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
        ArlecchinoEpicFightBridge.register(modEventBus);
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        event.enqueueWork(ModMessages::register);
    }

    private void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.COMBAT) {
            event.accept(ModItems.CRIMSON_MOON_SCYTHE.get());
            event.accept(ModItems.ARLECCHINO_HELMET.get());
            event.accept(ModItems.ARLECCHINO_CHESTPLATE.get());
            event.accept(ModItems.ARLECCHINO_LEGGINGS.get());
            event.accept(ModItems.ARLECCHINO_BOOTS.get());
            event.accept(ModItems.TRAINING_DUMMY.get());
        } else if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            event.accept(ModItems.CRIMSON_MOON_ASH.get());
            event.accept(ModItems.CRIMSON_MOON_KEY.get());
        } else if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(ModItems.CRIMSON_BOSS_CHEST.get());
        } else if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(ModItems.DUNGEON_TELEPORTER.get());
        } else if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            event.accept(ModItems.ARLECCHINO_BOSS_SPAWN_EGG.get());
        }
    }

    private void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(ModEntities.TRAINING_DUMMY.get(), TrainingDummyEntity.createAttributes());
        event.put(ModEntities.ARLECCHINO_BOSS.get(), ArlecchinoBossEntity.createAttributes().build());
    }
}
