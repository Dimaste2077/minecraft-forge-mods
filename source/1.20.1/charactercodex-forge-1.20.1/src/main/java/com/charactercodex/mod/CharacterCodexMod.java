package com.charactercodex.mod;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod(CharacterCodexMod.MODID)
public class CharacterCodexMod {
    public static final String MODID = "charactercodex";
    private static final String TAG_BOOK_GIVEN = "charactercodex_book_given";

    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, MODID);

    public static final RegistryObject<Item> CODEX_BOOK = ITEMS.register("codex_book",
            () -> new CodexBookItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()));

    public CharacterCodexMod() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
        ITEMS.register(modEventBus);
        modEventBus.addListener(this::addCreative);
        MinecraftForge.EVENT_BUS.register(this);
    }

    private void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES
                || event.getTabKey() == CreativeModeTabs.COMBAT) {
            event.accept(CODEX_BOOK);
        }
    }

    @SubscribeEvent
    public void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            CompoundTag persistent = player.getPersistentData();
            CompoundTag persisted = persistent.getCompound(Player.PERSISTED_NBT_TAG);
            if (!persisted.getBoolean(TAG_BOOK_GIVEN)) {
                persisted.putBoolean(TAG_BOOK_GIVEN, true);
                persistent.put(Player.PERSISTED_NBT_TAG, persisted);
                ItemStack stack = new ItemStack(CODEX_BOOK.get());
                if (!player.getInventory().add(stack)) {
                    player.drop(stack, false);
                }
            }
        }
    }
}
