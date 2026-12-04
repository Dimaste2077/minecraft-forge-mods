package com.zombiesiege.mod.item;

import com.zombiesiege.mod.ZombieSiegeMod;
import com.zombiesiege.mod.block.ModBlocks;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, ZombieSiegeMod.MODID);

    public static final RegistryObject<Item> COMPRESSED_STONE = ITEMS.register("compressed_stone",
            () -> new BlockItem(ModBlocks.COMPRESSED_STONE.get(), new Item.Properties()));

    public static final RegistryObject<Item> DYNAMITE = ITEMS.register("dynamite",
            () -> new DynamiteItem(new Item.Properties().stacksTo(16)));
}
