package com.ronova.mod.item;

import com.ronova.mod.RonovaMod;
import com.ronova.mod.block.ModBlocks;
import com.ronova.mod.entity.ModEntities;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, RonovaMod.MODID);

    public static final RegistryObject<Item> TUONETAR_ASH = ITEMS.register("tuonetar_ash",
            () -> new Item(new Item.Properties().rarity(Rarity.RARE).fireResistant()));

    public static final RegistryObject<Item> DEATH_REALM_KEY = ITEMS.register("death_realm_key",
            () -> new DeathRealmKeyItem(new Item.Properties().stacksTo(16).rarity(Rarity.EPIC).fireResistant()));

    public static final RegistryObject<Item> SANCTUM_TELEPORTER = ITEMS.register("sanctum_teleporter",
            () -> new DungeonTeleporterItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()));

    public static final RegistryObject<Item> DEATH_BOSS_CHEST = ITEMS.register("death_boss_chest",
            () -> new BlockItem(ModBlocks.DEATH_BOSS_CHEST.get(), new Item.Properties().rarity(Rarity.EPIC).fireResistant()));

    public static final RegistryObject<Item> RONOVA_BOSS_SPAWN_EGG = ITEMS.register("ronova_boss_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.RONOVA_BOSS, 0x1A1318, 0xD62839, new Item.Properties()));

    public static final RegistryObject<Item> TRAINING_DUMMY = ITEMS.register("training_dummy",
            () -> new TrainingDummyItem(new Item.Properties().stacksTo(16)));

    public static final RegistryObject<Item> TUONETAR_GAZE = ITEMS.register("tuonetar_gaze",
            () -> new TuonetarGazeItem(new Item.Properties()
                    .stacksTo(1)
                    .durability(2500)
                    .rarity(Rarity.EPIC)
                    .fireResistant()));

    public static final ArmorMaterial RONOVA_ARMOR_MATERIAL = new ArmorMaterial() {
        private static final int[] BASE_DURABILITY = {13, 15, 16, 11};
        private static final int[] DEFENSE = {6, 10, 12, 6};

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
            return Ingredient.of(TUONETAR_ASH.get());
        }

        @Override
        public String getName() {
            return RonovaMod.MODID + ":ronova";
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

    public static final RegistryObject<Item> RONOVA_HELMET = ITEMS.register("ronova_helmet",
            () -> new RonovaArmorItem(RONOVA_ARMOR_MATERIAL, ArmorItem.Type.HELMET,
                    new Item.Properties().rarity(Rarity.EPIC).fireResistant()));

    public static final RegistryObject<Item> RONOVA_CHESTPLATE = ITEMS.register("ronova_chestplate",
            () -> new RonovaArmorItem(RONOVA_ARMOR_MATERIAL, ArmorItem.Type.CHESTPLATE,
                    new Item.Properties().rarity(Rarity.EPIC).fireResistant()));

    public static final RegistryObject<Item> RONOVA_LEGGINGS = ITEMS.register("ronova_leggings",
            () -> new RonovaArmorItem(RONOVA_ARMOR_MATERIAL, ArmorItem.Type.LEGGINGS,
                    new Item.Properties().rarity(Rarity.EPIC).fireResistant()));

    public static final RegistryObject<Item> RONOVA_BOOTS = ITEMS.register("ronova_boots",
            () -> new RonovaArmorItem(RONOVA_ARMOR_MATERIAL, ArmorItem.Type.BOOTS,
                    new Item.Properties().rarity(Rarity.EPIC).fireResistant()));
}
