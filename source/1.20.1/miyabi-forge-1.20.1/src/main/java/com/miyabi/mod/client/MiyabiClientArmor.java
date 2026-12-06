package com.miyabi.mod.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import org.jetbrains.annotations.NotNull;

public class MiyabiClientArmor {
    public static IClientItemExtensions getHelmetExtensions() {
        return new IClientItemExtensions() {
            private MiyabiHelmetModel helmetModel;

            @Override
            public @NotNull HumanoidModel<?> getHumanoidArmorModel(LivingEntity livingEntity, ItemStack itemStack,
                                                                   EquipmentSlot equipmentSlot, HumanoidModel<?> original) {
                if (equipmentSlot == EquipmentSlot.HEAD) {
                    if (helmetModel == null) {
                        helmetModel = new MiyabiHelmetModel(
                                Minecraft.getInstance().getEntityModels().bakeLayer(MiyabiHelmetModel.LAYER_LOCATION));
                    }
                    return helmetModel;
                }
                return original;
            }
        };
    }
}
