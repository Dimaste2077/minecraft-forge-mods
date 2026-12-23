package com.juggernaut.mod;

import com.juggernaut.mod.block.ModBlockEntities;
import com.juggernaut.mod.block.ModBlocks;
import com.juggernaut.mod.entity.HealingWardEntity;
import com.juggernaut.mod.entity.JuggernautBossEntity;
import com.juggernaut.mod.entity.ModEntities;
import com.juggernaut.mod.entity.TrainingDummyEntity;
import com.juggernaut.mod.epicfight.JuggernautEpicFightBridge;
import com.juggernaut.mod.item.ModItems;
import com.juggernaut.mod.network.ModMessages;
import com.juggernaut.mod.worldgen.ModStructures;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(JuggernautMod.MODID)
public class JuggernautMod {
    public static final String MODID = "juggernaut";

    public JuggernautMod() {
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
        JuggernautEpicFightBridge.register(modEventBus);
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        event.enqueueWork(ModMessages::register);
    }

    private void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.COMBAT) {
            event.accept(ModItems.JUGGERNAUT_BLADE.get());
            event.accept(ModItems.JUGGERNAUT_HELMET.get());
            event.accept(ModItems.JUGGERNAUT_CHESTPLATE.get());
            event.accept(ModItems.JUGGERNAUT_LEGGINGS.get());
            event.accept(ModItems.JUGGERNAUT_BOOTS.get());
            event.accept(ModItems.TRAINING_DUMMY.get());
        } else if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            event.accept(ModItems.JUGGERNAUT_ESSENCE.get());
            event.accept(ModItems.JUGGERNAUT_KEY.get());
        } else if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(ModItems.JUGGERNAUT_BOSS_CHEST.get());
        } else if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(ModItems.DUNGEON_TELEPORTER.get());
        } else if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            event.accept(ModItems.JUGGERNAUT_BOSS_SPAWN_EGG.get());
        }
    }

    private void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(ModEntities.TRAINING_DUMMY.get(), TrainingDummyEntity.createAttributes());
        event.put(ModEntities.HEALING_WARD.get(), HealingWardEntity.createAttributes());
        event.put(ModEntities.JUGGERNAUT_BOSS.get(), JuggernautBossEntity.createAttributes().build());
    }
}
