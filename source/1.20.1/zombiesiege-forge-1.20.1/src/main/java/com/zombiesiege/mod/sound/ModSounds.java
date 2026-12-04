package com.zombiesiege.mod.sound;

import com.zombiesiege.mod.ZombieSiegeMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, ZombieSiegeMod.MODID);

    public static final RegistryObject<SoundEvent> AIRSTRIKE = SOUND_EVENTS.register(
            "airstrike",
            () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(ZombieSiegeMod.MODID, "airstrike"))
    );

    public static void register(IEventBus eventBus) {
        SOUND_EVENTS.register(eventBus);
    }
}
