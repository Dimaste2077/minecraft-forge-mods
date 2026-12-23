package com.remielle.mod.item;

import com.remielle.mod.RemielleMod;
import com.remielle.mod.block.ModBlocks;
import com.remielle.mod.entity.ModEntities;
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
            DeferredRegister.create(ForgeRegistries.ITEMS, RemielleMod.MODID);

    public static final RegistryObject<Item> LUMEN_CORE = ITEMS.register("lumen_core",
            () -> new Item(new Item.Properties().rarity(Rarity.RARE)));

    public static final Tier REMIELLE_TIER = new Tier() {
        @Override public int getUses() { return 2500; }
        @Override public float getSpeed() { return 9.0F; }
        @Override public float getAttackDamageBonus() { return 3.0F; }
        @Override public int getLevel() { return 4; }
        @Override public int getEnchantmentValue() { return 15; }
        @Override public Ingredient getRepairIngredient() { return Ingredient.of(LUMEN_CORE.get()); }
    };

    public static final ArmorMaterial REMIELLE_ARMOR_MATERIAL = new ArmorMaterial() {
        private static final int[] BASE_DURABILITY = new int[]{13, 15, 16, 11}; // Boots 845, Legs 975, Chest 1040, Helm 715
        private static final int[] DEFENSE = new int[]{3, 5, 7, 3}; // Boots 3, Legs 5, Chest 7, Helm 3 = 18 (Assassin)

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

        @Override public int getEnchantmentValue() { return 15; }
        @Override public SoundEvent getEquipSound() { return SoundEvents.ARMOR_EQUIP_NETHERITE; }
        @Override public Ingredient getRepairIngredient() { return Ingredient.of(LUMEN_CORE.get()); }
        @Override public String getName() { return RemielleMod.MODID + ":remielle"; }
        @Override public float getToughness() { return 2.0F; }
        @Override public float getKnockbackResistance() { return 0.2F; }
    };

    // Dual-wieldable blades: each standalone deals 7.0, +6.0 X-slash (3.5 phys + 2.5 magic) when held together (~13.0 total)
    public static final RegistryObject<Item> MOONLIGHT_WHISPER = ITEMS.register("moonlight_whisper",
            () -> new MoonlightBladeItem(REMIELLE_TIER, 3, -2.0F,
                    new Item.Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC), true));

    public static final RegistryObject<Item> VOID_RADIANCE = ITEMS.register("void_radiance",
            () -> new MoonlightBladeItem(REMIELLE_TIER, 3, -2.0F,
                    new Item.Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC), false));

    public static final RegistryObject<Item> REMIELLE_HELMET = ITEMS.register("remielle_helmet",
            () -> new RemielleArmorItem(REMIELLE_ARMOR_MATERIAL, ArmorItem.Type.HELMET,
                    new Item.Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> REMIELLE_CHESTPLATE = ITEMS.register("remielle_chestplate",
            () -> new RemielleArmorItem(REMIELLE_ARMOR_MATERIAL, ArmorItem.Type.CHESTPLATE,
                    new Item.Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> REMIELLE_LEGGINGS = ITEMS.register("remielle_leggings",
            () -> new RemielleArmorItem(REMIELLE_ARMOR_MATERIAL, ArmorItem.Type.LEGGINGS,
                    new Item.Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> REMIELLE_BOOTS = ITEMS.register("remielle_boots",
            () -> new RemielleArmorItem(REMIELLE_ARMOR_MATERIAL, ArmorItem.Type.BOOTS,
                    new Item.Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> MOONLIGHT_KEY = ITEMS.register("moonlight_key",
            () -> new RemielleKeyItem(new Item.Properties().stacksTo(16).rarity(Rarity.EPIC).fireResistant()));

    public static final RegistryObject<Item> DUNGEON_TELEPORTER = ITEMS.register("shrine_teleporter",
            () -> new DungeonTeleporterItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));

    public static final RegistryObject<Item> TRAINING_DUMMY = ITEMS.register("training_dummy",
            () -> new TrainingDummyItem(new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON)));

    public static final RegistryObject<Item> REMIELLE_BOSS_CHEST = ITEMS.register("remielle_boss_chest",
            () -> new BlockItem(ModBlocks.REMIELLE_BOSS_CHEST.get(),
                    new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()));

    public static final RegistryObject<Item> REMIELLE_BOSS_SPAWN_EGG = ITEMS.register("remielle_boss_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.REMIELLE_BOSS, 0x1E122B, 0xF273E1, new Item.Properties()));
}
