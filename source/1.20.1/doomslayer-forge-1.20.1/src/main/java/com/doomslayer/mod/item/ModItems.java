package com.doomslayer.mod.item;

import com.doomslayer.mod.DoomSlayerMod;
import com.doomslayer.mod.block.ModBlocks;
import com.doomslayer.mod.entity.ModEntities;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, DoomSlayerMod.MODID);

    public static final RegistryObject<Item> ARGENT_CORE = ITEMS.register("argent_core",
            () -> new Item(new Item.Properties().rarity(Rarity.RARE).fireResistant()));

    public static final RegistryObject<Item> HELL_KEY = ITEMS.register("hell_key",
            () -> new HellKeyItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()));

    public static final RegistryObject<Item> HELL_TELEPORTER = ITEMS.register("hell_teleporter",
            () -> new DungeonTeleporterItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()));

    public static final RegistryObject<Item> HELL_BOSS_CHEST = ITEMS.register("hell_boss_chest",
            () -> new BlockItem(ModBlocks.HELL_BOSS_CHEST.get(), new Item.Properties().rarity(Rarity.EPIC).fireResistant()));

    public static final RegistryObject<Item> DOOM_BOSS_SPAWN_EGG = ITEMS.register("doom_boss_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.DOOM_BOSS, 0x3C4426, 0xE63928, new Item.Properties()));

    public static final Tier CRUCIBLE_TIER = new Tier() {
        @Override
        public int getUses() {
            return 3000;
        }

        @Override
        public float getSpeed() {
            return 10.0F;
        }

        @Override
        public float getAttackDamageBonus() {
            return 2.5F; // 1 + 2.5 + 10 = 13.5 melee dmg
        }

        @Override
        public int getLevel() {
            return 4;
        }

        @Override
        public int getEnchantmentValue() {
            return 0;
        }

        @Override
        public Ingredient getRepairIngredient() {
            return Ingredient.of(ARGENT_CORE.get());
        }
    };

    public static final RegistryObject<Item> CRUCIBLE = ITEMS.register("crucible",
            () -> new CrucibleItem(
                    CRUCIBLE_TIER,
                    10,
                    -2.45F, // 1.55 attack speed
                    new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()
            ));

    public static final ArmorMaterial DOOM_ARMOR_MATERIAL = new ArmorMaterial() {
        private static final int[] BASE_DURABILITY = {13, 15, 16, 11};
        private static final int[] DEFENSE = {5, 8, 10, 5}; // 28 total (Heavy Assault)

        @Override
        public int getDurabilityForType(ArmorItem.Type type) {
            int idx = switch (type) {
                case BOOTS -> 0;
                case LEGGINGS -> 1;
                case CHESTPLATE -> 2;
                case HELMET -> 3;
            };
            return BASE_DURABILITY[idx] * 65;
        }

        @Override
        public int getDefenseForType(ArmorItem.Type type) {
            return switch (type) {
                case BOOTS -> DEFENSE[0];
                case LEGGINGS -> DEFENSE[1];
                case CHESTPLATE -> DEFENSE[2];
                case HELMET -> DEFENSE[3];
            };
        }

        @Override
        public int getEnchantmentValue() {
            return 0;
        }

        @Override
        public SoundEvent getEquipSound() {
            return SoundEvents.ARMOR_EQUIP_NETHERITE;
        }

        @Override
        public Ingredient getRepairIngredient() {
            return Ingredient.of(ARGENT_CORE.get());
        }

        @Override
        public String getName() {
            return DoomSlayerMod.MODID + ":doom";
        }

        @Override
        public float getToughness() {
            return 6.0F;
        }

        @Override
        public float getKnockbackResistance() {
            return 0.2F;
        }
    };

    public static final RegistryObject<Item> DOOM_HELMET = ITEMS.register("doom_helmet",
            () -> new DoomArmorItem(DOOM_ARMOR_MATERIAL, ArmorItem.Type.HELMET,
                    new Item.Properties().rarity(Rarity.EPIC).fireResistant()));

    public static final RegistryObject<Item> DOOM_CHESTPLATE = ITEMS.register("doom_chestplate",
            () -> new DoomArmorItem(DOOM_ARMOR_MATERIAL, ArmorItem.Type.CHESTPLATE,
                    new Item.Properties().rarity(Rarity.EPIC).fireResistant()));

    public static final RegistryObject<Item> DOOM_LEGGINGS = ITEMS.register("doom_leggings",
            () -> new DoomArmorItem(DOOM_ARMOR_MATERIAL, ArmorItem.Type.LEGGINGS,
                    new Item.Properties().rarity(Rarity.EPIC).fireResistant()));

    public static final RegistryObject<Item> DOOM_BOOTS = ITEMS.register("doom_boots",
            () -> new DoomArmorItem(DOOM_ARMOR_MATERIAL, ArmorItem.Type.BOOTS,
                    new Item.Properties().rarity(Rarity.EPIC).fireResistant()));
}
