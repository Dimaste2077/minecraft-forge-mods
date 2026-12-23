package com.arlecchino.mod.epicfight;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import yesman.epicfight.api.animation.LivingMotions;
import yesman.epicfight.api.forgeevent.WeaponCapabilityPresetRegistryEvent;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.gameasset.ColliderPreset;
import yesman.epicfight.gameasset.EpicFightSkills;
import yesman.epicfight.gameasset.EpicFightSounds;
import yesman.epicfight.particle.EpicFightParticles;
import yesman.epicfight.world.capabilities.item.CapabilityItem;
import yesman.epicfight.world.capabilities.item.CapabilityItem.Styles;
import yesman.epicfight.world.capabilities.item.CapabilityItem.WeaponCategories;
import yesman.epicfight.world.capabilities.item.WeaponCapability;

import java.util.function.Function;

public final class ArlecchinoWeaponPreset {
    public static final Function<Item, CapabilityItem.Builder> CRIMSON_SCYTHE = item ->
            WeaponCapability.builder()
                    .category(WeaponCategories.SPEAR)
                    .styleProvider(player -> {
                        CapabilityItem offhand = player.getHoldingItemCapability(InteractionHand.OFF_HAND);
                        return offhand != null && offhand.getWeaponCategory() == WeaponCategories.SHIELD
                                ? Styles.ONE_HAND
                                : Styles.TWO_HAND;
                    })
                    .collider(ColliderPreset.SPEAR)
                    .swingSound(EpicFightSounds.WHOOSH_BIG.get())
                    .hitSound(EpicFightSounds.BLADE_HIT.get())
                    .hitParticle(EpicFightParticles.HIT_BLADE.get())
                    .canBePlacedOffhand(false)
                    .newStyleCombo(Styles.ONE_HAND,
                            Animations.SPEAR_ONEHAND_AUTO,
                            Animations.SWORD_AUTO3,
                            Animations.SPEAR_DASH,
                            Animations.SPEAR_ONEHAND_AIR_SLASH)
                    .newStyleCombo(Styles.TWO_HAND,
                            Animations.SPEAR_TWOHAND_AUTO1,
                            Animations.SPEAR_TWOHAND_AUTO2,
                            Animations.LONGSWORD_LIECHTENAUER_AUTO1,
                            Animations.GREATSWORD_DASH,
                            Animations.SPEAR_TWOHAND_AIR_SLASH)
                    .innateSkill(Styles.ONE_HAND, stack -> EpicFightSkills.HEARTPIERCER)
                    .innateSkill(Styles.TWO_HAND, stack -> EpicFightSkills.GRASPING_SPIRE)
                    .livingMotionModifier(Styles.ONE_HAND, LivingMotions.BLOCK, Animations.SWORD_GUARD)
                    .livingMotionModifier(Styles.TWO_HAND, LivingMotions.IDLE, Animations.BIPED_HOLD_SPEAR)
                    .livingMotionModifier(Styles.TWO_HAND, LivingMotions.WALK, Animations.BIPED_WALK_SPEAR)
                    .livingMotionModifier(Styles.TWO_HAND, LivingMotions.RUN, Animations.BIPED_RUN_SPEAR)
                    .livingMotionModifier(Styles.TWO_HAND, LivingMotions.CHASE, Animations.BIPED_RUN_SPEAR)
                    .livingMotionModifier(Styles.TWO_HAND, LivingMotions.BLOCK, Animations.SPEAR_GUARD);

    private ArlecchinoWeaponPreset() {}

    public static void registerPresets(WeaponCapabilityPresetRegistryEvent event) {
        event.getTypeEntry().put(new ResourceLocation("arlecchino", "crimson_scythe"), CRIMSON_SCYTHE);
    }
}
